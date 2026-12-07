package com.huidiandian.ai.controller;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.huidiandian.ai.domain.dto.AgentInternalAskRequest;
import com.huidiandian.ai.service.agent.AgentTaskQueueManager;
import com.huidiandian.common.annotation.Anonymous;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;

/**
 * 仅供工作容器内 ask_user.py 回调的内部接口。
 *
 * @author huidiandian
 */
@Anonymous
@RestController
@RequestMapping("/api/agent/internal")
public class AgentInternalController {

    static final String HEADER_TOKEN = "X-Agent-Internal-Token";

    @Autowired
    private AgentTaskQueueManager taskQueueManager;

    @Value("${agent.internal.token:}")
    private String internalToken;

    @PostMapping("/ask")
    public AjaxResult internalAsk(
            @RequestHeader(value = HEADER_TOKEN, required = false) String token,
            @Valid @RequestBody AgentInternalAskRequest request) {
        checkToken(token);
        String questionId = taskQueueManager.registerQuestion(
                request.getTaskId(),
                request.getQuestion(),
                request.getType(),
                request.getOptions(),
                request.getTimeoutSeconds());
        return AjaxResult.success(Map.of("questionId", questionId));
    }

    @GetMapping("/answer/{taskId}/{questionId}")
    public AjaxResult internalGetAnswer(
            @RequestHeader(value = HEADER_TOKEN, required = false) String token,
            @PathVariable String taskId,
            @PathVariable String questionId) {
        checkToken(token);
        return AjaxResult.success(taskQueueManager.consumeAnswer(taskId, questionId));
    }

    @PostMapping("/expire/{taskId}/{questionId}")
    public AjaxResult internalExpireQuestion(
            @RequestHeader(value = HEADER_TOKEN, required = false) String token,
            @PathVariable String taskId,
            @PathVariable String questionId) {
        checkToken(token);
        taskQueueManager.expireQuestion(taskId, questionId);
        return AjaxResult.success();
    }

    void checkToken(String token) {
        if (StringUtils.isEmpty(internalToken)) {
            throw new ServiceException("未配置 agent.internal.token，内部接口已禁用");
        }
        byte[] expected = internalToken.getBytes(StandardCharsets.UTF_8);
        byte[] actual = token == null ? new byte[0] : token.getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(expected, actual)) {
            throw new ServiceException("内部令牌校验失败");
        }
    }
}
