package com.huidiandian.sysintro.domain.vo;

import java.io.Serializable;
import java.util.List;

/**
 * 模块字段分组检查视图对象（向导步骤2：设置字段分组）
 * 
 * @author huidiandian
 */
public class ModuleFieldGroupCheckVO implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 模块ID */
    private Long moduleId;

    /** 模块名称 */
    private String moduleName;

    /** 物理表名 */
    private String tableName;

    /** 所属子系统名称 */
    private String subsystemName;

    /** 排序号 */
    private Integer orderNum;

    /** 业务字段数量（不含分组说明字段 remark） */
    private Integer fieldCount;

    /** 已有分组数量（remark 说明字段个数） */
    private Integer groupCount;

    /** 已有分组名称列表 */
    private List<String> groupNames;

    /** 是否满足 AI 自动分组条件：字段数>=9 且尚未配置任何分组 */
    private Boolean autoGroup;

    /** 业务字段简要列表（按表单顺序，供 AI 分组提示词注入） */
    private List<ModuleFieldBriefVO> fields;

    public Long getModuleId() {
        return moduleId;
    }

    public void setModuleId(Long moduleId) {
        this.moduleId = moduleId;
    }

    public String getModuleName() {
        return moduleName;
    }

    public void setModuleName(String moduleName) {
        this.moduleName = moduleName;
    }

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    public String getSubsystemName() {
        return subsystemName;
    }

    public void setSubsystemName(String subsystemName) {
        this.subsystemName = subsystemName;
    }

    public Integer getOrderNum() {
        return orderNum;
    }

    public void setOrderNum(Integer orderNum) {
        this.orderNum = orderNum;
    }

    public Integer getFieldCount() {
        return fieldCount;
    }

    public void setFieldCount(Integer fieldCount) {
        this.fieldCount = fieldCount;
    }

    public Integer getGroupCount() {
        return groupCount;
    }

    public void setGroupCount(Integer groupCount) {
        this.groupCount = groupCount;
    }

    public List<String> getGroupNames() {
        return groupNames;
    }

    public void setGroupNames(List<String> groupNames) {
        this.groupNames = groupNames;
    }

    public Boolean getAutoGroup() {
        return autoGroup;
    }

    public void setAutoGroup(Boolean autoGroup) {
        this.autoGroup = autoGroup;
    }

    public List<ModuleFieldBriefVO> getFields() {
        return fields;
    }

    public void setFields(List<ModuleFieldBriefVO> fields) {
        this.fields = fields;
    }
}
