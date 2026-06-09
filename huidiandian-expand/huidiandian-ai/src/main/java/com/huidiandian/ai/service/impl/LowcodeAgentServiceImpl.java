package com.huidiandian.ai.service.impl;

import java.util.UUID;
import java.util.concurrent.RejectedExecutionException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.huidiandian.ai.domain.vo.AgentConvertReqVo;
import com.huidiandian.ai.service.ILowcodeAgentService;
import com.huidiandian.ai.service.lowcode.LowcodeAgentAdmissionService;
import com.huidiandian.ai.service.lowcode.LowcodeAgentSessionManager;
import com.huidiandian.ai.service.lowcode.LowcodeConversionPipeline;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeConversionContext;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.exception.ServiceException;

/**
 * 低代码静态转动态 Agent 业务实现层（入口编排，具体步骤见 lowcode 包）
 *
 * @author huidiandian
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
    private LowcodeConversionPipeline conversionPipeline;

    @Autowired
    @Qualifier("lowcodeAgentExecutor")
    private ThreadPoolTaskExecutor lowcodeAgentExecutor;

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

    private void runConversionTask(AgentConvertReqVo vo, SseEmitter emitter, RequestAttributes requestAttributes,
            String sessionId) {
        if (requestAttributes != null) {
            RequestContextHolder.setRequestAttributes(requestAttributes);
        }
        try {
            LowcodeConversionContext ctx = new LowcodeConversionContext(vo, emitter, sessionId);
            conversionPipeline.execute(ctx);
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
}
