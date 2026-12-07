package com.huidiandian.ai.domain.agent;

import com.huidiandian.common.core.domain.BaseEntity;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

/**
 * 智能体知识库表 ai_agent_knowledge
 *
 * @author huidiandian
 */
public class AiAgentKnowledge extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long agentId;
    private String knowledgeName;
    private String knowledgeType;
    private String knowledgeCategory;
    private String knowledgeContent;
    private String knowledgeFilePath;
    private Long knowledgeFileSize;
    private String knowledgeFileHash;
    private String octopKnowledgeBaseId;
    private String octopKnowledgeDocId;
    private String octopEmbeddingStatus;
    private Integer sortOrder;
    /** 知识库复用策略 reuse/overwrite/create：R4 */
    private String reusePolicy;

    public void setId(Long id) { this.id = id; }
    public Long getId() { return id; }
    public void setAgentId(Long agentId) { this.agentId = agentId; }
    public Long getAgentId() { return agentId; }
    public void setKnowledgeName(String knowledgeName) { this.knowledgeName = knowledgeName; }
    public String getKnowledgeName() { return knowledgeName; }
    public void setKnowledgeType(String knowledgeType) { this.knowledgeType = knowledgeType; }
    public String getKnowledgeType() { return knowledgeType; }
    public void setKnowledgeCategory(String knowledgeCategory) { this.knowledgeCategory = knowledgeCategory; }
    public String getKnowledgeCategory() { return knowledgeCategory; }
    public void setKnowledgeContent(String knowledgeContent) { this.knowledgeContent = knowledgeContent; }
    public String getKnowledgeContent() { return knowledgeContent; }
    public void setKnowledgeFilePath(String knowledgeFilePath) { this.knowledgeFilePath = knowledgeFilePath; }
    public String getKnowledgeFilePath() { return knowledgeFilePath; }
    public void setKnowledgeFileSize(Long knowledgeFileSize) { this.knowledgeFileSize = knowledgeFileSize; }
    public Long getKnowledgeFileSize() { return knowledgeFileSize; }
    public void setKnowledgeFileHash(String knowledgeFileHash) { this.knowledgeFileHash = knowledgeFileHash; }
    public String getKnowledgeFileHash() { return knowledgeFileHash; }
    public void setOctopKnowledgeBaseId(String octopKnowledgeBaseId) { this.octopKnowledgeBaseId = octopKnowledgeBaseId; }
    public String getOctopKnowledgeBaseId() { return octopKnowledgeBaseId; }
    public void setOctopKnowledgeDocId(String octopKnowledgeDocId) { this.octopKnowledgeDocId = octopKnowledgeDocId; }
    public String getOctopKnowledgeDocId() { return octopKnowledgeDocId; }
    public void setOctopEmbeddingStatus(String octopEmbeddingStatus) { this.octopEmbeddingStatus = octopEmbeddingStatus; }
    public String getOctopEmbeddingStatus() { return octopEmbeddingStatus; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public Integer getSortOrder() { return sortOrder; }
    public void setReusePolicy(String reusePolicy) { this.reusePolicy = reusePolicy; }
    public String getReusePolicy() { return reusePolicy; }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId()).append("agentId", getAgentId())
            .append("knowledgeName", getKnowledgeName()).append("knowledgeType", getKnowledgeType())
            .append("knowledgeCategory", getKnowledgeCategory()).append("knowledgeFileSize", getKnowledgeFileSize())
            .append("octopKnowledgeBaseId", getOctopKnowledgeBaseId())
            .append("octopEmbeddingStatus", getOctopEmbeddingStatus())
            .append("createBy", getCreateBy()).append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy()).append("updateTime", getUpdateTime())
            .toString();
    }
}
