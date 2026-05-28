package com.huidiandian.thirdparty.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * MiniMax AI 服务配置
 * 
 * @author huidiandian
 */
@Configuration
@ConfigurationProperties(prefix = "ai.minimax")
public class MiniMaxAiConfig {

    /** MiniMax API Key */
    private String apiKey;

    /** API 请求地址（默认国内版） */
    private String baseUrl = "https://api.minimaxi.com";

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
}
