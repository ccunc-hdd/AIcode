package com.huidiandian.ai.service.lowcode;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.adapter.AiGenerationResult;
import com.huidiandian.ai.config.LowcodeAgentProperties;
import com.huidiandian.ai.domain.vo.PromptReqVo;
import com.huidiandian.ai.service.IPromptService;
import com.huidiandian.ai.service.lowcode.helper.AiLowcodeStepQualityLogWriter;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentPromptFactory;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAnalysisValidator;
import com.huidiandian.ai.service.lowcode.helper.LowcodeArtifactFingerprintHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeBuildServiceClient;
import com.huidiandian.ai.service.lowcode.helper.LowcodeComponentDocHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeConversionContext;
import com.huidiandian.ai.service.lowcode.helper.LowcodeFieldMappingHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueCodeValidator;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueScriptFixer;
import com.huidiandian.ai.service.lowcode.helper.LowcodePromptVersionHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeUnpackMetadataHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueTextUtil;
import com.huidiandian.ai.service.lowcode.helper.LowcodeWritePromptAssembler;
import com.huidiandian.ai.service.lowcode.helper.LowcodeWriteBlockMarkerHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueBuildErrorCompressor;
import com.huidiandian.ai.service.lowcode.helper.PageOptimizeNativeHeaderCorrector;
import com.huidiandian.ai.service.lowcode.helper.PageOptimizeRelateQueryParamsCorrector;
import com.huidiandian.ai.service.lowcode.helper.PageOptimizeResetCorrector;
import com.huidiandian.ai.service.lowcode.helper.StepLlmMetrics;
import com.huidiandian.ai.service.lowcode.pipeline.MappingPlan;
import com.huidiandian.ai.service.lowcode.pipeline.SqlArtifact;
import com.huidiandian.ai.service.lowcode.pipeline.StepResult;
import com.huidiandian.ai.service.lowcode.pipeline.VueArtifact;
import com.huidiandian.ai.util.PromptVarsUtil;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * 一键编写 W3：生成 lc-* 原生 Vue 页面并校验编译（不合并/不替换旧页面）。
 */
@Service
public class LowcodeWriteVueBuildService {

    private static final Logger log = LoggerFactory.getLogger(LowcodeWriteVueBuildService.class);

    @Autowired
    private LowcodeAgentSseHelper sseHelper;

    @Autowired
    private IPromptService promptService;

    @Autowired
    private LowcodeAgentLlmClient agentLlmClient;

    @Autowired
    private LowcodeAgentPromptFactory promptFactory;

    @Autowired
    private LowcodeAnalysisValidator analysisValidator;

    @Autowired
    private LowcodeWritePromptAssembler writePromptAssembler;

    @Autowired
    private LowcodeComponentDocHelper componentDocHelper;

    @Autowired
    private LowcodeVueCodeValidator vueCodeValidator;

    @Autowired
    private LowcodeVueScriptFixer vueScriptFixer;

    @Autowired
    private LowcodeFieldMappingHelper fieldMappingHelper;

    @Autowired
    private PromptVarsUtil promptVarsUtil;

    @Autowired
    private LowcodeBuildServiceClient buildServiceClient;

    @Autowired
    private LowcodeAgentProperties agentProperties;

    @Autowired
    private LowcodeUnpackOptimizeService unpackOptimizeService;

    @Autowired
    private LowcodeUnpackMetadataHelper unpackMetadataHelper;

    @Autowired
    private LowcodeWriteBlockMarkerHelper writeBlockMarkerHelper;

    @Autowired
    private LowcodePromptVersionHelper promptVersionHelper;

    @Autowired
    private AiLowcodeStepQualityLogWriter stepQualityLogWriter;

    @Autowired
    private LowcodeArtifactFingerprintHelper artifactFingerprintHelper;

    /**
     * @return 是否成功
     */
    public boolean run(LowcodeConversionContext ctx, String w1Result, List<SysLcDataService> services) {
        StepResult<VueArtifact> stepResult = runAsStep(ctx, w1Result, services);
        return stepResult != null && stepResult.isSucceeded();
    }

    /**
     * W3 统一步骤：确定性 AutoFix → 静态校验 → dry-run → publish；AI 修复最多 N 轮。
     */
    public StepResult<VueArtifact> runAsStep(LowcodeConversionContext ctx, String w1Result,
            List<SysLcDataService> services) {
        long startedAt = System.currentTimeMillis();
        String promptId = LowcodeAgentConstants.PROMPT_ID_WRITE_W3;
        StepLlmMetrics llmMetrics = new StepLlmMetrics();
        llmMetrics.bindPrompt(promptId, promptVersionHelper.resolvePromptVersion(promptId));

        SysLcPageSource source = ctx.getSource();
        JSONObject mapping = analysisValidator.extractMappingJson(w1Result);
        String jsonText = services == null || services.isEmpty() ? "[]" : JSON.toJSONString(services);

        PromptReqVo req = promptFactory.build(LowcodeAgentConstants.PROMPT_ID_WRITE_W3, ctx.getVo(), source);
        String basePrompt = promptFactory.buildPromptText(LowcodeAgentConstants.PROMPT_ID_WRITE_W3, ctx.getVo(), source);
        basePrompt = basePrompt.replace(LowcodeAgentConstants.WRITE_W1_PLACEHOLDER, w1Result)
                .replace("{generated_json_config}", jsonText)
                .replace("{lc_component_docs}", componentDocHelper.getWritePipelineComponentDocs());
        String defaultTableName = source != null ? source.getModelTableName() : null;
        String userPrompt = writePromptAssembler.assembleVuePrompt(basePrompt, mapping, defaultTableName);

        // 再次运行 replaceAll 以处理布局模块中新引入的任何变量占位符（如 {target_node_detail_templates} 等）
        userPrompt = promptVarsUtil.replaceAll(userPrompt,
                req.getNodeId(), req.getModuleId(), req.getTemplateId(),
                req.getColumnId(), req.getDataId(), req.getDataServiceId(), req.getSelectedModelIds());

        String stepLabel = ctx.nextStepLabel() + " 正在生成低代码组件原生 Vue 页面...";
        sseHelper.sendStepStarted(ctx, StepResult.STEP_W3, stepLabel);

        String systemPrompt = "你是 Vue 3 低代码页面专家。当前属于「AI一键编写 / 低代码一键编写」流水线：按页面设计说明与 W1 layoutNotes/layoutZones/visualStyle 生成本页专属布局与样式，再嵌入 lc-* 组件；禁止生成纯静态演示页（无 lc-*、全靠 mock）。"
                + "附录 D 布局模块仅为组件红线，不得覆盖设计说明中的结构与视觉。"
                + "每个业务区域必须标注：`<!-- 业务区域：中文名 -->` + `<!-- LC_BLOCK|NATIVE_BLOCK|BLOCK: {slot} -->` … `<!-- /... -->`，slot 与 W1 一致，便于页面优化识别。"
                + "绝对禁止生成任何含有业务字面量静态内容的 mock 数据（如 operationLogs, todoReminds, previewData 等在 script 中必须声明为 ref([]) 或 ref({})，绝对禁止包含硬编码假数据内容，在 onMounted 中通过通用 API 获取）。"
                + "待办必须使用 lc-todo-list，操作历史必须使用 lc-audit-record。"
                + "禁止 Mock 数据区 el-table/el-input。禁止参考任何已有 Vue 源码。"
                + "lc-list 已内置查询过滤面板，禁止在 lc-list 外部再手写 el-form/queryParams（含 searchForm/filterForm 等换名）查询栏，禁止 :show-search=\"false\"。"
                + "【lc-list 插槽 CRITICAL】禁止在 <lc-list> 内使用任何插槽（#card/#toolbar/#operation/#tree-aside 等）；必须写成自闭合 <lc-list ... />，卡片由组件内置渲染。"
                + "【左树 CRITICAL】lc-list 开启 show-tree 时，禁止再生成外层空侧栏（.zone-left_tree/.zone-left_nav/left-panel 等仅占位的空 div）；左树只走内置 show-tree。"
                + "禁止生成无子节点内容的空白 zone-* 侧栏占位区。"
                + "禁止 import echarts、禁止 router.push，跳转请用 lc-button-link。"
                + "【主表主键路由 CRITICAL】列表→详情传参与详情取参必须一致：query 键名固定为 id（另可有 mode）；"
                + "列表由 lc-list form-path 自动拼 ?id={row.id}&mode=...，禁止 reportId/xxxId；"
                + "详情页必须用 const recordId = computed(() => props.id || route.query.id || route.params.id || '')，禁止 route.query.reportId 等臆造键。"
                + "【standalone_form CRITICAL】必须有 <lc-form :id=\"recordId\">；禁止无 lc-form 的工作台详情壳（只读信息栏 + 仅 lc-relate-form-list）；"
                + "默认不要生成 lc-relate-form-list，仅当 W1 mapping.components 已规划该组件时才可在 lc-form 下方输出。"
                + "【工作流 CRITICAL】若 {module_comment} 含「是否已启用工作流：已启用」，详情页必须用 <lc-form>（工作流 Tabs/审核记录/流程图由 lc-form 内置，禁止手写假审批 UI）；"
                + "列表页须含 audit_status 列与送审/审核按钮。"
                + "输出完整 .vue 单文件，须含与本页需求匹配的 <style scoped>，不要 Markdown。";

        Map<String, String> fieldMapping = fieldMappingHelper.parseFieldMapping(w1Result);
        String w1OutputDigest = resolveW1OutputDigest(ctx, mapping);
        String sqlAggregateDigest = computeSqlAggregateDigest(ctx);
        String vueInputDigest = artifactFingerprintHelper.digestVueAggregateInput(
                w1OutputDigest, jsonText, sqlAggregateDigest);
        prepareVueArtifactForRun(ctx, vueInputDigest);

        StepResult<VueArtifact> cacheHit = tryReuseCachedVue(ctx, vueInputDigest, services, fieldMapping,
                source, mapping, startedAt, llmMetrics);
        if (cacheHit != null) {
            return cacheHit;
        }

        int maxAiRepair = Math.max(0, agentProperties.getWrite().getVueAiRepairMax());
        // attempt=0 首次生成；之后每次失败算 1 轮 AI 修复，最多 maxAiRepair 轮
        int attempt = 0;
        int aiRepairUsed = 0;
        String lastError = "";
        String lastFailedVueCode = "";
        String lastFullError = "";

        while (true) {
            if (attempt > 0) {
                if (aiRepairUsed >= maxAiRepair) {
                    break;
                }
                aiRepairUsed++;
                sseHelper.sendStepRetrying(ctx, StepResult.STEP_W3, aiRepairUsed,
                        "W3 AI 修复第 " + aiRepairUsed + "/" + maxAiRepair + " 轮");
            }

            String prompt = userPrompt;
            if (StringUtils.isNotEmpty(lastError)) {
                String compressed = LowcodeVueBuildErrorCompressor.compress(lastError, lastFailedVueCode);
                prompt += "\n\n【上次生成未通过校验，请根据以下错误信息修正】\n"
                        + compressed;
                if (lastError.contains("before initialization")) {
                    prompt += "\n⚠️ 修正指导：请确保在 `<script setup>` 中，所有对 `route` 或 `router` 成员的引用（如 `route.query` 等）必须**严格**位于其对应的变量声明语句（如 `const route = useRoute();` 或 `const router = useRouter();`）**之后**！禁止先引用后声明！";
                }
                if (lastError.contains("未在 sys_lc_model_table 中注册") && mapping != null
                        && StringUtils.isNotEmpty(mapping.getString("tableName"))) {
                    prompt += "\n⚠️ 修正指导：`table-name` / `tree-table-name` 必须填已在模型库注册的物理表名（可参考 `"
                            + mapping.getString("tableName")
                            + "`），禁止臆造表名或填字段名（如 reportyear/infotype）；字段应写在 tree-relation-field 或 default-query-params 中。";
                }
                if (lastError.contains("硬编码") && lastError.contains("mock")) {
                    prompt += "\n⚠️ 修正指导：禁止 `const xxx = ref([{...}])` 硬编码业务数组；"
                            + "必须写成 `const xxx = ref([])`，在 onMounted 中通过 getLcData / 数据服务加载；"
                            + "待办用 lc-todo-list，操作历史用 lc-audit-record。";
                }
            }
            AiGenerationResult generation = agentLlmClient.generateMeasured("write-w3-vue", systemPrompt, prompt, attempt);
            llmMetrics.accumulate(generation);
            String raw = generation.getContent();
            String vueCode = LowcodeVueTextUtil.cleanCodeBlock(raw);
            if (StringUtils.isEmpty(vueCode) || !vueCode.toLowerCase().contains("<template")) {
                lastFullError = "未返回有效 Vue 组件";
                lastError = lastFullError;
                lastFailedVueCode = StringUtils.isNotEmpty(vueCode) ? vueCode : raw;
                attempt++;
                continue;
            }

            // 确定性 AutoFix（优先于 AI 回灌）
            String template = LowcodeVueTextUtil.extractVueBlock(vueCode, "template");
            String script = LowcodeVueTextUtil.extractVueBlock(vueCode, "script");
            String style = LowcodeVueTextUtil.extractVueBlock(vueCode, "style");
            // template 规范化不依赖 script（如去掉 show-search=false）
            if (StringUtils.isNotEmpty(template)) {
                template = vueScriptFixer.normalizeTemplateFormBindings(template, source);
            }
            if (StringUtils.isNotEmpty(script)) {
                script = vueScriptFixer.normalizeGeneratedScript(script, template, null, null, jsonText, services, null, fieldMapping, source, null);
                script = LowcodeVueTextUtil.hoistRouteAndRouterSetup(script);
                script = LowcodeVueTextUtil.hoistPropsAndEmits(script);
                script = LowcodeVueTextUtil.hoistLateConstDeclarationsBeforeFirstUse(script);
                script = LowcodeVueTextUtil.finalizeQueryParamsBinding(script, template);
                // hoist/finalize 可能再注入声明，末尾再去重一次顶层重复 const
                script = LowcodeVueTextUtil.deduplicateConstDeclarations(script);

                StringBuilder sb = new StringBuilder();
                if (StringUtils.isNotEmpty(template)) {
                    sb.append("<template>\n").append(template).append("\n</template>\n\n");
                }
                sb.append("<script setup>\n").append(script).append("\n</script>\n");
                if (StringUtils.isNotEmpty(style)) {
                    sb.append("\n<style scoped>\n").append(style).append("\n</style>\n");
                }
                vueCode = sb.toString();
            } else if (StringUtils.isNotEmpty(template)) {
                StringBuilder sb = new StringBuilder();
                sb.append("<template>\n").append(template).append("\n</template>\n\n");
                if (StringUtils.isNotEmpty(style)) {
                    sb.append("\n<style scoped>\n").append(style).append("\n</style>\n");
                }
                vueCode = sb.toString();
            }

            // 按 W1 的 slot/label 兜底补齐业务区域标记，供页面优化识别
            vueCode = writeBlockMarkerHelper.ensureBusinessBlockMarkers(vueCode, mapping);
            // 单表白名单时，将误把列名写成 table-name 的情况确定性纠偏
            vueCode = vueCodeValidator.rewriteIllegalStaticTableNames(vueCode, mapping);
            // 硬编码 mock 数组 ref([{...}]) → ref([])，与 W3 门禁对齐
            vueCode = vueCodeValidator.rewriteHardcodedMockRefArrays(vueCode);
            // show-tree 时剥离外层空白侧栏占位（标记补齐后仍可能残留）
            vueCode = vueCodeValidator.stripEmptyOuterSidebarZonesWhenLcListShowTree(vueCode);

            String staticError = vueCodeValidator.validateGeneratedVue(
                    vueCode, services, fieldMapping, source, "", mapping);
            if (!LowcodeAgentConstants.VUE_VALIDATE_SUCCESS.equals(staticError)) {
                lastFullError = staticError;
                lastError = staticError;
                lastFailedVueCode = vueCode;
                attempt++;
                log.warn("Vue 静态校验未通过，错误原因: {}，准备 AI 修复 {}/{}",
                        staticError, aiRepairUsed + 1, maxAiRepair);
                sseHelper.sendProgress(ctx.getEmitter(), "warning", "Vue 静态校验未通过，正在重试...");
                continue;
            }

            sseHelper.sendProgress(ctx.getEmitter(), "info", "静态校验通过，正在进行 Vite dry-run...");
            String viteResult = buildServiceClient.validateVueSource(vueCode);
            if (!LowcodeBuildServiceClient.VALIDATE_SUCCESS.equals(viteResult)) {
                lastFullError = "Vite dry-run 失败：" + viteResult;
                lastError = lastFullError;
                lastFailedVueCode = vueCode;
                attempt++;
                continue;
            }

            // === 解包 + W4 优化：将顶层 lc-* 内联为可编辑源码，再按 W1 需求整理 ===
            if (agentProperties.getWrite().isAutoUnpackLcComponents()) {
                sseHelper.sendProgress(ctx.getEmitter(), "info", "正在解包 lc-* 组件为可编辑源码...");
                String unpackTableName = unpackMetadataHelper.resolveMainTableName(defaultTableName, vueCode);
                JSONObject tableMetadata = unpackMetadataHelper.buildTableMetadata(unpackTableName);
                LowcodeBuildServiceClient.UnpackResult unpackRes;
                try {
                    unpackRes = buildServiceClient.unpackComponents(vueCode, tableMetadata);
                } catch (Exception ue) {
                    lastFullError = "组件解包失败：" + ue.getMessage();
                    lastError = lastFullError;
                    lastFailedVueCode = vueCode;
                    attempt++;
                    continue;
                }
                if (!unpackRes.isSuccess()) {
                    lastFullError = "组件解包失败：" + unpackRes.getError();
                    lastError = lastFullError;
                    lastFailedVueCode = vueCode;
                    attempt++;
                    log.warn("组件解包失败，准备 AI 修复 {}/{}: {}", aiRepairUsed + 1, maxAiRepair, unpackRes.getError());
                    continue;
                }
                if (unpackRes.isUnpacked()) {
                    String unpackedCode = LowcodeVueTextUtil.rewriteRelativeVueComponentImports(
                            unpackRes.getVueSource());
                    String unpackVite = buildServiceClient.validateVueSource(unpackedCode);
                    if (!LowcodeBuildServiceClient.VALIDATE_SUCCESS.equals(unpackVite)) {
                        lastFullError = "解包后 Vite 校验失败：" + unpackVite;
                        lastError = lastFullError;
                        lastFailedVueCode = unpackedCode;
                        attempt++;
                        log.warn("解包后 Vite 校验未通过，准备 AI 修复 {}/{}: {}",
                                aiRepairUsed + 1, maxAiRepair, unpackVite);
                        continue;
                    }
                    if (agentProperties.getWrite().isPostUnpackOptimize()) {
                        unpackedCode = unpackOptimizeService.optimize(ctx, unpackedCode, w1Result, fieldMapping);
                    }
                    String finalizeTable = unpackMetadataHelper.resolveMainTableName(defaultTableName, unpackedCode);
                    JSONObject finalizeMeta = unpackMetadataHelper.buildTableMetadata(finalizeTable);
                    try {
                        LowcodeBuildServiceClient.UnpackResult fin =
                                buildServiceClient.finalizeStaticFields(unpackedCode, finalizeMeta);
                        if (fin.isSuccess() && fin.isUnpacked()) {
                            unpackedCode = fin.getVueSource();
                            sseHelper.sendProgress(ctx.getEmitter(), "info", "已对关联 form/list 字段做静态展开收尾");
                        } else if (!fin.isSuccess()) {
                            log.warn("静态字段收尾失败（保留当前源码）: {}", fin.getError());
                        } else {
                            log.warn("静态字段收尾未改写源码（main={} tables={} relateFields={}），请检查模型列是否可查",
                                    finalizeTable,
                                    finalizeMeta.getJSONObject("columns") != null
                                            ? finalizeMeta.getJSONObject("columns").size() : 0,
                                    finalizeMeta.getJSONArray("relateFields") != null
                                            ? finalizeMeta.getJSONArray("relateFields").size() : 0);
                        }
                    } catch (Exception fe) {
                        log.warn("静态字段收尾异常（保留当前源码）: {}", fe.getMessage());
                    }
                    vueCode = LowcodeVueTextUtil.rewriteRelativeVueComponentImports(unpackedCode);
                    vueCode = applyUnpackedListQueryMergeFix(vueCode);
                }
            }

            // 解包/优化可能改写源码，最终候选必须再次通过 dry-run；此处只产出候选，不落库/发布。
            String finalViteResult = buildServiceClient.validateVueSource(vueCode);
            if (!LowcodeBuildServiceClient.VALIDATE_SUCCESS.equals(finalViteResult)) {
                lastFullError = "最终候选 Vite dry-run 失败：" + finalViteResult;
                lastError = lastFullError;
                lastFailedVueCode = vueCode;
                attempt++;
                continue;
            }

            VueArtifact vueArtifact = new VueArtifact(vueCode);
            vueArtifact.setCompilePassed(true);
            vueArtifact.setCompileSummary("final Vite dry-run ok; pending transactional commit");
            vueArtifact.setProducerInputDigest(vueInputDigest);
            vueArtifact.setOutputDigest(artifactFingerprintHelper.digestText(vueCode));
            ctx.getArtifactStore().setVueArtifact(vueArtifact);
            long elapsed = System.currentTimeMillis() - startedAt;
            sseHelper.sendStepSucceeded(ctx, StepResult.STEP_W3, aiRepairUsed, elapsed, "W3 Vue 生成并编译通过");
            sseHelper.sendProgress(ctx.getEmitter(), "info", "Vite dry-run 门禁通过，等待最终事务提交！");
            StepResult<VueArtifact> succeeded = StepResult.succeeded(StepResult.STEP_W3, aiRepairUsed, vueArtifact);
            succeeded.setStartedAt(startedAt);
            AiLowcodeStepQualityLogWriter.applyLlmMeta(succeeded, llmMetrics);
            stepQualityLogWriter.recordStepOutcome(ctx, succeeded, llmMetrics, startedAt, null, null);
            return succeeded;
        }

        // 超限或致命失败：保留候选供人工处理
        retainFailedCandidate(ctx, lastFailedVueCode, lastFullError);
        long elapsed = System.currentTimeMillis() - startedAt;
        String userMsg = "Vue 页面生成失败：" + summarize(lastError);
        log.error("W3 Vue 生成失败: {}", lastFullError);
        sseHelper.sendStepFailed(ctx, StepResult.STEP_W3, aiRepairUsed, elapsed, userMsg);
        sseHelper.completeEmitter(ctx.getEmitter());
        StepResult<VueArtifact> failed = StepResult.retryableFailed(StepResult.STEP_W3, aiRepairUsed,
                com.huidiandian.ai.service.lowcode.pipeline.StepErrorType.VALIDATION_ERROR,
                null, lastFullError);
        failed.setStartedAt(startedAt);
        AiLowcodeStepQualityLogWriter.applyLlmMeta(failed, llmMetrics);
        stepQualityLogWriter.recordStepOutcome(ctx, failed, llmMetrics, startedAt, null, null);
        return failed;
    }

    private void retainFailedCandidate(LowcodeConversionContext ctx, String vueCode, String fullError) {
        if (StringUtils.isEmpty(vueCode)) {
            ctx.getArtifactStore().invalidateW3();
            return;
        }
        VueArtifact candidate = new VueArtifact(vueCode);
        candidate.setCompilePassed(false);
        candidate.setCompileSummary(StringUtils.isNotEmpty(fullError) ? fullError : "W3 failed");
        ctx.getArtifactStore().setVueArtifact(candidate);
        sseHelper.sendProgress(ctx.getEmitter(), "info",
                "已保留失败候选 Vue（未通过编译门禁），可人工审阅 ArtifactStore 中的候选源码。");
    }

    /**
     * 解包后兜底：getList/export 中空串 queryParams 不得覆盖 defaultQueryParams；
     * 并修复关联列表被掏空的 defaultQueryParams、误注入破损的 resetQuery、
     * 以及信息栏误用 getLcData('api_native_header_*')。
     */
    private String applyUnpackedListQueryMergeFix(String vueSource) {
        if (StringUtils.isEmpty(vueSource)) {
            return vueSource;
        }
        String result = vueSource;
        String script = LowcodeVueTextUtil.extractVueBlock(result, "script");
        if (StringUtils.isNotEmpty(script)) {
            String fixed = LowcodeVueTextUtil.repairGetListEmptyQueryOverride(script);
            if (!fixed.equals(script)) {
                result = LowcodeVueTextUtil.replaceVueBlockInner(result, "script", fixed);
            }
        }
        result = PageOptimizeResetCorrector.correct(result, null);
        result = PageOptimizeRelateQueryParamsCorrector.correct(result);
        result = PageOptimizeNativeHeaderCorrector.correct(result);
        return result;
    }

    private void prepareVueArtifactForRun(LowcodeConversionContext ctx, String vueInputDigest) {
        VueArtifact existing = ctx.getArtifactStore().getVueArtifact();
        if (existing == null) {
            return;
        }
        if (!LowcodeArtifactFingerprintHelper.matches(existing.getProducerInputDigest(), vueInputDigest)) {
            ctx.getArtifactStore().invalidateW3();
            return;
        }
        if (!existing.isCompilePassed()) {
            ctx.getArtifactStore().invalidateW3();
        }
    }

    private StepResult<VueArtifact> tryReuseCachedVue(LowcodeConversionContext ctx, String vueInputDigest,
            List<SysLcDataService> services, Map<String, String> fieldMapping, SysLcPageSource source,
            JSONObject mapping, long startedAt, StepLlmMetrics llmMetrics) {
        VueArtifact cached = ctx.getArtifactStore().getVueArtifact();
        if (!ctx.getArtifactStore().canReuseVue(cached, vueInputDigest)) {
            return null;
        }
        String vueCode = cached.getVueSource();
        if (StringUtils.isEmpty(vueCode)) {
            ctx.getArtifactStore().invalidateW3();
            return null;
        }
        sseHelper.sendProgress(ctx.getEmitter(), "info", "W3 输入未变，跳过 LLM，重新执行静态/Vite 门禁...");
        vueCode = vueCodeValidator.rewriteIllegalStaticTableNames(vueCode, mapping);
        vueCode = vueCodeValidator.rewriteHardcodedMockRefArrays(vueCode);
        String staticError = vueCodeValidator.validateGeneratedVue(
                vueCode, services, fieldMapping, source, "", mapping);
        if (!LowcodeAgentConstants.VUE_VALIDATE_SUCCESS.equals(staticError)) {
            ctx.getArtifactStore().invalidateW3();
            return null;
        }
        String viteResult = buildServiceClient.validateVueSource(vueCode);
        if (!LowcodeBuildServiceClient.VALIDATE_SUCCESS.equals(viteResult)) {
            ctx.getArtifactStore().invalidateW3();
            return null;
        }
        VueArtifact vueArtifact = new VueArtifact(vueCode);
        vueArtifact.setCompilePassed(true);
        vueArtifact.setCompileSummary("cache hit; static+Vite gates ok");
        vueArtifact.setProducerInputDigest(vueInputDigest);
        vueArtifact.setOutputDigest(artifactFingerprintHelper.digestText(vueCode));
        ctx.getArtifactStore().setVueArtifact(vueArtifact);
        long elapsed = System.currentTimeMillis() - startedAt;
        sseHelper.sendStepSucceeded(ctx, StepResult.STEP_W3, 0, elapsed, "W3 Vue 缓存命中并通过门禁");
        StepResult<VueArtifact> succeeded = StepResult.succeeded(StepResult.STEP_W3, 0, vueArtifact);
        succeeded.setStartedAt(startedAt);
        AiLowcodeStepQualityLogWriter.applyLlmMeta(succeeded, llmMetrics);
        stepQualityLogWriter.recordStepOutcome(ctx, succeeded, llmMetrics, startedAt, null, null);
        return succeeded;
    }

    private String resolveW1OutputDigest(LowcodeConversionContext ctx, JSONObject mapping) {
        if (mapping != null) {
            return artifactFingerprintHelper.digest(mapping);
        }
        MappingPlan plan = ctx.getArtifactStore().getMappingPlan();
        if (plan != null && LowcodeArtifactFingerprintHelper.isValidDigest(plan.getOutputDigest())) {
            return plan.getOutputDigest();
        }
        return "";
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

    private String summarize(String text) {
        if (StringUtils.isEmpty(text)) {
            return "未知错误";
        }
        String first = text.split("\\R", 2)[0];
        return first.length() > 200 ? first.substring(0, 200) + "…" : first;
    }

}
