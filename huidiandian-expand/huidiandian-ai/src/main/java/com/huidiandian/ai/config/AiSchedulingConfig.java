package com.huidiandian.ai.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * AI 模块定时任务开关
 *
 * 生产环境默认启用。若要临时关闭所有定时任务：
 *   huidiandian.scheduling.agent-monitor.enabled=false
 *
 * @author huidiandian
 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(prefix = "huidiandian.scheduling.agent-monitor", name = "enabled", havingValue = "true", matchIfMissing = true)
public class AiSchedulingConfig {
}
