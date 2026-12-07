package com.huidiandian.ai.adapter;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.ai.config.DeepSeekAiConfig;
import com.huidiandian.ai.domain.AiModelConfig;
import com.huidiandian.ai.service.IAiModelConfigService;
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
    private IAiModelConfigService aiModelConfigService;

    @Autowired
    private LowcodeAgentLlmGate llmGate;

    private OkHttpClient client;

    @PostConstruct
    public void init() {
        this.client = buildHttpClient();
        log.info("DeepSeekAiAdapter 初始化完成，思考模式：{}，reasoning_effort：{}，callTimeout：{}s",
                config.isThinkingEnabled() ? "enabled" : "disabled",
                config.getReasoningEffort(),
                config.getCallTimeoutSeconds());
    }

    /**
     * 简单文本生成（同步，使用数据库默认模型）
     */
    public String generateText(String systemPrompt, String userPrompt) {
        AiModelConfig defaultConfig = getDefaultConfig();
        return generateText(systemPrompt, userPrompt, defaultConfig.getModelName(),
                defaultConfig.getApiKey(), defaultConfig.getBaseUrl(), null);
    }

    /**
     * 简单文本生成（同步，支持自定义模型）
     */
    public String generateText(String systemPrompt, String userPrompt, String modelName) {
        return generateTextMeasured(systemPrompt, userPrompt, modelName).getContent();
    }

    /**
     * 简单文本生成（同步，支持自定义模型与生成参数）
     */
    public String generateText(String systemPrompt, String userPrompt, String modelName,
            DeepSeekGenerateOptions options) {
        return generateTextMeasured(systemPrompt, userPrompt, modelName, options).getContent();
    }

    /**
     * 简单文本生成（同步，支持自定义模型、API Key、基础地址及生成参数）
     */
    public String generateText(String systemPrompt, String userPrompt, String modelName,
            String apiKey, String baseUrl, DeepSeekGenerateOptions options) {
        return generateTextMeasured(systemPrompt, userPrompt, modelName, apiKey, baseUrl, options).getContent();
    }

    /**
     * 结构化文本生成（同步，使用数据库默认模型）
     */
    public AiGenerationResult generateTextMeasured(String systemPrompt, String userPrompt) {
        AiModelConfig defaultConfig = getDefaultConfig();
        return generateTextMeasured(systemPrompt, userPrompt, defaultConfig.getModelName(),
                defaultConfig.getApiKey(), defaultConfig.getBaseUrl(), null);
    }

    /**
     * 结构化文本生成（同步，支持自定义模型）
     */
    public AiGenerationResult generateTextMeasured(String systemPrompt, String userPrompt, String modelName) {
        return generateTextMeasured(systemPrompt, userPrompt, modelName, null);
    }

    /**
     * 结构化文本生成（同步，支持自定义模型与生成参数）
     */
    public AiGenerationResult generateTextMeasured(String systemPrompt, String userPrompt, String modelName,
            DeepSeekGenerateOptions options) {
        AiModelConfig defaultConfig = getDefaultConfig();
        return generateTextMeasured(systemPrompt, userPrompt, modelName,
                defaultConfig.getApiKey(), defaultConfig.getBaseUrl(), options);
    }

    /**
     * 结构化文本生成（同步，支持自定义模型、API Key、基础地址及生成参数）
     */
    public AiGenerationResult generateTextMeasured(String systemPrompt, String userPrompt, String modelName,
            String apiKey, String baseUrl, DeepSeekGenerateOptions options) {
        if (apiKey == null || apiKey.trim().isEmpty()) {
            throw new ServiceException("API Key 未配置，无法调用大模型");
        }
        if (baseUrl == null || baseUrl.trim().isEmpty()) {
            throw new ServiceException("Base URL 未配置，无法调用大模型");
        }
        if (this.client == null) {
            this.client = buildHttpClient();
        }
        String url = baseUrl + CHAT_COMPLETION_PATH;
        Map<String, Object> reqMap = buildRequestParams(systemPrompt, userPrompt, modelName, options);
        String reqJson = JSON.toJSONString(reqMap);
        log.info("发起大模型请求 | 接口：{} | 模型：{} | 请求体大小：{}KB",
                url, modelName, reqJson.getBytes().length / 1024);

        RequestBody body = RequestBody.create(JSON_MEDIA, reqJson);
        Request request = new Request.Builder()
                .url(url)
                .post(body)
                .addHeader("Content-Type", "application/json")
                .addHeader("Authorization", "Bearer " + apiKey)
                .build();

        llmGate.acquire();
        try {
            return executeWithRetryMeasured(request, modelName);
        } finally {
            llmGate.release();
        }
    }

    private AiGenerationResult executeWithRetryMeasured(Request request, String modelName) {
        Exception lastException = null;
        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            long callStarted = System.currentTimeMillis();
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
                long elapsed = System.currentTimeMillis() - callStarted;
                return parseGenerationResult(responseBody, modelName, elapsed);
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

    /**
     * 解析 DeepSeek 响应为结构化结果（含 usage，供单测调用）。
     */
    AiGenerationResult parseGenerationResult(String responseBody, String modelName, long elapsedMs) {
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
        if (content == null || content.isEmpty()) {
            if (reasoningContent != null && !reasoningContent.isEmpty()) {
                log.info("DeepSeek content 为空，回退使用 reasoning_content（{} 字符）", reasoningContent.length());
                content = reasoningContent;
            } else {
                throw new ServiceException("DeepSeek 响应内容为空: " + responseBody);
            }
        } else if (reasoningContent != null && !reasoningContent.isEmpty()) {
            log.debug("DeepSeek 思考链长度：{} 字符，最终 content：{} 字符",
                    reasoningContent.length(), content.length());
        }

        AiGenerationResult result = new AiGenerationResult();
        result.setContent(content);
        result.setModel(StringUtils.isNotEmpty(json.getString("model")) ? json.getString("model") : modelName);
        result.setRequestId(json.getString("id"));
        result.setElapsedMs(elapsedMs);
        JSONObject usage = json.getJSONObject("usage");
        if (usage != null) {
            result.setInputTokens(usage.getInteger("prompt_tokens"));
            result.setOutputTokens(usage.getInteger("completion_tokens"));
            result.setTotalTokens(usage.getInteger("total_tokens"));
        }
        return result;
    }

    private OkHttpClient buildHttpClient() {
        return new OkHttpClient.Builder()
                .connectTimeout(config.getConnectTimeoutSeconds(), TimeUnit.SECONDS)
                .readTimeout(config.getReadTimeoutSeconds(), TimeUnit.SECONDS)
                .writeTimeout(config.getWriteTimeoutSeconds(), TimeUnit.SECONDS)
                .callTimeout(config.getCallTimeoutSeconds(), TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build();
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
        AiModelConfig defaultConfig = getDefaultConfig();
        return parseGenerationResult(responseBody, defaultConfig.getModelName(), 0L).getContent();
    }

    /**
     * 获取数据库默认模型配置，无记录时抛出异常
     */
    private AiModelConfig getDefaultConfig() {
        AiModelConfig defaultConfig = aiModelConfigService.selectDefaultConfig();
        if (defaultConfig == null) {
            throw new ServiceException("未配置有效的大模型");
        }
        return defaultConfig;
    }

    /**
     * 流式文本生成（异步，支持自定义模型、API Key、基础地址并往 SseEmitter 发送数据）
     */
    public void streamChat(String systemPrompt, String userPrompt, String modelName,
            String apiKey, String baseUrl, String taskId, org.springframework.web.servlet.mvc.method.annotation.SseEmitter emitter) {
        if (apiKey == null || apiKey.trim().isEmpty()) {
            throw new ServiceException("API Key 未配置，无法调用大模型");
        }
        if (baseUrl == null || baseUrl.trim().isEmpty()) {
            throw new ServiceException("Base URL 未配置，无法调用大模型");
        }
        if (this.client == null) {
            this.client = buildHttpClient();
        }

        String url = baseUrl + CHAT_COMPLETION_PATH;
        Map<String, Object> reqMap = buildRequestParams(systemPrompt, userPrompt, modelName, null);
        reqMap.put("stream", true); // 强制启用流式返回
        String reqJson = JSON.toJSONString(reqMap);

        log.info("发起大模型流式请求 | 接口：{} | 模型：{} | 请求体大小：{}KB",
                url, modelName, reqJson.getBytes(java.nio.charset.StandardCharsets.UTF_8).length / 1024);

        RequestBody body = RequestBody.create(JSON_MEDIA, reqJson);
        Request okRequest = new Request.Builder()
                .url(url)
                .post(body)
                .addHeader("Content-Type", "application/json")
                .addHeader("Accept", "text/event-stream")
                .addHeader("Authorization", "Bearer " + apiKey)
                .build();

        java.util.concurrent.Executors.newSingleThreadExecutor().execute(() -> {
            llmGate.acquire();
            try (Response okResponse = client.newCall(okRequest).execute()) {
                if (!okResponse.isSuccessful()) {
                    String errorContent = okResponse.body() != null ? okResponse.body().string() : "无错误内容";
                    String errorMsg = String.format("流式请求失败：HTTP %d，错误信息：%s",
                            okResponse.code(), errorContent);
                    log.error(errorMsg);
                    emitter.send(org.springframework.web.servlet.mvc.method.annotation.SseEmitter.event().data("Error: " + errorMsg));
                    emitter.completeWithError(new RuntimeException(errorMsg));
                    return;
                }
                if (okResponse.body() == null) {
                    emitter.send(org.springframework.web.servlet.mvc.method.annotation.SseEmitter.event().data("Error: 响应体为空"));
                    emitter.completeWithError(new RuntimeException("响应体为空"));
                    return;
                }
                try (java.io.BufferedReader reader = new java.io.BufferedReader(
                        new java.io.InputStreamReader(okResponse.body().byteStream(), java.nio.charset.StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        line = line.trim();
                        if (line.isEmpty()) { continue; }
                        if (line.startsWith("id:") || line.startsWith("event:") || line.startsWith(":")) { continue; }
                        if (!line.startsWith("data:")) { continue; }
                        String jsonSegment = line.substring(5).trim();
                        if ("[DONE]".equals(jsonSegment)) { break; }
                        String deltaContent = parseStreamSegment(jsonSegment);
                        if (deltaContent != null && !deltaContent.isEmpty()) {
                            try {
                                emitter.send(org.springframework.web.servlet.mvc.method.annotation.SseEmitter.event().data(deltaContent));
                            } catch (java.io.IOException e) {
                                log.warn("客户端已断开连接，停止流式发送");
                                return;
                            }
                        }
                    }
                    emitter.send(org.springframework.web.servlet.mvc.method.annotation.SseEmitter.event().data("[DONE]"));
                    emitter.complete();
                }
            } catch (Exception e) {
                log.error("流式生成发生异常", e);
                try {
                    emitter.send(org.springframework.web.servlet.mvc.method.annotation.SseEmitter.event().data("Error: " + e.getMessage()));
                } catch (java.io.IOException ex) {
                    log.error("发送错误信息失败", ex);
                }
                emitter.completeWithError(e);
            } finally {
                llmGate.release();
            }
        });
    }

    private String parseStreamSegment(String jsonSegment) {
        try {
            JSONObject jsonObject = JSON.parseObject(jsonSegment);
            if (jsonObject.containsKey("choices")) {
                JSONArray choicesArray = jsonObject.getJSONArray("choices");
                if (choicesArray != null && !choicesArray.isEmpty()) {
                    JSONObject firstChoice = choicesArray.getJSONObject(0);
                    if (firstChoice != null && firstChoice.containsKey("delta")) {
                        JSONObject delta = firstChoice.getJSONObject("delta");
                        if (delta != null && delta.containsKey("content")) {
                            return delta.getString("content");
                        }
                    }
                }
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }
}