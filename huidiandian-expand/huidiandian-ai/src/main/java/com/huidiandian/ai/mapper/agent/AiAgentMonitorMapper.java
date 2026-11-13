package com.huidiandian.ai.mapper.agent;

import java.util.List;
import com.huidiandian.ai.domain.agent.AiAgentMonitor;

/**
 * 智能体运行监测Mapper接口
 *
 * @author huidiandian
 */
public interface AiAgentMonitorMapper {
    public AiAgentMonitor selectById(Long id);
    public List<AiAgentMonitor> selectByAgentId(Long agentId);
    public List<AiAgentMonitor> selectList(AiAgentMonitor entity);
    public int insert(AiAgentMonitor entity);
    public int update(AiAgentMonitor entity);
    public int deleteById(Long id);

    /** 按agentId查询最新状态 */
    public AiAgentMonitor selectLatestState(Long agentId);

    /** 查询所有已构建智能体的最新状态（监测首页快照） */
    public List<AiAgentMonitor> selectOverview();
}
