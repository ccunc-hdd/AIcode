package com.huidiandian.ai.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import com.huidiandian.ai.domain.vo.PageOptimizeReqVo;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeComponentDocHelper;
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
import java.util.List;
import java.util.Map;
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
    private LowcodeComponentDocHelper componentDocHelper;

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

    /**
     * 页面优化流式对话接口
     */
    @PostMapping(value = "/optimize", produces = "text/event-stream")
    public SseEmitter optimizePage(@RequestBody PageOptimizeReqVo vo) {
        // 创建 10 分钟超时的 SseEmitter
        SseEmitter emitter = new SseEmitter(600000L);

        if (StringUtils.isEmpty(vo.getTemplateId())) {
            sseHelper.sendProgress(emitter, "error", "页面模板 ID 不能为空");
            sseHelper.completeEmitter(emitter);
            return emitter;
        }

        lowcodeAgentExecutor.execute(() -> {
            try {
                // 1. 获取页面源码与模板数据
                SysLcPageSource page = sysLcDynamicPageService.selectSourceById(Long.valueOf(vo.getTemplateId()));
                if (page == null) {
                    sseHelper.sendProgress(emitter, "error", "未找到页面模板（ID: " + vo.getTemplateId() + "）");
                    sseHelper.completeEmitter(emitter);
                    return;
                }

                sseHelper.sendProgress(emitter, "progress", "正在收集页面配置与组件规范文档...");

                // 2. 拼接每一个自定义组件的详细使用说明
                String componentDocs = componentDocHelper.getComponentDocs(vo.getCustomComponents());

                // 3. 获取并渲染 {target_node_detail_templates} 后的数据
                String detailTemplatesPlaceholder = "{target_node_detail_templates}";
                String renderedDetailTemplates = promptVarsUtil.replaceAll(
                        detailTemplatesPlaceholder,
                        vo.getPageCategory(),
                        vo.getModelId(),
                        vo.getTemplateId(),
                        null, null, null, null);

                // 4. 组装 AI Prompt
                StringBuilder userPrompt = new StringBuilder();
                userPrompt.append("请协助对下述低代码 Vue 3 页面进行代码优化和功能调整。\n\n");
                userPrompt.append("### 1. 修改需求说明\n").append(vo.getRequirement()).append("\n\n");
                userPrompt.append("### 2. 当前子系统可用的详情页路由列表 ({target_node_detail_templates})\n");
                userPrompt.append(renderedDetailTemplates).append("\n\n");

                // 将 LcList 插槽作用域变量上下文注入 Prompt
                buildLcListSlotContext(userPrompt, vo.getLcListSlotInfo());

                userPrompt.append("### 3. 组件规范与使用说明文档\n").append(componentDocs).append("\n\n");
                userPrompt.append("### 4. 待优化的当前页面源码\n");
                userPrompt.append("```vue\n").append(page.getVueSource()).append("\n```\n\n");
                userPrompt.append("请严格遵循上述低代码自定义组件规范说明，结合用户输入的修改需求进行代码优化设计。\n");
                userPrompt.append("请直接返回优化完成后的完整 VUE 代码，代码放置于 ```vue ... ``` 块中，不要提供任何额外的 markdown 文字说明。");

                String systemPrompt = "你是低代码 Vue 3 页面开发与重构优化专家。\n" +
                        "【黄金法则 - 绝对禁止猜测属性取值】\n" +
                        "1. 当你在代码中通过循环变量访问属性时（例如自定义插槽 `#card=\"{ row }\"`，或 `#operation=\"{ row }\"` 里的 `row.字段名`），你访问的字段英文名必须且只能选自下述「LcList 组件的循环体变量说明」为你提供的字段中文名映射白名单！\n"
                        +
                        "2. 绝对禁止为了符合中文意思而自己拼音或英文臆造属性（例如白名单里明明是 row.cgy_name，你绝对不能写 row.name 或 row.username，你必须强制使用 row.cgy_name）！任何不在白名单中的属性访问都是 BUG！\n"
                        +
                        "3. 你必须严格遵循组件的属性与参数规范，绝对禁止给低代码组件传入虚假的、文档中不存在的参数；\n" +
                        "4. 所有跳转详情页 link 等链接，优先参考系统可用的详情页路由列表；\n" +
                        "5. 待办必须使用 lc-todo-list，审批历史必须使用 lc-audit-record；\n" +
                        "6. 只输出完整的 VUE 代码，放置在 markdown 代码块中，不要附带任何普通文本解释。";

                sseHelper.sendProgress(emitter, "progress", "正在调用 AI 大模型进行页面优化重写，请稍等...");

                // 5. 调用 AI Client（使用 0.5 temperature 以获得非确定性输出）
                String result = agentLlmClient.generate("page-optimize", systemPrompt, userPrompt.toString(), 0, 0.5);

                if (StringUtils.isEmpty(result)) {
                    sseHelper.sendProgress(emitter, "error", "AI 优化未返回有效结果");
                } else {
                    // 发送优化后的完整代码到前端
                    sseHelper.sendProgress(emitter, "success", result);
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
     * 将前端提取的 LcList 插槽作用域变量信息拼接成 Prompt 节
     * 让 AI 明确知道页面中每个 LcList 组件的循环变量名与插槽结构，
     * 并附上对应表的字段中文名映射，避免 AI 用英文字段名当标签。
     */
    private void buildLcListSlotContext(StringBuilder prompt, List<Map<String, Object>> slotInfoList) {
        if (slotInfoList == null || slotInfoList.isEmpty()) {
            return;
        }
        prompt.append("### 2.5 页面中 LcList 组件的循环体变量说明\n");
        prompt.append("以下是当前页面中各 LcList 组件的标识与自定义插槽作用域变量，请在优化时严格使用对应变量名访问行数据，不要自行假设变量名：\n\n");
        for (Map<String, Object> item : slotInfoList) {
            String ref = item.get("ref") != null ? (String) item.get("ref") : "（未配置 ref）";
            String tableName = item.get("tableName") != null ? (String) item.get("tableName") : null;
            String serviceCode = item.get("serviceCode") != null ? (String) item.get("serviceCode") : null;
            prompt.append("- **LcList** ref=\"").append(ref).append("\"");
            if (tableName != null) {
                prompt.append("，数据表：`").append(tableName).append("`");
            }
            if (serviceCode != null) {
                prompt.append("，数据服务：`").append(serviceCode).append("`");
            }
            prompt.append("\n");

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> slots = (List<Map<String, Object>>) item.get("slots");
            if (slots != null && !slots.isEmpty()) {
                for (Map<String, Object> slot : slots) {
                    String slotName = (String) slot.get("slotName");
                    String vars = slot.get("vars") != null ? (String) slot.get("vars") : "row";
                    prompt.append("  - 插槽 `#").append(slotName).append("=\"{ ").append(vars).append(" }\"` → 循环变量为 `")
                            .append(vars).append("`，代表该列表单行/单卡数据对象\n");
                }
            } else {
                prompt.append("  - 未检测到自定义插槽（使用默认渲染）\n");
            }

            // 查询该表或该数据服务的字段中文名映射，喂给 AI 作为白名单
            if (StringUtils.isNotEmpty(tableName)) {
                appendColumnLabels(prompt, tableName);
            } else if (StringUtils.isNotEmpty(serviceCode)) {
                appendServiceColumnLabels(prompt, serviceCode);
            }
        }
        prompt.append("\n");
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
                            prompt.append("    - `row.").append(colName).append("` → **").append(colName).append("**\n");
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
                        .filter(c -> StringUtils.isNotEmpty(c.getColumnName()) && StringUtils.isNotEmpty(c.getColumnComment()))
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
