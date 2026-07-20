package com.huidiandian.framework.web.service;

import java.util.HashMap;
import java.util.Map;
import java.util.Date;
import java.util.concurrent.TimeUnit;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import com.huidiandian.common.constant.CacheConstants;
import com.huidiandian.common.constant.Constants;
import com.huidiandian.common.core.domain.model.LoginUser;
import com.huidiandian.common.core.redis.RedisCache;
import com.huidiandian.common.utils.ServletUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.http.UserAgentUtils;
import com.huidiandian.common.utils.ip.AddressUtils;
import com.huidiandian.common.utils.ip.IpUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import com.huidiandian.common.core.domain.entity.SysRole;
import com.huidiandian.common.core.domain.entity.SysUser;

/**
 * token验证处理
 * 
 * @author huidiandian
 */
@Component
public class TokenService {
    private static final Logger log = LoggerFactory.getLogger(TokenService.class);

    // 令牌自定义标识
    @Value("${token.header}")
    private String header;

    // 令牌秘钥
    @Value("${token.secret}")
    private String secret;

    // 令牌有效期（默认30分钟）
    @Value("${token.expireTime}")
    private int expireTime;

    // 刷新令牌有效期（默认7天）
    @Value("${token.refreshTokenExpireTime:10080}")
    private int refreshTokenExpireTime;

    protected static final long MILLIS_SECOND = 1000;

    protected static final long MILLIS_MINUTE = 60 * MILLIS_SECOND;

    private static final Long MILLIS_MINUTE_TWENTY = 20 * 60 * 1000L;

    private static final String TOKEN_COOKIE_NAME = "HDD_TOKEN";

    @Autowired
    private RedisCache redisCache;

    /**
     * 获取用户身份信息
     * 
     * @return 用户信息
     */
    public LoginUser getLoginUser(HttpServletRequest request) {
        return getLoginUser(extractToken(request));
    }

    /**
     * 从请求中提取 access token（Authorization / query / Cookie）
     */
    public String extractToken(HttpServletRequest request) {
        return getToken(request);
    }

    /**
     * 判断是否为已过期的 JWT（非 JWT 或尚未过期返回 false）
     */
    public boolean isJwtExpired(String token) {
        if (StringUtils.isEmpty(token) || !token.contains(".")) {
            return false;
        }
        try {
            parseToken(token);
            return false;
        } catch (ExpiredJwtException e) {
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 为已有会话签发新的 access token（JWT），不轮换 refresh token
     */
    public String createAccessToken(LoginUser loginUser) {
        Map<String, Object> claims = new HashMap<>();
        claims.put(Constants.LOGIN_USER_KEY, loginUser.getToken());
        claims.put(Constants.JWT_USERNAME, loginUser.getUsername());
        return createToken(claims);
    }

    /**
     * 写入 access token HttpOnly Cookie（供 img/video 等原生请求携带）
     */
    public void setAccessTokenCookie(HttpServletResponse response, String accessToken) {
        Cookie cookie = new Cookie(TOKEN_COOKIE_NAME, accessToken);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setMaxAge(refreshTokenExpireTime * 60);
        response.addCookie(cookie);
    }

    /**
     * 获取用户身份信息
     *
     * @return 用户信息
     */
    public LoginUser getLoginUser(String token) {
        if (StringUtils.isNotEmpty(token)) {
            try {
                // 如果是特殊的游客令牌，仅允许针对文件预览相关接口的鉴权绕过，防止该后门被用于访问任意 API
                if ("guest".equals(token)) {
                    HttpServletRequest request = ServletUtils.getRequest();
                    if (request != null && request.getRequestURI().contains("/file/preview")) {
                        return createGuestUser();
                    } else {
                        log.warn("拦截到非法尝试复用 guest 令牌访问受保护接口: {}", request != null ? request.getRequestURI() : "");
                        return null;
                    }
                }
                // 如果是票据绑定的 UUID (不含点)，或者其他非 JWT 格式，直接尝试从缓存获取
                if (!token.contains(".")) {
                    return redisCache.getCacheObject(getTokenKey(token));
                }
                // JWT exp 仅为访问令牌寿命提示；会话以 Redis 为准。
                // 过期 JWT 仍解析 claims，避免正好 2 小时后因硬过期强制重新登录（刷新链路失败时尤甚）。
                Claims claims = parseTokenAllowExpired(token);
                // 解析对应的权限以及用户信息
                String uuid = (String) claims.get(Constants.LOGIN_USER_KEY);
                String userKey = getTokenKey(uuid);
                LoginUser user = redisCache.getCacheObject(userKey);
                return user;
            } catch (Exception e) {
                // 如果解析失败，可能依然是 UUID 或者过期，不做 ERROR 打印
                log.debug("获取用户信息失败'{}'", e.getMessage());
            }
        }
        return null;
    }

    /**
     * 设置用户身份信息
     */
    public void setLoginUser(LoginUser loginUser) {
        if (StringUtils.isNotNull(loginUser) && StringUtils.isNotEmpty(loginUser.getToken())) {
            refreshToken(loginUser);
        }
    }

    /**
     * 删除用户身份信息
     */
    public void delLoginUser(String token) {
        if (StringUtils.isNotEmpty(token)) {
            String userKey = getTokenKey(token);
            redisCache.deleteObject(userKey);
        }
    }

    /**
     * 创建令牌
     * 
     * @param loginUser 用户信息
     * @return 令牌
     */
    public Map<String, Object> createToken(LoginUser loginUser) {
        String token = IdUtils.fastUUID();
        loginUser.setToken(token);
        setUserAgent(loginUser);

        // 绑定刷新令牌至 loginUser 并创建，以便在之后 refreshToken 时可一并对其更新有效期
        String refreshToken = createRefreshToken(loginUser);
        refreshToken(loginUser);

        Map<String, Object> claims = new HashMap<>();
        claims.put(Constants.LOGIN_USER_KEY, token);
        claims.put(Constants.JWT_USERNAME, loginUser.getUsername());

        String accessToken = createToken(claims);

        Map<String, Object> rspMap = new HashMap<>();
        rspMap.put(Constants.ACCESS_TOKEN, accessToken);
        rspMap.put(Constants.REFRESH_TOKEN, refreshToken);
        return rspMap;
    }

    /**
     * 创建刷新令牌
     * 
     * @param loginUser 用户信息
     * @return 刷新令牌
     */
    public String createRefreshToken(LoginUser loginUser) {
        String refreshToken = IdUtils.fastUUID();
        loginUser.setRefreshToken(refreshToken);
        String refreshKey = getRefreshKey(refreshToken);
        redisCache.setCacheObject(refreshKey, loginUser.getToken(), refreshTokenExpireTime, TimeUnit.MINUTES);
        return refreshToken;
    }

    /**
     * 刷新令牌
     * 
     * @param refreshToken 刷新令牌
     * @return 新令牌对
     */
    public Map<String, Object> refreshAccessToken(String refreshToken) {
        String refreshKey = getRefreshKey(refreshToken);
        String uuid = redisCache.getCacheObject(refreshKey);
        if (StringUtils.isEmpty(uuid)) {
            // 并发刷新宽限期容错逻辑：在 5 分钟内如果收到并发刷新的旧 refreshToken，直接返回上一次生成的新 token 响应
            Map<String, Object> cachedRsp = redisCache.getCacheObject("used_refresh_token:" + refreshToken);
            if (cachedRsp != null) {
                log.info("触发并发刷新令牌宽限期保护，直接返回上一次生成的令牌: {}", refreshToken);
                return cachedRsp;
            }
            return null;
        }

        // 获取登录用户信息
        String userKey = getTokenKey(uuid);
        LoginUser loginUser = redisCache.getCacheObject(userKey);

        // 轮换机制 (Rotate): 使得旧的 refresh_token 失效
        redisCache.deleteObject(refreshKey);
        // 清理旧的 access token 关联 of 会话信息，防止在线用户列表中由于频繁刷新产生多条重复记录
        redisCache.deleteObject(userKey);

        if (StringUtils.isNull(loginUser)) {
            // 说明彻底失效了
            return null;
        }

        // 生成新的 token 对
        Map<String, Object> rspMap = createToken(loginUser);

        // 将旧的 refreshToken 标记为已消费，并在 Redis 缓存 5 分钟，保存对应的新 Token 信息，用于支持并发请求时的宽限期容错
        // 原 30 秒窗口在多标签页场景下不够用（后台标签页可能延迟处理 401），增大到 5 分钟
        redisCache.setCacheObject("used_refresh_token:" + refreshToken, rspMap, 300, TimeUnit.SECONDS);

        return rspMap;
    }

    /**
     * 验证令牌有效期，相差不足20分钟，自动刷新缓存
     * 
     * @param loginUser 登录信息
     * @return 令牌
     */
    public void verifyToken(LoginUser loginUser) {
        if (loginUser == null || "guest".equals(loginUser.getToken())) {
            return;
        }
        long expireTime = loginUser.getExpireTime();
        long currentTime = System.currentTimeMillis();
        if (expireTime - currentTime <= MILLIS_MINUTE_TWENTY) {
            refreshToken(loginUser);
        }
    }

    /**
     * 刷新令牌有效期
     * 
     * @param loginUser 登录信息
     */
    public void refreshToken(LoginUser loginUser) {
        loginUser.setLoginTime(System.currentTimeMillis());
        loginUser.setExpireTime(loginUser.getLoginTime() + expireTime * MILLIS_MINUTE);
        // 根据uuid将loginUser缓存
        String userKey = getTokenKey(loginUser.getToken());
        // 缓存 LoginUser 的有效期应为刷新令牌的有效期，以防止令牌过期后续不到信息
        redisCache.setCacheObject(userKey, loginUser, refreshTokenExpireTime, TimeUnit.MINUTES);

        // 刷新 refreshToken 的有效期，防止持续活跃导致 refresh_token 在 7 天绝对过期后无法刷新
        if (StringUtils.isNotEmpty(loginUser.getRefreshToken())) {
            String refreshKey = getRefreshKey(loginUser.getRefreshToken());
            if (redisCache.hasKey(refreshKey)) {
                redisCache.expire(refreshKey, refreshTokenExpireTime, TimeUnit.MINUTES);
            }
        }
    }

    /**
     * 设置用户代理信息
     * 
     * @param loginUser 登录信息
     */
    public void setUserAgent(LoginUser loginUser) {
        String userAgent = ServletUtils.getRequest().getHeader("User-Agent");
        String ip = IpUtils.getIpAddr();
        loginUser.setIpaddr(ip);
        loginUser.setLoginLocation(AddressUtils.getRealAddressByIP(ip));
        loginUser.setBrowser(UserAgentUtils.getBrowser(userAgent));
        loginUser.setOs(UserAgentUtils.getOperatingSystem(userAgent));
        // 注意：appId 是登录时一次性确定的会话身份，不在此处根据请求头设置，
        // 否则刷新令牌（refreshAccessToken -> createToken -> setUserAgent）会用当前请求的
        // X-App-Id 覆盖会话身份，导致多应用多标签场景下身份漂移、被越权拦截而误判需重新登录。
    }

    /**
     * 从数据声明生成令牌
     *
     * @param claims 数据声明
     * @return 令牌
     */
    private String createToken(Map<String, Object> claims) {
        long now = System.currentTimeMillis();
        long expirationTime = now + expireTime * MILLIS_MINUTE;

        String token = Jwts.builder()
                .setClaims(claims)
                .setExpiration(new Date(expirationTime))
                .signWith(SignatureAlgorithm.HS512, secret).compact();
        return token;
    }

    /**
     * 从令牌中获取数据声明
     *
     * @param token 令牌
     * @return 数据声明
     */
    private Claims parseToken(String token) {
        return Jwts.parser()
                .setSigningKey(secret)
                .parseClaimsJws(token)
                .getBody();
    }

    /**
     * 解析 JWT；若仅因过期失败，仍返回 claims（签名校验已通过）。
     * 会话是否有效由 Redis 中的 LoginUser 决定，而非 JWT exp。
     */
    private Claims parseTokenAllowExpired(String token) {
        try {
            return parseToken(token);
        } catch (ExpiredJwtException e) {
            return e.getClaims();
        }
    }

    /**
     * 从令牌中获取用户名
     *
     * @param token 令牌
     * @return 用户名
     */
    public String getUsernameFromToken(String token) {
        Claims claims = parseToken(token);
        return claims.getSubject();
    }

    /**
     * 获取请求token
     *
     * @param request
     * @return token
     */
    private String getToken(HttpServletRequest request) {
        String token = request.getHeader(header);
        if (StringUtils.isNotEmpty(token) && token.startsWith(Constants.TOKEN_PREFIX)) {
            token = token.replace(Constants.TOKEN_PREFIX, "");
        }
        // 若 header 中没有 token，尝试从 query 参数读取
        if (StringUtils.isEmpty(token)) {
            token = request.getParameter("token");
        }
        // 若依然没有，尝试从 Cookie 读取（浏览器原生标签如 <img>/<video> 会自动携带）
        if (StringUtils.isEmpty(token)) {
            Cookie[] cookies = request.getCookies();
            if (cookies != null) {
                for (Cookie cookie : cookies) {
                    if (TOKEN_COOKIE_NAME.equals(cookie.getName())) {
                        token = cookie.getValue();
                        break;
                    }
                }
            }
        }
        return token;
    }

    private String getTokenKey(String uuid) {
        return CacheConstants.LOGIN_TOKEN_KEY + uuid;
    }

    private String getRefreshKey(String refreshToken) {
        return CacheConstants.REFRESH_TOKEN_KEY + refreshToken;
    }

    /**
     * 手动构造游客登录信息 (用于处理匿名文件访问票据)
     */
    private LoginUser createGuestUser() {
        SysUser sysUser = new SysUser();
        sysUser.setId(-1L);
        sysUser.setUserName("tourist");
        sysUser.setNickName("游客");
        List<SysRole> roles = new ArrayList<>();
        SysRole role = new SysRole();
        role.setId(-1L);
        role.setRoleKey("guest");
        role.setRoleName("游客");
        roles.add(role);
        sysUser.setRoles(roles);
        LoginUser guestUser = new LoginUser(sysUser, new HashSet<>());
        guestUser.setId(-1L);
        guestUser.setToken("guest");
        // 设置极长的有效期，防止 NPE 且不触发 verifyToken 刷新逻辑
        guestUser.setExpireTime(Long.MAX_VALUE);
        return guestUser;
    }
}
