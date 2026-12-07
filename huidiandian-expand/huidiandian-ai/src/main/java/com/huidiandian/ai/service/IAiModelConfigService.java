package com.huidiandian.ai.service;

import java.util.List;
import com.huidiandian.ai.domain.AiModelConfig;

/**
 * 大模型配置Service接口
 * 
 * @author huidiandian
 */
public interface IAiModelConfigService 
{
    /**
     * 查询大模型配置
     * 
     * @param id 大模型配置主键
     * @return 大模型配置
     */
    public AiModelConfig selectAiModelConfigById(Long id);

    /**
     * 查询大模型配置列表
     * 
     * @param aiModelConfig 大模型配置
     * @return 大模型配置集合
     */
    public List<AiModelConfig> selectAiModelConfigList(AiModelConfig aiModelConfig);

    /**
     * 新增大模型配置
     * 
     * @param aiModelConfig 大模型配置
     * @return 结果
     */
    public int insertAiModelConfig(AiModelConfig aiModelConfig);

    /**
     * 修改大模型配置
     * 
     * @param aiModelConfig 大模型配置
     * @return 结果
     */
    public int updateAiModelConfig(AiModelConfig aiModelConfig);

    /**
     * 批量删除大模型配置
     * 
     * @param ids 需要删除的大模型配置主键集合
     * @return 结果
     */
    public int deleteAiModelConfigByIds(Long[] ids);

    /**
     * 删除大模型配置信息
     * 
     * @param id 大模型配置主键
     * @return 结果
     */
    public int deleteAiModelConfigById(Long id);

    /**
     * 获取默认且启用的模型配置
     *
     * @return 大模型配置
     */
    public AiModelConfig selectDefaultConfig();
}
