package com.huidiandian.system.domain;

import com.huidiandian.common.core.domain.BaseEntity;

/**
 * 用户门户个性化配置表 sys_user_portal_config
 * 
 * @author huidiandian
 */
public class SysUserPortalConfig extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 用户ID */
    private Long userId;

    /** 配置JSON（存储选中的功能ID数组） */
    private String configJson;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public Long getUserId()
    {
        return userId;
    }

    public void setUserId(Long userId)
    {
        this.userId = userId;
    }

    public String getConfigJson()
    {
        return configJson;
    }

    public void setConfigJson(String configJson)
    {
        this.configJson = configJson;
    }
}
