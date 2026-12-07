package com.huidiandian.lowcode.controller;

import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.core.domain.entity.SysUser;
import com.huidiandian.common.core.domain.model.LoginUser;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.flow.assign.handler.CustomSqlAssignHandler;
import com.huidiandian.flow.mapper.WarmFlowMapper;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.service.ISysLcDataService;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.huidiandian.system.domain.SysMessage;
import com.huidiandian.system.domain.SysMessageRecipient;
import com.huidiandian.system.service.ISysMessageService;
import org.dromara.warm.flow.core.dto.FlowParams;
import org.dromara.warm.flow.core.entity.Instance;
import org.dromara.warm.flow.core.entity.Task;
import org.dromara.warm.flow.core.entity.User;
import org.dromara.warm.flow.core.enums.FlowStatus;
import org.dromara.warm.flow.core.service.InsService;
import org.dromara.warm.flow.core.service.TaskService;
import org.dromara.warm.flow.core.service.UserService;
import org.dromara.warm.flow.core.utils.CollUtil;
import org.dromara.warm.flow.core.utils.IdUtils;
import org.dromara.warm.flow.orm.entity.FlowInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.*;
import java.util.stream.Collectors;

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

    @Autowired(required = false)
    private UserService flowUserService;

    @Autowired
    private ISysMessageService messageService;

    @Autowired
    private CustomSqlAssignHandler customSqlAssignHandler;

    @Autowired
    private WarmFlowMapper warmFlowMapper;

    /**
     * 提交审核 (开始流程并更新业务数据状态)
     */
    @Log(title = "低代码工作流提交", businessType = BusinessType.UPDATE)
    @PostMapping("/submit")
    public AjaxResult submit(@RequestBody Map<String, Object> params) {
        try {
            Long modelId = Long.valueOf(params.get("modelId").toString());
            Long recordId = Long.valueOf(params.get("recordId").toString());
            LoginUser user = SecurityUtils.getLoginUser();

            Instance instance = doSubmit(modelId, recordId, user);
            if (instance != null) {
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
     * 批量提交审核 (开始流程并更新业务数据状态)
     */
    @Log(title = "低代码工作流批量提交", businessType = BusinessType.UPDATE)
    @PostMapping("/batchSubmit")
    public AjaxResult batchSubmit(@RequestBody Map<String, Object> params) {
        try {
            Long modelId = Long.valueOf(params.get("modelId").toString());
            List<?> recordIdList = (List<?>) params.get("recordIds");
            if (recordIdList == null || recordIdList.isEmpty()) {
                return AjaxResult.error("记录ID列表不能为空");
            }

            LoginUser user = SecurityUtils.getLoginUser();
            int successCount = 0;
            List<String> failMsgs = new java.util.ArrayList<>(recordIdList.size());

            for (Object recIdObj : recordIdList) {
                Long recordId = Long.valueOf(recIdObj.toString());
                try {
                    Instance instance = doSubmit(modelId, recordId, user);
                    if (instance != null) {
                        successCount++;
                    } else {
                        failMsgs.add("记录" + recordId + "提交失败：流程发起失败，未返回实例ID");
                    }
                } catch (Exception e) {
                    logger.error("低代码工作流批量提交部分记录异常，recordId: " + recordId, e);
                    failMsgs.add("记录" + recordId + "提交异常：" + e.getMessage());
                }
            }

            Map<String, Object> result = new HashMap<>();
            result.put("successCount", successCount);
            result.put("failCount", recordIdList.size() - successCount);
            result.put("failMsgs", failMsgs);

            return AjaxResult.success("批量提交审核处理完成", result);
        } catch (Exception e) {
            logger.error("低代码工作流批量提交总体异常", e);
            return AjaxResult.error("批量提交失败：" + e.getMessage());
        }
    }

    /**
     * 获取业务流程表单数据
     */
    @GetMapping("/getFormData")
    public AjaxResult getFormData(@RequestParam Long modelId, @RequestParam Long recordId) {
        try {
            SysLcModelTable table = sysLcModelService.getModelTableById(modelId);
            if (table == null) {
                return AjaxResult.error("模型不存在");
            }
            Map<String, Object> data = sysLcDataService.selectById(table.getTableName(), recordId);
            return AjaxResult.success(data);
        } catch (Exception e) {
            logger.error("获取低代码表单数据异常", e);
            return AjaxResult.error("获取数据失败：" + e.getMessage());
        }
    }

    /**
     * 根据业务表名 and 记录ID查询工作流实例ID
     */
    @GetMapping("/instanceId")
    public AjaxResult getInstanceId(@RequestParam("tableName") String tableName, @RequestParam("recordId") Long recordId) {
        try {
            SysLcModelTable table = sysLcModelService.getModelTableByTableName(tableName);
            if (table == null) {
                return AjaxResult.error("模型不存在");
            }
            if (insService == null) {
                return AjaxResult.success("查询成功", null);
            }
            String businessId = table.getId() + ":" + recordId;
            Instance queryInstance = new FlowInstance();
            queryInstance.setBusinessId(businessId);
            List<Instance> list = insService.list(queryInstance);
            if (list != null && !list.isEmpty()) {
                // 按 ID 降序排列，取最新的一条实例 ID
                list.sort((a, b) -> b.getId().compareTo(a.getId()));
                return AjaxResult.success("查询成功", String.valueOf(list.get(0).getId()));
            }
            return AjaxResult.success("查询成功", null);
        } catch (Exception e) {
            logger.error("查询流程实例 ID 失败", e);
            return AjaxResult.error("查询失败：" + e.getMessage());
        }
    }

    /**
     * 批量查询任务是否待办
     * 用于前端动态判断工作流消息是否可办理（检查具体任务状态，而非实例状态）
     */
    @GetMapping("/batchTaskStatus")
    public AjaxResult batchTaskStatus(@RequestParam("taskIds") String taskIdsStr) {
        try {
            if (StringUtils.isEmpty(taskIdsStr)) {
                return AjaxResult.success(new HashMap<>());
            }
            List<Long> taskIds = Arrays.stream(taskIdsStr.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .map(Long::valueOf)
                    .collect(Collectors.toList());
            if (CollUtil.isEmpty(taskIds)) {
                return AjaxResult.success(new HashMap<>());
            }
            // 查询flow_task表：存在于flow_task即为待办，不存在即已办结
            List<Long> pendingTaskIds = warmFlowMapper.selectTaskStatusByIds(taskIds);
            Map<String, Boolean> result = new HashMap<>();
            for (Long taskId : taskIds) {
                result.put(String.valueOf(taskId), false);
            }
            if (CollUtil.isNotEmpty(pendingTaskIds)) {
                for (Long pendingId : pendingTaskIds) {
                    result.put(String.valueOf(pendingId), true);
                }
            }
            return AjaxResult.success(result);
        } catch (Exception e) {
            logger.error("批量查询任务待办状态异常", e);
            return AjaxResult.error("查询失败：" + e.getMessage());
        }
    }

    /**
     * 审批同意并更新业务表单数据
     */
    @Log(title = "低代码工作流审批", businessType = BusinessType.UPDATE)
    @PostMapping("/approve")
    @SuppressWarnings("unchecked")
    public AjaxResult approve(@RequestBody Map<String, Object> params) {
        try {
            Long modelId = Long.valueOf(params.get("modelId").toString());
            Long recordId = Long.valueOf(params.get("recordId").toString());
            Long taskId = Long.valueOf(params.get("taskId").toString());
            String message = (String) params.get("message");
            Map<String, Object> data = (Map<String, Object>) params.get("data");

            doApprove(modelId, recordId, taskId, message, data);
            return AjaxResult.success("审批成功");
        } catch (Exception e) {
            logger.error("低代码工作流审批异常", e);
            return AjaxResult.error("审批失败：" + e.getMessage());
        }
    }

    /**
     * 批量审批同意并更新业务表单数据
     */
    @Log(title = "低代码工作流批量审批", businessType = BusinessType.UPDATE)
    @PostMapping("/batchApprove")
    @SuppressWarnings("unchecked")
    public AjaxResult batchApprove(@RequestBody List<Map<String, Object>> paramsList) {
        if (paramsList == null || paramsList.isEmpty()) {
            return AjaxResult.error("审批参数列表不能为空");
        }
        try {
            int successCount = 0;
            List<String> failMsgs = new java.util.ArrayList<>(paramsList.size());

            for (Map<String, Object> params : paramsList) {
                Long recordId = null;
                try {
                    Long modelId = Long.valueOf(params.get("modelId").toString());
                    recordId = Long.valueOf(params.get("recordId").toString());
                    Long taskId = Long.valueOf(params.get("taskId").toString());
                    String message = (String) params.get("message");
                    Map<String, Object> data = (Map<String, Object>) params.get("data");

                    doApprove(modelId, recordId, taskId, message, data);
                    successCount++;
                } catch (Exception e) {
                    logger.error("低代码工作流批量审批异常，recordId: " + recordId, e);
                    failMsgs.add("记录ID " + (recordId != null ? recordId : "未知") + " 审批异常：" + e.getMessage());
                }
            }

            Map<String, Object> result = new HashMap<>();
            result.put("successCount", successCount);
            result.put("failCount", paramsList.size() - successCount);
            result.put("failMsgs", failMsgs);

            return AjaxResult.success("批量审批处理完成", result);
        } catch (Exception e) {
            logger.error("低代码工作流批量审批总体异常", e);
            return AjaxResult.error("批量审批失败：" + e.getMessage());
        }
    }

    /**
     * 审批驳回并更新业务表单数据
     */
    @Log(title = "低代码工作流驳回", businessType = BusinessType.UPDATE)
    @PostMapping("/reject")
    @SuppressWarnings("unchecked")
    public AjaxResult reject(@RequestBody Map<String, Object> params) {
        try {
            Long modelId = Long.valueOf(params.get("modelId").toString());
            Long recordId = Long.valueOf(params.get("recordId").toString());
            Long taskId = Long.valueOf(params.get("taskId").toString());
            String message = (String) params.get("message");
            Map<String, Object> data = (Map<String, Object>) params.get("data");

            doReject(modelId, recordId, taskId, message, data);
            return AjaxResult.success("驳回成功");
        } catch (Exception e) {
            logger.error("低代码工作流驳回异常", e);
            return AjaxResult.error("驳回失败：" + e.getMessage());
        }
    }

    /**
     * 批量审批驳回并更新业务表单数据
     */
    @Log(title = "低代码工作流批量驳回", businessType = BusinessType.UPDATE)
    @PostMapping("/batchReject")
    @SuppressWarnings("unchecked")
    public AjaxResult batchReject(@RequestBody List<Map<String, Object>> paramsList) {
        if (paramsList == null || paramsList.isEmpty()) {
            return AjaxResult.error("驳回参数列表不能为空");
        }
        try {
            int successCount = 0;
            List<String> failMsgs = new java.util.ArrayList<>(paramsList.size());

            for (Map<String, Object> params : paramsList) {
                Long recordId = null;
                try {
                    Long modelId = Long.valueOf(params.get("modelId").toString());
                    recordId = Long.valueOf(params.get("recordId").toString());
                    Long taskId = Long.valueOf(params.get("taskId").toString());
                    String message = (String) params.get("message");
                    Map<String, Object> data = (Map<String, Object>) params.get("data");

                    doReject(modelId, recordId, taskId, message, data);
                    successCount++;
                } catch (Exception e) {
                    logger.error("低代码工作流批量驳回异常，recordId: " + recordId, e);
                    failMsgs.add("记录ID " + (recordId != null ? recordId : "未知") + " 驳回异常：" + e.getMessage());
                }
            }

            Map<String, Object> result = new HashMap<>();
            result.put("successCount", successCount);
            result.put("failCount", paramsList.size() - successCount);
            result.put("failMsgs", failMsgs);

            return AjaxResult.success("批量驳回处理完成", result);
        } catch (Exception e) {
            logger.error("低代码工作流批量驳回总体异常", e);
            return AjaxResult.error("批量驳回失败：" + e.getMessage());
        }
    }

    /**
     * 提交审核的核心实现 (供单条和批量提交复用)
     */
    private Instance doSubmit(Long modelId, Long recordId, LoginUser user) {
        if (insService == null || sysLcModelService == null) {
            throw new ServiceException("工作流服务未注入或未开启");
        }

        // 1. 查询模型获取绑定的流程编码
        SysLcModelTable table = sysLcModelService.getModelTableById(modelId);
        if (table == null) {
            throw new ServiceException("当前模型不存在或已被删除，无法发起");
        }
        if (StringUtils.isEmpty(table.getFlowCode())) {
            throw new ServiceException("当前模型未绑定工作流，无法发起");
        }

        Map<String, Object> businessData = sysLcDataService.selectById(table.getTableName(), recordId);
        Object status = businessData.get("audit_status");
        if ("1".equals(status) || "2".equals(status)) {
            throw new ServiceException("当前数据审核中或已通过");
        }

        // 2. 更新业务表单状态为审核中 (1)
        sysLcDataService.updateAuditStatus(modelId, recordId, "1");

        // 过滤业务数据，仅保留基础类型
        Map<String, Object> variables = filterFlowVariables(businessData);

        FlowParams flowParams = FlowParams.build()
                .flowCode(table.getFlowCode())
                .handler(user.getUser().getId().toString())
                .variable(variables);

        // 启动流程
        Instance instance = insService.start(table.getFlowCode(), flowParams);

        if (instance != null) {
            // 绑定业务 ID
            String businessId = modelId + ":" + recordId;
            instance.setBusinessId(businessId);
            insService.updateById(instance);

            // 解析自定义SQL的flow_user记录，将custom:xxx分解为实际用户ID插入
            resolveFlowUserCustomSql(instance, user.getUser().getId().toString());

            // 发送消息通知
            sendFlowNotice(instance, table.getTableComment());
        }
        return instance;
    }

    /**
     * 执行单条审批同意的核心逻辑 (供单条和批量审批同意复用)
     */
    private void doApprove(Long modelId, Long recordId, Long taskId, String message, Map<String, Object> data) {
        // 1. 如果有数据，先更新业务表单
        updateBusinessDataIfPresent(modelId, recordId, data);

        // 2. 发起流程同意
        if (taskService != null) {
            LoginUser user = SecurityUtils.getLoginUser();
            String handler = user != null ? String.valueOf(user.getId()) : "system";
            FlowParams flowParams = new FlowParams()
                    .handler(handler)
                    .skipType("PASS")
                    .message(StringUtils.isNotEmpty(message) ? message : "同意");
            Instance instance = taskService.skip(taskId, flowParams);

            // 3. 如果流程已完成，更新业务状态为已通过 (2)
            if (instance != null && FlowStatus.isFinished(instance.getFlowStatus())) {
                sysLcDataService.updateAuditStatus(modelId, recordId, "2");
            }

            // 4. 解析下一节点自定义SQL的flow_user记录
            if (instance != null) {
                resolveFlowUserCustomSql(instance, handler);
            }

            // 5. 发送消息通知给下一步办理人
            sendFlowNotice(instance, "业务审批");
        }
    }

    /**
     * 执行单条审批驳回的核心逻辑 (供单条和批量审批驳回复用)
     */
    private void doReject(Long modelId, Long recordId, Long taskId, String message, Map<String, Object> data) {
        // 1. 如果有数据，先更新业务表单
        updateBusinessDataIfPresent(modelId, recordId, data);

        // 2. 发起流程驳回
        if (taskService != null) {
            LoginUser user = SecurityUtils.getLoginUser();
            String handler = user != null ? String.valueOf(user.getId()) : "system";
            FlowParams flowParams = new FlowParams()
                    .handler(handler)
                    .skipType("REJECT")
                    .message(StringUtils.isNotEmpty(message) ? message : "驳回");
            Instance instance = taskService.taskBack(taskId, flowParams);

            // 3. 如果流程退回到初始状态（已退回），更新业务状态为已驳回 (3)
            if (instance != null && FlowStatus.REJECT.getKey().equals(instance.getFlowStatus())) {
                sysLcDataService.updateAuditStatus(modelId, recordId, "3");
            }

            // 4. 解析下一节点自定义SQL的flow_user记录
            if (instance != null) {
                resolveFlowUserCustomSql(instance, handler);
            }

            // 5. 发送消息通知给下一步办理人
            sendFlowNotice(instance, "业务驳回");
        }
    }

    /**
     * 过滤业务数据，仅保留基础类型，防止复杂对象导致流程引擎序列化/转换 Map 失败
     */
    private Map<String, Object> filterFlowVariables(Map<String, Object> businessData) {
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
        return variables;
    }

    /**
     * 如果包含业务更新数据，更新业务表单
     */
    private void updateBusinessDataIfPresent(Long modelId, Long recordId, Map<String, Object> data) {
        if (data != null && !data.isEmpty()) {
            SysLcModelTable table = sysLcModelService.getModelTableById(modelId);
            if (table != null) {
                sysLcDataService.updateData(table.getTableName(), recordId, data);
            }
        }
    }

    /**
     * 发送流程通知消息 - 解析实际审核人并创建系统消息通知
     *
     * @param instance 流程实例
     * @param businessName 业务名称
     */
    private void sendFlowNotice(Instance instance, String businessName) {
        if (instance == null || taskService == null || flowUserService == null) {
            return;
        }

        // 获取当前用户编号
        LoginUser loginUser = SecurityUtils.getLoginUser();
        String currentUserId = String.valueOf(loginUser.getUser().getId());
        String currentUserName = loginUser.getUser().getUserName();

        // 获取当前活跃任务，过滤掉已完成的任务（通过实例flowStatus判断）
        List<Task> tasks = taskService.getByInsId(instance.getId());

        if (StringUtils.isEmpty(tasks) || FlowStatus.isFinished(instance.getFlowStatus())) {
            return;
        }

        // 统一查询所有任务的办理人记录，避免 N+1
        List<Long> taskIds = tasks.stream().map(Task::getId).collect(Collectors.toList());
        List<User> allFlowUsers = flowUserService.getByAssociateds(taskIds);
        
        // 只处理审批类型(type=1)的记录
        List<User> approvalUsers = allFlowUsers.stream()
                .filter(u -> "1".equals(u.getType()))
                .collect(Collectors.toList());

        if (CollUtil.isEmpty(approvalUsers)) {
            return;
        }

        // 按任务 ID 分组
        Map<Long, List<User>> userMap = approvalUsers.stream()
                .collect(Collectors.groupingBy(User::getAssociated));

        for (Task task : tasks) {
            List<User> flowUsers = userMap.get(task.getId());
            if (CollUtil.isEmpty(flowUsers)) {
                continue;
            }

            // 提取所有被授权的标识 (用户 ID, role:xxx, dept:xxx)
            List<String> processedByList = flowUsers.stream()
                    .map(User::getProcessedBy)
                    .collect(Collectors.toList());

            // 解析为实际用户 ID
            List<Long> actualUserIds = resolveToUserIds(processedByList, instance, currentUserId);
            if (CollUtil.isEmpty(actualUserIds)) {
                continue;
            }

            // 批量查询用户名称
            List<SysUser> users = warmFlowMapper.selectUserByIds(actualUserIds);
            Map<Long, String> userNames = new HashMap<>();
            if (CollUtil.isNotEmpty(users)) {
                for (SysUser u : users) {
                    userNames.put(u.getId(), u.getUserName());
                }
            }

            // 构造系统消息通知
            SysMessage msg = new SysMessage();
            msg.setSubject("待办任务通知: " + businessName);
            msg.setContent(String.format("您有一笔新的[%s]任务需要处理，当前节点: %s", businessName, task.getNodeName()));
            msg.setMessageType("system");
            msg.setPriority("normal");
            msg.setSenderId(loginUser.getUser().getId());
            msg.setSenderName(currentUserName);
            msg.setScheduledSendTime(null); // 立即发送

            // 存储流程上下文，供前端识别工作流消息并实现办理功能
            Map<String, Object> bizDataMap = new HashMap<>();
            // taskId 转字符串，防止 JS Number 精度丢失（雪花ID 19位 > JS安全整数范围）
            bizDataMap.put("taskId", String.valueOf(task.getId()));
            // instanceId 用于前端动态查询实例当前状态
            bizDataMap.put("instanceId", String.valueOf(instance.getId()));
            // businessId 在 Instance 表，Task 不含此字段
            bizDataMap.put("businessId", instance.getBusinessId());
            bizDataMap.put("formPath", task.getFormPath());
            bizDataMap.put("formCustom", task.getFormCustom());
            // 实例流程状态：0-已通过 1-审批中 2-驳回 5-已办结，前端据此判定是否显示"办理"按钮
            bizDataMap.put("instanceFlowStatus", instance.getFlowStatus());
            try {
                msg.setBizType("workflow");
                msg.setBizData(new ObjectMapper().writeValueAsString(bizDataMap));
            } catch (Exception e) {
                logger.warn("序列化工作流业务数据失败", e);
            }

            // 设置收件人
            List<SysMessageRecipient> recipients = new ArrayList<>();
            for (Long userId : actualUserIds) {
                SysMessageRecipient recipient = new SysMessageRecipient();
                recipient.setRecipientId(userId);
                String name = userNames.get(userId);
                recipient.setRecipientName(name != null ? name : String.valueOf(userId));
                recipient.setRecipientType("user");
                recipients.add(recipient);
            }
            msg.setRecipients(recipients);

            // 调用消息服务发送
            try {
                messageService.insertMessage(msg);
            } catch (Exception e) {
                logger.error("发送流程通知消息失败, instanceId={}, businessName={}", instance.getId(), businessName, e);
            }
        }
    }

    /**
     * 解析自定义SQL的flow_user记录
     * warm-flow在创建flow_user时，custom:xxx未被解析为实际用户ID，
     * 导致toDoPage查询时processed_by in (用户权限列表)匹配不上。
     * 此方法将custom:xxx解析为实际用户ID并作为新记录插入flow_user表。
     *
     * @param instance 流程实例
     * @param currentUserId 当前操作人编号
     */
    private void resolveFlowUserCustomSql(Instance instance, String currentUserId) {
        List<Task> tasks = taskService.getByInsId(instance.getId());
        if (CollUtil.isEmpty(tasks)) {
            return;
        }

        List<Long> taskIds = tasks.stream().map(Task::getId).collect(Collectors.toList());
        List<User> flowUsers = flowUserService.getByAssociateds(taskIds);
        if (CollUtil.isEmpty(flowUsers)) {
            return;
        }

        List<Map<String, Object>> insertList = new ArrayList<>();

        for (User flowUser : flowUsers) {
            String processedBy = flowUser.getProcessedBy();
            if (processedBy != null && processedBy.startsWith("custom:")) {
                Long assignId = Long.valueOf(processedBy.replace("custom:", ""));
                List<String> resolvedUserIds = customSqlAssignHandler.resolveByAssignId(assignId, instance, currentUserId, null);
                if (CollUtil.isNotEmpty(resolvedUserIds)) {
                    for (String userId : resolvedUserIds) {
                        Map<String, Object> item = new HashMap<>();
                        item.put("id", IdUtils.nextId());
                        item.put("type", flowUser.getType());
                        item.put("processedBy", userId);
                        item.put("associated", flowUser.getAssociated());
                        insertList.add(item);
                    }
                }
            }
        }

        if (CollUtil.isNotEmpty(insertList)) {
            warmFlowMapper.insertFlowUserList(insertList);
        }
    }

    /**
     * 将 flow_user 的 processed_by 列表解析为实际用户ID集合
     * 支持格式: 纯数字(用户ID), role:xxx, dept:xxx, custom:xxx
     */
    private List<Long> resolveToUserIds(List<String> processedByList, Instance instance, String currentUserId) {
        if (CollUtil.isEmpty(processedByList)) {
            return List.of();
        }

        Set<Long> userIdSet = new HashSet<>();
        List<Long> directUserIds = new ArrayList<>();
        List<Long> roleIds = new ArrayList<>();
        List<Long> deptIds = new ArrayList<>();

        for (String processedBy : processedByList) {
            if (processedBy == null) continue;

            if (processedBy.matches("\\d+")) {
                // 类型1: 纯数字 → 直接是用户ID
                directUserIds.add(Long.valueOf(processedBy));
            } else if (processedBy.startsWith("role:")) {
                // 类型2: role:{id} → 角色ID
                roleIds.add(Long.valueOf(processedBy.replace("role:", "")));
            } else if (processedBy.startsWith("dept:")) {
                // 类型3: dept:{id} → 部门ID
                deptIds.add(Long.valueOf(processedBy.replace("dept:", "")));
            } else if (processedBy.startsWith("custom:")) {
                // 类型4: custom:{id} → 执行自定义SQL获取用户（兜底，正常已被AssignmentListener解析）
                Long assignId = Long.valueOf(processedBy.replace("custom:", ""));
                List<String> resolved = customSqlAssignHandler.resolveByAssignId(assignId, instance, currentUserId, null);
                if (CollUtil.isNotEmpty(resolved)) {
                    resolved.forEach(id -> userIdSet.add(Long.valueOf(id)));
                }
            }
        }

        // 批量查询角色关联用户
        if (CollUtil.isNotEmpty(roleIds)) {
            List<Long> roleUserIds = warmFlowMapper.selectUserIdsByRoleIds(roleIds);
            if (CollUtil.isNotEmpty(roleUserIds)) {
                userIdSet.addAll(roleUserIds);
            }
        }

        // 批量查询部门关联用户
        if (CollUtil.isNotEmpty(deptIds)) {
            List<Long> deptUserIds = warmFlowMapper.selectUserIdsByDeptIds(deptIds);
            if (CollUtil.isNotEmpty(deptUserIds)) {
                userIdSet.addAll(deptUserIds);
            }
        }

        // 直接用户ID也加入
        userIdSet.addAll(directUserIds);

        return new ArrayList<>(userIdSet);
    }
}
