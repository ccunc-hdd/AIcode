package com.huidiandian.ai.service.agent;

import java.util.List;
import com.huidiandian.ai.domain.agent.AiAgentInfo;

/**
 * 智能体核心Service接口
 *
 * @author huidiandian
 */
public interface IAgentService {

    /** 查询智能体列表（不分页，分页在Controller处理） */
    List<AiAgentInfo> selectList(AiAgentInfo query);

    /** 按ID查询 */
    AiAgentInfo selectById(Long id);

    /** 按agentCode查询 */
    AiAgentInfo selectByCode(String agentCode);

    /** 按页面ID查询可伴随时调用的智能体列表 */
    List<AiAgentInfo> selectByPageId(Long pageId);

    /** 新增智能体 */
    int insert(AiAgentInfo entity);

    /** 修改智能体 */
    int update(AiAgentInfo entity);

    /** 删除智能体（级联删除关联数据） */
    int deleteById(Long id);

    /** 批量删除 */
    int deleteByIds(Long[] ids);

    /** 更新OCTOP关联信息 */
    int updateOctopInfo(Long id, Long octopAgentId, String octopAgentSlug, String status);
}
