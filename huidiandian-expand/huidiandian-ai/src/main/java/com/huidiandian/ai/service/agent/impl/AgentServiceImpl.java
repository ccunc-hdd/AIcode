package com.huidiandian.ai.service.agent.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.huidiandian.ai.domain.agent.*;
import com.huidiandian.ai.mapper.agent.*;
import com.huidiandian.ai.service.agent.IAgentService;

/**
 * 智能体核心Service实现
 *
 * @author huidiandian
 */
@Service
public class AgentServiceImpl implements IAgentService {

    @Autowired private AiAgentInfoMapper agentInfoMapper;
    @Autowired private AiAgentRequirementMapper requirementMapper;
    @Autowired private AiAgentDesignMapper designMapper;
    @Autowired private AiAgentSkillMapper skillMapper;
    @Autowired private AiAgentMcpMapper mcpMapper;
    @Autowired private AiAgentKnowledgeMapper knowledgeMapper;
    @Autowired private AiAgentBuildMapper buildMapper;
    @Autowired private AiAgentPageRelMapper pageRelMapper;

    @Override
    public List<AiAgentInfo> selectList(AiAgentInfo query) {
        return agentInfoMapper.selectAiAgentInfoList(query);
    }

    @Override
    public AiAgentInfo selectById(Long id) {
        return agentInfoMapper.selectAiAgentInfoById(id);
    }

    @Override
    public AiAgentInfo selectByCode(String agentCode) {
        return agentInfoMapper.selectByAgentCode(agentCode);
    }

    @Override
    public List<AiAgentInfo> selectByPageId(Long pageId) {
        return agentInfoMapper.selectByPageId(pageId);
    }

    @Override
    public int insert(AiAgentInfo entity) {
        return agentInfoMapper.insertAiAgentInfo(entity);
    }

    @Override
    public int update(AiAgentInfo entity) {
        return agentInfoMapper.updateAiAgentInfo(entity);
    }

    @Override
    public int deleteById(Long id) {
        // 级联删除关联数据
        pageRelMapper.deleteByAgentId(id);
        knowledgeMapper.deleteByAgentId(id);
        mcpMapper.deleteByAgentId(id);
        skillMapper.deleteByAgentId(id);
        designMapper.deleteByAgentId(id);
        requirementMapper.deleteByAgentId(id);
        buildMapper.deleteByAgentId(id);
        return agentInfoMapper.deleteAiAgentInfoById(id);
    }

    @Override
    public int deleteByIds(Long[] ids) {
        return agentInfoMapper.deleteAiAgentInfoByIds(ids);
    }

    @Override
    public int updateOctopInfo(Long id, Long octopAgentId, String octopAgentSlug, String status) {
        return agentInfoMapper.updateOctopInfo(id, octopAgentId, octopAgentSlug, status);
    }
}
