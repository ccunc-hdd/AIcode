package com.huidiandian.framework.security.filter;

import java.io.IOException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.huidiandian.common.constant.Constants;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.core.domain.model.LoginUser;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.framework.web.service.TokenService;

/**
 * token过滤器 验证token有效性
 * 
 * @author huidiandian
 */
@Component
public class JwtAuthenticationTokenFilter extends OncePerRequestFilter
{
    @Autowired
    private TokenService tokenService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException
    {
        try {
            // 【核心修复】在收到请求第一时间清空该线程绑定的数据源，防止 Tomcat 线程复用导致的脏数据
            DynamicDataSourceContextHolder.clearDataSourceType();

            String requestToken = tokenService.extractToken(request);
            LoginUser loginUser = tokenService.getLoginUser(requestToken);
            if (StringUtils.isNotNull(loginUser) && StringUtils.isNull(SecurityUtils.getAuthentication()))
            {
                tokenService.verifyToken(loginUser);
                // access token（JWT）到期但 refresh 会话仍有效：静默续签，避免误触发 401 强制重登
                if (tokenService.isJwtExpired(requestToken)) {
                    String newAccessToken = tokenService.createAccessToken(loginUser);
                    response.setHeader(Constants.NEW_ACCESS_TOKEN_HEADER, newAccessToken);
                    tokenService.setAccessTokenCookie(response, newAccessToken);
                }
                UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(loginUser, null, loginUser.getAuthorities());
                authenticationToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authenticationToken);
            }
            chain.doFilter(request, response);
        } finally {
            // 【核心修复】在请求返回被线程池回收前也是绝对的强制清空，完美防御并发复用污染
            DynamicDataSourceContextHolder.clearDataSourceType();
            SecurityContextHolder.clearContext();
            org.slf4j.MDC.clear();
        }
    }
}
