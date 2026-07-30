package com.huidiandian.ai.service.lowcode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.adapter.AiGenerationResult;
import com.huidiandian.ai.domain.vo.PromptReqVo;
import com.huidiandian.ai.service.IPromptService;
import com.huidiandian.ai.service.lowcode.helper.AiLowcodeStepQualityLogWriter;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentPromptFactory;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAnalysisValidator;
import com.huidiandian.ai.service.lowcode.helper.LowcodeArtifactFingerprintHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeComponentDocHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeConversionContext;
import com.huidiandian.ai.service.lowcode.helper.LowcodePageContextHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodePageFieldHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodePromptVersionHelper;
import com.huidiandian.ai.service.lowcode.helper.StepLlmMetrics;
import com.huidiandian.ai.service.lowcode.pipeline.MappingPlan;
import com.huidiandian.ai.service.lowcode.pipeline.StepErrorType;
import com.huidiandian.ai.service.lowcode.pipeline.StepResult;
import com.huidiandian.ai.service.lowcode.pipeline.ValidationIssue;
import com.huidiandian.ai.service.lowcode.pipeline.ValidationResult;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * 一键编写 W1：基于页面设计说明规划组件编排（不扫描已有 Vue）。
 * <p>
 * 阶段 1a：解析 mapping_json → 硬校验 → 结构化回灌 → 有界重试，返回 StepResult&lt;MappingPlan&gt;。
 */
@Service
public class LowcodeWritePlanStepService {

    private static final Logger log = LoggerFactory.getLogger(LowcodeWritePlanStepService.class);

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
    private LowcodeComponentDocHelper componentDocHelper;

    @Autowired
    private LowcodePageContextHelper pageContextHelper;

    @Autowired
    private LowcodePageFieldHelper pageFieldHelper;

    @Autowired
    private LowcodePromptVersionHelper promptVersionHelper;

    @Autowired
    private AiLowcodeStepQualityLogWriter stepQualityLogWriter;

    @Autowired
    private LowcodeArtifactFingerprintHelper artifactFingerprintHelper;

    /**
     * 执行 W1，成功返回含 analysis + mapping_json 的文本；失败返回 null。
     * <p>
     * 保留 String 返回以兼容现有流水线；内部已使用 {@link StepResult}。
     */
    public String run(LowcodeConversionContext ctx) {
        StepResult<MappingPlan> stepResult = runAsStep(ctx);
        if (stepResult == null || !stepResult.isSucceeded() || stepResult.getOutput() == null) {
            return null;
        }
        return stepResult.getOutput().getRawText();
    }

    /**
     * W1 统一步骤入口：返回 StepResult&lt;MappingPlan&gt;。
     */
    public StepResult<MappingPlan> runAsStep(LowcodeConversionContext ctx) {
        long startedAt = System.currentTimeMillis();
        String promptId = LowcodeAgentConstants.PROMPT_ID_WRITE_W1;
        StepLlmMetrics llmMetrics = new StepLlmMetrics();
        llmMetrics.bindPrompt(promptId, promptVersionHelper.resolvePromptVersion(promptId));

        SysLcPageSource source = ctx.getSource();
        if (source == null || StringUtils.isEmpty(source.getPageDescription())) {
            String msg = "页面设计说明为空，无法执行一键编写。请先填写需求方案。";
            sseHelper.sendStepFailed(ctx, StepResult.STEP_W1, 0, 0L, msg);
            sseHelper.completeEmitter(ctx.getEmitter());
            StepResult<MappingPlan> fatal = StepResult.fatalFailed(StepResult.STEP_W1, 0,
                    "页面设计说明为空");
            fatal.setStartedAt(startedAt);
            stepQualityLogWriter.recordStepOutcome(ctx, fatal, llmMetrics, startedAt, null, null);
            return fatal;
        }

        String stepLabel = ctx.nextStepLabel() + " 正在分析页面设计说明，规划低代码组件编排...";
        sseHelper.sendStepStarted(ctx, StepResult.STEP_W1, stepLabel);

        PromptReqVo req = promptFactory.build(LowcodeAgentConstants.PROMPT_ID_WRITE_W1, ctx.getVo(), source);
        String baseUserPrompt = promptService.prompt(req);
        // 动态拼接 lc 自定义组件文档（来自 sys_lc_component 表管理）
        baseUserPrompt = baseUserPrompt.replace("{lc_component_docs}", componentDocHelper.getWritePipelineComponentDocs());

        String systemPrompt = "你是低代码页面编排专家。当前任务属于「AI一键编写 / 低代码一键编写」流水线，必须按 lc-* 组件编排，禁止按静态演示页（纯 el-table/假数据、不写自定义组件）规划。"
                + "仅依据页面设计说明与物理表结构规划 lc-* 组件组合方案。"
                + "禁止输出 Vue/HTML/SQL 代码。"
                + "必须在 <analysis> 后输出 <mapping_json>，含 pageType、layoutShell、layoutNotes、layoutZones、visualStyle、components、services、zoneTableMappings 字段。"
                + "需绑表分区必须输出 tableResolved/requiredFields/candidates/warnReason；附录 B 无匹配表时 tableResolved=false 且禁止用无关表顶替。"
                + "字段英文名必须逐字来自附录 B 白名单，禁止想象生成；部门字段须规划关联 sys_dept，"
                + "级联/下拉/单选/复选中**已启用远程数据源**（optionType=remote）的字段须规划关联 sys_category_tree 并写入 categoryTypes；"
                + "optionType=text 的字段禁止写入 categoryTypes、禁止规划 JOIN 分类树。"
                + "layoutNotes/layoutZones/visualStyle 必须从页面设计说明提取本页专属结构与视觉意图，禁止输出泛化模板描述。"
                + "每个 layoutZones/components/nativeBlocks 必须有稳定 slot（[a-z0-9_]+）与中文 label，供下游 LC_BLOCK 标注与页面优化识别。"
                + "【classic_list 左树 CRITICAL】需要左树筛选时，树由 lc-list 的 show-tree/tree-* props 承载；"
                + "禁止在 layoutZones/nativeBlocks 再规划 left_tree/left_nav/side_tree 等外置侧栏区（下游会生成空壳占位）。"
                + "【详情≠工作台 CRITICAL】data_detail/flow_audit → pageType 必须 standalone_form；"
                + "禁止规划为 portal/master_detail 工作台；components 必须含 lc-form（主表单）；"
                + "standalone_form / 普通详情页默认只规划 lc-form，禁止规划 lc-relate-form-list；"
                + "禁止因主表存在关联字段、或自行发明「关联模块页签/关联模块」分区而挂 lc-relate-form-list；"
                + "仅当设计说明原文明确写出「关联子表/子模块页签/模块导航/lc-relate-form-list」时，才可在 lc-form 下方附属一个；"
                + "lc-relate-form-list 默认留给 master_detail/工作台；"
                + "禁止「仅上方只读信息栏+模块 Tab、无 lc-form」的工作台详情壳。"
                + "若设计说明写明静态页面，仍须映射为等价 lc-* 实现。";
        if (source.getPageFunctionType() != null) {
            systemPrompt += "当前页面功能类型已确定为："
                    + pageContextHelper.resolvePageTypeLabel(source, "")
                    + "，mapping_json.pageType 必须与该类型一致（classic_list / master_detail / standalone_form / portal 之一）。";
        }

        int retry = 0;
        String lastError = "";
        ValidationResult lastValidation = null;
        while (retry <= retryPolicy.getMaxRetry()) {
            String userPrompt = baseUserPrompt;
            if (retry > 0) {
                userPrompt = appendRetryFeedback(baseUserPrompt, lastError, lastValidation, source, ctx);
                sseHelper.sendStepRetrying(ctx, StepResult.STEP_W1, retry,
                        "W1 第 " + retry + " 次回灌重试");
                sseHelper.sendProgress(ctx.getEmitter(), "progress",
                        "正在调用大模型修正 mapping_json，请稍候…");
            }

            AiGenerationResult generation = agentLlmClient.generateMeasured(
                    "write-w1-plan", systemPrompt, userPrompt, retry);
            llmMetrics.accumulate(generation);
            String result = generation.getContent();
            result = analysisValidator.ensureAnalysisWithMappingJson(result, source);
            result = analysisValidator.correctWritePageTypeFromMetadata(result, source);
            result = analysisValidator.correctWriteClassicListExternalTreeZones(result);
            JSONObject mapping = analysisValidator.extractMappingJson(result);
            if (mapping == null) {
                lastError = "W1 未输出有效的 <mapping_json> 块";
                lastValidation = ValidationResult.fail(java.util.List.of(
                        ValidationIssue.of("MISSING_REQUIRED_FIELD", "mapping_json",
                                "必须输出 <mapping_json>...</mapping_json>",
                                "只修改 mapping_json 中相关字段，不要重写其它部分")));
                ctx.getArtifactStore().setLastValidation(lastValidation);
                retry++;
                continue;
            }

            ValidationResult validation = analysisValidator.validateWriteMapping(mapping, source, ctx.getVo());
            ctx.getArtifactStore().setLastValidation(validation);
            if (!validation.isValid()) {
                lastValidation = validation;
                lastError = validation.toRetryFeedback(
                        "W1 硬校验未通过，请只修正 mapping_json 中相关字段，不要重写其它部分");
                sseHelper.sendProgress(ctx.getEmitter(), "info",
                        truncateForUser(validation.toUserSummary(
                                "W1 硬校验未通过（第 " + (retry + 1) + " 次），准备回灌重试", 2), 400));
                retry++;
                continue;
            }

            MappingPlan previousPlan = ctx.getArtifactStore().getMappingPlan();
            String previousOutputDigest = previousPlan != null ? previousPlan.getOutputDigest() : null;
            MappingPlan plan = new MappingPlan(result, mapping);
            plan.setProducerInputDigest(computeW1ProducerInputDigest(ctx, source));
            plan.setOutputDigest(artifactFingerprintHelper.digest(mapping));
            ctx.getArtifactStore().setMappingPlan(plan);
            ctx.getArtifactStore().invalidateDownstreamOfW1(previousOutputDigest, plan.getOutputDigest());
            long elapsed = System.currentTimeMillis() - startedAt;
            StepResult<MappingPlan> succeeded = StepResult.succeeded(StepResult.STEP_W1, retry, plan);
            succeeded.setStartedAt(startedAt);
            succeeded.setSummary("pageType=" + plan.getPageType());
            AiLowcodeStepQualityLogWriter.applyLlmMeta(succeeded, llmMetrics);
            stepQualityLogWriter.recordStepOutcome(ctx, succeeded, llmMetrics, startedAt, null, null);
            sseHelper.sendStepSucceeded(ctx, StepResult.STEP_W1, retry, elapsed,
                    "W1 通过，pageType=" + plan.getPageType());
            // 不向 SSE 推送完整 analysis（可达数十 KB～上百 KB），避免撑爆前端按行解析，
            // 导致后续 confirm_zone_mapping 事件丢失、分区确认框不弹出。
            sseHelper.sendProgress(ctx.getEmitter(), "analysis",
                    "W1 mapping 已生成（pageType=" + plan.getPageType() + "，全文不经 SSE 下发）");
            return succeeded;
        }

        long elapsed = System.currentTimeMillis() - startedAt;
        String userMsg = "页面编排分析失败：" + summarizeFailureForUser(lastValidation, lastError);
        log.error("W1 编排失败: {}", lastError);
        sseHelper.sendStepFailed(ctx, StepResult.STEP_W1, retry, elapsed, userMsg);
        sseHelper.completeEmitter(ctx.getEmitter());
        StepResult<MappingPlan> failed = StepResult.retryableFailed(StepResult.STEP_W1, retry,
                StepErrorType.VALIDATION_ERROR,
                lastValidation != null ? lastValidation.getErrors() : null,
                lastError);
        failed.setStartedAt(startedAt);
        AiLowcodeStepQualityLogWriter.applyLlmMeta(failed, llmMetrics);
        stepQualityLogWriter.recordStepOutcome(ctx, failed, llmMetrics, startedAt, null, null);
        return failed;
    }

    private String appendRetryFeedback(String baseUserPrompt, String lastError, ValidationResult lastValidation,
            SysLcPageSource source, LowcodeConversionContext ctx) {
        StringBuilder sb = new StringBuilder(baseUserPrompt);
        sb.append("\n\n");
        if (lastValidation != null && !lastValidation.isValid()) {
            sb.append(lastValidation.toRetryFeedback(
                    "W1 硬校验未通过，请只修正 mapping_json 中相关字段，不要重写其它部分"));
        } else if (StringUtils.isNotEmpty(lastError)) {
            sb.append("【上次输出未通过校验，请修正后重新输出完整的 <analysis> 和 <mapping_json>】\n")
                    .append(lastError).append("\n");
        }
        String enhancement = pageFieldHelper.buildAnalysisRetryEnhancement(source, ctx.getVo(), null);
        if (StringUtils.isNotEmpty(enhancement)) {
            sb.append(enhancement);
        }
        return sb.toString();
    }

    /**
     * 最终失败时优先展示结构化校验项，避免只露出回灌标题「请只修正 mapping_json…」。
     */
    private String summarizeFailureForUser(ValidationResult lastValidation, String lastError) {
        if (lastValidation != null && !lastValidation.isValid() && !lastValidation.getErrors().isEmpty()) {
            return truncateForUser(lastValidation.toUserSummary("W1 硬校验未通过", 3), 500);
        }
        return summarizeForUser(lastError);
    }

    private String summarizeForUser(String lastError) {
        if (StringUtils.isEmpty(lastError)) {
            return "未知错误";
        }
        // SSE 展示用短摘要，避免把整段回灌提示刷到前端
        String firstLine = lastError.split("\\R", 2)[0];
        return truncateForUser(firstLine, 200);
    }

    private static String truncateForUser(String text, int maxLen) {
        if (text == null || text.isEmpty()) {
            return "未知错误";
        }
        if (text.length() <= maxLen) {
            return text;
        }
        return text.substring(0, maxLen) + "…";
    }

    /**
     * 判断 W1 方案是否包含需要自定义 SQL 的 stats/chart 服务。
     */
    public boolean needsStatsChartSql(String w1Result) {
        JSONObject mapping = analysisValidator.extractMappingJson(w1Result);
        if (mapping == null) {
            return false;
        }
        JSONArray services = mapping.getJSONArray("services");
        return services != null && !services.isEmpty();
    }

    private String computeW1ProducerInputDigest(LowcodeConversionContext ctx, SysLcPageSource source) {
        java.util.Map<String, Object> payload = new java.util.LinkedHashMap<>();
        java.util.Map<String, Object> w0 = ctx.getArtifactStore().getW0Input();
        if (w0 != null) {
            payload.putAll(w0);
        }
        if (source != null && StringUtils.isNotEmpty(source.getPageDescription())) {
            payload.put("pageDescriptionDigest",
                    artifactFingerprintHelper.digestText(source.getPageDescription()));
        }
        if (ctx.getVo() != null) {
            payload.put("templateId", ctx.getVo().getTemplateId());
            payload.put("pageCategory", ctx.getVo().getPageCategory());
            payload.put("modelId", ctx.getVo().getModelId());
        }
        return artifactFingerprintHelper.digest(payload);
    }
}
