package com.huidiandian.framework.interceptor;

import com.huidiandian.common.constant.AppMessageConstants;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.huidiandian.common.utils.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import com.huidiandian.common.core.domain.model.LoginUser;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerMapping;
import com.huidiandian.common.annotation.Anonymous;
import java.util.Map;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 微应用动态数据源切换拦截器
 * 用于根据 Request Header 的 X-App-Id 来切库，并进行越权访问拦截
 *
 * @author huidiandian
 */
@Component
public class DynamicAppDataSourceInterceptor implements HandlerInterceptor {
    
    /**
     * 标记当前请求是否是本拦截器设置了数据源，用于 afterCompletion 决定是否清理
     */
    private static final ThreadLocal<Boolean> APP_DS_SET = new ThreadLocal<>();
    
    /**
     * 本地缓存 appKey -> [ownerId, expireMs]
     * TTL=60s，避免每个请求都查主库
     */
    private final ConcurrentHashMap<String, long[]> ownerCache = new ConcurrentHashMap<>();
    
    /** 定期清理过期缓存，每 2 分钟清理一次 */
    private final ScheduledExecutorService cacheEvictScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "owner-cache-evict");
        t.setDaemon(true);
        return t;
    });

    public DynamicAppDataSourceInterceptor() {
        cacheEvictScheduler.scheduleAtFixedRate(() -> {
            long now = System.currentTimeMillis();
            ownerCache.entrySet().removeIf(e -> e.getValue()[1] < now);
        }, 2, 2, TimeUnit.MINUTES);
    }
    
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        // 1. 获取目标切库的 App-Id (优先取 header，兜底取 parameter 适配上传场景)
        String targetAppId = request.getHeader("X-App-Id");
        if (StringUtils.isEmpty(targetAppId)) {
            targetAppId = request.getParameter("X-App-Id");
        }
        if (StringUtils.isEmpty(targetAppId)) {
            targetAppId = request.getParameter("App-Id");
        }
        // 尝试从 URI PathVariable 提取 appKey
        if (StringUtils.isEmpty(targetAppId)) {
            @SuppressWarnings("unchecked")
            Map<String, String> uriVariables = (Map<String, String>) request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
            if (uriVariables != null && uriVariables.containsKey("appKey")) {
                targetAppId = uriVariables.get("appKey");
            }
        }

        // 2. 检查是否为放行的匿名接口
        boolean isAnonymous = false;
        if (handler instanceof HandlerMethod) {
            HandlerMethod hm = (HandlerMethod) handler;
            isAnonymous = hm.hasMethodAnnotation(Anonymous.class) || hm.getBeanType().isAnnotationPresent(Anonymous.class);
        }

        // 3. 获取当前登录用户 (使用 try-catch 防止未登录异常)
        LoginUser loginUser = null;
        try {
            loginUser = SecurityUtils.getLoginUser();
        } catch (Exception ignored) {
        }

        // 如果没有指定 App-Id，或者没有用户登录且非匿名接口，不切库
        if (StringUtils.isEmpty(targetAppId) || (!isAnonymous && loginUser == null)) {
            APP_DS_SET.remove();
            return true;
        }

        // 针对匿名接口且指定了 appKey 的情况，允许直接切库 (如外链访问、前端动态获取 Registry、登录页获取配置)
        if (isAnonymous) {
            if (!"master".equals(targetAppId)) {
                DynamicDataSourceContextHolder.setDataSourceType(targetAppId);
                APP_DS_SET.set(Boolean.TRUE);
            }
            return true;
        }

        // 如果到了这里但由于意外导致 loginUser 为空，直接拦截
        if (loginUser == null || loginUser.getUser() == null) {
            throw new RuntimeException(AppMessageConstants.USER_NOT_LOGIN);
        }

        // 4. 鉴权逻辑：谁有权切换数据源？
        boolean isSuperAdmin = SecurityUtils.isAdmin(loginUser.getUser().getId());
        
        // 判断是否实施者角色（NPE安全：使用框架 SecurityUtils.hasRole 而非流进行手动匹配）
        boolean isImplementer = SecurityUtils.hasRole("implementer");

        // 如果是超管，直接放行
        if (isSuperAdmin) {
            DynamicDataSourceContextHolder.setDataSourceType(targetAppId);
            APP_DS_SET.set(Boolean.TRUE);
            return true;
        }

        if (isImplementer) {
            // 优先从本地缓存读取，防止每请求都查主库
            long now = System.currentTimeMillis();
            long[] cached = ownerCache.get(targetAppId);
            Long ownerId = (cached != null && cached[1] > now) ? cached[0] : null;
            if (ownerId == null) {
                try {
                    ownerId = jdbcTemplate.queryForObject(
                        "select owner_id from sys_app where app_key = ? and status = '0'", Long.class, targetAppId);
                    if (ownerId != null) {
                        // 缓存 60s
                        ownerCache.put(targetAppId, new long[]{ownerId, now + 60_000L});
                    }
                } catch (Exception e) {
                    throw new RuntimeException(AppMessageConstants.DS_AUTH_ERROR, e);
                }
            }
            if (ownerId == null || !ownerId.equals(loginUser.getUser().getId())) {
                throw new RuntimeException(AppMessageConstants.APP_OWNER_ONLY);
            }
            DynamicDataSourceContextHolder.setDataSourceType(targetAppId);
            APP_DS_SET.set(Boolean.TRUE);
            return true;
        }

        // 没有权限
        throw new RuntimeException(AppMessageConstants.APP_ACCESS_DENIED);
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
            Object handler, Exception ex) throws Exception {
        // 只有当前请求是本拦截器设置了数据源，才清理，避免清掉其他 AOP 切面（如 @DataSource）设置的数据源
        // afterCompletion 无论正常还是异常都执行，确保 ThreadLocal 一定被清理
        if (Boolean.TRUE.equals(APP_DS_SET.get())) {
            DynamicDataSourceContextHolder.clearDataSourceType();
            APP_DS_SET.remove();
        }
    }
}
