package com.huidiandian.system.service;

import com.huidiandian.system.domain.SysAppQuota;

/**
 * 微应用配额管理 Service 接口
 */
public interface ISysAppQuotaService {
    public SysAppQuota selectSysAppQuotaByAppId(Long appId);
    public int updateSysAppQuota(SysAppQuota quota);
}
