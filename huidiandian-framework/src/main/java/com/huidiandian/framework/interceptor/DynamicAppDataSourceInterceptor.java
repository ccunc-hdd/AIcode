package com.huidiandian.framework.interceptor;

import com.huidiandian.common.constant.AppMessageConstants;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.huidiandian.common.utils.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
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
import java.io.IOException;
import java.util.Map;
import java.util.Set;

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

    /** 应用上下文 Cookie 名称，供 iframe 内同源请求继承应用标识 */
    private static final String APP_ID_COOKIE = "HD-APP-ID";

    private static final String DRAG_PREFIX = "/drag/";

    private static final Set<String> DRAG_WRITE_ACTIONS = Set.of(
            "add", "edit", "save", "update", "delete", "deleteBatch", "physicalDelete",
            "recoveryDelete", "clearRecovery", "copyPage", "saveCompToPage", "importDragConfig",
            "addVisitsNumber");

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
        // 如果是异步派发请求（例如 SSE/WebSocket 异步请求完成后的 loop-back），直接放行
        if (jakarta.servlet.DispatcherType.ASYNC.equals(request.getDispatcherType())) {
            return true;
        }
        // 大屏 JS/CSS、字体和图片不参与应用切库，避免 Referer 中的 appId 被误判为越权访问
        if (isDragStaticResource(request)) {
            APP_DS_SET.remove();
            return true;
        }

        // 1. 获取目标切库的 App-Id
        // 识别顺序：X-App-Id 头 -> X-App-Id 参数(上传兼容) -> appId 查询参数 -> 应用上下文 Cookie
        String targetAppId = request.getHeader("X-App-Id");
        if (StringUtils.isEmpty(targetAppId)) {
            targetAppId = request.getParameter("X-App-Id");
        }
        if (StringUtils.isEmpty(targetAppId)) {
            targetAppId = request.getParameter("appId");
        }
        // 报表设计器/预览/导出页内请求，由页面注入脚本或应用上下文 Cookie 携带
        if (StringUtils.isEmpty(targetAppId)) {
            targetAppId = readAppIdCookie(request);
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

        // 前端已发布低代码页面在无 /app 前缀的主应用场景下会把 appId=null 直接写入 X-App-Id 头，
        // 浏览器会序列化为字符串 "null"；此处归一化为空，避免被误判为真实应用导致切库失败
        if (StringUtils.isNotEmpty(targetAppId)) {
            String trimmedAppId = targetAppId.trim();
            if ("null".equalsIgnoreCase(trimmedAppId) || "undefined".equalsIgnoreCase(trimmedAppId)) {
                targetAppId = "";
            }
        }

        // 解析前端约定的主环境显式标识
        boolean isExplicitMain = "_MAIN_".equals(targetAppId);
        if (isExplicitMain) {
            targetAppId = ""; // 置为空以适配下文“访问主库”的核心逻辑
        }

        // 3. 获取当前登录用户 (使用 try-catch 防止未登录异常)
        LoginUser loginUser = null;
        try {
            loginUser = SecurityUtils.getLoginUser();
        } catch (Exception ignored) {
        }

        // 4. 判定鉴权身份变量 (提前计算用于兜底逻辑)
        boolean hasImplementerRole = false;
        boolean isPlatformAdmin = false;
        if (loginUser != null && loginUser.getUser() != null) {
            hasImplementerRole = loginUser.getUser().getRoles().stream()
                    .anyMatch(r -> "implementer".equals(r.getRoleKey()));
            isPlatformAdmin = SecurityUtils.isAdmin(loginUser.getId());
        }

        // 兜底：未带 App 标识且未显式声明主库时，用会话绑定的 appId 切库。
        // 子应用会话（含实施者在该子应用登录）必须回本库，否则 getInfo 会在主库算 permissions 得到空集。
        // 主应用会话（loginUser.appId 为空）不走此兜底；显式 _MAIN_ 也不走。
        if (StringUtils.isEmpty(targetAppId) && !isExplicitMain && loginUser != null
                && StringUtils.isNotEmpty(loginUser.getAppId())) {
            targetAppId = loginUser.getAppId();
        }

        // 大屏写接口禁止静默落到默认库，避免“保存成功但应用里看不到”或覆盖示例屏
        if (StringUtils.isEmpty(targetAppId) && isDragWriteRequest(request)) {
            writeMissingDragContext(response);
            return false;
        }

        // 2. 检查是否为放行的匿名接口
        boolean isAnonymous = false;
        if (handler instanceof HandlerMethod) {
            HandlerMethod hm = (HandlerMethod) handler;
            isAnonymous = hm.hasMethodAnnotation(Anonymous.class)
                    || hm.getBeanType().isAnnotationPresent(Anonymous.class);
        }

        boolean isMainAppLogin = false;
        boolean isMainAppSuperAdmin = false;
        boolean isCreatorOfCurrentApp = false;

        if (loginUser != null && loginUser.getUser() != null) {
            // 是否处于主应用环境登录（即未绑定特定子应用 appId）
            isMainAppLogin = StringUtils.isEmpty(loginUser.getAppId());

            // 平台超管判定：移除对 isMainAppLogin 的硬性依赖，支持其在任何 Session 状态下回访主库
            isMainAppSuperAdmin = isPlatformAdmin;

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
        // 情况 A：访问主库 (targetAppId 为空；含显式 _MAIN_)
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
            // 子应用会话未显式访问主库时，绝不能留在主库（实施者/超管同理）
            if (!isMainAppLogin && !isExplicitMain) {
                DynamicDataSourceContextHolder.setDataSourceType(loginUser.getAppId());
                APP_DS_SET.set(Boolean.TRUE);
                return true;
            }
            // 允许访问主库：1.平台超管；2.实施者；3.当前子应用创建者（主会话回访）；4.主应用用户
            if (isMainAppSuperAdmin || hasImplementerRole || isCreatorOfCurrentApp || isMainAppLogin) {
                APP_DS_SET.remove();
                return true;
            }
            // 子应用会话却显式要求主库：无主库身份时拒绝
            throw new ServiceException(AppMessageConstants.APP_ACCESS_DENIED, HttpStatus.WARN);
        }

        // 情况 B：访问子库 (targetAppId 不为空)

        // 匿名接口直接放行并执行切库
        if (isAnonymous) {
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
            return allowAppRequest(request, response, targetAppId);
        }

        // 如果用户本身就属于这个子应用 (Requirement 2 & 4)
        if (targetAppId.equals(loginUser.getAppId())) {
            return allowAppRequest(request, response, targetAppId);
        }

        // 主应用会话下的子应用创建者可访问子库（与情况 A 的 isCreatorOfCurrentApp 对齐）
        // 否则主会话进入 /app/{appKey} 后 iframe 带 X-App-Id 调 warm-flow 会被误拦
        if (isCreatorOfCurrentApp) {
            return allowAppRequest(request, response, targetAppId);
        }

        // 实施者（创建者）跨应用访问其所有权的子应用 (Requirement 2)
        // 优化：不再苛刻要求 isMainAppLogin 必须为 true，以防止同账号双开导致的 Session 污染误拦
        if (hasImplementerRole) {
            Long ownerId = getAppOwnerId(targetAppId);
            if (ownerId != null && ownerId.equals(loginUser.getId())) {
                return allowAppRequest(request, response, targetAppId);
            }
            // 如果不是该应用所有者，且当前 session 判定不是主登录（确实是纯子应用账号或被污染跨库），抛出越权
            if (!isMainAppLogin) {
                throw new ServiceException(AppMessageConstants.CROSS_APP_DENIED, HttpStatus.WARN);
            }
            // 否则抛出拥有者权限拦截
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
     * 子应用请求已通过权限校验后切库；大屏列表与分享入口同时写入会话级应用上下文 Cookie。
     */
    private boolean allowAppRequest(HttpServletRequest request, HttpServletResponse response, String targetAppId) {
        DynamicDataSourceContextHolder.setDataSourceType(targetAppId);
        APP_DS_SET.set(Boolean.TRUE);
        String path = resolveRequestPath(request);
        if ("/drag/list".equals(path) || path.startsWith("/drag/share/view/")) {
            ResponseCookie cookie = ResponseCookie.from(APP_ID_COOKIE, targetAppId)
                    .path("/")
                    .httpOnly(true)
                    .sameSite("Lax")
                    .build();
            response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        }
        return true;
    }

    private boolean isDragStaticResource(HttpServletRequest request) {
        if (!"GET".equalsIgnoreCase(request.getMethod()) && !"HEAD".equalsIgnoreCase(request.getMethod())) {
            return false;
        }
        String path = resolveRequestPath(request);
        return path.startsWith("/drag/lib/") || path.startsWith("/drag/list/core/")
                || "/drag/favicon.ico".equals(path);
    }

    private boolean isDragWriteRequest(HttpServletRequest request) {
        String path = resolveRequestPath(request);
        if (!path.startsWith(DRAG_PREFIX)) {
            return false;
        }
        String action = path.substring(path.lastIndexOf('/') + 1);
        return DRAG_WRITE_ACTIONS.contains(action);
    }

    private String resolveRequestPath(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (contextPath != null && !contextPath.isEmpty() && uri.startsWith(contextPath)) {
            uri = uri.substring(contextPath.length());
        }
        if (uri.startsWith("/common/")) {
            return uri.substring("/common".length());
        }
        if (uri.startsWith("/prod-api/")) {
            return uri.substring("/prod-api".length());
        }
        return uri;
    }

    private void writeMissingDragContext(HttpServletResponse response) throws IOException {
        response.setStatus(HttpStatus.BAD_REQUEST);
        response.setContentType("application/json;charset=UTF-8");
        JSONObject body = new JSONObject();
        body.put("success", false);
        body.put("code", HttpStatus.BAD_REQUEST);
        body.put("message", "大屏写操作缺少应用上下文，请从子应用的大屏设计入口重新打开");
        response.getWriter().write(body.toJSONString());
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
            if (app != null) {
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

        // 无论当前请求是否是被本拦截器设置了数据源，都强制清理（绝对防御异常流中断导致的 ThreadLocal 污染）
        DynamicDataSourceContextHolder.clearDataSourceType();
        APP_DS_SET.remove();
    }

    /**
     * 读取应用上下文 Cookie（HD-APP-ID），用于 iframe、新窗口等无法设置自定义头的请求。
     */
    private String readAppIdCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (APP_ID_COOKIE.equals(cookie.getName())) {
                return StringUtils.isEmpty(cookie.getValue()) ? null : cookie.getValue();
            }
        }
        return null;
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
