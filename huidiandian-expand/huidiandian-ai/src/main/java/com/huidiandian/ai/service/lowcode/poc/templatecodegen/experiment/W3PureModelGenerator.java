package com.huidiandian.ai.service.lowcode.poc.templatecodegen.experiment;

import com.huidiandian.ai.adapter.AiGenerationResult;

/**
 * 纯模型 W3 生成器（实验注入，不影响生产 W3）。
 */
@FunctionalInterface
public interface W3PureModelGenerator {

    W3PureModelGenerationResult generate(TemplateCodegenExperimentInput input);

    /**
     * 纯模型生成结果。
     */
    final class W3PureModelGenerationResult {
        private final String vueSource;
        private final AiGenerationResult generationResult;
        private final long elapsedMs;

        public W3PureModelGenerationResult(String vueSource, AiGenerationResult generationResult, long elapsedMs) {
            this.vueSource = vueSource;
            this.generationResult = generationResult;
            this.elapsedMs = elapsedMs;
        }

        public String getVueSource() {
            return vueSource;
        }

        public AiGenerationResult getGenerationResult() {
            return generationResult;
        }

        public long getElapsedMs() {
            return elapsedMs;
        }
    }
}
