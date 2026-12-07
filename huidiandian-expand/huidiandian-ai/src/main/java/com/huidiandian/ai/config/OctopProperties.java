package com.huidiandian.ai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * OCTOP 智能体平台集成配置
 *
 * @author huidiandian
 */
@Configuration
@ConfigurationProperties(prefix = "octop")
public class OctopProperties {

    /** 是否启用 OCTOP 集成 */
    private boolean enabled = false;

    /** OCTOP 服务基础地址，如 http://localhost:8088 */
    private String baseUrl = "http://localhost:8088";

    /** API 前缀，默认 /api */
    private String apiPrefix = "/api";

    /** 登录用户名 */
    private String username = "admin";

    /** 登录密码（通过环境变量注入，禁止明文入库） */
    private String password = "";

    /**
     * 预置静态 Token（生产环境推荐）。
     * 设置后直接使用，跳过 login() 调用；优先级高于 username/password。
     * 适合 CI/CD、Docker 环境或有长期 Service Token 的场景。
     */
    private String staticToken = "";

    /** Token 缓存时长（秒） */
    private int tokenCacheSeconds = 86400;

    /** 构建流程等待超时（毫秒） */
    private long buildTimeoutMs = 120000L;

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
    public String getApiPrefix() { return apiPrefix; }
    public void setApiPrefix(String apiPrefix) { this.apiPrefix = apiPrefix; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getStaticToken() { return staticToken; }
    public void setStaticToken(String staticToken) { this.staticToken = staticToken; }
    public int getTokenCacheSeconds() { return tokenCacheSeconds; }
    public void setTokenCacheSeconds(int tokenCacheSeconds) { this.tokenCacheSeconds = tokenCacheSeconds; }
    public long getBuildTimeoutMs() { return buildTimeoutMs; }
    public void setBuildTimeoutMs(long buildTimeoutMs) { this.buildTimeoutMs = buildTimeoutMs; }
}
