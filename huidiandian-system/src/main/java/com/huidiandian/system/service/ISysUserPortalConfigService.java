package com.huidiandian.system.service;

import com.huidiandian.system.domain.SysUserPortalConfig;

/**
 * 用户门户个性化配置 服务层
 * 
 * @author huidiandian
 */
public interface ISysUserPortalConfigService
{
    /**
     * 根据用户ID查询配置
     * 
     * @param userId 用户ID
     * @return 门户配置
     */
    public SysUserPortalConfig selectByUserId(Long userId);

    /**
     * 保存配置（自动判断新增或更新）
     * 
     * @param config 门户配置
     * @return 结果
     */
    public int save(SysUserPortalConfig config);
}
