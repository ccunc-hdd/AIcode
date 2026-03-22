package com.huidiandian.lowcode.sync.mapper;

import java.util.List;
import com.huidiandian.lowcode.sync.domain.SysLcSyncConfig;

/**
 * 数据同步配置Mapper接口
 * 
 * @author huidiandian
 */
public interface SysLcSyncConfigMapper 
{
    /**
     * 查询数据同步配置
     * 
     * @param id 数据同步配置主键
     * @return 数据同步配置
     */
    public SysLcSyncConfig selectSysLcSyncConfigById(Long id);

    /**
     * 查询数据同步配置列表
     * 
     * @param sysLcSyncConfig 数据同步配置
     * @return 数据同步配置集合
     */
    public List<SysLcSyncConfig> selectSysLcSyncConfigList(SysLcSyncConfig sysLcSyncConfig);

    /**
     * 新增数据同步配置
     * 
     * @param sysLcSyncConfig 数据同步配置
     * @return 结果
     */
    public int insertSysLcSyncConfig(SysLcSyncConfig sysLcSyncConfig);

    /**
     * 修改数据同步配置
     * 
     * @param sysLcSyncConfig 数据同步配置
     * @return 结果
     */
    public int updateSysLcSyncConfig(SysLcSyncConfig sysLcSyncConfig);

    /**
     * 删除数据同步配置
     * 
     * @param id 数据同步配置主键
     * @return 结果
     */
    public int deleteSysLcSyncConfigById(Long id);

    /**
     * 批量删除数据同步配置
     * 
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteSysLcSyncConfigByIds(Long[] ids);
}
