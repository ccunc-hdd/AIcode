package com.huidiandian.thirdparty.utils;

import com.aliyun.tea.TeaException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

/**
 * 阿里云异常处理工具类
 */
public class AliyunExceptionUtils {
    private static final Logger log = LoggerFactory.getLogger(AliyunExceptionUtils.class);

    /**
     * 提取阿里云 SDK 异常中的纯文本错误消息
     *
     * @param e 异常对象
     * @return 简化后的错误消息
     */
    public static String getErrorMessage(Exception e) {
        if (e == null) {
            return "未知错误";
        }

        if (e instanceof TeaException) {
            TeaException te = (TeaException) e;
            // 尝试从 data 映射中获取 Message
            Map<String, Object> data = te.getData();
            if (data != null) {
                Object message = data.get("Message");
                if (message != null) {
                    return message.toString();
                }
                Object code = data.get("Code");
                if (code != null) {
                    return "阿里云错误: " + code.toString();
                }
            }
            return te.getMessage();
        }

        // 处理其他包装类异常
        Throwable cause = e.getCause();
        if (cause instanceof TeaException) {
            return getErrorMessage((Exception) cause);
        }

        String msg = e.getMessage();
        if (msg != null && msg.contains("Specified access key is not found")) {
            return "阿里云鉴权失败：AccessKey 无效";
        }

        return msg != null ? msg : e.getClass().getSimpleName();
    }
}
