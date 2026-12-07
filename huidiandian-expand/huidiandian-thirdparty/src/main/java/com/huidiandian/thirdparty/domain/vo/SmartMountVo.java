package com.huidiandian.thirdparty.domain.vo;

/**
 * 智能挂载结果视图对象
 */
public class SmartMountVo {
    private Long nodeId;
    private String nodeName;
    private String resourceName;
    private String resourceType;
    private String resourceUrl;
    private String cognitiveDimension;
    private Double matchScore;

    public Long getNodeId() {
        return nodeId;
    }

    public void setNodeId(Long nodeId) {
        this.nodeId = nodeId;
    }

    public String getNodeName() {
        return nodeName;
    }

    public void setNodeName(String nodeName) {
        this.nodeName = nodeName;
    }

    public String getResourceName() {
        return resourceName;
    }

    public void setResourceName(String resourceName) {
        this.resourceName = resourceName;
    }

    public String getResourceType() {
        return resourceType;
    }

    public void setResourceType(String resourceType) {
        this.resourceType = resourceType;
    }

    public String getResourceUrl() {
        return resourceUrl;
    }

    public void setResourceUrl(String resourceUrl) {
        this.resourceUrl = resourceUrl;
    }

    public String getCognitiveDimension() {
        return cognitiveDimension;
    }

    public void setCognitiveDimension(String cognitiveDimension) {
        this.cognitiveDimension = cognitiveDimension;
    }

    public Double getMatchScore() {
        return matchScore;
    }

    public void setMatchScore(Double matchScore) {
        this.matchScore = matchScore;
    }
}
