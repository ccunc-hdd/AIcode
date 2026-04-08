package com.huidiandian.system.domain;

import com.huidiandian.common.core.domain.BaseEntity;
import com.huidiandian.common.annotation.Excel;
import com.fasterxml.jackson.annotation.JsonIgnore;

public class SysApp extends BaseEntity {
    private static final long serialVersionUID = 1L;
    private Long appId;
    @Excel(name = "应用标识")
    private String appKey;
    @Excel(name = "应用名称")
    private String appName;
    private String dbUrl;
    private String dbUsername;
    private String dbPassword;
    private String frontendUrl;
    @Excel(name = "状态")
    private String status;
    private Long ownerId;

    public Long getAppId() { return appId; }
    public void setAppId(Long appId) { this.appId = appId; }
    public String getAppKey() { return appKey; }
    public void setAppKey(String appKey) { this.appKey = appKey; }
    public String getAppName() { return appName; }
    public void setAppName(String appName) { this.appName = appName; }
    public String getDbUrl() { return dbUrl; }
    public void setDbUrl(String dbUrl) { this.dbUrl = dbUrl; }
    public String getDbUsername() { return dbUsername; }
    public void setDbUsername(String dbUsername) { this.dbUsername = dbUsername; }
    @JsonIgnore
    public String getDbPassword() { return dbPassword; }
    public void setDbPassword(String dbPassword) { this.dbPassword = dbPassword; }
    public String getFrontendUrl() { return frontendUrl; }
    public void setFrontendUrl(String frontendUrl) { this.frontendUrl = frontendUrl; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getOwnerId() { return ownerId; }
    public void setOwnerId(Long ownerId) { this.ownerId = ownerId; }
}
