package com.huidiandian.lowcode.domain;

import java.io.Serializable;
import java.util.Date;

/**
 * 低代码组件管理对象 sys_lc_component
 *
 * @author Antigravity
 */
public class SysLcComponent implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 组件ID */
    private Long id;

    /** 组件中文名 */
    private String componentName;

    /** 组件编码/标签名 (例如 LcForm) */
    private String componentCode;

    /** 分类 (layout布局, basic基础, advanced高级, data数据) */
    private String category;

    /** 图标样式 */
    private String icon;

    /** 组件简介 */
    private String description;

    /** 组件使用详细说明 (Markdown格式) */
    private String docContent;

    /** 状态 (0正常 1停用) */
    private String status;

    /** 排序 */
    private Integer orderNum;

    /** 创建者 */
    private String createBy;

    /** 创建时间 */
    private Date createTime;

    /** 更新者 */
    private String updateBy;

    /** 更新时间 */
    private Date updateTime;

    /** 备注 */
    private String remark;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getComponentName() {
        return componentName;
    }

    public void setComponentName(String componentName) {
        this.componentName = componentName;
    }

    public String getComponentCode() {
        return componentCode;
    }

    public void setComponentCode(String componentCode) {
        this.componentCode = componentCode;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getDocContent() {
        return docContent;
    }

    public void setDocContent(String docContent) {
        this.docContent = docContent;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getOrderNum() {
        return orderNum;
    }

    public void setOrderNum(Integer orderNum) {
        this.orderNum = orderNum;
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

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    @Override
    public String toString() {
        return "SysLcComponent{" +
                "id=" + id +
                ", componentName='" + componentName + '\'' +
                ", componentCode='" + componentCode + '\'' +
                ", category='" + category + '\'' +
                ", icon='" + icon + '\'' +
                ", description='" + description + '\'' +
                ", docContent='" + (docContent != null && docContent.length() > 50 ? docContent.substring(0, 50) + "..." : docContent) + '\'' +
                ", status='" + status + '\'' +
                ", orderNum=" + orderNum +
                ", createBy='" + createBy + '\'' +
                ", createTime=" + createTime +
                ", updateBy='" + updateBy + '\'' +
                ", updateTime=" + updateTime +
                ", remark='" + remark + '\'' +
                '}';
    }
}
