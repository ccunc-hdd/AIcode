package com.huidiandian.ai.mapper.agent;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.huidiandian.ai.domain.agent.AiAgentInfo;

/**
 * 智能体主表Mapper接口
 *
 * @author huidiandian
 */
public interface AiAgentInfoMapper {

    public AiAgentInfo selectAiAgentInfoById(Long id);

    public List<AiAgentInfo> selectAiAgentInfoList(AiAgentInfo aiAgentInfo);

    public int insertAiAgentInfo(AiAgentInfo aiAgentInfo);

    public int updateAiAgentInfo(AiAgentInfo aiAgentInfo);

    public int deleteAiAgentInfoById(Long id);

    public int deleteAiAgentInfoByIds(Long[] ids);

    /** 按应用和子系统查询 */
    public List<AiAgentInfo> selectByAppAndSubsystem(
        @Param("appId") Long appId,
        @Param("subsystemId") Long subsystemId
    );

    /** 按页面ID查询关联的启用中智能体 */
    public List<AiAgentInfo> selectByPageId(@Param("pageId") Long pageId);

    /** 按agentCode查询 */
    public AiAgentInfo selectByAgentCode(@Param("agentCode") String agentCode);

    /** 查询所有已构建（有 octopAgentSlug）的智能体，用于监测轮询 */
    public List<AiAgentInfo> selectBuiltAgents();

    /** 更新OCTOP关联信息 */
    public int updateOctopInfo(
        @Param("id") Long id,
        @Param("octopAgentId") Long octopAgentId,
        @Param("octopAgentSlug") String octopAgentSlug,
        @Param("status") String status
    );
}
