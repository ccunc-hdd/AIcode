package com.huidiandian.lowcode.domain;

import java.io.Serializable;

/**
 * 低代码页面前端配置映射对象 (DTO)
 * 遵循阿里开发规范，不使用 Map 传输复杂数据模型
 */
public class SysLcPageConfig implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * 页面名称
     */
    private String pageName;

    /**
     * 页面配置项
     */
    private String schema;

    public SysLcPageConfig() {
    }

    public SysLcPageConfig(String pageName, String schema) {
        this.pageName = pageName;
        this.schema = schema;
    }

    public String getPageName() {
        return pageName;
    }

    public void setPageName(String pageName) {
        this.pageName = pageName;
    }

    public String getSchema() {
        return schema;
    }

    public void setSchema(String schema) {
        this.schema = schema;
    }
}
