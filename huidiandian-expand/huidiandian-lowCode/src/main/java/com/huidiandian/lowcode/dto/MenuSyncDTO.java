package com.huidiandian.lowcode.dto;

import java.io.Serializable;

public class MenuSyncDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * 数据源上下文
     */
    private String dataSource;

    /**
     * 页面源代码 ID
     */
    private Long sourceId;

    /**
     * 页面当前路由
     */
    private String routePath;

    /**
     * 页面旧路由 (如果有)
     */
    private String oldRoutePath;

    public String getDataSource() {
        return dataSource;
    }

    public void setDataSource(String dataSource) {
        this.dataSource = dataSource;
    }

    public Long getSourceId() {
        return sourceId;
    }

    public void setSourceId(Long sourceId) {
        this.sourceId = sourceId;
    }

    public String getRoutePath() {
        return routePath;
    }

    public void setRoutePath(String routePath) {
        this.routePath = routePath;
    }

    public String getOldRoutePath() {
        return oldRoutePath;
    }

    public void setOldRoutePath(String oldRoutePath) {
        this.oldRoutePath = oldRoutePath;
    }
}

