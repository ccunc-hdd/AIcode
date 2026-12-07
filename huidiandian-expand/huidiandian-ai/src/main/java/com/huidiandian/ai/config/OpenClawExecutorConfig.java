package com.huidiandian.ai.config;

import java.util.concurrent.ThreadPoolExecutor;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import com.huidiandian.framework.config.MultiAppTaskDecorator;

/**
 * OpenClaw 任务专用有界线程池
 *
 * <p>「AI 静态转动态（OpenClaw）」每次执行耗时长（分钟级），使用独立线程池
 * 避免抢占页面优化等其他 AI 功能的 {@code lowcodeAgentExecutor} 线程；
 * 多人同时请求时，线程池大小与队列容量共同决定最大并发数（见 openclaw.executor 配置）。</p>
 *
 * @author huidiandian
 */
@Configuration
public class OpenClawExecutorConfig {

    @Autowired
    private OpenClawSkillConfig openClawSkillConfig;

    @Bean(name = "openclawExecutor")
    public ThreadPoolTaskExecutor openclawExecutor() {
        OpenClawSkillConfig.Executor config = openClawSkillConfig.getExecutor();
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(config.getCorePoolSize());
        executor.setMaxPoolSize(config.getMaxPoolSize());
        executor.setQueueCapacity(config.getQueueCapacity());
        executor.setKeepAliveSeconds(config.getKeepAliveSeconds());
        executor.setThreadNamePrefix("openclaw-");
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.AbortPolicy());
        executor.setTaskDecorator(new MultiAppTaskDecorator());
        executor.initialize();
        return executor;
    }
}
