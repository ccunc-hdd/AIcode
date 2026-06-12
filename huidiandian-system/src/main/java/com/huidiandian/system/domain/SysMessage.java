package com.huidiandian.system.domain;

import java.util.Date;
import java.util.List;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.huidiandian.common.core.domain.BaseEntity;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * 消息发送表 sys_message
 *
 * @author huidiandian
 */
public class SysMessage extends BaseEntity {
    private static final long serialVersionUID = 1L;

    /** 消息ID */
    private Long id;

    /** 消息类型（system通知/work工作消息/personal个人消息） */
    private String messageType;

    /** 消息主题 */
    private String subject;

    /** 消息内容 */
    private String content;

    /** 消息摘要 */
    private String summary;

    /** 优先级（normal普通/important重要/urgent紧急） */
    private String priority;

    /** 发件人ID */
    private Long senderId;

    /** 发件人姓名 */
    private String senderName;

    /** 发件人部门 */
    private String senderDept;

    /** 所在文件夹（inbox收件箱/sent已发送/drafts草稿箱/trash垃圾箱） */
    private String folder;

    /** 是否星标（0否 1是） */
    @JsonProperty("isStarred")
    private boolean isStarred;

    /** 是否已读（0否 1是） */
    @JsonProperty("isRead")
    private boolean isRead;

    /** 阅读时间 */
    private Date readTime;

    /** 是否需要回复（0否 1是） */
    private String needReply;

    /** 是否有附件（0否 1是） */
    private String hasAttachment;

    /** 发送状态（draft草稿/sent已发送/delivered已送达/read已阅读/failed发送失败） */
    private String status;

    /** 删除人ID */
    private Long deleterId;

    /** 删除人姓名 */
    private String deleterName;

    /** 删除时间 */
    private Date deleteTime;

    /** 过期日期 */
    private Date expireDate;

    /** 定时发送时间（为空表示立即发送） */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date scheduledSendTime;

    /** 原始文件夹（移入垃圾箱前所在文件夹，用于恢复时还原） */
    private String originalFolder;

    /** 业务类型（如workflow表示工作流消息） */
    private String bizType;

    /** 业务数据JSON（存储工作流上下文等） */
    private String bizData;

    // 额外字段（用于前端展示）
    private String priorityText;
    private String typeText;
    private boolean checked;
    private boolean hasAttachmentBool;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getMessageType() {
        return messageType;
    }

    public void setMessageType(String messageType) {
        this.messageType = messageType;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public Long getSenderId() {
        return senderId;
    }

    public void setSenderId(Long senderId) {
        this.senderId = senderId;
    }

    public String getSenderName() {
        return senderName;
    }

    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    public String getSenderDept() {
        return senderDept;
    }

    public void setSenderDept(String senderDept) {
        this.senderDept = senderDept;
    }

    public String getFolder() {
        return folder;
    }

    public void setFolder(String folder) {
        this.folder = folder;
    }

    public boolean getIsStarred() {
        return isStarred;
    }

    public void setIsStarred(boolean isStarred) {
        this.isStarred = isStarred;
    }

    public boolean getIsRead() {
        return isRead;
    }

    public void setIsRead(boolean isRead) {
        this.isRead = isRead;
    }

    public Date getReadTime() {
        return readTime;
    }

    public void setReadTime(Date readTime) {
        this.readTime = readTime;
    }

    public String getNeedReply() {
        return needReply;
    }

    public void setNeedReply(String needReply) {
        this.needReply = needReply;
    }

    public String getHasAttachment() {
        return hasAttachment;
    }

    public void setHasAttachment(String hasAttachment) {
        this.hasAttachment = hasAttachment;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Long getDeleterId() {
        return deleterId;
    }

    public void setDeleterId(Long deleterId) {
        this.deleterId = deleterId;
    }

    public String getDeleterName() {
        return deleterName;
    }

    public void setDeleterName(String deleterName) {
        this.deleterName = deleterName;
    }

    public Date getDeleteTime() {
        return deleteTime;
    }

    public void setDeleteTime(Date deleteTime) {
        this.deleteTime = deleteTime;
    }

    public Date getExpireDate() {
        return expireDate;
    }

    public void setExpireDate(Date expireDate) {
        this.expireDate = expireDate;
    }

    public Date getScheduledSendTime() {
        return scheduledSendTime;
    }

    public void setScheduledSendTime(Date scheduledSendTime) {
        this.scheduledSendTime = scheduledSendTime;
    }

    public String getOriginalFolder() {
        return originalFolder;
    }

    public void setOriginalFolder(String originalFolder) {
        this.originalFolder = originalFolder;
    }

    public String getBizType() {
        return bizType;
    }

    public void setBizType(String bizType) {
        this.bizType = bizType;
    }

    public String getBizData() {
        return bizData;
    }

    public void setBizData(String bizData) {
        this.bizData = bizData;
    }

    public String getPriorityText() {
        return priorityText;
    }

    public void setPriorityText(String priorityText) {
        this.priorityText = priorityText;
    }

    public String getTypeText() {
        return typeText;
    }

    public void setTypeText(String typeText) {
        this.typeText = typeText;
    }

    public boolean isChecked() {
        return checked;
    }

    public void setChecked(boolean checked) {
        this.checked = checked;
    }

    public boolean isHasAttachmentBool() {
        return hasAttachmentBool;
    }

    public void setHasAttachmentBool(boolean hasAttachmentBool) {
        this.hasAttachmentBool = hasAttachmentBool;
    }

    /** 收件人列表（用于发送消息时传递收件人） */
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.ALWAYS)
    private List<SysMessageRecipient> recipients;

    public List<SysMessageRecipient> getRecipients() {
        return recipients;
    }

    public void setRecipients(List<SysMessageRecipient> recipients) {
        this.recipients = recipients;
    }

    /** 附件列表（用于发送消息时传递附件） */
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.ALWAYS)
    private List<SysMessageAttachment> attachments;

    public List<SysMessageAttachment> getAttachments() {
        return attachments;
    }

    public void setAttachments(List<SysMessageAttachment> attachments) {
        this.attachments = attachments;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("messageType", getMessageType())
            .append("subject", getSubject())
            .append("content", getContent())
            .append("summary", getSummary())
            .append("priority", getPriority())
            .append("senderId", getSenderId())
            .append("senderName", getSenderName())
            .append("senderDept", getSenderDept())
            .append("folder", getFolder())
            .append("isStarred", getIsStarred())
            .append("isRead", getIsRead())
            .append("status", getStatus())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .toString();
    }
}