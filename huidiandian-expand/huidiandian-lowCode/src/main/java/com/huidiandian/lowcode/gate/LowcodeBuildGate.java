package com.huidiandian.lowcode.gate;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.huidiandian.framework.agent.LowcodeConcurrencyGate;

/**
 * Vite 页面编译并发闸门
 *
 * @author huidiandian
 */
@Component
public class LowcodeBuildGate {

    private static final String BUILD_RESOURCE_KEY = "lc:agent:build:inflight";

    @Value("${huidiandian.agent.build.max-concurrent:2}")
    private int maxConcurrent;

    @Value("${huidiandian.agent.build.max-wait-seconds:180}")
    private int maxWaitSeconds;

    @Autowired
    private LowcodeConcurrencyGate concurrencyGate;

    public void acquire() {
        concurrencyGate.acquire(BUILD_RESOURCE_KEY, maxConcurrent, maxWaitSeconds);
    }

    public void release() {
        concurrencyGate.release(BUILD_RESOURCE_KEY);
    }
}
