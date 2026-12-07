package com.huidiandian.ai.service.lowcode.poc.templatecodegen.experiment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * 多样本聚合指标，供五项阈值门禁计算器使用。
 */
public final class W3ExperimentAggregateMetrics {

    private final W3GenerationMode mode;
    private final int sampleCount;
    private final int firstRoundCompilePassCount;
    private final long totalInputTokens;
    private final long totalLineMultisetDistance;
    private final int lineMultisetSampleCount;
    private final List<Long> elapsedMsSamples;
    private final Integer manualAcceptPassCount;
    private final Integer manualAcceptSampleCount;

    public W3ExperimentAggregateMetrics(W3GenerationMode mode, int sampleCount, int firstRoundCompilePassCount,
            long totalInputTokens, long totalLineMultisetDistance, int lineMultisetSampleCount,
            List<Long> elapsedMsSamples, Integer manualAcceptPassCount, Integer manualAcceptSampleCount) {
        this.mode = mode;
        this.sampleCount = sampleCount;
        this.firstRoundCompilePassCount = firstRoundCompilePassCount;
        this.totalInputTokens = totalInputTokens;
        this.totalLineMultisetDistance = totalLineMultisetDistance;
        this.lineMultisetSampleCount = lineMultisetSampleCount;
        this.elapsedMsSamples = elapsedMsSamples == null
                ? List.of()
                : Collections.unmodifiableList(new ArrayList<>(elapsedMsSamples));
        this.manualAcceptPassCount = manualAcceptPassCount;
        this.manualAcceptSampleCount = manualAcceptSampleCount;
    }

    public static W3ExperimentAggregateMetrics fromArmResults(W3GenerationMode mode,
            List<W3ExperimentArmMetrics> arms) {
        int sampleCount = 0;
        int firstPass = 0;
        long inputTokens = 0L;
        long lineDistance = 0L;
        int lineDistanceCount = 0;
        List<Long> elapsed = new ArrayList<>();
        for (W3ExperimentArmMetrics arm : arms) {
            if (arm == null || arm.getStatus() != W3ExperimentArmStatus.COMPLETED) {
                continue;
            }
            sampleCount++;
            if (arm.isFirstRoundCompilePassed()) {
                firstPass++;
            }
            inputTokens += arm.getInputTokens();
            elapsed.add(arm.getElapsedMs());
            if (arm.getLineMultisetDistance() >= 0) {
                lineDistance += arm.getLineMultisetDistance();
                lineDistanceCount++;
            }
        }
        return new W3ExperimentAggregateMetrics(mode, sampleCount, firstPass, inputTokens, lineDistance,
                lineDistanceCount, elapsed, null, null);
    }

    public W3GenerationMode getMode() {
        return mode;
    }

    public int getSampleCount() {
        return sampleCount;
    }

    public int getFirstRoundCompilePassCount() {
        return firstRoundCompilePassCount;
    }

    public double firstRoundCompilePassRate() {
        if (sampleCount <= 0) {
            return 0.0d;
        }
        return (double) firstRoundCompilePassCount / sampleCount;
    }

    public double avgInputTokens() {
        if (sampleCount <= 0) {
            return 0.0d;
        }
        return (double) totalInputTokens / sampleCount;
    }

    public double avgLineMultisetDistance() {
        if (lineMultisetSampleCount <= 0) {
            return 0.0d;
        }
        return (double) totalLineMultisetDistance / lineMultisetSampleCount;
    }

    public int getLineMultisetSampleCount() {
        return lineMultisetSampleCount;
    }

    public long p95ElapsedMs() {
        if (elapsedMsSamples.isEmpty()) {
            return 0L;
        }
        List<Long> sorted = new ArrayList<>(elapsedMsSamples);
        sorted.sort(Comparator.naturalOrder());
        int index = (int) Math.ceil(sorted.size() * 0.95d) - 1;
        index = Math.max(0, Math.min(index, sorted.size() - 1));
        return sorted.get(index);
    }

    public Double manualAcceptanceRate() {
        if (manualAcceptPassCount == null || manualAcceptSampleCount == null || manualAcceptSampleCount <= 0) {
            return null;
        }
        return (double) manualAcceptPassCount / manualAcceptSampleCount;
    }

    public W3ExperimentAggregateMetrics withManualAcceptance(int passCount, int sampleCount) {
        return new W3ExperimentAggregateMetrics(mode, this.sampleCount, firstRoundCompilePassCount, totalInputTokens,
                totalLineMultisetDistance, lineMultisetSampleCount, elapsedMsSamples, passCount, sampleCount);
    }
}
