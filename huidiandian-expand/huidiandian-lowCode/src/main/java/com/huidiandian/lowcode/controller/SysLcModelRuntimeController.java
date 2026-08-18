package com.huidiandian.lowcode.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.huidiandian.common.annotation.RateLimiter;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.enums.LimitType;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.service.ISysLcModelService;

/**
 * 低代码模块运行时 API（前端页面调用）
 */
@RateLimiter(time = 60, count = 120, limitType = LimitType.IP)
@RestController
@RequestMapping("/lowCode/model")
public class SysLcModelRuntimeController extends BaseController {

    @Autowired
    private ISysLcModelService sysLcModelService;

    /**
     * 根据物理表名获取模型表基本信息（供权限加载等场景使用）
     */
    @GetMapping("/table/info/{tableName}")
    public AjaxResult getModelTableInfo(@PathVariable("tableName") String tableName) {
        SysLcModelTable table = sysLcModelService.getModelTableByTableName(tableName);
        if (table == null) {
            return AjaxResult.error("模型不存在: " + tableName);
        }
        return AjaxResult.success(table);
    }
}
