package com.huidiandian.lowcode.sync.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.huidiandian.lowcode.sync.domain.SysLcSyncLog;
import com.huidiandian.lowcode.sync.mapper.SysLcSyncLogMapper;
import com.huidiandian.lowcode.sync.service.ISysLcSyncLogService;

/**
 * 数据同步日志Service业务层处理
 * 
 * @author huidiandian
 */
@Service
public class SysLcSyncLogServiceImpl implements ISysLcSyncLogService 
{
    @Autowired
    private SysLcSyncLogMapper sysLcSyncLogMapper;

    @Override
    public SysLcSyncLog selectSysLcSyncLogById(Long id)
    {
        return sysLcSyncLogMapper.selectSysLcSyncLogById(id);
    }

    @Override
    public List<SysLcSyncLog> selectSysLcSyncLogList(SysLcSyncLog sysLcSyncLog)
    {
        return sysLcSyncLogMapper.selectSysLcSyncLogList(sysLcSyncLog);
    }

    @Override
    public int deleteSysLcSyncLogByIds(Long[] ids)
    {
        return sysLcSyncLogMapper.deleteSysLcSyncLogByIds(ids);
    }
}
