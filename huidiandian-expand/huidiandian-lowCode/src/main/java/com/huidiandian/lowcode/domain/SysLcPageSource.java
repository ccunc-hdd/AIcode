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
    private Long pageCategory;
    private String pageDescription;
    /** 需求理解拆分（按区块整理后的结构化理解，供一键编写/静态转动态优先使用） */
    private String requirementUnderstanding;
    /** 自动演示需求扩展 */
    private String autoDemoRequirement;
    /** 自动演示代码开发（Vue 源码） */
    private String autoDemoVueSource;
    private Long pageFunctionType;
    private String pageType;

    /** 功能范围（瞬态查询条件：admin-管理端 / visitor-游客端 / user-用户端），按 pageCode 前缀过滤，非物理列 */
    private String pageScope;

    /** 乐观锁版本，写回 vue_source 时 CAS +1 */
    private Integer version;

    /** 静态转动态 binding 契约 JSON */
    private String bindingJson;

    /** 是否为子应用定制页面（1-是：套件升级时跳过覆盖；0-否），由专用接口维护，保存源码不覆盖 */
    private String isCustomized;

    public String getIsCustomized() {
        return isCustomized;
    }

    public void setIsCustomized(String isCustomized) {
        this.isCustomized = isCustomized;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }

    public String getBindingJson() {
        return bindingJson;
    }

    public void setBindingJson(String bindingJson) {
        this.bindingJson = bindingJson;
    }

    public String getPageType() {
        return pageType;
    }

    public void setPageType(String pageType) {
        this.pageType = pageType;
    }

    public String getPageScope() {
        return pageScope;
    }

    public void setPageScope(String pageScope) {
        this.pageScope = pageScope;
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

    public String getRequirementUnderstanding() {
        return requirementUnderstanding;
    }

    public void setRequirementUnderstanding(String requirementUnderstanding) {
        this.requirementUnderstanding = requirementUnderstanding;
    }

    public String getAutoDemoRequirement() {
        return autoDemoRequirement;
    }

    public void setAutoDemoRequirement(String autoDemoRequirement) {
        this.autoDemoRequirement = autoDemoRequirement;
    }

    public String getAutoDemoVueSource() {
        return autoDemoVueSource;
    }

    public void setAutoDemoVueSource(String autoDemoVueSource) {
        this.autoDemoVueSource = autoDemoVueSource;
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

    /** 模型模块中文名 */
    private String modelModuleName;

    public void setModelModuleName(String modelModuleName) {
        this.modelModuleName = modelModuleName;
    }

    public String getModelModuleName() {
        return modelModuleName;
    }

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

    public Long getPageCategory() {
        return pageCategory;
    }

    public void setPageCategory(Long pageCategory) {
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
                ", requirementUnderstanding='" + requirementUnderstanding + '\'' +
                ", pageFunctionType=" + pageFunctionType +
                ", pageType='" + pageType + '\'' +
                '}';
    }
}
