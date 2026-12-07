package com.huidiandian.framework.jimureport;

import com.huidiandian.common.core.domain.model.LoginUser;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.framework.web.service.TokenService;
import org.jeecg.modules.jmreport.api.JmReportTokenServiceI;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import com.huidiandian.common.core.domain.entity.SysRole;
import java.util.List;
import java.util.Set;

/**
 * 自定义积木报表鉴权(如果不进行自定义，则所有请求不做权限控制)
 * 1.自定义集成需要 implementing JmReportTokenServiceI
 * 2.实现在 getUsername 方法
 *
 * @author huidiandian
 */
@Component
public class JimuReportTokenService implements JmReportTokenServiceI {

    @Autowired
    private TokenService tokenService;

    @Override
    public String getToken(HttpServletRequest request) {
        String token = request.getParameter("token");
        if (StringUtils.isEmpty(token)) {
            token = request.getHeader("token");
        }
        if (StringUtils.isEmpty(token)) {
            token = request.getHeader("x-access-token");
        }
        return token;
    }

    @Override
    public String getUsername(String token) {
        LoginUser loginUser = tokenService.getLoginUser(token);
        if (StringUtils.isNotNull(loginUser)) {
            return loginUser.getUsername();
        }
        return null;
    }

    @Override
    public Boolean verifyToken(String token) {
        LoginUser loginUser = tokenService.getLoginUser(token);
        return StringUtils.isNotNull(loginUser);
    }

    @Override
    public String[] getRoles(String token) {
        LoginUser loginUser = tokenService.getLoginUser(token);
        if (StringUtils.isNotNull(loginUser)) {
            if (loginUser.getUser().isAdmin()) {
                return new String[] { "admin" };
            }
            List<SysRole> roles = loginUser.getUser().getRoles();
            if (roles != null) {
                return roles.stream().map(SysRole::getRoleKey).toArray(String[]::new);
            }
        }
        return null;
    }

    @Override
    public String[] getPermissions(String token) {
        LoginUser loginUser = tokenService.getLoginUser(token);
        if (StringUtils.isNotNull(loginUser)) {
            if (loginUser.getUser().isAdmin()) {
                return new String[] { "drag:datasource:testConnection", "onl:drag:clear:recovery", "drag:analysis:sql",
                        "drag:design:getTotalData" };
            }
            Set<String> permissions = loginUser.getPermissions();
            if (permissions != null) {
                return permissions.toArray(new String[0]);
            }
        }
        return null;
    }
}
