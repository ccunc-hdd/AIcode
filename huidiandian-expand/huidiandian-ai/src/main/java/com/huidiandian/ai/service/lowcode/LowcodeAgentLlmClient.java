package com.huidiandian.ai.service.lowcode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.huidiandian.ai.adapter.AiGenerationResult;
import com.huidiandian.ai.adapter.DeepSeekAiAdapter;
import com.huidiandian.ai.adapter.DeepSeekGenerateOptions;
import com.huidiandian.ai.config.LowcodeAgentProperties;
import com.huidiandian.ai.domain.AiModelConfig;
import com.huidiandian.ai.service.IAiModelConfigService;
import com.huidiandian.common.exception.ServiceException;

/**
 * 一键转换 Agent 专用 LLM 客户端：统一 temperature / thinking / 步骤日志
 */
@Component
public class LowcodeAgentLlmClient {

    private static final Logger log = LoggerFactory.getLogger(LowcodeAgentLlmClient.class);
    private static final int LOG_PREVIEW_CHARS = 500;

    @Autowired
    private DeepSeekAiAdapter deepSeekAiAdapter;

    @Autowired
    private LowcodeAgentProperties agentProperties;

    @Autowired
    private IAiModelConfigService aiModelConfigService;

    public String generate(String stepName, String systemPrompt, String userPrompt) {
        return generate(stepName, systemPrompt, userPrompt, 0);
    }

    public String generate(String stepName, String systemPrompt, String userPrompt, int attempt) {
        return generate(stepName, systemPrompt, userPrompt, attempt, null);
    }

    /**
     * 带 temperature / thinking 覆盖的生成方法。
     * temperatureOverride 为 null 时使用配置默认 temperature；
     * thinkingEnabledOverride 为 null 时关闭思考（一键编写默认）；仅页面优化等显式传 true。
     */
    public String generate(String stepName, String systemPrompt, String userPrompt, int attempt,
            Double temperatureOverride) {
        return generate(stepName, systemPrompt, userPrompt, attempt, temperatureOverride, null);
    }

    public String generate(String stepName, String systemPrompt, String userPrompt, int attempt,
            Double temperatureOverride, Boolean thinkingEnabledOverride) {
        return generateMeasured(stepName, systemPrompt, userPrompt, attempt, temperatureOverride,
                thinkingEnabledOverride).getContent();
    }

    public AiGenerationResult generateMeasured(String stepName, String systemPrompt, String userPrompt) {
        return generateMeasured(stepName, systemPrompt, userPrompt, 0);
    }

    public AiGenerationResult generateMeasured(String stepName, String systemPrompt, String userPrompt, int attempt) {
        return generateMeasured(stepName, systemPrompt, userPrompt, attempt, null);
    }

    public AiGenerationResult generateMeasured(String stepName, String systemPrompt, String userPrompt, int attempt,
            Double temperatureOverride) {
        return generateMeasured(stepName, systemPrompt, userPrompt, attempt, temperatureOverride, null);
    }

    /**
     * 结构化生成：返回 content + usage + elapsedMs，供质量遥测使用。
     */
    public AiGenerationResult generateMeasured(String stepName, String systemPrompt, String userPrompt, int attempt,
            Double temperatureOverride, Boolean thinkingEnabledOverride) {
        AiModelConfig defaultConfig = aiModelConfigService.selectDefaultConfig();
        if (defaultConfig == null) {
            throw new ServiceException("未配置有效的大模型");
        }
        String modelName = defaultConfig.getModelName();

        LowcodeAgentProperties.Llm llm = agentProperties.getLlm();
        double temperature = temperatureOverride != null ? temperatureOverride : llm.getTemperature();
        DeepSeekGenerateOptions.Builder optionsBuilder = DeepSeekGenerateOptions.builder()
                .temperature(temperature);
        if (llm.getSeed() != null) {
            optionsBuilder.seed(llm.getSeed());
        }
        // 思考模式默认关闭（一键编写 / 解包优化）；仅调用方显式传 true 时开启（页面优化）
        if (thinkingEnabledOverride != null) {
            optionsBuilder.thinkingEnabled(thinkingEnabledOverride);
        } else {
            optionsBuilder.thinkingEnabled(false);
        }
        DeepSeekGenerateOptions options = optionsBuilder.build();

        if (llm.isLogStepOutput()) {
            log.info("Agent LLM [{}] attempt={} model={} temperature={} thinking={} userChars={}",
                    stepName, attempt, modelName, temperature,
                    options.getThinkingEnabled(),
                    userPrompt != null ? userPrompt.length() : 0);
        }

        AiGenerationResult result = deepSeekAiAdapter.generateTextMeasured(
                systemPrompt, userPrompt, modelName,
                defaultConfig.getApiKey(), defaultConfig.getBaseUrl(), options);
        if (result.getModel() == null || result.getModel().isEmpty()) {
            result.setModel(modelName);
        }

        if (llm.isLogStepOutput()) {
            String content = result.getContent();
            log.info("Agent LLM [{}] attempt={} responseChars={} tokens={} elapsedMs={} preview={}",
                    stepName, attempt,
                    content != null ? content.length() : 0,
                    result.getTotalTokens(),
                    result.getElapsedMs(),
                    preview(content));
        }
        return result;
    }

    private static String preview(String text) {
        if (text == null) {
            return "";
        }
        String normalized = text.replace('\r', ' ').replace('\n', ' ');
        if (normalized.length() <= LOG_PREVIEW_CHARS) {
            return normalized;
        }
        return normalized.substring(0, LOG_PREVIEW_CHARS) + "...";
    }
}
