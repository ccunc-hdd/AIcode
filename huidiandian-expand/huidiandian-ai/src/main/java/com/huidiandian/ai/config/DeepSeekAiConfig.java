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
    private String model = "deepseek-v4-pro";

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
}