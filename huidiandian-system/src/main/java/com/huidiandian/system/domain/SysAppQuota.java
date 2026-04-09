package com.huidiandian.system.domain;

import com.huidiandian.common.core.domain.BaseEntity;
import com.huidiandian.common.annotation.Excel;

/**
 * 应用配额管理对象 sys_app_quota
 * 
 * @author huidiandian
 */
public class SysAppQuota extends BaseEntity {
    private static final long serialVersionUID = 1L;
    
    /** 配额ID */
    private Long quotaId;

    /** 关联的应用ID */
    private Long appId;
    
    /** 低代码最大建表数 */
    @Excel(name = "低代码最大建表数")
    private Integer maxTables;
    
    /** 单表最大记录数 */
    @Excel(name = "单表最大记录数")
    private Integer maxRowsPerTable;
    
    /** 用户数量上限 */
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
