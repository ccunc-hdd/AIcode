package com.huidiandian.ai.service.impl;

import java.util.UUID;
import java.util.concurrent.RejectedExecutionException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.config.LowcodeAgentProperties;
import com.huidiandian.ai.domain.vo.AgentConfirmReqVo;
import com.huidiandian.ai.domain.vo.AgentConvertReqVo;
import com.huidiandian.ai.domain.vo.convert.BindingPlan;
import com.huidiandian.ai.service.ILowcodeAgentService;
import com.huidiandian.ai.service.lowcode.LowcodeAgentAdmissionService;
import com.huidiandian.ai.service.lowcode.LowcodeAgentSessionManager;
import com.huidiandian.ai.service.lowcode.LowcodeAgentSessionManager.AgentSession;
import com.huidiandian.ai.service.lowcode.LowcodeAgentSessionManager.SessionStatus;
import com.huidiandian.ai.service.lowcode.LowcodeWritePipeline;
import com.huidiandian.ai.service.lowcode.StaticToDynamicContext;
import com.huidiandian.ai.service.lowcode.StaticToDynamicPipeline;
import com.huidiandian.ai.service.lowcode.convert.StaticToDynamicConvertConfirmHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeConversionContext;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.mapper.SysLcPageSourceMapper;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;

/**
 * 低代码 AI Agent 业务实现层
 */
@Service
public class LowcodeAgentServiceImpl implements ILowcodeAgentService {

    private static final Logger log = LoggerFactory.getLogger(LowcodeAgentServiceImpl.class);

    @Autowired
    private LowcodeAgentSseHelper sseHelper;

    @Autowired
    private LowcodeAgentAdmissionService admissionService;

    @Autowired
    private LowcodeAgentSessionManager sessionManager;

    @Autowired
    private LowcodeWritePipeline writePipeline;

    @Autowired
    private StaticToDynamicPipeline convertPipeline;

    @Autowired
    private StaticToDynamicConvertConfirmHelper convertConfirmHelper;

    @Autowired
    private SysLcDynamicPageService dynamicPageService;

    @Autowired
    private SysLcPageSourceMapper pageSourceMapper;

    @Autowired
    private LowcodeAgentProperties agentProperties;

    @Autowired
    @Qualifier("lowcodeAgentExecutor")
    private ThreadPoolTaskExecutor lowcodeAgentExecutor;

    @Override
    public AjaxResult preCheckConvertStart(AgentConvertReqVo vo) {
        if (vo == null || StringUtils.isEmpty(vo.getTemplateId())) {
            return errorWithCode(HttpStatus.BAD_REQUEST.value(), "templateId 不能为空", null);
        }
        String dataSourceType = DynamicDataSourceContextHolder.getDataSourceType();
        AgentSession existing = sessionManager.findByTemplateId(dataSourceType, vo.getTemplateId());
        if (existing != null && !existing.getStatus().equals(SessionStatus.FINISHED)
                && !existing.getStatus().equals(SessionStatus.CANCELLED)) {
            return errorWithCode(HttpStatus.CONFLICT.value(), "该页面已有进行中的 Agent 会话",
                    LowcodeAgentConstants.CODE_DUPLICATE_SESSION);
        }
        String userId = currentUserIdString();
        int pending = sessionManager.countPendingConfirmByUser(userId);
        if (pending >= agentProperties.getConvert().getMaxPendingConfirmPerUser()) {
            return errorWithCode(HttpStatus.TOO_MANY_REQUESTS.value(),
                    "挂起确认会话已达上限（" + pending + "）",
                    LowcodeAgentConstants.CODE_TOO_MANY_PENDING);
        }
        try {
            Long pageId = Long.valueOf(vo.getTemplateId());
            SysLcPageSource source = dynamicPageService.selectSourceById(pageId);
            if (source == null) {
                return errorWithCode(HttpStatus.NOT_FOUND.value(), "页面模板不存在", null);
            }
        } catch (NumberFormatException ex) {
            return errorWithCode(HttpStatus.BAD_REQUEST.value(), "templateId 非法", null);
        }
        return null;
    }

    @Override
    public SseEmitter runConvertAgent(AgentConvertReqVo vo, SseEmitter emitter) {
        final RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
        final String dataSourceType = DynamicDataSourceContextHolder.getDataSourceType();
        final String sessionId = UUID.randomUUID().toString();
        final String userId = currentUserIdString();

        LowcodeAgentAdmissionService.AdmissionTicket ticket = admissionService.tryAcquire(
                dataSourceType, vo.getTemplateId());
        if (!ticket.isAcquired()) {
            return emitter;
        }

        sessionManager.register(sessionId, emitter, ticket, dataSourceType, vo.getTemplateId(),
                LowcodeAgentConstants.PIPELINE_TYPE_CONVERT, userId);
        try {
            lowcodeAgentExecutor.execute(() -> runConvertTask(vo, emitter, requestAttributes, sessionId));
        } catch (RejectedExecutionException ex) {
            sessionManager.finish(sessionId);
            sseHelper.sendProgress(emitter, "error", "系统线程池繁忙，请稍后重试");
            sseHelper.completeEmitter(emitter);
        }
        return emitter;
    }

    @Override
    public AjaxResult getConvertPendingSession(String templateId) {
        AgentSession session = sessionManager.getPendingConvertSession(templateId);
        if (session == null) {
            return errorWithCode(HttpStatus.NOT_FOUND.value(), "无挂起会话",
                    LowcodeAgentConstants.CODE_SESSION_NOT_FOUND);
        }
        Object plan = session.getBindingPlanCache();
        Integer expectedVersion = null;
        if (plan instanceof BindingPlan bindingPlan) {
            expectedVersion = bindingPlan.getExpectedVersion();
        }
        AjaxResult result = AjaxResult.success();
        result.put("status", SessionStatus.PENDING_CONFIRM.name());
        result.put("sessionId", session.getSessionId());
        result.put("bindingPlan", plan);
        result.put("expectedVersion", expectedVersion);
        result.put("expiresAt", session.getExpiresAt() != null ? session.getExpiresAt().toString() : null);
        return result;
    }

    @Override
    public SseEmitter runConversionAgent(AgentConvertReqVo vo, SseEmitter emitter) {
        final RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
        final String dataSourceType = DynamicDataSourceContextHolder.getDataSourceType();
        final String sessionId = UUID.randomUUID().toString();

        LowcodeAgentAdmissionService.AdmissionTicket ticket = admissionService.tryAcquire(
                dataSourceType, vo.getTemplateId());
        if (!ticket.isAcquired()) {
            sseHelper.sendProgress(emitter, "error", ticket.getRejectMessage());
            sseHelper.completeEmitter(emitter);
            return emitter;
        }

        sessionManager.register(sessionId, emitter, ticket, dataSourceType, vo.getTemplateId());
        try {
            lowcodeAgentExecutor.execute(() -> runConversionTask(vo, emitter, requestAttributes, sessionId));
        } catch (RejectedExecutionException ex) {
            sessionManager.finish(sessionId);
            sseHelper.sendProgress(emitter, "error", "系统线程池繁忙，请稍后重试");
            sseHelper.completeEmitter(emitter);
        }
        return emitter;
    }

    @Override
    public void cancelConversionAgent(AgentConvertReqVo vo) {
        String dataSourceType = DynamicDataSourceContextHolder.getDataSourceType();
        sessionManager.cancelByTemplate(dataSourceType, vo.getTemplateId());
    }

    @Override
    public AjaxResult confirmMapping(AgentConfirmReqVo vo) {
        if (vo == null || StringUtils.isEmpty(vo.getSessionId())) {
            return AjaxResult.error("sessionId 不能为空");
        }
        String mode = StringUtils.isEmpty(vo.getMode()) ? LowcodeAgentConstants.PIPELINE_TYPE_WRITE : vo.getMode();
        if (LowcodeAgentConstants.PIPELINE_TYPE_CONVERT.equals(mode)) {
            return confirmConvertMapping(vo);
        }
        JSONObject payload = JSON.parseObject(JSON.toJSONString(vo));
        boolean ok = sessionManager.submitUserConfirm(vo.getSessionId(), payload);
        if (!ok) {
            return AjaxResult.error("当前没有等待确认的编写任务，或会话已结束");
        }
        return AjaxResult.success("确认已提交");
    }

    private AjaxResult confirmConvertMapping(AgentConfirmReqVo vo) {
        AgentSession session = sessionManager.getSession(vo.getSessionId());
        if (session == null || session.getStatus() != SessionStatus.PENDING_CONFIRM) {
            return errorWithCode(HttpStatus.NOT_FOUND.value(), "无挂起 convert 会话",
                    LowcodeAgentConstants.CODE_SESSION_NOT_FOUND);
        }
        if (!LowcodeAgentConstants.PIPELINE_TYPE_CONVERT.equals(session.getPipelineType())) {
            return errorWithCode(HttpStatus.BAD_REQUEST.value(), "mode 与会话 pipelineType 不匹配",
                    LowcodeAgentConstants.CODE_MODE_PIPELINE_MISMATCH);
        }
        if (StringUtils.isNotEmpty(vo.getTemplateId())
                && !vo.getTemplateId().equals(session.getTemplateId())) {
            return errorWithCode(HttpStatus.BAD_REQUEST.value(), "templateId 与会话不一致", null);
        }
        if (!sessionManager.markConfirmSubmitted(vo.getSessionId())) {
            return errorWithCode(HttpStatus.CONFLICT.value(), "重复确认",
                    LowcodeAgentConstants.CODE_CONFIRM_ALREADY_SUBMITTED);
        }
        if (!vo.isApproved()) {
            JSONObject payload = JSON.parseObject(JSON.toJSONString(vo));
            sessionManager.submitUserConfirm(vo.getSessionId(), payload);
            return AjaxResult.success("已拒绝并终止转换");
        }
        BindingPlan plan = session.getBindingPlanCache() instanceof BindingPlan bp ? bp : null;
        StaticToDynamicConvertConfirmHelper.ValidationResult validation =
                convertConfirmHelper.validateConfirm(plan, vo);
        if (!validation.isApproved()) {
            session.getConfirmSubmitted().set(false);
            return errorWithCode(HttpStatus.BAD_REQUEST.value(), validation.getMessage(),
                    validation.getErrorCode());
        }
        AjaxResult versionCheck = checkVersionConflict(vo.getTemplateId(), plan);
        if (versionCheck != null) {
            JSONObject payload = JSON.parseObject(JSON.toJSONString(vo));
            payload.put("approved", false);
            sessionManager.submitUserConfirm(vo.getSessionId(), payload);
            return versionCheck;
        }
        if (plan != null) {
            convertConfirmHelper.allocateServiceCodes(vo.getDecisions(), plan.getNodes());
        }
        JSONObject payload = JSON.parseObject(JSON.toJSONString(vo));
        boolean ok = sessionManager.submitUserConfirm(vo.getSessionId(), payload);
        if (!ok) {
            return errorWithCode(HttpStatus.CONFLICT.value(), "确认提交失败",
                    LowcodeAgentConstants.CODE_CONFIRM_ALREADY_SUBMITTED);
        }
        return AjaxResult.success("确认已提交");
    }

    private AjaxResult checkVersionConflict(String templateId, BindingPlan plan) {
        if (plan == null || plan.getExpectedVersion() == null || StringUtils.isEmpty(templateId)) {
            return null;
        }
        try {
            SysLcPageSource current = pageSourceMapper.selectById(Long.valueOf(templateId));
            if (current == null) {
                return errorWithCode(HttpStatus.NOT_FOUND.value(), "页面不存在", null);
            }
            Integer dbVersion = current.getVersion() != null && current.getVersion() > 0
                    ? current.getVersion() : 1;
            if (!dbVersion.equals(plan.getExpectedVersion())) {
                return errorWithCode(HttpStatus.CONFLICT.value(),
                        "页面已被他人修改，请刷新后重试",
                        LowcodeAgentConstants.CODE_VERSION_CONFLICT);
            }
        } catch (NumberFormatException ex) {
            return errorWithCode(HttpStatus.BAD_REQUEST.value(), "templateId 非法", null);
        }
        return null;
    }

    private void runConvertTask(AgentConvertReqVo vo, SseEmitter emitter, RequestAttributes requestAttributes,
            String sessionId) {
        if (requestAttributes != null) {
            RequestContextHolder.setRequestAttributes(requestAttributes);
        }
        try {
            StaticToDynamicContext ctx = new StaticToDynamicContext(vo, emitter, sessionId);
            convertPipeline.execute(ctx);
        } catch (Exception e) {
            if (sessionManager.isCancelled(sessionId)) {
                return;
            }
            log.error("Convert Agent error: ", e);
            String errorMessage = e instanceof ServiceException
                    ? e.getMessage()
                    : "Agent 执行发生未知系统异常: " + e.getMessage();
            sseHelper.sendProgress(emitter, "error", errorMessage);
            sseHelper.completeEmitter(emitter);
        } finally {
            sessionManager.finish(sessionId);
            RequestContextHolder.resetRequestAttributes();
        }
    }

    private void runConversionTask(AgentConvertReqVo vo, SseEmitter emitter, RequestAttributes requestAttributes,
            String sessionId) {
        if (requestAttributes != null) {
            RequestContextHolder.setRequestAttributes(requestAttributes);
        }
        try {
            LowcodeConversionContext ctx = new LowcodeConversionContext(vo, emitter, sessionId);
            writePipeline.execute(ctx);
        } catch (Exception e) {
            if (sessionManager.isCancelled(sessionId)) {
                return;
            }
            log.error("Conversion Agent error: ", e);
            String errorMessage = e instanceof ServiceException
                    ? e.getMessage()
                    : "Agent 执行发生未知系统异常: " + e.getMessage();
            sseHelper.sendProgress(emitter, "error", errorMessage);
            sseHelper.completeEmitter(emitter);
        } finally {
            sessionManager.finish(sessionId);
            RequestContextHolder.resetRequestAttributes();
        }
    }

    private AjaxResult errorWithCode(int httpStatusHint, String message, String errorCode) {
        AjaxResult result = AjaxResult.error(message);
        if (StringUtils.isNotEmpty(errorCode)) {
            result.put("errorCode", errorCode);
        }
        result.put("httpStatus", httpStatusHint);
        return result;
    }

    private String currentUserIdString() {
        try {
            Long userId = SecurityUtils.getUserId();
            return userId != null ? String.valueOf(userId) : "anonymous";
        } catch (Exception ex) {
            return "anonymous";
        }
    }
}
