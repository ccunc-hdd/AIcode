package com.huidiandian.ai.config;

import java.util.concurrent.ThreadPoolExecutor;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import com.huidiandian.framework.config.MultiAppTaskDecorator;

/**
 * 低代码 Agent 专用有界线程池
 *
 * @author huidiandian
 */
@Configuration
public class LowcodeAgentExecutorConfig {

    @Autowired
    private LowcodeAgentProperties agentProperties;

    @Bean(name = "lowcodeAgentExecutor")
    public ThreadPoolTaskExecutor lowcodeAgentExecutor() {
        LowcodeAgentProperties.Executor config = agentProperties.getExecutor();
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(config.getCorePoolSize());
        executor.setMaxPoolSize(config.getMaxPoolSize());
        executor.setQueueCapacity(config.getQueueCapacity());
        executor.setKeepAliveSeconds(config.getKeepAliveSeconds());
        executor.setThreadNamePrefix("lc-agent-");
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.AbortPolicy());
        executor.setTaskDecorator(new MultiAppTaskDecorator());
        executor.initialize();
        return executor;
    }
}
