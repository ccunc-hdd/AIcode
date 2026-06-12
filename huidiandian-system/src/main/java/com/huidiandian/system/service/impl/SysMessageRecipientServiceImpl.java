package com.huidiandian.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.system.domain.SysMessageRecipient;
import com.huidiandian.system.mapper.SysMessageRecipientMapper;
import com.huidiandian.system.service.ISysMessageRecipientService;

/**
 * 消息收件人 服务层实现
 *
 * @author huidiandian
 */
@Service
public class SysMessageRecipientServiceImpl implements ISysMessageRecipientService {
    @Autowired
    private SysMessageRecipientMapper recipientMapper;

    @Override
    public SysMessageRecipient selectRecipientById(Long id) {
        return recipientMapper.selectRecipientById(id);
    }

    @Override
    public List<SysMessageRecipient> selectRecipientsByMessageId(Long messageId) {
        return recipientMapper.selectRecipientsByMessageId(messageId);
    }

    @Override
    public int insertRecipient(SysMessageRecipient recipient) {
        recipient.setId(IdUtils.getSnowflakeId());
        return recipientMapper.insertRecipient(recipient);
    }

    @Override
    public int batchInsertRecipient(List<SysMessageRecipient> recipients) {
        for (SysMessageRecipient recipient : recipients) {
            recipient.setId(IdUtils.getSnowflakeId());
        }
        return recipientMapper.batchInsertRecipient(recipients);
    }

    @Override
    public int deleteRecipientById(Long id) {
        return recipientMapper.deleteRecipientById(id);
    }

    @Override
    public int deleteRecipientsByMessageId(Long messageId) {
        return recipientMapper.deleteRecipientsByMessageId(messageId);
    }
}