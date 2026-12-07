package com.huidiandian.common.constant;

/**
 * 应用异常提示信息常量
 * 
 * @author huidiandian
 */
public class AppMessageConstants {
    /**
     * 无权访问当前应用
     */
    public static final String APP_ACCESS_DENIED = "您无权访问当前应用";

    /**
     * 无权限访问非本人创建的应用
     */
    public static final String APP_OWNER_ONLY = "无权限访问非本人创建的应用";

    /**
     * 访问受限：未登录或无效的用户会话
     */
    public static final String USER_NOT_LOGIN = "访问受限：未登录或无效的用户会话";

    /**
     * 操作数据源鉴权异常
     */
    public static final String DS_AUTH_ERROR = "操作数据源鉴权异常";
    
    /**
     * 禁止跨应用越权访问
     */
    public static final String CROSS_APP_DENIED = "您无权访问此应用";

    /**
     * 请选择子应用后再进行操作
     */
    public static final String SELECT_APP_FIRST = "请选择子应用后再进行操作";
}
