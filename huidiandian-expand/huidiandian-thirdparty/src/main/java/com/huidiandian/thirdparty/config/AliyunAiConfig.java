package com.huidiandian.thirdparty.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 阿里云 AI 服务配置 (支持私有化内网部署)
 * 
 * @author hdd
 */
@Configuration
@ConfigurationProperties(prefix = "aliyun.ai")
public class AliyunAiConfig {
    /** 灵积模型 API Key */
    private String apiKey;
    
    /** 访问密钥 ID */
    private String accessKeyId;
    
    /** 访问密钥 Secret */
    private String accessKeySecret;

    /** 智能语音交互 AppKey */
    private String nlsAppKey;

    /** 
     * 【内网适配】API 网关域名 (IMS/Green/ASR)
     * 默认公网: ice.cn-shanghai.aliyuncs.com
     */
    private String endpoint = "ice.cn-shanghai.aliyuncs.com";

    /** 
     * 【内网适配】大模型服务地址 (DashScope)
     * 默认公网: https://dashscope.aliyuncs.com/api/v1
     */
    private String dashscopeEndpoint = "https://dashscope.aliyuncs.com/api/v1";

    /** 
     * 【内网适配】智能语音服务域名 
     * 默认: nls-meta.cn-shanghai.aliyuncs.com
     */
    private String nlsEndpoint = "nls-meta.cn-shanghai.aliyuncs.com";

    /**
     * 数字人应用 ID
     */
    private String avatarAppId;

    /**
     * 数字人租户 ID
     */
    private Long avatarTenantId;

    /**
     * 数字人服务域名
     * 默认: avatar.cn-zhangjiakou.aliyuncs.com
     */
    private String avatarEndpoint = "avatar.cn-zhangjiakou.aliyuncs.com";

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getAccessKeyId() {
        return accessKeyId;
    }

    public void setAccessKeyId(String accessKeyId) {
        this.accessKeyId = accessKeyId;
    }

    public String getAccessKeySecret() {
        return accessKeySecret;
    }

    public void setAccessKeySecret(String accessKeySecret) {
        this.accessKeySecret = accessKeySecret;
    }

    public String getNlsAppKey() {
        return nlsAppKey;
    }

    public void setNlsAppKey(String nlsAppKey) {
        this.nlsAppKey = nlsAppKey;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public String getDashscopeEndpoint() {
        return dashscopeEndpoint;
    }

    public void setDashscopeEndpoint(String dashscopeEndpoint) {
        this.dashscopeEndpoint = dashscopeEndpoint;
    }

    public String getNlsEndpoint() {
        return nlsEndpoint;
    }

    public void setNlsEndpoint(String nlsEndpoint) {
        this.nlsEndpoint = nlsEndpoint;
    }

    public String getAvatarAppId() {
        return avatarAppId;
    }

    public void setAvatarAppId(String avatarAppId) {
        this.avatarAppId = avatarAppId;
    }

    public Long getAvatarTenantId() {
        return avatarTenantId;
    }

    public void setAvatarTenantId(Long avatarTenantId) {
        this.avatarTenantId = avatarTenantId;
    }

    public String getAvatarEndpoint() {
        return avatarEndpoint;
    }

    public void setAvatarEndpoint(String avatarEndpoint) {
        this.avatarEndpoint = avatarEndpoint;
    }
}
