package com.huidiandian.ai.service.agent;

import java.util.List;
import com.huidiandian.ai.domain.agent.AiAgentRequirement;

/**
 * 智能体需求分析Service接口
 *
 * @author huidiandian
 */
public interface IAgentRequirementService {

    AiAgentRequirement selectById(Long id);

    AiAgentRequirement selectByAgentId(Long agentId);

    List<AiAgentRequirement> selectList(AiAgentRequirement entity);

    int insert(AiAgentRequirement entity);

    int update(AiAgentRequirement entity);

    int deleteById(Long id);

    int deleteByAgentId(Long agentId);
}
