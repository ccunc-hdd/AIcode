package com.huidiandian.ai.domain.vo.convert;

import java.util.List;

/**
 * S1 建议绑定方案（人工确认前不得当作最终决策）。
 */
public class BindingPlan {

    private List<BindableNode> nodes;
    private List<ConvertFieldMapping> suggestedConvertFieldMappings;
    private List<DataSourceDecision> suggestedDecisions;
    private Integer expectedVersion;

    public List<BindableNode> getNodes() {
        return nodes;
    }

    public void setNodes(List<BindableNode> nodes) {
        this.nodes = nodes;
    }

    public List<ConvertFieldMapping> getSuggestedConvertFieldMappings() {
        return suggestedConvertFieldMappings;
    }

    public void setSuggestedConvertFieldMappings(List<ConvertFieldMapping> suggestedConvertFieldMappings) {
        this.suggestedConvertFieldMappings = suggestedConvertFieldMappings;
    }

    public List<DataSourceDecision> getSuggestedDecisions() {
        return suggestedDecisions;
    }

    public void setSuggestedDecisions(List<DataSourceDecision> suggestedDecisions) {
        this.suggestedDecisions = suggestedDecisions;
    }

    public Integer getExpectedVersion() {
        return expectedVersion;
    }

    public void setExpectedVersion(Integer expectedVersion) {
        this.expectedVersion = expectedVersion;
    }
}
