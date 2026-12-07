package com.huidiandian.system.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 应用复制请求。
 */
public class SysAppCopyRequest {

    @NotBlank(message = "目标应用名称不能为空")
    @Size(max = 100, message = "目标应用名称不能超过100个字符")
    private String appName;

    public String getAppName() {
        return appName;
    }

    public void setAppName(String appName) {
        this.appName = appName;
    }
}
