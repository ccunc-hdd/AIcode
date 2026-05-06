package com.huidiandian.thirdparty.domain;

import com.huidiandian.common.annotation.Excel;
import com.huidiandian.common.core.domain.BaseEntity;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

/**
 * 知识图谱主实体类 kg_graph
 * 
 * @author hdd
 * @date 2024-04-28
 */
public class KgGraph extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** ID */
    private Long id;

    /** 关联课程ID */
    @Excel(name = "关联课程ID")
    private Long courseId;

    /** 图谱名称 */
    @Excel(name = "图谱名称")
    private String graphName;

    /** 学科代码 */
    @Excel(name = "学科代码")
    private String subjectCode;

    /** 图谱描述 */
    @Excel(name = "图谱描述")
    private String description;

    /** 发布状态 (0=未发布, 1=已发布) */
    @Excel(name = "发布状态", readConverterExp = "0=未发布,1=已发布")
    private Integer publishStatus;

    /** 可见范围 (1=私有, 2=单位内, 3=公开) */
    @Excel(name = "可见范围", readConverterExp = "1=私有,2=单位内,3=公开")
    private Integer visibility;

    /** 删除标志 */
    private String delFlag;

    public void setId(Long id) { this.id = id; }
    public Long getId() { return id; }
    public void setCourseId(Long courseId) { this.courseId = courseId; }
    public Long getCourseId() { return courseId; }
    public void setGraphName(String graphName) { this.graphName = graphName; }
    public String getGraphName() { return graphName; }
    public void setSubjectCode(String subjectCode) { this.subjectCode = subjectCode; }
    public String getSubjectCode() { return subjectCode; }
    public void setDescription(String description) { this.description = description; }
    public String getDescription() { return description; }
    public void setPublishStatus(Integer publishStatus) { this.publishStatus = publishStatus; }
    public Integer getPublishStatus() { return publishStatus; }
    public void setVisibility(Integer visibility) { this.visibility = visibility; }
    public Integer getVisibility() { return visibility; }
    public void setDelFlag(String delFlag) { this.delFlag = delFlag; }
    public String getDelFlag() { return delFlag; }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("courseId", getCourseId())
            .append("graphName", getGraphName())
            .append("subjectCode", getSubjectCode())
            .append("description", getDescription())
            .append("publishStatus", getPublishStatus())
            .append("visibility", getVisibility())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .append("delFlag", getDelFlag())
            .toString();
    }
}
