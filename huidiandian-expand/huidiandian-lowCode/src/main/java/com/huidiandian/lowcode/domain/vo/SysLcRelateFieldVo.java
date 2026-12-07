package com.huidiandian.lowcode.domain.vo;

import java.io.Serializable;
import java.util.List;

/**
 * 关联字段信息VO，包含了子表字段定义（带权限校验）
 * 
 * @author antigravity
 */
public class SysLcRelateFieldVo extends SysLcModelColumnSimpleVo implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 关联的子表字段定义列表 */
    private List<SysLcModelColumnSimpleVo> subColumns;

    /** 关联子模块名称（用于自动编写按钮文案） */
    private String subModuleName;

    /** 关联字段的元数据配置，用于前端注入 Pinia 缓存以消解 getConfig 请求 */
    private SysLcRelatedFieldConfigVo fieldConfig;

    public SysLcRelateFieldVo() {
        super();
    }

    public SysLcRelateFieldVo(SysLcModelColumnSimpleVo source) {
        super();
        if (source != null) {
            this.setColumnName(source.getColumnName());
            this.setColumnComment(source.getColumnComment());
            this.setComponentType(source.getComponentType());
            this.setIsList(source.getIsList());
            this.setIsQuery(source.getIsQuery());
            this.setSortOrder(source.getSortOrder());
            this.setOptions(source.getOptions());
            this.setOptionType(source.getOptionType());
            this.setIsRequired(source.getIsRequired());
            this.setIsInsert(source.getIsInsert());
            this.setIsEdit(source.getIsEdit());
            this.setIsDetail(source.getIsDetail());
            this.setSelectLimit(source.getSelectLimit());
            this.setDateFormat(source.getDateFormat());
            this.setRelate(source.getRelate());
            this.setRelateType(source.getRelateType());
        }
    }

    public List<SysLcModelColumnSimpleVo> getSubColumns() {
        return subColumns;
    }

    public void setSubColumns(List<SysLcModelColumnSimpleVo> subColumns) {
        this.subColumns = subColumns;
    }

    public String getSubModuleName() {
        return subModuleName;
    }

    public void setSubModuleName(String subModuleName) {
        this.subModuleName = subModuleName;
    }

    public SysLcRelatedFieldConfigVo getFieldConfig() {
        return fieldConfig;
    }

    public void setFieldConfig(SysLcRelatedFieldConfigVo fieldConfig) {
        this.fieldConfig = fieldConfig;
    }
}