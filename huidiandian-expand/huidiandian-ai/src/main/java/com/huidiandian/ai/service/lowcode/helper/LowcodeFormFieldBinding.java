package com.huidiandian.ai.service.lowcode.helper;

/**
 * 表单字段绑定描述：AI 标记表单项对应物理列，组件类型由模型元数据决定。
 */
public class LowcodeFormFieldBinding {

    /** LC_DYNAMIC_START 标记 ID，如 relate_title、tree_lc_gzjh_category */
    private String markerId;

    /** 归属物理表名 */
    private String tableName;

    /** 物理列名（下划线） */
    private String columnName;

    /** el-col 列宽，默认 12；textarea/upload 等由生成器强制 24 */
    private Integer span;

    /** 表单区块 ID，如 form_lc_gzjh */
    private String blockId;

    public String getMarkerId() {
        return markerId;
    }

    public void setMarkerId(String markerId) {
        this.markerId = markerId;
    }

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    public String getColumnName() {
        return columnName;
    }

    public void setColumnName(String columnName) {
        this.columnName = columnName;
    }

    public Integer getSpan() {
        return span;
    }

    public void setSpan(Integer span) {
        this.span = span;
    }

    public String getBlockId() {
        return blockId;
    }

    public void setBlockId(String blockId) {
        this.blockId = blockId;
    }
}
