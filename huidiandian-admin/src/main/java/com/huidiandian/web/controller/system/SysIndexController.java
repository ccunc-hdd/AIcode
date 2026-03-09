package com.huidiandian.web.controller.system;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.huidiandian.common.config.Config;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.annotation.RateLimiter;
import com.huidiandian.common.enums.LimitType;

/**
 * 首页
 *
 * @author huidiandian
 */
@RateLimiter(time = 60, count = 60, limitType = LimitType.IP)
@RestController
public class SysIndexController
{
    /** 系统基础配置 */
    @Autowired
    private Config Config;

    /**
     * 访问首页，提示语
     */
    @RequestMapping("/")
    public String index()
    {
        return StringUtils.format("欢迎使用{}后台管理框架，当前版本：v{}，请通过前端地址访问。", Config.getName(), Config.getVersion());
    }
}
