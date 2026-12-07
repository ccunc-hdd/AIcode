package com.huidiandian.teach.domain;

import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 试卷实体类 lc_sj
 *
 * @author huidiandian
 */
public class SjPaper implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    private Long id;

    /**
     * 创建者id
     */
    private Long userId;

    /**
     * 创建者所在部门id
     */
    private Long deptId;

    /**
     * 创建者所在单位id
     */
    private Long unitId;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 修改时间
     */
    private Date updateTime;

    /**
     * 数据审核状态
     */
    private String auditStatus;

    /**
     * 逻辑删除标识
     */
    private String delFlag;

    /**
     * 名称
     */
    private String name;

    /**
     * 试卷库
     */
    private String paperBank;

    /**
     * 试卷时长(分钟)
     */
    private Integer duration;

    /**
     * 试题总分
     */
    private BigDecimal totalScore;

    /**
     * 试题数量
     */
    private Integer questionCount;

    /**
     * 上架状态
     */
    private String shelfStatus;

    /**
     * 免审标记
     */
    private String needAudit;

    /**
     * 上架时间
     */
    private Date releaseDate;

    /**
     * 下架时间
     */
    private Date removalTime;

    /**
     * 试卷说明
     */
    private String description;

    /**
     * 大题信息（大题结构JSON：[{"stageName":"单选题","score":2,"questionIds":[1001,1002]}...]）
     */
    private String bigQuestions;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getDeptId() {
        return deptId;
    }

    public void setDeptId(Long deptId) {
        this.deptId = deptId;
    }

    public Long getUnitId() {
        return unitId;
    }

    public void setUnitId(Long unitId) {
        this.unitId = unitId;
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

    public String getAuditStatus() {
        return auditStatus;
    }

    public void setAuditStatus(String auditStatus) {
        this.auditStatus = auditStatus;
    }

    public String getDelFlag() {
        return delFlag;
    }

    public void setDelFlag(String delFlag) {
        this.delFlag = delFlag;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPaperBank() {
        return paperBank;
    }

    public void setPaperBank(String paperBank) {
        this.paperBank = paperBank;
    }

    public Integer getDuration() {
        return duration;
    }

    public void setDuration(Integer duration) {
        this.duration = duration;
    }

    public BigDecimal getTotalScore() {
        return totalScore;
    }

    public void setTotalScore(BigDecimal totalScore) {
        this.totalScore = totalScore;
    }

    public Integer getQuestionCount() {
        return questionCount;
    }

    public void setQuestionCount(Integer questionCount) {
        this.questionCount = questionCount;
    }

    public String getShelfStatus() {
        return shelfStatus;
    }

    public void setShelfStatus(String shelfStatus) {
        this.shelfStatus = shelfStatus;
    }

    public String getNeedAudit() {
        return needAudit;
    }

    public void setNeedAudit(String needAudit) {
        this.needAudit = needAudit;
    }

    public Date getReleaseDate() {
        return releaseDate;
    }

    public void setReleaseDate(Date releaseDate) {
        this.releaseDate = releaseDate;
    }

    public Date getRemovalTime() {
        return removalTime;
    }

    public void setRemovalTime(Date removalTime) {
        this.removalTime = removalTime;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getBigQuestions() {
        return bigQuestions;
    }

    public void setBigQuestions(String bigQuestions) {
        this.bigQuestions = bigQuestions;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
                .append("id", getId())
                .append("name", getName())
                .append("paperBank", getPaperBank())
                .append("duration", getDuration())
                .append("totalScore", getTotalScore())
                .append("questionCount", getQuestionCount())
                .append("shelfStatus", getShelfStatus())
                .append("delFlag", getDelFlag())
                .toString();
    }
}
