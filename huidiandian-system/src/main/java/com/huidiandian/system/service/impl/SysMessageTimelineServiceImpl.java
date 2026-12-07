package com.huidiandian.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.system.domain.SysMessageTimeline;
import com.huidiandian.system.mapper.SysMessageTimelineMapper;
import com.huidiandian.system.service.ISysMessageTimelineService;

/**
 * 消息轨迹 服务层实现
 *
 * @author huidiandian
 */
@Service
public class SysMessageTimelineServiceImpl implements ISysMessageTimelineService {
    @Autowired
    private SysMessageTimelineMapper timelineMapper;

    @Override
    public SysMessageTimeline selectTimelineById(Long id) {
        return timelineMapper.selectTimelineById(id);
    }

    @Override
    public List<SysMessageTimeline> selectTimelinesByMessageId(Long messageId) {
        return timelineMapper.selectTimelinesByMessageId(messageId);
    }

    @Override
    public int insertTimeline(SysMessageTimeline timeline) {
        timeline.setId(IdUtils.getSnowflakeId());
        return timelineMapper.insertTimeline(timeline);
    }

    @Override
    public int deleteTimelineById(Long id) {
        return timelineMapper.deleteTimelineById(id);
    }

    @Override
    public int deleteTimelinesByMessageId(Long messageId) {
        return timelineMapper.deleteTimelinesByMessageId(messageId);
    }
}