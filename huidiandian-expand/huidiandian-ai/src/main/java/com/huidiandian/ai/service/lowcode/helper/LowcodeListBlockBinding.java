package com.huidiandian.ai.service.lowcode.helper;

/**
 * 列表区块绑定：使用模型默认列表列（isList=1）生成标准 el-table。
 */
public class LowcodeListBlockBinding {

    /** LC_DYNAMIC_START 标记，如 table_lc_nrmx */
    private String markerId;

    /** 物理表名 */
    private String tableName;

    /** 是否使用平台默认列表（固定 true，保留字段便于扩展） */
    private Boolean useDefault = Boolean.TRUE;

    /**
     * table-only：仅注入 el-table+分页（详情页内嵌子表）；
     * full：含查询区+工具栏（独立列表页区块，默认 table-only 由 Script 提供查询逻辑时仍只注入表格）
     */
    private String mode = "table-only";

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

    public Boolean getUseDefault() {
        return useDefault;
    }

    public void setUseDefault(Boolean useDefault) {
        this.useDefault = useDefault;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }
}
