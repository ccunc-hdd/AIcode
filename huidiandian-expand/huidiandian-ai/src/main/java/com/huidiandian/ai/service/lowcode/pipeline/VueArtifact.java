package com.huidiandian.ai.service.lowcode.pipeline;

/**
 * W3 Vue 产物。
 */
public class VueArtifact {

    private String vueSource;
    private boolean compilePassed;
    private String compileSummary;

    /** W3 聚合输入身份 */
    private String producerInputDigest;

    /** Vue 源码输出身份 */
    private String outputDigest;

    public VueArtifact() {
    }

    public VueArtifact(String vueSource) {
        this.vueSource = vueSource;
    }

    public String getVueSource() {
        return vueSource;
    }

    public void setVueSource(String vueSource) {
        this.vueSource = vueSource;
    }

    public boolean isCompilePassed() {
        return compilePassed;
    }

    public void setCompilePassed(boolean compilePassed) {
        this.compilePassed = compilePassed;
    }

    public String getCompileSummary() {
        return compileSummary;
    }

    public void setCompileSummary(String compileSummary) {
        this.compileSummary = compileSummary;
    }

    public String getProducerInputDigest() {
        return producerInputDigest;
    }

    public void setProducerInputDigest(String producerInputDigest) {
        this.producerInputDigest = producerInputDigest;
    }

    public String getOutputDigest() {
        return outputDigest;
    }

    public void setOutputDigest(String outputDigest) {
        this.outputDigest = outputDigest;
    }
}
