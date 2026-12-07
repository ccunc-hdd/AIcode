package com.huidiandian.ai.service.lowcode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * 静默 SseEmitter：用于后台无感知编译场景。
 * 将所有推流消息重定向到日志，不实际向客户端推送，避免空指针异常。
 */
public class SilentSseEmitter extends SseEmitter {

    private static final Logger log = LoggerFactory.getLogger(SilentSseEmitter.class);

    private final String taskLabel;

    public SilentSseEmitter(String taskLabel) {
        super(0L);
        this.taskLabel = taskLabel;
    }

    @Override
    public void send(SseEventBuilder builder) {
        // 静默模式：不推流，仅记录日志
        log.debug("[SilentCompile][{}] SSE event suppressed", taskLabel);
    }

    @Override
    public void complete() {
        // 静默模式：不执行实际 complete，避免触发回调链
        log.debug("[SilentCompile][{}] complete() suppressed", taskLabel);
    }

    @Override
    public void completeWithError(Throwable ex) {
        log.warn("[SilentCompile][{}] completeWithError suppressed: {}", taskLabel, ex.getMessage());
    }
}
