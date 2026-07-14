package com.huidiandian.ai.service.lowcode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.huidiandian.ai.adapter.DeepSeekAiAdapter;
import com.huidiandian.ai.adapter.DeepSeekGenerateOptions;
import com.huidiandian.ai.config.LowcodeAgentProperties;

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

    @Value("${ai.deepseek.model:deepseek-v4-pro}")
    private String modelName;

    public String generate(String stepName, String systemPrompt, String userPrompt) {
        return generate(stepName, systemPrompt, userPrompt, 0);
    }

    public String generate(String stepName, String systemPrompt, String userPrompt, int attempt) {
        return generate(stepName, systemPrompt, userPrompt, attempt, null);
    }

    /**
     * 带 temperature / thinking 覆盖的生成方法。
     * temperatureOverride 为 null 时使用配置默认 temperature；
     * thinkingEnabledOverride 为 null 时遵循 agent.disable-thinking 配置。
     */
    public String generate(String stepName, String systemPrompt, String userPrompt, int attempt,
            Double temperatureOverride) {
        return generate(stepName, systemPrompt, userPrompt, attempt, temperatureOverride, null);
    }

    public String generate(String stepName, String systemPrompt, String userPrompt, int attempt,
            Double temperatureOverride, Boolean thinkingEnabledOverride) {
        LowcodeAgentProperties.Llm llm = agentProperties.getLlm();
        double temperature = temperatureOverride != null ? temperatureOverride : llm.getTemperature();
        DeepSeekGenerateOptions.Builder optionsBuilder = DeepSeekGenerateOptions.builder()
                .temperature(temperature);
        if (llm.getSeed() != null) {
            optionsBuilder.seed(llm.getSeed());
        }
        if (thinkingEnabledOverride != null) {
            optionsBuilder.thinkingEnabled(thinkingEnabledOverride);
        } else if (llm.isDisableThinking()) {
            optionsBuilder.thinkingEnabled(false);
        }
        DeepSeekGenerateOptions options = optionsBuilder.build();

        if (llm.isLogStepOutput()) {
            log.info("Agent LLM [{}] attempt={} model={} temperature={} thinking={} userChars={}",
                    stepName, attempt, modelName, temperature,
                    options.getThinkingEnabled(),
                    userPrompt != null ? userPrompt.length() : 0);
        }

        String result = deepSeekAiAdapter.generateText(systemPrompt, userPrompt, modelName, options);

        if (llm.isLogStepOutput()) {
            log.info("Agent LLM [{}] attempt={} responseChars={} preview={}",
                    stepName, attempt, result != null ? result.length() : 0, preview(result));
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
