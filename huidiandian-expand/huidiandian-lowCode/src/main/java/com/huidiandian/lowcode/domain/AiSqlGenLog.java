package com.huidiandian.lowcode.domain;

import java.util.Date;

/**
 * AI 数据服务 SQL 生成日志对象 ai_sql_gen_log
 */
public class AiSqlGenLog {

    /** 审核状态：待审（默认，不入选 Golden） */
    public static final String REVIEW_PENDING = "pending";

    /** 审核状态：已采纳（可入选 Golden） */
    public static final String REVIEW_ACCEPTED = "accepted";

    /** 审核状态：已拒绝 */
    public static final String REVIEW_REJECTED = "rejected";

    private Long id;

    /** 页面模板 ID */
    private Long templateId;

    /** 数据服务 code */
    private String serviceCode;

    /** 主业务表名 */
    private String tableName;

    /**
     * 错误分类：column_not_exist / table_not_exist / syntax / timeout / none / unknown
     */
    private String errorType;

    /** 当次 SQL（失败为失败稿，成功为定稿） */
    private String sqlText;

    /** validateSql 错误信息，成功可空 */
    private String errorMsg;

    /** autoFix 后的 SQL（如有） */
    private String fixedSql;

    /** 重试次数 */
    private Integer retryCount;

    /** 1 通过 0 放弃 */
    private Integer finalPass;

    /**
     * 审核状态：pending / accepted / rejected；写入默认 pending，绝不自动入选 Golden
     */
    private String reviewStatus;

    /** 审核人 */
    private String reviewBy;

    /** 审核时间 */
    private Date reviewTime;

    /** 数据库方言，如 mysql */
    private String dbDialect;

    /**
     * Schema 指纹：W1 已确认/实际注入的表字段白名单规范化排序后哈希；空则不可入选
     */
    private String schemaFingerprint;

    private Date createTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getTemplateId() {
        return templateId;
    }

    public void setTemplateId(Long templateId) {
        this.templateId = templateId;
    }

    public String getServiceCode() {
        return serviceCode;
    }

    public void setServiceCode(String serviceCode) {
        this.serviceCode = serviceCode;
    }

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    public String getErrorType() {
        return errorType;
    }

    public void setErrorType(String errorType) {
        this.errorType = errorType;
    }

    public String getSqlText() {
        return sqlText;
    }

    public void setSqlText(String sqlText) {
        this.sqlText = sqlText;
    }

    public String getErrorMsg() {
        return errorMsg;
    }

    public void setErrorMsg(String errorMsg) {
        this.errorMsg = errorMsg;
    }

    public String getFixedSql() {
        return fixedSql;
    }

    public void setFixedSql(String fixedSql) {
        this.fixedSql = fixedSql;
    }

    public Integer getRetryCount() {
        return retryCount;
    }

    public void setRetryCount(Integer retryCount) {
        this.retryCount = retryCount;
    }

    public Integer getFinalPass() {
        return finalPass;
    }

    public void setFinalPass(Integer finalPass) {
        this.finalPass = finalPass;
    }

    public String getReviewStatus() {
        return reviewStatus;
    }

    public void setReviewStatus(String reviewStatus) {
        this.reviewStatus = reviewStatus;
    }

    public String getReviewBy() {
        return reviewBy;
    }

    public void setReviewBy(String reviewBy) {
        this.reviewBy = reviewBy;
    }

    public Date getReviewTime() {
        return reviewTime;
    }

    public void setReviewTime(Date reviewTime) {
        this.reviewTime = reviewTime;
    }

    public String getDbDialect() {
        return dbDialect;
    }

    public void setDbDialect(String dbDialect) {
        this.dbDialect = dbDialect;
    }

    public String getSchemaFingerprint() {
        return schemaFingerprint;
    }

    public void setSchemaFingerprint(String schemaFingerprint) {
        this.schemaFingerprint = schemaFingerprint;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }
}
