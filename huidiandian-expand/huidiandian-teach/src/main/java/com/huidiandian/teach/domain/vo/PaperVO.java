package com.huidiandian.teach.domain.vo;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 试卷全景VO（考生做题用，不含答案）
 *
 * @author huidiandian
 */
public class PaperVO implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * 试卷ID
     */
    private Long id;

    /**
     * 试卷名称
     */
    private String name;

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
     * 试卷说明
     */
    private String description;

    /**
     * 大题列表
     */
    private List<Stage> stages = new ArrayList<>();

    /**
     * 大题VO
     */
    public static class Stage implements Serializable {
        private static final long serialVersionUID = 1L;

        /**
         * 大题ID（stageId 优先取 big_questions JSON，其次取 lc_sj_stage.id）
         */
        private Long stageId;

        /**
         * 大题名称
         */
        private String stageName;

        /**
         * 排序
         */
        private Integer sortOrder;

        /**
         * 每题分值
         */
        private BigDecimal score;

        /**
         * 说明
         */
        private String description;

        /**
         * 试题列表
         */
        private List<Question> questions = new ArrayList<>();

        public Long getStageId() {
            return stageId;
        }

        public void setStageId(Long stageId) {
            this.stageId = stageId;
        }

        public String getStageName() {
            return stageName;
        }

        public void setStageName(String stageName) {
            this.stageName = stageName;
        }

        public Integer getSortOrder() {
            return sortOrder;
        }

        public void setSortOrder(Integer sortOrder) {
            this.sortOrder = sortOrder;
        }

        public BigDecimal getScore() {
            return score;
        }

        public void setScore(BigDecimal score) {
            this.score = score;
        }

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }

        public List<Question> getQuestions() {
            return questions;
        }

        public void setQuestions(List<Question> questions) {
            this.questions = questions;
        }
    }

    /**
     * 试题VO（脱敏：不含答案与判分信息）
     */
    public static class Question implements Serializable {
        private static final long serialVersionUID = 1L;

        /**
         * 试题ID
         */
        private Long id;

        /**
         * 题干
         */
        private String name;

        /**
         * 题型
         */
        private String questionType;

        /**
         * 分数
         */
        private BigDecimal score;

        /**
         * 显示类型
         */
        private String displayType;

        /**
         * 提示信息
         */
        private String hint;

        /**
         * 是否必答
         */
        private String isRequired;

        /**
         * 多选限制数量
         */
        private Integer multiLimit;

        /**
         * 富文本
         */
        private String richContent;

        /**
         * 附件
         */
        private String annex;

        /**
         * 选项列表（脱敏：不含 isCorrect）
         */
        private List<Option> options = new ArrayList<>();

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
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

        public String getDisplayType() {
            return displayType;
        }

        public void setDisplayType(String displayType) {
            this.displayType = displayType;
        }

        public String getHint() {
            return hint;
        }

        public void setHint(String hint) {
            this.hint = hint;
        }

        public String getIsRequired() {
            return isRequired;
        }

        public void setIsRequired(String isRequired) {
            this.isRequired = isRequired;
        }

        public Integer getMultiLimit() {
            return multiLimit;
        }

        public void setMultiLimit(Integer multiLimit) {
            this.multiLimit = multiLimit;
        }

        public String getRichContent() {
            return richContent;
        }

        public void setRichContent(String richContent) {
            this.richContent = richContent;
        }

        public String getAnnex() {
            return annex;
        }

        public void setAnnex(String annex) {
            this.annex = annex;
        }

        public List<Option> getOptions() {
            return options;
        }

        public void setOptions(List<Option> options) {
            this.options = options;
        }
    }

    /**
     * 选项VO（脱敏：不含 isCorrect）
     */
    public static class Option implements Serializable {
        private static final long serialVersionUID = 1L;

        /**
         * 选项标号
         */
        private String optionLabel;

        /**
         * 选项内容
         */
        private String optionContent;

        /**
         * 排序
         */
        private Integer sortOrder;

        public String getOptionLabel() {
            return optionLabel;
        }

        public void setOptionLabel(String optionLabel) {
            this.optionLabel = optionLabel;
        }

        public String getOptionContent() {
            return optionContent;
        }

        public void setOptionContent(String optionContent) {
            this.optionContent = optionContent;
        }

        public Integer getSortOrder() {
            return sortOrder;
        }

        public void setSortOrder(Integer sortOrder) {
            this.sortOrder = sortOrder;
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<Stage> getStages() {
        return stages;
    }

    public void setStages(List<Stage> stages) {
        this.stages = stages;
    }
}
