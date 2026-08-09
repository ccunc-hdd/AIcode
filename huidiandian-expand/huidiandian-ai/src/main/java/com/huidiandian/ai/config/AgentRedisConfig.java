package com.huidiandian.ai.config;

import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisPassword;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import com.huidiandian.framework.config.FastJson2JsonRedisSerializer;

/**
 * AI Agent 专用 Redis（端口 6380，与业务 Redis 物理隔离）
 * <p>
 * 连接工厂刻意不注册为 Bean：Spring Boot 的 Redis 自动配置带
 * {@code @ConditionalOnMissingBean(RedisConnectionFactory.class)}，
 * 一旦容器中出现第二个 RedisConnectionFactory，业务 Redis 将失去自动配置
 * （连接池、哨兵、超时等）。因此此处自行创建并在容器销毁时释放。
 *
 * @author huidiandian
 */
@Configuration
public class AgentRedisConfig implements DisposableBean {

    @Value("${agent.redis.host:localhost}")
    private String host;

    @Value("${agent.redis.port:6380}")
    private int port;

    @Value("${agent.redis.password:}")
    private String password;

    @Value("${agent.redis.database:0}")
    private int database;

    private LettuceConnectionFactory connectionFactory;

    @Bean(name = "agentRedisTemplate")
    public RedisTemplate<String, Object> agentRedisTemplate() {
        RedisStandaloneConfiguration config = new RedisStandaloneConfiguration(host, port);
        config.setDatabase(database);
        if (password != null && !password.isEmpty()) {
            config.setPassword(RedisPassword.of(password));
        }
        connectionFactory = new LettuceConnectionFactory(config);
        connectionFactory.afterPropertiesSet();

        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        template.setKeySerializer(new StringRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());
        FastJson2JsonRedisSerializer<Object> valueSerializer = new FastJson2JsonRedisSerializer<>(Object.class);
        template.setValueSerializer(valueSerializer);
        template.setHashValueSerializer(valueSerializer);
        template.afterPropertiesSet();
        return template;
    }

    @Override
    public void destroy() {
        if (connectionFactory != null) {
            connectionFactory.destroy();
        }
    }
}
