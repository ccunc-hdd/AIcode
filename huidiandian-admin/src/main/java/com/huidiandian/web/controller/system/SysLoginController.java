package com.huidiandian.web.controller.system;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
@RateLimiter(time = 60, count = 60, limitType = LimitType.IP)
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
    @PostMapping("/login")
    public AjaxResult login(@RequestBody LoginBody loginBody) {
        AjaxResult ajax = AjaxResult.success();
        // 生成令牌
        Map<String, Object> tokenMap = loginService.login(loginBody.getUsername(), loginBody.getPassword(), loginBody.getCode(),
                loginBody.getUuid());
        ajax.put(Constants.ACCESS_TOKEN, tokenMap.get(Constants.ACCESS_TOKEN));
        ajax.put(Constants.REFRESH_TOKEN, tokenMap.get(Constants.REFRESH_TOKEN));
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
    public AjaxResult refresh(String refreshToken) {
        Map<String, Object> tokenMap = tokenService.refreshAccessToken(refreshToken);
        if (StringUtils.isNull(tokenMap)) {
            return AjaxResult.error("令牌失效，请重新登录");
        }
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
        Long userId = null;
        try {
            userId = SecurityUtils.getUserId();
        } catch (Exception e) {
            // 匿名访问时获取不到userId
        }
        List<SysMenu> menus = menuService.selectMenuTreeByUserId(userId, "3");
        return AjaxResult.success(menuService.buildMenus(menus));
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
