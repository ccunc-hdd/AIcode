package com.huidiandian.ai.service.lowcode.helper;

import java.util.HashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.alibaba.fastjson2.JSON;

/**
 * 低代码 Agent SSE 进度推送辅助类
 *
 * @author huidiandian
 */
@Component
public class LowcodeAgentSseHelper {

    private static final Logger log = LoggerFactory.getLogger(LowcodeAgentSseHelper.class);

    public void sendProgress(SseEmitter emitter, String type, String message) {
        try {
            Map<String, String> data = new HashMap<>();
            data.put("type", type);
            data.put("message", message);
            emitter.send(SseEmitter.event().data(JSON.toJSONString(data)));
        } catch (Exception e) {
            log.warn("Failed to send SSE event: {}", e.getMessage());
        }
    }

    public void completeEmitter(SseEmitter emitter) {
        try {
            emitter.complete();
        } catch (Exception ex) {
            log.warn("Failed to complete SSE emitter: {}", ex.getMessage());
        }
    }
}
