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

    /** 是否为测试版 */
    private Boolean isTest;

    /** 发布用户ID (异步使用) */
    private Long userId;

    /** 发布用户名 (异步使用) */
    private String username;

    /** 数据源标识 (多租户环境下还原上下文) */
    private String dataSource;

    /** 是否跳过管理端菜单同步（站点生成的页面由「站点管理」维护，不进入菜单） */
    private Boolean skipMenuSync;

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

    public Boolean getIsTest() {
        return isTest;
    }

    public void setIsTest(Boolean isTest) {
        this.isTest = isTest;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getDataSource() {
        return dataSource;
    }

    public void setDataSource(String dataSource) {
        this.dataSource = dataSource;
    }

    public Boolean getSkipMenuSync() {
        return skipMenuSync;
    }

    public void setSkipMenuSync(Boolean skipMenuSync) {
        this.skipMenuSync = skipMenuSync;
    }
}
