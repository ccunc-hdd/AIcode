package com.huidiandian.lowcode.domain;

import java.io.Serializable;

/**
 * 低代码 AMIS 专用接口响应包装类
 * AMIS 强依赖 status 字段来判断请求是否成功（0 表示成功，非 0 表示失败）
 * 这与 RuoYi 默认的 AjaxResult (code: 200) 不同，特此封装。
 */
public class AmisResult<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 状态码，0 表示成功，非 0 表示失败 */
    private int status;

    /** 提示信息 */
    private String msg;

    /** 业务数据 */
    private T data;

    public AmisResult() {
    }

    public AmisResult(int status, String msg, T data) {
        this.status = status;
        this.msg = msg;
        this.data = data;
    }

    public static <T> AmisResult<T> success(T data) {
        return new AmisResult<>(0, "操作成功", data);
    }

    public static <T> AmisResult<T> success(String msg, T data) {
        return new AmisResult<>(0, msg, data);
    }

    public static <T> AmisResult<T> error(String msg) {
        return new AmisResult<>(500, msg, null);
    }

    public static <T> AmisResult<T> error(int status, String msg) {
        return new AmisResult<>(status, msg, null);
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public String getMsg() {
        return msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }
}
