package com.huidiandian.lowcode.domain;

import com.huidiandian.common.core.domain.BaseEntity;

public class SysLcPageVersion extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String pageCode;
    private String versionNum;
    private String modulePath;
    private String status;
    private String terminalType;
    private Long modelId;
    private String vueSource;


    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getModelId() {
        return modelId;
    }

    public void setModelId(Long modelId) {
        this.modelId = modelId;
    }

    public String getPageCode() {
        return pageCode;
    }

    public void setPageCode(String pageCode) {
        this.pageCode = pageCode;
    }

    public String getVersionNum() {
        return versionNum;
    }

    public void setVersionNum(String versionNum) {
        this.versionNum = versionNum;
    }

    public String getModulePath() {
        return modulePath;
    }

    public void setModulePath(String modulePath) {
        this.modulePath = modulePath;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getTerminalType() {
        return terminalType;
    }

    public void setTerminalType(String terminalType) {
        this.terminalType = terminalType;
    }

    public String getVueSource() {
        return vueSource;
    }

    public void setVueSource(String vueSource) {
        this.vueSource = vueSource;
    }


    @Override
    public String toString() {
        return "SysLcPageVersion{" +
                "id=" + id +
                ", pageCode='" + pageCode + '\'' +
                ", versionNum='" + versionNum + '\'' +
                ", modulePath='" + modulePath + '\'' +
                ", status='" + status + '\'' +
                ", terminalType='" + terminalType + '\'' +
                ", modelId=" + modelId +
                ", vueSource='" + vueSource + '\'' +
                '}';
    }

}
