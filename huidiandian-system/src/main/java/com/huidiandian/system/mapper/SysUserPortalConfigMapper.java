package com.huidiandian.system.mapper;

import com.huidiandian.system.domain.SysUserPortalConfig;

/**
 * 用户门户个性化配置 数据层
 * 
 * @author huidiandian
 */
public interface SysUserPortalConfigMapper
{
    /**
     * 根据用户ID查询配置
     * 
     * @param userId 用户ID
     * @return 门户配置
     */
    public SysUserPortalConfig selectByUserId(Long userId);

    /**
     * 新增配置
     * 
     * @param config 门户配置
     * @return 结果
     */
    public int insert(SysUserPortalConfig config);

    /**
     * 修改配置
     * 
     * @param config 门户配置
     * @return 结果
     */
    public int update(SysUserPortalConfig config);

    /**
     * 删除用户配置
     * 
     * @param userId 用户ID
     * @return 结果
     */
    public int deleteByUserId(Long userId);
}
