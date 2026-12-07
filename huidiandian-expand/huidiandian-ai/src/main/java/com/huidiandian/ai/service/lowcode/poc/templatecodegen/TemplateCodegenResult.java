package com.huidiandian.ai.service.lowcode.poc.templatecodegen;

import java.util.Collections;
import java.util.List;

import com.huidiandian.ai.service.lowcode.pipeline.VueArtifact;

/**
 * PoC 生成结果 + 本地客观指标（无「待真实实验」占位字段）。
 */
public class TemplateCodegenResult {

    private final TemplatePageKind pageKind;
    private final String vueSource;
    private final VueArtifact vueArtifact;
    private final List<String> modelFillAnchorIds;
    private final long generationDurationMs;
    private final int outputLengthChars;
    private final int modelFillAnchorCount;
    /** 未提供 baseline 时为 -1 */
    private final int lineMultisetDistance;

    private TemplateCodegenResult(TemplatePageKind pageKind, String vueSource, VueArtifact vueArtifact,
            List<String> modelFillAnchorIds, long generationDurationMs, int lineMultisetDistance) {
        this.pageKind = pageKind;
        this.vueSource = vueSource;
        this.vueArtifact = vueArtifact;
        this.modelFillAnchorIds = modelFillAnchorIds == null
                ? List.of()
                : Collections.unmodifiableList(modelFillAnchorIds);
        this.generationDurationMs = generationDurationMs;
        this.outputLengthChars = vueSource == null ? 0 : vueSource.length();
        this.modelFillAnchorCount = this.modelFillAnchorIds.size();
        this.lineMultisetDistance = lineMultisetDistance;
    }

    public static TemplateCodegenResult of(TemplatePageKind pageKind, String vueSource, long durationMs) {
        return new TemplateCodegenResult(pageKind, vueSource, new VueArtifact(vueSource),
                DeterministicVueTemplateGenerator.collectAnchorIds(vueSource), durationMs, -1);
    }

    public TemplateCodegenResult withBaseline(String baselineVue) {
        int distance = DeterministicVueTemplateGenerator.lineMultisetDistance(baselineVue, vueSource);
        return new TemplateCodegenResult(pageKind, vueSource, vueArtifact, modelFillAnchorIds,
                generationDurationMs, distance);
    }

    public TemplatePageKind getPageKind() {
        return pageKind;
    }

    public String getVueSource() {
        return vueSource;
    }

    public VueArtifact getVueArtifact() {
        return vueArtifact;
    }

    public List<String> getModelFillAnchorIds() {
        return modelFillAnchorIds;
    }

    public long getGenerationDurationMs() {
        return generationDurationMs;
    }

    public int getOutputLengthChars() {
        return outputLengthChars;
    }

    public int getModelFillAnchorCount() {
        return modelFillAnchorCount;
    }

    public int getLineMultisetDistance() {
        return lineMultisetDistance;
    }
}
