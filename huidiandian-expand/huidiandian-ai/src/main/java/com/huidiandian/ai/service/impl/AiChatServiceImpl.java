package com.huidiandian.ai.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import com.huidiandian.ai.service.IAiChatService;
import com.huidiandian.ai.service.IAiModelConfigService;
import com.huidiandian.ai.domain.AiModelConfig;
import com.huidiandian.ai.adapter.DeepSeekAiAdapter;
import com.huidiandian.thirdparty.aliyun.MiniMaxAiAdapter;
import com.huidiandian.common.exception.ServiceException;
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
    private IAiModelConfigService aiModelConfigService;

    @Autowired
    private DeepSeekAiAdapter deepSeekAiAdapter;

    @Autowired
    private MiniMaxAiAdapter miniMaxAiAdapter;

    private static final ExecutorService executor = Executors.newCachedThreadPool();

    @Override
    public SseEmitter streamChat(String content, String taskId, SseEmitter emitter) {
        try {
            AiModelConfig modelConfig = aiModelConfigService.selectDefaultConfig();
            if (modelConfig == null) {
                throw new ServiceException("未配置有效的大模型");
            }
            
            deepSeekAiAdapter.streamChat(
                    "你是一个得力的助手。", 
                    content, 
                    modelConfig.getModelName(), 
                    modelConfig.getApiKey(), 
                    modelConfig.getBaseUrl(), 
                    taskId, 
                    emitter
            );
        } catch (Exception e) {
            try {
                emitter.send(SseEmitter.event().data("Error: " + e.getMessage()));
            } catch (IOException ex) {
                ex.printStackTrace();
            }
            emitter.completeWithError(e);
        }
        return emitter;
    }

    /**
     * 固定调用 MiniMax 的流式对话实现（用于页面生成等高 Token 消耗场景）
     */
    @Override
    public SseEmitter streamChatMiniMax(String content, String taskId, SseEmitter emitter) {
        AiModelConfig modelConfig = aiModelConfigService.selectDefaultConfig();
        if (modelConfig == null) {
            throw new ServiceException("未配置有效的大模型");
        }
        String systemPrompt = "【系统角色】你是一个专业、高效的 AI 助手。" +
                "请直接回答用户的问题，提供准确、简洁的答案。\n";
        miniMaxAiAdapter.streamChat(systemPrompt, content,
                modelConfig.getModelName(), modelConfig.getApiKey(), modelConfig.getBaseUrl(),
                taskId, emitter);
        return emitter;
    }
}
