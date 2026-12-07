package com.huidiandian.ai.domain;

import com.huidiandian.common.core.domain.BaseEntity;

/**
 * 需求分析实体
 *
 * @author huidiandian
 */
public class RequirementAnalysis extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 主键ID*/
    private Long id;

    /** 项目名称 */
    private String projectName;

    /** 类别 ID，关联通用树（sys_category_tree）节点 id */
    private Long categoryId;

    /** 系统功能简介（对应占位符 {web_summary}） */
    private String summary;

    /** 需求内容（富文本） */
    private String requirementContent;

    /** 系统需求分析（对应占位符 {target_node_xqxy}和{web_content}） */
    private String responseContent;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getProjectName() {
        return projectName;
    }

    public void setProjectName(String projectName) {
        this.projectName = projectName;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getRequirementContent() {
        return requirementContent;
    }

    public void setRequirementContent(String requirementContent) {
        this.requirementContent = requirementContent;
    }

    public String getResponseContent() {
        return responseContent;
    }

    public void setResponseContent(String responseContent) {
        this.responseContent = responseContent;
    }

    @Override
    public String toString() {
        return "RequirementAnalysis{" +
                "id=" + id +
                ", projectName='" + projectName + '\'' +
                ", categoryId=" + categoryId +
                ", summary='" + summary + '\'' +
                '}';
    }
}
