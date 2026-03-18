package com.huidiandian.lowcode.dto;

import java.io.Serializable;

/**
 * 页面回滚请求对象
 */
public class PageRollbackDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 页面编码 */
    private String pageCode;
    
    /** 版本号 */
    private String versionNum;
    
    /** 终端类型 */
    private String terminalType;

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

    public String getTerminalType() {
        return terminalType;
    }

    public void setTerminalType(String terminalType) {
        this.terminalType = terminalType;
    }
}
