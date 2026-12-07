package com.huidiandian.framework.web.service;

import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import java.util.Map;
import com.huidiandian.common.constant.CacheConstants;
import com.huidiandian.common.constant.Constants;
import com.huidiandian.common.constant.UserConstants;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.core.domain.model.LoginUser;
import com.huidiandian.common.core.redis.RedisCache;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.exception.user.BlackListException;
import com.huidiandian.common.exception.user.CaptchaException;
import com.huidiandian.common.exception.user.CaptchaExpireException;
import com.huidiandian.common.exception.user.UserNotExistsException;
import com.huidiandian.common.exception.user.UserPasswordNotMatchException;
import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.utils.MessageUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.ip.IpUtils;
import com.huidiandian.framework.manager.AsyncManager;
import com.huidiandian.framework.manager.factory.AsyncFactory;
import com.huidiandian.framework.security.context.AuthenticationContextHolder;
import com.huidiandian.system.service.ISysConfigService;
import com.huidiandian.system.service.ISysUserService;

/**
 * 登录校验方法
 * 
 * @author huidiandian
 */
@Component
public class SysLoginService
{
    @Autowired
    private TokenService tokenService;

    @Resource
    private AuthenticationManager authenticationManager;

    @Autowired
    private RedisCache redisCache;
    
    @Autowired
    private ISysUserService userService;

    @Autowired
    private ISysConfigService configService;

    /**
     * 登录验证
     * 
     * @param username 用户名
     * @param password 密码
     * @param code 验证码
     * @param uuid 唯一标识
     * @param appId 应用ID
     * @return 结果
     */
    public Map<String, Object> login(String username, String password, String code, String uuid, String appId)
    {
        // 鉴权查库必须在目标应用数据源上执行：即使 Header 漏传，也按 appId 显式切库
        boolean dsPushed = false;
        if (StringUtils.isNotEmpty(appId) && !"_MAIN_".equals(appId))
        {
            DynamicDataSourceContextHolder.setDataSourceType(appId);
            dsPushed = true;
        }
        try
        {
            // 验证码校验
            validateCaptcha(username, code, uuid);
            // 登录前置校验
            loginPreCheck(username, password);
            // 用户验证
            Authentication authentication = null;
            try
            {
                UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(username, password);
                AuthenticationContextHolder.setContext(authenticationToken);
                // 该方法会去调用UserDetailsServiceImpl.loadUserByUsername
                authentication = authenticationManager.authenticate(authenticationToken);
            }
            catch (Exception e)
            {
                if (e instanceof BadCredentialsException)
                {
                    AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.LOGIN_FAIL, MessageUtils.message("user.password.not.match")));
                    throw new UserPasswordNotMatchException();
                }
                else
                {
                    AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.LOGIN_FAIL, e.getMessage()));
                    throw new ServiceException(e.getMessage());
                }
            }
            finally
            {
                AuthenticationContextHolder.clearContext();
            }
            AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.LOGIN_SUCCESS, MessageUtils.message("user.login.success")));
            LoginUser loginUser = (LoginUser) authentication.getPrincipal();
            // 设置登录的应用ID，作为会话身份一次性确定：子应用登录绑定其 appKey，主应用登录（空或 _MAIN_）置空。
            // 该身份在整个会话生命周期内保持稳定，不随刷新令牌漂移。
            if (StringUtils.isNotEmpty(appId) && !"_MAIN_".equals(appId))
            {
                loginUser.setAppId(appId);
            }
            else
            {
                loginUser.setAppId(null);
            }
            recordLoginInfo(loginUser.getId());
            // 生成token
            return tokenService.createToken(loginUser);
        }
        finally
        {
            if (dsPushed)
            {
                DynamicDataSourceContextHolder.poll();
            }
        }
    }

    /**
     * 校验验证码
     * 
     * @param username 用户名
     * @param code 验证码
     * @param uuid 唯一标识
     * @return 结果
     */
    public void validateCaptcha(String username, String code, String uuid)
    {
        boolean captchaEnabled = configService.selectCaptchaEnabled();
        if (captchaEnabled)
        {
            String verifyKey = CacheConstants.CAPTCHA_CODE_KEY + StringUtils.nvl(uuid, "");
            String captcha = redisCache.getCacheObject(verifyKey);
            if (captcha == null)
            {
                AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.LOGIN_FAIL, MessageUtils.message("user.jcaptcha.expire")));
                throw new CaptchaExpireException();
            }
            redisCache.deleteObject(verifyKey);
            if (!code.equalsIgnoreCase(captcha))
            {
                AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.LOGIN_FAIL, MessageUtils.message("user.jcaptcha.error")));
                throw new CaptchaException();
            }
        }
    }

    /**
     * 登录前置校验
     * @param username 用户名
     * @param password 用户密码
     */
    public void loginPreCheck(String username, String password)
    {
        // 用户名或密码为空 错误
        if (StringUtils.isEmpty(username) || StringUtils.isEmpty(password))
        {
            AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.LOGIN_FAIL, MessageUtils.message("not.null")));
            throw new UserNotExistsException();
        }
        // 密码如果不在指定范围内 错误
        if (password.length() < UserConstants.PASSWORD_MIN_LENGTH
                || password.length() > UserConstants.PASSWORD_MAX_LENGTH)
        {
            AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.LOGIN_FAIL, MessageUtils.message("user.password.not.match")));
            throw new UserPasswordNotMatchException();
        }
        // 用户名不在指定范围内 错误
        if (username.length() < UserConstants.USERNAME_MIN_LENGTH
                || username.length() > UserConstants.USERNAME_MAX_LENGTH)
        {
            AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.LOGIN_FAIL, MessageUtils.message("user.password.not.match")));
            throw new UserPasswordNotMatchException();
        }
        // IP黑名单校验
        String blackStr = configService.selectConfigByKey("sys.login.blackIPList");
        if (IpUtils.isMatchedIp(blackStr, IpUtils.getIpAddr()))
        {
            AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.LOGIN_FAIL, MessageUtils.message("login.blocked")));
            throw new BlackListException();
        }
    }

    /**
     * 记录登录信息
     *
     * @param userId 用户ID
     */
    public void recordLoginInfo(Long userId)
    {
        userService.updateLoginInfo(userId, IpUtils.getIpAddr(), DateUtils.getNowDate());
    }
}
