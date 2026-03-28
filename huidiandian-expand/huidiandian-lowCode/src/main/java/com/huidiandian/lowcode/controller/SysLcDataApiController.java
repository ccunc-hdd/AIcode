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
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.enums.LimitType;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.lowcode.service.ISysLcDataServiceService;

/**
 * 数据服务API调用执行端Controller
 */
@Anonymous
@RateLimiter(time = 60, count = 120, limitType = LimitType.IP)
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
        if (StringUtils.isEmpty(code)) {
            return AjaxResult.error("参数缺失：服务编码不能为空");
        }
        try {
            Object result = sysLcDataServiceService.executeDataService(code, params);
            return AjaxResult.success(result);
        } catch (ServiceException e) {
            // 业务异常：例如服务不存在、已停用或 SQL 安全拦截，可直接返回其 Message
            return AjaxResult.error(e.getMessage());
        } catch (Exception e) {
            logger.error("GET 执行数据服务异常, code: {}, 堆栈信息: ", code, e);
            // 系统级别异常：如 SQL 语法错误等，隐藏底层细节返回统一提示
            return AjaxResult.error("数据服务执行失败，请检查配置或联系管理员");
        }
    }

    /**
     * POST 执行数据服务
     */
    @PostMapping("/{code}")
    public AjaxResult executePost(@PathVariable("code") String code,
            @RequestBody(required = false) Map<String, Object> params) {
        if (StringUtils.isEmpty(code)) {
            return AjaxResult.error("参数缺失：服务编码不能为空");
        }
        try {
            Object result = sysLcDataServiceService.executeDataService(code, params);
            return AjaxResult.success(result);
        } catch (ServiceException e) {
            // 业务异常处理
            return AjaxResult.error(e.getMessage());
        } catch (Exception e) {
            logger.error("POST 执行数据服务异常, code: {}, 堆栈信息: ", code, e);
            // 隐藏底层异常细节（如 BadSqlGrammarException）
            return AjaxResult.error("数据服务执行失败，请检查配置或联系管理员");
        }
    }
}
