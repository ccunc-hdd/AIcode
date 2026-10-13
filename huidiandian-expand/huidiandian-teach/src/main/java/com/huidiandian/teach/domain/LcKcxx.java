package com.huidiandian.teach.domain;

import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huidiandian.common.core.domain.BaseEntity;

/**
 * 课程信息对象 lc_kcxx
 *
 * @author huidiandian
 */
public class LcKcxx extends BaseEntity {
    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 课程名称 */
    private String title;

    /** 学习要求 */
    private String summary;

    /** 培训分类（字典节点ID） */
    private Long categoryId;

    /** 课程封面 */
    private String attachment;

    /** 创建者id */
    private Long userId;

    /** 创建者所在部门id */
    private Long deptId;

    /** 创建者所在单位id */
    private Long unitId;

    /** 数据审核状态 */
    private String auditStatus;

    /** 逻辑删除标识（0存在 2删除） */
    private String delFlag;

    /** 课程名称 */
    private String kcName;

    /** 课程编号 */
    private String kcCode;

    /** 培训分类（字典节点ID，兼容字段） */
    private String kcTrainType;

    /** 适用岗位（多选字典节点ID，逗号分隔） */
    private String kcPosition;

    /** 学时 */
    private String kcHours;

    /** 学习要求 */
    private String kcStudyReq;

    /** 课程简介 */
    private String kcIntro;

    /** 可见范围（字典节点ID） */
    private String kcVisibility;

    /** 审核状态（字典节点ID） */
    private String kcAuditState;

    /** 课程封面 */
    private String kcCover;

    /** 授课讲师（关联用户，走 sys_lc_data_relation） */
    private String kcTeacher;

    /** 结业证书（关联 lc_zssj，走 sys_lc_data_relation） */
    private String certificateTemplateId;

    /** 课程考试（关联 lc_kcgl，走 sys_lc_data_relation） */
    private String examRoomId;

    /** 课程分配（关联 lc_kcfppc，走 sys_lc_data_relation） */
    private String batchId;

    public void setId(Long id) {
        this.id = id;
    }

    public Long getId() {
        return id;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getSummary() {
        return summary;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setAttachment(String attachment) {
        this.attachment = attachment;
    }

    public String getAttachment() {
        return attachment;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setDeptId(Long deptId) {
        this.deptId = deptId;
    }

    public Long getDeptId() {
        return deptId;
    }

    public void setUnitId(Long unitId) {
        this.unitId = unitId;
    }

    public Long getUnitId() {
        return unitId;
    }

    public void setAuditStatus(String auditStatus) {
        this.auditStatus = auditStatus;
    }

    public String getAuditStatus() {
        return auditStatus;
    }

    public void setDelFlag(String delFlag) {
        this.delFlag = delFlag;
    }

    public String getDelFlag() {
        return delFlag;
    }

    public void setKcName(String kcName) {
        this.kcName = kcName;
    }

    public String getKcName() {
        return kcName;
    }

    public void setKcCode(String kcCode) {
        this.kcCode = kcCode;
    }

    public String getKcCode() {
        return kcCode;
    }

    public void setKcTrainType(String kcTrainType) {
        this.kcTrainType = kcTrainType;
    }

    public String getKcTrainType() {
        return kcTrainType;
    }

    public void setKcPosition(String kcPosition) {
        this.kcPosition = kcPosition;
    }

    public String getKcPosition() {
        return kcPosition;
    }

    public void setKcHours(String kcHours) {
        this.kcHours = kcHours;
    }

    public String getKcHours() {
        return kcHours;
    }

    public void setKcStudyReq(String kcStudyReq) {
        this.kcStudyReq = kcStudyReq;
    }

    public String getKcStudyReq() {
        return kcStudyReq;
    }

    public void setKcIntro(String kcIntro) {
        this.kcIntro = kcIntro;
    }

    public String getKcIntro() {
        return kcIntro;
    }

    public void setKcVisibility(String kcVisibility) {
        this.kcVisibility = kcVisibility;
    }

    public String getKcVisibility() {
        return kcVisibility;
    }

    public void setKcAuditState(String kcAuditState) {
        this.kcAuditState = kcAuditState;
    }

    public String getKcAuditState() {
        return kcAuditState;
    }

    public void setKcCover(String kcCover) {
        this.kcCover = kcCover;
    }

    public String getKcCover() {
        return kcCover;
    }

    public void setKcTeacher(String kcTeacher) {
        this.kcTeacher = kcTeacher;
    }

    public String getKcTeacher() {
        return kcTeacher;
    }

    public void setCertificateTemplateId(String certificateTemplateId) {
        this.certificateTemplateId = certificateTemplateId;
    }

    public String getCertificateTemplateId() {
        return certificateTemplateId;
    }

    public void setExamRoomId(String examRoomId) {
        this.examRoomId = examRoomId;
    }

    public String getExamRoomId() {
        return examRoomId;
    }

    public void setBatchId(String batchId) {
        this.batchId = batchId;
    }

    public String getBatchId() {
        return batchId;
    }
}
