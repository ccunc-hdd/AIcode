package com.huidiandian.framework.web.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import com.huidiandian.common.constant.Constants;
import com.huidiandian.common.constant.UserConstants;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.core.domain.entity.SysRole;
import com.huidiandian.common.core.domain.entity.SysUser;
import com.huidiandian.common.core.domain.model.LoginUser;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.system.service.ISysMenuService;
import com.huidiandian.system.service.ISysRoleService;

/**
 * 用户权限处理
 * 
 * @author huidiandian
 */
@Component
public class SysPermissionService
{
    @Autowired
    private ISysRoleService roleService;

    @Autowired
    private ISysMenuService menuService;

    /**
     * 获取角色数据权限
     * 
     * @param user 用户信息
     * @return 角色权限信息
     */
    public Set<String> getRolePermission(SysUser user)
    {
        return withLoginAppDataSource(() -> doGetRolePermission(user));
    }

    private Set<String> doGetRolePermission(SysUser user)
    {
        Set<String> roles = new HashSet<String>();
        // 管理员拥有所有权限
        if (user.isAdmin())
        {
            roles.add(Constants.SUPER_ADMIN);
        }
        else
        {
            roles.addAll(roleService.selectRolePermissionByUserId(user.getId()));
        }
        return roles;
    }

    /**
     * 获取菜单数据权限
     * 
     * @param user 用户信息
     * @return 菜单权限信息
     */
    public Set<String> getMenuPermission(SysUser user)
    {
        return withLoginAppDataSource(() -> doGetMenuPermission(user));
    }

    private Set<String> doGetMenuPermission(SysUser user)
    {
        Set<String> perms = new HashSet<String>();
        // 管理员拥有所有权限（userId=1，或当前请求标记为应用创建者）
        if (user.isAdmin())
        {
            perms.add(Constants.ALL_PERMISSION);
            return perms;
        }
        // 以当前数据源的用户-角色为准（避免 Redis 缓存 roles 与子库不一致）
        Set<String> roleKeys = roleService.selectRolePermissionByUserId(user.getId());
        if (roleKeys.contains(Constants.SUPER_ADMIN))
        {
            perms.add(Constants.ALL_PERMISSION);
            return perms;
        }
        // 直接按用户查菜单权限（当前库），不依赖缓存里的 roleId 列表
        perms.addAll(menuService.selectMenuPermsByUserId(user.getId()));
        // 多角色设置 permissions 属性，供数据权限匹配
        List<SysRole> roles = user.getRoles();
        if (!CollectionUtils.isEmpty(roles))
        {
            for (SysRole role : roles)
            {
                if (role == null || role.getId() == null)
                {
                    continue;
                }
                if (role.isAdmin())
                {
                    perms.add(Constants.ALL_PERMISSION);
                    return perms;
                }
                if (StringUtils.equals(role.getStatus(), UserConstants.ROLE_NORMAL))
                {
                    Set<String> rolePerms = menuService.selectMenuPermsByRoleId(role.getId());
                    role.setPermissions(rolePerms);
                }
            }
        }
        return perms;
    }

    /**
     * 子应用会话下强制切到 loginUser.appId 对应库再查权限。
     * 拦截器未切库或线程上下文被清空时，避免误查主库得到空 permissions。
     */
    private <T> T withLoginAppDataSource(Supplier<T> action)
    {
        boolean pushed = false;
        try
        {
            LoginUser loginUser = SecurityUtils.getLoginUser();
            if (loginUser != null && loginUser.getId() != null && loginUser.getId() > 0
                    && StringUtils.isNotEmpty(loginUser.getAppId()))
            {
                String current = DynamicDataSourceContextHolder.getDataSourceType();
                if (!StringUtils.equals(loginUser.getAppId(), current))
                {
                    DynamicDataSourceContextHolder.push(loginUser.getAppId());
                    pushed = true;
                }
            }
        }
        catch (Exception ignored)
        {
            // 未登录/游客：不切库
        }
        try
        {
            return action.get();
        }
        finally
        {
            if (pushed)
            {
                DynamicDataSourceContextHolder.poll();
            }
        }
    }
}
