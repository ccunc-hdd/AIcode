package com.huidiandian.lowcode.domain;

import java.io.Serializable;
import java.util.Date;

/**
 * 子应用套件关联安装表对象 sys_suite_sub_app
 */
public class SysSuiteSubApp implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 安装ID，雪花ID */
    private Long id;

    /** 子应用唯一标识 */
    private String subAppId;

    /** 关联套件ID */
    private Long suiteId;

    /** 当前正在运行的版本号 */
    private String currentVersion;

    /** 安装状态：0未安装，1安装中，2已安装，3安装失败 */
    private String installStatus;

    /** 物理安装/执行SQL报错时的异常堆栈记录 */
    private String errorMessage;

    /** 首次安装成功时间 */
    private Date installTime;

    /** 最近更新升级时间 */
    private Date updateTime;

    // 辅助字段（展示套件基础信息用）
    private String suiteCode;
    private String suiteName;
    private String description;
    private String icon;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSubAppId() {
        return subAppId;
    }

    public void setSubAppId(String subAppId) {
        this.subAppId = subAppId;
    }

    public Long getSuiteId() {
        return suiteId;
    }

    public void setSuiteId(Long suiteId) {
        this.suiteId = suiteId;
    }

    public String getCurrentVersion() {
        return currentVersion;
    }

    public void setCurrentVersion(String currentVersion) {
        this.currentVersion = currentVersion;
    }

    public String getInstallStatus() {
        return installStatus;
    }

    public void setInstallStatus(String installStatus) {
        this.installStatus = installStatus;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public Date getInstallTime() {
        return installTime;
    }

    public void setInstallTime(Date installTime) {
        this.installTime = installTime;
    }

    public Date getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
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

    @Override
    public String toString() {
        return "SysSuiteSubApp{" +
                "id=" + id +
                ", subAppId='" + subAppId + '\'' +
                ", suiteId=" + suiteId +
                ", currentVersion='" + currentVersion + '\'' +
                ", installStatus='" + installStatus + '\'' +
                ", errorMessage='" + errorMessage + '\'' +
                ", installTime=" + installTime +
                ", updateTime=" + updateTime +
                '}';
    }
}
