package com.huidiandian.ai.service.lowcode;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.alibaba.fastjson2.JSON;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentStep0Result;
import com.huidiandian.ai.service.lowcode.helper.LowcodeConversionContext;
import com.huidiandian.ai.service.lowcode.helper.LowcodePrecheckResult;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;

/**
 * 低代码静态转动态转换流水线编排
 *
 * @author huidiandian
 */
@Service
public class LowcodeConversionPipeline {

    @Autowired
    private LowcodeAgentSseHelper sseHelper;

    @Autowired
    private SysLcDynamicPageService sysLcDynamicPageService;

    @Autowired
    private LowcodeAgentSessionManager sessionManager;

    @Autowired
    private LowcodeConversionPrecheckService precheckService;

    @Autowired
    private LowcodeAgentStep0Service step0Service;

    @Autowired
    private LowcodeAgentAnalysisStepService analysisStepService;

    @Autowired
    private LowcodeAgentFormBindingStepService formBindingStepService;

    @Autowired
    private LowcodeAgentSqlStepService sqlStepService;

    @Autowired
    private LowcodeAgentDataServiceStep dataServiceStep;

    @Autowired
    private LowcodeAgentScriptStepService scriptStepService;

    @Autowired
    private LowcodeAgentVueBuildService vueBuildService;

    public void execute(LowcodeConversionContext ctx) {
        abortIfCancelled(ctx);
        sseHelper.sendProgress(ctx.getEmitter(), "progress", "正在加载页面模板上下文...");
        SysLcPageSource source = sysLcDynamicPageService.selectSourceById(Long.valueOf(ctx.getVo().getTemplateId()));
        if (source == null) {
            sseHelper.sendProgress(ctx.getEmitter(), "error",
                    "未找到待转换的页面源码 (TemplateId: " + ctx.getVo().getTemplateId() + ")");
            sseHelper.completeEmitter(ctx.getEmitter());
            return;
        }
        ctx.setSource(source);
        hydrateSourceFromRequest(source, ctx);

        LowcodePrecheckResult precheck = precheckService.evaluateExistingConversion(ctx);
        if (!precheck.shouldContinue()) {
            sseHelper.completeEmitter(ctx.getEmitter());
            return;
        }

        LowcodeAgentStep0Result step0Result = step0Service.runIfNeeded(ctx);
        ctx.setSource(sysLcDynamicPageService.selectSourceById(source.getId()));
        abortIfCancelled(ctx);

        String step11Result;
        String step12Result;
        List<SysLcDataService> services;
        if (step0Result.isApiFirstCompleted()) {
            step11Result = step0Result.getStep11Result();
            step12Result = step0Result.getStep12Result();
            services = step0Result.getServices();
            // API 优先路径：确定主步骤为 3：1.1b 布局 + 2.2 Script + 3 Template
            ctx.setTotalSteps(3);
            ctx.resetStepCounter(0);
            sseHelper.sendProgress(ctx.getEmitter(), "info",
                    "API 优先生成已完成分析/SQL/JSON，进入区域布局与 Script 阶段。");
            // 0d 仅产出布局骨架，需对其执行 1.1b 解析出页面布局，供后续平台注入表单/默认列表组件
            formBindingStepService.run(ctx, step11Result);
            abortIfCancelled(ctx);
        } else {
            // 标准流程：7 个主步骤
            ctx.setTotalSteps(7);
            step11Result = analysisStepService.run(ctx);
            if (step11Result == null) {
                return;
            }
            abortIfCancelled(ctx);
            formBindingStepService.run(ctx, step11Result);
            abortIfCancelled(ctx);
            step12Result = sqlStepService.run(ctx, step11Result);
            if (step12Result == null) {
                return;
            }
            abortIfCancelled(ctx);
            services = dataServiceStep.run(ctx, step12Result);
        }
        abortIfCancelled(ctx);
        String jsonText = services.isEmpty() ? "[]" : JSON.toJSONString(services);

        String step21Result = scriptStepService.runBaseScript(ctx, jsonText, step11Result);
        if (!vueBuildService.run(ctx, step11Result, step12Result, step21Result, jsonText, services)) {
            return;
        }

        if (!services.isEmpty()) {
            jsonText = JSON.toJSONString(services);
        }
        dataServiceStep.persist(ctx, services);

        sseHelper.sendProgress(ctx.getEmitter(), "success", "智能一键转换全部成功！");
        sseHelper.completeEmitter(ctx.getEmitter());
    }

    private void abortIfCancelled(LowcodeConversionContext ctx) {
        if (sessionManager.isCancelled(ctx.getSessionId())) {
            sseHelper.completeEmitter(ctx.getEmitter());
            throw new ServiceException("转换已取消");
        }
    }

    /**
     * 将请求参数中的子系统/模型信息补全到页面 source，确保字段白名单与提示词附录 B 使用同一 nodeId 数据源。
     */
    private void hydrateSourceFromRequest(SysLcPageSource source, LowcodeConversionContext ctx) {
        if (source == null || ctx == null || ctx.getVo() == null) {
            return;
        }
        if (source.getPageCategory() == null && StringUtils.isNotEmpty(ctx.getVo().getPageCategory())) {
            source.setPageCategory(Long.valueOf(ctx.getVo().getPageCategory()));
        }
        if (source.getModelId() == null && StringUtils.isNotEmpty(ctx.getVo().getModelId())) {
            source.setModelId(Long.valueOf(ctx.getVo().getModelId()));
        }
    }
}
