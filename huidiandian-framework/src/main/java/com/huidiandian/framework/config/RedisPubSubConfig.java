package com.huidiandian.framework.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import com.huidiandian.framework.datasource.DatasourceSyncSubscriber;

/**
 * Redis 发布订阅消息监听器配置
 * 用于接收全集群数据源同步广播
 * 
 * @author huidiandian
 */
@Configuration
public class RedisPubSubConfig {

    public static final String SYNC_CHANNEL = "topic:datasource:sync";

    @Autowired
    private DatasourceSyncSubscriber datasourceSyncSubscriber;

    @Bean
    public RedisMessageListenerContainer datasourceSyncListenerContainer(RedisConnectionFactory connectionFactory) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        container.addMessageListener(datasourceSyncSubscriber, new ChannelTopic(SYNC_CHANNEL));
        return container;
    }
}
