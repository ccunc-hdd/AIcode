package com.huidiandian.sysintro.domain.vo;

import java.io.Serializable;
import java.util.List;

/**
 * 列表字段精简检查项视图对象（单个需要调整的模块：精简前/后的列表显示口径）
 *
 * @author huidiandian
 */
public class ListTrimCheckVO implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 模块ID */
    private Long moduleId;

    /** 模块名称 */
    private String moduleName;

    /** 物理表名 */
    private String tableName;

    /** 所属分类名称 */
    private String subsystemName;

    /** 模块排序号 */
    private Integer orderNum;

    /** 精简后保留显示的基础字段（按字段排序号取前 6 个） */
    private List<ListTrimFieldVO> keepFields;

    /** 当前列表显示的业务字段数 */
    private Integer curListCount;

    /** 精简后保留显示的字段数 */
    private Integer keepCount;

    /** 本次将关闭列表显示的字段数 */
    private Integer closeCount;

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

    public List<ListTrimFieldVO> getKeepFields() {
        return keepFields;
    }

    public void setKeepFields(List<ListTrimFieldVO> keepFields) {
        this.keepFields = keepFields;
    }

    public Integer getCurListCount() {
        return curListCount;
    }

    public void setCurListCount(Integer curListCount) {
        this.curListCount = curListCount;
    }

    public Integer getKeepCount() {
        return keepCount;
    }

    public void setKeepCount(Integer keepCount) {
        this.keepCount = keepCount;
    }

    public Integer getCloseCount() {
        return closeCount;
    }

    public void setCloseCount(Integer closeCount) {
        this.closeCount = closeCount;
    }
}
