package com.huidiandian.lowcode.controller;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.alibaba.fastjson2.JSON;
import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.lowcode.domain.SysLcChangePlan;
import com.huidiandian.lowcode.service.ISysLcChangePlanService;

/**
 * 低代码数据服务变更计划 Controller（预检 / 执行 / 回退）
 */
@RestController
@RequestMapping("/lowcode/changePlan")
public class SysLcChangePlanController extends BaseController {
    @Autowired
    private ISysLcChangePlanService changePlanService;

    /**
     * 预检并生成变更计划（dry-run）
     */
    @PreAuthorize("@ss.hasPermi('lowcode:dataService:query')")
    @PostMapping("/precheck")
    public AjaxResult precheck(@RequestBody Map<String, Object> body) {
        SysLcChangePlan request = new SysLcChangePlan();
        request.setOperation(stringValue(body.get("operation")));
        request.setObjectType(stringValue(body.get("objectType")));
        request.setObjectKey(stringValue(body.get("objectKey")));
        request.setIdempotencyKey(stringValue(body.get("idempotencyKey")));
        request.setConfirmRisk(stringValue(body.get("confirmRisk")));
        request.setRemark(stringValue(body.get("remark")));
        Object payload = body.get("payload");
        if (payload == null) {
            payload = body.get("payloadJson");
        }
        if (payload != null) {
            request.setPayloadJson(payload instanceof String text ? text : JSON.toJSONString(payload));
        }
        return AjaxResult.success(changePlanService.precheck(request));
    }

    /**
     * 查询变更计划列表
     */
    @PreAuthorize("@ss.hasPermi('lowcode:dataService:query')")
    @GetMapping("/list")
    public TableDataInfo list(SysLcChangePlan query) {
        startPage();
        return getDataTable(changePlanService.selectPlanList(query));
    }

    /**
     * 查询变更计划详情
     */
    @PreAuthorize("@ss.hasPermi('lowcode:dataService:query')")
    @GetMapping("/{planId}")
    public AjaxResult getInfo(@PathVariable("planId") Long planId) {
        return AjaxResult.success(changePlanService.selectPlanDetail(planId));
    }

    /**
     * 执行变更计划；重复执行同一计划直接返回已有结果
     */
    @PreAuthorize("@ss.hasPermi('lowcode:dataService:remove') or @ss.hasPermi('lowcode:dataService:edit')")
    @Log(title = "数据服务变更计划", businessType = BusinessType.UPDATE)
    @PostMapping("/{planId}/execute")
    public AjaxResult execute(@PathVariable("planId") Long planId,
            @RequestBody(required = false) Map<String, Object> body) {
        boolean confirmRisk = body != null && Boolean.parseBoolean(stringValue(body.get("confirmRisk")));
        return AjaxResult.success("执行成功", changePlanService.execute(planId, confirmRisk));
    }

    /**
     * 回退已执行的变更计划
     */
    @PreAuthorize("@ss.hasPermi('lowcode:dataService:remove') or @ss.hasPermi('lowcode:dataService:edit')")
    @Log(title = "数据服务变更计划", businessType = BusinessType.UPDATE)
    @PostMapping("/{planId}/rollback")
    public AjaxResult rollback(@PathVariable("planId") Long planId) {
        return AjaxResult.success("回退成功", changePlanService.rollback(planId));
    }

    private String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
