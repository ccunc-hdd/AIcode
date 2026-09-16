package com.huidiandian.sysintro.domain.vo;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 模块关联检查信息视图对象
 * 
 * @author huidiandian
 */
public class ModuleRelateCheckVO implements Serializable {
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

    /** 排序号 */
    private Integer orderNum;

    /** 关联到业务模块的字段数量 */
    private int relateFieldCount;

    /** 关联到业务模块的数量(按目标模块去重) */
    private int relateModuleCount;

    /** 关联字段明细 */
    private List<ModuleRelateFieldVO> relateFields = new ArrayList<>();

    /** 选项卡显示(页签)字段数量 */
    private int tabFieldCount;

    /** 选项卡显示(页签)字段名称列表 */
    private List<String> tabFieldNames = new ArrayList<>();

    /** 是否满足自动配置选项卡条件(关联字段>=2且全部未开启选项卡) */
    private boolean autoConfig;

    /** 列表展示形式（table/timeline/calendar/gantt/gallery/image-text/text-only/card/collapse） */
    private String listDisplayType;

    /** 左树字段名称（已设置左树显示的字段，未设置时为空） */
    private String leftTreeField;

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

    public Integer getOrderNum() {
        return orderNum;
    }

    public void setOrderNum(Integer orderNum) {
        this.orderNum = orderNum;
    }

    public int getRelateFieldCount() {
        return relateFieldCount;
    }

    public void setRelateFieldCount(int relateFieldCount) {
        this.relateFieldCount = relateFieldCount;
    }

    public int getRelateModuleCount() {
        return relateModuleCount;
    }

    public void setRelateModuleCount(int relateModuleCount) {
        this.relateModuleCount = relateModuleCount;
    }

    public List<ModuleRelateFieldVO> getRelateFields() {
        return relateFields;
    }

    public void setRelateFields(List<ModuleRelateFieldVO> relateFields) {
        this.relateFields = relateFields;
    }

    public int getTabFieldCount() {
        return tabFieldCount;
    }

    public void setTabFieldCount(int tabFieldCount) {
        this.tabFieldCount = tabFieldCount;
    }

    public List<String> getTabFieldNames() {
        return tabFieldNames;
    }

    public void setTabFieldNames(List<String> tabFieldNames) {
        this.tabFieldNames = tabFieldNames;
    }

    public boolean isAutoConfig() {
        return autoConfig;
    }

    public void setAutoConfig(boolean autoConfig) {
        this.autoConfig = autoConfig;
    }

    public String getListDisplayType() {
        return listDisplayType;
    }

    public void setListDisplayType(String listDisplayType) {
        this.listDisplayType = listDisplayType;
    }

    public String getLeftTreeField() {
        return leftTreeField;
    }

    public void setLeftTreeField(String leftTreeField) {
        this.leftTreeField = leftTreeField;
    }
}
