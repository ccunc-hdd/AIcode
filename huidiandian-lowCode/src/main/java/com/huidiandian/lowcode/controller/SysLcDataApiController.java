package com.huidiandian.lowcode.controller;

import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.huidiandian.common.annotation.Anonymous;
import com.huidiandian.common.annotation.RateLimiter;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.enums.LimitType;
import com.huidiandian.lowcode.service.ISysLcDataServiceService;

/**
 * 数据服务API调用执行端Controller
 */
@Anonymous
@RateLimiter(time = 60, count = 60, limitType = LimitType.IP)
@RestController
@RequestMapping("/api/lc/data-service")
public class SysLcDataApiController extends BaseController {

    @Autowired
    private ISysLcDataServiceService sysLcDataServiceService;

    /**
     * GET 执行数据服务
     */
    @GetMapping("/{code}")
    public AjaxResult executeGet(@PathVariable("code") String code, @RequestParam Map<String, Object> params) {
        try {
            Object result = sysLcDataServiceService.executeDataService(code, params);
            return AjaxResult.success(result);
        } catch (Exception e) {
            logger.error("GET 执行数据服务异常", e);
            return AjaxResult.error(e.getMessage());
        }
    }

    /**
     * POST 执行数据服务
     */
    @PostMapping("/{code}")
    public AjaxResult executePost(@PathVariable("code") String code, @RequestBody Map<String, Object> params) {
        try {
            Object result = sysLcDataServiceService.executeDataService(code, params);
            return AjaxResult.success(result);
        } catch (Exception e) {
            logger.error("POST 执行数据服务异常", e);
            return AjaxResult.error(e.getMessage());
        }
    }
}
