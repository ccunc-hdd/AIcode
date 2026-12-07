package com.huidiandian.ai.controller;

import java.util.Map;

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
import com.huidiandian.ai.domain.dto.AgentTaskReplyRequest;
import com.huidiandian.ai.domain.dto.AgentTaskSubmitRequest;
import com.huidiandian.ai.service.agent.AgentTaskQueueManager;
import com.huidiandian.ai.service.agent.AgentTaskSseManager;
import com.huidiandian.common.core.domain.AjaxResult;

/**
 * AI Agent 任务、多轮对话与交互 API。
 *
 * @author huidiandian
 */
@RestController
@RequestMapping("/api/agent/task")
public class AgentTaskController {

    @Autowired
    private AgentTaskQueueManager taskQueueManager;

    @Autowired
    private AgentTaskSseManager sseManager;

    @PreAuthorize("@ss.hasPermi('lowcode:agent:submit')")
    @PostMapping("/submit")
    public AjaxResult submitTask(@Valid @RequestBody AgentTaskSubmitRequest request) {
        return AjaxResult.success("任务已提交", taskQueueManager.submitTask(request));
    }

    @PreAuthorize("@ss.hasPermi('lowcode:agent:submit')")
    @PostMapping("/followup")
    public AjaxResult submitFollowup(@Valid @RequestBody AgentTaskFollowupRequest request) {
        String taskId = taskQueueManager.submitFollowup(request.getSessionId(), request.getMessage());
        return AjaxResult.success("追问任务已开始执行", Map.of("taskId", taskId));
    }

    @PreAuthorize("@ss.hasPermi('lowcode:agent:submit')")
    @GetMapping(value = "/{taskId}/logs", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribeTaskLogs(@PathVariable String taskId) {
        AgentTaskQueueManager.validateUuid(taskId, "taskId");
        return sseManager.createEmitter(taskId);
    }

    @PreAuthorize("@ss.hasPermi('lowcode:agent:submit')")
    @GetMapping("/{taskId}/status")
    public AjaxResult getStatus(@PathVariable String taskId) {
        return AjaxResult.success(taskQueueManager.getTaskStatus(taskId));
    }

    @PreAuthorize("@ss.hasPermi('lowcode:agent:submit')")
    @PostMapping("/{taskId}/cancel")
    public AjaxResult cancelTask(@PathVariable String taskId) {
        taskQueueManager.cancelTask(taskId);
        return AjaxResult.success("已请求取消任务");
    }

    @PreAuthorize("@ss.hasPermi('lowcode:agent:submit')")
    @PostMapping("/{taskId}/reply")
    public AjaxResult replyQuestion(@PathVariable String taskId,
                                    @Valid @RequestBody AgentTaskReplyRequest request) {
        taskQueueManager.submitAnswer(taskId, request.getQuestionId(), request.getAnswer());
        return AjaxResult.success("答复已提交");
    }
}
