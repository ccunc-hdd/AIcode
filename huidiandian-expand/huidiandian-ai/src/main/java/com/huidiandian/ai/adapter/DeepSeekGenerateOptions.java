package com.huidiandian.ai.adapter;

/**
 * DeepSeek 单次生成可选参数（用于 Agent 等需要稳定输出的场景）
 */
public class DeepSeekGenerateOptions {

    private final Double temperature;
    private final Integer seed;
    private final Boolean thinkingEnabled;

    private DeepSeekGenerateOptions(Builder builder) {
        this.temperature = builder.temperature;
        this.seed = builder.seed;
        this.thinkingEnabled = builder.thinkingEnabled;
    }

    public Double getTemperature() {
        return temperature;
    }

    public Integer getSeed() {
        return seed;
    }

    /**
     * 非 null 时覆盖全局 thinking 配置
     */
    public Boolean getThinkingEnabled() {
        return thinkingEnabled;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private Double temperature;
        private Integer seed;
        private Boolean thinkingEnabled;

        public Builder temperature(Double temperature) {
            this.temperature = temperature;
            return this;
        }

        public Builder seed(Integer seed) {
            this.seed = seed;
            return this;
        }

        public Builder thinkingEnabled(Boolean thinkingEnabled) {
            this.thinkingEnabled = thinkingEnabled;
            return this;
        }

        public DeepSeekGenerateOptions build() {
            return new DeepSeekGenerateOptions(this);
        }
    }
}
