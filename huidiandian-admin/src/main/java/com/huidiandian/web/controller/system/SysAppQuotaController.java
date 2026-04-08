package com.huidiandian.web.controller.system;

import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.system.domain.SysAppQuota;
import com.huidiandian.system.service.ISysAppQuotaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 微应用配额管理控制层
 */
@RestController
@RequestMapping("/system/quota")
public class SysAppQuotaController extends BaseController {

    @Autowired
    private ISysAppQuotaService quotaService;

    /** 查询指定微应用配额详情 */
    @GetMapping("/{appId}")
    public AjaxResult getQuotaInfo(@PathVariable("appId") Long appId) {
        return AjaxResult.success(quotaService.selectSysAppQuotaByAppId(appId));
    }

    /** 修改微应用配额 */
    @PutMapping
    public AjaxResult editQuota(@RequestBody SysAppQuota quota) {
        if (quota.getQuotaId() == null) {
            return AjaxResult.error("操作失败，配额ID不能为空");
        }
        if (quota.getMaxTables() != null && quota.getMaxTables() < 0) {
            return AjaxResult.error("最大表数量不能为负数");
        }
        return toAjax(quotaService.updateSysAppQuota(quota));
    }
}
