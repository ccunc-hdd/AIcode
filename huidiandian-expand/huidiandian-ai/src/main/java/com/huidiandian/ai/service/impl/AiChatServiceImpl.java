package com.huidiandian.ai.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import com.huidiandian.ai.service.IAiChatService;
import com.huidiandian.thirdparty.aliyun.DashScopeAdapter;
import com.huidiandian.thirdparty.aliyun.MiniMaxAiAdapter;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * AI对话Service业务层处理
 * 
 * @author huidiandian
 */
@Service("aiChatService")
public class AiChatServiceImpl implements IAiChatService {
    @Autowired
    private DashScopeAdapter dashScopeAdapter;

    @Autowired
    private MiniMaxAiAdapter miniMaxAiAdapter;

    private static final ExecutorService executor = Executors.newCachedThreadPool();

    /**
     * 流式对话实现 (模拟流式，实际调用同步接口或根据具体SDK实现流式)
     */
    @Override
    public SseEmitter streamChat(String content, String taskId, SseEmitter emitter) {
        executor.execute(() -> {
            try {
                // 这里可以根据实际 DashScope SDK 的流式 API 进行调整
                // 目前先调用同步接口并一次性返回，或分段模拟
                String response = dashScopeAdapter.generateText("你是一个得力的助手。", content);

                // 分段发送模拟流式效果
                if (response != null) {
                    String[] chunks = response.split("(?<=\\G.{10})"); // 每10个字符一段
                    for (String chunk : chunks) {
                        emitter.send(SseEmitter.event().data(chunk));
                        Thread.sleep(50);
                    }
                }
                emitter.send(SseEmitter.event().data("[DONE]"));
                emitter.complete();
            } catch (Exception e) {
                try {
                    emitter.send(SseEmitter.event().data("Error: " + e.getMessage()));
                } catch (IOException ex) {
                    ex.printStackTrace();
                }
                emitter.completeWithError(e);
            }
        });
        return emitter;
    }

    /**
     * 固定调用 MiniMax 的流式对话实现（用于页面生成等高 Token 消耗场景）
     */
    @Override
    public SseEmitter streamChatMiniMax(String content, String taskId, SseEmitter emitter) {
        String systemPrompt = "【系统角色】你是一个专业、高效的 AI 助手。" +
                "请直接回答用户的问题，提供准确、简洁的答案。\n";
        miniMaxAiAdapter.streamChat(systemPrompt, content, taskId, emitter);
        return emitter;
    }
}
