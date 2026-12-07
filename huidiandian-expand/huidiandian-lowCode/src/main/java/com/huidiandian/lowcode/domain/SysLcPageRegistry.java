package com.huidiandian.lowcode.domain;

import com.huidiandian.common.core.domain.BaseEntity;

public class SysLcPageRegistry extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String pageCode;
    private String routePath;
    private String currentVersion;
    private String status;
    private Long modelId;
    private String terminalType;

    /** 页面分类 */
    private String pageCategory;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getPageCode() {
        return pageCode;
    }

    public void setPageCode(String pageCode) {
        this.pageCode = pageCode;
    }

    public String getRoutePath() {
        return routePath;
    }

    public void setRoutePath(String routePath) {
        this.routePath = routePath;
    }

    public String getCurrentVersion() {
        return currentVersion;
    }

    public void setCurrentVersion(String currentVersion) {
        this.currentVersion = currentVersion;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Long getModelId() {
        return modelId;
    }

    public void setModelId(Long modelId) {
        this.modelId = modelId;
    }

    public String getTerminalType() {
        return terminalType;
    }

    public void setTerminalType(String terminalType) {
        this.terminalType = terminalType;
    }

    public String getPageCategory() {
        return pageCategory;
    }

    public void setPageCategory(String pageCategory) {
        this.pageCategory = pageCategory;
    }

    @Override
    public String toString() {
        return "SysLcPageRegistry{" +
                "id=" + id +
                ", pageCode='" + pageCode + '\'' +
                ", routePath='" + routePath + '\'' +
                ", currentVersion='" + currentVersion + '\'' +
                ", status='" + status + '\'' +
                ", modelId=" + modelId +
                ", terminalType='" + terminalType + '\'' +
                ", pageCategory='" + pageCategory + '\'' +
                '}';
    }
}
