package com.huidiandian.web.controller.system;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import com.huidiandian.common.constant.Constants;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.core.domain.entity.SysMenu;
import com.huidiandian.common.core.domain.entity.SysUser;
import com.huidiandian.common.core.domain.model.LoginBody;
import com.huidiandian.common.core.domain.model.LoginUser;
import com.huidiandian.common.core.text.Convert;
import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.framework.web.service.SysLoginService;
import com.huidiandian.framework.web.service.SysPermissionService;
import com.huidiandian.framework.web.service.TokenService;
import com.huidiandian.system.service.ISysConfigService;
import com.huidiandian.system.service.ISysMenuService;
import com.huidiandian.common.annotation.Anonymous;
import com.huidiandian.common.annotation.RateLimiter;
import com.huidiandian.common.enums.LimitType;

/**
 * 登录验证
 * 
 * @author huidiandian
 */
@RateLimiter(time = 60, count = 120, limitType = LimitType.IP)
@RestController
public class SysLoginController {
    @Autowired
    private SysLoginService loginService;

    @Autowired
    private ISysMenuService menuService;

    @Autowired
    private SysPermissionService permissionService;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private ISysConfigService configService;

    /**
     * 登录方法
     * 
     * @param loginBody 登录信息
     * @return 结果
     */
    @Anonymous
    @PostMapping("/login")
    public AjaxResult login(@RequestBody LoginBody loginBody, HttpServletResponse response,
            HttpServletRequest request) {
        AjaxResult ajax = AjaxResult.success();
        // 会话绑定的应用标识：优先 body.appId，其次 X-App-Id（子应用登录页可能只写了 Header）
        String appId = loginBody.getAppId();
        if (StringUtils.isEmpty(appId) || "_MAIN_".equals(appId)) {
            String headerAppId = request.getHeader("X-App-Id");
            if (StringUtils.isNotEmpty(headerAppId) && !"_MAIN_".equals(headerAppId)) {
                appId = headerAppId;
            } else {
                appId = null;
            }
        }
        // 生成令牌
        Map<String, Object> tokenMap = loginService.login(loginBody.getUsername(), loginBody.getPassword(),
                loginBody.getCode(),
                loginBody.getUuid(),
                appId);
        String accessToken = (String) tokenMap.get(Constants.ACCESS_TOKEN);
        ajax.put(Constants.ACCESS_TOKEN, accessToken);
        ajax.put(Constants.REFRESH_TOKEN, tokenMap.get(Constants.REFRESH_TOKEN));
        // 写入 HttpOnly Cookie，使浏览器原生标签（img/video/audio/iframe）自动携带鉴权
        setAuthCookie(response, accessToken);
        return ajax;
    }

    /**
     * 刷新令牌
     * 
     * @param refreshToken 刷新令牌
     * @return 结果
     */
    @Anonymous
    @PostMapping("/auth/refresh")
    public AjaxResult refresh(String refreshToken, HttpServletResponse response) {
        Map<String, Object> tokenMap = tokenService.refreshAccessToken(refreshToken);
        if (StringUtils.isNull(tokenMap)) {
            return AjaxResult.error("令牌失效，请重新登录");
        }
        String accessToken = (String) tokenMap.get(Constants.ACCESS_TOKEN);
        setAuthCookie(response, accessToken);
        return AjaxResult.success(tokenMap);
    }

    /**
     * 获取用户信息
     * 
     * @return 用户信息
     */
    @GetMapping("getInfo")
    public AjaxResult getInfo() {
        LoginUser loginUser = SecurityUtils.getLoginUser();
        SysUser user = loginUser.getUser();
        // 角色集合
        Set<String> roles = permissionService.getRolePermission(user);
        // 权限集合
        Set<String> permissions = permissionService.getMenuPermission(user);
        if (!loginUser.getPermissions().equals(permissions)) {
            loginUser.setPermissions(permissions);
            tokenService.refreshToken(loginUser);
        }
        AjaxResult ajax = AjaxResult.success();
        ajax.put("user", user);
        ajax.put("roles", roles);
        ajax.put("permissions", permissions);
        ajax.put("loginAppId", loginUser.getAppId());
        ajax.put("isDefaultModifyPwd", initPasswordIsModify(user.getPwdUpdateDate()));
        ajax.put("isPasswordExpired", passwordIsExpiration(user.getPwdUpdateDate()));
        return ajax;
    }

    /**
     * 获取路由信息
     * 
     * @return 路由信息
     */
    @GetMapping("getRouters")
    public AjaxResult getRouters() {
        Long userId = SecurityUtils.getUserId();
        List<SysMenu> menus = menuService.selectMenuTreeByUserId(userId);
        return AjaxResult.success(menuService.buildMenus(menus));
    }

    /**
     * 获取管理端路由信息
     * 
     * @return 路由信息
     */
    @GetMapping("getAdminRouters")
    public AjaxResult getAdminRouters() {
        Long userId = SecurityUtils.getUserId();
        List<SysMenu> menus = menuService.selectMenuTreeByUserId(userId, "0");
        return AjaxResult.success(menuService.buildMenus(menus));
    }

    /**
     * 获取开发端路由信息
     * 
     * @return 路由信息
     */
    @GetMapping("getDevRouters")
    public AjaxResult getDevRouters() {
        Long userId = SecurityUtils.getUserId();
        List<SysMenu> menus = menuService.selectMenuTreeByUserId(userId, "1");
        return AjaxResult.success(menuService.buildMenus(menus));
    }

    /**
     * 获取用户端路由信息
     * 
     * @return 路由信息
     */
    @GetMapping("getUserRouters")
    public AjaxResult getUserRouters() {
        Long userId = SecurityUtils.getUserId();
        List<SysMenu> menus = menuService.selectMenuTreeByUserId(userId, "2");
        return AjaxResult.success(menuService.buildMenus(menus));
    }

    /**
     * 获取游客端路由信息
     * 
     * @return 路由信息
     */
    @Anonymous
    @GetMapping("getGuestRouters")
    public AjaxResult getGuestRouters() {
        List<SysMenu> menus = menuService.selectMenuTreeByUserId(null, "3");
        return AjaxResult.success(menuService.buildMenus(menus));
    }

    /**
     * 设置鉴权 Cookie（HttpOnly，使浏览器原生标签请求自动携带 token）
     */
    private void setAuthCookie(HttpServletResponse response, String accessToken) {
        Cookie cookie = new Cookie("HDD_TOKEN", accessToken);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setMaxAge(7 * 24 * 60 * 60); // 7天，与 refresh token 有效期匹配
        response.addCookie(cookie);
    }

    // 检查初始密码是否提醒修改
    public boolean initPasswordIsModify(Date pwdUpdateDate) {
        Integer initPasswordModify = Convert.toInt(configService.selectConfigByKey("sys.account.initPasswordModify"));
        return initPasswordModify != null && initPasswordModify == 1 && pwdUpdateDate == null;
    }

    // 检查密码是否过期
    public boolean passwordIsExpiration(Date pwdUpdateDate) {
        Integer passwordValidateDays = Convert
                .toInt(configService.selectConfigByKey("sys.account.passwordValidateDays"));
        if (passwordValidateDays != null && passwordValidateDays > 0) {
            if (StringUtils.isNull(pwdUpdateDate)) {
                // 如果从未修改过初始密码，直接提醒过期
                return true;
            }
            Date nowDate = DateUtils.getNowDate();
            return DateUtils.differentDaysByMillisecond(nowDate, pwdUpdateDate) > passwordValidateDays;
        }
        return false;
    }
}
