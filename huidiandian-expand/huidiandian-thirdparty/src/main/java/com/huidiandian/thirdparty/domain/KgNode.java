package com.huidiandian.thirdparty.domain;

import com.huidiandian.common.annotation.Excel;
import com.huidiandian.common.core.domain.BaseEntity;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

/**
 * 知识点节点实体类 kg_node
 * 
 * @author hdd
 * @date 2024-04-28
 */
public class KgNode extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** ID */
    private Long id;

    /** 所属图谱ID */
    @Excel(name = "所属图谱ID")
    private Long graphId;

    /** 知识点名称 */
    @Excel(name = "知识点名称")
    private String nodeName;

    /** 知识点描述 */
    @Excel(name = "知识点描述")
    private String description;

    /** 认知维度 */
    @Excel(name = "认知维度")
    private String cognitiveDimension;

    /** 教学目标 */
    @Excel(name = "教学目标")
    private String teachingGoal;

    /** 父节点ID */
    @Excel(name = "父节点ID")
    private Long parentId;

    /** 排序 */
    @Excel(name = "排序")
    private Integer orderNum;

    /** 节点类型 */
    @Excel(name = "节点类型")
    private String nodeType;

    /** 删除标志 */
    private String delFlag;

    /** 关联资源数量 */
    private Integer resourceCount;

    public void setId(Long id) { this.id = id; }
    public Long getId() { return id; }
    public void setGraphId(Long graphId) { this.graphId = graphId; }
    public Long getGraphId() { return graphId; }
    public void setNodeName(String nodeName) { this.nodeName = nodeName; }
    public String getNodeName() { return nodeName; }
    public void setDescription(String description) { this.description = description; }
    public String getDescription() { return description; }
    public void setCognitiveDimension(String cognitiveDimension) { this.cognitiveDimension = cognitiveDimension; }
    public String getCognitiveDimension() { return cognitiveDimension; }
    public void setTeachingGoal(String teachingGoal) { this.teachingGoal = teachingGoal; }
    public String getTeachingGoal() { return teachingGoal; }
    public void setParentId(Long parentId) { this.parentId = parentId; }
    public Long getParentId() { return parentId; }
    public void setOrderNum(Integer orderNum) { this.orderNum = orderNum; }
    public Integer getOrderNum() { return orderNum; }
    public void setNodeType(String nodeType) { this.nodeType = nodeType; }
    public String getNodeType() { return nodeType; }
    public void setDelFlag(String delFlag) { this.delFlag = delFlag; }
    public String getDelFlag() { return delFlag; }
    public void setResourceCount(Integer resourceCount) { this.resourceCount = resourceCount; }
    public Integer getResourceCount() { return resourceCount; }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("graphId", getGraphId())
            .append("nodeName", getNodeName())
            .append("description", getDescription())
            .append("cognitiveDimension", getCognitiveDimension())
            .append("teachingGoal", getTeachingGoal())
            .append("parentId", getParentId())
            .append("orderNum", getOrderNum())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .append("nodeType", getNodeType())
            .append("delFlag", getDelFlag())
            .append("resourceCount", getResourceCount())
            .toString();
    }
}
