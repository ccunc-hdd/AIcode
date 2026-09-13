package com.huidiandian.framework.aspectj;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.stereotype.Component;
import com.huidiandian.common.annotation.DataScope;
import com.huidiandian.common.constant.UserConstants;
import com.huidiandian.common.core.domain.BaseEntity;
import com.huidiandian.common.core.domain.entity.SysRole;
import com.huidiandian.common.core.domain.entity.SysUser;
import com.huidiandian.common.core.domain.model.LoginUser;
import com.huidiandian.common.core.text.Convert;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.spring.SpringUtils;
import com.huidiandian.framework.security.context.PermissionContextHolder;
import com.huidiandian.system.mapper.SysRoleMapper;
import com.huidiandian.system.service.ISysMenuService;

/**
 * 数据过滤处理
 *
 * @author huidiandian
 */
@Aspect
@Component
public class DataScopeAspect {
    /**
     * 全部数据权限
     */
    public static final String DATA_SCOPE_ALL = "1";

    /**
     * 自定数据权限
     */
    public static final String DATA_SCOPE_CUSTOM = "2";

    /**
     * 部门数据权限
     */
    public static final String DATA_SCOPE_DEPT = "3";

    /**
     * 部门及以下数据权限
     */
    public static final String DATA_SCOPE_DEPT_AND_CHILD = "4";

    /**
     * 仅本人数据权限
     */
    public static final String DATA_SCOPE_SELF = "5";

    /**
     * 数据权限过滤关键字
     */
    public static final String DATA_SCOPE = "dataScope";

    @Before("@annotation(controllerDataScope)")
    public void doBefore(JoinPoint point, DataScope controllerDataScope) throws Throwable {
        clearDataScope(point);
        handleDataScope(point, controllerDataScope);
    }

    protected void handleDataScope(final JoinPoint joinPoint, DataScope controllerDataScope) {
        // 获取当前的用户
        LoginUser loginUser = SecurityUtils.getLoginUser();
        if (StringUtils.isNotNull(loginUser)) {
            // 如果是超级管理员或数据管理员，则不过滤数据
            if (SecurityUtils.isDataAdmin()) {
                return;
            }
            SysUser currentUser = loginUser.getUser();
            String permission = StringUtils.defaultIfEmpty(controllerDataScope.permission(),
                    PermissionContextHolder.getContext());
            dataScopeFilter(joinPoint, currentUser, controllerDataScope.deptAlias(),
                    controllerDataScope.userAlias(), permission);
        }
    }

    /**
     * 数据范围过滤
     *
     * @param joinPoint  切点
     * @param user       用户
     * @param deptAlias  部门别名
     * @param userAlias  用户别名
     * @param permission 权限字符
     */
    public static void dataScopeFilter(JoinPoint joinPoint, SysUser user, String deptAlias, String userAlias,
            String permission) {
        String dataScopeSql = dataScopeFilter(user, deptAlias, userAlias, permission);
        if (StringUtils.isNotBlank(dataScopeSql)) {
            Object params = joinPoint.getArgs()[0];
            if (StringUtils.isNotNull(params) && params instanceof BaseEntity) {
                BaseEntity baseEntity = (BaseEntity) params;
                baseEntity.getParams().put(DATA_SCOPE, dataScopeSql);
            }
        }
    }

    /**
     * 数据范围过滤 (返回拼接的 SQL)
     *
     * @param user       用户
     * @param deptAlias  部门别名
     * @param userAlias  用户别名
     * @param permission 权限字符
     * @return 数据过滤SQL
     */
    public static String dataScopeFilter(SysUser user, String deptAlias, String userAlias, String permission) {
        StringBuilder sqlString = new StringBuilder();
        List<String> conditions = new ArrayList<String>();
        List<String> scopeCustomIds = new ArrayList<String>();

        String dAlias = StringUtils.isNotBlank(deptAlias) ? deptAlias + "." : "";
        String uAlias = StringUtils.isNotBlank(userAlias) ? userAlias + "." : "";
        List<SysRole> roles = resolveRoles(user);

        for (SysRole role : roles) {
            if (DATA_SCOPE_CUSTOM.equals(role.getDataScope())
                    && StringUtils.equals(role.getStatus(), UserConstants.ROLE_NORMAL)
                    && (StringUtils.isEmpty(permission)
                            || StringUtils.containsAny(role.getPermissions(), Convert.toStrArray(permission)))) {
                scopeCustomIds.add(Convert.toStr(role.getId()));
            }
        }

        for (SysRole role : roles) {
            String dataScope = role.getDataScope();
            if (conditions.contains(dataScope) || StringUtils.equals(role.getStatus(), UserConstants.ROLE_DISABLE)) {
                continue;
            }
            if (StringUtils.isNotEmpty(permission)
                    && !StringUtils.containsAny(role.getPermissions(), Convert.toStrArray(permission))) {
                continue;
            }
            if (DATA_SCOPE_ALL.equals(dataScope) || "Y".equals(role.getAdminFlag())) {
                sqlString = new StringBuilder();
                conditions.add(dataScope);
                break;
            } else if (DATA_SCOPE_CUSTOM.equals(dataScope)) {
                if (scopeCustomIds.size() > 1) {
                    // 多个自定数据权限使用in查询，避免多次拼接。
                    sqlString.append(StringUtils.format(
                            " OR {}id IN ( SELECT dept_id FROM sys_role_dept WHERE role_id in ({}) ) ", dAlias,
                            String.join(",", scopeCustomIds)));
                } else {
                    sqlString.append(StringUtils.format(
                            " OR {}id IN ( SELECT dept_id FROM sys_role_dept WHERE role_id = {} ) ", dAlias,
                            role.getId()));
                }
            } else if (DATA_SCOPE_DEPT.equals(dataScope)) {
                sqlString.append(StringUtils.format(" OR {}id = {} ", dAlias, user.getDeptId()));
            } else if (DATA_SCOPE_DEPT_AND_CHILD.equals(dataScope)) {
                sqlString.append(StringUtils.format(
                        " OR {}id IN ( SELECT id FROM sys_dept WHERE id = {} or find_in_set( {} , ancestors ) )",
                        dAlias, user.getDeptId(), user.getDeptId()));
            } else if (DATA_SCOPE_SELF.equals(dataScope)) {
                if (StringUtils.isNotBlank(userAlias)) {
                    sqlString.append(StringUtils.format(" OR {}id = {} ", uAlias, user.getId()));
                } else {
                    // 数据权限为仅本人且没有userAlias别名不查询任何数据
                    sqlString.append(StringUtils.format(" OR {}id = 0 ", dAlias));
                }
            }
            conditions.add(dataScope);
        }

        // 角色都不包含传递过来的权限字符，这个时候sqlString也会为空，所以要限制一下,不查询任何数据
        if (StringUtils.isEmpty(conditions)) {
            sqlString.append(StringUtils.format(" OR {}id = 0 ", dAlias));
        }

        if (StringUtils.isNotBlank(sqlString.toString())) {
            return " AND (" + sqlString.substring(4) + ")";
        }
        return "";
    }

    /**
     * 按当前库重载角色及其菜单权限。
     * 会话缓存里的角色主键可能因用户/部门/角色列名都是 id 而错位，导致 permissions 为空，
     * 数据权限匹配按钮权限失败后拼出 id = 0，非管理员列表恒为空。
     */
    private static List<SysRole> resolveRoles(SysUser user) {
        if (user == null || user.getId() == null) {
            return Collections.emptyList();
        }
        List<SysRole> dbRoles = SpringUtils.getBean(SysRoleMapper.class).selectRolePermissionByUserId(user.getId());
        if (dbRoles == null || dbRoles.isEmpty()) {
            return user.getRoles() == null ? Collections.emptyList() : user.getRoles();
        }
        ISysMenuService menuService = SpringUtils.getBean(ISysMenuService.class);
        List<SysRole> roles = new ArrayList<SysRole>();
        for (SysRole role : dbRoles) {
            if (role == null || role.getId() == null) {
                continue;
            }
            if (StringUtils.equals(role.getStatus(), UserConstants.ROLE_NORMAL)) {
                role.setPermissions(menuService.selectMenuPermsByRoleId(role.getId()));
            }
            roles.add(role);
        }
        return roles;
    }

    /**
     * 拼接权限sql前先清空params.dataScope参数防止注入
     */
    private void clearDataScope(final JoinPoint joinPoint) {
        Object params = joinPoint.getArgs()[0];
        if (StringUtils.isNotNull(params) && params instanceof BaseEntity) {
            BaseEntity baseEntity = (BaseEntity) params;
            baseEntity.getParams().put(DATA_SCOPE, "");
        }
    }
}
