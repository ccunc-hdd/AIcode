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
}
