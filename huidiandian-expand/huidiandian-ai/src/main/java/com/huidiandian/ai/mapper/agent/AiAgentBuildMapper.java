package com.huidiandian.ai.mapper.agent;

import java.util.List;
import com.huidiandian.ai.domain.agent.AiAgentBuild;

/**
 * 智能体构建记录Mapper接口
 *
 * @author huidiandian
 */
public interface AiAgentBuildMapper {
    public AiAgentBuild selectById(Long id);
    public List<AiAgentBuild> selectByAgentId(Long agentId);
    public AiAgentBuild selectLatestByAgentId(Long agentId);
    public int insert(AiAgentBuild entity);
    public int update(AiAgentBuild entity);
    public int deleteById(Long id);
    public int deleteByAgentId(Long agentId);
}
