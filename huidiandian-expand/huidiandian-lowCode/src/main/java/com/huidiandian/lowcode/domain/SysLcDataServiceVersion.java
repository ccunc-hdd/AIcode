package com.huidiandian.lowcode.domain;

import com.huidiandian.common.core.domain.BaseEntity;

/**
 * 数据服务历史版本对象 sys_lc_data_service_version
 */
public class SysLcDataServiceVersion extends BaseEntity {
    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 数据服务 id */
    private Long serviceId;

    /** 服务编码 */
    private String serviceCode;

    /** 服务名称快照 */
    private String serviceName;

    /** 版本号，v1.0.N */
    private String versionNum;

    /** 服务类型（1 内置 2 自定义 SQL） */
    private String serviceType;

    /** 关联模型 id */
    private Long modelId;

    /** 绑定页面 id */
    private Long pageId;

    /** 配置型服务的定义 */
    private String configJson;

    /** 自定义 SQL 全文 */
    private String customSql;

    /** 入参定义 */
    private String reqParamsJson;

    /** 返回字段定义 */
    private String resParamsJson;

    /** 状态（0 正常 1 已归档） */
    private String status;

    /** 本次变更摘要 */
    private String changeSummary;

    /** 若为回滚产生，记录来源版本号 */
    private String sourceVersion;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getServiceId() {
        return serviceId;
    }

    public void setServiceId(Long serviceId) {
        this.serviceId = serviceId;
    }

    public String getServiceCode() {
        return serviceCode;
    }

    public void setServiceCode(String serviceCode) {
        this.serviceCode = serviceCode;
    }

    public String getServiceName() {
        return serviceName;
    }

    public void setServiceName(String serviceName) {
        this.serviceName = serviceName;
    }

    public String getVersionNum() {
        return versionNum;
    }

    public void setVersionNum(String versionNum) {
        this.versionNum = versionNum;
    }

    public String getServiceType() {
        return serviceType;
    }

    public void setServiceType(String serviceType) {
        this.serviceType = serviceType;
    }

    public Long getModelId() {
        return modelId;
    }

    public void setModelId(Long modelId) {
        this.modelId = modelId;
    }

    public Long getPageId() {
        return pageId;
    }

    public void setPageId(Long pageId) {
        this.pageId = pageId;
    }

    public String getConfigJson() {
        return configJson;
    }

    public void setConfigJson(String configJson) {
        this.configJson = configJson;
    }

    public String getCustomSql() {
        return customSql;
    }

    public void setCustomSql(String customSql) {
        this.customSql = customSql;
    }

    public String getReqParamsJson() {
        return reqParamsJson;
    }

    public void setReqParamsJson(String reqParamsJson) {
        this.reqParamsJson = reqParamsJson;
    }

    public String getResParamsJson() {
        return resParamsJson;
    }

    public void setResParamsJson(String resParamsJson) {
        this.resParamsJson = resParamsJson;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getChangeSummary() {
        return changeSummary;
    }

    public void setChangeSummary(String changeSummary) {
        this.changeSummary = changeSummary;
    }

    public String getSourceVersion() {
        return sourceVersion;
    }

    public void setSourceVersion(String sourceVersion) {
        this.sourceVersion = sourceVersion;
    }
}
