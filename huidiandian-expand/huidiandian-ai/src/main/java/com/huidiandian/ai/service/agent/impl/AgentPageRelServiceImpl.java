package com.huidiandian.ai.service.agent.impl;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import com.huidiandian.ai.client.OctopApiClient;
import com.huidiandian.ai.domain.agent.AiAgentInfo;
import com.huidiandian.ai.domain.agent.AiAgentPageRel;
import com.huidiandian.ai.mapper.agent.AiAgentInfoMapper;
import com.huidiandian.ai.mapper.agent.AiAgentPageRelMapper;
import com.huidiandian.ai.service.agent.IAgentPageRelService;
import com.huidiandian.common.utils.StringUtils;

/**
 * 智能体页面关联Service实现
 *
 * @author huidiandian
 */
@Service
public class AgentPageRelServiceImpl implements IAgentPageRelService {

    private static final Logger log = LoggerFactory.getLogger(AgentPageRelServiceImpl.class);

    @Autowired
    private AiAgentPageRelMapper pageRelMapper;

    @Autowired
    private AiAgentInfoMapper agentInfoMapper;

    @Autowired
    private OctopApiClient octopClient;

    @Override
    public AiAgentPageRel selectById(Long id) {
        return pageRelMapper.selectById(id);
    }

    @Override
    public List<AiAgentPageRel> selectEnabledByPageId(Long pageId) {
        // Mapper.xml selectByPageId 已内置 enabled='1' 过滤
        return fillEmbedUrl(pageRelMapper.selectByPageId(pageId));
    }

    @Override
    public List<AiAgentPageRel> selectEnabledByPageCode(String pageCode) {
        return fillEmbedUrl(pageRelMapper.selectByPageCode(pageCode));
    }

    /**
     * 按平台 octop.base-url 为每条关联生成 OCTOP 对话页地址，避免前端自行拼接服务地址。
     * 智能体未构建（slug 为空）时下发空串。
     */
    private List<AiAgentPageRel> fillEmbedUrl(List<AiAgentPageRel> list) {
        if (list == null) {
            return null;
        }
        for (AiAgentPageRel rel : list) {
            AiAgentInfo agent = null;
            if (rel.getAgentId() != null) {
                try {
                    agent = agentInfoMapper.selectAiAgentInfoById(rel.getAgentId());
                } catch (DataAccessException e) {
                    // 历史子库可能缺少 octop_agent_slug 列，不阻断悬浮按钮渲染
                    log.warn("查询智能体信息失败，embedUrl 置空，agentId={}", rel.getAgentId(), e);
                }
            }
            String slug = agent == null ? null : agent.getOctopAgentSlug();
            rel.setEmbedUrl(StringUtils.isEmpty(slug) ? "" : octopClient.buildAgentUrl(slug));
        }
        return list;
    }

    @Override
    public List<AiAgentPageRel> selectByAgentId(Long agentId) {
        return pageRelMapper.selectByAgentId(agentId);
    }

    @Override
    public List<AiAgentPageRel> selectByPageId(Long pageId) {
        return pageRelMapper.selectByPageId(pageId);
    }

    @Override
    public int insert(AiAgentPageRel entity) {
        if (entity.getEnabled() == null) entity.setEnabled("1");
        return pageRelMapper.insert(entity);
    }

    @Override
    public int update(AiAgentPageRel entity) {
        return pageRelMapper.update(entity);
    }

    @Override
    public int deleteById(Long id) {
        return pageRelMapper.deleteById(id);
    }

    @Override
    public int deleteByAgentId(Long agentId) {
        return pageRelMapper.deleteByAgentId(agentId);
    }

    @Override
    public int deleteByPageId(Long pageId) {
        return pageRelMapper.deleteByPageId(pageId);
    }
}
