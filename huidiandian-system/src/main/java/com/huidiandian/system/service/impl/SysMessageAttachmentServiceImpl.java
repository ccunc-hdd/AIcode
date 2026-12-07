package com.huidiandian.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.system.domain.SysMessageAttachment;
import com.huidiandian.system.mapper.SysMessageAttachmentMapper;
import com.huidiandian.system.service.ISysMessageAttachmentService;

/**
 * 消息附件 服务层实现
 *
 * @author huidiandian
 */
@Service
public class SysMessageAttachmentServiceImpl implements ISysMessageAttachmentService {
    @Autowired
    private SysMessageAttachmentMapper attachmentMapper;

    @Override
    public SysMessageAttachment selectAttachmentById(Long id) {
        return attachmentMapper.selectAttachmentById(id);
    }

    @Override
    public List<SysMessageAttachment> selectAttachmentsByMessageId(Long messageId) {
        return attachmentMapper.selectAttachmentsByMessageId(messageId);
    }

    @Override
    public int insertAttachment(SysMessageAttachment attachment) {
        attachment.setId(IdUtils.getSnowflakeId());
        return attachmentMapper.insertAttachment(attachment);
    }

    @Override
    public int batchInsertAttachment(List<SysMessageAttachment> attachments) {
        for (SysMessageAttachment attachment : attachments) {
            attachment.setId(IdUtils.getSnowflakeId());
        }
        return attachmentMapper.batchInsertAttachment(attachments);
    }

    @Override
    public int deleteAttachmentById(Long id) {
        return attachmentMapper.deleteAttachmentById(id);
    }

    @Override
    public int deleteAttachmentsByMessageId(Long messageId) {
        return attachmentMapper.deleteAttachmentsByMessageId(messageId);
    }
}