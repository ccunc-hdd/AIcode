package com.huidiandian.ai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * DeepSeek AI 服务配置
 *
 * @author huidiandian
 */
@Configuration
@ConfigurationProperties(prefix = "ai.deepseek")
public class DeepSeekAiConfig {

    /** DeepSeek API Key */
    private String apiKey;

    /** API 请求地址 */
    private String baseUrl = "https://api.deepseek.com";

    /** 默认模型名称 */
    private String model = "deepseek-v4-flash";

    /** 思考模式配置 */
    private Thinking thinking = new Thinking();

    /** HTTP 客户端超时配置 */
    private HttpClient httpClient = new HttpClient();

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public Thinking getThinking() {
        return thinking;
    }

    public void setThinking(Thinking thinking) {
        this.thinking = thinking != null ? thinking : new Thinking();
    }

    public boolean isThinkingEnabled() {
        return thinking != null && thinking.isEnabled();
    }

    public String getReasoningEffort() {
        return thinking != null ? thinking.getReasoningEffort() : "high";
    }

    public HttpClient getHttpClient() {
        return httpClient;
    }

    public void setHttpClient(HttpClient httpClient) {
        this.httpClient = httpClient != null ? httpClient : new HttpClient();
    }

    public int getConnectTimeoutSeconds() {
        return httpClient.getConnectTimeoutSeconds();
    }

    public int getReadTimeoutSeconds() {
        return httpClient.getReadTimeoutSeconds();
    }

    public int getWriteTimeoutSeconds() {
        return httpClient.getWriteTimeoutSeconds();
    }

    public int getCallTimeoutSeconds() {
        return httpClient.getCallTimeoutSeconds();
    }

    /**
     * OkHttp 超时参数（页面优化等大 Prompt 场景需适当放宽）
     */
    public static class HttpClient {

        private int connectTimeoutSeconds = 15;
        /** 等待模型响应，默认 10 分钟，与页面优化 SSE 超时对齐 */
        private int readTimeoutSeconds = 600;
        private int writeTimeoutSeconds = 60;
        private int callTimeoutSeconds = 600;

        public int getConnectTimeoutSeconds() {
            return connectTimeoutSeconds;
        }

        public void setConnectTimeoutSeconds(int connectTimeoutSeconds) {
            this.connectTimeoutSeconds = connectTimeoutSeconds;
        }

        public int getReadTimeoutSeconds() {
            return readTimeoutSeconds;
        }

        public void setReadTimeoutSeconds(int readTimeoutSeconds) {
            this.readTimeoutSeconds = readTimeoutSeconds;
        }

        public int getWriteTimeoutSeconds() {
            return writeTimeoutSeconds;
        }

        public void setWriteTimeoutSeconds(int writeTimeoutSeconds) {
            this.writeTimeoutSeconds = writeTimeoutSeconds;
        }

        public int getCallTimeoutSeconds() {
            return callTimeoutSeconds;
        }

        public void setCallTimeoutSeconds(int callTimeoutSeconds) {
            this.callTimeoutSeconds = callTimeoutSeconds;
        }
    }

    /**
     * DeepSeek 思考模式参数，对应 API thinking / reasoning_effort
     */
    public static class Thinking {

        /** 是否开启思考模式 */
        private boolean enabled = false;

        /**
         * 思考力度：high / max（low、medium 会映射为 high，xhigh 映射为 max）
         */
        private String reasoningEffort = "high";

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getReasoningEffort() {
            return reasoningEffort;
        }

        public void setReasoningEffort(String reasoningEffort) {
            this.reasoningEffort = reasoningEffort;
        }
    }
}