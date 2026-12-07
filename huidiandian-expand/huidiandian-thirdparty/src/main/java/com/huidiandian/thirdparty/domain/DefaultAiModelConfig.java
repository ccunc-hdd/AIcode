package com.huidiandian.thirdparty.domain;

/**
 * 默认AI模型配置值对象（跨模块桥接用）
 */
public class DefaultAiModelConfig {

    private final String modelName;
    private final String apiKey;
    private final String baseUrl;

    public DefaultAiModelConfig(String modelName, String apiKey, String baseUrl) {
        this.modelName = modelName;
        this.apiKey = apiKey;
        this.baseUrl = baseUrl;
    }

    public String getModelName() {
        return modelName;
    }

    public String getApiKey() {
        return apiKey;
    }

    public String getBaseUrl() {
        return baseUrl;
    }
}
