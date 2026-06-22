package com.huidiandian.ai.service.impl;

import java.util.List;
import com.huidiandian.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.huidiandian.ai.mapper.AiModelConfigMapper;
import com.huidiandian.ai.domain.AiModelConfig;
import com.huidiandian.ai.service.IAiModelConfigService;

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
    @Transactional
    public int insertAiModelConfig(AiModelConfig aiModelConfig)
    {
        aiModelConfig.setCreateTime(DateUtils.getNowDate());
        if ("0".equals(aiModelConfig.getIsDefault())) {
            aiModelConfigMapper.updateOtherDefaultToNonDefault(null);
        }
        if ("0".equals(aiModelConfig.getStatus())) {
            aiModelConfigMapper.updateOtherStatusToDisabled(null);
        }
        return aiModelConfigMapper.insertAiModelConfig(aiModelConfig);
    }

    /**
     * 修改大模型配置
     * 
     * @param aiModelConfig 大模型配置
     * @return 结果
     */
    @Override
    @Transactional
    public int updateAiModelConfig(AiModelConfig aiModelConfig)
    {
        aiModelConfig.setUpdateTime(DateUtils.getNowDate());
        if ("0".equals(aiModelConfig.getIsDefault())) {
            aiModelConfigMapper.updateOtherDefaultToNonDefault(aiModelConfig.getId());
        }
        if ("0".equals(aiModelConfig.getStatus())) {
            aiModelConfigMapper.updateOtherStatusToDisabled(aiModelConfig.getId());
        }
        return aiModelConfigMapper.updateAiModelConfig(aiModelConfig);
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
        return aiModelConfigMapper.deleteAiModelConfigByIds(ids);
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
        return aiModelConfigMapper.deleteAiModelConfigById(id);
    }

    /**
     * 获取默认且启用的模型配置
     *
     * @return 大模型配置
     */
    @Override
    public AiModelConfig selectDefaultConfig()
    {
        return aiModelConfigMapper.selectDefaultConfig();
    }
}
