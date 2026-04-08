package com.huidiandian.system.mapper;

import com.huidiandian.system.domain.SysAppQuota;

public interface SysAppQuotaMapper {
    public int insertSysAppQuota(SysAppQuota quota);
    public int deleteSysAppQuotaByQuotaId(Long quotaId);
    public int deleteSysAppQuotaByQuotaIds(Long[] quotaIds);
    public int deleteSysAppQuotaByAppId(Long appId);
    public SysAppQuota selectSysAppQuotaByAppId(Long appId);
    public int updateSysAppQuota(SysAppQuota quota);
}
