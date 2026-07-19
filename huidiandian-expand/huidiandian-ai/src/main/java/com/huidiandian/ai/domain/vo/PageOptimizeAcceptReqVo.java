package com.huidiandian.ai.domain.vo;

/**
 * 页面优化 Accept/Reject 请求 VO
 */
public class PageOptimizeAcceptReqVo {

    /** AI 会话 ID */
    private String sessionId;

    /** 页面模板 ID */
    private String templateId;

    /** 候选 Vue 源码（Accept 时必填，与数据服务草稿在同一事务落库） */
    private String vueSource;

    /** 变更批次 ID（Reject/Accept 常规必填；仅处理该批次 pending） */
    private String batchId;

    /**
     * 为 true 时 Reject 将 session+page 下全部 pending 标为 rejected（结束会话/整单回滚）。
     * 与缺 batchId 的批量误操作区分：必须显式声明。
     */
    private Boolean rejectAllPending;

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getTemplateId() {
        return templateId;
    }

    public void setTemplateId(String templateId) {
        this.templateId = templateId;
    }

    public String getVueSource() {
        return vueSource;
    }

    public void setVueSource(String vueSource) {
        this.vueSource = vueSource;
    }

    public String getBatchId() {
        return batchId;
    }

    public void setBatchId(String batchId) {
        this.batchId = batchId;
    }

    public Boolean getRejectAllPending() {
        return rejectAllPending;
    }

    public void setRejectAllPending(Boolean rejectAllPending) {
        this.rejectAllPending = rejectAllPending;
    }
}
