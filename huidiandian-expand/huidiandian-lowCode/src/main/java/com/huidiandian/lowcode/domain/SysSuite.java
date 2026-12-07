package com.huidiandian.lowcode.domain;

import java.io.Serializable;
import java.util.Date;

/**
 * 应用套件主表对象 sys_suite
 */
public class SysSuite implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 套件ID，雪花ID */
    private Long id;

    /** 套件唯一编码 */
    private String suiteCode;

    /** 套件名称 */
    private String suiteName;

    /** 套件类型：0混合型（统一格式） */
    private String suiteType;

    /** 套件描述 */
    private String description;

    /** 展示图标 */
    private String icon;

    /** 套件的最初研发子应用ID */
    private String ownerSubApp;

    /** 套件最初研发子应用名称 */
    private String ownerAppName;

    /** 可见范围：0公开，1私有，2白名单 */
    private String visibility;

    /** 套件状态：0草稿/待审核，1已发布，2下线 */
    private String status;

    /** 删除标识：0正常，2删除 */
    private String delFlag;

    /** 创建者 */
    private String createBy;

    /** 创建时间 */
    private Date createTime;

    /** 更新者 */
    private String updateBy;

    /** 更新时间 */
    private Date updateTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSuiteCode() {
        return suiteCode;
    }

    public void setSuiteCode(String suiteCode) {
        this.suiteCode = suiteCode;
    }

    public String getSuiteName() {
        return suiteName;
    }

    public void setSuiteName(String suiteName) {
        this.suiteName = suiteName;
    }

    public String getSuiteType() {
        return suiteType;
    }

    public void setSuiteType(String suiteType) {
        this.suiteType = suiteType;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }

    public String getOwnerSubApp() {
        return ownerSubApp;
    }

    public void setOwnerSubApp(String ownerSubApp) {
        this.ownerSubApp = ownerSubApp;
    }

    public String getOwnerAppName() {
        return ownerAppName;
    }

    public void setOwnerAppName(String ownerAppName) {
        this.ownerAppName = ownerAppName;
    }

    public String getVisibility() {
        return visibility;
    }

    public void setVisibility(String visibility) {
        this.visibility = visibility;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getDelFlag() {
        return delFlag;
    }

    public void setDelFlag(String delFlag) {
        this.delFlag = delFlag;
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

    @Override
    public String toString() {
        return "SysSuite{" +
                "id=" + id +
                ", suiteCode='" + suiteCode + '\'' +
                ", suiteName='" + suiteName + '\'' +
                ", suiteType='" + suiteType + '\'' +
                ", description='" + description + '\'' +
                ", icon='" + icon + '\'' +
                ", ownerSubApp='" + ownerSubApp + '\'' +
                ", ownerAppName='" + ownerAppName + '\'' +
                ", visibility='" + visibility + '\'' +
                ", status='" + status + '\'' +
                ", delFlag='" + delFlag + '\'' +
                ", createBy='" + createBy + '\'' +
                ", createTime=" + createTime +
                ", updateBy='" + updateBy + '\'' +
                ", updateTime=" + updateTime +
                '}';
    }
}
