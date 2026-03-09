package com.huidiandian.lowcode.controller;

import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.core.domain.model.LoginUser;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.service.ISysLcDataService;
import com.huidiandian.lowcode.service.ISysLcModelService;
import org.dromara.warm.flow.core.dto.FlowParams;
import org.dromara.warm.flow.core.entity.Instance;
import org.dromara.warm.flow.core.service.TaskService;
import org.dromara.warm.flow.core.service.InsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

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
     * 手动发起流程
     */
    @Log(title = "低代码工作流发起", businessType = BusinessType.INSERT)
    @PostMapping("/start")
    public AjaxResult start(@RequestBody Map<String, Object> params) {
        try {
            Long modelId = Long.valueOf(params.get("modelId").toString());
            Long recordId = Long.valueOf(params.get("recordId").toString());

            if (insService == null || sysLcModelService == null) {
                return AjaxResult.error("工作流服务未注入或未开启");
            }

            // 查询模型获取绑定的流程编码
            SysLcModelTable table = sysLcModelService.getModelTableById(modelId);
            if (table == null || StringUtils.isEmpty(table.getFlowCode())) {
                return AjaxResult.error("当前模型未绑定工作流，无法发起");
            }

            String ext = "";
            String initiator = "system";
            try {
                LoginUser user = SecurityUtils.getLoginUser();
                if (user != null) {
                    initiator = String.valueOf(user.getUserId());
                }
            } catch (Exception ex) {
                // ignore
            }

            FlowParams flowParams = new FlowParams().handler(initiator).ext(ext);

            Instance instance = null;
            try {
                instance = insService.start(table.getFlowCode(), flowParams);
                if (instance != null) {
                    // 绑定业务 ID (将模型ID和记录ID组合作为唯一标识) 传递给流程实例
                    String businessId = modelId + ":" + recordId;
                    instance.setBusinessId(businessId);
                    insService.updateById(instance);
                }
            } catch (Exception ne) {
                logger.error("分配 Warm Flow 实例属性失败", ne);
            }

            if (instance != null) {
                return AjaxResult.success("流程发起成功", instance.getId());
            } else {
                return AjaxResult.error("流程发起失败，未返回实例ID");
            }

        } catch (Exception e) {
            logger.error("低代码工作流发起异常", e);
            return AjaxResult.error("流程发起失败：" + e.getMessage());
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
                        .message(StringUtils.isNotEmpty(message) ? message : "同意");
                taskService.skip(taskId, flowParams);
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
                        .message(StringUtils.isNotEmpty(message) ? message : "驳回");
                taskService.taskBack(taskId, flowParams);
            }

            return AjaxResult.success("驳回成功");
        } catch (Exception e) {
            logger.error("低代码工作流驳回异常", e);
            return AjaxResult.error("驳回失败：" + e.getMessage());
        }
    }
}
