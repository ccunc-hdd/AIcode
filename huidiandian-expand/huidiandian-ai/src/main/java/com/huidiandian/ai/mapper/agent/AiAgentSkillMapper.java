package com.huidiandian.ai.mapper.agent;

import java.util.List;
import com.huidiandian.ai.domain.agent.AiAgentSkill;

/**
 * 智能体Skill技能Mapper接口
 *
 * @author huidiandian
 */
public interface AiAgentSkillMapper {
    public AiAgentSkill selectById(Long id);
    public List<AiAgentSkill> selectByAgentId(Long agentId);
    public List<AiAgentSkill> selectList(AiAgentSkill entity);
    public int insert(AiAgentSkill entity);
    public int update(AiAgentSkill entity);
    public int deleteById(Long id);
    public int deleteByAgentId(Long agentId);
}
