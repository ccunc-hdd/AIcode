package com.huidiandian.lowcode.domain;

import com.huidiandian.common.core.domain.BaseEntity;

/**
 * 游客端自定义注册配置 sys_visitor_register_config
 */
public class SysVisitorRegisterConfig extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String configName;
    /** 页面英文名，唯一，用于路由 */
    private String pageCode;
    /** 用户审核：0不需要 1需要 */
    private String needAudit;
    /** 手机验证码：0不启用 1启用 */
    private String smsEnabled;
    /** 图形验证码：0不启用 1启用 */
    private String captchaEnabled;
    private String agreementText;
    private Long deptId;
    /** 默认角色ID JSON数组 */
    private String roleIds;
    private Long modelId;
    private String tableName;
    /** 字段映射 JSON */
    private String fieldMapping;
    /** 生成的页面源码 ID */
    private Long pageId;
    /** 0正常 1停用 */
    private String status;

    /** 非数据库字段 */
    private String modelName;
    private String deptName;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getConfigName() {
        return configName;
    }

    public void setConfigName(String configName) {
        this.configName = configName;
    }

    public String getPageCode() {
        return pageCode;
    }

    public void setPageCode(String pageCode) {
        this.pageCode = pageCode;
    }

    public String getNeedAudit() {
        return needAudit;
    }

    public void setNeedAudit(String needAudit) {
        this.needAudit = needAudit;
    }

    public String getSmsEnabled() {
        return smsEnabled;
    }

    public void setSmsEnabled(String smsEnabled) {
        this.smsEnabled = smsEnabled;
    }

    public String getCaptchaEnabled() {
        return captchaEnabled;
    }

    public void setCaptchaEnabled(String captchaEnabled) {
        this.captchaEnabled = captchaEnabled;
    }

    public String getAgreementText() {
        return agreementText;
    }

    public void setAgreementText(String agreementText) {
        this.agreementText = agreementText;
    }

    public Long getDeptId() {
        return deptId;
    }

    public void setDeptId(Long deptId) {
        this.deptId = deptId;
    }

    public String getRoleIds() {
        return roleIds;
    }

    public void setRoleIds(String roleIds) {
        this.roleIds = roleIds;
    }

    public Long getModelId() {
        return modelId;
    }

    public void setModelId(Long modelId) {
        this.modelId = modelId;
    }

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    public String getFieldMapping() {
        return fieldMapping;
    }

    public void setFieldMapping(String fieldMapping) {
        this.fieldMapping = fieldMapping;
    }

    public Long getPageId() {
        return pageId;
    }

    public void setPageId(Long pageId) {
        this.pageId = pageId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getModelName() {
        return modelName;
    }

    public void setModelName(String modelName) {
        this.modelName = modelName;
    }

    public String getDeptName() {
        return deptName;
    }

    public void setDeptName(String deptName) {
        this.deptName = deptName;
    }
}
