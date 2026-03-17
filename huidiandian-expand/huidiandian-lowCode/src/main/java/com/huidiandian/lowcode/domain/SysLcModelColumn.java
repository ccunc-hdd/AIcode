package com.huidiandian.lowcode.domain;

import java.io.Serializable;
import java.util.Date;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.huidiandian.common.utils.StringUtils;

/**
 * 低代码模型字段元数据对象 sys_lc_model_column
 */
public class SysLcModelColumn implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 模型列ID */
    private Long id;

    /** 归属模型表ID */
    private Long tableId;

    /** 列名称(物理字段名) */
    private String columnName;

    /** 列描述(中文) */
    private String columnComment;

    /** 物理字段类型(如: varchar(255)) */
    private String columnType;

    /** 前端表单组件类型(如: input-text) */
    private String componentType;

    /** 是否必填（1是，0否） */
    private Integer isRequired;

    /** 是否列表显示（1是，0否） */
    private Integer isList;

    /** 字段类别（default默认字段，business业务字段） */
    private String columnCategory;

    /** 校验规则 JSON 字符串 */
    private String validations;

    /** 校验错误提示 JSON 字符串 */
    private String validationErrors;

    /** 是否在数值变化时校验 (1是，0否) */
    private Integer validateOnChange;

    /** 最小长度 */
    private Integer minLength;

    /** 最大长度 */
    private Integer maxLength;

    /** 最小值 */
    private java.math.BigDecimal minimum;

    /** 最大值 */
    private java.math.BigDecimal maximum;

    /** 正则表达式 */
    private String matchRegExp;

    /** 创建时间 */
    private Date createTime;

    /** 更新时间 */
    private Date updateTime;

    /** 排序字段 */
    private Integer sortOrder;

    /** 是否显示查询（1是，0否） */
    private Integer isQuery;

    /** 是否添加页显示（1是，0否） */
    private Integer isInsert;

    /** 是否修改页显示（1是，0否） */
    private Integer isEdit;

    /** 是否查看页显示（1是，0否） */
    private Integer isDetail;

    /** 是否作为导出列（1是，0否） */
    private Integer isExport;

    /** 是否作为导入列（1是，0否） */
    private Integer isImport;

    /** 逻辑删除标识（0代表存在 2代表删除） */
    private String delFlag;

    /** 配置接口URL */
    private String sourceUrl;

    /** 显示字段名称 */
    private String labelField = "name";

    /** 取值字段名称 */
    private String valueField = "id";

    /** 日期格式 */
    private String dateFormat = "yyyy-MM-dd";

    /** 是否唯一（1是，0否） */
    private Integer isUnique;

    /** 关联表名（相关字段） */
    private String relate;

    /** 相关字段类别 */
    private String relateType;

    /** 备选项(不直接存储在数据库列中，而是解析自 validations JSON) */
    private String options;

    /** 选择数量限制 */
    private Integer selectLimit;

    // Getters and Setters

    public String getRelate() {
        return relate;
    }

    public void setRelate(String relate) {
        this.relate = relate;
    }

    public String getRelateType() {
        return relateType;
    }

    public void setRelateType(String relateType) {
        this.relateType = relateType;
    }

    public String getOptions() {
        if (StringUtils.isNotEmpty(validations)) {
            try {
                JSONObject json = JSON.parseObject(validations);
                if (json.containsKey("options")) {
                    return json.getString("options");
                }
            } catch (Exception e) {
                // 忽略解析错误
            }
        }
        return options;
    }

    public void setOptions(String options) {
        this.options = options;
        // 同步到 validations JSON 中
        JSONObject json;
        if (StringUtils.isNotEmpty(validations)) {
            try {
                json = JSON.parseObject(validations);
            } catch (Exception e) {
                json = new JSONObject();
            }
        } else {
            json = new JSONObject();
        }
        json.put("options", options);
        this.validations = json.toJSONString();
    }

    public Integer getSelectLimit() {
        return selectLimit;
    }

    public void setSelectLimit(Integer selectLimit) {
        this.selectLimit = selectLimit;
    }

    public Integer getIsUnique() {
        return isUnique;
    }

    public void setIsUnique(Integer isUnique) {
        this.isUnique = isUnique;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getTableId() {
        return tableId;
    }

    public void setTableId(Long tableId) {
        this.tableId = tableId;
    }

    public String getColumnName() {
        return columnName;
    }

    public void setColumnName(String columnName) {
        this.columnName = columnName;
    }

    public String getColumnComment() {
        return columnComment;
    }

    public void setColumnComment(String columnComment) {
        this.columnComment = columnComment;
    }

    public String getColumnType() {
        return columnType;
    }

    public void setColumnType(String columnType) {
        this.columnType = columnType;
    }

    public String getComponentType() {
        return componentType;
    }

    public void setComponentType(String componentType) {
        this.componentType = componentType;
    }

    public Integer getIsRequired() {
        return isRequired;
    }

    public void setIsRequired(Integer isRequired) {
        this.isRequired = isRequired;
    }

    public Integer getIsList() {
        return isList;
    }

    public void setIsList(Integer isList) {
        this.isList = isList;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public Date getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
    }

    public String getDelFlag() {
        return delFlag;
    }

    public void setDelFlag(String delFlag) {
        this.delFlag = delFlag;
    }

    public String getColumnCategory() {
        return columnCategory;
    }

    public void setColumnCategory(String columnCategory) {
        this.columnCategory = columnCategory;
    }

    public String getValidations() {
        return validations;
    }

    public void setValidations(String validations) {
        this.validations = validations;
    }

    public String getValidationErrors() {
        return validationErrors;
    }

    public void setValidationErrors(String validationErrors) {
        this.validationErrors = validationErrors;
    }

    public Integer getValidateOnChange() {
        return validateOnChange;
    }

    public void setValidateOnChange(Integer validateOnChange) {
        this.validateOnChange = validateOnChange;
    }

    public Integer getMinLength() {
        return minLength;
    }

    public void setMinLength(Integer minLength) {
        this.minLength = minLength;
    }

    public Integer getMaxLength() {
        return maxLength;
    }

    public void setMaxLength(Integer maxLength) {
        this.maxLength = maxLength;
    }

    public java.math.BigDecimal getMinimum() {
        return minimum;
    }

    public void setMinimum(java.math.BigDecimal minimum) {
        this.minimum = minimum;
    }

    public java.math.BigDecimal getMaximum() {
        return maximum;
    }

    public void setMaximum(java.math.BigDecimal maximum) {
        this.maximum = maximum;
    }

    public String getMatchRegExp() {
        return matchRegExp;
    }

    public void setMatchRegExp(String matchRegExp) {
        this.matchRegExp = matchRegExp;
    }

    public Integer getIsQuery() {
        return isQuery;
    }

    public void setIsQuery(Integer isQuery) {
        this.isQuery = isQuery;
    }

    public Integer getIsInsert() {
        return isInsert;
    }

    public void setIsInsert(Integer isInsert) {
        this.isInsert = isInsert;
    }

    public Integer getIsEdit() {
        return isEdit;
    }

    public void setIsEdit(Integer isEdit) {
        this.isEdit = isEdit;
    }

    public Integer getIsDetail() {
        return isDetail;
    }

    public void setIsDetail(Integer isDetail) {
        this.isDetail = isDetail;
    }

    public Integer getIsExport() {
        return isExport;
    }

    public void setIsExport(Integer isExport) {
        this.isExport = isExport;
    }

    public Integer getIsImport() {
        return isImport;
    }

    public void setIsImport(Integer isImport) {
        this.isImport = isImport;
    }

    public String getSourceUrl() {
        return sourceUrl;
    }

    public void setSourceUrl(String sourceUrl) {
        this.sourceUrl = sourceUrl;
    }

    public String getLabelField() {
        return labelField;
    }

    public void setLabelField(String labelField) {
        this.labelField = labelField;
    }

    public String getValueField() {
        return valueField;
    }

    public void setValueField(String valueField) {
        this.valueField = valueField;
    }

    public String getDateFormat() {
        return dateFormat;
    }

    public void setDateFormat(String dateFormat) {
        this.dateFormat = dateFormat;
    }

    @Override
    public String toString() {
        return "SysLcModelColumn{" +
                "id=" + id +
                ", tableId=" + tableId +
                ", columnName='" + columnName + '\'' +
                ", columnComment='" + columnComment + '\'' +
                ", columnType='" + columnType + '\'' +
                ", componentType='" + componentType + '\'' +
                ", isRequired=" + isRequired +
                ", isList=" + isList +
                ", isQuery=" + isQuery +
                ", isInsert=" + isInsert +
                ", isEdit=" + isEdit +
                ", isDetail=" + isDetail +
                ", isExport=" + isExport +
                ", isImport=" + isImport +
                ", columnCategory='" + columnCategory + '\'' +
                ", validations='" + validations + '\'' +
                ", validationErrors='" + validationErrors + '\'' +
                ", validateOnChange=" + validateOnChange +
                ", minLength=" + minLength +
                ", maxLength=" + maxLength +
                ", minimum=" + minimum +
                ", maximum=" + maximum +
                ", matchRegExp='" + matchRegExp + '\'' +
                ", createTime=" + createTime +
                ", updateTime=" + updateTime +
                ", delFlag='" + delFlag + '\'' +
                ", sortOrder=" + sortOrder +
                ", sourceUrl='" + sourceUrl + '\'' +
                ", labelField='" + labelField + '\'' +
                ", valueField='" + valueField + '\'' +
                ", dateFormat='" + dateFormat + '\'' +
                ", isUnique=" + isUnique +
                ", relate='" + relate + '\'' +
                ", relateType='" + relateType + '\'' +
                ", options='" + options + '\'' +
                ", selectLimit=" + selectLimit +
                '}';
    }
}
