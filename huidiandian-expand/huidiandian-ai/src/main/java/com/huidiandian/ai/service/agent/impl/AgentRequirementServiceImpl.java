package com.huidiandian.ai.service.agent.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.huidiandian.ai.domain.agent.AiAgentRequirement;
import com.huidiandian.ai.mapper.agent.AiAgentRequirementMapper;
import com.huidiandian.ai.service.agent.IAgentRequirementService;

/**
 * 智能体需求分析Service实现
 *
 * @author huidiandian
 */
@Service
public class AgentRequirementServiceImpl implements IAgentRequirementService {

    @Autowired
    private AiAgentRequirementMapper requirementMapper;

    @Override
    public AiAgentRequirement selectById(Long id) {
        return requirementMapper.selectById(id);
    }

    @Override
    public AiAgentRequirement selectByAgentId(Long agentId) {
        return requirementMapper.selectByAgentId(agentId);
    }

    @Override
    public List<AiAgentRequirement> selectList(AiAgentRequirement entity) {
        return requirementMapper.selectList(entity);
    }

    @Override
    public int insert(AiAgentRequirement entity) {
        return requirementMapper.insert(entity);
    }

    @Override
    public int update(AiAgentRequirement entity) {
        return requirementMapper.update(entity);
    }

    @Override
    public int deleteById(Long id) {
        return requirementMapper.deleteById(id);
    }

    @Override
    public int deleteByAgentId(Long agentId) {
        return requirementMapper.deleteByAgentId(agentId);
    }
}
