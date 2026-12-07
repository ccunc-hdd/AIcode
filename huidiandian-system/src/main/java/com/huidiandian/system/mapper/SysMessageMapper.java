package com.huidiandian.system.mapper;

import java.util.List;
import java.util.Map;
import com.huidiandian.system.domain.SysMessage;
import org.apache.ibatis.annotations.Param;

/**
 * 消息发送表 数据层
 *
 * @author huidiandian
 */
public interface SysMessageMapper {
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
     * 修改消息
     *
     * @param message 消息信息
     * @return 结果
     */
    public int updateMessage(SysMessage message);

    /**
     * 删除消息
     *
     * @param id 消息ID
     * @return 结果
     */
    public int deleteMessageById(Long id);

    /**
     * 批量删除消息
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
     * 统计未读消息数
     *
     * @param userId 用户ID
     * @param deptId 部门ID
     * @return 未读数
     */
    public int countUnread(@Param("userId") Long userId, @Param("deptId") Long deptId);

    /**
     * 统计星标消息数
     *
     * @param userId 用户ID
     * @param deptId 部门ID
     * @return 星标数
     */
    public int countStarred(@Param("userId") Long userId, @Param("deptId") Long deptId);

    /**
     * 标记消息已读
     *
     * @param ids 消息ID数组
     * @param userId 用户ID
     * @return 结果
     */
    public int markAsRead(Long[] ids, Long userId);

    /**
     * 标记消息星标
     *
     * @param id 消息ID
     * @param starred 是否星标
     * @return 结果
     */
    public int markStarred(Long id, boolean starred);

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
    public List<SysMessage> selectPendingScheduledMessages(@Param("currentTime") java.util.Date currentTime);
}