package com.huidiandian.ai.config;

import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 本机 OpenClaw 智能体（龙虾）技能执行配置
 *
 * <p>OpenClaw 是本机运行的 AI Agent 服务，本配置用于「AI 静态转动态（OpenClaw）」：
 * 后端把页面任务发送给本机 OpenClaw，由其在项目中按
 * {@code lowcode-static-to-dynamic} SKILL.md 执行静态转动态，并生成对应后台代码。</p>
 *
 * @author huidiandian
 */
@Configuration
@ConfigurationProperties(prefix = "openclaw")
public class OpenClawSkillConfig {

    /** OpenClaw 服务地址（OpenAI 兼容端点所在主机，默认本机 Gateway 18789 端口） */
    private String baseUrl = "http://127.0.0.1:18789";

    /** 调用路径（OpenClaw 官方 OpenAI 兼容端点 /v1/chat/completions） */
    private String chatPath = "/v1/chat/completions";

    /** OpenClaw Gateway 认证令牌（gateway.auth.token，未启用鉴权可留空） */
    private String apiKey = "";

    /** 目标 OpenClaw 智能体 ID（默认 main） */
    private String agentId = "main";

    /**
     * 敏感信息过滤追加关键字：返回前端消息中，形如「关键字=值 / 关键字:值」的内容将被脱敏为 ******。
     *
     * <p>默认已内置 password/passwd/pwd/secret/token/api_key/access_key/auth 等常见关键字，
     * 以及 jdbc/http(s) URL 内嵌账号密码、redis-cli -a、mysql -p 等命令行凭据；
     * 如有自定义凭据关键字（如自定义 Redis 密码前缀），可通过 {@code openclaw.mask-keywords} 追加。</p>
     */
    private List<String> maskKeywords = new ArrayList<>();

    /** 模型标识（OpenClaw 将 model 视为智能体路由目标，如 openclaw:main / openclaw/default） */
    private String model = "openclaw:main";

    /**
     * 要执行的 SKILL.md 绝对路径。
     *
     * <p>本机 Windows 与服务器 Linux 的路径不同，且 Java 中不应硬编码环境路径：
     * 必须通过 application.yml 的 {@code openclaw.skill-path} 配置（部署时按环境修改）。</p>
     */
    private String skillPath = "";

    /**
     * 原 Git 项目仓库路径（original，严格只读，禁止写入）。
     *
     * <p>OpenClaw 智能体仅在读取元数据/页面源码等场景访问该目录，禁止对其写入、修改、删除任何文件；
     * 所有生成产出物（Vue/ts/SQL/文档）一律落盘到 {@code openclaw.output-dir}。
     * 本机 Windows 与服务器 Linux 的路径不同，且 Java 中不应硬编码环境路径：
     * 必须通过 application.yml 的 {@code openclaw.project-dir} 配置（部署时按环境修改）。</p>
     */
    private String projectDir = "";

    /**
     * 生成输出根目录（所有 Vue/ts 产物与任务文件落盘位置）。
     *
     * <p>与 projectDir（原 Git 项目仓库，只读）严格隔离：所有生成产出物只输出到
     * {@code {output-dir}/{main|appKey}}（主应用为 main，子系统为其 appKey），
     * 任务文件输出到 {@code {output-dir}/{appDir}/.scratch/openclaw/}。
     * 建议配置在 Git 仓库之外或加入 .gitignore，避免输出物污染原仓库。
     * 必须通过 application.yml 的 {@code openclaw.output-dir} 配置（部署时按环境修改）。</p>
     */
    private String outputDir = "";

    /** HTTP 客户端超时（秒）：OpenClaw 长任务（静态转动态 + 后台代码）可达 30-60 分钟，默认值按长任务放宽 */
    private int connectTimeoutSeconds = 15;
    private int readTimeoutSeconds = 1800;
    private int writeTimeoutSeconds = 60;
    private int callTimeoutSeconds = 3600;

    /** OpenClaw 专用线程池配置（多人同时请求的并发上限，按机器配置调整） */
    private Executor executor = new Executor();

    public Executor getExecutor() {
        return executor;
    }

    public void setExecutor(Executor executor) {
        this.executor = executor;
    }

    /**
     * OpenClaw 任务专用线程池参数。
     *
     * <p>OpenClaw 单任务耗时长（分钟级），复用 {@code lowcodeAgentExecutor} 会抢占
     * 页面优化等其他 AI 功能的线程，因此使用独立线程池；多人同时请求时按需扩容。</p>
     */
    public static class Executor {
        private int corePoolSize = 4;
        private int maxPoolSize = 8;
        private int queueCapacity = 16;
        private int keepAliveSeconds = 300;

        public int getCorePoolSize() {
            return corePoolSize;
        }

        public void setCorePoolSize(int corePoolSize) {
            this.corePoolSize = corePoolSize;
        }

        public int getMaxPoolSize() {
            return maxPoolSize;
        }

        public void setMaxPoolSize(int maxPoolSize) {
            this.maxPoolSize = maxPoolSize;
        }

        public int getQueueCapacity() {
            return queueCapacity;
        }

        public void setQueueCapacity(int queueCapacity) {
            this.queueCapacity = queueCapacity;
        }

        public int getKeepAliveSeconds() {
            return keepAliveSeconds;
        }

        public void setKeepAliveSeconds(int keepAliveSeconds) {
            this.keepAliveSeconds = keepAliveSeconds;
        }
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getChatPath() {
        return chatPath;
    }

    public void setChatPath(String chatPath) {
        this.chatPath = chatPath;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getAgentId() {
        return agentId;
    }

    public void setAgentId(String agentId) {
        this.agentId = agentId;
    }

    public List<String> getMaskKeywords() {
        return maskKeywords;
    }

    public void setMaskKeywords(List<String> maskKeywords) {
        this.maskKeywords = maskKeywords;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getSkillPath() {
        return skillPath;
    }

    public void setSkillPath(String skillPath) {
        this.skillPath = skillPath;
    }

    public String getProjectDir() {
        return projectDir;
    }

    public void setProjectDir(String projectDir) {
        this.projectDir = projectDir;
    }

    public String getOutputDir() {
        return outputDir;
    }

    public void setOutputDir(String outputDir) {
        this.outputDir = outputDir;
    }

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
