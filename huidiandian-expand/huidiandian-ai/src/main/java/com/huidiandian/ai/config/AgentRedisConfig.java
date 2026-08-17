package com.huidiandian.ai.config;

import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisPassword;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisOperations;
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
        RedisConnectionFactory factory = getConnectionFactory();
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(factory);
        template.setKeySerializer(new StringRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());
        FastJson2JsonRedisSerializer<Object> valueSerializer = new FastJson2JsonRedisSerializer<>(Object.class);
        template.setValueSerializer(valueSerializer);
        template.setHashValueSerializer(valueSerializer);
        template.afterPropertiesSet();
        return template;
    }

    /**
     * 页面锁 Lua 脚本专用：ARGV 必须使用纯字符串序列化。
     * <p>
     * 对象模板会将参数序列化为 JSON，导致 Lua 中的数值转换和锁值比较失败。
     * 声明为 {@link RedisOperations} 而非 {@link RedisTemplate}，避免与业务侧
     * {@code stringRedisTemplate} 在按 {@code RedisTemplate<String, String>} 注入时冲突
     * （例如 {@code CacheController}）。
     */
    @Bean(name = "agentStringRedisTemplate")
    public RedisOperations<String, String> agentStringRedisTemplate() {
        StringRedisSerializer stringSerializer = new StringRedisSerializer();
        RedisTemplate<String, String> template = new RedisTemplate<>();
        template.setConnectionFactory(getConnectionFactory());
        template.setKeySerializer(stringSerializer);
        template.setValueSerializer(stringSerializer);
        template.setHashKeySerializer(stringSerializer);
        template.setHashValueSerializer(stringSerializer);
        template.afterPropertiesSet();
        return template;
    }

    private synchronized LettuceConnectionFactory getConnectionFactory() {
        if (connectionFactory != null) {
            return connectionFactory;
        }
        RedisStandaloneConfiguration config = new RedisStandaloneConfiguration(host, port);
        config.setDatabase(database);
        if (password != null && !password.isEmpty()) {
            config.setPassword(RedisPassword.of(password));
        }
        connectionFactory = new LettuceConnectionFactory(config);
        connectionFactory.afterPropertiesSet();
        return connectionFactory;
    }

    @Override
    public void destroy() {
        if (connectionFactory != null) {
            connectionFactory.destroy();
        }
    }
}
