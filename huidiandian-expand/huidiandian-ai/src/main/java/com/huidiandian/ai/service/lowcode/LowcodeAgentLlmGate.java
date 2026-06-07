package com.huidiandian.ai.service.lowcode;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.huidiandian.ai.config.LowcodeAgentProperties;
import com.huidiandian.framework.agent.LowcodeConcurrencyGate;

/**
 * Agent 大模型调用并发闸门
 *
 * @author huidiandian
 */
@Component
public class LowcodeAgentLlmGate {

    private static final String LLM_RESOURCE_KEY = "lc:agent:llm:inflight";

    @Autowired
    private LowcodeAgentProperties agentProperties;

    @Autowired
    private LowcodeConcurrencyGate concurrencyGate;

    public void acquire() {
        LowcodeAgentProperties.Llm llm = agentProperties.getLlm();
        concurrencyGate.acquire(LLM_RESOURCE_KEY, llm.getMaxConcurrent(), llm.getMaxWaitSeconds());
    }

    public void release() {
        concurrencyGate.release(LLM_RESOURCE_KEY);
    }
}
