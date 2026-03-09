package com.huidiandian.web.controller.system;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.core.domain.model.RegisterBody;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.framework.web.service.SysRegisterService;
import com.huidiandian.system.service.ISysConfigService;
import com.huidiandian.common.annotation.RateLimiter;
import com.huidiandian.common.enums.LimitType;

/**
 * 注册验证
 * 
 * @author huidiandian
 */
@RateLimiter(time = 60, count = 60, limitType = LimitType.IP)
@RestController
public class SysRegisterController extends BaseController
{
    @Autowired
    private SysRegisterService registerService;

    @Autowired
    private ISysConfigService configService;

    @PostMapping("/register")
    public AjaxResult register(@RequestBody RegisterBody user)
    {
        if (!("true".equals(configService.selectConfigByKey("sys.account.registerUser"))))
        {
            return error("当前系统没有开启注册功能！");
        }
        String msg = registerService.register(user);
        return StringUtils.isEmpty(msg) ? success() : error(msg);
    }
}
