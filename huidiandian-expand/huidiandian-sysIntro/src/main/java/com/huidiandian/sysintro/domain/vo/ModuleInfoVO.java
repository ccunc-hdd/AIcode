package com.huidiandian.sysintro.domain.vo;

import java.io.Serializable;

/**
 * 模块信息视图对象
 * 
 * @author huidiandian
 */
public class ModuleInfoVO implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 模块ID */
    private Long moduleId;

    /** 模块名称 */
    private String moduleName;

    /** 物理表名 */
    private String tableName;

    /** 所属子系统名称 */
    private String subsystemName;

    /** 所属子系统ID */
    private Long subsystemId;

    /** 模块描述 */
    private String moduleComment;

    /** 数据数量 */
    private Long dataCount;

    /** 排序号 */
    private Integer orderNum;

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

    public Long getSubsystemId() {
        return subsystemId;
    }

    public void setSubsystemId(Long subsystemId) {
        this.subsystemId = subsystemId;
    }

    public String getModuleComment() {
        return moduleComment;
    }

    public void setModuleComment(String moduleComment) {
        this.moduleComment = moduleComment;
    }

    public Long getDataCount() {
        return dataCount;
    }

    public void setDataCount(Long dataCount) {
        this.dataCount = dataCount;
    }

    public Integer getOrderNum() {
        return orderNum;
    }

    public void setOrderNum(Integer orderNum) {
        this.orderNum = orderNum;
    }
}
