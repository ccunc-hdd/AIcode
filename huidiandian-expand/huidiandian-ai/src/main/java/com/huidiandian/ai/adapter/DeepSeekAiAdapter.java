package com.huidiandian.ai.adapter;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.ai.config.DeepSeekAiConfig;
import com.huidiandian.ai.service.lowcode.LowcodeAgentLlmGate;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * DeepSeek 大模型适配器（OpenAI 兼容接口）
 */
@Component
public class DeepSeekAiAdapter {

    private static final Logger log = LoggerFactory.getLogger(DeepSeekAiAdapter.class);

    private static final String CHAT_COMPLETION_PATH = "/chat/completions";
    private static final MediaType JSON_MEDIA = MediaType.get("application/json; charset=utf-8");
    private static final int DEFAULT_MAX_TOKENS = 65536;
    private static final int MAX_RETRIES = 3;
    private static final long RETRY_BASE_DELAY_MS = 3000L;

    @Autowired
    private DeepSeekAiConfig config;

    @Autowired
    private LowcodeAgentLlmGate llmGate;

    private OkHttpClient client;

    @PostConstruct
    public void init() {
        String apiKey = config.getApiKey();
        if (apiKey == null || apiKey.trim().isEmpty()) {
            log.error("DeepSeek API Key 未配置！请检查 ai.deepseek.apiKey 配置项");
            return;
        }
        this.client = new OkHttpClient.Builder()
                .connectTimeout(60, TimeUnit.SECONDS)
                .readTimeout(1800, TimeUnit.SECONDS)
                .writeTimeout(300, TimeUnit.SECONDS)
                .callTimeout(3600, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build();
        log.info("DeepSeekAiAdapter 初始化完成，API 地址：{}，思考模式：{}，reasoning_effort：{}",
                config.getBaseUrl(),
                config.isThinkingEnabled() ? "enabled" : "disabled",
                config.getReasoningEffort());
    }

    /**
     * 简单文本生成（同步，使用配置默认模型）
     */
    public String generateText(String systemPrompt, String userPrompt) {
        return generateText(systemPrompt, userPrompt, config.getModel());
    }

    /**
     * 简单文本生成（同步，支持自定义模型）
     */
    public String generateText(String systemPrompt, String userPrompt, String modelName) {
        return generateText(systemPrompt, userPrompt, modelName, null);
    }

    /**
     * 简单文本生成（同步，支持自定义模型与生成参数）
     */
    public String generateText(String systemPrompt, String userPrompt, String modelName,
            DeepSeekGenerateOptions options) {
        if (client == null) {
            throw new ServiceException("DeepSeek API Key 未配置，无法调用大模型");
        }
        String url = config.getBaseUrl() + CHAT_COMPLETION_PATH;
        Map<String, Object> reqMap = buildRequestParams(systemPrompt, userPrompt, modelName, options);
        String reqJson = JSON.toJSONString(reqMap);
        log.info("发起 DeepSeek 请求 | 模型：{} | 思考模式：{} | 请求体大小：{}KB",
                modelName, config.isThinkingEnabled() ? "enabled" : "disabled", reqJson.getBytes().length / 1024);

        RequestBody body = RequestBody.create(JSON_MEDIA, reqJson);
        Request request = new Request.Builder()
                .url(url)
                .post(body)
                .addHeader("Content-Type", "application/json")
                .addHeader("Authorization", "Bearer " + config.getApiKey())
                .build();

        llmGate.acquire();
        try {
            return executeWithRetry(request, modelName);
        } finally {
            llmGate.release();
        }
    }

    private String executeWithRetry(Request request, String modelName) {
        Exception lastException = null;
        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            try (Response response = client.newCall(request).execute()) {
                String responseBody = response.body() != null ? response.body().string() : "";
                if (!response.isSuccessful()) {
                    if (attempt < MAX_RETRIES && isRetryableHttpStatus(response.code())) {
                        log.warn("DeepSeek HTTP {} (第 {}/{} 次)，{}ms 后重试",
                                response.code(), attempt, MAX_RETRIES, RETRY_BASE_DELAY_MS * attempt);
                        sleepBeforeRetry(attempt);
                        continue;
                    }
                    throw new ServiceException("大模型调用失败 (" + modelName + "): " + responseBody);
                }
                return parseContent(responseBody);
            } catch (ServiceException e) {
                throw e;
            } catch (Exception e) {
                lastException = e;
                if (attempt < MAX_RETRIES && isRetryableException(e)) {
                    log.warn("DeepSeek 调用异常 (第 {}/{} 次): {}，{}ms 后重试",
                            attempt, MAX_RETRIES, e.getMessage(), RETRY_BASE_DELAY_MS * attempt);
                    sleepBeforeRetry(attempt);
                    continue;
                }
                break;
            }
        }
        String reason = lastException != null ? lastException.getMessage() : "未知错误";
        throw new ServiceException("大模型调用失败 (" + modelName + "): " + reason);
    }

    private boolean isRetryableHttpStatus(int statusCode) {
        return statusCode == 429 || statusCode == 502 || statusCode == 503 || statusCode == 504;
    }

    private boolean isRetryableException(Exception e) {
        String msg = e.getMessage() != null ? e.getMessage().toLowerCase() : "";
        return msg.contains("cancel")
                || msg.contains("reset")
                || msg.contains("timeout")
                || msg.contains("timed out")
                || msg.contains("connection")
                || msg.contains("broken pipe")
                || msg.contains("unexpected end of stream");
    }

    private void sleepBeforeRetry(int attempt) {
        try {
            Thread.sleep(RETRY_BASE_DELAY_MS * attempt);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new ServiceException("大模型调用被中断");
        }
    }

    private Map<String, Object> buildRequestParams(String systemPrompt, String userPrompt, String modelName,
            DeepSeekGenerateOptions options) {
        Map<String, Object> reqMap = new HashMap<>(8);
        reqMap.put("model", modelName);
        List<Map<String, String>> messages = new ArrayList<>();
        if (systemPrompt != null && !systemPrompt.isEmpty()) {
            Map<String, String> systemMsg = new HashMap<>();
            systemMsg.put("role", "system");
            systemMsg.put("content", systemPrompt);
            messages.add(systemMsg);
        }
        Map<String, String> userMsg = new HashMap<>();
        userMsg.put("role", "user");
        userMsg.put("content", userPrompt);
        messages.add(userMsg);
        reqMap.put("messages", messages);
        reqMap.put("stream", false);
        reqMap.put("max_tokens", DEFAULT_MAX_TOKENS);
        if (options != null && options.getTemperature() != null) {
            reqMap.put("temperature", options.getTemperature());
        }
        if (options != null && options.getSeed() != null) {
            reqMap.put("seed", options.getSeed());
        }
        boolean thinkingEnabled = config.isThinkingEnabled();
        if (options != null && options.getThinkingEnabled() != null) {
            thinkingEnabled = options.getThinkingEnabled();
        }
        Map<String, String> thinking = new HashMap<>(2);
        thinking.put("type", thinkingEnabled ? "enabled" : "disabled");
        reqMap.put("thinking", thinking);
        if (thinkingEnabled) {
            reqMap.put("reasoning_effort", config.getReasoningEffort());
        }
        return reqMap;
    }

    private String parseContent(String responseBody) {
        JSONObject json = JSON.parseObject(responseBody);
        JSONArray choices = json.getJSONArray("choices");
        if (choices == null || choices.isEmpty()) {
            throw new ServiceException("DeepSeek 响应无有效内容: " + responseBody);
        }
        JSONObject message = choices.getJSONObject(0).getJSONObject("message");
        if (message == null) {
            throw new ServiceException("DeepSeek 响应格式异常: " + responseBody);
        }
        String content = message.getString("content");
        String reasoningContent = message.getString("reasoning_content");
        if (content != null && !content.isEmpty()) {
            if (reasoningContent != null && !reasoningContent.isEmpty()) {
                log.debug("DeepSeek 思考链长度：{} 字符，最终 content：{} 字符",
                        reasoningContent.length(), content.length());
            }
            return content;
        }
        // deepseek-v4-pro 开启 thinking 时，可能将全部输出写入 reasoning_content 而 content 为空
        if (reasoningContent != null && !reasoningContent.isEmpty()) {
            log.info("DeepSeek content 为空，回退使用 reasoning_content（{} 字符）", reasoningContent.length());
            return reasoningContent;
        }
        throw new ServiceException("DeepSeek 响应内容为空: " + responseBody);
    }
}