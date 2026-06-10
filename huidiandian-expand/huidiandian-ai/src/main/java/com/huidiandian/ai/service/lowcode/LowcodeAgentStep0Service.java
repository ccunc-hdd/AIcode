package com.huidiandian.ai.service.lowcode;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.huidiandian.ai.adapter.DeepSeekAiAdapter;
import com.huidiandian.ai.domain.vo.PromptReqVo;
import com.huidiandian.ai.service.IPromptService;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentPromptFactory;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentStep0Result;
import com.huidiandian.ai.service.lowcode.helper.LowcodeConversionContext;
import com.huidiandian.ai.service.lowcode.helper.LowcodePageContextHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodePromptContextInjector;
import com.huidiandian.ai.service.lowcode.helper.LowcodeStaticPageQualityChecker;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueTextUtil;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;

import java.util.List;

/**
 * 低代码 Agent 步骤 0：静态页预检与 API 优先生成
 *
 * @author huidiandian
 */
@Service
public class LowcodeAgentStep0Service {

    @Autowired
    private LowcodeAgentSseHelper sseHelper;

    @Autowired
    private LowcodeStaticPageQualityChecker staticPageQualityChecker;

    @Autowired
    private LowcodeAgentAnalysisStepService analysisStepService;

    @Autowired
    private LowcodeAgentSqlStepService sqlStepService;

    @Autowired
    private LowcodeAgentDataServiceStep dataServiceStep;

    @Autowired
    private IPromptService promptService;

    @Autowired
    private DeepSeekAiAdapter deepSeekAiAdapter;

    @Autowired
    private LowcodeAgentPromptFactory promptFactory;

    @Autowired
    private LowcodePageContextHelper pageContextHelper;

    @Autowired
    private LowcodePromptContextInjector promptContextInjector;

    @Autowired
    private SysLcDynamicPageService sysLcDynamicPageService;

    @Autowired
    private LowcodeAgentSessionManager sessionManager;

    @Value("${ai.deepseek.model:deepseek-v4-pro}")
    private String modelName;

    public LowcodeAgentStep0Result runIfNeeded(LowcodeConversionContext ctx) {
        SysLcPageSource source = ctx.getSource();
        LowcodeStaticPageQualityChecker.QualityResult quality = staticPageQualityChecker
                .evaluate(source, source.getVueSource());
        if (!quality.isNeedsRegeneration()) {
            sseHelper.sendProgress(ctx.getEmitter(), "info", "静态页预检通过，使用现有页面源码进行转换。");
            return LowcodeAgentStep0Result.passed();
        }

        sseHelper.sendProgress(ctx.getEmitter(), "progress", "[0/7] 静态页预检未通过，启动 API 优先生成流程...");
        sseHelper.sendProgress(ctx.getEmitter(), "warning", "预检提示：" + String.join("；", quality.getIssues()));
        if (StringUtils.isEmpty(source.getPageDescription())) {
            sseHelper.sendProgress(ctx.getEmitter(), "warning",
                    "页面需求分析为空，API 优先生成将主要依赖模块元数据，建议完善需求分析后重试。");
        }

        sseHelper.sendProgress(ctx.getEmitter(), "progress", "[0a/7] 基于页面需求分析字段与区块...");
        String step11Result = analysisStepService.runForDescription(ctx);
        if (step11Result == null) {
            throw new ServiceException("API 优先生成：字段映射分析失败");
        }
        abortIfCancelled(ctx);

        sseHelper.sendProgress(ctx.getEmitter(), "progress", "[0b/7] 正在设计 SQL 并执行 Dry-run...");
        String step12Result = sqlStepService.run(ctx, step11Result, "[0b/7]");
        if (step12Result == null) {
            throw new ServiceException("API 优先生成：SQL 设计失败");
        }
        abortIfCancelled(ctx);

        sseHelper.sendProgress(ctx.getEmitter(), "progress", "[0c/7] 正在生成数据服务 JSON 配置...");
        List<SysLcDataService> services = dataServiceStep.run(ctx, step12Result, "[0c/7]");
        abortIfCancelled(ctx);

        sseHelper.sendProgress(ctx.getEmitter(), "progress", "[0d/7] 正在生成布局骨架页面（组件由平台注入）...");
        String dynamicVue = generateDynamicVue(ctx, step11Result, services);

        source.setVueSource(dynamicVue);
        sysLcDynamicPageService.saveSource(source);
        sseHelper.sendProgress(ctx.getEmitter(), "dynamicPage", dynamicVue);
        sseHelper.sendProgress(ctx.getEmitter(), "info", "API 优先生成页面已保存，继续执行 Script 补全与编译。");
        return LowcodeAgentStep0Result.apiFirst(step11Result, step12Result, services);
    }

    private String generateDynamicVue(LowcodeConversionContext ctx, String step11Result,
            List<SysLcDataService> services) {
        String jsonText = services.isEmpty() ? "[]" : com.alibaba.fastjson2.JSON.toJSONString(services);
        PromptReqVo step0dReq = promptFactory.build(LowcodeAgentConstants.PROMPT_ID_AGENT_0D, ctx.getVo());
        String step0dPrompt = promptService.prompt(step0dReq);
        step0dPrompt = step0dPrompt.replace("{generated_json_config}", jsonText)
                .replace("[请在此处粘贴阶段1.1生成的分析与映射结果]", step11Result)
                .replace(LowcodeAgentConstants.STEP11_PLACEHOLDER_A, step11Result)
                .replace(LowcodeAgentConstants.STEP11_PLACEHOLDER_B, step11Result);
        step0dPrompt = pageContextHelper.injectAnalysisResult(step0dPrompt, step11Result);
        step0dPrompt += promptContextInjector.buildScriptStepEnhancement(ctx.getSource(), "", step11Result,
                pageContextHelper.resolveFormPagePath(ctx.getSource()));

        String step0dResult = deepSeekAiAdapter.generateText(
                "你是页面布局骨架专家。只生成区域布局骨架：表单字段用 <!-- SFC_FIELD:物理列名 --> 空壳、"
                        + "列表用 <!-- SFC_DEFAULT_LIST --> 占位，禁止手写 el-input/el-select/el-table-column/RelatedField 等组件；"
                        + "禁止 Mock 本地数组，字段名使用物理下划线列名；所有动态区加 LC_DYNAMIC 注释与 data-lc-* 属性；"
                        + "只输出完整 Vue 代码。",
                step0dPrompt,
                modelName);

        String cleanedVue = LowcodeVueTextUtil.cleanCodeBlock(step0dResult);
        String cleanedVueLower = cleanedVue == null ? "" : cleanedVue.toLowerCase();
        if (StringUtils.isEmpty(cleanedVue) || !cleanedVueLower.contains("<template")
                || !cleanedVueLower.contains("<script")) {
            sseHelper.sendProgress(ctx.getEmitter(), "error",
                    "API 优先生成失败：AI 未返回有效 Vue 组件代码（缺少 template 或 script 代码块）");
            sseHelper.completeEmitter(ctx.getEmitter());
            throw new ServiceException("API 优先生成失败");
        }
        return cleanedVue;
    }

    private void abortIfCancelled(LowcodeConversionContext ctx) {
        if (sessionManager.isCancelled(ctx.getSessionId())) {
            sseHelper.completeEmitter(ctx.getEmitter());
            throw new ServiceException("转换已取消");
        }
    }
}
