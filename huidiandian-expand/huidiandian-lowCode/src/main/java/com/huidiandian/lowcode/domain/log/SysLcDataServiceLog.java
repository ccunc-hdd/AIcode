package com.huidiandian.lowcode.domain.log;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huidiandian.common.core.domain.BaseEntity;

/**
 * 数据服务调用日志对象 sys_lc_data_service_log
 */
public class SysLcDataServiceLog extends BaseEntity {
    private static final long serialVersionUID = 1L;

    /** ID */
    private Long id;

    /** 服务ID */
    private Long serviceId;

    /** 服务编码 */
    private String serviceCode;

    /** 服务名称 */
    private String serviceName;

    /** 请求参数 */
    private String requestParams;

    /** 状态 (0成功 1失败) */
    private String status;

    /** 错误详情 */
    private String errorMessage;

    /** 耗时(ms) */
    private Long costTime;

    /** 调用IP */
    private String ipaddr;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    public void setId(Long id) {
        this.id = id;
    }

    public Long getId() {
        return id;
    }

    public void setServiceId(Long serviceId) {
        this.serviceId = serviceId;
    }

    public Long getServiceId() {
        return serviceId;
    }

    public void setServiceCode(String serviceCode) {
        this.serviceCode = serviceCode;
    }

    public String getServiceCode() {
        return serviceCode;
    }

    public void setServiceName(String serviceName) {
        this.serviceName = serviceName;
    }

    public String getServiceName() {
        return serviceName;
    }

    public void setRequestParams(String requestParams) {
        this.requestParams = requestParams;
    }

    public String getRequestParams() {
        return requestParams;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getStatus() {
        return status;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setCostTime(Long costTime) {
        this.costTime = costTime;
    }

    public Long getCostTime() {
        return costTime;
    }

    public void setIpaddr(String ipaddr) {
        this.ipaddr = ipaddr;
    }

    public String getIpaddr() {
        return ipaddr;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public Date getCreateTime() {
        return createTime;
    }
}
