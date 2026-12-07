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

    /** 后端类型: SQL | GROOVY | NONE */
    private String backendType;

    /** 后端 Groovy 脚本源码 */
    private String backendScript;

    /** 前端 Vue 页面源码内容 */
    private String vueContent;

    /** 组件专属建表 DDL SQL */
    private String ddlScript;

    /** 开发/上传该组件的源子应用ID */
    private String ownerApp;

    /** 是否发布到组件市场: 0否 1是 */
    private String isMarket;

    public String getBackendType() {
        return backendType;
    }

    public void setBackendType(String backendType) {
        this.backendType = backendType;
    }

    public String getBackendScript() {
        return backendScript;
    }

    public void setBackendScript(String backendScript) {
        this.backendScript = backendScript;
    }

    public String getVueContent() {
        return vueContent;
    }

    public void setVueContent(String vueContent) {
        this.vueContent = vueContent;
    }

    public String getDdlScript() {
        return ddlScript;
    }

    public void setDdlScript(String ddlScript) {
        this.ddlScript = ddlScript;
    }

    public String getOwnerApp() {
        return ownerApp;
    }

    public void setOwnerApp(String ownerApp) {
        this.ownerApp = ownerApp;
    }

    public String getIsMarket() {
        return isMarket;
    }

    public void setIsMarket(String isMarket) {
        this.isMarket = isMarket;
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
                ", backendType='" + backendType + '\'' +
                ", backendScript='" + (backendScript != null && backendScript.length() > 50 ? backendScript.substring(0, 50) + "..." : backendScript) + '\'' +
                ", vueContent='" + (vueContent != null && vueContent.length() > 50 ? vueContent.substring(0, 50) + "..." : vueContent) + '\'' +
                ", ddlScript='" + (ddlScript != null && ddlScript.length() > 50 ? ddlScript.substring(0, 50) + "..." : ddlScript) + '\'' +
                ", ownerApp='" + ownerApp + '\'' +
                ", isMarket='" + isMarket + '\'' +
                '}';
    }
}
