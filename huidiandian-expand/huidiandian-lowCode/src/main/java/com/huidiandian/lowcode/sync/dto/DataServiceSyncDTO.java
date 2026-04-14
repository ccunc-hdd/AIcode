package com.huidiandian.lowcode.sync.dto;

import com.huidiandian.lowcode.domain.SysLcDataService;

import java.io.Serializable;
import java.util.List;

/**
 * 数据服务同步信息 DTO
 */
public class DataServiceSyncDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * 发送方所属应用 / 数据源上下文
     */
    private String dataSource;

    /**
     * 操作类型: add, update, delete, batchAdd
     */
    private String actionType;

    /**
     * 单个数据服务（add/update 时使用）
     */
    private SysLcDataService dataService;

    /**
     * 批量数据服务（batchAdd 时使用）
     */
    private List<SysLcDataService> dataServiceList;

    /**
     * 要删除的 ID 列表（delete 时使用）
     */
    private Long[] ids;

    public String getDataSource() {
        return dataSource;
    }

    public void setDataSource(String dataSource) {
        this.dataSource = dataSource;
    }

    public String getActionType() {
        return actionType;
    }

    public void setActionType(String actionType) {
        this.actionType = actionType;
    }

    public SysLcDataService getDataService() {
        return dataService;
    }

    public void setDataService(SysLcDataService dataService) {
        this.dataService = dataService;
    }

    public List<SysLcDataService> getDataServiceList() {
        return dataServiceList;
    }

    public void setDataServiceList(List<SysLcDataService> dataServiceList) {
        this.dataServiceList = dataServiceList;
    }

    public Long[] getIds() {
        return ids;
    }

    public void setIds(Long[] ids) {
        this.ids = ids;
    }
}
