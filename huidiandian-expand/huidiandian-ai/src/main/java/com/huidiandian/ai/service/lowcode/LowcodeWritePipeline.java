package com.huidiandian.ai.service.lowcode;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.config.LowcodeAgentProperties;
import com.huidiandian.ai.domain.vo.AgentConfirmReqVo;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAnalysisValidator;
import com.huidiandian.ai.service.lowcode.helper.LowcodeArtifactFingerprintHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeConversionContext;
import com.huidiandian.ai.service.lowcode.helper.LowcodeDataServiceHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeWriteMappingConfirmHelper;
import com.huidiandian.ai.service.lowcode.pipeline.MappingPlan;
import com.huidiandian.ai.service.lowcode.pipeline.StepResult;
import com.huidiandian.ai.service.lowcode.pipeline.VueArtifact;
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

    private static final Logger log = LoggerFactory.getLogger(LowcodeWritePipeline.class);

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
    private LowcodeWriteFinalCommitService finalCommitService;

    @Autowired
    private LowcodeDataServiceHelper dataServiceHelper;

    @Autowired
    private LowcodeWriteMappingConfirmHelper mappingConfirmHelper;

    @Autowired
    private LowcodeAgentProperties agentProperties;

    @Autowired
    private LowcodeAnalysisValidator analysisValidator;

    @Autowired
    private LowcodeArtifactFingerprintHelper artifactFingerprintHelper;

    public void execute(LowcodeConversionContext ctx) {
        boolean draftsPending = false;
        try {
            abortIfCancelled(ctx);
            sseHelper.sendPipelineStarted(ctx, "一键编写流水线开始");
            sseHelper.sendProgress(ctx.getEmitter(), "progress", "正在加载页面模板上下文...");
            SysLcPageSource source = sysLcDynamicPageService.selectSourceById(Long.valueOf(ctx.getVo().getTemplateId()));
            if (source == null) {
                String msg = "未找到页面模板 (TemplateId: " + ctx.getVo().getTemplateId() + ")";
                sseHelper.sendPipelineFinished(ctx, false, msg);
                sseHelper.completeEmitter(ctx.getEmitter());
                return;
            }
            ctx.setSource(source);
            hydrateSourceFromRequest(source, ctx);
            storeW0Input(ctx, source);

            ctx.setTotalSteps(3);
            ctx.resetStepCounter(0);
            sseHelper.sendProgress(ctx.getEmitter(), "info",
                    "一键编写模式（低代码）：从页面设计说明生成 lc-* 组件页面（非静态演示页）。");

            String w1Result = planStepService.run(ctx);
            if (w1Result == null) {
                // W1 已 step_failed + completeEmitter，避免再发一条流水线结束日志
                return;
            }
            abortIfCancelled(ctx);

            w1Result = awaitZoneMappingConfirm(ctx, w1Result);
            if (w1Result == null) {
                // 确认中止路径已 error + completeEmitter
                return;
            }
            // 用户确认后可能改写了 mapping，回写产物仓
            refreshMappingPlanFromW1(ctx, w1Result);
            abortIfCancelled(ctx);

            List<SysLcDataService> services = new ArrayList<>();
            String sqlResult = null;
            if (planStepService.needsStatsChartSql(w1Result)) {
                sqlResult = sqlStepService.run(ctx, w1Result);
                if (sqlResult == null) {
                    // W2 已 step_failed + completeEmitter
                    return;
                }
                abortIfCancelled(ctx);
                sqlResult = awaitSqlFieldConfirm(ctx, w1Result, sqlResult);
                if (sqlResult == null) {
                    // 确认中止/校验失败路径已收尾
                    return;
                }
                abortIfCancelled(ctx);
                services = new ArrayList<>(dataServiceStep.run(ctx, sqlResult,
                        ctx.nextStepLabel() + " 正在生成数据服务 JSON..."));
                // W2 生成阶段只写草稿，不写正式表
                draftsPending = true;
                try {
                    dataServiceStep.saveDrafts(ctx, services);
                } catch (ServiceException ex) {
                    dataServiceStep.discardDrafts(ctx);
                    draftsPending = false;
                    sendPipelineFailure(ctx, ex.getMessage());
                    return;
                }
                abortIfCancelled(ctx);
            } else {
                ctx.nextStepLabel();
                sseHelper.sendProgress(ctx.getEmitter(), "info", "无统计/图表区块，跳过 SQL 与数据服务步骤。");
            }

            if (!vueBuildService.run(ctx, w1Result, services)) {
                dataServiceStep.discardDrafts(ctx);
                draftsPending = false;
                // W3 已 step_failed + completeEmitter
                return;
            }

            VueArtifact vueArtifact = ctx.getArtifactStore().getVueArtifact();
            if (vueArtifact == null || !vueArtifact.isCompilePassed()
                    || StringUtils.isEmpty(vueArtifact.getVueSource())) {
                dataServiceStep.discardDrafts(ctx);
                draftsPending = false;
                sendPipelineFailure(ctx, "W3 未产生通过编译门禁的 Vue 候选");
                return;
            }
            String candidateVue = vueArtifact.getVueSource();

            // 从候选 Vue 脚本中补全缺失的数据服务（特别是一些占位用的图表和统计数据服务）
            dataServiceHelper.reconcileServicesFromScript(services, candidateVue, sqlResult);
            if (!services.isEmpty()) {
                draftsPending = true;
                try {
                    dataServiceStep.saveDrafts(ctx, services);
                } catch (ServiceException ex) {
                    dataServiceStep.discardDrafts(ctx);
                    draftsPending = false;
                    sendPipelineFailure(ctx, ex.getMessage());
                    return;
                }
            }

            abortIfCancelled(ctx);

            // 全部门禁通过后，在同一事务中保存 Vue、自动合并草稿并发布测试版本
            try {
                String username = source.getUpdateBy() != null ? source.getUpdateBy()
                        : (source.getCreateBy() != null ? source.getCreateBy() : "admin");
                int committed = finalCommitService.commit(
                        ctx.getSessionId(), source.getId(), candidateVue, username);
                draftsPending = false;
                source.setVueSource(candidateVue);
                sseHelper.sendProgress(ctx.getEmitter(), "dynamicPage", candidateVue);
                sseHelper.sendProgress(ctx.getEmitter(), "dataServiceSaved", String.valueOf(committed));
            } catch (Exception ex) {
                dataServiceStep.discardDrafts(ctx);
                draftsPending = false;
                sendPipelineFailure(ctx, "一键编写最终事务提交失败: " + ex.getMessage());
                return;
            }

            sseHelper.sendPipelineFinished(ctx, true, "AI 一键编写全部成功");
            sseHelper.completeEmitter(ctx.getEmitter());
        } catch (RuntimeException ex) {
            if (draftsPending) {
                dataServiceStep.discardDrafts(ctx);
            }
            throw ex;
        }
    }

    private void sendPipelineFailure(LowcodeConversionContext ctx, String message) {
        sseHelper.sendPipelineFinished(ctx, false, message);
        sseHelper.completeEmitter(ctx.getEmitter());
    }

    private void storeW0Input(LowcodeConversionContext ctx, SysLcPageSource source) {
        java.util.Map<String, Object> w0 = new java.util.LinkedHashMap<>();
        w0.put("templateId", ctx.getVo() != null ? ctx.getVo().getTemplateId() : null);
        w0.put("pageCategory", source.getPageCategory());
        w0.put("modelId", source.getModelId());
        w0.put("pageFunctionType", source.getPageFunctionType());
        w0.put("hasPageDescription", StringUtils.isNotEmpty(source.getPageDescription()));
        if (StringUtils.isNotEmpty(source.getPageDescription())) {
            w0.put("pageDescriptionDigest",
                    artifactFingerprintHelper.digestText(source.getPageDescription()));
        }
        ctx.getArtifactStore().setW0Input(w0);
    }

    private void refreshMappingPlanFromW1(LowcodeConversionContext ctx, String w1Result) {
        if (StringUtils.isEmpty(w1Result)) {
            return;
        }
        JSONObject mapping = analysisValidator.extractMappingJson(w1Result);
        if (mapping == null) {
            return;
        }
        String newOutputDigest = artifactFingerprintHelper.digest(mapping);
        MappingPlan existing = ctx.getArtifactStore().getMappingPlan();
        if (existing != null && LowcodeArtifactFingerprintHelper.matches(existing.getOutputDigest(), newOutputDigest)) {
            return;
        }
        MappingPlan plan = new MappingPlan(w1Result, mapping);
        if (existing != null && LowcodeArtifactFingerprintHelper.isValidDigest(existing.getProducerInputDigest())) {
            plan.setProducerInputDigest(existing.getProducerInputDigest());
        }
        plan.setOutputDigest(newOutputDigest);
        String previousOutputDigest = existing != null ? existing.getOutputDigest() : null;
        ctx.getArtifactStore().setMappingPlan(plan);
        ctx.getArtifactStore().invalidateDownstreamOfW1(previousOutputDigest, newOutputDigest);
    }

    private String awaitZoneMappingConfirm(LowcodeConversionContext ctx, String w1Result) {
        if (!agentProperties.getWrite().isMappingConfirmEnabled()) {
            return w1Result;
        }
        Object[] enriched = mappingConfirmHelper.enrichAndBuildZoneConfirm(w1Result, ctx.getSource(), ctx.getVo());
        String updatedW1 = (String) enriched[0];
        JSONObject payload = (JSONObject) enriched[1];
        if (payload == null) {
            return updatedW1;
        }
        com.alibaba.fastjson2.JSONArray zones = payload.getJSONArray("zones");
        if (zones == null || zones.isEmpty()) {
            return updatedW1;
        }
        payload.put("sessionId", ctx.getSessionId());
        payload.put("templateId", ctx.getVo().getTemplateId());
        boolean hasUnresolved = Boolean.TRUE.equals(payload.getBoolean("hasUnresolved"));
        String tip = hasUnresolved
                ? "部分分区未匹配到表结构（已标红），请选择白名单表后继续，或中止编写"
                : "请确认各分区表结构映射后继续";
        // 确认事件优先于其它大包；payload 仅含 zones/白名单，体积可控
        sseHelper.sendEvent(ctx.getEmitter(), "confirm_zone_mapping", tip, payload);
        sseHelper.sendProgress(ctx.getEmitter(), "progress", "等待用户确认分区表映射...");
        log.info("已推送 confirm_zone_mapping: sessionId={}, zones={}, hasUnresolved={}",
                ctx.getSessionId(),
                zones.size(),
                hasUnresolved);

        JSONObject confirm = sessionManager.awaitUserConfirm(ctx.getSessionId(),
                agentProperties.getWrite().getMappingConfirmTimeoutMinutes());
        if (confirm == null || !Boolean.TRUE.equals(confirm.getBoolean("approved"))) {
            sseHelper.sendProgress(ctx.getEmitter(), "error", "用户已中止编写（分区表映射未确认）");
            sseHelper.completeEmitter(ctx.getEmitter());
            return null;
        }
        AgentConfirmReqVo vo = JSON.parseObject(confirm.toJSONString(), AgentConfirmReqVo.class);
        if (hasUnresolvedAfterUserEdit(vo)) {
            sseHelper.sendProgress(ctx.getEmitter(), "error",
                    "仍有分区未选择表结构，请全部选表后再确认继续");
            sseHelper.completeEmitter(ctx.getEmitter());
            return null;
        }
        String applied = mappingConfirmHelper.applyZoneConfirm(updatedW1, vo);
        sseHelper.sendProgress(ctx.getEmitter(), "info", "分区表映射已确认，继续后续步骤");
        return applied;
    }

    private String awaitSqlFieldConfirm(LowcodeConversionContext ctx, String w1Result, String sqlResult) {
        if (!agentProperties.getWrite().isMappingConfirmEnabled()) {
            return sqlResult;
        }
        JSONObject payload = mappingConfirmHelper.buildSqlFieldConfirm(sqlResult, w1Result, ctx.getSource(),
                ctx.getVo());
        payload.put("sessionId", ctx.getSessionId());
        payload.put("templateId", ctx.getVo().getTemplateId());
        boolean hasUnresolved = Boolean.TRUE.equals(payload.getBoolean("hasUnresolved"));
        String tip = hasUnresolved
                ? "部分 SQL 字段映射未匹配物理列（已标红），请核对后继续或中止"
                : "请确认 SQL 字段映射后继续";
        sseHelper.sendEvent(ctx.getEmitter(), "confirm_sql_fields", tip, payload);
        sseHelper.sendProgress(ctx.getEmitter(), "progress", "等待用户确认 SQL 字段映射...");

        JSONObject confirm = sessionManager.awaitUserConfirm(ctx.getSessionId(),
                agentProperties.getWrite().getMappingConfirmTimeoutMinutes());
        if (confirm == null || !Boolean.TRUE.equals(confirm.getBoolean("approved"))) {
            sseHelper.sendProgress(ctx.getEmitter(), "error", "用户已中止编写（SQL 字段映射未确认）");
            sseHelper.completeEmitter(ctx.getEmitter());
            return null;
        }
        AgentConfirmReqVo vo = JSON.parseObject(confirm.toJSONString(), AgentConfirmReqVo.class);
        String applied = mappingConfirmHelper.applySqlConfirm(sqlResult, vo);
        StepResult<String> refreshed = sqlStepService.refreshAfterUserConfirm(ctx, w1Result, applied);
        if (refreshed == null || !refreshed.isSucceeded()) {
            String msg = refreshed != null && StringUtils.isNotEmpty(refreshed.getSummary())
                    ? refreshed.getSummary() : "用户确认的 SQL 未通过契约校验";
            sseHelper.sendProgress(ctx.getEmitter(), "error", msg);
            sseHelper.completeEmitter(ctx.getEmitter());
            return null;
        }
        sseHelper.sendProgress(ctx.getEmitter(), "info", "SQL 字段映射已确认，继续生成数据服务");
        return refreshed.getOutput();
    }

    private boolean hasUnresolvedAfterUserEdit(AgentConfirmReqVo vo) {
        if (vo == null || vo.getZones() == null) {
            return false;
        }
        for (AgentConfirmReqVo.ZoneTableMappingItem z : vo.getZones()) {
            if (z == null) {
                continue;
            }
            if (Boolean.TRUE.equals(z.getOptionalTable())) {
                continue;
            }
            if (StringUtils.isEmpty(z.getTableName())) {
                return true;
            }
        }
        return false;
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
