package com.huidiandian.lowcode.controller;

import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.core.domain.model.LoginUser;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.engine.ComponentExecutionDispatcher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;

/**
 * 自定义组件统一后端动作网关 Api Controller
 * 遵守《阿里巴巴 Java 开发手册》规范
 * 
 * @author Antigravity
 */
@RestController
@RequestMapping("/api/lc/component")
public class SysLcComponentApiController extends BaseController {

    @Autowired
    private ComponentExecutionDispatcher dispatcher;

    /**
     * 统一动作执行网关入口
     * 
     * @param componentCode 组件编码
     * @param actionName    动作名称
     * @param params        前端请求入参 map
     * @return 脚本执行的序列化对象返回值
     */
    @PostMapping("/execute/{componentCode}/{actionName}")
    public AjaxResult execute(
            @PathVariable("componentCode") String componentCode,
            @PathVariable("actionName") String actionName,
            @RequestBody Map<String, Object> params) {
        String subAppId = getCurrentSubAppId();
        Object result = dispatcher.dispatch(componentCode, actionName, params, subAppId);
        return AjaxResult.success(result);
    }

    /**
     * 安全获取当前请求所属的子应用ID
     */
    private String getCurrentSubAppId() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes) {
            HttpServletRequest request = ((ServletRequestAttributes) attributes).getRequest();
            String targetAppId = request.getHeader("X-App-Id");
            if (StringUtils.isEmpty(targetAppId)) {
                targetAppId = request.getParameter("X-App-Id");
            }
            if (StringUtils.isEmpty(targetAppId)) {
                targetAppId = request.getParameter("appId");
            }
            if (StringUtils.isNotEmpty(targetAppId) && !"_MAIN_".equals(targetAppId)) {
                return targetAppId;
            }
        }
        LoginUser loginUser = SecurityUtils.getLoginUser();
        if (loginUser != null && StringUtils.isNotEmpty(loginUser.getAppId())) {
            return loginUser.getAppId();
        }
        return "main";
    }
}
