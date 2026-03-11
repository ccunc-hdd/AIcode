package com.huidiandian.lowcode.domain;

import com.huidiandian.common.core.domain.BaseEntity;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

/**
 * 子系统对象 sys_lc_subsystem
 * 
 * @author huidiandian
 */
public class SysLcSubsystem extends BaseEntity {
    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 子系统名称 */
    private String subsystemName;

    /** 类别ID（关联 sys_category_tree） */
    private Long categoryId;

    /** 项目需求 */
    private String projectRequirement;

    /** 需求响应 */
    private String requirementResponse;

    /** 功能模块 */
    private String functionalModule;

    /** 状态（0正常 1停用） */
    private String status;

    /** 类别名称 */
    private String categoryName;

    public void setId(Long id) {
        this.id = id;
    }

    public Long getId() {
        return id;
    }

    public void setSubsystemName(String subsystemName) {
        this.subsystemName = subsystemName;
    }

    public String getSubsystemName() {
        return subsystemName;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setProjectRequirement(String projectRequirement) {
        this.projectRequirement = projectRequirement;
    }

    public String getProjectRequirement() {
        return projectRequirement;
    }

    public void setRequirementResponse(String requirementResponse) {
        this.requirementResponse = requirementResponse;
    }

    public String getRequirementResponse() {
        return requirementResponse;
    }

    public void setFunctionalModule(String functionalModule) {
        this.functionalModule = functionalModule;
    }

    public String getFunctionalModule() {
        return functionalModule;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getStatus() {
        return status;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
                .append("id", getId())
                .append("subsystemName", getSubsystemName())
                .append("categoryId", getCategoryId())
                .append("projectRequirement", getProjectRequirement())
                .append("requirementResponse", getRequirementResponse())
                .append("functionalModule", getFunctionalModule())
                .append("status", getStatus())
                .append("categoryName", getCategoryName())
                .append("createBy", getCreateBy())
                .append("createTime", getCreateTime())
                .append("updateBy", getUpdateBy())
                .append("updateTime", getUpdateTime())
                .append("remark", getRemark())
                .toString();
    }
}
