package com.huidiandian.system.domain;

import com.huidiandian.common.core.domain.BaseEntity;
import com.huidiandian.common.annotation.Excel;

public class SysAppQuota extends BaseEntity {
    private static final long serialVersionUID = 1L;
    
    private Long quotaId;
    private Long appId;
    
    @Excel(name = "低代码最大建表数")
    private Integer maxTables;
    
    @Excel(name = "单表最大记录数")
    private Integer maxRowsPerTable;
    
    @Excel(name = "用户数量上限")
    private Integer maxUsers;

    public Long getQuotaId() { return quotaId; }
    public void setQuotaId(Long quotaId) { this.quotaId = quotaId; }
    public Long getAppId() { return appId; }
    public void setAppId(Long appId) { this.appId = appId; }
    public Integer getMaxTables() { return maxTables; }
    public void setMaxTables(Integer maxTables) { this.maxTables = maxTables; }
    public Integer getMaxRowsPerTable() { return maxRowsPerTable; }
    public void setMaxRowsPerTable(Integer maxRowsPerTable) { this.maxRowsPerTable = maxRowsPerTable; }
    public Integer getMaxUsers() { return maxUsers; }
    public void setMaxUsers(Integer maxUsers) { this.maxUsers = maxUsers; }
}
