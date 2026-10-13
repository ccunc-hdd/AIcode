package com.huidiandian.teach.domain.vo;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 交卷请求VO
 *
 * @author huidiandian
 */
public class PaperAnswerVO implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * 试卷ID
     */
    private Long paperId;

    /**
     * 考场ID（可空，用于回写考试记录与读取及格线）
     */
    private Long examRoomId;

    /**
     * 考生姓名（匿名考试必填，登录时缺省取当前用户）
     */
    private String examineeName;

    /**
     * 考生部门
     */
    private String examineeDept;

    /**
     * 课程编号
     */
    private String courseNo;

    /**
     * 培训班编号
     */
    private String projectNo;

    /**
     * 开始作答时间
     */
    private Date startTime;

    /**
     * 作答列表
     */
    private List<Item> items = new ArrayList<>();

    /**
     * 单题作答
     */
    public static class Item implements Serializable {
        private static final long serialVersionUID = 1L;

        /**
         * 试题ID
         */
        private Long questionId;

        /**
         * 作答内容（选择题为选项标号串如 A,C；填空/简答为文本）
         */
        private String answer;

        public Long getQuestionId() {
            return questionId;
        }

        public void setQuestionId(Long questionId) {
            this.questionId = questionId;
        }

        public String getAnswer() {
            return answer;
        }

        public void setAnswer(String answer) {
            this.answer = answer;
        }
    }

    public Long getPaperId() {
        return paperId;
    }

    public void setPaperId(Long paperId) {
        this.paperId = paperId;
    }

    public Long getExamRoomId() {
        return examRoomId;
    }

    public void setExamRoomId(Long examRoomId) {
        this.examRoomId = examRoomId;
    }

    public String getExamineeName() {
        return examineeName;
    }

    public void setExamineeName(String examineeName) {
        this.examineeName = examineeName;
    }

    public String getExamineeDept() {
        return examineeDept;
    }

    public void setExamineeDept(String examineeDept) {
        this.examineeDept = examineeDept;
    }

    public String getCourseNo() {
        return courseNo;
    }

    public void setCourseNo(String courseNo) {
        this.courseNo = courseNo;
    }

    public String getProjectNo() {
        return projectNo;
    }

    public void setProjectNo(String projectNo) {
        this.projectNo = projectNo;
    }

    public Date getStartTime() {
        return startTime;
    }

    public void setStartTime(Date startTime) {
        this.startTime = startTime;
    }

    public List<Item> getItems() {
        return items;
    }

    public void setItems(List<Item> items) {
        this.items = items;
    }
}
