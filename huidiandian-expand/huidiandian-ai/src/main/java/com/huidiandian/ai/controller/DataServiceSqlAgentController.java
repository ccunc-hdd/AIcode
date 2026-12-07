package com.huidiandian.ai.controller;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.huidiandian.ai.domain.dto.AgentTaskFollowupRequest;
import com.huidiandian.ai.domain.dto.AgentTaskSubmitRequest;
import com.huidiandian.ai.domain.dto.DataServiceSqlAgentSubmitRequest;
import com.huidiandian.ai.service.agent.AgentTaskQueueManager;
import com.huidiandian.ai.service.agent.AgentTaskSseManager;
import com.huidiandian.ai.service.agent.helper.AgentPromptMetadataHelper;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.utils.StringUtils;

/**
 * 数据服务 custom_sql CLI Agent 专用 API（使用 data-service-sql-write skill）。
 *
 * @author huidiandian
 */
@RestController
@RequestMapping("/lowcode/dataService/agent")
public class DataServiceSqlAgentController {

    @Autowired
    private AgentTaskQueueManager taskQueueManager;

    @Autowired
    private AgentTaskSseManager sseManager;

    @PreAuthorize("@ss.hasPermi('lowcode:dataService:edit') or @ss.hasPermi('lowcode:agent:submit')")
    @PostMapping("/sql/submit")
    public AjaxResult submitSqlAgent(@Valid @RequestBody DataServiceSqlAgentSubmitRequest request) {
        AgentTaskSubmitRequest taskRequest = new AgentTaskSubmitRequest();
        taskRequest.setAppKey(request.getAppKey());
        taskRequest.setPageCode(request.getServiceCode());
        taskRequest.setSkillCode(AgentPromptMetadataHelper.SKILL_DATA_SERVICE_SQL_WRITE);
        taskRequest.setPrompt(appendModelIds(request.getPrompt(), request.getSelectedModelIds()));
        Long lockId = request.getServiceId() != null ? request.getServiceId()
                : (request.getPageId() != null ? request.getPageId() : 1L);
        taskRequest.setPageId(lockId);
        return AjaxResult.success("任务已提交", taskQueueManager.submitTask(taskRequest));
    }

    /**
     * 复用首轮 sessionId 继续修改 SQL（Claude Code --resume）。
     */
    @PreAuthorize("@ss.hasPermi('lowcode:dataService:edit') or @ss.hasPermi('lowcode:agent:submit')")
    @PostMapping("/sql/followup")
    public AjaxResult followupSqlAgent(@Valid @RequestBody AgentTaskFollowupRequest request) {
        String taskId = taskQueueManager.submitFollowup(request.getSessionId(), request.getMessage());
        return AjaxResult.success("追问任务已开始执行", Map.of("taskId", taskId));
    }

    @PreAuthorize("@ss.hasPermi('lowcode:dataService:edit') or @ss.hasPermi('lowcode:agent:submit')")
    @GetMapping(value = "/sql/{taskId}/logs", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribeSqlAgentLogs(@PathVariable String taskId) {
        AgentTaskQueueManager.validateUuid(taskId, "taskId");
        return sseManager.createEmitter(taskId);
    }

    @PreAuthorize("@ss.hasPermi('lowcode:dataService:edit') or @ss.hasPermi('lowcode:agent:submit')")
    @GetMapping("/sql/{taskId}/status")
    public AjaxResult getSqlAgentStatus(@PathVariable String taskId) {
        return AjaxResult.success(taskQueueManager.getTaskStatus(taskId));
    }

    @PreAuthorize("@ss.hasPermi('lowcode:dataService:edit') or @ss.hasPermi('lowcode:agent:submit')")
    @GetMapping("/sql/{taskId}/result")
    public AjaxResult getSqlAgentResult(@PathVariable String taskId) {
        return AjaxResult.success(taskQueueManager.getDataServiceSqlResult(taskId));
    }

    @PreAuthorize("@ss.hasPermi('lowcode:dataService:edit') or @ss.hasPermi('lowcode:agent:submit')")
    @PostMapping("/sql/{taskId}/cancel")
    public AjaxResult cancelSqlAgent(@PathVariable String taskId) {
        taskQueueManager.cancelTask(taskId);
        return AjaxResult.success("已请求取消任务");
    }

    private static String appendModelIds(String prompt, List<Long> modelIds) {
        if (modelIds == null || modelIds.isEmpty()) {
            return prompt;
        }
        String ids = modelIds.stream()
                .filter(id -> id != null && id > 0L)
                .map(String::valueOf)
                .collect(Collectors.joining(","));
        if (StringUtils.isEmpty(ids)) {
            return prompt;
        }
        return prompt + "\nselected_model_ids: " + ids + "\n";
    }
}
