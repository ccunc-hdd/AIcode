package com.huidiandian.ai.service.lowcode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.adapter.AiGenerationResult;
import com.huidiandian.ai.config.LowcodeAgentProperties;
import com.huidiandian.ai.domain.vo.PromptReqVo;
import com.huidiandian.ai.service.IPromptService;
import com.huidiandian.ai.service.lowcode.helper.AiLowcodeStepQualityLogWriter;
import com.huidiandian.ai.service.lowcode.helper.AiSqlGenLogWriter;
import com.huidiandian.ai.service.lowcode.helper.GoldenSqlSelectorHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentPromptFactory;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAnalysisValidator;
import com.huidiandian.ai.service.lowcode.helper.LowcodeArtifactFingerprintHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeConversionContext;
import com.huidiandian.ai.service.lowcode.helper.LowcodeDataServiceHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodePromptVersionHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeSchemaFingerprintHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeSchemaLinkingHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeSqlHelper;
import com.huidiandian.ai.service.lowcode.helper.StepLlmMetrics;
import com.huidiandian.ai.service.lowcode.helper.LowcodeWriteSqlContractHelper;
import com.huidiandian.ai.service.lowcode.pipeline.MappingPlan;
import com.huidiandian.ai.service.lowcode.pipeline.PlannedServiceSpec;
import com.huidiandian.ai.service.lowcode.pipeline.SqlArtifact;
import com.huidiandian.ai.service.lowcode.pipeline.StepErrorType;
import com.huidiandian.ai.service.lowcode.pipeline.StepResult;
import com.huidiandian.ai.service.lowcode.pipeline.ValidationResult;
import com.huidiandian.common.utils.StringUtils;

/**
 * 一键编写 W2：按 serviceCode 隔离生成/校验/重试统计与图表 SQL。
 */
@Service
public class LowcodeWriteSqlStepService {

    private static final Logger log = LoggerFactory.getLogger(LowcodeWriteSqlStepService.class);

    @Autowired
    private LowcodeAgentSseHelper sseHelper;

    @Autowired
    private IPromptService promptService;

    @Autowired
    private LowcodeAgentLlmClient agentLlmClient;

    @Autowired
    private LowcodeAgentRetryPolicy retryPolicy;

    @Autowired
    private LowcodeAgentPromptFactory promptFactory;

    @Autowired
    private LowcodeAnalysisValidator analysisValidator;

    @Autowired
    private LowcodeWriteSqlContractHelper sqlContractHelper;

    @Autowired
    private LowcodeSqlHelper sqlHelper;

    @Autowired
    private LowcodeSchemaLinkingHelper schemaLinkingHelper;

    @Autowired
    private LowcodeAgentProperties agentProperties;

    @Autowired
    private AiSqlGenLogWriter aiSqlGenLogWriter;

    @Autowired
    private GoldenSqlSelectorHelper goldenSqlSelectorHelper;

    @Autowired
    private LowcodeSchemaFingerprintHelper schemaFingerprintHelper;

    @Autowired
    private LowcodePromptVersionHelper promptVersionHelper;

    @Autowired
    private AiLowcodeStepQualityLogWriter stepQualityLogWriter;

    @Autowired
    private LowcodeArtifactFingerprintHelper artifactFingerprintHelper;

    /**
     * @return 组装后的 SQL 块文本；失败返回 null
     */
    public String run(LowcodeConversionContext ctx, String w1Result) {
        StepResult<String> stepResult = runAsStep(ctx, w1Result);
        if (stepResult == null || !stepResult.isSucceeded()) {
            return null;
        }
        return stepResult.getOutput();
    }

    /**
     * W2 统一步骤入口：按 serviceCode 独立校验，复用已通过产物。
     */
    public StepResult<String> runAsStep(LowcodeConversionContext ctx, String w1Result) {
        long startedAt = System.currentTimeMillis();
        String promptId = LowcodeAgentConstants.PROMPT_ID_WRITE_W2;
        StepLlmMetrics llmMetrics = new StepLlmMetrics();
        llmMetrics.bindPrompt(promptId, promptVersionHelper.resolvePromptVersion(promptId));
        int goldenSampleCount = 0;
        Integer schemaLinkingFlag = agentProperties.getWrite().isSchemaLinkingEnabled() ? 1 : 0;
        final int[] goldenCountHolder = {0};

        JSONObject mappingJson = resolveMappingJson(ctx, w1Result);
        List<PlannedServiceSpec> planned = sqlContractHelper.collectPlannedServices(mappingJson);
        if (planned.isEmpty()) {
            String empty = "";
            StepResult<String> ok = StepResult.succeeded(StepResult.STEP_W2, 0, empty);
            ok.setStartedAt(startedAt);
            ok.setSummary("无自定义服务，跳过 W2");
            AiLowcodeStepQualityLogWriter.applyLlmMeta(ok, llmMetrics);
            stepQualityLogWriter.recordStepOutcome(ctx, ok, llmMetrics, startedAt, 0, schemaLinkingFlag);
            return ok;
        }

        String stepLabel = ctx.nextStepLabel() + " 正在为统计/图表区块编写 SQL（按服务隔离）...";
        sseHelper.sendStepStarted(ctx, StepResult.STEP_W2, stepLabel);

        Set<String> plannedCodes = planned.stream()
                .map(PlannedServiceSpec::getServiceCode)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        ctx.getArtifactStore().removeSqlArtifactsNotIn(plannedCodes);
        String w1OutputDigest = resolveW1OutputDigest(ctx, mappingJson);
        String previousSqlAggregateDigest = computeSqlAggregateDigest(ctx);
        Map<String, JSONObject> mergedFieldMappings = new LinkedHashMap<>();

        PromptReqVo req = promptFactory.build(LowcodeAgentConstants.PROMPT_ID_WRITE_W2, ctx.getVo(), ctx.getSource());
        String baseUserPrompt = promptService.prompt(req);
        baseUserPrompt = baseUserPrompt.replace(LowcodeAgentConstants.WRITE_W1_PLACEHOLDER, w1Result);
        if (agentProperties.getWrite().isSchemaLinkingEnabled()) {
            String narrowed = schemaLinkingHelper.narrowAppendixB(baseUserPrompt, mappingJson);
            if (narrowed != null && !narrowed.equals(baseUserPrompt)) {
                baseUserPrompt = narrowed;
                sseHelper.sendProgress(ctx.getEmitter(), "progress",
                        "已按 W1 规划表缩小 Schema 注入范围");
            }
        }
        baseUserPrompt = appendGoldenSqlIfPresent(ctx, mappingJson, baseUserPrompt, goldenCountHolder);
        goldenSampleCount = goldenCountHolder[0];

        String systemPrompt = "你是 MySQL DBA。仅为 api_stats_* / api_chart_* / api_native_* 服务编写 SELECT 查询。"
                + "禁止编写列表分页 SQL。输出 <sql_block> 围栏，并紧跟 <field_mappings> JSON 数组供用户确认字段映射。"
                + "field_mappings 每项含 serviceCode、alias、physicalColumn、expr、mapped、warnReason；物理列不在白名单时 mapped=false。"
                + "物理列名必须逐字来自附录 B，禁止想象英文名；部门字段必须 LEFT JOIN sys_dept 取 dept_name；"
                + "级联/下拉/单选/复选中**已启用远程数据源**（optionType=remote）的字段必须 LEFT JOIN sys_category_tree 取 node_name（category_type=表_字段）；"
                + "optionType=text 的文本选项字段禁止 JOIN sys_category_tree，按字面值比较/展示即可。"
                + "audit_status 是平台默认审核状态码字段（表自带），在 WHERE/CASE 中用状态码常量比较即可（如 = '0'/'1'/'2'/'3'），"
                + "禁止当成分类树文本去 JOIN sys_category_tree，也禁止因此标 mapped=false。"
                + "serviceCode 必须与 W1 规划完全一致，禁止增删。"
                + "SELECT 别名必须覆盖 W1 的 valueKeys/chartKeys/dataKeys。"
                + "如果收到错误反馈，只重写失败的服务，已通过的服务不要再输出。"
                + "若提示中含 Golden SQL 只读参考，仅作结构示例，仍须通过白名单/契约/EXPLAIN 校验。";

        int retry = 0;
        ValidationResult lastValidation = null;
        List<String> pendingCodes = planned.stream()
                .map(PlannedServiceSpec::getServiceCode)
                .collect(Collectors.toCollection(ArrayList::new));

        while (retry <= retryPolicy.getMaxRetry()) {
            String prompt = baseUserPrompt;
            if (retry > 0 && lastValidation != null) {
                Map<String, String> failedSql = collectFailedSqlSnapshot(ctx, pendingCodes);
                prompt += "\n\n【上次 SQL 校验失败，请只重写失败服务】\n"
                        + sqlContractHelper.buildFailedCodesHint(filterPlanned(planned, pendingCodes),
                        lastValidation, failedSql);
                sseHelper.sendProgress(ctx.getEmitter(), "progress",
                        "正在调用大模型重试失败 SQL，请稍候…");
            } else {
                prompt += "\n\n【本次必须输出的服务码】" + pendingCodes + "\n";
            }

            AiGenerationResult generation = agentLlmClient.generateMeasured("write-w2-sql", systemPrompt, prompt, retry);
            llmMetrics.accumulate(generation);
            String result = generation.getContent();
            String sqlBlock = extractSqlBlock(result);
            if (StringUtils.isEmpty(sqlBlock)) {
                lastValidation = ValidationResult.fail(List.of(
                        com.huidiandian.ai.service.lowcode.pipeline.ValidationIssue.of(
                                "MISSING_REQUIRED_FIELD", "sql_block",
                                "必须输出 <sql_block>", "按服务输出 -- service: 块")));
                retry++;
                continue;
            }

            LinkedHashMap<String, String> parsed = sqlContractHelper.parseServiceSqlMap(sqlBlock);
            // 隔离重试时 LLM 常省略 -- service: 头，仅输出裸 SELECT/WITH
            parsed = adoptOrphanSqlForSinglePending(parsed, sqlBlock, pendingCodes);
            mergeFieldMappingsFromLlm(mergedFieldMappings, result);
            LinkedHashMap<String, String> merged = new LinkedHashMap<>();
            for (PlannedServiceSpec spec : planned) {
                String code = spec.getServiceCode();
                String inputDigest = computeServiceInputDigest(spec, w1OutputDigest);
                SqlArtifact existing = ctx.getArtifactStore().getSqlArtifact(code);
                if (ctx.getArtifactStore().canReuseSql(existing, inputDigest)) {
                    merged.put(code, existing.getSql());
                } else if (parsed.containsKey(code)) {
                    // 存库前应用 autoFix，剥离 LIMIT/OFFSET 等 AI 毛刺，避免校验通过但运行时仍语法错误
                    merged.put(code, sqlHelper.autoFixSql(parsed.get(code), ctx.getSource()));
                } else if (pendingCodes.contains(code) && existing != null
                        && StringUtils.isNotEmpty(existing.getSql())) {
                    // 本轮未解析到该服务时保留上一轮失败 SQL，避免误报 SERVICE_CODE_MISSING
                    merged.put(code, sqlHelper.autoFixSql(existing.getSql(), ctx.getSource()));
                }
            }
            // 把多余服务码并入校验视图，以便检出 SERVICE_CODE_UNEXPECTED
            LinkedHashMap<String, String> validationView = new LinkedHashMap<>(merged);
            for (Map.Entry<String, String> entry : parsed.entrySet()) {
                boolean plannedCode = planned.stream()
                        .anyMatch(s -> entry.getKey().equals(s.getServiceCode()));
                if (!plannedCode) {
                    validationView.put(entry.getKey(), entry.getValue());
                }
            }

            ValidationResult batchResult = sqlContractHelper.validateServiceBatch(
                    planned, validationView, ctx.getSource());
            lastValidation = batchResult;
            ctx.getArtifactStore().setLastValidation(batchResult);

            pendingCodes = new ArrayList<>();
            boolean hasUnexpected = false;
            for (var issue : batchResult.getErrors()) {
                if ("SERVICE_CODE_UNEXPECTED".equals(issue.getErrorType())) {
                    hasUnexpected = true;
                }
            }
            for (PlannedServiceSpec spec : planned) {
                String code = spec.getServiceCode();
                String sql = merged.get(code);
                String inputDigest = computeServiceInputDigest(spec, w1OutputDigest);
                ValidationResult single = sqlContractHelper.validateSingleService(spec, sql, ctx.getSource());
                if (single.isValid()) {
                    SqlArtifact artifact = new SqlArtifact(code, sql);
                    artifact.setValidated(true);
                    artifact.setExpectedKeys(spec.getExpectedKeyList());
                    artifact.setValidationSummary("ok");
                    artifact.setProducerInputDigest(inputDigest);
                    artifact.setOutputDigest(artifactFingerprintHelper.digestText(sql));
                    ctx.getArtifactStore().putSqlArtifact(artifact);
                } else {
                    if (StringUtils.isNotEmpty(sql)) {
                        SqlArtifact artifact = new SqlArtifact(code, sql);
                        artifact.setValidated(false);
                        artifact.setExpectedKeys(spec.getExpectedKeyList());
                        artifact.setValidationSummary(single.toRetryFeedback(
                                "W2 SQL 校验未通过，请只重写失败服务"));
                        artifact.setProducerInputDigest(inputDigest);
                        artifact.setOutputDigest(artifactFingerprintHelper.digestText(sql));
                        ctx.getArtifactStore().putSqlArtifact(artifact);
                    }
                    pendingCodes.add(code);
                }
            }

            if (pendingCodes.isEmpty() && !hasUnexpected && batchResult.isValid()) {
                LinkedHashMap<String, String> finalMap = new LinkedHashMap<>();
                for (PlannedServiceSpec spec : planned) {
                    SqlArtifact artifact = ctx.getArtifactStore().getSqlArtifact(spec.getServiceCode());
                    finalMap.put(spec.getServiceCode(), artifact.getSql());
                }
                String assembled = sqlContractHelper.assembleSqlBlock(finalMap);
                String fieldMappings = buildMergedFieldMappingsBlock(mergedFieldMappings);
                if (StringUtils.isNotEmpty(fieldMappings)) {
                    assembled = assembled + "\n" + fieldMappings;
                }
                invalidateVueIfSqlChanged(ctx, previousSqlAggregateDigest);
                long elapsed = System.currentTimeMillis() - startedAt;
                aiSqlGenLogWriter.recordW2Outcomes(ctx, planned, retry);
                sseHelper.sendStepSucceeded(ctx, StepResult.STEP_W2, retry, elapsed,
                        "W2 全部服务校验通过，共 " + planned.size() + " 个");
                // 同 W1：勿经 SSE 下发完整 SQL，避免大包阻塞/冲掉后续 confirm_sql_fields
                sseHelper.sendProgress(ctx.getEmitter(), "sql",
                        "W2 SQL 已生成（共 " + planned.size() + " 个服务，全文不经 SSE 下发）");
                StepResult<String> succeeded = StepResult.succeeded(StepResult.STEP_W2, retry, assembled);
                succeeded.setStartedAt(startedAt);
                succeeded.setSummary("services=" + planned.size());
                AiLowcodeStepQualityLogWriter.applyLlmMeta(succeeded, llmMetrics);
                stepQualityLogWriter.recordStepOutcome(ctx, succeeded, llmMetrics, startedAt,
                        goldenSampleCount, schemaLinkingFlag);
                return succeeded;
            }

            // 仅有多余服务码时：下一轮提示只输出已规划服务，不重跑已通过 SQL
            if (pendingCodes.isEmpty() && hasUnexpected) {
                pendingCodes = planned.stream()
                        .map(PlannedServiceSpec::getServiceCode)
                        .collect(Collectors.toCollection(ArrayList::new));
            }

            log.warn("W2 部分服务未通过，待重试 {}/{}: pending={}, unexpected={}, errors={}",
                    retry, retryPolicy.getMaxRetry(), pendingCodes, hasUnexpected,
                    batchResult.getErrors().size());
            retry++;
            if (retry <= retryPolicy.getMaxRetry()) {
                // 合并原先 warning + step_retrying 两条同义日志
                sseHelper.sendStepRetrying(ctx, StepResult.STEP_W2, retry,
                        "SQL 校验未通过，仅重试失败服务 " + pendingCodes
                                + "（第 " + retry + " 次）...");
            }
        }

        long elapsed = System.currentTimeMillis() - startedAt;
        String summary = lastValidation != null
                ? lastValidation.toRetryFeedback("W2 SQL 校验未通过，请只重写失败服务")
                : "W2 生成失败";
        String userMsg = "统计/图表 SQL 生成失败：" + buildW2UserFailureSummary(pendingCodes, lastValidation);
        log.error("W2 编排失败: {}", summary);
        aiSqlGenLogWriter.recordW2Outcomes(ctx, planned, retry);
        sseHelper.sendStepFailed(ctx, StepResult.STEP_W2, retry, elapsed, userMsg);
        sseHelper.completeEmitter(ctx.getEmitter());
        StepResult<String> failed = StepResult.retryableFailed(StepResult.STEP_W2, retry,
                StepErrorType.VALIDATION_ERROR,
                lastValidation != null ? lastValidation.getErrors() : null,
                summary);
        failed.setStartedAt(startedAt);
        AiLowcodeStepQualityLogWriter.applyLlmMeta(failed, llmMetrics);
        stepQualityLogWriter.recordStepOutcome(ctx, failed, llmMetrics, startedAt,
                goldenSampleCount, schemaLinkingFlag);
        return failed;
    }

    /**
     * 用户 SQL 字段映射确认后：重新解析/校验并回写 ArtifactStore；非法确认拒绝；SQL 变化则失效 Vue。
     */
    public StepResult<String> refreshAfterUserConfirm(LowcodeConversionContext ctx, String w1Result,
            String sqlResult) {
        if (ctx == null || StringUtils.isEmpty(sqlResult)) {
            return StepResult.fatalFailed(StepResult.STEP_W2, 0, "SQL 确认结果为空");
        }
        JSONObject mappingJson = resolveMappingJson(ctx, w1Result);
        List<PlannedServiceSpec> planned = sqlContractHelper.collectPlannedServices(mappingJson);
        if (planned.isEmpty()) {
            return StepResult.succeeded(StepResult.STEP_W2, 0, sqlResult);
        }
        Set<String> plannedCodes = planned.stream()
                .map(PlannedServiceSpec::getServiceCode)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        ctx.getArtifactStore().removeSqlArtifactsNotIn(plannedCodes);
        String w1OutputDigest = resolveW1OutputDigest(ctx, mappingJson);
        String previousSqlAggregateDigest = computeSqlAggregateDigest(ctx);

        LinkedHashMap<String, String> parsed = sqlContractHelper.parseServiceSqlMap(sqlResult);
        ValidationResult batchResult = sqlContractHelper.validateServiceBatch(planned, parsed, ctx.getSource());
        ctx.getArtifactStore().setLastValidation(batchResult);
        if (!batchResult.isValid()) {
            return StepResult.retryableFailed(StepResult.STEP_W2, 0, StepErrorType.VALIDATION_ERROR,
                    batchResult.getErrors(),
                    batchResult.toRetryFeedback("W2 SQL 校验未通过，请只重写失败服务"));
        }

        for (PlannedServiceSpec spec : planned) {
            String code = spec.getServiceCode();
            String sql = parsed.get(code);
            String inputDigest = computeServiceInputDigest(spec, w1OutputDigest);
            ValidationResult single = sqlContractHelper.validateSingleService(spec, sql, ctx.getSource());
            if (!single.isValid()) {
                return StepResult.retryableFailed(StepResult.STEP_W2, 0, StepErrorType.VALIDATION_ERROR,
                        single.getErrors(),
                        single.toRetryFeedback("W2 SQL 校验未通过，请只重写失败服务"));
            }
            SqlArtifact artifact = new SqlArtifact(code, sql);
            artifact.setValidated(true);
            artifact.setExpectedKeys(spec.getExpectedKeyList());
            artifact.setValidationSummary("user-confirmed");
            artifact.setProducerInputDigest(inputDigest);
            artifact.setOutputDigest(artifactFingerprintHelper.digestText(sql));
            ctx.getArtifactStore().putSqlArtifact(artifact);
        }
        invalidateVueIfSqlChanged(ctx, previousSqlAggregateDigest);
        return StepResult.succeeded(StepResult.STEP_W2, 0, sqlResult);
    }

    private String resolveW1OutputDigest(LowcodeConversionContext ctx, JSONObject mappingJson) {
        if (mappingJson != null) {
            return artifactFingerprintHelper.digest(mappingJson);
        }
        MappingPlan plan = ctx.getArtifactStore().getMappingPlan();
        if (plan != null && LowcodeArtifactFingerprintHelper.isValidDigest(plan.getOutputDigest())) {
            return plan.getOutputDigest();
        }
        return "";
    }

    private String computeServiceInputDigest(PlannedServiceSpec spec, String w1OutputDigest) {
        return artifactFingerprintHelper.digestSqlServiceInput(w1OutputDigest,
                new LowcodeArtifactFingerprintHelper.PlannedServiceInputSpec(
                        spec.getServiceCode(), spec.getType(), spec.getExpectedKeyList()));
    }

    private String computeSqlAggregateDigest(LowcodeConversionContext ctx) {
        Map<String, LowcodeArtifactFingerprintHelper.SqlArtifactDigestView> views = new LinkedHashMap<>();
        for (Map.Entry<String, SqlArtifact> entry : ctx.getArtifactStore().getSqlArtifacts().entrySet()) {
            SqlArtifact artifact = entry.getValue();
            if (artifact != null && artifact.isValidated()
                    && LowcodeArtifactFingerprintHelper.isValidDigest(artifact.getOutputDigest())) {
                views.put(entry.getKey(),
                        new LowcodeArtifactFingerprintHelper.SqlArtifactDigestView(artifact.getOutputDigest()));
            }
        }
        return artifactFingerprintHelper.digestSqlArtifactsAggregate(views);
    }

    private void invalidateVueIfSqlChanged(LowcodeConversionContext ctx, String previousSqlAggregateDigest) {
        String newAggregateDigest = computeSqlAggregateDigest(ctx);
        if (ctx.getArtifactStore().sqlAggregateDigestChanged(previousSqlAggregateDigest, newAggregateDigest)) {
            ctx.getArtifactStore().invalidateW3();
        }
    }

    private void mergeFieldMappingsFromLlm(Map<String, JSONObject> merged, String llmText) {
        JSONArray batch = extractFieldMappingsArray(llmText);
        if (batch == null || batch.isEmpty()) {
            return;
        }
        for (int i = 0; i < batch.size(); i++) {
            JSONObject row = batch.getJSONObject(i);
            if (row == null) {
                continue;
            }
            String key = fieldMappingKey(row.getString("serviceCode"), row.getString("alias"));
            if (StringUtils.isEmpty(key)) {
                continue;
            }
            merged.put(key, row);
        }
    }

    private String buildMergedFieldMappingsBlock(Map<String, JSONObject> merged) {
        if (merged == null || merged.isEmpty()) {
            return "";
        }
        JSONArray array = new JSONArray();
        array.addAll(merged.values());
        return "<field_mappings>" + array.toJSONString() + "</field_mappings>";
    }

    private JSONArray extractFieldMappingsArray(String text) {
        String block = extractFieldMappingsBlock(text);
        if (StringUtils.isEmpty(block)) {
            return null;
        }
        int start = block.toLowerCase().indexOf("<field_mappings>");
        int end = block.toLowerCase().indexOf("</field_mappings>");
        if (start < 0 || end <= start) {
            return null;
        }
        String json = block.substring(start + "<field_mappings>".length(), end).trim();
        try {
            return JSONArray.parseArray(json);
        } catch (Exception e) {
            return null;
        }
    }

    private static String fieldMappingKey(String serviceCode, String alias) {
        if (StringUtils.isEmpty(serviceCode) || StringUtils.isEmpty(alias)) {
            return "";
        }
        return serviceCode.trim() + "|" + alias.trim();
    }

    private JSONObject resolveMappingJson(LowcodeConversionContext ctx, String w1Result) {
        MappingPlan plan = ctx.getArtifactStore().getMappingPlan();
        if (plan != null && plan.getMappingJson() != null) {
            return plan.getMappingJson();
        }
        return analysisValidator.extractMappingJson(w1Result);
    }

    /**
     * 仅在 table/dialect/fingerprint 精确匹配且存在 accepted 样本时追加 Golden 节；失败静默降级。
     */
    private String appendGoldenSqlIfPresent(LowcodeConversionContext ctx, JSONObject mappingJson,
            String baseUserPrompt, int[] goldenCountOut) {
        if (goldenCountOut != null) {
            goldenCountOut[0] = 0;
        }
        if (goldenSqlSelectorHelper == null || schemaFingerprintHelper == null) {
            return baseUserPrompt;
        }
        try {
            String tableName = resolveMainTable(ctx, mappingJson);
            String fingerprint = schemaFingerprintHelper.fingerprintFromMapping(mappingJson);
            if (StringUtils.isEmpty(tableName) || StringUtils.isEmpty(fingerprint)) {
                return baseUserPrompt;
            }
            List<String> samples = goldenSqlSelectorHelper.selectSafeSamples(
                    tableName, LowcodeSchemaFingerprintHelper.DIALECT_MYSQL, fingerprint);
            if (samples == null || samples.isEmpty()) {
                return baseUserPrompt;
            }
            if (goldenCountOut != null) {
                goldenCountOut[0] = samples.size();
            }
            String withGolden = goldenSqlSelectorHelper.appendGoldenSection(baseUserPrompt, samples);
            log.info("W2 已注入 Golden SQL 参考 {} 条: table={}, fingerprint={}",
                    samples.size(), tableName, fingerprint);
            return withGolden != null ? withGolden : baseUserPrompt;
        } catch (Exception e) {
            log.warn("Golden SQL 注入失败，静默降级: {}", e.getMessage());
            return baseUserPrompt;
        }
    }

    private String resolveMainTable(LowcodeConversionContext ctx, JSONObject mappingJson) {
        if (ctx != null && ctx.getSource() != null
                && StringUtils.isNotEmpty(ctx.getSource().getModelTableName())) {
            return ctx.getSource().getModelTableName();
        }
        if (mappingJson != null && StringUtils.isNotEmpty(mappingJson.getString("tableName"))) {
            return mappingJson.getString("tableName");
        }
        return null;
    }

    private Map<String, String> collectFailedSqlSnapshot(LowcodeConversionContext ctx, List<String> pendingCodes) {
        Map<String, String> map = new LinkedHashMap<>();
        for (String code : pendingCodes) {
            SqlArtifact artifact = ctx.getArtifactStore().getSqlArtifact(code);
            if (artifact != null && StringUtils.isNotEmpty(artifact.getSql())) {
                map.put(code, artifact.getSql());
            }
        }
        return map;
    }

    private List<PlannedServiceSpec> filterPlanned(List<PlannedServiceSpec> planned, List<String> pendingCodes) {
        List<PlannedServiceSpec> filtered = new ArrayList<>();
        for (PlannedServiceSpec spec : planned) {
            if (pendingCodes.contains(spec.getServiceCode())) {
                filtered.add(spec);
            }
        }
        return filtered;
    }

    private String extractSqlBlock(String text) {
        if (StringUtils.isEmpty(text)) {
            return "";
        }
        String lower = text.toLowerCase();
        int start = lower.indexOf("<sql_block>");
        int end = lower.indexOf("</sql_block>");
        if (start >= 0 && end > start) {
            return text.substring(start + "<sql_block>".length(), end).trim();
        }
        // 兼容 LLM 误用 ```sql / ```json 围栏；并截断误粘连的 field_mappings
        return cutBeforeFieldMappings(stripMarkdownFences(text));
    }

    /**
     * 剥离 markdown 代码围栏（含语言标签）。
     * 旧正则 {@code ```(?:sql_block|sql)?} 只会去掉反引号，把 {@code ```json} 残留成裸词 {@code json}，
     * 进而导致 EXPLAIN near 'json'。
     */
    static String stripMarkdownFences(String text) {
        if (StringUtils.isEmpty(text)) {
            return "";
        }
        return text.replaceAll("(?i)```[a-zA-Z0-9_-]*\\s*", "").replace("```", "").trim();
    }

    /**
     * 截掉 SQL 后误粘连的 field_mappings（标签或裸词），避免 EXPLAIN 语法错误。
     */
    static String cutBeforeFieldMappings(String text) {
        if (StringUtils.isEmpty(text)) {
            return "";
        }
        String lower = text.toLowerCase();
        int cut = lower.indexOf("\n<field_mappings>");
        if (cut < 0) {
            cut = lower.indexOf("\nfield_mappings");
        }
        // 围栏剥离后残留的语言标签（```json → json）
        if (cut < 0) {
            cut = indexOfBareLanguageTagLine(lower, "json");
        }
        // ```json 整段剥掉后常直接露出 JSON 数组/对象
        if (cut < 0) {
            cut = indexOfJsonPayloadStart(text);
        }
        if (cut < 0 && lower.startsWith("<field_mappings>")) {
            return "";
        }
        if (cut < 0 && lower.startsWith("field_mappings")) {
            return "";
        }
        if (cut < 0 && lower.equals("json")) {
            return "";
        }
        if (cut >= 0) {
            return text.substring(0, cut).trim();
        }
        return text.trim();
    }

    /**
     * 定位独立成行的语言标签（如 {@code \njson\n}），避免误伤列名中的子串。
     */
    private static int indexOfBareLanguageTagLine(String lower, String tag) {
        if (StringUtils.isEmpty(lower) || StringUtils.isEmpty(tag)) {
            return -1;
        }
        String needle = "\n" + tag;
        int from = 0;
        while (from < lower.length()) {
            int idx = lower.indexOf(needle, from);
            if (idx < 0) {
                return -1;
            }
            int after = idx + needle.length();
            if (after >= lower.length() || lower.charAt(after) == '\n'
                    || Character.isWhitespace(lower.charAt(after))) {
                return idx;
            }
            from = after;
        }
        return -1;
    }

    /**
     * 定位 SQL 后误粘连的 JSON 载荷起始行（{@code \n[} 或 {@code \n{}）。
     */
    private static int indexOfJsonPayloadStart(String text) {
        if (StringUtils.isEmpty(text)) {
            return -1;
        }
        int bracket = text.indexOf("\n[");
        int brace = text.indexOf("\n{");
        if (bracket < 0) {
            return brace;
        }
        if (brace < 0) {
            return bracket;
        }
        return Math.min(bracket, brace);
    }

    /**
     * 仅 1 个待补齐服务且解析结果为空时，将裸 SELECT/WITH 归属到该 serviceCode。
     * 含 `-- service:` 时不做猜测（应交由正规解析）。
     */
    static LinkedHashMap<String, String> adoptOrphanSqlForSinglePending(
            LinkedHashMap<String, String> parsed, String sqlBlock, List<String> pendingCodes) {
        LinkedHashMap<String, String> result = parsed != null ? parsed : new LinkedHashMap<>();
        if (!result.isEmpty() || pendingCodes == null || pendingCodes.size() != 1
                || StringUtils.isEmpty(sqlBlock)) {
            return result;
        }
        if (sqlBlock.toLowerCase().contains("-- service:")) {
            return result;
        }
        String orphan = extractOrphanSql(sqlBlock);
        if (StringUtils.isNotEmpty(orphan)) {
            result.put(pendingCodes.get(0), orphan);
        }
        return result;
    }

    static String extractOrphanSql(String sqlBlock) {
        if (StringUtils.isEmpty(sqlBlock)) {
            return "";
        }
        String[] lines = sqlBlock.split("\n");
        StringBuilder sb = new StringBuilder();
        boolean inSql = false;
        for (String line : lines) {
            String trimmed = line.trim();
            if (inSql && LowcodeDataServiceHelper.isSqlTrailerLine(trimmed)) {
                break;
            }
            if (!inSql && LowcodeDataServiceHelper.isSqlStart(trimmed)) {
                inSql = true;
            }
            if (inSql) {
                sb.append(line).append("\n");
                if (trimmed.endsWith(";")) {
                    break;
                }
            }
        }
        return sb.toString().trim();
    }

    private String extractFieldMappingsBlock(String text) {
        if (StringUtils.isEmpty(text)) {
            return "";
        }
        int start = text.toLowerCase().indexOf("<field_mappings>");
        int end = text.toLowerCase().indexOf("</field_mappings>");
        if (start >= 0 && end > start) {
            return text.substring(start, end + "</field_mappings>".length()).trim();
        }
        return "";
    }

    private String buildW2UserFailureSummary(List<String> pendingCodes, ValidationResult lastValidation) {
        StringBuilder sb = new StringBuilder();
        if (pendingCodes != null && !pendingCodes.isEmpty()) {
            sb.append("失败服务 ").append(pendingCodes);
        }
        if (lastValidation != null && !lastValidation.getErrors().isEmpty()) {
            if (sb.length() > 0) {
                sb.append("；");
            }
            sb.append(lastValidation.getErrors().get(0).toFeedbackLine());
        }
        if (sb.length() == 0) {
            return "未知错误";
        }
        String text = sb.toString();
        return text.length() > 200 ? text.substring(0, 200) + "…" : text;
    }
}
