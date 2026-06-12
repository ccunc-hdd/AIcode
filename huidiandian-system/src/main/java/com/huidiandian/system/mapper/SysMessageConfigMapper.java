package com.huidiandian.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.huidiandian.system.domain.SysMessageConfig;

/**
 * 消息配置表 数据层
 *
 * @author huidiandian
 */
public interface SysMessageConfigMapper {
    /**
     * 查询消息配置信息
     *
     * @param id 配置ID
     * @return 消息配置信息
     */
    public SysMessageConfig selectMessageConfigById(Long id);

    /**
     * 查询消息配置列表
     *
     * @param config 消息配置信息
     * @return 消息配置集合
     */
    public List<SysMessageConfig> selectMessageConfigList(SysMessageConfig config);

    /**
     * 查询消息模板列表（template_content 不为空、状态正常且为本人创建）
     *
     * @param createBy 创建人
     * @return 消息模板集合
     */
    public List<SysMessageConfig> selectTemplateList(@Param("createBy") String createBy);

    /**
     * 根据配置键名查询配置
     *
     * @param configKey 配置键名
     * @return 消息配置
     */
    public SysMessageConfig selectMessageConfigByKey(String configKey);

    /**
     * 新增消息配置
     *
     * @param config 消息配置信息
     * @return 结果
     */
    public int insertMessageConfig(SysMessageConfig config);

    /**
     * 修改消息配置
     *
     * @param config 消息配置信息
     * @return 结果
     */
    public int updateMessageConfig(SysMessageConfig config);

    /**
     * 删除消息配置
     *
     * @param id 配置ID
     * @return 结果
     */
    public int deleteMessageConfigById(Long id);

    /**
     * 批量删除消息配置
     *
     * @param ids 需要删除的配置ID
     * @return 结果
     */
    public int deleteMessageConfigByIds(Long[] ids);

    /**
     * 校验配置名称是否唯一（同一用户下唯一）
     *
     * @param configName 配置名称
     * @param configType 配置类型
     * @param createBy 创建人
     * @return 消息配置信息
     */
    public SysMessageConfig checkConfigNameUnique(@Param("configName") String configName, @Param("configType") String configType, @Param("createBy") String createBy);
}