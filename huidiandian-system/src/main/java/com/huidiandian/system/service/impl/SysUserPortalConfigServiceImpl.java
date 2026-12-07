package com.huidiandian.system.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.huidiandian.common.constant.CacheConstants;
import com.huidiandian.common.core.redis.RedisCache;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.system.domain.SysUserPortalConfig;
import com.huidiandian.system.mapper.SysUserPortalConfigMapper;
import com.huidiandian.system.service.ISysUserPortalConfigService;

import java.util.concurrent.TimeUnit;

/**
 * 用户门户个性化配置 服务层实现
 * 
 * @author huidiandian
 */
@Service
public class SysUserPortalConfigServiceImpl implements ISysUserPortalConfigService
{
    @Autowired
    private SysUserPortalConfigMapper portalConfigMapper;

    @Autowired
    private RedisCache redisCache;

    /**
     * 构建缓存 key
     */
    private String getCacheKey(Long userId)
    {
        return CacheConstants.SYS_PORTAL_CONFIG_KEY + userId;
    }

    @Override
    public SysUserPortalConfig selectByUserId(Long userId)
    {
        // 先从缓存获取
        SysUserPortalConfig config = redisCache.getCacheObject(getCacheKey(userId));
        if (config != null)
        {
            return config;
        }
        // 缓存未命中，查询数据库
        config = portalConfigMapper.selectByUserId(userId);
        if (config != null)
        {
            redisCache.setCacheObject(getCacheKey(userId), config, 3600, TimeUnit.SECONDS);
        }
        return config;
    }

    @Override
    public int save(SysUserPortalConfig config)
    {
        SysUserPortalConfig existing = portalConfigMapper.selectByUserId(config.getUserId());
        int result;
        if (existing != null)
        {
            config.setId(existing.getId());
            result = portalConfigMapper.update(config);
        }
        else
        {
            config.setId(IdUtils.getSnowflakeId());
            result = portalConfigMapper.insert(config);
        }
        // 保存成功后清除缓存，下次查询重新加载
        if (result > 0)
        {
            redisCache.deleteObject(getCacheKey(config.getUserId()));
        }
        return result;
    }
}
