package com.huidiandian.ai.mapper.agent;

import java.util.List;
import com.huidiandian.ai.domain.agent.AiAgentPageRel;

/**
 * 智能体页面关联Mapper接口
 *
 * @author huidiandian
 */
public interface AiAgentPageRelMapper {
    public AiAgentPageRel selectById(Long id);
    public List<AiAgentPageRel> selectByAgentId(Long agentId);
    public List<AiAgentPageRel> selectByPageId(Long pageId);
    public List<AiAgentPageRel> selectByPageCode(String pageCode);
    public List<AiAgentPageRel> selectList(AiAgentPageRel entity);
    public int insert(AiAgentPageRel entity);
    public int update(AiAgentPageRel entity);
    public int deleteById(Long id);
    public int deleteByAgentId(Long agentId);
    public int deleteByPageId(Long pageId);
}
