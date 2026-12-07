package com.huidiandian.teach.domain.vo;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 交卷判分结果VO
 *
 * @author huidiandian
 */
public class ExamResultVO implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * 考试记录ID
     */
    private Long recordId;

    /**
     * 得分
     */
    private BigDecimal score;

    /**
     * 试卷总分
     */
    private BigDecimal totalScore;

    /**
     * 及格线
     */
    private BigDecimal passScore;

    /**
     * 是否及格
     */
    private String isPass;

    /**
     * 考试状态
     */
    private String examStatus;

    /**
     * 逐题批改结果
     */
    private List<Item> items = new ArrayList<>();

    /**
     * 单题批改结果
     */
    public static class Item implements Serializable {
        private static final long serialVersionUID = 1L;

        /**
         * 试题ID
         */
        private Long questionId;

        /**
         * 判分结果：正确/错误/待批阅
         */
        private String result;

        /**
         * 本题得分
         */
        private BigDecimal score;

        /**
         * 标准答案
         */
        private String rightAnswer;

        public Long getQuestionId() {
            return questionId;
        }

        public void setQuestionId(Long questionId) {
            this.questionId = questionId;
        }

        public String getResult() {
            return result;
        }

        public void setResult(String result) {
            this.result = result;
        }

        public BigDecimal getScore() {
            return score;
        }

        public void setScore(BigDecimal score) {
            this.score = score;
        }

        public String getRightAnswer() {
            return rightAnswer;
        }

        public void setRightAnswer(String rightAnswer) {
            this.rightAnswer = rightAnswer;
        }
    }

    public Long getRecordId() {
        return recordId;
    }

    public void setRecordId(Long recordId) {
        this.recordId = recordId;
    }

    public BigDecimal getScore() {
        return score;
    }

    public void setScore(BigDecimal score) {
        this.score = score;
    }

    public BigDecimal getTotalScore() {
        return totalScore;
    }

    public void setTotalScore(BigDecimal totalScore) {
        this.totalScore = totalScore;
    }

    public BigDecimal getPassScore() {
        return passScore;
    }

    public void setPassScore(BigDecimal passScore) {
        this.passScore = passScore;
    }

    public String getIsPass() {
        return isPass;
    }

    public void setIsPass(String isPass) {
        this.isPass = isPass;
    }

    public String getExamStatus() {
        return examStatus;
    }

    public void setExamStatus(String examStatus) {
        this.examStatus = examStatus;
    }

    public List<Item> getItems() {
        return items;
    }

    public void setItems(List<Item> items) {
        this.items = items;
    }
}
