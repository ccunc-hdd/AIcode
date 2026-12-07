package com.huidiandian.ai.service.lowcode;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.huidiandian.ai.config.LowcodeAgentProperties;

/**
 * Agent 流水线自纠错重试次数（可配置）
 */
@Component
public class LowcodeAgentRetryPolicy {

    @Autowired
    private LowcodeAgentProperties agentProperties;

    public int getMaxRetry() {
        return agentProperties.getLlm().getMaxRetry();
    }
}
