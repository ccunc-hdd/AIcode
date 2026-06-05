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
}
