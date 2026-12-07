package com.huidiandian.ai.service.agent;

import java.util.Map;

/**
 * R3 智能体合并回读 Service。
 *
 * @author huidiandian
 */
public interface IAgentFullService {

    /**
     * 一次请求返回一个智能体的全部状态（七表 + 构建历史 + octop 实况）。
     * 查询数 ≤ 8，禁止 N+1；octop 段不可达时降级返回 error，HTTP 仍 200。
     */
    Map<String, Object> getFull(Long agentId);
}
