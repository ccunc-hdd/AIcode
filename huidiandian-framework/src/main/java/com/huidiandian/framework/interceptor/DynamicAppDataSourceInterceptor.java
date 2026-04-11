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
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerMapping;
import com.huidiandian.common.annotation.Anonymous;
import com.huidiandian.common.constant.HttpStatus;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.constant.CacheConstants;
import com.huidiandian.common.core.redis.RedisCache;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.system.domain.SysApp;
import com.huidiandian.system.service.ISysAppService;
import java.util.Map;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 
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
    private RedisCache redisCache;

    @Autowired
    private ISysAppService sysAppService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        // 1. 获取目标切库的 App-Id (优先取 header，兜底取 parameter 适配上传场景)
        String targetAppId = request.getHeader("X-App-Id");
        if (StringUtils.isEmpty(targetAppId)) {
            targetAppId = request.getParameter("X-App-Id");
        }
        if (StringUtils.isEmpty(targetAppId)) {
            targetAppId = request.getParameter("appId");
        }
        // 尝试从 URI PathVariable 提取 appKey
        if (StringUtils.isEmpty(targetAppId)) {
            @SuppressWarnings("unchecked")
            Map<String, String> uriVariables = (Map<String, String>) request
                    .getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
            if (uriVariables != null && uriVariables.containsKey("appKey")) {
                targetAppId = uriVariables.get("appKey");
            }
        }
        // 尝试从 Referer 提取（针对标签直接引用资源、iframe 等无法设置自定义 header 的场景）
        if (StringUtils.isEmpty(targetAppId)) {
            String referer = request.getHeader("Referer");
            if (StringUtils.isNotEmpty(referer)) {
                targetAppId = extractAppIdFromUrl(referer);
            }
        }

        // 3. 获取当前登录用户 (使用 try-catch 防止未登录异常)
        LoginUser loginUser = null;
        try {
            loginUser = SecurityUtils.getLoginUser();
        } catch (Exception ignored) {
        }

        // 兜底：如果依然没有 appId，尝试从当前登录会话中通过 Token 提取所属应用身份 (Requirements 改进)
        if (StringUtils.isEmpty(targetAppId) && loginUser != null && StringUtils.isNotEmpty(loginUser.getAppId())) {
            targetAppId = loginUser.getAppId();
        }

        // 2. 检查是否为放行的匿名接口
        boolean isAnonymous = false;
        if (handler instanceof HandlerMethod) {
            HandlerMethod hm = (HandlerMethod) handler;
            isAnonymous = hm.hasMethodAnnotation(Anonymous.class)
                    || hm.getBeanType().isAnnotationPresent(Anonymous.class);
        }

        // 4. 鉴权变量预定义
        boolean isMainAppLogin = false;
        boolean isMainAppSuperAdmin = false;
        boolean hasImplementerRole = false;
        boolean isCreatorOfCurrentApp = false;

        if (loginUser != null && loginUser.getUser() != null) {
            // 是否处于主应用环境登录（即未绑定特定子应用 appId）
            isMainAppLogin = StringUtils.isEmpty(loginUser.getAppId());

            // 只有主应用环境下的 ID=1 超管才具备跨应用及访问主库的绝对权限 (Requirement 1)
            isMainAppSuperAdmin = SecurityUtils.isAdmin(loginUser.getId()) && isMainAppLogin;

            // 判定是否具备实施者角色标识 (Requirement 2 & 3)
            hasImplementerRole = loginUser.getUser().getRoles().stream()
                    .anyMatch(r -> "implementer".equals(r.getRoleKey()));

            // 如果处于主应用登录会话，判定当前用户是否为目标子应用的创建者 (Requirement 3: 创建者可回访主应用)
            // 只有主应用账户 ID 才具有与 ownerId 比较的意义，子应用账户 ID 可能会由于独立自增而冲突
            if (isMainAppLogin && StringUtils.isNotEmpty(targetAppId)) {
                Long ownerId = getAppOwnerId(targetAppId);
                isCreatorOfCurrentApp = (ownerId != null && ownerId.equals(loginUser.getId()));
                // 关键点：如果当前请求是子应用创建者在回访自己的子库，提升其在当前线程为管理员权限
                if (isCreatorOfCurrentApp) {
                    SecurityUtils.setAppCreator(true);
                }
            }
        }

        // 5. 情况处理
        // 情况 A：访问主库 (targetAppId 为空)
        if (StringUtils.isEmpty(targetAppId)) {
            // 匿名接口允许访问 (Requirement 5)
            if (isAnonymous) {
                APP_DS_SET.remove();
                return true;
            }
            // 未登录拦截
            if (loginUser == null || loginUser.getUser() == null) {
                throw new ServiceException(AppMessageConstants.USER_NOT_LOGIN, HttpStatus.UNAUTHORIZED);
            }
            // 允许：1.主应用超管； 2.主应用会话中的实施者； 3.当前子应用的实际创建者 (Requirement 1 & 3)
            if (isMainAppSuperAdmin || (hasImplementerRole && isMainAppLogin) || isCreatorOfCurrentApp) {
                APP_DS_SET.remove();
                return true;
            }
            // 如果用户本身属于子应用，但在访问主库路径（未带 X-App-Id），自动切换回其所属的子库
            // 这确保了 getInfo/getRouters 等通用接口在子应用会话下能正确指向其本库
            if (!isMainAppLogin) {
                DynamicDataSourceContextHolder.setDataSourceType(loginUser.getAppId());
                APP_DS_SET.set(Boolean.TRUE);
                return true;
            }
            // 默认主应用用户允许访问
            APP_DS_SET.remove();
            return true;
        }

        // 情况 B：访问子库 (targetAppId 不为空)

        // 匿名接口或带有短效票据的请求，直接放行并执行切库 (Requirement 5 & 资源预览场景)
        // 票据 (ticket) 场景适配浏览器原生加载资源的鉴权缺失
        if (isAnonymous || StringUtils.isNotEmpty(request.getParameter("ticket"))) {
            DynamicDataSourceContextHolder.setDataSourceType(targetAppId);
            APP_DS_SET.set(Boolean.TRUE);
            return true;
        }

        // 未登录且非匿名接口拦截
        if (loginUser == null || loginUser.getUser() == null) {
            throw new ServiceException(AppMessageConstants.USER_NOT_LOGIN, HttpStatus.UNAUTHORIZED);
        }

        // 主应用超管任意通行 (Requirement 1)
        if (isMainAppSuperAdmin) {
            DynamicDataSourceContextHolder.setDataSourceType(targetAppId);
            APP_DS_SET.set(Boolean.TRUE);
            return true;
        }

        // 如果用户本身就属于这个子应用 (Requirement 2 & 4)
        if (targetAppId.equals(loginUser.getAppId())) {
            DynamicDataSourceContextHolder.setDataSourceType(targetAppId);
            APP_DS_SET.set(Boolean.TRUE);
            return true;
        }

        // 实施者（创建者）跨应用访问其所有权的子应用 (Requirement 2)
        // 必须确保是主应用环境登录的账号，避免子应用本地账号 ID 碰撞越权
        if (hasImplementerRole && isMainAppLogin) {
            Long ownerId = getAppOwnerId(targetAppId);
            if (ownerId != null && ownerId.equals(loginUser.getId())) {
                DynamicDataSourceContextHolder.setDataSourceType(targetAppId);
                APP_DS_SET.set(Boolean.TRUE);
                return true;
            }
            // 如果是实施者但不是该应用所有者，且当前 session 绑定在其他子应用，抛出越权
            if (!isMainAppLogin) {
                throw new ServiceException(AppMessageConstants.CROSS_APP_DENIED, HttpStatus.WARN);
            }
            // 否则抛出无权访问
            throw new ServiceException(AppMessageConstants.APP_OWNER_ONLY, HttpStatus.WARN);
        }

        // 水平越权拦截：用户属于 A 应用，但尝试访问 B 应用 (Requirement 4)
        if (!isMainAppLogin && !targetAppId.equals(loginUser.getAppId())) {
            throw new ServiceException(AppMessageConstants.CROSS_APP_DENIED, HttpStatus.WARN);
        }

        // 兜底拦截
        throw new ServiceException(AppMessageConstants.APP_ACCESS_DENIED, HttpStatus.WARN);
    }

    /**
     * 获取应用的创建者ID（带缓存 60s）
     */
    private Long getAppOwnerId(String targetAppId) {
        long now = System.currentTimeMillis();
        long[] cached = ownerCache.get(targetAppId);
        if (cached != null && cached[1] > now) {
            return cached[0];
        }

        // 直接调用已具备 Redis 缓存能力的 Service 方法
        try {
            SysApp app = sysAppService.selectSysAppByAppKey(targetAppId);
            if (app != null && "0".equals(app.getStatus())) {
                Long ownerId = app.getOwnerId();
                if (ownerId != null) {
                    ownerCache.put(targetAppId, new long[] { ownerId, now + 60_000L });
                }
                return ownerId;
            }
        } catch (Exception e) {
            // 记录异常但不中断流程
            return null;
        }
        return null;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
            Object handler, Exception ex) throws Exception {
        // 清理创建者权限标识，防止线程池复用导致的权限污染
        SecurityUtils.clearAppCreator();

        // 只有当前请求是本拦截器设置了数据源，才清理，避免清掉其他 AOP 切面（如 @DataSource）设置的数据源
        // afterCompletion 无论正常还是异常都执行，确保 ThreadLocal 一定被清理
        if (Boolean.TRUE.equals(APP_DS_SET.get())) {
            DynamicDataSourceContextHolder.clearDataSourceType();
            APP_DS_SET.remove();
        }
    }

    /**
     * 从 URL 中提取 appId 参数
     */
    private String extractAppIdFromUrl(String url) {
        if (StringUtils.isEmpty(url)) {
            return null;
        }
        // 处理 query 参数: ?appId=xxx 或 &appId=xxx
        int start = url.indexOf("appId=");
        if (start != -1) {
            String sub = url.substring(start + 6);
            int end = sub.indexOf("&");
            return end == -1 ? sub : sub.substring(0, end);
        }
        // 处理路径参数: /app/xxx/...
        if (url.contains("/app/")) {
            String[] segments = url.split("/");
            for (int i = 0; i < segments.length - 1; i++) {
                if ("app".equals(segments[i])) {
                    return segments[i + 1];
                }
            }
        }
        return null;
    }
}
