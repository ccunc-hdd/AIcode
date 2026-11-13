package com.huidiandian.ai.service.agent.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.huidiandian.ai.domain.agent.AiAgentPageRel;
import com.huidiandian.ai.mapper.agent.AiAgentPageRelMapper;
import com.huidiandian.ai.service.agent.IAgentPageRelService;

/**
 * 智能体页面关联Service实现
 *
 * @author huidiandian
 */
@Service
public class AgentPageRelServiceImpl implements IAgentPageRelService {

    @Autowired
    private AiAgentPageRelMapper pageRelMapper;

    @Override
    public AiAgentPageRel selectById(Long id) {
        return pageRelMapper.selectById(id);
    }

    @Override
    public List<AiAgentPageRel> selectEnabledByPageId(Long pageId) {
        // Mapper.xml selectByPageId 已内置 enabled='1' 过滤
        return pageRelMapper.selectByPageId(pageId);
    }

    @Override
    public List<AiAgentPageRel> selectEnabledByPageCode(String pageCode) {
        return pageRelMapper.selectByPageCode(pageCode);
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
