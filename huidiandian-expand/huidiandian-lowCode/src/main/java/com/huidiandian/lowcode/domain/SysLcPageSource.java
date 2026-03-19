package com.huidiandian.lowcode.domain;

import com.huidiandian.common.core.domain.BaseEntity;

public class SysLcPageSource extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String pageCode;
    private String pageName;
    private String vueSource;
    private String status;
    private Long modelId;
    private String terminalType;
    private String pageCategory;
    private String pageDescription;
    private Long pageFunctionType;
    private String pageType;

    public String getPageType() {
        return pageType;
    }

    public void setPageType(String pageType) {
        this.pageType = pageType;
    }


    public Long getPageFunctionType() {
        return pageFunctionType;
    }

    public void setPageFunctionType(Long pageFunctionType) {
        this.pageFunctionType = pageFunctionType;
    }

    public String getPageDescription() {
        return pageDescription;
    }

    public void setPageDescription(String pageDescription) {
        this.pageDescription = pageDescription;
    }

    /** 分类名称 */
    private String categoryName;

    /** 页面功能类型名称 */
    private String pageFunctionTypeName;

    public String getPageFunctionTypeName() {
        return pageFunctionTypeName;
    }

    public void setPageFunctionTypeName(String pageFunctionTypeName) {
        this.pageFunctionTypeName = pageFunctionTypeName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public String getCategoryName() {
        return categoryName;
    }

    /** 模型表名 */
    private String modelTableName;

    public void setModelTableName(String modelTableName) {
        this.modelTableName = modelTableName;
    }

    public String getModelTableName() {
        return modelTableName;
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

    public String getPageName() {
        return pageName;
    }

    public void setPageName(String pageName) {
        this.pageName = pageName;
    }

    public String getVueSource() {
        return vueSource;
    }

    public void setVueSource(String vueSource) {
        this.vueSource = vueSource;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    @Override
    public String toString() {
        return "SysLcPageSource{" +
                "id=" + id +
                ", pageCode='" + pageCode + '\'' +
                ", pageName='" + pageName + '\'' +
                ", status='" + status + '\'' +
                ", modelId=" + modelId +
                ", terminalType='" + terminalType + '\'' +
                ", pageCategory='" + pageCategory + '\'' +
                ", pageDescription='" + pageDescription + '\'' +
                ", pageFunctionType=" + pageFunctionType +
                ", pageType='" + pageType + '\'' +
                '}';
    }
}
