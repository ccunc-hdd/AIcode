package com.huidiandian.system.domain;

import com.huidiandian.common.core.domain.BaseEntity;
import com.huidiandian.common.annotation.Excel;
import com.fasterxml.jackson.annotation.JsonIgnore;

/**
 * 应用管理对象 sys_app
 * 
 * @author huidiandian
 */
public class SysApp extends BaseEntity {
    private static final long serialVersionUID = 1L;

    /** 应用ID */
    private Long appId;

    /** 应用标识 (子库名称) */
    @Excel(name = "应用标识")
    private String appKey;

    /** 应用名称 */
    @Excel(name = "应用名称")
    private String appName;

    /** 行业领域（字典类型：sys_app_industry） */
    @Excel(name = "行业领域")
    private String industryField;

    /** 数据库URL */
    private String dbUrl;

    /** 数据库用户名 */
    private String dbUsername;

    /** 是否开启独立提示词（0禁用 1启用） */
    private String isIndependentPrompt;


    /** 数据库密码 */
    private String dbPassword;

    /** 从数据库(读库) JDBC URL */
    private String dbSlaveUrl;

    /** 从数据库用户名 */
    private String dbSlaveUsername;

    /** 从数据库密码 */
    private String dbSlavePassword;

    /** 前端访问地址 */
    private String frontendUrl;

    /** 状态 (0创建中 1正常 2失败) */
    @Excel(name = "状态")
    private String status;

    /** 归属人用户ID */
    private Long ownerId;

    /** 归属人名称 (非数据库字段，关联查询) */
    private String ownerName;

    /** 负责人用户ID，逗号分隔 */
    private String managerIds;

    /** 负责人姓名（非数据库字段，列表展示用） */
    private String managerNames;

    /** 查询条件：所有者所属部门ID，逗号分隔 */
    private String ownerDeptIds;

    /** 删除标志（0代表存在 2代表删除） */
    private String delFlag;

    public Long getAppId() { return appId; }
    public void setAppId(Long appId) { this.appId = appId; }
    public String getAppKey() { return appKey; }
    public void setAppKey(String appKey) { this.appKey = appKey; }
    public String getAppName() { return appName; }
    public void setAppName(String appName) { this.appName = appName; }
    public String getIndustryField() { return industryField; }
    public void setIndustryField(String industryField) { this.industryField = industryField; }
    public String getDbUrl() { return dbUrl; }
    public void setDbUrl(String dbUrl) { this.dbUrl = dbUrl; }
    public String getDbUsername() { return dbUsername; }
    public void setDbUsername(String dbUsername) { this.dbUsername = dbUsername; }
    public String getIsIndependentPrompt() { return isIndependentPrompt; }
    public void setIsIndependentPrompt(String isIndependentPrompt) { this.isIndependentPrompt = isIndependentPrompt; }
    @JsonIgnore
    public String getDbPassword() { return dbPassword; }
    public void setDbPassword(String dbPassword) { this.dbPassword = dbPassword; }
    public String getDbSlaveUrl() { return dbSlaveUrl; }
    public void setDbSlaveUrl(String dbSlaveUrl) { this.dbSlaveUrl = dbSlaveUrl; }
    public String getDbSlaveUsername() { return dbSlaveUsername; }
    public void setDbSlaveUsername(String dbSlaveUsername) { this.dbSlaveUsername = dbSlaveUsername; }
    @JsonIgnore
    public String getDbSlavePassword() { return dbSlavePassword; }
    public void setDbSlavePassword(String dbSlavePassword) { this.dbSlavePassword = dbSlavePassword; }
    public String getFrontendUrl() { return frontendUrl; }
    public void setFrontendUrl(String frontendUrl) { this.frontendUrl = frontendUrl; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getOwnerId() { return ownerId; }
    public void setOwnerId(Long ownerId) { this.ownerId = ownerId; }
    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
    public String getManagerIds() { return managerIds; }
    public void setManagerIds(String managerIds) { this.managerIds = managerIds; }
    public String getManagerNames() { return managerNames; }
    public void setManagerNames(String managerNames) { this.managerNames = managerNames; }
    public String getOwnerDeptIds() { return ownerDeptIds; }
    public void setOwnerDeptIds(String ownerDeptIds) { this.ownerDeptIds = ownerDeptIds; }
    public String getDelFlag() { return delFlag; }
    public void setDelFlag(String delFlag) { this.delFlag = delFlag; }
}
