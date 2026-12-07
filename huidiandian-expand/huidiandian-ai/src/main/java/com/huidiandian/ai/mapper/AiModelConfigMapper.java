package com.huidiandian.ai.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.huidiandian.ai.domain.AiModelConfig;

/**
 * 大模型配置Mapper接口
 * 
 * @author huidiandian
 */
public interface AiModelConfigMapper 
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
     * 删除大模型配置
     * 
     * @param id 大模型配置主键
     * @return 结果
     */
    public int deleteAiModelConfigById(Long id);

    /**
     * 批量删除大模型配置
     * 
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteAiModelConfigByIds(Long[] ids);

    /**
     * 获取默认的大模型配置
     * 
     * @return 大模型配置
     */
    public AiModelConfig selectDefaultConfig();

    /**
     * 清除除指定ID之外的其他默认标识
     * 
     * @param excludeId 排除的ID
     * @return 结果
     */
    public int updateOtherDefaultToNonDefault(@Param("excludeId") Long excludeId);

    /**
     * 将除指定ID之外的其他大模型状态置为停用 (1)
     * 
     * @param excludeId 排除的ID
     * @return 结果
     */
    public int updateOtherStatusToDisabled(@Param("excludeId") Long excludeId);
}
