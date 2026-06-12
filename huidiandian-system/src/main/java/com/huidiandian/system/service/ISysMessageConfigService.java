package com.huidiandian.system.service;

import java.util.List;
import com.huidiandian.system.domain.SysMessageConfig;

/**
 * 消息配置 服务层
 *
 * @author huidiandian
 */
public interface ISysMessageConfigService {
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
     * 查询消息模板列表（仅查询本人创建的模板）
     *
     * @param createBy 创建人（用户名）
     * @return 消息模板集合
     */
    public List<SysMessageConfig> selectTemplateList(String createBy);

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
     * 删除消息配置信息
     *
     * @param id 配置ID
     * @return 结果
     */
    public int deleteMessageConfigById(Long id);

    /**
     * 批量删除消息配置信息
     *
     * @param ids 需要删除的配置ID
     * @return 结果
     */
    public int deleteMessageConfigByIds(Long[] ids);

    /**
     * 校验配置名称是否唯一
     *
     * @param config 消息配置信息
     * @return 结果 true=唯一 false=不唯一
     */
    public boolean checkConfigNameUnique(SysMessageConfig config);
}