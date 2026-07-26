package com.huidiandian.ai.service.lowcode;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.config.LowcodeAgentProperties;
import com.huidiandian.ai.domain.vo.AgentConfirmReqVo;
import com.huidiandian.ai.domain.vo.convert.BindingPlan;
import com.huidiandian.ai.domain.vo.convert.ConvertFieldMapping;
import com.huidiandian.ai.domain.vo.convert.DataSourceDecision;
import com.huidiandian.ai.service.lowcode.convert.StaticToDynamicConvertConfirmHelper;
import com.huidiandian.ai.service.lowcode.convert.StaticToDynamicDataServiceStep;
import com.huidiandian.ai.service.lowcode.convert.StaticToDynamicFinalCommitService;
import com.huidiandian.ai.service.lowcode.convert.StaticToDynamicFinalCommitService.CommitResult;
import com.huidiandian.ai.service.lowcode.convert.StaticToDynamicPlanStepService;
import com.huidiandian.ai.service.lowcode.convert.StaticToDynamicSqlStepService;
import com.huidiandian.ai.service.lowcode.convert.StaticToDynamicVueTransformService;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcDataService;

/**
 * 静态转动态流水线 S1–S7。
 */
@Service
public class StaticToDynamicPipeline {

    private static final Logger log = LoggerFactory.getLogger(StaticToDynamicPipeline.class);

    @Autowired
    private LowcodeAgentSseHelper sseHelper;

    @Autowired
    private LowcodeAgentSessionManager sessionManager;

    @Autowired
    private LowcodeAgentProperties agentProperties;

    @Autowired
    private StaticToDynamicPlanStepService planStepService;

    @Autowired
    private StaticToDynamicConvertConfirmHelper confirmHelper;

    @Autowired
    private StaticToDynamicSqlStepService sqlStepService;

    @Autowired
    private StaticToDynamicDataServiceStep dataServiceStep;

    @Autowired
    private StaticToDynamicVueTransformService vueTransformService;

    @Autowired
    private StaticToDynamicFinalCommitService finalCommitService;

    public void execute(StaticToDynamicContext ctx) {
        boolean draftsPending = false;
        try {
            abortIfCancelled(ctx);
            sendSessionEvent(ctx);
            sseHelper.sendProgress(emitter(ctx), "progress", "静态转动态流水线开始（S1–S7）");

            BindingPlan plan = planStepService.run(ctx);
            long timeoutMinutes = agentProperties.getConvert().getMappingConfirmTimeoutMinutes();
            Instant expiresAt = Instant.now().plus(timeoutMinutes, ChronoUnit.MINUTES);
            sessionManager.markPendingConfirm(ctx.getSessionId(), plan, expiresAt);
            sendBindingPlan(ctx, plan, expiresAt);

            JSONObject confirmPayload = awaitConvertConfirm(ctx, timeoutMinutes);
            if (confirmPayload == null) {
                return;
            }
            if (!parseApproved(confirmPayload)) {
                sendError(ctx, "用户拒绝确认，转换已终止", null);
                return;
            }
            applyConfirmPayload(ctx, confirmPayload);
            abortIfCancelled(ctx);

            List<Map<String, String>> allocated = confirmHelper.allocateServiceCodes(
                    ctx.getConfirmedDecisions(), plan.getNodes());
            ctx.setAllocatedServiceCodes(allocated);
            sendMappingConfirmed(ctx, allocated);

            sseHelper.sendProgress(emitter(ctx), "progress", "S2 多表 SQL（单表跳过）...");
            List<SysLcDataService> services = sqlStepService.run(ctx);
            abortIfCancelled(ctx);

            if (!services.isEmpty()) {
                draftsPending = true;
                dataServiceStep.saveDrafts(ctx, services);
            }

            sseHelper.sendProgress(emitter(ctx), "progress", "S4–S6 Vue 改写与 Vite 校验...");
            if (!vueTransformService.run(ctx)) {
                if (draftsPending) {
                    dataServiceStep.discardDrafts(ctx);
                }
                sendError(ctx, LowcodeAgentConstants.CODE_VUE_BUILD_FAILED, LowcodeAgentConstants.CODE_VUE_BUILD_FAILED);
                return;
            }
            abortIfCancelled(ctx);

            sseHelper.sendProgress(emitter(ctx), "progress", "S7 快照、CAS 写页并 accept 草稿...");
            CommitResult commitResult = finalCommitService.commit(ctx);
            sendSuccess(ctx, commitResult);
        } catch (ServiceException ex) {
            if (sessionManager.isCancelled(ctx.getSessionId())) {
                return;
            }
            handleFailure(ctx, draftsPending, ex);
        } catch (Exception ex) {
            log.error("StaticToDynamicPipeline error sessionId={}", ctx.getSessionId(), ex);
            handleFailure(ctx, draftsPending, ex);
        } finally {
            completeEmitter(ctx);
        }
    }

    private JSONObject awaitConvertConfirm(StaticToDynamicContext ctx, long timeoutMinutes) {
        try {
            return sessionManager.awaitUserConfirm(ctx.getSessionId(), timeoutMinutes);
        } catch (ServiceException ex) {
            if (sessionManager.isCancelled(ctx.getSessionId())) {
                return null;
            }
            String msg = ex.getMessage();
            if (msg != null && msg.contains("超时")) {
                sendError(ctx, msg, LowcodeAgentConstants.CODE_CONFIRM_TIMEOUT);
            } else {
                sendError(ctx, msg, null);
            }
            return null;
        }
    }

    private void applyConfirmPayload(StaticToDynamicContext ctx, JSONObject payload) {
        AgentConfirmReqVo vo = payload.toJavaObject(AgentConfirmReqVo.class);
        ctx.setConfirmedFieldMappings(vo.getConvertFieldMappings());
        ctx.setConfirmedDecisions(vo.getDecisions());
        ctx.setAdditionalNodes(vo.getAdditionalNodes());
    }

    private void sendSessionEvent(StaticToDynamicContext ctx) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("sessionId", ctx.getSessionId());
        payload.put("pipelineType", LowcodeAgentConstants.PIPELINE_TYPE_CONVERT);
        sseHelper.sendEvent(emitter(ctx), "session", "会话已建立", payload);
    }

    private void sendBindingPlan(StaticToDynamicContext ctx, BindingPlan plan, Instant expiresAt) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("nodes", plan.getNodes());
        payload.put("suggestedConvertFieldMappings", plan.getSuggestedConvertFieldMappings());
        payload.put("suggestedDecisions", plan.getSuggestedDecisions());
        payload.put("expectedVersion", plan.getExpectedVersion());
        payload.put("sessionId", ctx.getSessionId());
        payload.put("expiresAt", expiresAt != null ? expiresAt.toString() : null);
        sseHelper.sendEvent(emitter(ctx), "bindingPlan", "请确认映射关系", payload);
    }

    private void sendMappingConfirmed(StaticToDynamicContext ctx, List<Map<String, String>> allocated) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("allocatedServiceCodes", allocated);
        sseHelper.sendEvent(emitter(ctx), "mappingConfirmed", "映射确认已受理", payload);
    }

    private void sendSuccess(StaticToDynamicContext ctx, CommitResult commitResult) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("services", ctx.getServiceDrafts());
        payload.put("warnings", ctx.getWarnings());
        payload.put("degradedNodes", ctx.getDegradedNodes());
        payload.put("pageVersion", commitResult.getPageVersion());
        payload.put("bindingJsonVersion", commitResult.getPageVersion());
        sseHelper.sendEvent(emitter(ctx), "success", "静态转动态完成", payload);
    }

    private void sendError(StaticToDynamicContext ctx, String message, String code) {
        Map<String, Object> payload = new HashMap<>();
        if (StringUtils.isNotEmpty(code)) {
            payload.put("code", code);
        }
        payload.put("message", message);
        sseHelper.sendEvent(emitter(ctx), "error", message, payload);
    }

    private void handleFailure(StaticToDynamicContext ctx, boolean draftsPending, Exception ex) {
        if (draftsPending) {
            dataServiceStep.discardDrafts(ctx);
        }
        String message = ex instanceof ServiceException ? ex.getMessage() : ex.getMessage();
        String code = null;
        if (message != null) {
            if (message.startsWith(LowcodeAgentConstants.CODE_VERSION_CONFLICT)) {
                code = LowcodeAgentConstants.CODE_VERSION_CONFLICT;
            } else if (message.startsWith(LowcodeAgentConstants.CODE_VUE_BUILD_FAILED)) {
                code = LowcodeAgentConstants.CODE_VUE_BUILD_FAILED;
            } else if (message.startsWith(LowcodeAgentConstants.CODE_COMMIT_FAILED)) {
                code = LowcodeAgentConstants.CODE_COMMIT_FAILED;
            } else if (message.startsWith(LowcodeAgentConstants.CODE_SQL_VALIDATE_FAILED)) {
                code = LowcodeAgentConstants.CODE_SQL_VALIDATE_FAILED;
            }
        }
        sendError(ctx, message, code);
    }

    private boolean parseApproved(JSONObject payload) {
        if (payload == null) {
            return false;
        }
        Boolean approved = payload.getBoolean("approved");
        return approved != null && approved;
    }

    private void abortIfCancelled(StaticToDynamicContext ctx) {
        if (sessionManager.isCancelled(ctx.getSessionId())) {
            throw new ServiceException("转换已取消");
        }
    }

    private SseEmitter emitter(StaticToDynamicContext ctx) {
        return ctx.getEmitter();
    }

    private void completeEmitter(StaticToDynamicContext ctx) {
        SseEmitter emitter = ctx.getEmitter();
        if (emitter != null) {
            sseHelper.completeEmitter(emitter);
        }
    }
}
