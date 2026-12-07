package com.huidiandian.ai.domain.vo;

/**
 * AI 静态转动态 Agent 转换请求参数 VO
 *
 * @author huidiandian
 */
public class AgentConvertReqVo {

    /** 页面模板 ID (对应 sys_lc_page_source) */
    private String templateId;

    /** 主业务表模型 ID (可选) */
    private String modelId;

    /** 页面分类/应用 ID (可选) */
    private String pageCategory;

    /** 是否允许 api_native_* 逃生舱，缺省/null 视为 false */
    private Boolean allowNative;

    public String getTemplateId() {
        return templateId;
    }

    public void setTemplateId(String templateId) {
        this.templateId = templateId;
    }

    public String getModelId() {
        return modelId;
    }

    public void setModelId(String modelId) {
        this.modelId = modelId;
    }

    public String getPageCategory() {
        return pageCategory;
    }

    public void setPageCategory(String pageCategory) {
        this.pageCategory = pageCategory;
    }

    public Boolean getAllowNative() {
        return allowNative;
    }

    public void setAllowNative(Boolean allowNative) {
        this.allowNative = allowNative;
    }

    /**
     * 是否允许 native 逃生舱；null 或未显式 true 时返回 false。
     */
    public boolean isAllowNativeEnabled() {
        return Boolean.TRUE.equals(allowNative);
    }
}
