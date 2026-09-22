package com.huidiandian.common.enums;

/**
 * 用户状态
 * 
 * @author huidiandian
 */
public enum UserStatus
{
    /** 账号正常（status） */
    OK("0", "正常"),
    /** 账号停用（status） */
    DISABLE("1", "停用"),
    /** 账号待审核（status，自定义注册 needAudit 时写入） */
    PENDING("2", "待审核"),
    /** 账号已删除（del_flag，非 status） */
    DELETED("2", "删除");

    private final String code;
    private final String info;

    UserStatus(String code, String info)
    {
        this.code = code;
        this.info = info;
    }

    public String getCode()
    {
        return code;
    }

    public String getInfo()
    {
        return info;
    }
}
