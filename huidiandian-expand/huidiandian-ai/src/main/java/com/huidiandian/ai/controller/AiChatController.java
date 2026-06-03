package com.huidiandian.ai.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.huidiandian.ai.domain.vo.AiChatVo;

import com.huidiandian.ai.service.IAiChatService;
import com.huidiandian.common.core.controller.BaseController;

/**
 * AI对话接口
 * 
 * @author huidiandian
 */
@RestController
@RequestMapping("/ai/chat")
public class AiChatController extends BaseController {
    @Autowired
    private IAiChatService chatService;

    /**
     * 流式对话
     * 
     * @param vo 对话参数
     * @return SseEmitter
     */
    @PostMapping(value = "/stream", produces = "text/event-stream")
    public SseEmitter streamChat(@RequestBody AiChatVo vo) {
        // 设置超时时间为 5 分钟，防止长文本生成时提前超时
        SseEmitter emitter = new SseEmitter(300000L);
        return chatService.streamChat(vo.getContent(), vo.getTaskId(), emitter);
    }

    /**
     * 固定调用 MiniMax 的流式对话（用于页面生成等高 Token 消耗场景）
     *
     * @param vo 对话参数
     * @return SseEmitter
     */
    @PostMapping(value = "/stream/minimax", produces = "text/event-stream")
    public SseEmitter streamChatMiniMax(@RequestBody AiChatVo vo) {
        // 设置超时时间为 10 分钟，适配大内容生成场景
        SseEmitter emitter = new SseEmitter(600000L);
        return chatService.streamChatMiniMax(vo.getContent(), vo.getTaskId(), emitter);
    }

    /**
     * 低代码开发步骤的单独流式对话接口 (内置 MCP 自反思修正循环)
     *
     * @param vo 对话参数
     * @return SseEmitter
     */
    @PostMapping(value = "/stream/lowcode", produces = "text/event-stream")
    public SseEmitter streamChatLowCode(@RequestBody AiChatVo vo) {
        // 设置超时时间为 10 分钟，适配大内容生成场景并执行校验重试
        SseEmitter emitter = new SseEmitter(600000L);
        return chatService.streamChatLowCode(vo.getContent(), vo.getTaskId(), emitter);
    }
}
