package com.huidiandian.common.utils;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.util.PatternMatchUtils;
import com.huidiandian.common.constant.Constants;
import com.huidiandian.common.core.domain.entity.SysRole;
import com.huidiandian.common.core.domain.entity.SysUser;
import com.huidiandian.common.core.domain.model.LoginUser;

/**
 * 安全服务工具类
 * 
 * @author huidiandian
 */
public class SecurityUtils {

    /**
     * 标记当前线程请求的用户是否为当前活跃应用的创建者
     */
    private static final ThreadLocal<Boolean> IS_APP_CREATOR = new ThreadLocal<>();

    public static void setAppCreator(Boolean isCreator) {
        IS_APP_CREATOR.set(isCreator);
    }

    public static boolean isAppCreator() {
        return Boolean.TRUE.equals(IS_APP_CREATOR.get());
    }

    public static void clearAppCreator() {
        IS_APP_CREATOR.remove();
    }

    /**
     * 用户ID
     **/
    public static Long getUserId() {
        try {
            return getLoginUser().getId();
        } catch (Exception e) {
            return -1L;
        }
    }

    /**
     * 获取部门ID
     **/
    public static Long getDeptId() {
        try {
            return getLoginUser().getDeptId();
        } catch (Exception e) {
            return -1L;
        }
    }

    /**
     * 获取用户账户
     **/
    public static String getUsername() {
        try {
            return getLoginUser().getUsername();
        } catch (Exception e) {
            return "游客";
        }
    }

    /**
     * 获取用户
     **/
    public static LoginUser getLoginUser() {
        try {
            Object principal = getAuthentication().getPrincipal();
            if (!(principal instanceof LoginUser)) {
                // principal 为 String（如 "anonymousUser"）说明 Token 无效或未通过 JWT 过滤器。可能原因：
                // 1. DevTools 热重载导致 Redis 反序列化失败（已通过 FastJson2JsonRedisSerializer 修复）
                // 2. 子应用登录时带了 X-App-Id 导致 Token 存入了隔离的 Redis Key，但 getInfo 时未带 Header 导致读取不到（已通过 RedisCache 修复）
                throw new IllegalStateException("principal 类型异常，期望 LoginUser，实际为: " + principal.getClass().getName());
            }
            return (LoginUser) principal;
        } catch (Exception e) {
            LoginUser loginUser = new LoginUser();
            loginUser.setId(-1L);
            loginUser.setDeptId(-1L);
            SysUser sysUser = new SysUser();
            sysUser.setId(-1L);
            sysUser.setDeptId(-1L);
            sysUser.setUserName("游客");
            List<SysRole> roles = new java.util.ArrayList<>();
            SysRole role = new SysRole();
            role.setRoleKey("guest");
            roles.add(role);
            sysUser.setRoles(roles);
            LoginUser guestUser = new LoginUser(sysUser, new java.util.HashSet<>());
            guestUser.setId(-1L);
            guestUser.setDeptId(-1L);
            guestUser.setToken("guest");
            return guestUser;
        }
    }

    /**
     * 获取Authentication
     */
    public static Authentication getAuthentication() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    /**
     * 生成BCryptPasswordEncoder密码
     *
     * @param password 密码
     * @return 加密字符串
     */
    public static String encryptPassword(String password) {
        BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        return passwordEncoder.encode(password);
    }

    /**
     * 判断密码是否相同
     *
     * @param rawPassword     真实密码
     * @param encodedPassword 加密后字符
     * @return 结果
     */
    public static boolean matchesPassword(String rawPassword, String encodedPassword) {
        BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        return passwordEncoder.matches(rawPassword, encodedPassword);
    }

    /**
     * 是否为管理员
     * 
     * @return 结果
     */
    public static boolean isAdmin() {
        return isAdmin(getUserId());
    }

    /**
     * 是否为管理员
     * 
     * @param userId 用户ID
     * @return 结果
     */
    public static boolean isAdmin(Long userId) {
        // 1. 系统默认 ID=1 为超管
        if (userId != null && 1L == userId) {
            return true;
        }
        // 2. 如果当前环境标记为创建者，且校验的是本人 ID，则视为超管
        if (isAppCreator() && userId != null && userId.equals(getUserId())) {
            return true;
        }
        // 3. 拥有超级管理员角色（roleId=1）或 role.adminFlag='Y' 也视为超管
        LoginUser loginUser = getLoginUser();
        if (loginUser != null && loginUser.getUser() != null
                && loginUser.getUser().getRoles() != null) {
            for (SysRole role : loginUser.getUser().getRoles()) {
                if (role != null && role.getId() != null
                        && (1L == role.getId() || "Y".equals(role.getAdminFlag()))) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 是否为数据管理员（或者是超级管理员）
     * 
     * @return 结果
     */
    public static boolean isDataAdmin() {
        LoginUser loginUser = getLoginUser();
        return isAdmin(loginUser.getId()) || loginUser.isDataAdmin();
    }

    /**
     * 验证用户是否具备数据权限（或者是超级管理员、数据管理员）
     * 
     * @param permission 权限字符串
     * @return 结果
     */
    public static boolean hasDataPermission(String permission) {
        return isDataAdmin() || hasPermi(permission);
    }

    /**
     * 验证用户是否具备某权限
     * 
     * @param permission 权限字符串
     * @return 用户是否具备某权限
     */
    public static boolean hasPermi(String permission) {
        return hasPermi(getLoginUser().getPermissions(), permission);
    }

    /**
     * 判断是否包含权限
     * 
     * @param authorities 权限列表
     * @param permission  权限字符串
     * @return 用户是否具备某权限
     */
    public static boolean hasPermi(Collection<String> authorities, String permission) {
        return authorities.stream().filter(StringUtils::hasText)
                .anyMatch(x -> Constants.ALL_PERMISSION.equals(x) || PatternMatchUtils.simpleMatch(x, permission));
    }

    /**
     * 验证用户是否拥有某个角色
     * 
     * @param role 角色标识
     * @return 用户是否具备某角色
     */
    public static boolean hasRole(String role) {
        List<SysRole> roleList = getLoginUser().getUser().getRoles();
        Collection<String> roles = roleList.stream().map(SysRole::getRoleKey).collect(Collectors.toSet());
        return hasRole(roles, role);
    }

    /**
     * 判断是否包含角色
     * 
     * @param roles 角色列表
     * @param role  角色
     * @return 用户是否具备某角色权限
     */
    public static boolean hasRole(Collection<String> roles, String role) {
        return roles.stream().filter(StringUtils::hasText)
                .anyMatch(x -> Constants.SUPER_ADMIN.equals(x) || PatternMatchUtils.simpleMatch(x, role));
    }

}
