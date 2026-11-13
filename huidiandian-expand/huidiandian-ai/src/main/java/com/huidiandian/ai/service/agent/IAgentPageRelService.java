package com.huidiandian.ai.service.agent;

import java.util.List;
import com.huidiandian.ai.domain.agent.AiAgentPageRel;

/**
 * 智能体页面关联Service接口（伴随时调用使用）
 *
 * @author huidiandian
 */
public interface IAgentPageRelService {

    /** 按主键查询 */
    AiAgentPageRel selectById(Long id);

    /** 查询页面可用的智能体关联（enabled=1） */
    List<AiAgentPageRel> selectEnabledByPageId(Long pageId);

    /** 按页面编码查询页面可用的智能体关联（enabled=1，伴随时调用） */
    List<AiAgentPageRel> selectEnabledByPageCode(String pageCode);

    List<AiAgentPageRel> selectByAgentId(Long agentId);
    List<AiAgentPageRel> selectByPageId(Long pageId);
    int insert(AiAgentPageRel entity);
    int update(AiAgentPageRel entity);
    int deleteById(Long id);
    int deleteByAgentId(Long agentId);
    int deleteByPageId(Long pageId);
}
