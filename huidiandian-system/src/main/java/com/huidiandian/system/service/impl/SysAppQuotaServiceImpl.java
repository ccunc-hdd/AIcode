package com.huidiandian.system.service.impl;

import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.system.domain.SysAppQuota;
import com.huidiandian.system.mapper.SysAppQuotaMapper;
import com.huidiandian.system.service.ISysAppQuotaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Date;

/**
 * 微应用配额管理 Service 实现类
 */
@Service
public class SysAppQuotaServiceImpl implements ISysAppQuotaService {

    @Autowired
    private SysAppQuotaMapper quotaMapper;

    @Override
    public SysAppQuota selectSysAppQuotaByAppId(Long appId) {
        return quotaMapper.selectSysAppQuotaByAppId(appId);
    }

    @Override
    public int updateSysAppQuota(SysAppQuota quota) {
        quota.setUpdateBy(SecurityUtils.getUsername());
        quota.setUpdateTime(new Date());
        return quotaMapper.updateSysAppQuota(quota);
    }
}
