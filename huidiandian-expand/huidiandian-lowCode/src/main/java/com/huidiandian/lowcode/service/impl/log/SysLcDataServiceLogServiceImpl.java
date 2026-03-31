package com.huidiandian.lowcode.service.impl.log;

import java.util.List;
import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.huidiandian.lowcode.mapper.log.SysLcDataServiceLogMapper;
import com.huidiandian.lowcode.domain.log.SysLcDataServiceLog;
import com.huidiandian.lowcode.service.log.ISysLcDataServiceLogService;

/**
 * 数据服务调用日志Service业务层处理
 */
@Service
public class SysLcDataServiceLogServiceImpl implements ISysLcDataServiceLogService {
    @Autowired
    private SysLcDataServiceLogMapper sysLcDataServiceLogMapper;

    @Override
    public SysLcDataServiceLog selectSysLcDataServiceLogById(Long id) {
        return sysLcDataServiceLogMapper.selectSysLcDataServiceLogById(id);
    }

    @Override
    public List<SysLcDataServiceLog> selectSysLcDataServiceLogList(SysLcDataServiceLog sysLcDataServiceLog) {
        return sysLcDataServiceLogMapper.selectSysLcDataServiceLogList(sysLcDataServiceLog);
    }

    @Override
    public int insertSysLcDataServiceLog(SysLcDataServiceLog sysLcDataServiceLog) {
        sysLcDataServiceLog.setId(IdUtils.getSnowflakeId());
        sysLcDataServiceLog.setCreateTime(DateUtils.getNowDate());
        return sysLcDataServiceLogMapper.insertSysLcDataServiceLog(sysLcDataServiceLog);
    }

    @Override
    public int deleteSysLcDataServiceLogByIds(Long[] ids) {
        return sysLcDataServiceLogMapper.deleteSysLcDataServiceLogByIds(ids);
    }
}
