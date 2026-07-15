package com.huidiandian.ai.service.lowcode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeConversionContext;
import com.huidiandian.ai.service.lowcode.helper.LowcodeDataServiceHelper;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;

/**
 * 一键编写流水线（3 步）：编排 → 统计图表 SQL（可选）→ Vue 生成编译。
 * 不读取、不替换已有 Vue 静态页。
 */
@Service
public class LowcodeWritePipeline {

    @Autowired
    private LowcodeAgentSseHelper sseHelper;

    @Autowired
    private SysLcDynamicPageService sysLcDynamicPageService;

    @Autowired
    private LowcodeAgentSessionManager sessionManager;

    @Autowired
    private LowcodeWritePlanStepService planStepService;

    @Autowired
    private LowcodeWriteSqlStepService sqlStepService;

    @Autowired
    private LowcodeAgentDataServiceStep dataServiceStep;

    @Autowired
    private LowcodeWriteVueBuildService vueBuildService;

    @Autowired
    private LowcodeDataServiceHelper dataServiceHelper;

    public void execute(LowcodeConversionContext ctx) {
        abortIfCancelled(ctx);
        sseHelper.sendProgress(ctx.getEmitter(), "progress", "正在加载页面模板上下文...");
        SysLcPageSource source = sysLcDynamicPageService.selectSourceById(Long.valueOf(ctx.getVo().getTemplateId()));
        if (source == null) {
            sseHelper.sendProgress(ctx.getEmitter(), "error",
                    "未找到页面模板 (TemplateId: " + ctx.getVo().getTemplateId() + ")");
            sseHelper.completeEmitter(ctx.getEmitter());
            return;
        }
        ctx.setSource(source);
        hydrateSourceFromRequest(source, ctx);

        ctx.setTotalSteps(3);
        ctx.resetStepCounter(0);
        sseHelper.sendProgress(ctx.getEmitter(), "info",
                "一键编写模式（低代码）：从页面设计说明生成 lc-* 组件页面（非静态演示页）。");

        String w1Result = planStepService.run(ctx);
        if (w1Result == null) {
            return;
        }
        abortIfCancelled(ctx);

        List<SysLcDataService> services = new ArrayList<>();
        String sqlResult = null;
        if (planStepService.needsStatsChartSql(w1Result)) {
            sqlResult = sqlStepService.run(ctx, w1Result);
            if (sqlResult == null) {
                return;
            }
            abortIfCancelled(ctx);
            services = new ArrayList<>(dataServiceStep.run(ctx, sqlResult, ctx.nextStepLabel() + " 正在生成数据服务 JSON..."));
            abortIfCancelled(ctx);
        } else {
            ctx.nextStepLabel();
            sseHelper.sendProgress(ctx.getEmitter(), "info", "无统计/图表区块，跳过 SQL 与数据服务步骤。");
        }

        if (!vueBuildService.run(ctx, w1Result, services)) {
            return;
        }

        // 从生成的 Vue 脚本中补全缺失的数据服务（特别是一些占位用的图表和统计数据服务）
        dataServiceHelper.reconcileServicesFromScript(services, source.getVueSource(), sqlResult);

        dataServiceStep.persist(ctx, services);
        sseHelper.sendProgress(ctx.getEmitter(), "success", "AI 一键编写全部成功！");
        sseHelper.completeEmitter(ctx.getEmitter());
    }

    private void abortIfCancelled(LowcodeConversionContext ctx) {
        if (sessionManager.isCancelled(ctx.getSessionId())) {
            sseHelper.completeEmitter(ctx.getEmitter());
            throw new ServiceException("编写已取消");
        }
    }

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
