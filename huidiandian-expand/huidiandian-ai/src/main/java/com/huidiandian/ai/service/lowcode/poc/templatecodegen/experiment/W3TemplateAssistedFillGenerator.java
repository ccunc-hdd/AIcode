package com.huidiandian.ai.service.lowcode.poc.templatecodegen.experiment;

import java.util.Map;

import com.huidiandian.ai.adapter.AiGenerationResult;
import com.huidiandian.ai.service.lowcode.poc.templatecodegen.TemplateCodegenResult;

/**
 * 模板辅助局部填充模型（实验注入）。
 */
@FunctionalInterface
public interface W3TemplateAssistedFillGenerator {

    W3TemplateAssistedFillGenerationResult generateFills(TemplateCodegenExperimentInput input,
            TemplateCodegenResult skeleton);

    /**
     * 锚点填充 + token 指标。
     */
    final class W3TemplateAssistedFillGenerationResult {
        private final Map<String, String> anchorFills;
        private final AiGenerationResult generationResult;
        private final long elapsedMs;

        public W3TemplateAssistedFillGenerationResult(Map<String, String> anchorFills,
                AiGenerationResult generationResult, long elapsedMs) {
            this.anchorFills = anchorFills == null ? Map.of() : Map.copyOf(anchorFills);
            this.generationResult = generationResult;
            this.elapsedMs = elapsedMs;
        }

        public Map<String, String> getAnchorFills() {
            return anchorFills;
        }

        public AiGenerationResult getGenerationResult() {
            return generationResult;
        }

        public long getElapsedMs() {
            return elapsedMs;
        }
    }
}
