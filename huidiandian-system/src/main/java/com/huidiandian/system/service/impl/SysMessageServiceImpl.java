package com.huidiandian.system.service.impl;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.huidiandian.common.core.domain.entity.SysUser;
import com.huidiandian.system.domain.SysMessageAttachment;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.system.domain.SysMessage;
import com.huidiandian.system.domain.SysMessageRecipient;
import com.huidiandian.system.domain.SysMessageTimeline;
import com.huidiandian.system.mapper.SysMessageMapper;
import com.huidiandian.system.mapper.SysMessageRecipientMapper;
import com.huidiandian.system.mapper.SysMessageTimelineMapper;
import com.huidiandian.system.mapper.SysUserMapper;
import com.huidiandian.system.service.ISysMessageService;
import com.huidiandian.system.service.ISysMessageAttachmentService;

/**
 * 消息发送 服务层实现
 *
 * @author huidiandian
 */
@Service
public class SysMessageServiceImpl implements ISysMessageService {
    @Autowired
    private SysMessageMapper messageMapper;

    @Autowired
    private SysMessageRecipientMapper recipientMapper;

    @Autowired
    private SysMessageTimelineMapper timelineMapper;

    @Autowired
    private ISysMessageAttachmentService attachmentService;

    @Autowired
    private SysUserMapper userMapper;

    @Override
    public SysMessage selectMessageById(Long id) {
        SysMessage message = messageMapper.selectMessageById(id);
        if (message != null) {
            //转换显示文本
            message.setPriorityText(convertPriorityText(message.getPriority()));
            message.setTypeText(convertTypeText(message.getMessageType()));
            message.setChecked(false);
            message.setHasAttachmentBool("1".equals(message.getHasAttachment()));
        }
        return message;
    }

    @Override
    public List<SysMessage> selectMessageList(SysMessage message) {
        List<SysMessage> list = messageMapper.selectMessageList(message);
        for (SysMessage msg : list) {
            msg.setPriorityText(convertPriorityText(msg.getPriority()));
            msg.setTypeText(convertTypeText(msg.getMessageType()));
            msg.setChecked(false);
            msg.setHasAttachmentBool("1".equals(msg.getHasAttachment()));
        }
        return list;
    }

    @Override
    @Transactional
    public int insertMessage(SysMessage message) {
        // 1. 创建发送者的消息记录
        message.setId(IdUtils.getSnowflakeId());
        
        // 判断是否为定时发送
        if (message.getScheduledSendTime() != null) {
            // 定时发送：保存到草稿箱，状态为 scheduled
            message.setFolder("drafts");
            message.setStatus("scheduled");
        } else {
            // 立即发送：正常流程
            message.setFolder("sent");
            message.setStatus("sent");
        }
        
        int rows = messageMapper.insertMessage(message);

        // 2. 如果有收件人，插入收件人记录
        if (message.getRecipients() != null && !message.getRecipients().isEmpty()) {
            List<SysMessageRecipient> expandedRecipients = expandRecipients(message.getRecipients());
            for (SysMessageRecipient recipient : expandedRecipients) {
                recipient.setId(IdUtils.getSnowflakeId());
                recipient.setMessageId(message.getId());
                // 如果是定时发送，收件人状态为 pending
                recipient.setStatus(message.getScheduledSendTime() != null ? "pending" : "delivered");
                recipientMapper.insertRecipient(recipient);
            }
        }

        // 3. 如果有附件，插入附件记录并更新消息的 has_attachment 字段
        if (message.getAttachments() != null && !message.getAttachments().isEmpty()) {
            for (SysMessageAttachment attachment : message.getAttachments()) {
                attachment.setId(IdUtils.getSnowflakeId());
                attachment.setMessageId(message.getId());
                attachmentService.insertAttachment(attachment);
            }
            // 更新消息主表的 has_attachment 字段
            message.setHasAttachment("1");
            messageMapper.updateMessage(message);
        }

        // 4. 记录发送轨迹
        SysMessageTimeline timeline = new SysMessageTimeline();
        timeline.setId(IdUtils.getSnowflakeId());
        timeline.setMessageId(message.getId());
        timeline.setOperatorId(message.getSenderId());
        timeline.setOperatorName(message.getSenderName());
        timeline.setAction(message.getScheduledSendTime() != null ? "schedule" : "send");
        timeline.setActionDesc(message.getSenderName() + (message.getScheduledSendTime() != null ? " 设置了定时发送" : " 发送了消息"));
        timelineMapper.insertTimeline(timeline);

        return rows;
    }

    @Override
    public int updateMessage(SysMessage message) {
        return messageMapper.updateMessage(message);
    }

    @Override
    @Transactional
    public int updateDraft(SysMessage message) {
        // 更新主表
        int rows = messageMapper.updateMessage(message);
        // 删除旧收件人
        recipientMapper.deleteRecipientsByMessageId(message.getId());
        // 插入新收件人
        if (message.getRecipients() != null && !message.getRecipients().isEmpty()) {
            List<SysMessageRecipient> expandedRecipients = expandRecipients(message.getRecipients());
            for (SysMessageRecipient recipient : expandedRecipients) {
                recipient.setId(IdUtils.getSnowflakeId());
                recipient.setMessageId(message.getId());
                recipientMapper.insertRecipient(recipient);
            }
        }
        // 删除旧附件
        attachmentService.deleteAttachmentsByMessageId(message.getId());
        // 插入新附件
        if (message.getAttachments() != null && !message.getAttachments().isEmpty()) {
            for (SysMessageAttachment attachment : message.getAttachments()) {
                attachment.setId(IdUtils.getSnowflakeId());
                attachment.setMessageId(message.getId());
                attachmentService.insertAttachment(attachment);
            }
            // 更新消息主表的 has_attachment 字段
            message.setHasAttachment("1");
            messageMapper.updateMessage(message);
        } else {
            // 没有附件时重置 has_attachment 字段
            message.setHasAttachment("0");
            messageMapper.updateMessage(message);
        }
        return rows;
    }

    @Override
    @Transactional
    public int deleteMessageById(Long id) {
        // 先删除关联的收件人
        recipientMapper.deleteRecipientsByMessageId(id);
        return messageMapper.deleteMessageById(id);
    }

    @Override
    public int deleteMessageByIds(Long[] ids) {
        return messageMapper.deleteMessageByIds(ids);
    }

    @Override
    public List<SysMessage> selectInboxList(Map<String, Object> params) {
        List<SysMessage> list = messageMapper.selectInboxList(params);
        for (SysMessage msg : list) {
            msg.setPriorityText(convertPriorityText(msg.getPriority()));
            msg.setTypeText(convertTypeText(msg.getMessageType()));
            msg.setChecked(false);
            msg.setHasAttachmentBool("1".equals(msg.getHasAttachment()));
        }
        return list;
    }

    @Override
    public List<SysMessage> selectSentList(Map<String, Object> params) {
        System.out.println("[DEBUG] selectSentList called with params: " + params);
        List<SysMessage> list = messageMapper.selectSentList(params);
        System.out.println("[DEBUG] selectSentList returned " + (list != null ? list.size() : 0) + " messages");
        
        for (SysMessage msg : list) {
            msg.setPriorityText(convertPriorityText(msg.getPriority()));
            msg.setTypeText(convertTypeText(msg.getMessageType()));
            // 填充收件人信息
            List<SysMessageRecipient> recipients = recipientMapper.selectRecipientsByMessageId(msg.getId());
            System.out.println("[DEBUG] Message ID: " + msg.getId() + ", Query recipients result: " + (recipients != null ? recipients.size() : "null"));
            
            msg.setRecipients(recipients);
            System.out.println("[DEBUG] After setRecipients, msg.getRecipients(): " + (msg.getRecipients() != null ? msg.getRecipients().size() : "null"));
            
            // 调试日志
            if (recipients != null && !recipients.isEmpty()) {
                System.out.println("[DEBUG] Message ID: " + msg.getId() + ", Subject: " + msg.getSubject() + ", Recipients count: " + recipients.size());
                for (SysMessageRecipient r : recipients) {
                    System.out.println("  - Recipient: " + r.getRecipientName() + " (" + r.getRecipientType() + ")");
                }
            } else {
                System.out.println("[DEBUG] Message ID: " + msg.getId() + ", Subject: " + msg.getSubject() + ", No recipients found");
            }
        }
        
        System.out.println("[DEBUG] selectSentList returning list with " + list.size() + " messages");
        return list;
    }

    @Override
    public List<SysMessage> selectDraftsList(Map<String, Object> params) {
        List<SysMessage> list = messageMapper.selectDraftsList(params);
        for (SysMessage msg : list) {
            // 填充收件人信息
            List<SysMessageRecipient> recipients = recipientMapper.selectRecipientsByMessageId(msg.getId());
            msg.setRecipients(recipients);
            // 填充附件信息
            List<SysMessageAttachment> attachments = attachmentService.selectAttachmentsByMessageId(msg.getId());
            if (attachments != null && !attachments.isEmpty()) {
                msg.getParams().put("attachments", attachments);
            }
        }
        return list;
    }

    @Override
    public List<SysMessage> selectTrashList(Map<String, Object> params) {
        return messageMapper.selectTrashList(params);
    }

    @Override
    public Map<String, Object> getStats(Long userId, Long deptId) {
        Map<String, Object> stats = new HashMap<>();
        stats.put("unreadCount", messageMapper.countUnread(userId, deptId));
        stats.put("starredCount", messageMapper.countStarred(userId, deptId));
        return stats;
    }

    @Override
    public int markAsRead(Long[] ids, Long userId) {
        // 更新收件人表中的 is_read 字段
        return recipientMapper.markAsRead(ids, userId);
    }

    @Override
    public int markAllRead(Long userId) {
        return recipientMapper.markAllRead(userId);
    }

    @Override
    public int markStarred(Long id, boolean starred, Long userId) {
        // 更新收件人表中的 is_starred 字段（每个收件人独立）
        return recipientMapper.markStarred(id, starred, userId);
    }

    @Override
    public int moveToTrash(Long[] ids, Long deleterId, String deleterName) {
        return messageMapper.moveToTrash(ids, deleterId, deleterName);
    }

    @Override
    public int restoreMessage(Long[] ids) {
        return messageMapper.restoreMessage(ids);
    }

    @Override
    public int deleteForever(Long[] ids) {
        // 先删除关联的收件人、附件、轨迹
        for (Long id : ids) {
            recipientMapper.deleteRecipientsByMessageId(id);
            timelineMapper.deleteTimelinesByMessageId(id);
        }
        return messageMapper.deleteForever(ids);
    }

    @Override
    public int emptyTrash(Long userId) {
        return messageMapper.emptyTrash(userId);
    }

    private String convertPriorityText(String priority) {
        if (priority == null) return "普通";
        switch (priority) {
            case "urgent": return "紧急";
            case "important": return "重要";
            default: return "普通";
        }
    }

    private String convertTypeText(String messageType) {
        if (messageType == null) return "未知";
        switch (messageType) {
            case "system": return "系统通知";
            case "work": return "工作消息";
            case "personal": return "个人消息";
            default: return messageType;
        }
    }

    /**
     * 展开收件人列表：将部门/角色类型的收件人展开为具体的用户
     *
     * @param recipients 原始收件人列表
     * @return 展开后的用户级别收件人列表
     */
    private List<SysMessageRecipient> expandRecipients(List<SysMessageRecipient> recipients) {
        List<SysMessageRecipient> expanded = new ArrayList<>();
        
        for (SysMessageRecipient recipient : recipients) {
            if ("user".equals(recipient.getRecipientType())) {
                // 用户类型，直接添加
                expanded.add(recipient);
            } else if ("department".equals(recipient.getRecipientType())) {
                // 部门类型，查询该部门下的所有用户
                SysUser query = new SysUser();
                query.setDeptId(recipient.getRecipientId());
                List<SysUser> users = userMapper.selectUserList(query);
                for (SysUser user : users) {
                    SysMessageRecipient userRecipient = new SysMessageRecipient();
                    userRecipient.setRecipientId(user.getId());
                    userRecipient.setRecipientName(user.getNickName());
                    userRecipient.setRecipientType("user");
                    expanded.add(userRecipient);
                }
            } else if ("role".equals(recipient.getRecipientType())) {
                // 角色类型，查询该角色下的所有用户
                SysUser query = new SysUser();
                query.setRoleId(recipient.getRecipientId());
                List<SysUser> users = userMapper.selectAllocatedList(query);
                for (SysUser user : users) {
                    SysMessageRecipient userRecipient = new SysMessageRecipient();
                    userRecipient.setRecipientId(user.getId());
                    userRecipient.setRecipientName(user.getNickName());
                    userRecipient.setRecipientType("user");
                    expanded.add(userRecipient);
                }
            }
        }
        
        return expanded;
    }

    @Override
    public List<SysMessage> selectPendingScheduledMessages(Date currentTime) {
        return messageMapper.selectPendingScheduledMessages(currentTime);
    }

    @Override
    public int updateRecipientsStatus(Long messageId, String status) {
        return recipientMapper.updateRecipientsStatus(messageId, status);
    }

    @Override
    public int recordSendTimeline(Long messageId, Long operatorId, String operatorName) {
        SysMessageTimeline timeline = new SysMessageTimeline();
        timeline.setId(IdUtils.getSnowflakeId());
        timeline.setMessageId(messageId);
        timeline.setOperatorId(operatorId);
        timeline.setOperatorName(operatorName);
        timeline.setAction("send");
        timeline.setActionDesc(operatorName + " 发送了消息");
        return timelineMapper.insertTimeline(timeline);
    }
}