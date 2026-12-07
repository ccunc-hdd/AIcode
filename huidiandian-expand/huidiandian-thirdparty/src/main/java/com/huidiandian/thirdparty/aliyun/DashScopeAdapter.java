package com.huidiandian.thirdparty.aliyun;

import com.alibaba.dashscope.aigc.generation.Generation;
import com.alibaba.dashscope.aigc.generation.GenerationParam;
import com.alibaba.dashscope.aigc.generation.GenerationResult;
import com.alibaba.dashscope.common.Message;
import com.alibaba.dashscope.common.Role;
import com.alibaba.dashscope.exception.ApiException;
import com.alibaba.dashscope.exception.InputRequiredException;
import com.alibaba.dashscope.exception.NoApiKeyException;
import com.alibaba.dashscope.protocol.Protocol;
import com.huidiandian.thirdparty.domain.DefaultAiModelConfig;
import com.huidiandian.thirdparty.service.DefaultAiModelConfigProvider;
import com.huidiandian.common.exception.ServiceException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

/**
 * 阿里云 DashScope (通义千问) 适配器
 */
@Component
public class DashScopeAdapter {

    @Autowired
    private DefaultAiModelConfigProvider defaultConfigProvider;

    /**
     * 简单文本生成 (同步)
     * @param systemPrompt 系统提示词
     * @param userPrompt 用户提示词
     * @return 生成的文本内容
     */
    public String generateText(String systemPrompt, String userPrompt) {
        DefaultAiModelConfig defaultConfig = defaultConfigProvider.getDefaultConfig();
        try {
            Generation gen = new Generation(Protocol.HTTP.getValue(), defaultConfig.getBaseUrl());
            Message systemMsg = Message.builder()
                    .role(Role.SYSTEM.getValue())
                    .content(systemPrompt)
                    .build();
            Message userMsg = Message.builder()
                    .role(Role.USER.getValue())
                    .content(userPrompt)
                    .build();

            GenerationParam param = GenerationParam.builder()
                    .apiKey(defaultConfig.getApiKey())
                    .model(defaultConfig.getModelName())
                    .messages(Arrays.asList(systemMsg, userMsg))
                    .resultFormat(GenerationParam.ResultFormat.MESSAGE)
                    .build();

            GenerationResult result = gen.call(param);
            return result.getOutput().getChoices().get(0).getMessage().getContent();
        } catch (NoApiKeyException | InputRequiredException | ApiException e) {
            throw new ServiceException("阿里云大模型调用失败: " + e.getMessage());
        }
    }

    /**
     * 简单文本生成 (同步，支持自定义模型，例如 deepseek-v3)
     * @param systemPrompt 系统提示词
     * @param userPrompt 用户提示词
     * @param modelName 大模型名称
     * @return 生成的文本内容
     */
    public String generateText(String systemPrompt, String userPrompt, String modelName) {
        DefaultAiModelConfig defaultConfig = defaultConfigProvider.getDefaultConfig();
        try {
            Generation gen = new Generation(Protocol.HTTP.getValue(), defaultConfig.getBaseUrl());
            Message systemMsg = Message.builder()
                    .role(Role.SYSTEM.getValue())
                    .content(systemPrompt)
                    .build();
            Message userMsg = Message.builder()
                    .role(Role.USER.getValue())
                    .content(userPrompt)
                    .build();

            GenerationParam param = GenerationParam.builder()
                    .apiKey(defaultConfig.getApiKey())
                    .model(modelName)
                    .messages(Arrays.asList(systemMsg, userMsg))
                    .resultFormat(GenerationParam.ResultFormat.MESSAGE)
                    .build();

            GenerationResult result = gen.call(param);
            return result.getOutput().getChoices().get(0).getMessage().getContent();
        } catch (NoApiKeyException | InputRequiredException | ApiException e) {
            throw new ServiceException("阿里云大模型调用失败 (" + modelName + "): " + e.getMessage());
        }
    }

    /**
     * 多轮对话生成
     * @param messages 对话历史
     * @return 响应内容
     */
    public String chat(List<Message> messages) {
        DefaultAiModelConfig defaultConfig = defaultConfigProvider.getDefaultConfig();
        try {
            Generation gen = new Generation(Protocol.HTTP.getValue(), defaultConfig.getBaseUrl());
            GenerationParam param = GenerationParam.builder()
                    .apiKey(defaultConfig.getApiKey())
                    .model(defaultConfig.getModelName())
                    .messages(messages)
                    .resultFormat(GenerationParam.ResultFormat.MESSAGE)
                    .build();

            GenerationResult result = gen.call(param);
            return result.getOutput().getChoices().get(0).getMessage().getContent();
        } catch (Exception e) {
            throw new ServiceException("阿里云大模型对话失败: " + e.getMessage());
        }
    }

    /**
     * 多轮对话生成 (支持自定义模型，例如 deepseek-v3)
     * @param messages 对话历史
     * @param modelName 大模型名称
     * @return 响应内容
     */
    public String chat(List<Message> messages, String modelName) {
        DefaultAiModelConfig defaultConfig = defaultConfigProvider.getDefaultConfig();
        try {
            Generation gen = new Generation(Protocol.HTTP.getValue(), defaultConfig.getBaseUrl());
            GenerationParam param = GenerationParam.builder()
                    .apiKey(defaultConfig.getApiKey())
                    .model(modelName)
                    .messages(messages)
                    .resultFormat(GenerationParam.ResultFormat.MESSAGE)
                    .build();

            GenerationResult result = gen.call(param);
            return result.getOutput().getChoices().get(0).getMessage().getContent();
        } catch (Exception e) {
            throw new ServiceException("阿里云大模型对话失败 (" + modelName + "): " + e.getMessage());
        }
    }
}

