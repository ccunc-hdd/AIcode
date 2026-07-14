package com.huidiandian.ai.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import com.huidiandian.ai.domain.vo.PageOptimizeReqVo;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeBuildServiceClient;
import com.huidiandian.ai.service.lowcode.helper.PageOptimizePatchApplier;
import com.huidiandian.ai.service.lowcode.helper.PageOptimizePromptHelper;
import com.huidiandian.ai.util.PromptVarsUtil;
import com.huidiandian.ai.service.lowcode.LowcodeAgentLlmClient;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.vo.SysLcModelColumnSimpleVo;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.huidiandian.common.core.redis.RedisCache;
import org.springframework.jdbc.core.JdbcTemplate;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.service.ISysLcDataServiceService;
import com.alibaba.fastjson2.JSON;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 页面优化 AI 服务控制器
 *
 * @author huidiandian
 */
@RestController
@RequestMapping("/ai/page")
public class PageOptimizeController extends BaseController {

    private static final Logger log = LoggerFactory.getLogger(PageOptimizeController.class);

    @Autowired
    private SysLcDynamicPageService sysLcDynamicPageService;

    @Autowired
    private ISysLcModelService sysLcModelService;

    @Autowired
    private ISysLcDataServiceService sysLcDataServiceService;

    @Autowired
    private PromptVarsUtil promptVarsUtil;

    @Autowired
    private LowcodeAgentLlmClient agentLlmClient;

    @Autowired
    private LowcodeAgentSseHelper sseHelper;

    @Autowired
    private ThreadPoolTaskExecutor lowcodeAgentExecutor;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private RedisCache redisCache;

    @Autowired
    private PageOptimizePromptHelper promptHelper;

    @Autowired
    private LowcodeBuildServiceClient buildServiceClient;

    /** 与 spring.mvc.async.request-timeout、一键编写 SSE 超时对齐，默认 20 分钟 */
    @Value("${ai.agent.sse-timeout-ms:1200000}")
    private long sseTimeoutMs;

    /**
     * 页面优化流式对话接口
     */
    @PostMapping(value = "/optimize", produces = "text/event-stream")
    public SseEmitter optimizePage(@RequestBody PageOptimizeReqVo vo) {
        SseEmitter emitter = new SseEmitter(sseTimeoutMs);
        emitter.onTimeout(() -> log.warn("页面优化 SSE 超时, templateId={}", vo.getTemplateId()));
        emitter.onError(ex -> log.warn("页面优化 SSE 异常结束, templateId={}, err={}", vo.getTemplateId(),
                ex != null ? ex.getMessage() : "null"));

        if (StringUtils.isEmpty(vo.getTemplateId())) {
            sseHelper.sendProgress(emitter, "error", "页面模板 ID 不能为空");
            sseHelper.completeEmitter(emitter);
            return emitter;
        }

        // 主线程获取用户名，避免子线程 ThreadLocal 安全上下文丢失
        String username = getUsername();

        lowcodeAgentExecutor.execute(() -> {
            try {
                // 1. 获取页面源码与模板数据
                SysLcPageSource page = sysLcDynamicPageService.selectSourceById(Long.valueOf(vo.getTemplateId()));
                if (page == null) {
                    sseHelper.sendProgress(emitter, "error", "未找到页面模板（ID: " + vo.getTemplateId() + "）");
                    sseHelper.completeEmitter(emitter);
                    return;
                }

                // 2. 页面优化功能不再加载组件说明文档，传空字符串
                String componentDocs = "";

                // 3. 获取并渲染 {target_node_detail_templates} 后的数据
                String detailTemplatesPlaceholder = "{target_node_detail_templates}";
                String renderedDetailTemplates = promptVarsUtil.replaceAll(
                        detailTemplatesPlaceholder,
                        vo.getPageCategory(),
                        vo.getModelId(),
                        vo.getTemplateId(),
                        null, null, null, null);

                // 4. 组装 AI Prompt（从外部模板文件加载，避免硬编码）
                String lcListSlotContext = buildLcListSlotContext(vo.getLcListSlotInfo());
                String dataServiceContext = buildDataServiceContext(vo.getSelectedDataServices(), vo.getRequirement());

                String userPrompt = promptHelper.buildUserPrompt(
                        vo.getRequirement(),
                        renderedDetailTemplates,
                        componentDocs,
                        page.getVueSource(),
                        dataServiceContext)
                        .replace("{lc_list_slot_context}", lcListSlotContext);

                String systemPrompt = promptHelper.getSystemPrompt();

                sseHelper.sendProgress(emitter, "progress", "正在调用 AI 生成增量补丁（未开启思考模式）...");

                // 5. 强制关闭 thinking；只让模型返回 SEARCH/REPLACE 差异
                String result = agentLlmClient.generate("page-optimize", systemPrompt, userPrompt, 0, 0.5, false);

                if (StringUtils.isEmpty(result)) {
                    sseHelper.sendProgress(emitter, "error", "AI 优化未返回有效结果");
                } else {
                    // 1. 尝试解析并入库/更新 AI 自动生成的数据服务配置 (JSON)
                    try {
                        List<SysLcDataService> services = parseDataServices(result);
                        if (!services.isEmpty()) {
                            sseHelper.sendProgress(emitter, "progress", "检测到 AI 自动生成了 " + services.size() + " 个数据服务配置，正在保存/更新至数据库...");
                            for (SysLcDataService service : services) {
                                if (StringUtils.isEmpty(service.getCode())) {
                                    continue;
                                }
                                // 补全默认必要字段
                                service.setPageId(Long.valueOf(vo.getTemplateId()));
                                service.setType("2"); // 2: 自定义SQL查询
                                if (StringUtils.isEmpty(service.getStatus())) {
                                    service.setStatus("0"); // 0: 正常
                                }
                                if (StringUtils.isEmpty(service.getName())) {
                                    service.setName(service.getCode());
                                }

                                // 检查数据库中是否已存在该 code
                                SysLcDataService exist = sysLcDataServiceService.selectSysLcDataServiceByCode(service.getCode());
                                if (exist != null) {
                                    service.setId(exist.getId());
                                    service.setUpdateBy(username);
                                    sysLcDataServiceService.updateSysLcDataService(service);
                                    sseHelper.sendProgress(emitter, "progress", "数据服务接口 [" + service.getCode() + "] 已覆盖更新");
                                } else {
                                    service.setCreateBy(username);
                                    sysLcDataServiceService.insertSysLcDataService(service);
                                    sseHelper.sendProgress(emitter, "progress", "数据服务接口 [" + service.getCode() + "] 已成功创建");
                                }
                            }
                        }
                    } catch (Exception ex) {
                        log.error("页面优化保存数据服务发生异常", ex);
                        sseHelper.sendProgress(emitter, "progress", "⚠️ 数据服务保存失败，将继续应用页面补丁: " + ex.getMessage());
                    }

                    // 2. 应用 SEARCH/REPLACE 差异到原页面源码，再回填完整结果
                    String originalVue = page.getVueSource() != null ? page.getVueSource() : "";
                    PageOptimizePatchApplier.ApplyResult applyResult =
                            PageOptimizePatchApplier.apply(originalVue, result);
                    if (!applyResult.isSuccess()) {
                        String errDetail = applyResult.getErrors().isEmpty()
                                ? "未能应用任何差异块"
                                : String.join("；", applyResult.getErrors());
                        sseHelper.sendProgress(emitter, "error", "页面补丁应用失败：" + errDetail);
                    } else {
                        sseHelper.sendProgress(emitter, "progress",
                                "已成功应用 " + applyResult.getAppliedCount() + " 处增量修改");
                        sseHelper.sendProgress(emitter, "success", applyResult.getSource());
                    }
                }
            } catch (Exception e) {
                log.error("Page optimization AI process error", e);
                sseHelper.sendProgress(emitter, "error", "AI 优化过程中发生系统异常: " + e.getMessage());
            } finally {
                sseHelper.completeEmitter(emitter);
            }
        });

        return emitter;
    }

    /**
     * 从大模型返回的内容中解析自定义 SQL 数据服务配置
     */
    private List<SysLcDataService> parseDataServices(String content) {
        List<SysLcDataService> list = new ArrayList<>();
        if (StringUtils.isEmpty(content)) {
            return list;
        }
        Pattern pattern = Pattern.compile("```json\\s*([\\s\\S]*?)\\s*```");
        Matcher matcher = pattern.matcher(content);
        while (matcher.find()) {
            String jsonStr = matcher.group(1).trim();
            try {
                if (jsonStr.startsWith("[")) {
                    List<SysLcDataService> services = JSON.parseArray(jsonStr, SysLcDataService.class);
                    if (services != null) {
                        list.addAll(services);
                    }
                } else if (jsonStr.startsWith("{")) {
                    SysLcDataService service = JSON.parseObject(jsonStr, SysLcDataService.class);
                    if (service != null) {
                        list.add(service);
                    }
                }
            } catch (Exception e) {
                log.error("解析数据服务配置 JSON 失败: " + jsonStr, e);
            }
        }
        return list;
    }

    /**
     * 将前端提取的 LcList 插槽作用域变量信息拼接成 Prompt 节
     * 让 AI 明确知道页面中每个 LcList 组件的循环变量名与插槽结构，
     * 并附上对应表的字段中文名映射，避免 AI 用英文字段名当标签。
     */
    private String buildLcListSlotContext(List<Map<String, Object>> slotInfoList) {
        if (slotInfoList == null || slotInfoList.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("### 2.5 页面中 LcList 组件的循环体变量说明\n");
        sb.append("以下是当前页面中各 LcList 组件的标识与自定义插槽作用域变量，请在优化时严格使用对应变量名访问行数据，不要自行假设变量名：\n\n");
        for (Map<String, Object> item : slotInfoList) {
            String ref = item.get("ref") != null ? (String) item.get("ref") : "（未配置 ref）";
            String tableName = item.get("tableName") != null ? (String) item.get("tableName") : null;
            String serviceCode = item.get("serviceCode") != null ? (String) item.get("serviceCode") : null;
            sb.append("- **LcList** ref=\"").append(ref).append("\"");
            if (tableName != null) {
                sb.append("，数据表：`").append(tableName).append("`");
            }
            if (serviceCode != null) {
                sb.append("，数据服务：`").append(serviceCode).append("`");
            }
            sb.append("\n");

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> slots = (List<Map<String, Object>>) item.get("slots");
            if (slots != null && !slots.isEmpty()) {
                for (Map<String, Object> slot : slots) {
                    String slotName = (String) slot.get("slotName");
                    String vars = slot.get("vars") != null ? (String) slot.get("vars") : "row";
                    sb.append("  - 插槽 `#").append(slotName).append("=\"{ ").append(vars).append(" }\"` → 循环变量为 `")
                            .append(vars).append("`，代表该列表单行/单卡数据对象\n");
                }
            } else {
                sb.append("  - 未检测到自定义插槽（使用默认渲染）\n");
            }

            // 查询该表或该数据服务的字段中文名映射，喂给 AI 作为白名单
            if (StringUtils.isNotEmpty(tableName)) {
                appendColumnLabels(sb, tableName);
            } else if (StringUtils.isNotEmpty(serviceCode)) {
                appendServiceColumnLabels(sb, serviceCode);
            }
        }
        sb.append("\n");
        return sb.toString();
    }

    /**
     * 将用户在修改需求中引用的数据服务拼接为 Prompt 节。
     * 用户通过 `数据服务[编码]` 标记服务，并在需求正文中描述用途，AI 需据此增补页面代码。
     */
    private String buildDataServiceContext(List<Map<String, Object>> selectedList, String requirement) {
        Set<String> codes = collectMentionedDataServiceCodes(selectedList, requirement);
        if (codes.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("### 2.6 用户在修改需求中引用的关联数据服务\n");
        sb.append("用户已通过 `数据服务[编码]` 标记以下接口，并在「修改需求说明」中描述了各服务的用途。"
                + "请仔细阅读修改需求正文，理解每个数据服务要做什么（如静默执行、控制显隐、触发其他接口、展示数据等），"
                + "然后在页面代码中增补对应的 getLcData 调用与 UI 逻辑。\n");
        sb.append("标准调用方式：`import { getLcData } from '@/api/lc/dataService'`，"
                + "`const res = await getLcData('{code}', params)`，返回数据在 `res.data` 中。\n\n");

        for (String code : codes) {
            SysLcDataService service = sysLcDataServiceService.selectSysLcDataServiceByCode(code);
            if (service == null) {
                sb.append("#### 数据服务: `").append(code).append("`\n");
                sb.append("- **说明**: 用户在需求中引用了该编码，请按需求描述集成调用逻辑。\n\n");
                continue;
            }

            sb.append("#### 数据服务: ").append(service.getName()).append(" (`").append(code).append("`)\n");
            if (StringUtils.isNotEmpty(service.getRequirementDesc())) {
                sb.append("- **服务需求描述**: ").append(service.getRequirementDesc()).append("\n");
            }
            if (StringUtils.isNotEmpty(service.getCustomSql())) {
                sb.append("- **SQL**:\n```sql\n").append(service.getCustomSql()).append("\n```\n");
            }
            if (StringUtils.isNotEmpty(service.getReqParamsJson())) {
                sb.append("- **请求参数定义**: ").append(service.getReqParamsJson()).append("\n");
            }
            if (StringUtils.isNotEmpty(service.getResParamsJson())) {
                sb.append("- **响应字段定义**: ").append(service.getResParamsJson()).append("\n");
            }
            sb.append("- **标准调用示例**:\n```javascript\n");
            sb.append("import { getLcData } from '@/api/lc/dataService'\n\n");
            sb.append("const res = await getLcData('").append(code).append("', {\n");
            sb.append("  // 按请求参数定义传入\n");
            sb.append("})\n");
            sb.append("// 返回数据: res.data\n");
            sb.append("```\n");
            sb.append("- **实现要求**: 请根据修改需求说明中对该服务的描述，在页面代码中增补对应逻辑。\n");
            appendServiceColumnLabels(sb, code);
            sb.append("\n");
        }
        return sb.toString();
    }

    /**
     * 从提交列表与修改需求正文中收集 `数据服务[编码]` 引用。
     */
    private Set<String> collectMentionedDataServiceCodes(List<Map<String, Object>> selectedList, String requirement) {
        Set<String> codes = new LinkedHashSet<>();
        if (selectedList != null) {
            for (Map<String, Object> item : selectedList) {
                if (item == null || item.get("code") == null) {
                    continue;
                }
                String code = String.valueOf(item.get("code")).trim();
                if (StringUtils.isNotEmpty(code)) {
                    codes.add(code);
                }
            }
        }
        if (StringUtils.isNotEmpty(requirement)) {
            Pattern pattern = Pattern.compile("数据服务\\[([^\\]]+)\\]");
            Matcher matcher = pattern.matcher(requirement);
            while (matcher.find()) {
                String code = matcher.group(1).trim();
                if (StringUtils.isNotEmpty(code)) {
                    codes.add(code);
                }
            }
        }
        return codes;
    }

    /**
     * 查询指定数据服务（自定义SQL接口）的响应字段映射并追加到 Prompt。
     * 优先读 resParamsJson 中配置的字段；若未配置则降级执行 customSql LIMIT 0 从结果集元数据获取列名。
     */
    private void appendServiceColumnLabels(StringBuilder prompt, String serviceCode) {
        try {
            SysLcDataService service = sysLcDataServiceService.selectSysLcDataServiceByCode(serviceCode);
            if (service == null) {
                return;
            }
            // 优先：从 resParamsJson 配置读取字段描述
            if (StringUtils.isNotEmpty(service.getResParamsJson())) {
                com.alibaba.fastjson2.JSONArray array = com.alibaba.fastjson2.JSONArray
                        .parseArray(service.getResParamsJson());
                if (array != null && !array.isEmpty()) {
                    prompt.append("  - 数据服务字段中文名映射（`row.字段名` → 中文标签，请用中文标签作为 UI 显示文字，必须严格且只能使用这几个字段名，绝不能自造字段！）：\n");
                    for (int i = 0; i < array.size(); i++) {
                        com.alibaba.fastjson2.JSONObject obj = array.getJSONObject(i);
                        String name = obj.getString("name");
                        String desc = obj.getString("desc");
                        if (StringUtils.isEmpty(desc)) {
                            desc = obj.getString("label");
                        }
                        if (StringUtils.isEmpty(desc)) {
                            desc = name;
                        }
                        if (StringUtils.isNotEmpty(name)) {
                            prompt.append("    - `row.").append(name).append("` → **").append(desc).append("**\n");
                        }
                    }
                    return;
                }
            }
            // 降级：resParamsJson 未配置时，执行 customSql LIMIT 0 从结果集元数据获取列名
            if (StringUtils.isNotEmpty(service.getCustomSql())) {
                appendServiceSqlColumnLabels(prompt, service.getCustomSql());
            }
        } catch (Exception e) {
            log.warn("获取数据服务 {} 字段元数据失败: {}", serviceCode, e.getMessage());
        }
    }

    /**
     * 执行数据服务 SQL（包装为 LIMIT 0）从 ResultSetMetaData 获取实际列名作为兜底白名单
     */
    private void appendServiceSqlColumnLabels(StringBuilder prompt, String customSql) {
        try {
            String sql = customSql.trim().replaceAll(";$", "");
            String wrappedSql = "SELECT * FROM (" + sql + ") _meta_query_ LIMIT 0";
            jdbcTemplate.query(wrappedSql, rs -> {
                try {
                    java.sql.ResultSetMetaData meta = rs.getMetaData();
                    int count = meta.getColumnCount();
                    if (count > 0) {
                        prompt.append("  - 数据服务字段中文名映射（`row.字段名` → 中文标签，请用中文标签作为 UI 显示文字，必须严格且只能使用这几个字段名，绝不能自造字段！）：\n");
                        for (int i = 1; i <= count; i++) {
                            String colName = meta.getColumnLabel(i);
                            prompt.append("    - `row.").append(colName).append("` → **").append(colName)
                                    .append("**\n");
                        }
                    }
                } catch (Exception ex) {
                    log.warn("解析数据服务 SQL 列元数据失败: {}", ex.getMessage());
                }
            });
        } catch (Exception e) {
            log.warn("执行数据服务 SQL 获取列名失败: {}", e.getMessage());
        }
    }

    /**
     * 查询指定表的列元数据（字段名 → 中文名）并追加到 Prompt。
     * 优先从低代码模型元数据获取；若未注册模型则降级从 information_schema 查物理列。
     */
    private void appendColumnLabels(StringBuilder prompt, String tableName) {
        try {
            List<SysLcModelColumnSimpleVo> columns = sysLcModelService.selectBusinessColumnSimpleList(tableName);
            if (columns != null && !columns.isEmpty()) {
                String cols = columns.stream()
                        .filter(c -> StringUtils.isNotEmpty(c.getColumnName())
                                && StringUtils.isNotEmpty(c.getColumnComment()))
                        .map(c -> c.getColumnComment() + "[" + c.getColumnName() + "]")
                        .collect(Collectors.joining("、"));
                if (!cols.isEmpty()) {
                    prompt.append("  - 字段映射（必须严格且只能使用以下几个字段名，绝不能自造字段！）：").append(cols).append("\n");
                }
                return;
            }
            // 低代码模型未注册：禁止 AI 猜测字段，要求原样复用现有代码中的字段名
            prompt.append("  - ⚠️ 无法获取表 `").append(tableName)
                    .append("` 的字段元数据。【绝对禁止】猜测或新增任何字段名！"
                            + "必须严格原样保留当前页面源码中已有的所有 `row.xxx` 字段名，不得修改或替换！\n");
        } catch (Exception e) {
            log.warn("获取表 {} 字段元数据失败: {}", tableName, e.getMessage());
        }
    }

}
