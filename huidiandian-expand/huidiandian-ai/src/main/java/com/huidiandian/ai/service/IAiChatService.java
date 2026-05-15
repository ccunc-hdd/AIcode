package com.huidiandian.ai.service;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * AI对话Service接口
 * 
 * @author huidiandian
 */
public interface IAiChatService {
    /**
     * 流式对话
     * 
     * @param content 对话内容
     * @param taskId  任务ID
     * @param emitter SseEmitter
     * @return SseEmitter
     */
    public SseEmitter streamChat(String content, String taskId, SseEmitter emitter);
}
