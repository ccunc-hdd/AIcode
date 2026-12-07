package com.huidiandian.teach.domain;

import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 试题实体类 lc_wjst
 *
 * @author huidiandian
 */
public class WjstQuestion implements Serializable {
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
     * 名称（题干）
     */
    private String name;

    /**
     * 题型（单选题/多选题/填空题/判断题/简答题/组合题）
     */
    private String questionType;

    /**
     * 分数
     */
    private BigDecimal score;

    /**
     * 备注
     */
    private String remark;

    /**
     * 题库
     */
    private String bank;

    /**
     * 难度
     */
    private String difficulty;

    /**
     * 是否必答
     */
    private String isRequired;

    /**
     * 可答题次数
     */
    private Integer answerTimes;

    /**
     * 选项内容
     */
    private String optionsJson;

    /**
     * 答案（选择题为选项标号串如 A,C；填空/简答为文本答案）
     */
    private String answerJson;

    /**
     * 填空题支内容
     */
    private String blankJson;

    /**
     * 简答题答案配置
     */
    private String answerConfig;

    /**
     * 表格配置
     */
    private String tableConfig;

    /**
     * 校验规则
     */
    private String validateRule;

    /**
     * 显示类型
     */
    private String displayType;

    /**
     * 多选限制数量
     */
    private Integer multiLimit;

    /**
     * 提示信息
     */
    private String hint;

    /**
     * 附件
     */
    private String annex;

    /**
     * 富文本
     */
    private String richContent;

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

    public String getQuestionType() {
        return questionType;
    }

    public void setQuestionType(String questionType) {
        this.questionType = questionType;
    }

    public BigDecimal getScore() {
        return score;
    }

    public void setScore(BigDecimal score) {
        this.score = score;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public String getBank() {
        return bank;
    }

    public void setBank(String bank) {
        this.bank = bank;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(String difficulty) {
        this.difficulty = difficulty;
    }

    public String getIsRequired() {
        return isRequired;
    }

    public void setIsRequired(String isRequired) {
        this.isRequired = isRequired;
    }

    public Integer getAnswerTimes() {
        return answerTimes;
    }

    public void setAnswerTimes(Integer answerTimes) {
        this.answerTimes = answerTimes;
    }

    public String getOptionsJson() {
        return optionsJson;
    }

    public void setOptionsJson(String optionsJson) {
        this.optionsJson = optionsJson;
    }

    public String getAnswerJson() {
        return answerJson;
    }

    public void setAnswerJson(String answerJson) {
        this.answerJson = answerJson;
    }

    public String getBlankJson() {
        return blankJson;
    }

    public void setBlankJson(String blankJson) {
        this.blankJson = blankJson;
    }

    public String getAnswerConfig() {
        return answerConfig;
    }

    public void setAnswerConfig(String answerConfig) {
        this.answerConfig = answerConfig;
    }

    public String getTableConfig() {
        return tableConfig;
    }

    public void setTableConfig(String tableConfig) {
        this.tableConfig = tableConfig;
    }

    public String getValidateRule() {
        return validateRule;
    }

    public void setValidateRule(String validateRule) {
        this.validateRule = validateRule;
    }

    public String getDisplayType() {
        return displayType;
    }

    public void setDisplayType(String displayType) {
        this.displayType = displayType;
    }

    public Integer getMultiLimit() {
        return multiLimit;
    }

    public void setMultiLimit(Integer multiLimit) {
        this.multiLimit = multiLimit;
    }

    public String getHint() {
        return hint;
    }

    public void setHint(String hint) {
        this.hint = hint;
    }

    public String getAnnex() {
        return annex;
    }

    public void setAnnex(String annex) {
        this.annex = annex;
    }

    public String getRichContent() {
        return richContent;
    }

    public void setRichContent(String richContent) {
        this.richContent = richContent;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
                .append("id", getId())
                .append("name", getName())
                .append("questionType", getQuestionType())
                .append("score", getScore())
                .append("difficulty", getDifficulty())
                .append("delFlag", getDelFlag())
                .toString();
    }
}
