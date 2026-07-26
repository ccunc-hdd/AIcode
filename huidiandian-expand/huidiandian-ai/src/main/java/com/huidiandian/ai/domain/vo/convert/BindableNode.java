package com.huidiandian.ai.domain.vo.convert;

import java.util.List;

/**
 * 可绑定节点（S1 扫描产物）。
 */
public class BindableNode {

    private String nodePath;
    private String sourcePath;
    private String label;
    private String kind;
    private List<Object> mockSample;
    private List<String> inferredFields;
    private List<String> suggestTables;
    private Integer suggestBusinessTableCount;
    private Double confidence;

    public String getNodePath() {
        return nodePath;
    }

    public void setNodePath(String nodePath) {
        this.nodePath = nodePath;
    }

    public String getSourcePath() {
        return sourcePath;
    }

    public void setSourcePath(String sourcePath) {
        this.sourcePath = sourcePath;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public String getKind() {
        return kind;
    }

    public void setKind(String kind) {
        this.kind = kind;
    }

    public List<Object> getMockSample() {
        return mockSample;
    }

    public void setMockSample(List<Object> mockSample) {
        this.mockSample = mockSample;
    }

    public List<String> getInferredFields() {
        return inferredFields;
    }

    public void setInferredFields(List<String> inferredFields) {
        this.inferredFields = inferredFields;
    }

    public List<String> getSuggestTables() {
        return suggestTables;
    }

    public void setSuggestTables(List<String> suggestTables) {
        this.suggestTables = suggestTables;
    }

    public Integer getSuggestBusinessTableCount() {
        return suggestBusinessTableCount;
    }

    public void setSuggestBusinessTableCount(Integer suggestBusinessTableCount) {
        this.suggestBusinessTableCount = suggestBusinessTableCount;
    }

    public Double getConfidence() {
        return confidence;
    }

    public void setConfidence(Double confidence) {
        this.confidence = confidence;
    }
}
