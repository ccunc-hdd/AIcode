package com.huidiandian.system.service;

import java.util.List;
import com.huidiandian.system.domain.SysMessageTimeline;

/**
 * 消息轨迹 服务层
 *
 * @author huidiandian
 */
public interface ISysMessageTimelineService {
    /**
     * 查询轨迹信息
     *
     * @param id 轨迹ID
     * @return 轨迹信息
     */
    public SysMessageTimeline selectTimelineById(Long id);

    /**
     * 查询消息的轨迹列表
     *
     * @param messageId 消息ID
     * @return 轨迹列表
     */
    public List<SysMessageTimeline> selectTimelinesByMessageId(Long messageId);

    /**
     * 新增轨迹
     *
     * @param timeline 轨迹信息
     * @return 结果
     */
    public int insertTimeline(SysMessageTimeline timeline);

    /**
     * 删除轨迹
     *
     * @param id 轨迹ID
     * @return 结果
     */
    public int deleteTimelineById(Long id);

    /**
     * 批量删除轨迹
     *
     * @param messageId 消息ID
     * @return 结果
     */
    public int deleteTimelinesByMessageId(Long messageId);
}