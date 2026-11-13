package com.huidiandian.ai.service.agent;

import java.util.List;
import com.huidiandian.ai.domain.agent.AiAgentBuild;
import com.huidiandian.ai.domain.agent.AiAgentInfo;

/**
 * 智能体构建部署Service接口
 *
 * @author huidiandian
 */
public interface IAgentBuildService {

    /** 一键构建智能体 */
    AiAgentBuild buildAgent(Long agentId);

    /** 手动创建OCTOP Agent */
    Long createOctopAgent(Long agentId);

    /** 停止智能体 */
    void stopAgent(Long agentId);

    /** 重载智能体 */
    void reloadAgent(Long agentId);

    // ============ 构建记录 ============
    AiAgentBuild selectBuildRecord(Long id);
    List<AiAgentBuild> selectBuildRecordsByAgentId(Long agentId);
    AiAgentBuild selectLatestBuild(Long agentId);
    int insertBuildRecord(AiAgentBuild entity);
    int updateBuildRecord(AiAgentBuild entity);
    int deleteBuildRecordsByAgentId(Long agentId);
}
