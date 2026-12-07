package com.huidiandian.common.core.domain.event;

/**
 * 跨应用/模块初始化通用事件
 */
public class AppInitEvent {
    private String type;
    private String targetAppKey;
    private String dataSource;
    private String appName;


    public AppInitEvent() {}

    public AppInitEvent(String type, String targetAppKey, String dataSource, String appName) {
        this.type = type;
        this.targetAppKey = targetAppKey;
        this.dataSource = dataSource;
        this.appName = appName;
    }


    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getTargetAppKey() {
        return targetAppKey;
    }

    public void setTargetAppKey(String targetAppKey) {
        this.targetAppKey = targetAppKey;
    }

    public String getDataSource() {
        return dataSource;
    }

    public void setDataSource(String dataSource) {
        this.dataSource = dataSource;
    }

    public String getAppName() {
        return appName;
    }

    public void setAppName(String appName) {
        this.appName = appName;
    }


    @Override
    public String toString() {
        return "AppInitEvent{" +
                "type='" + type + '\'' +
                ", targetAppKey='" + targetAppKey + '\'' +
                ", dataSource='" + dataSource + '\'' +
                ", appName='" + appName + '\'' +
                '}';
    }

}
