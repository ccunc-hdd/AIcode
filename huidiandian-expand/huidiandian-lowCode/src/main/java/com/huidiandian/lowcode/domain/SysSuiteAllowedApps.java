package com.huidiandian.lowcode.domain;

import java.io.Serializable;

/**
 * 套件白名单允许访问的子应用对象 sys_suite_allowed_apps
 */
public class SysSuiteAllowedApps implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 主键ID，雪花ID */
    private Long id;

    /** 关联套件ID */
    private Long suiteId;

    /** 可见子应用ID */
    private String subAppId;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getSuiteId() {
        return suiteId;
    }

    public void setSuiteId(Long suiteId) {
        this.suiteId = suiteId;
    }

    public String getSubAppId() {
        return subAppId;
    }

    public void setSubAppId(String subAppId) {
        this.subAppId = subAppId;
    }

    @Override
    public String toString() {
        return "SysSuiteAllowedApps{" +
                "id=" + id +
                ", suiteId=" + suiteId +
                ", subAppId='" + subAppId + '\'' +
                '}';
    }
}
