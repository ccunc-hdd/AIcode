package com.huidiandian.ai.service.agent;

import java.util.List;
import com.huidiandian.ai.domain.agent.*;

/**
 * 智能体详细设计Service接口
 *
 * @author huidiandian
 */
public interface IAgentDesignService {

    // ============ 设计管理 ============
    AiAgentDesign selectDesign(Long agentId, Integer version);
    AiAgentDesign selectLatestDesign(Long agentId);
    int insertDesign(AiAgentDesign entity);
    int updateDesign(AiAgentDesign entity);
    int deleteDesignByAgentId(Long agentId);
    Integer selectMaxVersion(Long agentId);

    // ============ Skill ============
    List<AiAgentSkill> selectSkillsByAgentId(Long agentId);
    int insertSkill(AiAgentSkill entity);
    int updateSkill(AiAgentSkill entity);
    int deleteSkillById(Long id);
    int deleteSkillsByAgentId(Long agentId);

    // ============ MCP ============
    List<AiAgentMcp> selectMcpsByAgentId(Long agentId);
    int insertMcp(AiAgentMcp entity);
    int updateMcp(AiAgentMcp entity);
    int deleteMcpById(Long id);
    int deleteMcpsByAgentId(Long agentId);

    // ============ Knowledge ============
    List<AiAgentKnowledge> selectKnowledgeByAgentId(Long agentId);
    int insertKnowledge(AiAgentKnowledge entity);
    int updateKnowledge(AiAgentKnowledge entity);
    int deleteKnowledgeById(Long id);
    int deleteKnowledgeByAgentId(Long agentId);
}
