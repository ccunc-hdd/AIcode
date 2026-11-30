package com.huidiandian.common.core.datasource;

import java.io.Serializable;

/**
 * 集群数据源动态同步消息体
 * 
 * @author huidiandian
 */
public class DatasourceSyncMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 同步行为：
     * LOAD: 加载/挂载新数据源
     * REMOVE: 卸载并安全关闭数据源
     */
    private String action;

    /**
     * 子应用标识
     */
    private String appKey;

    /**
     * 子应用主键ID
     */
    private Long appId;

    public DatasourceSyncMessage() {
    }

    public DatasourceSyncMessage(String action, String appKey, Long appId) {
        this.action = action;
        this.appKey = appKey;
        this.appId = appId;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getAppKey() {
        return appKey;
    }

    public void setAppKey(String appKey) {
        this.appKey = appKey;
    }

    public Long getAppId() {
        return appId;
    }

    public void setAppId(Long appId) {
        this.appId = appId;
    }

    @Override
    public String toString() {
        return "DatasourceSyncMessage{" +
                "action='" + action + '\'' +
                ", appKey='" + appKey + '\'' +
                ", appId=" + appId +
                '}';
    }
}
