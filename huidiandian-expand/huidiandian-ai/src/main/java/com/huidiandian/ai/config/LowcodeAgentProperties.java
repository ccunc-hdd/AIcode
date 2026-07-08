package com.huidiandian.ai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 低代码 Agent 并发治理配置
 *
 * @author huidiandian
 */
@Configuration
@ConfigurationProperties(prefix = "huidiandian.agent")
public class LowcodeAgentProperties {

    private final Executor executor = new Executor();
    private final Admission admission = new Admission();
    private final Llm llm = new Llm();
    private final Build build = new Build();
    private final Write write = new Write();

    public Executor getExecutor() {
        return executor;
    }

    public Admission getAdmission() {
        return admission;
    }

    public Llm getLlm() {
        return llm;
    }

    public Build getBuild() {
        return build;
    }

    public Write getWrite() {
        return write;
    }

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

    public static class Admission {
        private int globalMaxActive = 8;
        private int appMaxActive = 3;
        private int templateLockTtlSeconds = 1200;

        public int getGlobalMaxActive() {
            return globalMaxActive;
        }

        public void setGlobalMaxActive(int globalMaxActive) {
            this.globalMaxActive = globalMaxActive;
        }

        public int getAppMaxActive() {
            return appMaxActive;
        }

        public void setAppMaxActive(int appMaxActive) {
            this.appMaxActive = appMaxActive;
        }

        public int getTemplateLockTtlSeconds() {
            return templateLockTtlSeconds;
        }

        public void setTemplateLockTtlSeconds(int templateLockTtlSeconds) {
            this.templateLockTtlSeconds = templateLockTtlSeconds;
        }
    }

    public static class Llm {
        private int maxConcurrent = 4;
        private int maxWaitSeconds = 120;
        /** 每步 LLM 自纠错最大重试次数 */
        private int maxRetry = 5;
        /** 生成温度，0 表示尽量确定性输出 */
        private double temperature = 0.0;
        /** 可选随机种子，null 时不传 API */
        private Integer seed;
        /** Agent 调用时强制关闭 thinking，避免 content/reasoning 分叉 */
        private boolean disableThinking = true;
        /** 是否记录每步 LLM 输入/输出摘要到日志 */
        private boolean logStepOutput = true;

        public int getMaxConcurrent() {
            return maxConcurrent;
        }

        public void setMaxConcurrent(int maxConcurrent) {
            this.maxConcurrent = maxConcurrent;
        }

        public int getMaxWaitSeconds() {
            return maxWaitSeconds;
        }

        public void setMaxWaitSeconds(int maxWaitSeconds) {
            this.maxWaitSeconds = maxWaitSeconds;
        }

        public int getMaxRetry() {
            return maxRetry;
        }

        public void setMaxRetry(int maxRetry) {
            this.maxRetry = maxRetry;
        }

        public double getTemperature() {
            return temperature;
        }

        public void setTemperature(double temperature) {
            this.temperature = temperature;
        }

        public Integer getSeed() {
            return seed;
        }

        public void setSeed(Integer seed) {
            this.seed = seed;
        }

        public boolean isDisableThinking() {
            return disableThinking;
        }

        public void setDisableThinking(boolean disableThinking) {
            this.disableThinking = disableThinking;
        }

        public boolean isLogStepOutput() {
            return logStepOutput;
        }

        public void setLogStepOutput(boolean logStepOutput) {
            this.logStepOutput = logStepOutput;
        }
    }

    public static class Build {
        private int maxConcurrent = 2;
        private int maxWaitSeconds = 180;

        public int getMaxConcurrent() {
            return maxConcurrent;
        }

        public void setMaxConcurrent(int maxConcurrent) {
            this.maxConcurrent = maxConcurrent;
        }

        public int getMaxWaitSeconds() {
            return maxWaitSeconds;
        }

        public void setMaxWaitSeconds(int maxWaitSeconds) {
            this.maxWaitSeconds = maxWaitSeconds;
        }
    }

    public static class Write {
        /** 一键编写 W3 成功后自动解包 lc-* 组件为可编辑源码 */
        private boolean autoUnpackLcComponents = true;
        /** 解包后自动执行 W4 AI 优化（按 W1 需求整理页面） */
        private boolean postUnpackOptimize = true;

        public boolean isAutoUnpackLcComponents() {
            return autoUnpackLcComponents;
        }

        public void setAutoUnpackLcComponents(boolean autoUnpackLcComponents) {
            this.autoUnpackLcComponents = autoUnpackLcComponents;
        }

        public boolean isPostUnpackOptimize() {
            return postUnpackOptimize;
        }

        public void setPostUnpackOptimize(boolean postUnpackOptimize) {
            this.postUnpackOptimize = postUnpackOptimize;
        }
    }
}
