package com.huidiandian.ai.service.lowcode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.huidiandian.ai.domain.vo.PromptReqVo;
import com.huidiandian.ai.service.IPromptService;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentPromptFactory;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAnalysisValidator;
import com.huidiandian.ai.service.lowcode.helper.LowcodeConversionContext;
import com.huidiandian.ai.service.lowcode.helper.LowcodePageFieldHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodePromptContextInjector;
import com.huidiandian.ai.service.lowcode.helper.LowcodeTabContextHelper;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * 低代码 Agent 步骤 1.1：字段映射分析
 *
 * @author huidiandian
 */
@Service
public class LowcodeAgentAnalysisStepService {

    private static final Logger log = LoggerFactory.getLogger(LowcodeAgentAnalysisStepService.class);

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
    private LowcodePageFieldHelper pageFieldHelper;

    @Autowired
    private LowcodeTabContextHelper tabContextHelper;

    @Autowired
    private LowcodeAnalysisValidator analysisValidator;

    @Autowired
    private LowcodePromptContextInjector promptContextInjector;

    /**
     * @return 分析结果；校验失败且达重试上限时返回 null（流水线应终止）
     */
    public String run(LowcodeConversionContext ctx) {
        SysLcPageSource source = ctx.getSource();
        sseHelper.sendProgress(ctx.getEmitter(), "progress", ctx.nextStepLabel() + " 扫描页面，分析数据字段映射中...");
        PromptReqVo step11Req = promptFactory.build(LowcodeAgentConstants.PROMPT_ID_AGENT_11, ctx.getVo(), source);
        String step11Prompt = promptService.prompt(step11Req);
        step11Prompt = pageFieldHelper.enhanceAnalysisPromptForPhysicalPage(step11Prompt, source,
                source != null ? source.getVueSource() : null, ctx.getVo());
        step11Prompt += tabContextHelper.buildTabConversionHint(source.getVueSource());
        step11Prompt += promptContextInjector.buildAnalysisEnhancement(source, source.getVueSource());

        String systemPrompt = "你是一个高级系统设计专家 + 业务架构师 + 数据库 DBA，请根据规范生成字段映射分析报告。"
                + "若页面含多个 el-tab-pane 标签页，必须为每个标签页单独分析数据区块与接口方案，禁止只分析第一个标签页。"
                + "分析完成后必须在 <analysis> 围栏之后紧跟输出 <mapping_json> 结构化 JSON，格式见任务说明第 4 节。"
                + "mapping_json 必须包含 pageType、listAliasMappings、refreshPlan 字段。";

        return executeWithValidation(ctx, source, step11Prompt, systemPrompt, "analysis", null, true);
    }

    /**
     * 无静态页源码时，基于页面需求描述做字段/区块分析（步骤 0a，复用 1.1 prompt）
     *
     * @return 分析结果；失败返回 null
     */
    public String runForDescription(LowcodeConversionContext ctx) {
        SysLcPageSource source = ctx.getSource();
        PromptReqVo step11Req = promptFactory.build(LowcodeAgentConstants.PROMPT_ID_AGENT_11, ctx.getVo(), source);
        String step11Prompt = promptService.prompt(step11Req);
        step11Prompt = enhanceAnalysisPromptForNoStaticPage(step11Prompt, source);
        step11Prompt = pageFieldHelper.enhanceAnalysisPromptForPhysicalPage(step11Prompt, source, source.getVueSource(), ctx.getVo());
        step11Prompt += promptContextInjector.buildAnalysisEnhancement(source, source.getVueSource());

        String systemPrompt = "你是一个高级系统设计专家 + 业务架构师 + 数据库 DBA。"
                + "当前页面无有效静态 Vue 源码，请仅依据页面设计说明与物理表结构规划字段映射与数据服务方案。"
                + "分析完成后必须在 <analysis> 围栏之后紧跟输出 <mapping_json> 结构化 JSON。"
                + "mapping_json 必须包含 pageType、listAliasMappings、refreshPlan 字段。";

        return executeWithValidation(ctx, source, step11Prompt, systemPrompt, "step0Analysis", "API 优先生成：字段区块分析完成。", false);
    }

    private String executeWithValidation(LowcodeConversionContext ctx, SysLcPageSource source, String step11Prompt,
            String systemPrompt, String sseEventKey, String successInfo, boolean allowApiFirstFallback) {
        int step11Retry = 0;
        String step11Result = "";
        String step11ErrorContext = "";
        String validationError = null;

        int maxRetry = retryPolicy.getMaxRetry();
        while (step11Retry < maxRetry) {
            String userPrompt = step11Prompt;
            if (step11Retry > 0) {
                userPrompt += "\n\n【系统提醒：上一次分析报告校验未通过，请根据以下问题重新输出完整的 <analysis> 和 <mapping_json>】\n"
                        + step11ErrorContext
                        + pageFieldHelper.buildAnalysisRetryEnhancement(source, ctx.getVo(), step11Prompt);
            }
            step11Result = agentLlmClient.generate("step-1.1-analysis", systemPrompt, userPrompt, step11Retry);
            step11Result = analysisValidator.ensureAnalysisWithMappingJson(step11Result, source);
            step11Result = analysisValidator.applyNormalizedMappingJson(step11Result, source, step11Prompt, ctx.getVo());
            validationError = analysisValidator.validate(step11Result, source, step11Prompt, ctx.getVo());
            if (validationError == null) {
                break;
            }
            if (allowApiFirstFallback && canFallbackToApiFirst(source)
                    && (analysisValidator.isFieldMappingRatioError(validationError)
                            || analysisValidator.isUnregisteredTableError(validationError))) {
                sseHelper.sendProgress(ctx.getEmitter(), "warning",
                        "静态页 Mock 字段与物理表严重脱节，自动切换 API 优先生成...");
                return runForDescription(ctx);
            }
            step11ErrorContext = validationError;
            step11Retry++;
            log.warn("步骤 1.1 分析校验失败，重试次数: {}, 错误: {}", step11Retry, step11ErrorContext);
            if (step11Retry < maxRetry) {
                sseHelper.sendProgress(ctx.getEmitter(), "warning",
                        "字段映射分析校验未通过，正在进行第 " + step11Retry + " 次自动修正...");
            }
        }

        if (validationError != null) {
            sseHelper.sendProgress(ctx.getEmitter(), "error",
                    "字段映射分析失败（已重试 " + maxRetry + " 次）：" + validationError);
            sseHelper.completeEmitter(ctx.getEmitter());
            return null;
        }

        sseHelper.sendProgress(ctx.getEmitter(), sseEventKey, step11Result);
        if ("analysis".equals(sseEventKey)) {
            sseHelper.sendProgress(ctx.getEmitter(), "analysis", step11Result);
        }
        sseHelper.sendProgress(ctx.getEmitter(), "info",
                StringUtils.isNotEmpty(successInfo) ? successInfo : "字段映射分析完成！");
        return step11Result;
    }

    private String enhanceAnalysisPromptForNoStaticPage(String step11Prompt, SysLcPageSource source) {
        if (StringUtils.isEmpty(step11Prompt)) {
            return step11Prompt;
        }
        String enhanced = step11Prompt.replace("附录 C：现有 Vue 源文件",
                "附录 C：现有 Vue 源文件（无有效源码，请忽略 Mock 扫描，直接依据附录 A 设计说明推断区块）");
        if (StringUtils.isEmpty(source.getVueSource())) {
            enhanced = enhanced.replace("附录 C：现有 Vue 源文件（无有效源码，请忽略 Mock 扫描，直接依据附录 A 设计说明推断区块）",
                    "附录 C：现有 Vue 源文件（空，请忽略 Mock 扫描，直接依据附录 A 页面设计说明推断区块）");
        }
        return enhanced + "\n\n【重要】当前页面无有效静态 Vue 源码。"
                + "附录 A `{target_template_description}` 仅含业务需求与布局，**不含数据库字段**。"
                + "全部物理列名**必须且只能**来自附录 B（`{target_node_modules_columns_columnNames}` 已渲染为字段明细）；"
                + "请语义对照附录 B 的中文注释选取 `[column_name]` 填入 fieldMappings，禁止自行发明列名。";
    }

    private boolean canFallbackToApiFirst(SysLcPageSource source) {
        if (source == null) {
            return false;
        }
        if (StringUtils.isNotEmpty(source.getPageDescription())) {
            return true;
        }
        return pageFieldHelper.isPortalWorkbenchPage(source, null,
                source.getVueSource() != null ? source.getVueSource() : "");
    }
}
