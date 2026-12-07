package com.huidiandian.thirdparty.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.io.Serializable;
import java.util.Date;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

/**
 * 知识点关系实体类 kg_relation
 * 
 * @author hdd
 * @date 2024-04-28
 */
public class KgRelation implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** ID */
    private Long id;

    /** 图谱ID */
    private Long graphId;

    /** 源节点ID */
    private Long sourceNodeId;

    /** 目标节点ID */
    private Long targetNodeId;

    /** 关系类型 */
    private String relationType;

    /** 描述 */
    private String description;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    public void setId(Long id) { this.id = id; }
    public Long getId() { return id; }
    public void setGraphId(Long graphId) { this.graphId = graphId; }
    public Long getGraphId() { return graphId; }
    public void setSourceNodeId(Long sourceNodeId) { this.sourceNodeId = sourceNodeId; }
    public Long getSourceNodeId() { return sourceNodeId; }
    public void setTargetNodeId(Long targetNodeId) { this.targetNodeId = targetNodeId; }
    public Long getTargetNodeId() { return targetNodeId; }
    public void setRelationType(String relationType) { this.relationType = relationType; }
    public String getRelationType() { return relationType; }
    public void setDescription(String description) { this.description = description; }
    public String getDescription() { return description; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
    public Date getCreateTime() { return createTime; }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("graphId", getGraphId())
            .append("sourceNodeId", getSourceNodeId())
            .append("targetNodeId", getTargetNodeId())
            .append("relationType", getRelationType())
            .append("description", getDescription())
            .append("createTime", getCreateTime())
            .toString();
    }
}
