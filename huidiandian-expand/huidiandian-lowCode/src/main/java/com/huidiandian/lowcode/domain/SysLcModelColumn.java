package com.huidiandian.lowcode.domain;

import java.io.Serializable;
import java.util.Date;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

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
    @Pattern(regexp = "^[a-z][a-z0-9_]{0,63}$", message = "字段物理名称不合法：只允许小写字母开头，由小写字母、数字、下划线组成，且不超过64个字符")
    private String columnName;

    /** 列描述(中文) */
    @Size(max = 255, message = "字段名称长度不能超过255个字符")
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

    /** 最小长度 */
    private Integer minLength;

    /** 最大长度 */
    private Integer maxLength;

    /** 前端展示跨度(列宽) */
    private Integer span;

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

    /** 日期格式 */
    private String dateFormat = "yyyy-MM-dd";

    /** 是否唯一（1是，0否） */
    private Integer isUnique;

    /** 关联表名（相关字段） */
    private String relate;

    /** 相关字段类别 */
    private String relateType = "select";

    /** 归属模型表名（非数据库字段，仅用于辅助查询） */
    private String tableName;

    /** 选择数量限制 */
    private Integer selectLimit = 1;
    /** 备选项内容（optionType=text 时使用） */
    private String options;

    /** 选项数据源类型：remote 远程分类树 / text 文本选项 */
    private String optionType;

    /** 搜索配置 */
    private String relateSearch;

    /** 是否左树显示（1是，0否） */
    private Integer isTree;

    /** 选项卡显示（非空时该字段将放入对应名称的选项卡中） */
    private String tabDisplay;

    /** 简短提示（显示在输入操作区域右侧，如：（万元）） */
    private String shortHint;

    /** 提示说明（添加/修改页校验不通过时弹出，并显示在字段附近） */
    private String tipText;

    /** 备注说明（仅作字段备注，不参与页面渲染） */
    private String remarkText;

    /** 是否启用自动编写（1是，0否） */
    private Integer autoWrite;

    /** 自动编写提示词ID（ai_prompt.id） */
    private Long autoWritePromptId;

    /** 上传文件最大大小(MB)；0 表示无限制 */
    private Integer fileSize = 0;

    /** 允许上传的文件扩展名(逗号分隔)；空串表示无限制 */
    private String fileType = "";

    /** 所有文件合计最大大小(MB)；0 表示无限制 */
    private Integer fileTotalSize = 0;

    // Getters and Setters

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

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

    public Integer getSpan() {
        return span;
    }

    public void setSpan(Integer span) {
        this.span = span;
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

    public String getDateFormat() {
        return dateFormat;
    }

    public void setDateFormat(String dateFormat) {
        this.dateFormat = dateFormat;
    }

    public String getRelateSearch() {
        return relateSearch;
    }

    public void setRelateSearch(String relateSearch) {
        this.relateSearch = relateSearch;
    }

    public String getOptions() {
        return options;
    }

    public void setOptions(String options) {
        this.options = options;
    }

    public String getOptionType() {
        return optionType;
    }

    public void setOptionType(String optionType) {
        this.optionType = optionType;
    }

    public Integer getIsTree() {
        return isTree;
    }

    public void setIsTree(Integer isTree) {
        this.isTree = isTree;
    }

    public String getTabDisplay() {
        return tabDisplay;
    }

    public void setTabDisplay(String tabDisplay) {
        this.tabDisplay = tabDisplay;
    }

    public String getShortHint() {
        return shortHint;
    }

    public void setShortHint(String shortHint) {
        this.shortHint = shortHint;
    }

    public String getTipText() {
        return tipText;
    }

    public void setTipText(String tipText) {
        this.tipText = tipText;
    }

    public String getRemarkText() {
        return remarkText;
    }

    public void setRemarkText(String remarkText) {
        this.remarkText = remarkText;
    }

    public Integer getAutoWrite() {
        return autoWrite;
    }

    public void setAutoWrite(Integer autoWrite) {
        this.autoWrite = autoWrite;
    }

    public Long getAutoWritePromptId() {
        return autoWritePromptId;
    }

    public void setAutoWritePromptId(Long autoWritePromptId) {
        this.autoWritePromptId = autoWritePromptId;
    }

    public Integer getFileSize() {
        return fileSize;
    }

    public void setFileSize(Integer fileSize) {
        this.fileSize = fileSize;
    }

    public String getFileType() {
        return fileType;
    }

    public void setFileType(String fileType) {
        this.fileType = fileType;
    }

    public Integer getFileTotalSize() {
        return fileTotalSize;
    }

    public void setFileTotalSize(Integer fileTotalSize) {
        this.fileTotalSize = fileTotalSize;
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
                ", minLength=" + minLength +
                ", maxLength=" + maxLength +
                ", minimum=" + minimum +
                ", maximum=" + maximum +
                ", sortOrder=" + sortOrder +
                ", dateFormat='" + dateFormat + '\'' +
                ", isUnique=" + isUnique +
                ", relate='" + relate + '\'' +
                ", relateType='" + relateType + '\'' +
                ", relateSearch='" + relateSearch + '\'' +
                ", options='" + options + '\'' +
                ", selectLimit=" + selectLimit +
                ", isTree=" + isTree +
                ", tabDisplay='" + tabDisplay + '\'' +
                ", shortHint='" + shortHint + '\'' +
                ", tipText='" + tipText + '\'' +
                ", remarkText='" + remarkText + '\'' +
                ", autoWrite=" + autoWrite +
                ", autoWritePromptId=" + autoWritePromptId +
                ", fileSize=" + fileSize +
                ", fileType='" + fileType + '\'' +
                ", fileTotalSize=" + fileTotalSize +
                '}';
    }
}
