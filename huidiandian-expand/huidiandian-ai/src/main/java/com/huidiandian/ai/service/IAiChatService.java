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

    /**
     * 固定调用 MiniMax 的流式对话（用于页面生成等高 Token 消耗场景）
     *
     * @param content 对话内容
     * @param taskId  任务ID
     * @param emitter SseEmitter
     * @return SseEmitter
     */
    public SseEmitter streamChatMiniMax(String content, String taskId, SseEmitter emitter);

    /**
     * 低代码专属步骤流式对话接口 (自带自动反思校验循环)
     *
     * @param content 对话内容
     * @param taskId  任务ID
     * @param emitter SseEmitter
     * @return SseEmitter
     */
    public SseEmitter streamChatLowCode(String content, String taskId, SseEmitter emitter);
}
