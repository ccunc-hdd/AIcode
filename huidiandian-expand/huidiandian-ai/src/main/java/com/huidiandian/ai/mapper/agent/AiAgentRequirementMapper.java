package com.huidiandian.ai.mapper.agent;

import java.util.List;
import com.huidiandian.ai.domain.agent.AiAgentRequirement;

/**
 * 智能体需求分析Mapper接口
 *
 * @author huidiandian
 */
public interface AiAgentRequirementMapper {
    public AiAgentRequirement selectById(Long id);
    public AiAgentRequirement selectByAgentId(Long agentId);
    public List<AiAgentRequirement> selectList(AiAgentRequirement entity);
    public int insert(AiAgentRequirement entity);
    public int update(AiAgentRequirement entity);
    public int deleteById(Long id);
    public int deleteByAgentId(Long agentId);
}
