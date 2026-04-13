package com.huidiandian.lowcode.dto;

import java.io.Serializable;

/**
 * 页面发布请求对象
 */
public class PagePublishDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 页面编码 */
    private String pageCode;
    
    /** 版本号 */
    private String versionNum;
    
    /** 路由路径 */
    private String routePath;
    
    /** 终端类型 */
    private String terminalType;
    
    /** 模型ID */
    private Long modelId;
    
    /** 页面分类 */
    private String pageCategory;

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

    public String getRoutePath() {
        return routePath;
    }

    public void setRoutePath(String routePath) {
        this.routePath = routePath;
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
}
