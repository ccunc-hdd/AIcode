package com.huidiandian.lowcode.sync.domain;

import com.huidiandian.common.core.domain.BaseEntity;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

/**
 * 数据同步配置对象 sys_lc_sync_config
 * 
 * @author huidiandian
 */
public class SysLcSyncConfig extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** ID */
    private Long id;

    /** 同步名称 */
    private String syncName;

    /** 源类型 (database, api) */
    private String sourceType;

    /** 源配置 (JSON格式) */
    private String sourceConfig;

    /** 目标表 */
    private String targetTable;

    /** 字段映射 (JSON格式) */
    private String fieldMapping;

    /** 同步策略 (insert, update, upsert) */
    private String syncStrategy;

    /** Cron 表达式 */
    private String cronExpression;

    /** 关联的定时任务ID */
    private Long jobId;

    /** 状态 (0正常 1停用) */
    private String status;

    public void setId(Long id) 
    {
        this.id = id;
    }

    public Long getId() 
    {
        return id;
    }
    public void setSyncName(String syncName) 
    {
        this.syncName = syncName;
    }

    public String getSyncName() 
    {
        return syncName;
    }
    public void setSourceType(String sourceType) 
    {
        this.sourceType = sourceType;
    }

    public String getSourceType() 
    {
        return sourceType;
    }
    public void setSourceConfig(String sourceConfig) 
    {
        this.sourceConfig = sourceConfig;
    }

    public String getSourceConfig() 
    {
        return sourceConfig;
    }
    public void setTargetTable(String targetTable) 
    {
        this.targetTable = targetTable;
    }

    public String getTargetTable() 
    {
        return targetTable;
    }
    public void setFieldMapping(String fieldMapping) 
    {
        this.fieldMapping = fieldMapping;
    }

    public String getFieldMapping() 
    {
        return fieldMapping;
    }
    public void setSyncStrategy(String syncStrategy) 
    {
        this.syncStrategy = syncStrategy;
    }

    public String getSyncStrategy() 
    {
        return syncStrategy;
    }
    public void setCronExpression(String cronExpression) 
    {
        this.cronExpression = cronExpression;
    }

    public String getCronExpression() 
    {
        return cronExpression;
    }
    public void setJobId(Long jobId) 
    {
        this.jobId = jobId;
    }

    public Long getJobId() 
    {
        return jobId;
    }
    public void setStatus(String status) 
    {
        this.status = status;
    }

    public String getStatus() 
    {
        return status;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("syncName", getSyncName())
            .append("sourceType", getSourceType())
            .append("sourceConfig", getSourceConfig())
            .append("targetTable", getTargetTable())
            .append("fieldMapping", getFieldMapping())
            .append("syncStrategy", getSyncStrategy())
            .append("cronExpression", getCronExpression())
            .append("jobId", getJobId())
            .append("status", getStatus())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .append("remark", getRemark())
            .toString();
    }
}
