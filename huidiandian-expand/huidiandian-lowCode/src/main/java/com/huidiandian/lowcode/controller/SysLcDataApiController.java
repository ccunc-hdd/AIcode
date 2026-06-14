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
     * POST 执行数据服务 (兼容旧版：默认 master)
     */
    @PostMapping("/{code}")
    public AjaxResult executePost(@PathVariable("code") String code,
            @RequestBody(required = false) Map<String, Object> params) {
        return executePostApp("master", code, params);
    }

    /**
     * GET 执行数据服务 (兼容旧版：默认 master)
     */
    @GetMapping("/{code}")
    public AjaxResult executeGet(@PathVariable("code") String code, @RequestParam Map<String, Object> params) {
        return executeGetApp("master", code, params);
    }

    /**
     * POST 执行数据服务 (带应用标识)
     */
    @PostMapping("/{appKey}/{code}")
    public AjaxResult executePostApp(@PathVariable("appKey") String appKey, @PathVariable("code") String code,
            @RequestBody(required = false) Map<String, Object> params) {
        return doExecuteApp(appKey, code, params, "POST");
    }

    /**
     * GET 执行数据服务 (带应用标识)
     */
    @GetMapping("/{appKey}/{code}")
    public AjaxResult executeGetApp(@PathVariable("appKey") String appKey, @PathVariable("code") String code,
            @RequestParam Map<String, Object> params) {
        return doExecuteApp(appKey, code, params, "GET");
    }

    /**
     * 获取数据服务配置元数据 (免权限脱敏接口)
     */
    @GetMapping("/{code}/config")
    public AjaxResult getConfig(@PathVariable("code") String code) {
        if (StringUtils.isEmpty(code)) {
            return AjaxResult.error("服务编码不能为空");
        }
        com.huidiandian.lowcode.domain.SysLcDataService service = sysLcDataServiceService.selectSysLcDataServiceByCode(code);
        if (service == null) {
            return AjaxResult.error("数据服务配置不存在");
        }
        // 脱敏返回：避免将 customSql 返回给前端以防止 SQL 泄露，只传回页面解析所需的元数据配置
        com.huidiandian.lowcode.domain.SysLcDataService config = new com.huidiandian.lowcode.domain.SysLcDataService();
        config.setId(service.getId());
        config.setName(service.getName());
        config.setCode(service.getCode());
        config.setReqParamsJson(service.getReqParamsJson());
        config.setResParamsJson(service.getResParamsJson());
        config.setConfigJson(service.getConfigJson());
        return AjaxResult.success(config);
    }

    /**
     * 通用执行与上下文管理逻辑
     */
    private AjaxResult doExecuteApp(String appKey, String code, Map<String, Object> params, String method) {
        if (StringUtils.isEmpty(code)) {
            return AjaxResult.error("参数缺失：服务编码不能为空");
        }
        try {
            Object result = sysLcDataServiceService.executeDataService(code, params);
            return AjaxResult.success(result);
        } catch (ServiceException e) {
            return AjaxResult.error(e.getMessage());
        } catch (Exception e) {
            logger.error("{} 执行数据服务异常(多应用), appKey: {}, code: {}, 堆栈信息: ", method, appKey, code, e);
            return AjaxResult.error("数据服务执行失败，请检查配置或联系管理员");
        }
    }
}
