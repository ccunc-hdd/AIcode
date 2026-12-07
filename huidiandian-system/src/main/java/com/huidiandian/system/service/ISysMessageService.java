package com.huidiandian.system.service;

import java.util.List;
import java.util.Map;
import java.util.Date;
import com.huidiandian.system.domain.SysMessage;

/**
 * 消息发送 服务层
 *
 * @author huidiandian
 */
public interface ISysMessageService {
    /**
     * 查询消息信息
     *
     * @param id 消息ID
     * @return 消息信息
     */
    public SysMessage selectMessageById(Long id);

    /**
     * 查询消息列表
     *
     * @param message 消息信息
     * @return 消息集合
     */
    public List<SysMessage> selectMessageList(SysMessage message);

    /**
     * 新增消息
     *
     * @param message 消息信息
     * @return 结果
     */
    public int insertMessage(SysMessage message);

    /**
     * 更新草稿（更新消息+收件人）
     *
     * @param message 草稿信息
     * @return 结果
     */
    public int updateDraft(SysMessage message);

    /**
     * 修改消息
     *
     * @param message 消息信息
     * @return 结果
     */
    public int updateMessage(SysMessage message);

    /**
     * 删除消息信息
     *
     * @param id 消息ID
     * @return 结果
     */
    public int deleteMessageById(Long id);

    /**
     * 批量删除消息信息
     *
     * @param ids 需要删除的消息ID
     * @return 结果
     */
    public int deleteMessageByIds(Long[] ids);

    /**
     * 查询收件箱消息列表
     *
     * @param params 查询参数
     * @return 消息集合
     */
    public List<SysMessage> selectInboxList(Map<String, Object> params);

    /**
     * 查询已发送消息列表
     *
     * @param params 查询参数
     * @return 消息集合
     */
    public List<SysMessage> selectSentList(Map<String, Object> params);

    /**
     * 查询草稿箱消息列表
     *
     * @param params 查询参数
     * @return 消息集合
     */
    public List<SysMessage> selectDraftsList(Map<String, Object> params);

    /**
     * 查询垃圾箱消息列表
     *
     * @param params 查询参数
     * @return 消息集合
     */
    public List<SysMessage> selectTrashList(Map<String, Object> params);

    /**
     * 获取消息统计
     *
     * @param userId 用户ID
     * @return 统计结果
     */
    public Map<String, Object> getStats(Long userId, Long deptId);

    /**
     * 标记消息已读
     *
     * @param ids 消息ID数组
     * @param userId 用户ID
     * @return 结果
     */
    public int markAsRead(Long[] ids, Long userId);

    /**
     * 标记全部已读
     *
     * @param userId 用户ID
     * @return 结果
     */
    public int markAllRead(Long userId);

    /**
     * 标记消息星标
     *
     * @param id 消息ID
     * @param starred 是否星标
     * @param userId 用户ID（用于更新收件人表）
     * @return 结果
     */
    public int markStarred(Long id, boolean starred, Long userId);

    /**
     * 移动消息到垃圾箱
     *
     * @param ids 消息ID数组
     * @param deleterId 删除人ID
     * @param deleterName 删除人姓名
     * @return 结果
     */
    public int moveToTrash(Long[] ids, Long deleterId, String deleterName);

    /**
     * 恢复消息
     *
     * @param ids 消息ID数组
     * @return 结果
     */
    public int restoreMessage(Long[] ids);

    /**
     * 彻底删除消息
     *
     * @param ids 消息ID数组
     * @return 结果
     */
    public int deleteForever(Long[] ids);

    /**
     * 清空垃圾箱
     *
     * @param userId 用户ID
     * @return 结果
     */
    public int emptyTrash(Long userId);

    /**
     * 查询待发送的定时消息（时间已到）
     *
     * @param currentTime 当前时间
     * @return 消息集合
     */
    public List<SysMessage> selectPendingScheduledMessages(Date currentTime);

    /**
     * 更新收件人状态
     *
     * @param messageId 消息ID
     * @param status 状态
     * @return 结果
     */
    public int updateRecipientsStatus(Long messageId, String status);

    /**
     * 记录发送轨迹
     *
     * @param messageId 消息ID
     * @param operatorId 操作人ID
     * @param operatorName 操作人姓名
     * @return 结果
     */
    public int recordSendTimeline(Long messageId, Long operatorId, String operatorName);
}