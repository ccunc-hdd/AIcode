package com.huidiandian.lowcode.service.log;

import java.util.List;
import com.huidiandian.lowcode.domain.log.SysLcDataServiceLog;

/**
 * 数据服务调用日志Service接口
 */
public interface ISysLcDataServiceLogService {
    /**
     * 查询数据服务调用日志
     */
    public SysLcDataServiceLog selectSysLcDataServiceLogById(Long id);

    /**
     * 查询数据服务调用日志列表
     */
    public List<SysLcDataServiceLog> selectSysLcDataServiceLogList(SysLcDataServiceLog sysLcDataServiceLog);

    /**
     * 新增数据服务调用日志
     */
    public int insertSysLcDataServiceLog(SysLcDataServiceLog sysLcDataServiceLog);

    /**
     * 批量删除数据服务调用日志
     */
    public int deleteSysLcDataServiceLogByIds(Long[] ids);
}
