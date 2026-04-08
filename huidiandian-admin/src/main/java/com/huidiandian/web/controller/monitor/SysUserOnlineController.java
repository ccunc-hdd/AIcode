package com.huidiandian.web.controller.monitor;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.constant.CacheConstants;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.core.domain.model.LoginUser;
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.common.core.redis.RedisCache;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.system.domain.SysUserOnline;
import com.huidiandian.system.service.ISysUserOnlineService;
import com.huidiandian.common.annotation.RateLimiter;
import com.huidiandian.common.enums.LimitType;
import com.huidiandian.common.utils.ServletUtils;
import com.huidiandian.system.domain.SysApp;

/**
 * 在线用户监控
 * 
 * @author huidiandian
 */
@RateLimiter(time = 60, count = 120, limitType = LimitType.IP)
@RestController
@RequestMapping("/monitor/online")
public class SysUserOnlineController extends BaseController {
    @Autowired
    private ISysUserOnlineService userOnlineService;

    @Autowired
    private RedisCache redisCache;

    @Value("${huidiandian.name}")
    private String name;

    @PreAuthorize("@ss.hasPermi('monitor:online:list')")
    @GetMapping("/list")
    public TableDataInfo list(String ipaddr, String userName, String appId) {
        String headerAppId = ServletUtils.getRequest().getHeader("X-App-Id");
        // 优先使用 Header 中的 appId 进行过滤
        String filterAppId = StringUtils.isNotEmpty(headerAppId) ? headerAppId : appId;
        
        Collection<String> keys = redisCache.keys(CacheConstants.LOGIN_TOKEN_KEY + "*");
        List<SysUserOnline> userOnlineList = new ArrayList<SysUserOnline>();
        
        // 只有主应用时预查应用列表，用于回显应用名称
        Map<String, String> appNameMap = new HashMap<>();
        if (StringUtils.isEmpty(headerAppId)) {
            Collection<String> appKeys = redisCache.keys(CacheConstants.SYS_APP_KEY + "*");
            for (String cacheKey : appKeys) {
                SysApp app = redisCache.getCacheObject(cacheKey);
                if (app != null) {
                    appNameMap.put(app.getAppKey(), app.getAppName());
                }
            }
        }

        for (String key : keys) {
            LoginUser user = redisCache.getCacheObject(key);
            if (StringUtils.isNotEmpty(filterAppId) && !filterAppId.equals(user.getAppId())) {
                continue;
            }
            SysUserOnline userOnline = null;
            if (StringUtils.isNotEmpty(ipaddr) && StringUtils.isNotEmpty(userName)) {
                userOnline = userOnlineService.selectOnlineByInfo(ipaddr, userName, user);
            } else if (StringUtils.isNotEmpty(ipaddr)) {
                userOnline = userOnlineService.selectOnlineByIpaddr(ipaddr, user);
            } else if (StringUtils.isNotEmpty(userName) && StringUtils.isNotNull(user.getUser())) {
                userOnline = userOnlineService.selectOnlineByUserName(userName, user);
            } else {
                userOnline = userOnlineService.loginUserToUserOnline(user);
            }

            if (userOnline != null) {
                if (StringUtils.isNotEmpty(userOnline.getAppId())) {
                    userOnline.setAppName(appNameMap.getOrDefault(userOnline.getAppId(), userOnline.getAppId()));
                } else {
                    userOnline.setAppName(name);
                }
                userOnlineList.add(userOnline);
            }
        }
        Collections.sort(userOnlineList, (o1, o2) -> o2.getLoginTime().compareTo(o1.getLoginTime()));
        return getDataTable(userOnlineList);
    }

    /**
     * 强退用户
     */
    @PreAuthorize("@ss.hasPermi('monitor:online:forceLogout')")
    @Log(title = "在线用户", businessType = BusinessType.FORCE)
    @DeleteMapping("/{tokenId}")
    public AjaxResult forceLogout(@PathVariable String tokenId) {
        String appId = ServletUtils.getRequest().getHeader("X-App-Id");
        if (StringUtils.isNotEmpty(appId)) {
            LoginUser loginUser = redisCache.getCacheObject(CacheConstants.LOGIN_TOKEN_KEY + tokenId);
            if (loginUser == null || !appId.equals(loginUser.getAppId())) {
                return error("非法操作");
            }
        }
        redisCache.deleteObject(CacheConstants.LOGIN_TOKEN_KEY + tokenId);
        return success();
    }
}
