package com.huidiandian.ai.service.lowcode.pipeline;

import java.util.List;

/**
 * W2 单服务 SQL 产物。
 */
public class SqlArtifact {

    private String serviceCode;
    private String sql;
    private boolean validated;
    private String validationSummary;
    /** W1 契约期望的返回字段 */
    private List<String> expectedKeys;

    /** 生成该 SQL 时的输入身份（W1 输出 + 服务契约） */
    private String producerInputDigest;

    /** SQL 正文输出身份 */
    private String outputDigest;

    public SqlArtifact() {
    }

    public SqlArtifact(String serviceCode, String sql) {
        this.serviceCode = serviceCode;
        this.sql = sql;
    }

    public String getServiceCode() {
        return serviceCode;
    }

    public void setServiceCode(String serviceCode) {
        this.serviceCode = serviceCode;
    }

    public String getSql() {
        return sql;
    }

    public void setSql(String sql) {
        this.sql = sql;
    }

    public boolean isValidated() {
        return validated;
    }

    public void setValidated(boolean validated) {
        this.validated = validated;
    }

    public String getValidationSummary() {
        return validationSummary;
    }

    public void setValidationSummary(String validationSummary) {
        this.validationSummary = validationSummary;
    }

    public List<String> getExpectedKeys() {
        return expectedKeys;
    }

    public void setExpectedKeys(List<String> expectedKeys) {
        this.expectedKeys = expectedKeys;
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
