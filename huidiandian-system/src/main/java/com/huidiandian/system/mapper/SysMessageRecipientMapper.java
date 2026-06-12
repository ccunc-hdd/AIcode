package com.huidiandian.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.huidiandian.system.domain.SysMessageRecipient;

/**
 * 消息收件人表 数据层
 *
 * @author huidiandian
 */
public interface SysMessageRecipientMapper {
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

    /**
     * 标记消息已读（更新收件人表）
     *
     * @param ids 消息ID数组
     * @param userId 用户ID
     * @return 结果
     */
    public int markAsRead(@Param("ids") Long[] ids, @Param("userId") Long userId);

    /**
     * 标记消息星标（更新收件人表，每个收件人独立）
     *
     * @param messageId 消息ID
     * @param starred 是否星标
     * @param userId 用户ID
     * @return 结果
     */
    public int markStarred(@Param("messageId") Long messageId, @Param("starred") boolean starred, @Param("userId") Long userId);

    /**
     * 批量标记星标（更新消息主表）
     *
     * @param ids 消息ID数组
     * @param starred 是否星标
     * @return 结果
     */
    public int batchMarkStarred(@Param("ids") Long[] ids, @Param("starred") boolean starred);

    /**
     * 标记全部已读（当前用户所有未读消息）
     *
     * @param userId 用户ID
     * @return 结果
     */
    public int markAllRead(@Param("userId") Long userId);

    /**
     * 更新收件人状态
     *
     * @param messageId 消息ID
     * @param status 状态
     * @return 结果
     */
    public int updateRecipientsStatus(@Param("messageId") Long messageId, @Param("status") String status);
}