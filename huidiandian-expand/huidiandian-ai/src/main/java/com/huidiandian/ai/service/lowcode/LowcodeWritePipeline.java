package com.huidiandian.ai.service.lowcode;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.config.LowcodeAgentProperties;
import com.huidiandian.ai.domain.vo.AgentConfirmReqVo;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeConversionContext;
import com.huidiandian.ai.service.lowcode.helper.LowcodeDataServiceHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeWriteMappingConfirmHelper;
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

    @Autowired
    private LowcodeWriteMappingConfirmHelper mappingConfirmHelper;

    @Autowired
    private LowcodeAgentProperties agentProperties;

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

        w1Result = awaitZoneMappingConfirm(ctx, w1Result);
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
            sqlResult = awaitSqlFieldConfirm(ctx, w1Result, sqlResult);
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
        sseHelper.sendEvent(ctx.getEmitter(), "confirm_zone_mapping", tip, payload);
        sseHelper.sendProgress(ctx.getEmitter(), "progress", "等待用户确认分区表映射...");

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
        sseHelper.sendProgress(ctx.getEmitter(), "info", "SQL 字段映射已确认，继续生成数据服务");
        return applied;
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
