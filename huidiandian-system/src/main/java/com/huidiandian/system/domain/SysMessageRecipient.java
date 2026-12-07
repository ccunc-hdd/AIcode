package com.huidiandian.system.domain;

import java.util.Date;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.huidiandian.common.core.domain.BaseEntity;

/**
 * 消息收件人表 sys_message_recipient
 *
 * @author huidiandian
 */
public class SysMessageRecipient extends BaseEntity {
    private static final long serialVersionUID = 1L;

    /** 收件人记录ID */
    private Long id;

    /** 消息ID */
    private Long messageId;

    /** 收件人ID */
    private Long recipientId;

    /** 收件人姓名 */
    private String recipientName;

    /** 收件人部门 */
    private String recipientDept;

    /** 收件人类型（user用户/role角色/department部门） */
    private String recipientType;

    /** 是否已读（0否 1是） */
    private String isRead;

    /** 阅读时间 */
    private Date readTime;

    /** 是否星标（0否 1是） */
    private String isStarred;

    /** 状态（delivered已送达/read已阅读/failed失败） */
    private String status;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getMessageId() {
        return messageId;
    }

    public void setMessageId(Long messageId) {
        this.messageId = messageId;
    }

    public Long getRecipientId() {
        return recipientId;
    }

    public void setRecipientId(Long recipientId) {
        this.recipientId = recipientId;
    }

    public String getRecipientName() {
        return recipientName;
    }

    public void setRecipientName(String recipientName) {
        this.recipientName = recipientName;
    }

    public String getRecipientDept() {
        return recipientDept;
    }

    public void setRecipientDept(String recipientDept) {
        this.recipientDept = recipientDept;
    }

    public String getRecipientType() {
        return recipientType;
    }

    public void setRecipientType(String recipientType) {
        this.recipientType = recipientType;
    }

    public String getIsRead() {
        return isRead;
    }

    public void setIsRead(String isRead) {
        this.isRead = isRead;
    }

    public Date getReadTime() {
        return readTime;
    }

    public void setReadTime(Date readTime) {
        this.readTime = readTime;
    }

    public String getIsStarred() {
        return isStarred;
    }

    public void setIsStarred(String isStarred) {
        this.isStarred = isStarred;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("messageId", getMessageId())
            .append("recipientId", getRecipientId())
            .append("recipientName", getRecipientName())
            .append("status", getStatus())
            .toString();
    }
}