package com.huidiandian.ai.service.impl;

import java.util.List;
import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.huidiandian.ai.mapper.AiModelConfigMapper;
import com.huidiandian.ai.domain.AiModelConfig;
import com.huidiandian.ai.service.IAiModelConfigService;
import com.huidiandian.common.constant.CacheConstants;
import com.huidiandian.common.core.redis.RedisCache;

/**
 * 大模型配置Service业务层处理
 * 
 * @author huidiandian
 */
@Service
public class AiModelConfigServiceImpl implements IAiModelConfigService 
{
    @Autowired
    private AiModelConfigMapper aiModelConfigMapper;

    @Autowired
    private RedisCache redisCache;

    /**
     * 查询大模型配置
     * 
     * @param id 大模型配置主键
     * @return 大模型配置
     */
    @Override
    public AiModelConfig selectAiModelConfigById(Long id)
    {
        return aiModelConfigMapper.selectAiModelConfigById(id);
    }

    /**
     * 查询大模型配置列表
     * 
     * @param aiModelConfig 大模型配置
     * @return 大模型配置
     */
    @Override
    public List<AiModelConfig> selectAiModelConfigList(AiModelConfig aiModelConfig)
    {
        return aiModelConfigMapper.selectAiModelConfigList(aiModelConfig);
    }

    /**
     * 新增大模型配置
     * 
     * @param aiModelConfig 大模型配置
     * @return 结果
     */
    @Override
    public int insertAiModelConfig(AiModelConfig aiModelConfig)
    {
        aiModelConfig.setId(IdUtils.getSnowflakeId());
        aiModelConfig.setCreateTime(DateUtils.getNowDate());
        int rows = aiModelConfigMapper.insertAiModelConfig(aiModelConfig);
        // 如果设置为默认模型，则取消其他默认标识
        if ("0".equals(aiModelConfig.getIsDefault())) {
            aiModelConfigMapper.updateOtherDefaultToNonDefault(aiModelConfig.getId());
            // 清除缓存
            redisCache.deleteObject(getCacheKey("default"));
        }
        return rows;
    }

    /**
     * 修改大模型配置
     * 
     * @param aiModelConfig 大模型配置
     * @return 结果
     */
    @Override
    public int updateAiModelConfig(AiModelConfig aiModelConfig)
    {
        aiModelConfig.setUpdateTime(DateUtils.getNowDate());
        int rows = aiModelConfigMapper.updateAiModelConfig(aiModelConfig);
        // 如果设置为默认模型，则取消其他默认标识
        if ("0".equals(aiModelConfig.getIsDefault())) {
            aiModelConfigMapper.updateOtherDefaultToNonDefault(aiModelConfig.getId());
        }
        // 无论是否默认，统一清除默认配置缓存，防止脏数据
        redisCache.deleteObject(getCacheKey("default"));
        return rows;
    }

    /**
     * 批量删除大模型配置
     * 
     * @param ids 需要删除的大模型配置主键
     * @return 结果
     */
    @Override
    public int deleteAiModelConfigByIds(Long[] ids)
    {
        int rows = aiModelConfigMapper.deleteAiModelConfigByIds(ids);
        if (rows > 0) {
            redisCache.deleteObject(getCacheKey("default"));
        }
        return rows;
    }

    /**
     * 删除大模型配置信息
     * 
     * @param id 大模型配置主键
     * @return 结果
     */
    @Override
    public int deleteAiModelConfigById(Long id)
    {
        int rows = aiModelConfigMapper.deleteAiModelConfigById(id);
        if (rows > 0) {
            redisCache.deleteObject(getCacheKey("default"));
        }
        return rows;
    }

    @Override
    public AiModelConfig getDefaultConfig() {
        String cacheKey = getCacheKey("default");
        AiModelConfig config = redisCache.getCacheObject(cacheKey);
        if (config == null) {
            config = aiModelConfigMapper.selectDefaultConfig();
            if (config != null) {
                redisCache.setCacheObject(cacheKey, config);
            }
        }
        return config;
    }

    /**
     * 获取缓存key
     * 
     * @param configKey 参数键
     * @return 缓存键key
     */
    private String getCacheKey(String configKey)
    {
        return CacheConstants.AI_CONFIG_KEY + configKey;
    }
}
