package com.huidiandian.system.service;

import java.util.List;
import com.huidiandian.system.domain.SysMessageRecipient;

/**
 * 消息收件人 服务层
 *
 * @author huidiandian
 */
public interface ISysMessageRecipientService {
    /**
     * 查询收件人信息
     *
     * @param id 收件人记录ID
     * @return 收件人信息
     */
    public SysMessageRecipient selectRecipientById(Long id);

    /**
     * 查询消息的收件人列表
     *
     * @param messageId 消息ID
     * @return 收件人列表
     */
    public List<SysMessageRecipient> selectRecipientsByMessageId(Long messageId);

    /**
     * 新增收件人
     *
     * @param recipient 收件人信息
     * @return 结果
     */
    public int insertRecipient(SysMessageRecipient recipient);

    /**
     * 批量新增收件人
     *
     * @param recipients 收件人列表
     * @return 结果
     */
    public int batchInsertRecipient(List<SysMessageRecipient> recipients);

    /**
     * 删除收件人
     *
     * @param id 收件人记录ID
     * @return 结果
     */
    public int deleteRecipientById(Long id);

    /**
     * 批量删除收件人
     *
     * @param messageId 消息ID
     * @return 结果
     */
    public int deleteRecipientsByMessageId(Long messageId);
}