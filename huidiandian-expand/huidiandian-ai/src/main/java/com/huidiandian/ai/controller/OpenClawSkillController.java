package com.huidiandian.ai.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.huidiandian.ai.domain.vo.OpenClawTaskReqVo;
import com.huidiandian.ai.domain.vo.SkillRunReqVo;
import com.huidiandian.ai.service.openclaw.OpenClawSkillService;
import com.huidiandian.common.annotation.RateLimiter;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.enums.LimitType;

/**
 * 本机 OpenClaw（龙虾）技能执行控制器（独立实现，不复用 SkillRunController）。
 *
 * <p>前端点击「AI 静态转动态（OpenClaw）」按钮后调用 {@code /ai/openclaw/run}，
 * 后端请求本机 OpenClaw 智能体，在项目中按 lowcode-static-to-dynamic SKILL.md
 * 执行静态转动态，返回调整后的页面源码与修改清单，全程 SSE 实时汇报进度；
 * {@code /ai/openclaw/cancel} 支持手动结束执行。</p>
 *
 * @author huidiandian
 */
@RestController
@RequestMapping("/ai/openclaw")
public class OpenClawSkillController extends BaseController {

    @Autowired
    private OpenClawSkillService openClawSkillService;

    @Value("${ai.agent.sse-timeout-ms:3600000}")
    private long sseTimeoutMs;

    /**
     * 启动 OpenClaw 技能执行（SSE 流式，text/event-stream）
     *
     * @param vo 请求参数（templateId + 当前页面 vueSource）
     * @return SSE 流
     */
    @RateLimiter(time = 60, count = 10, limitType = LimitType.DEFAULT)
    @PostMapping(value = "/run", produces = "text/event-stream")
    public SseEmitter run(@RequestBody SkillRunReqVo vo) {
        SseEmitter emitter = new SseEmitter(sseTimeoutMs);
        return openClawSkillService.run(vo, emitter);
    }

    /**
     * 手动结束执行（支持多人同时请求：优先按 taskId 精确取消，未传则取消该页面全部任务）
     *
     * @param vo 请求参数（templateId 必填，taskId 可选）
     * @return 结果
     */
    @PostMapping("/cancel")
    public AjaxResult cancel(@RequestBody OpenClawTaskReqVo vo) {
        return openClawSkillService.cancel(vo);
    }

    /**
     * 查询页面当前是否有进行中的 OpenClaw 技能执行任务（页面刷新后前端据此恢复进度）
     *
     * @param templateId 页面模板 ID
     * @return running=true 时含 taskId / 开始时间 / 已产生日志摘要
     */
    @GetMapping("/task-status")
    public AjaxResult taskStatus(@RequestParam("templateId") String templateId) {
        return openClawSkillService.getTaskStatus(templateId);
    }

    /**
     * 查询页面最近一次成功的优化上下文（修改清单），前端「继续优化」前调用展示与校验。
     *
     * <p>上下文由后端在每次执行成功后落盘到输出目录（按页面隔离），前端不再使用
     * localStorage 缓存与回传；继续优化时后端直接从输出目录读取。</p>
     *
     * @param templateId 页面模板 ID
     * @return exists=false 表示无上次优化上下文；exists=true 时含 taskId / 优化时间 / 修改清单
     */
    @GetMapping("/last-context")
    public AjaxResult lastContext(@RequestParam("templateId") String templateId) {
        return openClawSkillService.getLastContext(templateId);
    }

    /**
     * 页面刷新后重连恢复进度（SSE 流式）：回放已产生日志并继续接收实时进度
     *
     * @param vo 请求参数（templateId 必填，taskId 可选）
     * @return SSE 流
     */
    @PostMapping(value = "/reconnect", produces = "text/event-stream")
    public SseEmitter reconnect(@RequestBody OpenClawTaskReqVo vo) {
        SseEmitter emitter = new SseEmitter(sseTimeoutMs);
        return openClawSkillService.reconnect(vo, emitter);
    }
}
