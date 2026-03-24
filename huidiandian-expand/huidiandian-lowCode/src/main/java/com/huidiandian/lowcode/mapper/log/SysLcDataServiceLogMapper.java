package com.huidiandian.lowcode.mapper.log;

import java.util.List;
import com.huidiandian.lowcode.domain.log.SysLcDataServiceLog;

/**
 * 数据服务调用日志Mapper接口
 */
public interface SysLcDataServiceLogMapper {
    /**
     * 查询数据服务调用日志
     * 
     * @param id 数据服务调用日志主键
     * @return 数据服务调用日志
     */
    public SysLcDataServiceLog selectSysLcDataServiceLogById(Long id);

    /**
     * 查询数据服务调用日志列表
     * 
     * @param sysLcDataServiceLog 数据服务调用日志
     * @return 数据服务调用日志集合
     */
    public List<SysLcDataServiceLog> selectSysLcDataServiceLogList(SysLcDataServiceLog sysLcDataServiceLog);

    /**
     * 新增数据服务调用日志
     * 
     * @param sysLcDataServiceLog 数据服务调用日志
     * @return 结果
     */
    public int insertSysLcDataServiceLog(SysLcDataServiceLog sysLcDataServiceLog);

    /**
     * 批量删除数据服务调用日志
     * 
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteSysLcDataServiceLogByIds(Long[] ids);
}
