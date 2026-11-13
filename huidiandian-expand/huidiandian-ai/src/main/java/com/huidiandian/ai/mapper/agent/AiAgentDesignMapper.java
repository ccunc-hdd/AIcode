package com.huidiandian.ai.mapper.agent;

import java.util.List;
import com.huidiandian.ai.domain.agent.AiAgentDesign;

/**
 * 智能体详细设计Mapper接口
 *
 * @author huidiandian
 */
public interface AiAgentDesignMapper {
    public AiAgentDesign selectById(Long id);
    public AiAgentDesign selectByAgentIdAndVersion(Long agentId, Integer designVersion);
    public AiAgentDesign selectLatestByAgentId(Long agentId);
    public List<AiAgentDesign> selectList(AiAgentDesign entity);
    public int insert(AiAgentDesign entity);
    public int update(AiAgentDesign entity);
    public int deleteById(Long id);
    public int deleteByAgentId(Long agentId);

    /** 查询当前最大版本号 */
    public Integer selectMaxVersionByAgentId(Long agentId);
}
