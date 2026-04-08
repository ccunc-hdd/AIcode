package com.huidiandian.framework.config;

import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import org.springframework.data.redis.cache.RedisCache;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.cache.RedisCacheWriter;
import org.springframework.lang.Nullable;

/**
 * 自定义多应用 RedisCacheManager
 * 动态根据当前应用的 appKey 改变 cacheName，实现 Spring Cache (@Cacheable 等) 的多应用隔离
 */
public class MultiAppRedisCacheManager extends RedisCacheManager {

    public MultiAppRedisCacheManager(RedisCacheWriter cacheWriter, RedisCacheConfiguration defaultCacheConfiguration) {
        super(cacheWriter, defaultCacheConfiguration);
    }

    @Override
    protected RedisCache createRedisCache(String name, @Nullable RedisCacheConfiguration cacheConfig) {
        // 获取当前应用标识
        String appKey = DynamicDataSourceContextHolder.getDataSourceType();
        
        // 动态生成隔离后的 cache name
        String isolatedName = name;
        if (StringUtils.isNotEmpty(appKey) && !"master".equals(appKey)) {
            isolatedName = appKey + ":" + name;
        }
        
        return super.createRedisCache(isolatedName, cacheConfig);
    }
    
    @Override
    public org.springframework.cache.Cache getCache(String name) {
        // 重写 getCache 方法，每次获取 Cache 实例时都根据 appKey 动态调整 name
        String appKey = DynamicDataSourceContextHolder.getDataSourceType();
        String isolatedName = name;
        if (StringUtils.isNotEmpty(appKey) && !"master".equals(appKey)) {
            isolatedName = appKey + ":" + name;
        }
        return super.getCache(isolatedName);
    }
}
