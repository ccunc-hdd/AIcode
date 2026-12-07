package com.huidiandian.lowcode.domain;

import java.util.Date;

/**
 * AI 数据服务草稿暂存对象 sys_lc_data_service_draft
 */
public class SysLcDataServiceDraft {

    private Long id;

    /** AI 会话 ID */
    private String sessionId;

    /** 页面 ID */
    private Long pageId;

    /** 变更批次 ID */
    private String batchId;

    /** 同 session+page+serviceCode 版本号 */
    private Integer versionNo;

    /** 服务码 */
    private String serviceCode;

    /** add | modify */
    private String action;

    /** 草稿 SQL */
    private String draftSql;

    /** 原始 SQL（modify 时） */
    private String originSql;

    /** 正式表当时快照 JSON（新增为空） */
    private String baseJson;

    /** 完整服务配置快照 JSON */
    private String draftJson;

    /** pending | accepted | rejected */
    private String status;

    private String createBy;

    /** 草稿所有者用户 ID（资源级鉴权防御条件） */
    private Long ownerUserId;

    private Date createTime;

    private Date updateTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public Long getPageId() {
        return pageId;
    }

    public void setPageId(Long pageId) {
        this.pageId = pageId;
    }

    public String getBatchId() {
        return batchId;
    }

    public void setBatchId(String batchId) {
        this.batchId = batchId;
    }

    public Integer getVersionNo() {
        return versionNo;
    }

    public void setVersionNo(Integer versionNo) {
        this.versionNo = versionNo;
    }

    public String getServiceCode() {
        return serviceCode;
    }

    public void setServiceCode(String serviceCode) {
        this.serviceCode = serviceCode;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getDraftSql() {
        return draftSql;
    }

    public void setDraftSql(String draftSql) {
        this.draftSql = draftSql;
    }

    public String getOriginSql() {
        return originSql;
    }

    public void setOriginSql(String originSql) {
        this.originSql = originSql;
    }

    public String getBaseJson() {
        return baseJson;
    }

    public void setBaseJson(String baseJson) {
        this.baseJson = baseJson;
    }

    public String getDraftJson() {
        return draftJson;
    }

    public void setDraftJson(String draftJson) {
        this.draftJson = draftJson;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getCreateBy() {
        return createBy;
    }

    public void setCreateBy(String createBy) {
        this.createBy = createBy;
    }

    public Long getOwnerUserId() {
        return ownerUserId;
    }

    public void setOwnerUserId(Long ownerUserId) {
        this.ownerUserId = ownerUserId;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public Date getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
    }
}
