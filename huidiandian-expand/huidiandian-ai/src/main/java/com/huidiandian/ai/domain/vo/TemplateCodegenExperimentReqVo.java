package com.huidiandian.ai.domain.vo;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 模板出码实验请求/门禁入参。
 */
public class TemplateCodegenExperimentReqVo {

    /** W1 mapping_json 对象或 JSON 字符串 */
    private Object mappingJson;

    /** 可选 PoC overlay */
    private Object overlay;

    /** 可选对照基线 Vue（计算 lineMultisetDistance） */
    private String baselineVue;

    /** 纯模型组聚合（evaluateGate） */
    private AggregateArm pure;

    /** 模板组聚合（evaluateGate） */
    private AggregateArm template;

    public Object getMappingJson() {
        return mappingJson;
    }

    public void setMappingJson(Object mappingJson) {
        this.mappingJson = mappingJson;
    }

    public Object getOverlay() {
        return overlay;
    }

    public void setOverlay(Object overlay) {
        this.overlay = overlay;
    }

    public String getBaselineVue() {
        return baselineVue;
    }

    public void setBaselineVue(String baselineVue) {
        this.baselineVue = baselineVue;
    }

    public AggregateArm getPure() {
        return pure;
    }

    public void setPure(AggregateArm pure) {
        this.pure = pure;
    }

    public AggregateArm getTemplate() {
        return template;
    }

    public void setTemplate(AggregateArm template) {
        this.template = template;
    }

    /**
     * 单组聚合指标（门禁计算器入参）。
     */
    public static class AggregateArm {
        private int sampleCount;
        private int firstRoundCompilePassCount;
        private long totalInputTokens;
        private long totalLineMultisetDistance;
        private int lineMultisetSampleCount;
        private List<Long> elapsedMsSamples = new ArrayList<>();
        private Integer manualAcceptPassCount;
        private Integer manualAcceptSampleCount;

        public int getSampleCount() {
            return sampleCount;
        }

        public void setSampleCount(int sampleCount) {
            this.sampleCount = sampleCount;
        }

        public int getFirstRoundCompilePassCount() {
            return firstRoundCompilePassCount;
        }

        public void setFirstRoundCompilePassCount(int firstRoundCompilePassCount) {
            this.firstRoundCompilePassCount = firstRoundCompilePassCount;
        }

        public long getTotalInputTokens() {
            return totalInputTokens;
        }

        public void setTotalInputTokens(long totalInputTokens) {
            this.totalInputTokens = totalInputTokens;
        }

        public long getTotalLineMultisetDistance() {
            return totalLineMultisetDistance;
        }

        public void setTotalLineMultisetDistance(long totalLineMultisetDistance) {
            this.totalLineMultisetDistance = totalLineMultisetDistance;
        }

        public int getLineMultisetSampleCount() {
            return lineMultisetSampleCount;
        }

        public void setLineMultisetSampleCount(int lineMultisetSampleCount) {
            this.lineMultisetSampleCount = lineMultisetSampleCount;
        }

        public List<Long> getElapsedMsSamples() {
            return elapsedMsSamples;
        }

        public void setElapsedMsSamples(List<Long> elapsedMsSamples) {
            this.elapsedMsSamples = elapsedMsSamples;
        }

        public Integer getManualAcceptPassCount() {
            return manualAcceptPassCount;
        }

        public void setManualAcceptPassCount(Integer manualAcceptPassCount) {
            this.manualAcceptPassCount = manualAcceptPassCount;
        }

        public Integer getManualAcceptSampleCount() {
            return manualAcceptSampleCount;
        }

        public void setManualAcceptSampleCount(Integer manualAcceptSampleCount) {
            this.manualAcceptSampleCount = manualAcceptSampleCount;
        }
    }
}
