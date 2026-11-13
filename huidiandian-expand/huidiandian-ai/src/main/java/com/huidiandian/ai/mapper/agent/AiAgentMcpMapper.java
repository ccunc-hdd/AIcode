package com.huidiandian.ai.mapper.agent;

import java.util.List;
import com.huidiandian.ai.domain.agent.AiAgentMcp;

/**
 * 智能体MCP工具Mapper接口
 *
 * @author huidiandian
 */
public interface AiAgentMcpMapper {
    public AiAgentMcp selectById(Long id);
    public List<AiAgentMcp> selectByAgentId(Long agentId);
    public List<AiAgentMcp> selectList(AiAgentMcp entity);
    public int insert(AiAgentMcp entity);
    public int update(AiAgentMcp entity);
    public int deleteById(Long id);
    public int deleteByAgentId(Long agentId);
}
