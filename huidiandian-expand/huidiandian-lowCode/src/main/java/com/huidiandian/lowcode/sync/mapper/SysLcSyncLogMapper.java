package com.huidiandian.lowcode.sync.mapper;

import java.util.List;
import com.huidiandian.lowcode.sync.domain.SysLcSyncLog;

/**
 * 数据同步日志Mapper接口
 * 
 * @author huidiandian
 */
public interface SysLcSyncLogMapper 
{
    /**
     * 查询数据同步日志
     * 
     * @param id 数据同步日志主键
     * @return 数据同步日志
     */
    public SysLcSyncLog selectSysLcSyncLogById(Long id);

    /**
     * 查询数据同步日志列表
     * 
     * @param sysLcSyncLog 数据同步日志
     * @return 数据同步日志集合
     */
    public List<SysLcSyncLog> selectSysLcSyncLogList(SysLcSyncLog sysLcSyncLog);

    /**
     * 新增数据同步日志
     * 
     * @param sysLcSyncLog 数据同步日志
     * @return 结果
     */
    public int insertSysLcSyncLog(SysLcSyncLog sysLcSyncLog);

    /**
     * 批量删除数据同步日志
     * 
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteSysLcSyncLogByIds(Long[] ids);
}
