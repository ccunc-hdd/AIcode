package com.huidiandian.ai.service.lowcode.helper;

import java.util.HashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.alibaba.fastjson2.JSON;
import com.huidiandian.ai.service.lowcode.pipeline.PipelineEventType;
import com.huidiandian.common.utils.StringUtils;

/**
 * 低代码 Agent SSE 进度推送辅助类
 *
 * @author huidiandian
 */
@Component
public class LowcodeAgentSseHelper {

    private static final Logger log = LoggerFactory.getLogger(LowcodeAgentSseHelper.class);

    public void sendProgress(SseEmitter emitter, String type, String message) {
        sendEvent(emitter, type, message, null);
    }

    public void sendEvent(SseEmitter emitter, String type, String message, Object payload) {
        try {
            Map<String, Object> data = new HashMap<>();
            data.put("type", type);
            // 防大包：message 过长会撑爆前端 SSE 按行/按事件解析，冲掉后续确认框事件
            data.put("message", truncateSseText(message, 4000));
            if (payload != null) {
                data.put("payload", payload);
            }
            String json = JSON.toJSONString(data);
            if (json.length() > 256_000) {
                log.warn("SSE event oversized type={} chars={}，尝试去掉 payload 仅发提示",
                        type, json.length());
                data.remove("payload");
                data.put("message", truncateSseText(
                        (message != null ? message : "") + "（载荷过大已省略，请重试或联系管理员）",
                        4000));
                json = JSON.toJSONString(data);
            }
            emitter.send(SseEmitter.event().data(json));
        } catch (Exception e) {
            int messageChars = message != null ? message.length() : 0;
            log.warn("Failed to send SSE event type={} messageChars={}: {}", type, messageChars, e.getMessage());
        }
    }

    private static String truncateSseText(String text, int maxChars) {
        if (text == null) {
            return "";
        }
        if (text.length() <= maxChars) {
            return text;
        }
        return text.substring(0, maxChars) + "…(已截断)";
    }

    /**
     * 发送结构化步骤事件（带单调序号）。兼容字段：type / message / payload。
     */
    public void sendStructuredEvent(LowcodeConversionContext ctx, String eventType, String message,
            String stepId, Integer attempt, Long elapsedMs, Object payload) {
        if (ctx == null || ctx.getEmitter() == null) {
            return;
        }
        try {
            Map<String, Object> data = new HashMap<>();
            data.put("type", eventType);
            data.put("message", message != null ? message : "");
            data.put("seq", ctx.nextEventSeq());
            data.put("traceId", ctx.getTraceId());
            if (StringUtils.isNotEmpty(stepId)) {
                data.put("stepId", stepId);
            }
            if (attempt != null) {
                data.put("attempt", attempt);
            }
            if (elapsedMs != null) {
                data.put("elapsedMs", elapsedMs);
            }
            if (payload != null) {
                data.put("payload", payload);
            }
            ctx.getEmitter().send(SseEmitter.event().data(JSON.toJSONString(data)));
        } catch (Exception e) {
            int messageChars = message != null ? message.length() : 0;
            log.warn("Failed to send structured SSE eventType={} stepId={} messageChars={}: {}",
                    eventType, stepId, messageChars, e.getMessage());
        }
    }

    public void sendPipelineStarted(LowcodeConversionContext ctx, String message) {
        sendStructuredEvent(ctx, PipelineEventType.PIPELINE_STARTED, message, null, null, null, null);
    }

    public void sendStepStarted(LowcodeConversionContext ctx, String stepId, String message) {
        sendStructuredEvent(ctx, PipelineEventType.STEP_STARTED, message, stepId, 0, null, null);
    }

    public void sendStepRetrying(LowcodeConversionContext ctx, String stepId, int attempt, String message) {
        sendStructuredEvent(ctx, PipelineEventType.STEP_RETRYING, message, stepId, attempt, null, null);
    }

    public void sendStepSucceeded(LowcodeConversionContext ctx, String stepId, int attempt, long elapsedMs,
            String message) {
        sendStructuredEvent(ctx, PipelineEventType.STEP_SUCCEEDED, message, stepId, attempt, elapsedMs, null);
    }

    public void sendStepFailed(LowcodeConversionContext ctx, String stepId, int attempt, long elapsedMs,
            String message) {
        sendStructuredEvent(ctx, PipelineEventType.STEP_FAILED, message, stepId, attempt, elapsedMs, null);
    }

    public void sendPipelineFinished(LowcodeConversionContext ctx, boolean success, String message) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("success", success);
        sendStructuredEvent(ctx, PipelineEventType.PIPELINE_FINISHED, message, null, null, null, payload);
    }

    public void completeEmitter(SseEmitter emitter) {
        try {
            emitter.complete();
        } catch (Exception ex) {
            log.warn("Failed to complete SSE emitter: {}", ex.getMessage());
        }
    }
}
