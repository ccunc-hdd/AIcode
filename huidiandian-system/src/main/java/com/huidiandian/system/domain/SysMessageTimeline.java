package com.huidiandian.system.domain;

import java.util.Date;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.huidiandian.common.core.domain.BaseEntity;

/**
 * 消息轨迹表 sys_message_timeline
 *
 * @author huidiandian
 */
public class SysMessageTimeline extends BaseEntity {
    private static final long serialVersionUID = 1L;

    /** 轨迹ID */
    private Long id;

    /** 消息ID */
    private Long messageId;

    /** 操作人ID */
    private Long operatorId;

    /** 操作人姓名 */
    private String operatorName;

    /** 操作类型（send发送/markRead标记已读/star星标/delete删除/restore恢复） */
    private String action;

    /** 操作描述 */
    private String actionDesc;

    /** 操作时间 */
    private Date createTime;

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

    public Long getOperatorId() {
        return operatorId;
    }

    public void setOperatorId(Long operatorId) {
        this.operatorId = operatorId;
    }

    public String getOperatorName() {
        return operatorName;
    }

    public void setOperatorName(String operatorName) {
        this.operatorName = operatorName;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getActionDesc() {
        return actionDesc;
    }

    public void setActionDesc(String actionDesc) {
        this.actionDesc = actionDesc;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("messageId", getMessageId())
            .append("operatorId", getOperatorId())
            .append("operatorName", getOperatorName())
            .append("action", getAction())
            .append("actionDesc", getActionDesc())
            .toString();
    }
}