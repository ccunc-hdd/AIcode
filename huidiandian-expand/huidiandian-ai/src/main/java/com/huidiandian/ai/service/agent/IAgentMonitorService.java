package com.huidiandian.ai.service.agent;

import java.util.List;
import com.huidiandian.ai.domain.agent.*;

/**
 * 智能体运行监测Service接口
 *
 * @author huidiandian
 */
public interface IAgentMonitorService {

    /** 轮询所有已构建智能体的运行状态（定时任务入口） */
    void pollAgentStates();

    /** 手动同步单个智能体状态 */
    int syncAgentFromOctop(Long agentId);

    /** 手动同步所有智能体状态 */
    int syncAllFromOctop();

    /** 查询所有已构建智能体的最新监测快照（监测首页用） */
    List<AiAgentMonitor> selectOverview();

    /** 按AgentID查询最新监测状态 */
    AiAgentMonitor selectLatestState(Long agentId);

    /** 按AgentID查询运行历史 */
    List<AiAgentMonitor> selectHistory(Long agentId);

    int insertMonitor(AiAgentMonitor entity);
    int updateMonitor(AiAgentMonitor entity);
}
