package com.huidiandian.lowcode.controller;

import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.core.domain.model.LoginUser;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.service.ISysLcDataService;
import com.huidiandian.lowcode.service.ISysLcModelService;
import org.dromara.warm.flow.core.dto.FlowParams;
import org.dromara.warm.flow.core.entity.Instance;
import org.dromara.warm.flow.core.enums.FlowStatus;
import org.dromara.warm.flow.core.service.TaskService;
import org.dromara.warm.flow.core.service.InsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * 低代码自定义表单流程流转 API
 */
@RestController
@RequestMapping("/api/lc/flow")
public class SysLcFlowApiController extends BaseController {

    @Autowired
    private ISysLcDataService sysLcDataService;

    @Autowired(required = false)
    private ISysLcModelService sysLcModelService;

    @Autowired(required = false)
    private InsService insService;

    @Autowired(required = false)
    private TaskService taskService;

    /**
     * 提交审核 (开始流程并更新业务数据状态)
     */
    @Log(title = "低代码工作流提交", businessType = BusinessType.UPDATE)
    @PostMapping("/submit")
    public AjaxResult submit(@RequestBody Map<String, Object> params) {
        try {
            Long modelId = Long.valueOf(params.get("modelId").toString());
            Long recordId = Long.valueOf(params.get("recordId").toString());

            if (insService == null || sysLcModelService == null) {
                return AjaxResult.error("工作流服务未注入或未开启");
            }

            // 1. 查询模型获取绑定的流程编码
            SysLcModelTable table = sysLcModelService.getModelTableById(modelId);
            if (table == null || StringUtils.isEmpty(table.getFlowCode())) {
                return AjaxResult.error("当前模型未绑定工作流，无法发起");
            }

            Map<String, Object> businessData = sysLcDataService.selectById(modelId, recordId);
            Object status = businessData.get("audit_status");
            if ("1".equals(status) || "2".equals(status)) {
                throw new ServiceException("当前数据审核中或已通过");
            }
            // 2. 更新业务表单状态为审核中 (1)
            Map<String, Object> update = new HashMap<>();
            update.put("id", recordId);
            update.put("audit_status", "1");
            sysLcDataService.updateData(modelId, recordId, update);

            LoginUser user = SecurityUtils.getLoginUser();

            // 过滤业务数据，仅保留基础类型，防止复杂对象导致流程引擎序列化/转换 Map 失败
            Map<String, Object> variables = new HashMap<>();
            if (businessData != null) {
                businessData.forEach((k, v) -> {
                    if (v instanceof String || v instanceof Number || v instanceof Boolean || v instanceof Date) {
                        variables.put(k, v);
                    } else if (v != null) {
                        // 对于复杂对象（如文件列表），转为字符串处理
                        variables.put(k, v.toString());
                    }
                });
            }

            FlowParams flowParams = FlowParams.build()
                    .flowCode(table.getFlowCode())
                    .handler(user.getUser().getUserId().toString())
                    .variable(variables);

            // 启动流程，第一个参数应为流程定义编码（flowCode）
            Instance instance = insService.start(table.getFlowCode(), flowParams);

            if (instance != null) {
                // 绑定业务 ID (将模型ID和记录ID组合作为唯一标识) 传递给流程实例
                String businessId = modelId + ":" + recordId;
                instance.setBusinessId(businessId);
                insService.updateById(instance);
                return AjaxResult.success("提交审核成功", instance.getId());
            } else {
                return AjaxResult.error("流程发起失败，未返回实例ID");
            }

        } catch (Exception e) {
            logger.error("低代码工作流提交异常", e);
            return AjaxResult.error("提交失败：" + e.getMessage());
        }
    }

    /**
     * 获取业务流程表单数据
     */
    @GetMapping("/getFormData")
    public AjaxResult getFormData(@RequestParam Long modelId, @RequestParam Long recordId) {
        try {
            Map<String, Object> data = sysLcDataService.selectById(modelId, recordId);
            return AjaxResult.success(data);
        } catch (Exception e) {
            logger.error("获取低代码表单数据异常", e);
            return AjaxResult.error("获取数据失败：" + e.getMessage());
        }
    }

    /**
     * 审批同意并更新业务表单数据
     */
    @Log(title = "低代码工作流审批", businessType = BusinessType.UPDATE)
    @PostMapping("/approve")
    public AjaxResult approve(@RequestBody Map<String, Object> params) {
        try {
            Long modelId = Long.valueOf(params.get("modelId").toString());
            Long recordId = Long.valueOf(params.get("recordId").toString());
            Long taskId = Long.valueOf(params.get("taskId").toString());
            String message = (String) params.get("message");
            Map<String, Object> data = (Map<String, Object>) params.get("data");

            // 1. 如果有数据，先更新业务表单
            if (data != null && !data.isEmpty()) {
                sysLcDataService.updateData(modelId, recordId, data);
            }

            // 2. 发起流程同意
            if (taskService != null) {
                LoginUser user = SecurityUtils.getLoginUser();
                String handler = user != null ? String.valueOf(user.getUserId()) : "system";
                FlowParams flowParams = new FlowParams()
                        .handler(handler)
                        .skipType("PASS")
                        .message(StringUtils.isNotEmpty(message) ? message : "同意");
                Instance instance = taskService.skip(taskId, flowParams);

                // 3. 如果流程已完成，更新业务状态为已通过 (2)
                if (instance != null && FlowStatus.isFinished(instance.getFlowStatus())) {
                    Map<String, Object> update = new HashMap<>();
                    update.put("id", recordId);
                    update.put("audit_status", "2");
                    sysLcDataService.updateData(modelId, recordId, update);
                }
            }

            return AjaxResult.success("审批成功");
        } catch (Exception e) {
            logger.error("低代码工作流审批异常", e);
            return AjaxResult.error("审批失败：" + e.getMessage());
        }
    }

    /**
     * 审批驳回并更新业务表单数据
     */
    @Log(title = "低代码工作流驳回", businessType = BusinessType.UPDATE)
    @PostMapping("/reject")
    public AjaxResult reject(@RequestBody Map<String, Object> params) {
        try {
            Long modelId = Long.valueOf(params.get("modelId").toString());
            Long recordId = Long.valueOf(params.get("recordId").toString());
            Long taskId = Long.valueOf(params.get("taskId").toString());
            String message = (String) params.get("message");
            Map<String, Object> data = (Map<String, Object>) params.get("data");

            // 1. 如果有数据，先更新业务表单
            if (data != null && !data.isEmpty()) {
                sysLcDataService.updateData(modelId, recordId, data);
            }

            // 2. 发起流程驳回
            if (taskService != null) {
                LoginUser user = SecurityUtils.getLoginUser();
                String handler = user != null ? String.valueOf(user.getUserId()) : "system";
                FlowParams flowParams = new FlowParams()
                        .handler(handler)
                        .skipType("REJECT")
                        .message(StringUtils.isNotEmpty(message) ? message : "驳回");
                Instance instance = taskService.taskBack(taskId, flowParams);

                // 3. 如果流程退回到初始状态（已退回），更新业务状态为已驳回 (3)
                if (instance != null && FlowStatus.REJECT.getKey().equals(instance.getFlowStatus())) {
                    Map<String, Object> update = new HashMap<>();
                    update.put("id", recordId);
                    update.put("audit_status", "3");
                    sysLcDataService.updateData(modelId, recordId, update);
                }
            }

            return AjaxResult.success("驳回成功");
        } catch (Exception e) {
            logger.error("低代码工作流驳回异常", e);
            return AjaxResult.error("驳回失败：" + e.getMessage());
        }
    }
}
