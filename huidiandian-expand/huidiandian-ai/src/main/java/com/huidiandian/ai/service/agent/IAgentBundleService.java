package com.huidiandian.ai.service.agent;

import com.huidiandian.ai.domain.dto.agent.AgentBundleRequest;
import com.huidiandian.ai.domain.dto.agent.AgentBundleResponse;

/**
 * R1 智能体批量落库 Service。
 *
 * @author huidiandian
 */
public interface IAgentBundleService {

    /**
     * 一次事务提交一个智能体的全部落库内容，成功后按需触发构建并在响应中直接返回构建结果。
     */
    AgentBundleResponse bundle(AgentBundleRequest request);
}
