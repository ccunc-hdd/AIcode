package com.huidiandian.common.constant;

/**
 * 缓存的key 常量
 * 
 * @author huidiandian
 */
public class CacheConstants {
    /**
     * 登录用户 redis key
     */
    public static final String LOGIN_TOKEN_KEY = "login_tokens:";

    /**
     * 刷新令牌 redis key
     */
    public static final String REFRESH_TOKEN_KEY = "refresh_tokens:";

    /**
     * 验证码 redis key
     */
    public static final String CAPTCHA_CODE_KEY = "captcha_codes:";

    /**
     * 短信验证码 redis key
     */
    public static final String SMS_CODE_KEY = "sms:code:";

    /**
     * 短信发送频控-手机号 redis key
     */
    public static final String SMS_LIMIT_PHONE_KEY = "sms:limit:phone:";

    /**
     * 短信发送频控-IP redis key
     */
    public static final String SMS_LIMIT_IP_KEY = "sms:limit:ip:";

    /**
     * 参数管理 cache key
     */
    public static final String SYS_CONFIG_KEY = "sys_config:";

    /**
     * 字典管理 cache key
     */
    public static final String SYS_DICT_KEY = "sys_dict:";

    /**
     * 通用类别树管理 cache key
     */
    public static final String SYS_CATEGORY_TREE_KEY = "sys_category_tree:";

    /**
     * 防重提交 redis key
     */
    public static final String REPEAT_SUBMIT_KEY = "repeat_submit:";

    /**
     * 限流 redis key
     */
    public static final String RATE_LIMIT_KEY = "rate_limit:";

    /**
     * 登录账户密码错误次数 redis key
     */
    public static final String PWD_ERR_CNT_KEY = "pwd_err_cnt:";

    /**
     * AI模型配置 cache key
     */
    public static final String AI_CONFIG_KEY = "ai_config:";

    /**
     * 应用管理 cache key
     */
    public static final String SYS_APP_KEY = "sys_app:";

    /**
     * 用户门户个性化配置 cache key
     */
    public static final String SYS_PORTAL_CONFIG_KEY = "sys_portal_config:";
}
