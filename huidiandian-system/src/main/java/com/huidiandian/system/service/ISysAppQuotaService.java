package com.huidiandian.system.service;

import com.huidiandian.system.domain.SysAppQuota;

/**
 * 微应用配额管理 Service 接口
 * 
 * @author huidiandian
 */
public interface ISysAppQuotaService {
    /**
     * 根据应用ID查询应用配额
     * 
     * @param appId 应用ID
     * @return 应用配额信息
     */
    public SysAppQuota selectSysAppQuotaByAppId(Long appId);

    /**
     * 更新应用配额
     * 
     * @param quota 应用配额信息
     * @return 结果
     */
    public int updateSysAppQuota(SysAppQuota quota);
}
