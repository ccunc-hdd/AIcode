package com.huidiandian.lowcode.domain;

import com.huidiandian.common.core.domain.BaseEntity;

public class SysLcPagePublishStrategy extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String pageCode;
    private String versionNum;
    private String ruleContent;
    private String status;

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

    public String getVersionNum() {
        return versionNum;
    }

    public void setVersionNum(String versionNum) {
        this.versionNum = versionNum;
    }

    public String getRuleContent() {
        return ruleContent;
    }

    public void setRuleContent(String ruleContent) {
        this.ruleContent = ruleContent;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    @Override
    public String toString() {
        return "SysLcPagePublishStrategy{" +
                "id=" + id +
                ", pageCode='" + pageCode + '\'' +
                ", versionNum='" + versionNum + '\'' +
                ", ruleContent='" + ruleContent + '\'' +
                ", status='" + status + '\'' +
                '}';
    }
}
