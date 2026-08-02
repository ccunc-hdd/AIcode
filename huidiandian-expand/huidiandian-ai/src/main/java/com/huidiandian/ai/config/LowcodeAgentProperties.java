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
    private final Convert convert = new Convert();
    private final TemplateCodegenExperiment templateCodegenExperiment = new TemplateCodegenExperiment();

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

    public Convert getConvert() {
        return convert;
    }

    public TemplateCodegenExperiment getTemplateCodegenExperiment() {
        return templateCodegenExperiment;
    }

    /**
     * 确定性模板出码对照实验（默认关闭，不接生产 W3 提交流程）。
     */
    public static class TemplateCodegenExperiment {
        /** 是否启用对照实验执行（不影响默认 pure_model W3） */
        private boolean enabled = false;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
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
        /** Agent 默认关闭 thinking；页面优化等场景由调用方显式传入 true 开启 */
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
        /** 一键编写 W3 成功后自动解包 lc-* 组件为可编辑源码（功能已降级，默认关闭解包环节） */
        private boolean autoUnpackLcComponents = false;
        /** 解包后自动执行 W4 AI 优化（按 W1 需求整理页面）；大页面慢时可关掉改用手动优化 */
        private boolean postUnpackOptimize = true;
        /** W4 自纠错最大重试次数（不含首次），默认 1 以保证 Vite 报错时有自我修复机会 */
        private int unpackOptimizeMaxRetry = 1;
        /** W4 提示词中省略 <style> 区块（输出后自动合并原样式） */
        private boolean unpackOptimizeStripStyle = true;
        /** W4 仅向 LLM 发送 W1 mapping_json 摘要，而非全文 */
        private boolean unpackOptimizeCompactRequirement = true;
        /**
         * W4 使用 SEARCH/REPLACE 增量补丁（与页面优化相同），避免整页重写。
         * 打开后输出 token 大幅下降，显著降低卡顿。
         */
        private boolean unpackOptimizePatchMode = true;
        /**
         * 无 TODO[unpack] 且无页面设计说明时跳过 W4。
         * 有 pageDescription 时仍会执行，用于按需求做样式布局优化。
         * 配合 unpackOptimizeSkipMinChars：源码长度 &gt;= 阈值才跳过；默认 0 表示无 TODO 一律跳过。
         */
        private boolean unpackOptimizeSkipWhenNoTodos = true;
        /** 配合 skip-when-no-todos：无 TODO 且源码字符数 &gt;= 该阈值才跳过；0 = 无 TODO 一律跳过 */
        private int unpackOptimizeSkipMinChars = 0;

        /** 一键编写：W1/W2 后是否等待用户确认分区表映射与 SQL 字段映射 */
        private boolean mappingConfirmEnabled = true;

        /** 用户确认等待超时（分钟） */
        private int mappingConfirmTimeoutMinutes = 30;

        /**
         * W2 按需 Schema linking：按 W1 mapping 表集合缩小附录 B。
         * 关闭后保持全量注入，便于对比与回滚。
         */
        private boolean schemaLinkingEnabled = true;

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

        public int getUnpackOptimizeMaxRetry() {
            return unpackOptimizeMaxRetry;
        }

        public void setUnpackOptimizeMaxRetry(int unpackOptimizeMaxRetry) {
            this.unpackOptimizeMaxRetry = unpackOptimizeMaxRetry;
        }

        public boolean isUnpackOptimizeStripStyle() {
            return unpackOptimizeStripStyle;
        }

        public void setUnpackOptimizeStripStyle(boolean unpackOptimizeStripStyle) {
            this.unpackOptimizeStripStyle = unpackOptimizeStripStyle;
        }

        public boolean isUnpackOptimizeCompactRequirement() {
            return unpackOptimizeCompactRequirement;
        }

        public void setUnpackOptimizeCompactRequirement(boolean unpackOptimizeCompactRequirement) {
            this.unpackOptimizeCompactRequirement = unpackOptimizeCompactRequirement;
        }

        public boolean isUnpackOptimizePatchMode() {
            return unpackOptimizePatchMode;
        }

        public void setUnpackOptimizePatchMode(boolean unpackOptimizePatchMode) {
            this.unpackOptimizePatchMode = unpackOptimizePatchMode;
        }

        public boolean isUnpackOptimizeSkipWhenNoTodos() {
            return unpackOptimizeSkipWhenNoTodos;
        }

        public void setUnpackOptimizeSkipWhenNoTodos(boolean unpackOptimizeSkipWhenNoTodos) {
            this.unpackOptimizeSkipWhenNoTodos = unpackOptimizeSkipWhenNoTodos;
        }

        public int getUnpackOptimizeSkipMinChars() {
            return unpackOptimizeSkipMinChars;
        }

        public void setUnpackOptimizeSkipMinChars(int unpackOptimizeSkipMinChars) {
            this.unpackOptimizeSkipMinChars = unpackOptimizeSkipMinChars;
        }

        public boolean isMappingConfirmEnabled() {
            return mappingConfirmEnabled;
        }

        public void setMappingConfirmEnabled(boolean mappingConfirmEnabled) {
            this.mappingConfirmEnabled = mappingConfirmEnabled;
        }

        public int getMappingConfirmTimeoutMinutes() {
            return mappingConfirmTimeoutMinutes;
        }

        public void setMappingConfirmTimeoutMinutes(int mappingConfirmTimeoutMinutes) {
            this.mappingConfirmTimeoutMinutes = mappingConfirmTimeoutMinutes;
        }

        public boolean isSchemaLinkingEnabled() {
            return schemaLinkingEnabled;
        }

        public void setSchemaLinkingEnabled(boolean schemaLinkingEnabled) {
            this.schemaLinkingEnabled = schemaLinkingEnabled;
        }

        /**
         * W3 静态/构建失败后的 AI 修复最大轮数（不含首次生成），默认 2。
         */
        private int vueAiRepairMax = 2;

        public int getVueAiRepairMax() {
            return vueAiRepairMax;
        }

        public void setVueAiRepairMax(int vueAiRepairMax) {
            this.vueAiRepairMax = vueAiRepairMax;
        }
    }

    /**
     * 静态转动态（convert）专用配置，前缀 huidiandian.agent.convert.*
     */
    public static class Convert {
        /** 映射确认挂起超时（分钟） */
        private int mappingConfirmTimeoutMinutes = 10;

        /** 单用户最多挂起确认会话数 */
        private int maxPendingConfirmPerUser = 3;

        /** SQL 校验失败是否整页 error（默认 false，仅降级节点） */
        private boolean strict = false;

        public int getMappingConfirmTimeoutMinutes() {
            return mappingConfirmTimeoutMinutes;
        }

        public void setMappingConfirmTimeoutMinutes(int mappingConfirmTimeoutMinutes) {
            this.mappingConfirmTimeoutMinutes = mappingConfirmTimeoutMinutes;
        }

        public int getMaxPendingConfirmPerUser() {
            return maxPendingConfirmPerUser;
        }

        public void setMaxPendingConfirmPerUser(int maxPendingConfirmPerUser) {
            this.maxPendingConfirmPerUser = maxPendingConfirmPerUser;
        }

        public boolean isStrict() {
            return strict;
        }

        public void setStrict(boolean strict) {
            this.strict = strict;
        }
    }
}
