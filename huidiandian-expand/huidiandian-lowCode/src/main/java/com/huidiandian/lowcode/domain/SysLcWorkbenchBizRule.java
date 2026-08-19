package com.huidiandian.lowcode.domain;

/**
 * 通用工作台业务规则对象 sys_lc_workbench_biz_rule
 */
public class SysLcWorkbenchBizRule {
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long workbenchId;
    private String serviceCode;
    private String serviceName;
    private Integer orderNum;
    private String createBy;
    private java.util.Date createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getWorkbenchId() { return workbenchId; }
    public void setWorkbenchId(Long workbenchId) { this.workbenchId = workbenchId; }
    public String getServiceCode() { return serviceCode; }
    public void setServiceCode(String serviceCode) { this.serviceCode = serviceCode; }
    public String getServiceName() { return serviceName; }
    public void setServiceName(String serviceName) { this.serviceName = serviceName; }
    public Integer getOrderNum() { return orderNum; }
    public void setOrderNum(Integer orderNum) { this.orderNum = orderNum; }
    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }
    public java.util.Date getCreateTime() { return createTime; }
    public void setCreateTime(java.util.Date createTime) { this.createTime = createTime; }
}
