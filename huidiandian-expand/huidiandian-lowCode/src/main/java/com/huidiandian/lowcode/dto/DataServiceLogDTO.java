package com.huidiandian.lowcode.dto;

import com.huidiandian.lowcode.domain.log.SysLcDataServiceLog;

import java.io.Serializable;

/**
 * 数据服务日志异步落库 DTO
 */
public class DataServiceLogDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * 数据源标识，用于多租户下还原上下文
     */
    private String dataSource;

    /**
     * 日志实体
     */
    private SysLcDataServiceLog logEntity;

    public String getDataSource() {
        return dataSource;
    }

    public void setDataSource(String dataSource) {
        this.dataSource = dataSource;
    }

    public SysLcDataServiceLog getLogEntity() {
        return logEntity;
    }

    public void setLogEntity(SysLcDataServiceLog logEntity) {
        this.logEntity = logEntity;
    }
}
