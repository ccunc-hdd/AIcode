package com.huidiandian.ai.service.agent.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.huidiandian.ai.domain.agent.*;
import com.huidiandian.ai.mapper.agent.*;
import com.huidiandian.ai.service.agent.IAgentDesignService;

/**
 * 智能体详细设计Service实现
 *
 * @author huidiandian
 */
@Service
public class AgentDesignServiceImpl implements IAgentDesignService {

    @Autowired private AiAgentDesignMapper designMapper;
    @Autowired private AiAgentSkillMapper skillMapper;
    @Autowired private AiAgentMcpMapper mcpMapper;
    @Autowired private AiAgentKnowledgeMapper knowledgeMapper;

    // ============ 设计管理 ============

    @Override
    public AiAgentDesign selectDesign(Long agentId, Integer version) {
        if (version != null) {
            return designMapper.selectByAgentIdAndVersion(agentId, version);
        }
        return designMapper.selectLatestByAgentId(agentId);
    }

    @Override
    public AiAgentDesign selectLatestDesign(Long agentId) {
        return designMapper.selectLatestByAgentId(agentId);
    }

    @Override
    public int insertDesign(AiAgentDesign entity) {
        if (entity.getDesignVersion() == null) {
            Integer maxV = designMapper.selectMaxVersionByAgentId(entity.getAgentId());
            entity.setDesignVersion((maxV == null ? 0 : maxV) + 1);
        }
        if (entity.getDesignStatus() == null) {
            entity.setDesignStatus("DRAFT");
        }
        return designMapper.insert(entity);
    }

    @Override
    public int updateDesign(AiAgentDesign entity) {
        return designMapper.update(entity);
    }

    @Override
    public int deleteDesignByAgentId(Long agentId) {
        return designMapper.deleteByAgentId(agentId);
    }

    @Override
    public Integer selectMaxVersion(Long agentId) {
        return designMapper.selectMaxVersionByAgentId(agentId);
    }

    // ============ Skill ============

    @Override
    public List<AiAgentSkill> selectSkillsByAgentId(Long agentId) {
        return skillMapper.selectByAgentId(agentId);
    }

    @Override
    public int insertSkill(AiAgentSkill entity) {
        if (entity.getEnabled() == null) entity.setEnabled("1");
        return skillMapper.insert(entity);
    }

    @Override
    public int updateSkill(AiAgentSkill entity) {
        return skillMapper.update(entity);
    }

    @Override
    public int deleteSkillById(Long id) {
        return skillMapper.deleteById(id);
    }

    @Override
    public int deleteSkillsByAgentId(Long agentId) {
        return skillMapper.deleteByAgentId(agentId);
    }

    // ============ MCP ============

    @Override
    public List<AiAgentMcp> selectMcpsByAgentId(Long agentId) {
        return mcpMapper.selectByAgentId(agentId);
    }

    @Override
    public int insertMcp(AiAgentMcp entity) {
        if (entity.getEnabled() == null) entity.setEnabled("1");
        return mcpMapper.insert(entity);
    }

    @Override
    public int updateMcp(AiAgentMcp entity) {
        return mcpMapper.update(entity);
    }

    @Override
    public int deleteMcpById(Long id) {
        return mcpMapper.deleteById(id);
    }

    @Override
    public int deleteMcpsByAgentId(Long agentId) {
        return mcpMapper.deleteByAgentId(agentId);
    }

    // ============ Knowledge ============

    @Override
    public List<AiAgentKnowledge> selectKnowledgeByAgentId(Long agentId) {
        return knowledgeMapper.selectByAgentId(agentId);
    }

    @Override
    public int insertKnowledge(AiAgentKnowledge entity) {
        if (entity.getOctopEmbeddingStatus() == null) entity.setOctopEmbeddingStatus("PENDING");
        return knowledgeMapper.insert(entity);
    }

    @Override
    public int updateKnowledge(AiAgentKnowledge entity) {
        return knowledgeMapper.update(entity);
    }

    @Override
    public int deleteKnowledgeById(Long id) {
        return knowledgeMapper.deleteById(id);
    }

    @Override
    public int deleteKnowledgeByAgentId(Long agentId) {
        return knowledgeMapper.deleteByAgentId(agentId);
    }
}
