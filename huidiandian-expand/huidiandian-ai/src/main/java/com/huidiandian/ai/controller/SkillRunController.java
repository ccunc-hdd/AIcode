package com.huidiandian.ai.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.huidiandian.ai.domain.vo.SkillRunReqVo;
import com.huidiandian.ai.service.skill.SkillRunService;
import com.huidiandian.common.annotation.RateLimiter;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.enums.LimitType;

/**
 * 技能点执行控制器（独立实现，不复用 StaticToDynamicPipeline）。
 *
 * <p>前端点击按钮后调用 {@code /ai/skill/run} 启动「按 SKILL.md 调用 DeepSeek
 * 逐步完善当前页面」的流程，全程 SSE 实时汇报进度，{@code /ai/skill/cancel}
 * 支持手动结束执行。</p>
 *
 * @author huidiandian
 */
@RestController
@RequestMapping("/ai/skill")
public class SkillRunController extends BaseController {

    @Autowired
    private SkillRunService skillRunService;

    @Value("${ai.agent.sse-timeout-ms:1200000}")
    private long sseTimeoutMs;

    /**
     * 启动技能执行（SSE 流式，text/event-stream）
     *
     * @param vo 请求参数（templateId + 当前页面 vueSource）
     * @return SSE 流
     */
    @RateLimiter(time = 60, count = 10, limitType = LimitType.DEFAULT)
    @PostMapping(value = "/run", produces = "text/event-stream")
    public SseEmitter run(@RequestBody SkillRunReqVo vo) {
        SseEmitter emitter = new SseEmitter(sseTimeoutMs);
        return skillRunService.run(vo, emitter);
    }

    /**
     * 手动结束执行
     *
     * @param vo 请求参数（templateId）
     * @return 结果
     */
    @PostMapping("/cancel")
    public AjaxResult cancel(@RequestBody SkillRunReqVo vo) {
        return skillRunService.cancel(vo);
    }
}
