package com.huidiandian.ai.mapper.agent;

import java.util.List;
import com.huidiandian.ai.domain.agent.AiAgentKnowledge;

/**
 * 智能体知识库Mapper接口
 *
 * @author huidiandian
 */
public interface AiAgentKnowledgeMapper {
    public AiAgentKnowledge selectById(Long id);
    public List<AiAgentKnowledge> selectByAgentId(Long agentId);
    public List<AiAgentKnowledge> selectList(AiAgentKnowledge entity);
    public int insert(AiAgentKnowledge entity);
    public int update(AiAgentKnowledge entity);
    public int deleteById(Long id);
    public int deleteByAgentId(Long agentId);

    /** 查询指定子系统下已同步到 OCTOP 的知识库ID（用于子系统级知识库复用） */
    public String selectKbIdBySubsystemId(Long subsystemId);
}
