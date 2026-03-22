package com.huidiandian.lowcode.sync.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.huidiandian.common.core.domain.BaseEntity;

/**
 * 数据同步日志对象 sys_lc_sync_log
 * 
 * @author huidiandian
 */
public class SysLcSyncLog extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** ID */
    private Long id;

    /** 配置ID */
    private Long configId;

    /** 同步名称 */
    private String syncName;

    /** 状态 (0成功 1失败) */
    private String status;

    /** 同步数量 */
    private Integer syncCount;

    /** 错误详情 */
    private String errorMessage;

    /** 同步时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    /** 耗时(ms) */
    private Long costTime;

    public void setId(Long id) 
    {
        this.id = id;
    }

    public Long getId() 
    {
        return id;
    }
    public void setConfigId(Long configId) 
    {
        this.configId = configId;
    }

    public Long getConfigId() 
    {
        return configId;
    }
    public void setSyncName(String syncName) 
    {
        this.syncName = syncName;
    }

    public String getSyncName() 
    {
        return syncName;
    }
    public void setStatus(String status) 
    {
        this.status = status;
    }

    public String getStatus() 
    {
        return status;
    }
    public void setSyncCount(Integer syncCount) 
    {
        this.syncCount = syncCount;
    }

    public Integer getSyncCount() 
    {
        return syncCount;
    }
    public void setErrorMessage(String errorMessage) 
    {
        this.errorMessage = errorMessage;
    }

    public String getErrorMessage() 
    {
        return errorMessage;
    }
    public void setCreateTime(Date createTime) 
    {
        this.createTime = createTime;
    }

    public Date getCreateTime() 
    {
        return createTime;
    }
    public void setCostTime(Long costTime) 
    {
        this.costTime = costTime;
    }

    public Long getCostTime() 
    {
        return costTime;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("configId", getConfigId())
            .append("syncName", getSyncName())
            .append("status", getStatus())
            .append("syncCount", getSyncCount())
            .append("errorMessage", getErrorMessage())
            .append("createTime", getCreateTime())
            .append("costTime", getCostTime())
            .toString();
    }
}
