package com.huidiandian.ai.service.openclaw;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.config.OpenClawSkillConfig;
import com.huidiandian.ai.domain.vo.OpenClawTaskReqVo;
import com.huidiandian.ai.domain.vo.SkillRunReqVo;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.mapper.SysLcPageSourceMapper;


import jakarta.annotation.PostConstruct;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * 本机 OpenClaw（龙虾）技能执行服务（独立实现，不复用 SkillRunService / StaticToDynamicPipeline）。
 *
 * <p>「AI 静态转动态（OpenClaw）」入口：前端点击按钮后，将当前页面（模板 ID + 源码）
 * 提交到本机 OpenClaw，由 OpenClaw 智能体在项目工作区中按
 * {@code .claude/skills/lowcode-static-to-dynamic/SKILL.md} 执行静态转动态改造，
 * 完成后返回调整后的完整 Vue 页面源码与修改清单（数据服务编码清单 + 页面改造点 + 落库 SQL 摘要），
 * 改造后 Vue/ts 产物落盘到 {@code openclaw.output-dir} 输出目录
 * （原 Git 项目目录 {@code openclaw.project-dir} 严格只读、禁止写入）；
 * 回复中同时内联返回完整 Vue 源码供前端回填编辑器保存；全程 SSE 实时汇报进度、
 * 支持手动结束（cancel 会关闭上游 HTTP 连接中断 OpenClaw）。</p>
 *
 * <p>并发策略：同一页面（pageId）互斥、同时只允许一个任务；不同页面可并行执行。
 * 每次执行生成独立 taskId，并按 taskId 作为 OpenClaw 会话隔离键（x-openclaw-session-key），
 * 避免多个任务在本机 OpenClaw 上串扰；任务在专用线程池 {@code openclawExecutor} 中运行。
 * 前端通过 SSE 首个 {@code taskCreated} 事件拿到 taskId，结束执行时回传以精确定位任务。</p>
 *
 * @author huidiandian
 */
@Service
public class OpenClawSkillService {

    private static final Logger log = LoggerFactory.getLogger(OpenClawSkillService.class);

    private static final MediaType MEDIA_JSON = MediaType.get("application/json; charset=utf-8");

    /** 取消标志（taskId -> cancelFlag），手动结束时置 true，读取循环检查后中断 */
    private final Map<String, AtomicBoolean> cancelFlags = new ConcurrentHashMap<>();

    /** 匹配 ```vue / ```html 代码围栏内的完整三段式 SFC（template + script + style） */
    private static final Pattern VUE_FENCE = Pattern.compile(
            "(?ms)```(?:vue|html)?\\s*(<template[\\s\\S]*?</template>\\s*<script[\\s\\S]*?</script>\\s*<style[\\s\\S]*?</style>)\\s*```");

    /** 匹配 ```json 代码围栏内容 */
    private static final Pattern CHANGE_FENCE = Pattern.compile("(?ms)```json\\s*([\\s\\S]*?)```");

    /** 与 OpenClaw 的上游 HTTP 响应（taskId -> Response），cancel 时关闭以中断输出 */
    private final Map<String, Response> activeResponses = new ConcurrentHashMap<>();

    /** 页面级互斥锁：同一页面（pageId）同时只允许一个任务，防止多人并发改同一页面互相覆盖 */
    private final Set<String> pageLocks = ConcurrentHashMap.newKeySet();

    /** 运行中任务注册表：taskId -> 任务上下文（页面刷新后按 pageId 找回并重连恢复进度） */
    private final Map<String, RunningTask> runningTasks = new ConcurrentHashMap<>();
    /** 页面当前活跃任务索引：pageId -> taskId（状态查询/重连定位用） */
    private final Map<String, String> pageTaskIndex = new ConcurrentHashMap<>();
    /** 任务日志缓存上限（重连回放用；超出丢弃最旧，防内存膨胀） */
    private static final int MAX_TASK_LOGS = 800;

    /** 运行中任务上下文：日志缓存 + 当前 SSE emitter（页面刷新后重连时替换，继续接收实时进度） */
    private static class RunningTask {
        final String taskId;
        final String pageId;
        final long startTime;
        /** 已推送的日志（重连时回放；含最终 success/error 事件） */
        final List<LogEntry> logs = new ArrayList<>();
        /** 当前订阅的 emitter（重连时替换；volatile 保证任务线程可见） */
        volatile SseEmitter emitter;
        final AtomicBoolean cancelFlag;
        /** 任务是否已进入收尾（finally 前置位；重连回放完成后据此关闭新连接） */
        volatile boolean finished;

        RunningTask(String taskId, String pageId, AtomicBoolean cancelFlag) {
            this.taskId = taskId;
            this.pageId = pageId;
            this.cancelFlag = cancelFlag;
            this.startTime = System.currentTimeMillis();
        }
    }

    /** 任务日志条目（type + message，重连回放用） */
    private static class LogEntry {
        final String type;
        final String message;

        LogEntry(String type, String message) {
            this.type = type;
            this.message = message;
        }
    }

    @Autowired
    private OpenClawSkillConfig config;

    @Autowired
    private SysLcPageSourceMapper pageSourceMapper;

    @Autowired
    private LowcodeAgentSseHelper sseHelper;

    /** 主库（平台库）连接 URL：页面不在任何子系统（appKey 为空）时，从该 URL 解析主库数据库名 */
    @Value("${spring.datasource.druid.master.url:}")
    private String masterDbUrl;

    @Autowired
    @Qualifier("openclawExecutor")
    private ThreadPoolTaskExecutor openclawExecutor;

    private OkHttpClient client;

    @PostConstruct
    public void init() {
        this.client = new OkHttpClient.Builder()
                .connectTimeout(config.getConnectTimeoutSeconds(), TimeUnit.SECONDS)
                .readTimeout(config.getReadTimeoutSeconds(), TimeUnit.SECONDS)
                .writeTimeout(config.getWriteTimeoutSeconds(), TimeUnit.SECONDS)
                .callTimeout(config.getCallTimeoutSeconds(), TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build();
        log.info("OpenClawSkillService 初始化完成，地址：{} {}，agentId={}，skillPath={}",
                config.getBaseUrl(), config.getChatPath(), config.getAgentId(), config.getSkillPath());
        if (StringUtils.isEmpty(config.getSkillPath()) || StringUtils.isEmpty(config.getProjectDir())
                || StringUtils.isEmpty(config.getOutputDir())) {
            log.error("OpenClaw 配置缺失：application.yml 中 openclaw.skill-path / openclaw.project-dir"
                    + " / openclaw.output-dir 未配置"
                    + "（本机 Windows 与服务器 Linux 路径不同，部署时需按环境填写），AI 静态转动态（OpenClaw）功能不可用");
        }
    }

    /**
     * 启动 OpenClaw 技能执行（SSE 流式）。
     *
     * @param vo      请求参数（页面 ID + 当前 Vue 源码）
     * @param emitter SSE 发射器
     * @return emitter
     */
    public SseEmitter run(SkillRunReqVo vo, SseEmitter emitter) {
        if (vo == null || StringUtils.isEmpty(vo.getTemplateId())) {
            sseHelper.sendProgress(emitter, "error", "templateId 不能为空");
            sseHelper.completeEmitter(emitter);
            return emitter;
        }
        String pageId = vo.getTemplateId();
        // 配置校验：skill-path / project-dir / output-dir 必须由 application.yml 按部署环境（Windows/Linux）提供
        if (StringUtils.isEmpty(config.getSkillPath()) || StringUtils.isEmpty(config.getProjectDir())
                || StringUtils.isEmpty(config.getOutputDir())) {
            sseHelper.sendProgress(emitter, "error",
                    "OpenClaw 未配置：请在 application.yml 中设置 openclaw.skill-path、openclaw.project-dir"
                            + " 与 openclaw.output-dir"
                            + "（本机 Windows 与服务器 Linux 路径不同，需按环境填写）");
            sseHelper.completeEmitter(emitter);
            return emitter;
        }
        // 目录隔离保护：输出目录不能与原 Git 项目目录相同，否则产出物会污染只读 original
        if (isSamePath(config.getOutputDir(), config.getProjectDir())) {
            sseHelper.sendProgress(emitter, "error",
                    "OpenClaw 配置错误：openclaw.output-dir（输出目录）不能与 openclaw.project-dir（原 Git 项目目录）相同，"
                            + "请配置到 Git 仓库之外（如本机 Z:/work/code/base-ry-output）");
            sseHelper.completeEmitter(emitter);
            return emitter;
        }
        // 页面级互斥：同一页面不允许并发（防止多人同时改同一页面互相覆盖），不同页面可并行
        if (!pageLocks.add(pageId)) {
            sseHelper.sendProgress(emitter, "error", "该页面已有进行中的 OpenClaw 技能执行任务，请先结束或等待完成");
            sseHelper.completeEmitter(emitter);
            return emitter;
        }
        // 生成任务 ID：同一页面互斥、不同页面并行，任务状态按 taskId 隔离
        String taskId = pageId + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        AtomicBoolean cancelFlag = new AtomicBoolean(false);
        cancelFlags.put(taskId, cancelFlag);
        // 注册运行中任务上下文：SSE 首个订阅者 + 日志缓存（页面刷新后可重连恢复进度，见 reconnect/getTaskStatus）
        RunningTask taskCtx = new RunningTask(taskId, pageId, cancelFlag);
        taskCtx.emitter = emitter;
        runningTasks.put(taskId, taskCtx);
        pageTaskIndex.put(pageId, taskId);
        // 先把 taskId 推给前端（取消时精确定位；payload 含 pageId 便于排查）
        Map<String, Object> taskPayload = new HashMap<>(4);
        taskPayload.put("taskId", taskId);
        taskPayload.put("pageId", pageId);
        sseHelper.sendEvent(emitter, "taskCreated", "任务已创建，taskId=" + taskId, taskPayload);
        // 捕获当前子系统数据源标识（不同子系统 = 不同数据库连接；拦截器已按 X-App-Id/Referer/会话 appId 设置），
        // 在线程池执行前取出，供 OpenClaw 定位目标数据库（主库场景为 null）
        String appKey = resolveCurrentAppKey();
        try {
            openclawExecutor.execute(() -> executePipeline(vo, taskCtx, appKey));
        } catch (Exception ex) {
            pageLocks.remove(pageId);
            cancelFlags.remove(taskId);
            runningTasks.remove(taskId);
            pageTaskIndex.remove(pageId, taskId);
            sseHelper.sendProgress(emitter, "error", "系统线程池繁忙，请稍后重试: " + ex.getMessage());
            sseHelper.completeEmitter(emitter);
        }
        return emitter;
    }

    /**
     * 手动结束执行：置取消标志并关闭与 OpenClaw 的上游连接，读取循环随即中断。
     *
     * <p>优先按 taskId 精确取消；未传 taskId 时取消该页面全部运行中任务。</p>
     */
    public AjaxResult cancel(OpenClawTaskReqVo vo) {
        if (vo == null || StringUtils.isEmpty(vo.getTemplateId())) {
            return AjaxResult.error("templateId 不能为空");
        }
        if (StringUtils.isNotEmpty(vo.getTaskId())) {
            return cancelTask(vo.getTaskId());
        }
        // 未指定 taskId：取消该页面全部运行中任务（兼容无 taskId 的旧请求）
        List<String> pageTaskIds = cancelFlags.keySet().stream()
                .filter(taskId -> taskId.startsWith(vo.getTemplateId() + "-"))
                .collect(Collectors.toList());
        if (pageTaskIds.isEmpty()) {
            return AjaxResult.error("该页面没有进行中的 OpenClaw 技能执行任务");
        }
        for (String taskId : pageTaskIds) {
            cancelTask(taskId);
        }
        return AjaxResult.success("已请求结束执行，请稍候");
    }

    /**
     * 按任务 ID 取消：置取消标志并关闭上游 HTTP 连接。
     */
    private AjaxResult cancelTask(String taskId) {
        AtomicBoolean cancelFlag = cancelFlags.get(taskId);
        if (cancelFlag == null) {
            return AjaxResult.error("任务不存在或已结束: " + taskId);
        }
        cancelFlag.set(true);
        Response response = activeResponses.remove(taskId);
        if (response != null) {
            try {
                response.close();
            } catch (Exception ignored) {
                // 关闭失败不影响结束流程
            }
        }
        log.info("OpenClaw 技能执行已请求结束: taskId={}", taskId);
        return AjaxResult.success("已请求结束执行，请稍候");
    }

    /**
     * 查询页面当前是否有进行中的 OpenClaw 技能执行任务（页面刷新后前端据此恢复进度）。
     *
     * @param pageId 页面模板 ID
     * @return running=false 表示无进行中任务；running=true 时含 taskId / 开始时间 / 已产生日志摘要
     */
    public AjaxResult getTaskStatus(String pageId) {
        if (StringUtils.isEmpty(pageId)) {
            return AjaxResult.error("templateId 不能为空");
        }
        String taskId = pageTaskIndex.get(pageId);
        if (taskId == null) {
            return AjaxResult.success(Map.of("running", false));
        }
        RunningTask ctx = runningTasks.get(taskId);
        if (ctx == null) {
            // 注册表与索引不一致（正常收尾后不应出现）：清理索引并视为无任务
            pageTaskIndex.remove(pageId, taskId);
            return AjaxResult.success(Map.of("running", false));
        }
        Map<String, Object> data = new HashMap<>(8);
        data.put("running", true);
        data.put("taskId", taskId);
        data.put("pageId", ctx.pageId);
        data.put("startTime", ctx.startTime);
        synchronized (ctx.logs) {
            data.put("logCount", ctx.logs.size());
            if (!ctx.logs.isEmpty()) {
                LogEntry last = ctx.logs.get(ctx.logs.size() - 1);
                data.put("lastType", last.type);
                data.put("lastLog", last.message);
            }
        }
        return AjaxResult.success(data);
    }

    /**
     * 页面刷新后重连恢复进度（SSE 流式）：按 pageId/taskId 找回进行中任务，
     * 先回放已产生的日志（含最终 success/error 事件），再接管后续实时推送。
     *
     * <p>任务已结束或不存在时发送 error 事件并结束流，前端据此提示重新执行；
     * 回放完成时任务恰好进入收尾（finished），则主动结束新连接避免前端流悬挂。</p>
     *
     * @param vo      请求参数（templateId 必填，taskId 可选）
     * @param emitter 新 SSE 发射器
     * @return emitter
     */
    public SseEmitter reconnect(OpenClawTaskReqVo vo, SseEmitter emitter) {
        if (vo == null || StringUtils.isEmpty(vo.getTemplateId())) {
            sseHelper.sendProgress(emitter, "error", "templateId 不能为空");
            sseHelper.completeEmitter(emitter);
            return emitter;
        }
        RunningTask ctx = null;
        if (StringUtils.isNotEmpty(vo.getTaskId())) {
            // 优先按 taskId 精确定位（新执行的回传 taskId；页面刷新后探测接口已下发 taskId）
            ctx = runningTasks.get(vo.getTaskId());
        } else {
            // 未传 taskId：按页面定位当前活跃任务
            String activeTaskId = pageTaskIndex.get(vo.getTemplateId());
            if (activeTaskId != null) {
                ctx = runningTasks.get(activeTaskId);
            }
        }
        if (ctx == null) {
            sseHelper.sendProgress(emitter, "error",
                    "该页面没有进行中的 OpenClaw 技能执行任务，可能已结束，请重新执行");
            sseHelper.completeEmitter(emitter);
            return emitter;
        }
        // 接管进度推送：任务线程随后写入新连接（volatile 替换）
        ctx.emitter = emitter;
        // 回放已产生的日志，前端据此恢复进度展示（日志不含 payload，最终事件仅提示完成）
        List<LogEntry> replay;
        synchronized (ctx.logs) {
            replay = new ArrayList<>(ctx.logs);
        }
        for (LogEntry entry : replay) {
            sseHelper.sendEvent(emitter, entry.type, entry.message, null);
        }
        // 回放完成时任务恰好已进入收尾：主动结束新连接，避免前端流悬挂
        if (ctx.finished) {
            sseHelper.completeEmitter(emitter);
        }
        return emitter;
    }

    // ============================ 主流程 ============================

    private void executePipeline(SkillRunReqVo vo, RunningTask ctx, String appKey) {
        String pageId = vo.getTemplateId();
        String taskId = ctx.taskId;
        AtomicBoolean cancelFlag = ctx.cancelFlag;
        // 目录隔离：original 为原 Git 项目仓库（只读），产出物/任务文件一律落在输出目录
        String appDir = resolveAppDir(appKey);
        String outputDir = resolveOutputDir(appDir);
        String taskDir = resolveTaskDir(outputDir);
        try {
            // S1 读取页面信息
            sendTaskLog(ctx, "progress", "S1 读取页面信息并准备任务文件...", null);
            SysLcPageSource page = pageSourceMapper.selectById(Long.valueOf(pageId));
            if (page == null) {
                throw new ServiceException("页面模板不存在: " + pageId);
            }
            String vueSource = vo.getVueSource();
            if (StringUtils.isEmpty(vueSource)) {
                vueSource = page.getVueSource();
            }
            if (StringUtils.isEmpty(vueSource)) {
                throw new ServiceException("页面源码为空，请先在编辑器中保存页面");
            }
            checkCancelled(cancelFlag);

            // 解析目标数据库名（非主应用为 db_ + appKey；仅告知库名，连接信息由 OpenClaw 自动获取本机数据库配置）
            String dbName = resolveDatabaseName(appKey);
            if (dbName == null) {
                sendTaskLog(ctx, "warning",
                        "未获取到目标数据库名（" + (StringUtils.isNotEmpty(appKey) ? appKey : "主库")
                                + "），落库 SQL 将仅输出修改清单，请人工执行",
                        null);
            }

            // S2 写任务文件（页面信息 + Vue 源码 + 目标数据库名 + 目录边界，供本机 OpenClaw 直接读取；按 taskId 隔离避免并发覆盖）
            String taskFilePath = writeTaskFile(page, vueSource, taskId, appKey, appDir, outputDir, taskDir, dbName);
            sendTaskLog(ctx, "info", "S1 完成，任务文件已生成: " + taskFilePath
                    + (dbName != null ? "（目标数据库: " + dbName + "）" : ""), null);
            checkCancelled(cancelFlag);

            // S3 请求本机 OpenClaw，按 SKILL.md 执行静态转动态（SSE 流式转发）
            sendTaskLog(ctx, "progress",
                    "S2 正在请求本机 OpenClaw（龙虾）按 SKILL.md 执行静态转动态...", null);
            String fullText = requestOpenClaw(page, taskFilePath, ctx.emitter, cancelFlag, taskId, dbName,
                    config.getProjectDir(), outputDir, appDir, taskDir);
            checkCancelled(cancelFlag);

            // S4 解析 OpenClaw 返回的调整后 Vue 源码与修改清单（无则仅提示查看执行日志）
            String newVue = extractVueSource(fullText);
            JSONObject changeList = extractChangeList(fullText);
            // 强制将修改清单中的全部数据服务绑定到当前页面（page_id = 页面 ID），并替换落库 SQL 中的占位符
            changeList = normalizeChangeList(changeList, page, appKey, dbName);
            sendTaskLog(ctx, "info",
                    StringUtils.isNotEmpty(newVue)
                            ? "已解析调整后的 Vue 页面源码与修改清单，执行完成。"
                            : "未解析到调整后的页面源码，请查看上方执行日志（修改清单可能不完整）。",
                    null);

            sendTaskLog(ctx, "success",
                    StringUtils.isNotEmpty(newVue)
                            ? "OpenClaw 执行完成：静态转动态已完成，已返回调整后页面与修改清单"
                            : "OpenClaw 执行完成：请查看上方执行日志",
                    buildSuccessPayload(page, taskFilePath, taskId, newVue, changeList, outputDir));
        } catch (ServiceException ex) {
            log.warn("OpenClaw 技能执行失败 taskId={} pageId={}: {}", taskId, pageId, ex.getMessage());
            sendTaskLog(ctx, "error", ex.getMessage(), null);
        } catch (Exception ex) {
            log.error("OpenClaw 技能执行异常 taskId={} pageId={}", taskId, pageId, ex);
            sendTaskLog(ctx, "error", "OpenClaw 技能执行异常: " + ex.getMessage(), null);
        } finally {
            // 先置完成标志并清理注册表（页面刷新重连时按此判断任务是否已结束），再结束当前 SSE 流
            RunningTask done = runningTasks.remove(taskId);
            if (done != null) {
                done.finished = true;
            }
            pageTaskIndex.remove(pageId, taskId);
            pageLocks.remove(pageId);
            cancelFlags.remove(taskId);
            activeResponses.remove(taskId);
            sseHelper.completeEmitter(ctx.emitter);
        }
    }

    /**
     * 推送任务进度：先写入日志缓存（页面刷新后重连回放），再推给当前 SSE 订阅者。
     */
    private void sendTaskLog(RunningTask ctx, String type, String message, Object payload) {
        synchronized (ctx.logs) {
            if (ctx.logs.size() >= MAX_TASK_LOGS) {
                ctx.logs.remove(0);
            }
            ctx.logs.add(new LogEntry(type, message));
        }
        sseHelper.sendEvent(ctx.emitter, type, message, payload);
    }

    private void checkCancelled(AtomicBoolean cancelFlag) {
        if (cancelFlag.get()) {
            throw new ServiceException("用户已手动结束执行");
        }
    }

    /**
     * 解析当前请求所在子系统数据源标识（不同子系统 = 不同数据库连接）。
     *
     * <p>拦截器已按 X-App-Id / Referer / 会话绑定 appId 将 appKey 设置到请求线程；
     * 主库（平台）场景返回 null，OpenClaw 的落库目标为主库。</p>
     */
    private String resolveCurrentAppKey() {
        String ds = DynamicDataSourceContextHolder.getDataSourceType();
        if (StringUtils.isEmpty(ds) || "master".equals(ds) || "main".equals(ds)) {
            return null;
        }
        return ds;
    }

    /**
     * 解析当前任务目标数据库名（仅告知库名，连接信息由 OpenClaw 自动获取本机数据库配置）。
     *
     * <p>非主应用：数据库名按约定为 db_ + appKey（sys_app.app_key → db_xxx 映射，见 SKILL.md）；
     * 主库场景：从主库连接 URL 解析库名。</p>
     *
     * @param appKey 子系统标识（主库为 null）
     * @return 数据库名；无法确定时返回 null
     */
    private String resolveDatabaseName(String appKey) {
        if (StringUtils.isNotEmpty(appKey)) {
            // 非主应用：数据库名 = db_ + appKey，不依赖连接串配置
            return "db_" + appKey;
        }
        if (StringUtils.isEmpty(masterDbUrl)) {
            return null;
        }
        // 主库：从主库连接 URL 解析库名（如 jdbc:mysql://127.0.0.1:3306/ry-vue?useSSL=false → ry-vue）
        String jdbc = masterDbUrl.replaceFirst("(?i)^jdbc:", "");
        int queryIdx = jdbc.indexOf('?');
        if (queryIdx >= 0) {
            jdbc = jdbc.substring(0, queryIdx);
        }
        int schemeIdx = jdbc.indexOf("://");
        if (schemeIdx < 0) {
            return null;
        }
        String rest = jdbc.substring(schemeIdx + 3);
        int pathIdx = rest.indexOf('/');
        if (pathIdx <= 0) {
            return null;
        }
        return rest.substring(pathIdx + 1);
    }

    // ============================ 任务文件 ============================

    /**
     * 解析输出子目录标识（appDir）：主应用为 main，子系统为其 appKey。
     *
     * @param appKey 子系统标识（主库为 null）
     * @return main 或 appKey
     */
    private String resolveAppDir(String appKey) {
        return StringUtils.isNotEmpty(appKey) ? appKey : "main";
    }

    /**
     * 解析当前任务输出根目录（所有 Vue/ts 产物落盘位置）：{output-dir}/{main|appKey}。
     *
     * @param appDir 输出子目录标识（main 或 appKey）
     * @return 输出根目录绝对路径
     */
    private String resolveOutputDir(String appDir) {
        return config.getOutputDir() + File.separator + appDir;
    }

    /**
     * 解析当前任务任务文件目录：{output-dir}/{main|appKey}/.scratch/openclaw。
     *
     * @param outputDir 当前任务输出根目录
     * @return 任务文件目录绝对路径
     */
    private String resolveTaskDir(String outputDir) {
        return outputDir + File.separator + ".scratch" + File.separator + "openclaw";
    }

    /**
     * 比较两个目录路径是否指向同一位置（忽略大小写与末尾分隔符，兼容 Windows/Linux 写法差异）。
     */
    private boolean isSamePath(String pathA, String pathB) {
        if (StringUtils.isEmpty(pathA) || StringUtils.isEmpty(pathB)) {
            return false;
        }
        String a = pathA.replace('\\', '/').replaceFirst("/+$", "");
        String b = pathB.replace('\\', '/').replaceFirst("/+$", "");
        return a.equalsIgnoreCase(b);
    }

    /**
     * 将页面信息、Vue 源码与目标数据库名写入任务 JSON 文件，供本机 OpenClaw 直接读取
     * （页面源码较大，直接塞入提示词会撑爆上下文，落盘读取更可靠）。
     *
     * <p>文件位置：{output-dir}/{appDir}/.scratch/openclaw/{taskId}.json（输出目录内，按任务隔离）。
     * 原 Git 项目目录（original）严格只读，任务文件一律不写入。</p>
     */
    private String writeTaskFile(SysLcPageSource page, String vueSource, String taskId, String appKey,
            String appDir, String outputDir, String taskDir, String dbName) {
        File dirFile = new File(taskDir);
        if (!dirFile.exists() && !dirFile.mkdirs()) {
            throw new ServiceException("无法创建任务文件目录: " + taskDir);
        }
        String path = taskDir + File.separator + taskId + ".json";
        JSONObject task = new JSONObject();
        task.put("taskId", taskId);
        task.put("pageId", page.getId());
        task.put("pageCode", page.getPageCode());
        task.put("pageName", page.getPageName());
        task.put("pageDescription", page.getPageDescription());
        task.put("modelId", page.getModelId());
        task.put("pageCategory", page.getPageCategory());
        task.put("terminalType", page.getTerminalType());
        task.put("modelTableName", page.getModelTableName());
        task.put("skillPath", config.getSkillPath());
        // 目录边界：original 为原 Git 项目仓库（严格只读），输出目录为所有 Vue/ts 产物落盘位置
        task.put("originalDir", config.getProjectDir());
        task.put("projectDir", config.getProjectDir());
        task.put("appDir", appDir);
        task.put("outputDir", outputDir);
        task.put("taskDir", taskDir);
        task.put("vueSource", vueSource);
        // 目标数据库：仅告知数据库名（非主应用为 db_ + appKey），连接信息由 OpenClaw 自动获取本机数据库配置
        task.put("dbAppKey", StringUtils.isNotEmpty(appKey) ? appKey : "master");
        if (StringUtils.isNotEmpty(dbName)) {
            task.put("dbName", dbName);
        }
        try {
            Files.writeString(Path.of(path), JSON.toJSONString(task), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new ServiceException("写入任务文件失败: " + e.getMessage());
        }
        log.info("OpenClaw 任务文件已生成: {}（{} 字符）", path, vueSource.length());
        return path;
    }

    // ============================ 提示词 ============================

    private String buildSystemPrompt(String dbName, String originalDir, String outputDir, String appDir, String taskDir) {
        return "你是慧点点低代码平台的驻场开发智能体（运行于本机 OpenClaw）。"
                + "本次任务：按项目 SKILL.md 规范对指定页面执行「静态转动态」改造。硬性要求：\n"
                + "1. 第一步必须读取 SKILL.md 文件（路径见任务文件 skillPath 字段），完整遵循其开发流程、"
                + "SQL 编写规范（命名参数/IFNULL 判空/不写自带 LIMIT/ORDER BY 确定列/del_flag='0'/字典翻译/别名禁 t 结尾等）、"
                + "数据服务命名规范与避坑指南；\n"
                + "2. 任务详情与页面 Vue 源码见任务 JSON 文件（路径见 user 消息），页面源码在 vueSource 字段，"
                + "目标数据库名在 dbName 字段（子系统标识 dbAppKey 字段，主库为 master）；"
                + "页面「需求分析·页面详细设计说明」在 pageDescription 字段，必须据此理解页面代码结构与各区域/数据点"
                + "的对应关系（user 消息中也会给出）；\n"
                + "3. 【任务边界】本次会话只处理本任务文件（taskId 字段）对应的页面，禁止读取、修改或参考"
                + " 任务文件 taskDir 字段目录（" + taskDir + "）下其他任务文件与其他页面的内容；\n"
                + "4. 【目标数据库】本次任务目标数据库为 " + (StringUtils.isNotEmpty(dbName) ? dbName : "（任务文件 dbName 字段）")
                + "（子系统标识见任务文件 dbAppKey 字段），数据库连接信息由你根据本机数据库环境自动获取"
                + "（见 SKILL.md 〇 运行库确认），所有 SQL 操作（元数据查询、SQL 校验、落库、验证）必须连接该数据库执行，"
                + "禁止在其他数据库执行、禁止臆造数据库名；\n"
                + "5. 静态转动态：识别页面硬编码/Mock 静态数据点，设计并落地数据服务接口（sys_lc_data_service），"
                + "将页面静态数据替换为数据服务接口动态获取；【数据服务归属】所有生成的数据服务必须绑定当前页面"
                + "（sys_lc_data_service.page_id = 任务文件 pageId 字段值，即当前页面 ID），不得使用占位符、不得绑定其他页面；"
                + "【自动落库】SQL 编写校验通过后，直接在本机连接目标数据库执行落库（幂等 INSERT + UPDATE，见 SKILL.md 十 10.1），"
                + "执行后必须清除 Redis 数据服务缓存（SKILL.md 10.2 脚本/命令），并用 curl 带 X-App-Id 验证接口返回正确（SKILL.md 10.3）；\n"
                + "6. 【目录隔离·红线】任务文件 originalDir / projectDir 字段为原 Git 项目仓库（original，"
                + "当前为 " + originalDir + "），该目录严格只读：禁止对其下任何文件执行写入、修改、删除、重命名、移动，"
                + "禁止在其中创建任何文件（含临时文件、.scratch、Vue/ts、SQL、文档），禁止在其中执行任何 git 命令。"
                + "本次会话所有产出物只能写入任务文件 outputDir 字段指定的输出目录（当前为 " + outputDir + "，"
                + "即 {output-dir}/{main|appKey}，appDir=" + appDir + "），输出目录下按页面所属模型表名建子目录；\n"
                + "7. 【产出物·调整后页面】完成改造后，将调整后的完整 Vue 页面源码同时执行以下两件事（缺一不可）：\n"
                + "   ① 落盘到输出目录：outputDir/{模型表名}/{页面编码}.vue（模型表名、页面编码见任务文件"
                + " modelTableName / pageCode 字段，目录不存在则新建；禁止写入 original 目录）；\n"
                + "   ② 将完整 Vue 源码直接输出在回复中，用 ```vue 代码围栏包裹"
                + "（必须包含 <template> + <script setup> + <style scoped> 三段完整源码）；\n"
                + "   落盘文件内容与回复中的源码必须完全一致（平台前端以回复中的源码回填编辑器自动保存）；\n"
                + "8. 【产出物·修改清单】最后输出修改清单，用 ```json 代码围栏包裹，格式固定为："
                + "{\"services\":[{\"pageId\":\"当前页面ID（任务文件 pageId 字段值）\",\"code\":\"数据服务编码\",\"name\":\"接口名\","
                + "\"type\":\"list/stats/relate/query\",\"purpose\":\"用途说明\",\"sql\":\"完整 SQL\"}],"
                + "\"changes\":[\"页面改造点说明1\",\"页面改造点说明2\"],"
                + "\"sqlScript\":\"已在目标数据库执行完成的落库 SQL 记录（幂等 INSERT + UPDATE + 清缓存命令，page_id 使用当前页面 ID）\"}；"
                + " services 数组中每个元素 pageId 必须与任务文件 pageId 一致；\n"
                + "9. 执行过程中分步输出进度说明（含落库执行与缓存清理结果），最终输出变更清单（数据服务编码清单 + 页面改造点清单 + 落库 SQL 执行记录）；\n"
                + "10. 全程使用中文输出；\n"
                + "11. 【禁止 git 操作】本次任务全程禁止执行任何 git 命令（git add / git commit / git push / git pull / git stash"
                + " / git checkout / git branch 等），禁止创建分支、提交代码或推送变更；尤其禁止在 originalDir"
                + "（原 Git 项目仓库）内执行任何 git 命令；代码提交统一由人工管理。";
    }

    private String buildUserPrompt(SysLcPageSource page, String taskFilePath, String dbName,
            String originalDir, String outputDir, String appDir, String taskDir) {
        StringBuilder sb = new StringBuilder();
        sb.append("【SKILL.md 文件】请先读取：").append(config.getSkillPath()).append("\n");
        sb.append("【任务文件（页面信息 + Vue 源码 + 目标数据库连接信息）】请先读取：").append(taskFilePath).append("\n");
        sb.append("【目录说明】original（原 Git 项目仓库，严格只读，禁止写/改/删）: ").append(originalDir).append("\n");
        sb.append("【输出目录】（所有 Vue/ts 产物写此处，按模型表建子目录）: ").append(outputDir).append("\n");
        sb.append("【appDir】").append(appDir).append("，【任务目录】").append(taskDir).append("\n\n");
        sb.append("页面 ID：").append(page.getId())
                .append("，页面编码：").append(page.getPageCode())
                .append("，页面名称：").append(page.getPageName())
                .append("，主表：").append(page.getModelTableName() != null ? page.getModelTableName() : "-")
                .append("\n");
        // 需求分析（页面详细设计说明）：帮助 OpenClaw 理解页面代码结构与各区域/数据点的对应关系
        if (StringUtils.isNotEmpty(page.getPageDescription())) {
            sb.append("【需求分析·页面详细设计说明】").append(page.getPageDescription()).append("\n");
        } else {
            sb.append("【需求分析】该页面暂无详细设计说明，请结合 Vue 源码自行梳理页面功能与数据点。\n");
        }
        sb.append("\n");
        if (StringUtils.isNotEmpty(dbName)) {
            sb.append("【目标数据库】数据库名：").append(dbName)
                    .append("（子系统标识见任务文件 dbAppKey 字段），连接信息由你自动获取本机数据库配置")
                    .append("（见 SKILL.md 〇 运行库确认），所有 SQL 操作必须在该数据库执行。\n\n");
        }
        sb.append("请开始执行：\n");
        sb.append("1) 读取 SKILL.md 与任务文件，确认页面信息与元数据；\n");
        sb.append("2) 按 SKILL.md 流程完成静态转动态（静态数据点分析 → 数据服务设计 → SQL 编写与校验 → 前端改造）；\n");
        sb.append("3) 【数据服务归属】所有生成的数据服务必须绑定当前页面：sys_lc_data_service 落库脚本的 page_id")
                .append(" 必须使用上方页面 ID（").append(page.getId()).append("），修改清单 services 每项的 pageId 也必须是该值，")
                .append("不得使用占位符或绑定其他页面；\n");
        sb.append("4) 【自动落库】SQL 校验通过后，直接连接目标数据库执行落库（幂等 INSERT + UPDATE，SKILL.md 十），")
                .append("执行后清除 Redis 数据服务缓存（SKILL.md 10.2），再用 curl 带 X-App-Id 验证接口（SKILL.md 10.3），")
                .append("并在进度说明中报告落库与清缓存结果；\n");
        sb.append("5) 【目录隔离】original（原 Git 项目目录）严格只读，禁止写/改/删其中任何文件；\n");
        sb.append("6) 将调整后的完整 Vue 源码落盘到输出目录 outputDir/{模型表名}/{页面编码}.vue（目录不存在则新建），")
                .append("同时在回复中用 ```vue 围栏输出完整源码（内容与落盘文件一致，供前端回填保存），")
                .append("最后输出修改清单（```json 围栏）。");
        return sb.toString();
    }

    // ============================ 请求本机 OpenClaw ============================

    /**
     * 通过 OpenClaw 官方 OpenAI 兼容端点（{@code /v1/chat/completions}，stream=true）调用本机 OpenClaw，
     * 将其 SSE 输出文本逐步转发给前端（progress 事件），返回完整输出文本。
     *
     * <p>官方文档确认：该端点与 {@code openclaw agent} 使用相同的智能体执行路径（完整工具/技能能力），
     * 是 OpenClaw 唯一支持流式同步返回的 HTTP 端点（{@code /v1/agent/run} 不存在）。
     * 请求体为 OpenAI chat 格式 messages 数组；
     * 请求头保留 {@code x-openclaw-agent-id}、{@code x-openclaw-session-key}（会话隔离）。</p>
     *
     * <p>SSE 响应兼容两种格式：<br>
     * - OpenAI 兼容：data: {"choices":[{"delta":{"content":"..."}}]}，以 data: [DONE] 结束；<br>
     * - OpenClaw 原生：data: {"type":"message","message":"..."}（chatPath 配置为 /api/chat 时）。</p>
     *
     * <p>产出物过滤：OpenClaw 按提示词要求用 ```vue / ```json 代码围栏输出调整后页面源码与修改清单，
     * 围栏内内容体积大（完整 Vue 源码）不再逐字转发前端日志（避免刷屏），仅收集到完整文本中，
     * 由调用方解析后随 success 事件下发。</p>
     *
     * @return OpenClaw 完整输出文本（含进度说明 + ```vue 围栏源码 + ```json 修改清单）
     */
    private String requestOpenClaw(SysLcPageSource page, String taskFilePath, SseEmitter emitter,
            AtomicBoolean cancelFlag, String taskId, String dbName, String originalDir, String outputDir,
            String appDir, String taskDir) throws IOException {
        String url = config.getBaseUrl() + config.getChatPath();
        // OpenAI chat 格式请求体：system + user 双消息
        Map<String, Object> reqMap = new HashMap<>(4);
        reqMap.put("model", config.getModel());
        List<Map<String, String>> messages = new ArrayList<>(2);
        Map<String, String> systemMsg = new HashMap<>(2);
        systemMsg.put("role", "system");
        systemMsg.put("content", buildSystemPrompt(dbName, originalDir, outputDir, appDir, taskDir));
        messages.add(systemMsg);
        Map<String, String> userMsg = new HashMap<>(2);
        userMsg.put("role", "user");
        userMsg.put("content", buildUserPrompt(page, taskFilePath, dbName, originalDir, outputDir, appDir, taskDir));
        messages.add(userMsg);
        reqMap.put("messages", messages);
        reqMap.put("stream", true);
        reqMap.put("max_tokens", 65536);
        // 注意：不要传 user 字段——OpenAI 兼容端点会从 user 派生稳定会话键导致多任务共用会话（串扰）

        Request.Builder requestBuilder = new Request.Builder()
                .url(url)
                .post(RequestBody.create(MEDIA_JSON, JSON.toJSONString(reqMap)))
                .addHeader("Content-Type", "application/json")
                .addHeader("Accept", "text/event-stream");
        if (StringUtils.isNotEmpty(config.getApiKey())) {
            requestBuilder.addHeader("Authorization", "Bearer " + config.getApiKey());
        }
        if (StringUtils.isNotEmpty(config.getAgentId())) {
            requestBuilder.addHeader("x-openclaw-agent-id", config.getAgentId());
        }
        // 会话隔离：每个任务使用唯一 sessionKey，多个页面任务并行时互不串扰
        requestBuilder.addHeader("x-openclaw-session-key", taskId);
        log.info("请求本机 OpenClaw taskId={} url={} agentId={} model={}",
                taskId, url, config.getAgentId(), config.getModel());

        try (Response response = client.newCall(requestBuilder.build()).execute()) {
            activeResponses.put(taskId, response);
            if (!response.isSuccessful()) {
                String err = response.body() != null ? response.body().string() : "";
                throw new ServiceException(
                        "OpenClaw 请求失败：HTTP " + response.code() + " " + err);
            }
            if (response.body() == null) {
                throw new ServiceException("OpenClaw 响应体为空");
            }
            StringBuilder fullText = new StringBuilder();
            StringBuilder pending = new StringBuilder();
            // 产出物围栏标记：进入 ```vue / ```json 围栏后不再转发前端日志（完整源码体积大，避免刷屏）
            boolean inFence = false;
            // 心跳与文本节流：OpenClaw 工具调用期间可能长时间无文本输出，静默期定时发 ping 保持连接
            // （防 nginx 等代理层空闲超时断开）；无换行的短文本按时间节流转发，避免长期积压造成前端无日志
            long lastHeartbeat = System.currentTimeMillis();
            long lastFlush = System.currentTimeMillis();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(response.body().byteStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    checkCancelled(cancelFlag);
                    long now = System.currentTimeMillis();
                    // 心跳：15 秒无输出即发 ping（前端忽略），保证连接活跃、及早发现 emitter 已断开
                    if (now - lastHeartbeat >= 15_000) {
                        sseHelper.sendProgress(emitter, "ping", "");
                        lastHeartbeat = now;
                    }
                    line = line.trim();
                    if (line.isEmpty() || line.startsWith(":")) {
                        continue;
                    }
                    if (!line.startsWith("data:")) {
                        continue;
                    }
                    String segment = line.substring(5).trim();
                    if ("[DONE]".equals(segment)) {
                        break;
                    }
                    // Agent 原生结束事件（type=done/complete/finished）
                    if (isAgentRunDone(segment)) {
                        break;
                    }
                    String text = parseDeltaText(segment);
                    if (StringUtils.isEmpty(text)) {
                        continue;
                    }
                    fullText.append(text);
                    // 围栏外文本才转发前端日志；围栏内（源码/JSON 产出物）仅收集（状态机处理开/闭围栏）
                    StringBuilder forward = new StringBuilder();
                    int idx = 0;
                    int fenceIdx;
                    while ((fenceIdx = text.indexOf("```", idx)) >= 0) {
                        if (!inFence) {
                            forward.append(text, idx, fenceIdx);
                        }
                        inFence = !inFence;
                        idx = fenceIdx + 3;
                    }
                    if (!inFence) {
                        forward.append(text.substring(idx));
                    }
                    if (forward.length() > 0) {
                        pending.append(forward);
                        // 按行/长度/时间节流转发，避免碎片事件淹没前端；无换行的短文本按 3 秒节流，防止积压不刷新
                        if (pending.indexOf("\n") >= 0 || pending.length() >= 1500
                                || now - lastFlush >= 3_000) {
                            flushPending(emitter, pending);
                            lastFlush = now;
                        }
                    }
                }
                flushPending(emitter, pending);
            }
            return fullText.toString();
        } finally {
            activeResponses.remove(taskId);
        }
    }

    private void flushPending(SseEmitter emitter, StringBuilder pending) {
        if (pending.length() == 0) {
            return;
        }
        sseHelper.sendProgress(emitter, "progress", pending.toString());
        pending.setLength(0);
    }

    /**
     * 判断 SSE data 段是否为 Agent 原生结束事件（type=done/complete/finished）。
     */
    private boolean isAgentRunDone(String jsonSegment) {
        if (StringUtils.isEmpty(jsonSegment)) {
            return false;
        }
        try {
            JSONObject json = JSON.parseObject(jsonSegment);
            if (json == null) {
                return false;
            }
            String type = json.getString("type");
            return "done".equals(type) || "complete".equals(type) || "finished".equals(type);
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 解析 OpenClaw SSE 单条 data 段的文本内容，兼容 OpenAI 兼容格式与 OpenClaw 原生格式。
     */
    private String parseDeltaText(String jsonSegment) {
        if (StringUtils.isEmpty(jsonSegment)) {
            return null;
        }
        try {
            JSONObject json = JSON.parseObject(jsonSegment);
            if (json == null) {
                return null;
            }
            // OpenAI 兼容：choices[0].delta.content（流式）/ choices[0].message.content（非流式）
            JSONArray choices = json.getJSONArray("choices");
            if (choices != null && !choices.isEmpty()) {
                JSONObject choice = choices.getJSONObject(0);
                if (choice != null) {
                    JSONObject message = choice.getJSONObject("delta");
                    if (message == null) {
                        message = choice.getJSONObject("message");
                    }
                    if (message != null && StringUtils.isNotEmpty(message.getString("content"))) {
                        return message.getString("content");
                    }
                    return null;
                }
            }
            // OpenClaw 原生：{"type":"message","message":"..."}
            String type = json.getString("type");
            String message = json.getString("message");
            if ("error".equals(type)) {
                throw new ServiceException("OpenClaw 执行错误: " + message);
            }
            if (StringUtils.isNotEmpty(type) && StringUtils.isNotEmpty(message)) {
                return message;
            }
            return null;
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            log.debug("OpenClaw SSE 段解析失败，忽略: {}", jsonSegment);
            return null;
        }
    }

    // ============================ 产出物解析 ============================

    /**
     * 从 OpenClaw 完整输出中提取调整后的 Vue 页面源码。
     *
     * <p>优先匹配 ```vue / ```html 代码围栏内的三段式 SFC（template + script + style）；
     * 未命中时兜底提取全文首个 {@code <template} 至末尾 {@code </style>} 片段。</p>
     *
     * @return 调整后的 Vue 源码；未解析到返回 null
     */
    private String extractVueSource(String fullText) {
        if (StringUtils.isEmpty(fullText)) {
            return null;
        }
        // 优先：```vue / ```html 围栏内的完整 SFC
        Matcher fence = VUE_FENCE.matcher(fullText);
        if (fence.find()) {
            String code = fence.group(1).trim();
            if (code.startsWith("<template")) {
                return code;
            }
        }
        // 兜底：全文首个 <template 至末尾 </style>
        int start = fullText.indexOf("<template");
        int end = fullText.lastIndexOf("</style>");
        if (start >= 0 && end > start) {
            return fullText.substring(start, end + "</style>".length()).trim();
        }
        return null;
    }

    /**
     * 从 OpenClaw 完整输出中提取修改清单（JSON）。
     *
     * <p>优先解析 ```json 代码围栏内容；未命中时兜底解析全文首个 {@code \{} 至末尾 {@code \}} 的 JSON。</p>
     *
     * @return 修改清单（services / changes / sqlScript）；未解析到返回 null
     */
    private JSONObject extractChangeList(String fullText) {
        if (StringUtils.isEmpty(fullText)) {
            return null;
        }
        // 优先：```json 围栏
        Matcher fence = CHANGE_FENCE.matcher(fullText);
        while (fence.find()) {
            JSONObject obj = tryParseJson(fence.group(1));
            if (obj != null) {
                return obj;
            }
        }
        // 兜底：全文最后一个 JSON 对象（修改清单在末尾输出）
        int start = fullText.indexOf('{');
        int end = fullText.lastIndexOf('}');
        if (start >= 0 && end > start) {
            JSONObject obj = tryParseJson(fullText.substring(start, end + 1));
            if (obj != null) {
                return obj;
            }
        }
        return null;
    }

    private JSONObject tryParseJson(String text) {
        if (StringUtils.isEmpty(text)) {
            return null;
        }
        try {
            JSONObject obj = JSON.parseObject(text.trim());
            if (obj != null) {
                return obj;
            }
        } catch (Exception ignored) {
            // 解析失败返回 null，由调用方回退
        }
        return null;
    }

    /**
     * 规范化修改清单：确保生成的数据服务均绑定当前页面（sys_lc_data_service.page_id = 页面 ID）。
     *
     * <p>无论 OpenClaw 是否按提示词填写 pageId，后端统一强制收敛：
     * services 每项注入 pageId 字段；sqlScript 中 {@code page_id} 占位符
     * （{@code <page_id>} / {@code <pageId>} / {@code {pageId}}）替换为真实页面 ID，
     * 避免落库脚本将数据服务绑定到其他页面或残留占位符。</p>
     *
     * @param changeList OpenClaw 返回的修改清单（可能为 null）
     * @param page       当前页面（取其 ID 作为数据服务归属页面）
     * @param appKey     子系统标识（主库为 null）
     * @param dbName     目标数据库名（可能为 null）
     * @return 规范化后的修改清单；入参为 null 时返回 null
     */
    private JSONObject normalizeChangeList(JSONObject changeList, SysLcPageSource page, String appKey, String dbName) {
        if (changeList == null || page == null || page.getId() == null) {
            return changeList;
        }
        Long pageId = page.getId();
        // 修改清单顶层注入页面归属信息
        changeList.put("pageId", pageId);
        // 注入落库目标数据库名（前端展示：OpenClaw 已在该库自动执行落库 SQL）
        if (StringUtils.isNotEmpty(dbName)) {
            changeList.put("dbName", dbName);
            changeList.put("dbAppKey", StringUtils.isNotEmpty(appKey) ? appKey : "master");
        }
        // services 每项强制绑定当前页面
        JSONArray services = changeList.getJSONArray("services");
        if (services != null) {
            for (int i = 0; i < services.size(); i++) {
                JSONObject svc = services.getJSONObject(i);
                if (svc != null) {
                    svc.put("pageId", pageId);
                }
            }
        }
        // 落库 SQL 摘要中的 page_id 占位符替换为真实页面 ID
        String sqlScript = changeList.getString("sqlScript");
        if (StringUtils.isNotEmpty(sqlScript)) {
            sqlScript = sqlScript.replace("<page_id>", String.valueOf(pageId))
                    .replace("<pageId>", String.valueOf(pageId))
                    .replace("{pageId}", String.valueOf(pageId));
            changeList.put("sqlScript", sqlScript);
        }
        return changeList;
    }

    // ============================ 产出物 ============================

    /**
     * success 事件载荷：调整后 Vue 源码（vueSource）+ 修改清单（changeList）+ 执行摘要。
     */
    private Map<String, Object> buildSuccessPayload(SysLcPageSource page, String taskFilePath, String taskId,
            String newVue, JSONObject changeList, String outputDir) {
        Map<String, Object> payload = new LinkedHashMap<>();
        Map<String, Object> artifacts = new LinkedHashMap<>();
        artifacts.put("summary", StringUtils.isNotEmpty(newVue)
                ? "OpenClaw 已完成静态转动态执行：已返回调整后的页面源码与修改清单（数据服务编码清单、页面改造点、落库 SQL 摘要），"
                        + "请在前端确认并保存页面。"
                : "OpenClaw 执行完成，但未解析到调整后的页面源码，请查看上方执行日志；修改清单可能不完整。");
        artifacts.put("taskFile", taskFilePath);
        // 产出物落盘说明：改造后 Vue/ts 已写入输出目录（original 原 Git 仓库只读，禁止写入）
        if (StringUtils.isNotEmpty(outputDir)) {
            artifacts.put("outputDir", outputDir);
        }
        payload.put("artifacts", artifacts);
        payload.put("pageId", page.getId());
        payload.put("taskId", taskId);
        // 调整后的 Vue 页面源码（前端可直接回填编辑器保存）
        payload.put("vueSource", newVue);
        // 修改清单：services（数据服务编码清单）/ changes（页面改造点）/ sqlScript（落库 SQL 摘要）
        payload.put("changeList", changeList);
        return payload;
    }

}
