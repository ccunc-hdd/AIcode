package com.huidiandian.lowcode.domain;

import java.io.Serializable;
import java.util.Date;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 低代码模型表元数据对象 sys_lc_model_table
 */
public class SysLcModelTable implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 模型表ID */
    private Long id;

    /** 所属分类ID */
    private Long categoryId;

    /** 物理表名称(例如: lc_user)；可空，空则按模块名自动生成 */
    @Pattern(regexp = "^([a-z][a-z0-9_]{0,63})?$", message = "物理表名不合法：只允许小写字母开头，由小写字母、数字、下划线组成，且不超过64个字符")
    private String tableName;

    /** 业务模块名(例如: system) */
    private String moduleName;

    /** 表描述 */
    @Size(max = 255, message = "模型描述长度不能超过255个字符")
    private String tableComment;

    /** 创建者 */
    private String createBy;

    /** 创建时间 */
    private Date createTime;

    /** 更新者 */
    private String updateBy;

    /** 更新时间 */
    private Date updateTime;

    /** 逻辑删除标识（0代表存在 2代表删除） */
    private String delFlag;

    /** 分类类型/编码 */
    private String categoryType;

    /** 绑定的流程编码 */
    private String flowCode;

    /** 是否启用工作流（0禁用 1启用） */
    private String isWorkflowEnabled;

    /** 表类型（system 系统模块，business 业务模块） */
    private String tableCategory;

    /** 排序号 */
    private Integer orderNum;

    /** 选项卡位置（top上方 right右侧 bottom下方 left左侧）；默认值 top 由新增保存时兜底写入，避免部分更新场景被默认值覆盖 */
    private String tabPosition;

    /** 列表页展示形式（table常规 timeline时间轴 calendar日历 gantt甘特图 gallery画廊 image-text图文 text-only题文 tree树 card卡片 collapse折叠面板）；默认值 table 同上 */
    private String listDisplayType;

    /** 时间轴/日历/甘特图展示形式对应的时间字段（列名） */
    private String displayTimeField;

    /** 日历/甘特图展示形式对应的结束时间字段（列名）；为空时按单日事件展示 */
    private String displayEndTimeField;

    /** 画廊/图文展示形式对应的图片字段（列名） */
    private String displayImageField;

    /** 手机版内容页配置（single-bg一行一字段且标题带背景 double-bg两行一字段且标题带背景 single-plain一行一字段且标题无背景 double-plain两行一字段且标题无背景）；默认值 single-plain 同上 */
    private String mobileFormStyle;

    // Getters and Setters

    public String getTableCategory() {
        return tableCategory;
    }

    public void setTableCategory(String tableCategory) {
        this.tableCategory = tableCategory;
    }

    public Integer getOrderNum() {
        return orderNum;
    }

    public void setOrderNum(Integer orderNum) {
        this.orderNum = orderNum;
    }

    public String getTabPosition() {
        return tabPosition;
    }

    public void setTabPosition(String tabPosition) {
        this.tabPosition = tabPosition;
    }

    public String getListDisplayType() {
        return listDisplayType;
    }

    public void setListDisplayType(String listDisplayType) {
        this.listDisplayType = listDisplayType;
    }

    public String getDisplayTimeField() {
        return displayTimeField;
    }

    public void setDisplayTimeField(String displayTimeField) {
        this.displayTimeField = displayTimeField;
    }

    public String getDisplayEndTimeField() {
        return displayEndTimeField;
    }

    public void setDisplayEndTimeField(String displayEndTimeField) {
        this.displayEndTimeField = displayEndTimeField;
    }

    public String getDisplayImageField() {
        return displayImageField;
    }

    public void setDisplayImageField(String displayImageField) {
        this.displayImageField = displayImageField;
    }

    public String getMobileFormStyle() {
        return mobileFormStyle;
    }

    public void setMobileFormStyle(String mobileFormStyle) {
        this.mobileFormStyle = mobileFormStyle;
    }

    public String getCategoryType() {
        return categoryType;
    }

    public void setCategoryType(String categoryType) {
        this.categoryType = categoryType;
    }

    public String getFlowCode() {
        return flowCode;
    }

    public void setFlowCode(String flowCode) {
        this.flowCode = flowCode;
    }

    public String getIsWorkflowEnabled() {
        return isWorkflowEnabled;
    }

    public void setIsWorkflowEnabled(String isWorkflowEnabled) {
        this.isWorkflowEnabled = isWorkflowEnabled;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    public String getModuleName() {
        return moduleName;
    }

    public void setModuleName(String moduleName) {
        this.moduleName = moduleName;
    }

    public String getTableComment() {
        return tableComment;
    }

    public void setTableComment(String tableComment) {
        this.tableComment = tableComment;
    }

    public String getCreateBy() {
        return createBy;
    }

    public void setCreateBy(String createBy) {
        this.createBy = createBy;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public String getUpdateBy() {
        return updateBy;
    }

    public void setUpdateBy(String updateBy) {
        this.updateBy = updateBy;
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

    @Override
    public String toString() {
        return "SysLcModelTable{" +
                "id=" + id +
                ", categoryId=" + categoryId +
                ", tableName='" + tableName + '\'' +
                ", moduleName='" + moduleName + '\'' +
                ", tableComment='" + tableComment + '\'' +
                ", createBy='" + createBy + '\'' +
                ", createTime=" + createTime +
                ", updateBy='" + updateBy + '\'' +
                ", updateTime=" + updateTime +
                ", delFlag='" + delFlag + '\'' +
                ", flowCode='" + flowCode + '\'' +
                ", isWorkflowEnabled='" + isWorkflowEnabled + '\'' +
                ", tabPosition='" + tabPosition + '\'' +
                ", listDisplayType='" + listDisplayType + '\'' +
                ", displayTimeField='" + displayTimeField + '\'' +
                ", displayEndTimeField='" + displayEndTimeField + '\'' +
                ", displayImageField='" + displayImageField + '\'' +
                ", mobileFormStyle='" + mobileFormStyle + '\'' +
                '}';
    }
}
