package com.huidiandian.ai.service.skill;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
import com.huidiandian.ai.adapter.AiGenerationResult;
import com.huidiandian.ai.adapter.DeepSeekAiAdapter;
import com.huidiandian.ai.adapter.DeepSeekGenerateOptions;
import com.huidiandian.ai.domain.vo.SkillRunReqVo;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeBuildServiceClient;
import com.huidiandian.ai.service.lowcode.helper.LowcodeModelTableRegistry;
import com.huidiandian.ai.service.lowcode.helper.LowcodeSqlHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueTextUtil;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.mapper.SysLcPageSourceMapper;
import com.huidiandian.lowcode.service.ISysLcDataServiceService;
import com.huidiandian.lowcode.service.ISysLcModelService;

/**
 * 技能点执行服务（独立实现，不复用 StaticToDynamicPipeline）。
 *
 * <p>按 {@code SKILL.md} 的静态转动态步骤逐步执行：<br>
 * S1 读取页面与元数据 → S2 分析静态数据点并设计数据服务 → S3 编写并校验 SQL →
 * S4 落库数据服务 → S5 前端源码改造（静态转动态）并 Vite 校验 → S6 保存页面。
 * 全程 SSE 实时汇报进度，支持手动结束。</p>
 *
 * @author huidiandian
 */
@Service
public class SkillRunService {

    private static final Logger log = LoggerFactory.getLogger(SkillRunService.class);

    /** 运行中页面集合（pageId 存在即表示该页面有任务在执行，用于并发保护） */
    private final Set<String> runningPages = ConcurrentHashMap.newKeySet();

    /** 取消标志（pageId -> cancelFlag），手动结束时置 true，管线各步骤检查后终止 */
    private final Map<String, AtomicBoolean> cancelFlags = new ConcurrentHashMap<>();

    @Autowired
    private DeepSeekAiAdapter deepSeekAiAdapter;

    @Autowired
    private LowcodeAgentSseHelper sseHelper;

    @Autowired
    private SysLcPageSourceMapper pageSourceMapper;

    @Autowired
    private ISysLcDataServiceService dataServiceService;

    @Autowired
    private LowcodeModelTableRegistry modelTableRegistry;

    @Autowired
    private LowcodeSqlHelper sqlHelper;

    @Autowired
    private LowcodeBuildServiceClient buildServiceClient;

    @Autowired
    private ISysLcModelService modelService;

    @Autowired
    private org.springframework.cache.CacheManager cacheManager;

    @Value("${huidiandian.agent.llm.max-retry:3}")
    private int maxLlmRetry;

    @Autowired
    @Qualifier("lowcodeAgentExecutor")
    private ThreadPoolTaskExecutor lowcodeAgentExecutor;

    @Value("${ai.deepseek.model:deepseek-v4-pro}")
    private String modelName;

    /**
     * 启动技能执行（SSE 流式）。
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
        // 同页面并发保护：页面已在执行则拒绝重复启动
        if (!runningPages.add(pageId)) {
            sseHelper.sendProgress(emitter, "error", "该页面已有进行中的技能执行任务，请先结束或等待完成");
            sseHelper.completeEmitter(emitter);
            return emitter;
        }
        // 取消标志独立于运行锁：初始为 false，仅由 cancel 接口置 true
        AtomicBoolean cancelFlag = new AtomicBoolean(false);
        cancelFlags.put(pageId, cancelFlag);
        try {
            lowcodeAgentExecutor.execute(() -> executePipeline(vo, emitter, cancelFlag));
        } catch (Exception ex) {
            runningPages.remove(pageId);
            cancelFlags.remove(pageId);
            sseHelper.sendProgress(emitter, "error", "系统线程池繁忙，请稍后重试: " + ex.getMessage());
            sseHelper.completeEmitter(emitter);
        }
        return emitter;
    }

    /**
     * 手动结束执行：置取消标志，管线各步骤会在下一次检查时终止。
     */
    public AjaxResult cancel(SkillRunReqVo vo) {
        if (vo == null || StringUtils.isEmpty(vo.getTemplateId())) {
            return AjaxResult.error("templateId 不能为空");
        }
        AtomicBoolean cancelFlag = cancelFlags.get(vo.getTemplateId());
        if (cancelFlag == null) {
            return AjaxResult.error("该页面没有进行中的技能执行任务");
        }
        cancelFlag.set(true);
        log.info("技能执行已请求结束: pageId={}", vo.getTemplateId());
        return AjaxResult.success("已请求结束执行，请稍候");
    }

    // ============================ 主流程 ============================

    private void executePipeline(SkillRunReqVo vo, SseEmitter emitter, AtomicBoolean cancelFlag) {
        String pageId = vo.getTemplateId();
        String vueSource = vo.getVueSource();
        SysLcPageSource page = null;
        try {
            sseHelper.sendProgress(emitter, "progress", "S1 读取页面信息与元数据...");
            page = pageSourceMapper.selectById(Long.valueOf(pageId));
            if (page == null) {
                throw new ServiceException("页面模板不存在: " + pageId);
            }
            if (StringUtils.isEmpty(vueSource)) {
                vueSource = page.getVueSource();
            }
            if (StringUtils.isEmpty(vueSource)) {
                throw new ServiceException("页面源码为空，请先在编辑器中保存页面");
            }

            // 元数据：模型表 + 字段（供 LLM 参照，严禁臆测表字段）
            String metadata = buildMetadataPrompt(page);
            sseHelper.sendProgress(emitter, "info", "S1 完成，已加载模型元数据（表/字段）。");

            checkCancelled(cancelFlag);

            // S2 分析静态数据点 + 设计数据服务清单
            sseHelper.sendProgress(emitter, "progress", "S2 分析页面静态数据点并设计数据服务...");
            List<JSONObject> serviceDesigns = analyzeAndDesign(page, vueSource, metadata);
            String mainTableForCode = page.getModelTableName();
            for (JSONObject design : serviceDesigns) {
                if (design != null) {
                    design.put("code", normalizeServiceCode(design.getString("code"), mainTableForCode));
                }
            }
            sseHelper.sendProgress(emitter, "info",
                    "S2 完成，识别到 " + serviceDesigns.size() + " 个数据服务候选。");
            checkCancelled(cancelFlag);

            // S3 生成 SQL 并校验
            sseHelper.sendProgress(emitter, "progress", "S3 生成数据服务 SQL 并校验...");
            List<SysLcDataService> services = generateAndValidateServices(
                    page, serviceDesigns, metadata, emitter, cancelFlag);
            if (services.isEmpty()) {
                sseHelper.sendProgress(emitter, "info", "S3 未生成有效数据服务（页面可能已全动态化）。");
            } else {
                sseHelper.sendProgress(emitter, "info", "S3 完成，通过校验 " + services.size() + " 个数据服务。");
            }
            checkCancelled(cancelFlag);

            // S4 落库数据服务
            sseHelper.sendProgress(emitter, "progress", "S4 落库数据服务（sys_lc_data_service）...");
            saveDataServices(page, services, emitter);
            sseHelper.sendProgress(emitter, "info", "S4 完成，数据服务已落库。");
            checkCancelled(cancelFlag);

            // S5 前端源码改造（静态转动态）+ Vite 校验
            sseHelper.sendProgress(emitter, "progress", "S5 前端源码静态转动态改造并校验...");
            String newVue = transformVueSource(page, vueSource, services, metadata, emitter, cancelFlag);
            if (StringUtils.isNotEmpty(newVue) && !newVue.equals(vueSource)) {
                page.setVueSource(newVue);
            }
            checkCancelled(cancelFlag);

            // S6 保存页面
            sseHelper.sendProgress(emitter, "progress", "S6 保存页面（CAS 版本控制）...");
            int affected = pageSourceMapper.casUpdateVueAndBinding(
                    page.getId(), page.getVueSource(),
                    StringUtils.isNotEmpty(page.getBindingJson()) ? page.getBindingJson() : "{}",
                    page.getVersion(), currentUsername());
            if (affected <= 0) {
                throw new ServiceException("页面版本冲突，请刷新页面后重试");
            }
            sseHelper.sendProgress(emitter, "info", "S6 完成，页面已保存（version="
                    + (page.getVersion() == null ? "?" : page.getVersion() + 1) + "）。");

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("services", services);
            payload.put("pageId", pageId);
            payload.put("vueSourceChanged", StringUtils.isNotEmpty(newVue) && !newVue.equals(vueSource));
            payload.put("artifacts", buildArtifacts(page, services, newVue, vueSource));
            sseHelper.sendEvent(emitter, "success", "技能执行完成：静态转动态成功", payload);
        } catch (ServiceException ex) {
            log.warn("技能执行失败 pageId={}: {}", pageId, ex.getMessage());
            sseHelper.sendProgress(emitter, "error", ex.getMessage());
        } catch (Exception ex) {
            log.error("技能执行异常 pageId={}", pageId, ex);
            sseHelper.sendProgress(emitter, "error", "技能执行异常: " + ex.getMessage());
        } finally {
            runningPages.remove(pageId);
            cancelFlags.remove(pageId);
            sseHelper.completeEmitter(emitter);
        }
    }

    private void checkCancelled(AtomicBoolean cancelFlag) {
        if (cancelFlag.get()) {
            throw new ServiceException("用户已手动结束执行");
        }
    }

    private String currentUsername() {
        try {
            return SecurityUtils.getUsername();
        } catch (Exception ex) {
            return "admin";
        }
    }

    // ============================ 元数据 ============================

    /**
     * 构建供 LLM 参照的元数据提示词（模型表 + 物理列 + 列说明/组件/列表标记/关联/选项）。
     *
     * <p>按 SKILL.md「一切以元数据表为准」要求：表名来自 {@code sys_lc_model_table}，
     * 字段说明来自 {@code sys_lc_model_column}（含 column_comment / component_type /
     * is_list / is_query / relate / option_type / is_tree），严禁 LLM 臆测表字段。</p>
     */
    private String buildMetadataPrompt(SysLcPageSource page) {
        StringBuilder sb = new StringBuilder();
        List<SysLcModelTable> tables = modelTableRegistry.loadRegisteredModelTables(page, null);
        if (tables == null || tables.isEmpty()) {
            return "（未加载到模型表元数据）";
        }
        for (SysLcModelTable table : tables) {
            if (table == null || StringUtils.isEmpty(table.getTableName())) {
                continue;
            }
            sb.append("表 ").append(table.getTableName());
            if (StringUtils.isNotEmpty(table.getTableComment())) {
                sb.append("（").append(table.getTableComment()).append("）");
            }
            sb.append("\n");
            List<SysLcModelColumn> columns = loadColumnsOfTable(table);
            if (columns != null && !columns.isEmpty()) {
                sb.append(formatColumns(columns));
            } else {
                java.util.Set<String> columnNames = modelTableRegistry.loadTableColumnsByName(table.getTableName());
                if (columnNames != null && !columnNames.isEmpty()) {
                    sb.append("  列: ").append(String.join(", ", columnNames)).append("\n");
                }
            }
            sb.append("\n");
        }
        return sb.toString();
    }

    /**
     * 加载指定模型表的字段元数据（按 sort_order 排序）。
     */
    private List<SysLcModelColumn> loadColumnsOfTable(SysLcModelTable table) {
        if (table == null || table.getId() == null || modelService == null) {
            return java.util.List.of();
        }
        List<SysLcModelColumn> columns = modelService.selectModelColumnList(table.getId());
        if (columns == null || columns.isEmpty()) {
            return java.util.List.of();
        }
        columns.sort(java.util.Comparator.comparing(
                c -> c.getSortOrder() == null ? Integer.MAX_VALUE : c.getSortOrder()));
        return columns;
    }

    /**
     * 将字段元数据格式化为对 LLM 友好的清单行（每行一列，附带中文说明与关键标记）。
     */
    private String formatColumns(List<SysLcModelColumn> columns) {
        StringBuilder sb = new StringBuilder();
        for (SysLcModelColumn column : columns) {
            if (column == null || StringUtils.isEmpty(column.getColumnName())) {
                continue;
            }
            sb.append("  - ").append(column.getColumnName());
            if (StringUtils.isNotEmpty(column.getColumnComment())) {
                sb.append(" ").append(column.getColumnComment());
            }
            if (StringUtils.isNotEmpty(column.getColumnType())) {
                sb.append(" [").append(column.getColumnType()).append("]");
            }
            java.util.List<String> marks = new ArrayList<>();
            if (Integer.valueOf(1).equals(column.getIsList())) {
                marks.add("列表");
            }
            if (Integer.valueOf(1).equals(column.getIsQuery())) {
                marks.add("查询");
            }
            if (StringUtils.isNotEmpty(column.getComponentType())) {
                marks.add("组件=" + column.getComponentType());
            }
            if (StringUtils.isNotEmpty(column.getRelate())) {
                marks.add("关联=" + column.getRelate());
            }
            if (StringUtils.isNotEmpty(column.getOptionType())) {
                marks.add("选项=" + column.getOptionType());
            }
            if (Integer.valueOf(1).equals(column.getIsTree())) {
                marks.add("树");
            }
            if (!marks.isEmpty()) {
                sb.append(" (").append(String.join(", ", marks)).append(")");
            }
            sb.append("\n");
        }
        return sb.toString();
    }

    // ============================ S2 分析与设计 ============================

    /**
     * 构建「字段名映射」提示：扫描 Vue 源码中的 Mock/语义字段名（formData./form./queryParams./
     * row. 属性、resetForm 赋值、el-table-column prop），与 sys_lc_model_column 物理列比对，
     * 输出「现有字段 → 真实物理列」映射表与物理列白名单，供 S5 改造时替换字段名。
     *
     * <p>对应 SKILL.md「一切以元数据表为准」：真实字段名只能来自 sys_lc_model_column，
     * 静态页面脚本里的 orderName/orderType 等 Mock 名必须替换为物理列名（order_name/order_type）。</p>
     */
    private String buildFieldMappingHint(SysLcPageSource page, String vueSource, String metadata) {
        StringBuilder sb = new StringBuilder();
        sb.append("【物理字段白名单（sys_lc_model_column 真实列名，页面字段只能从这里选取）】\n");
        sb.append(metadata).append("\n");
        if (StringUtils.isEmpty(vueSource)) {
            return sb.toString();
        }
        Set<String> physicalColumns = collectPhysicalColumns(page);
        if (physicalColumns.isEmpty()) {
            return sb.toString();
        }
        // 扫描源码中出现的字段名（Mock/语义名 + 可能已是物理列名）
        LinkedHashSet<String> pageFields = scanPageFieldNames(vueSource);
        if (pageFields.isEmpty()) {
            return sb.toString();
        }
        // 构建 现有名 → 物理列 映射：先试小驼峰/下划线互转，再按列说明关键词语义匹配
        Map<String, String> mapping = buildFieldNameMapping(pageFields, physicalColumns, page);
        List<String> lines = new ArrayList<>();
        for (String field : pageFields) {
            String physical = mapping.get(field);
            if (physical == null || physical.equals(field)) {
                continue;
            }
            lines.add(field + " → " + physical);
        }
        if (!lines.isEmpty()) {
            sb.append("【字段名映射（页面现有字段 → 真实物理列，S5 必须按此替换，resetForm 等初始化同理）】\n");
            sb.append(String.join("\n", lines)).append("\n");
        }
        // 统计卡片静态数字位置提示（SKILL.md 第六阶段：剩余静态内容区域动态化）
        String statCardHint = scanStatCards(vueSource);
        if (StringUtils.isNotEmpty(statCardHint)) {
            sb.append("【统计卡片静态数字（必须动态化，kind=stats 服务返回后替换）】\n")
                    .append(statCardHint).append("\n");
        }
        return sb.toString();
    }

    /**
     * 扫描统计卡片区域（写死的数字指标），返回标题 → 数字 的位置清单，供 S5 替换。
     * 匹配形如 {@code <div class="stat-title">待办工单</div><div class="stat-num">128</div>}
     * 或任意卡片内标题+数字的写死数字。
     */
    private String scanStatCards(String vueSource) {
        if (StringUtils.isEmpty(vueSource)) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        // 标准形态：stat-title + stat-num 相邻
        Pattern statPair = Pattern.compile(
                "class=\"stat-title\"[^>]*>([^<]*)</[^>]*>\\s*<div[^>]*class=\"stat-num\"[^>]*>([^<]*)</");
        Matcher matcher = statPair.matcher(vueSource);
        int count = 0;
        while (matcher.find() && count < 20) {
            String title = matcher.group(1).trim();
            String num = matcher.group(2).trim();
            sb.append("  - 统计卡片「").append(title).append("」当前硬编码数字: ").append(num).append("\n");
            count++;
        }
        // 兜底：任意 .stat-num 内 3 位以上纯数字（未命中成对时）
        if (count == 0) {
            Matcher bareNum = Pattern.compile("class=\"stat-num\"[^>]*>\\s*(\\d{2,})\\s*</").matcher(vueSource);
            while (bareNum.find() && count < 20) {
                sb.append("  - 统计卡片硬编码数字: ").append(bareNum.group(1)).append("\n");
                count++;
            }
        }
        return sb.toString();
    }

    /**
     * 收集页面主表 + 分类下全部模型的物理列名。
     */
    private Set<String> collectPhysicalColumns(SysLcPageSource page) {
        Set<String> columns = new LinkedHashSet<>();
        List<SysLcModelTable> tables = modelTableRegistry.loadRegisteredModelTables(page, null);
        if (tables == null) {
            return columns;
        }
        for (SysLcModelTable table : tables) {
            if (table == null || table.getId() == null) {
                continue;
            }
            List<SysLcModelColumn> cols = modelService.selectModelColumnList(table.getId());
            if (cols == null) {
                continue;
            }
            for (SysLcModelColumn col : cols) {
                if (col != null && StringUtils.isNotEmpty(col.getColumnName())) {
                    columns.add(col.getColumnName());
                }
            }
        }
        if (columns.isEmpty() && StringUtils.isNotEmpty(page.getModelTableName())) {
            columns.addAll(modelTableRegistry.loadTableColumnsByName(page.getModelTableName()));
        }
        return columns;
    }

    private static final Pattern VUE_FIELD_MODEL_REF = Pattern.compile(
            "\\b(formData|form|queryParams|advancedParams|row)\\.([a-zA-Z_][a-zA-Z0-9_]*)");
    private static final Pattern VUE_EL_TABLE_PROP = Pattern.compile("<el-table-column[^>]+prop=\"([^\"]+)\"");
    private static final Pattern VUE_OBJECT_ASSIGN_KEY = Pattern.compile(
            "(?:resetForm|Object\\.assign\\()\\s*[\\s\\S]{0,400}?\\b(?:formData|form)\\s*\\.\\s*([a-zA-Z_][a-zA-Z0-9_]*)\\s*=");
    private static final Pattern VUE_JS_IDENTIFIER_FIELD = Pattern.compile(
            "\\b(?:formData|form)\\.([a-zA-Z_][a-zA-Z0-9_]*)\\s*=\\s*['\"]?[^;\\n]*?;");

    /**
     * 扫描 Vue 源码中所有绑定字段名（去重）。
     */
    private LinkedHashSet<String> scanPageFieldNames(String vueSource) {
        LinkedHashSet<String> fields = new LinkedHashSet<>();
        Matcher modelRef = VUE_FIELD_MODEL_REF.matcher(vueSource);
        while (modelRef.find()) {
            String field = modelRef.group(2);
            if (isSystemOrUiField(field)) {
                continue;
            }
            fields.add(field);
        }
        Matcher tableProp = VUE_EL_TABLE_PROP.matcher(vueSource);
        while (tableProp.find()) {
            String prop = tableProp.group(1);
            if (!"id".equals(prop) && !prop.endsWith("_action")) {
                fields.add(prop);
            }
        }
        Matcher assignKey = VUE_OBJECT_ASSIGN_KEY.matcher(vueSource);
        while (assignKey.find()) {
            fields.add(assignKey.group(1));
        }
        Matcher jsAssign = VUE_JS_IDENTIFIER_FIELD.matcher(vueSource);
        while (jsAssign.find()) {
            fields.add(jsAssign.group(1));
        }
        return fields;
    }

    private boolean isSystemOrUiField(String field) {
        return "id".equals(field)
                || "createBy".equals(field) || "createTime".equals(field)
                || "updateBy".equals(field) || "updateTime".equals(field)
                || "delFlag".equals(field) || "remark".equals(field)
                || "pageNum".equals(field) || "pageSize".equals(field)
                || "total".equals(field) || "rows".equals(field)
                || "attachment".equals(field);
    }

    /**
     * 构建字段名 → 物理列映射：
     * 1) 已有名在物理列中（完全相同/小驼峰/下划线互转）→ 映射到该物理列；
     * 2) 语义匹配：按列说明（column_comment）关键词与字段名拼音/英文部分匹配。
     */
    private Map<String, String> buildFieldNameMapping(Set<String> pageFields, Set<String> physicalColumns,
            SysLcPageSource page) {
        Map<String, String> mapping = new LinkedHashMap<>();
        for (String field : pageFields) {
            if (physicalColumns.contains(field)) {
                mapping.put(field, field);
                continue;
            }
            String camel = LowcodeVueTextUtil.toCamelCase(field);
            String snake = LowcodeVueTextUtil.toSnakeCase(field);
            if (physicalColumns.contains(camel)) {
                mapping.put(field, camel);
                continue;
            }
            if (physicalColumns.contains(snake)) {
                mapping.put(field, snake);
                continue;
            }
            // 语义匹配：遍历物理列，取列说明关键词最匹配者
            String semantic = matchByColumnComment(page, field);
            if (semantic != null) {
                mapping.put(field, semantic);
            }
        }
        return mapping;
    }

    /**
     * 按字段中文说明语义匹配：字段名（拼音/英文）出现在某物理列说明中，或列名包含字段名核心片段。
     */
    private String matchByColumnComment(SysLcPageSource page, String field) {
        List<SysLcModelTable> tables = modelTableRegistry.loadRegisteredModelTables(page, null);
        if (tables == null) {
            return null;
        }
        String fieldLower = field.toLowerCase();
        String core = fieldLower.replaceAll("_", "");
        for (SysLcModelTable table : tables) {
            if (table == null || table.getId() == null) {
                continue;
            }
            List<SysLcModelColumn> cols = modelService.selectModelColumnList(table.getId());
            if (cols == null) {
                continue;
            }
            for (SysLcModelColumn col : cols) {
                if (col == null || StringUtils.isEmpty(col.getColumnName())) {
                    continue;
                }
                String colName = col.getColumnName().toLowerCase();
                String colComment = col.getColumnComment() == null ? "" : col.getColumnComment();
                String colCore = colName.replaceAll("_", "");
                if (colCore.equals(core)) {
                    return col.getColumnName();
                }
                if (StringUtils.isNotEmpty(colComment)) {
                    String commentLower = colComment.toLowerCase();
                    if (commentLower.contains(fieldLower) || fieldLower.contains(commentLower)
                            || commentLower.contains(core)) {
                        return col.getColumnName();
                    }
                }
            }
        }
        return null;
    }

    private List<JSONObject> analyzeAndDesign(SysLcPageSource page, String vueSource, String metadata) {
        String systemPrompt = "你是慧点点低代码平台的「静态转动态」分析器。"
                + "分析给定 Vue 页面源码，识别其中的硬编码数据、Mock 数据、静态数组等静态数据点，"
                + "判断需要设计哪些查询类数据服务接口。严格遵守以下规则：\n"
                + "1. 只能引用给定元数据中存在的物理表和物理列，严禁臆造表名/字段；\n"
                + "2. 逐段通读源码，先标注所有静态数据点，再为每个需要动态化的数据点设计查询类数据服务。"
                + "静态数据点包括：\n"
                + "   a) 硬编码数组、Mock 列表、写死的表格数据源、写死的下拉选项；\n"
                + "   b) 顶部统计卡片区域（硬编码数字指标，如 <div class=\"stat-num\">128</div>，"
                + "       标题如 待办工单/本月已办结/逾期单据/关联供应商总数）；\n"
                + "   c) 其余剩余静态内容区域（写死的文字、数字、百分比、图表数据等）；\n"
                + "3. 只设计查询类数据服务（列表/详情/选项/统计/关联查询）。输出 JSON 数组，每个元素字段："
                + "name（中文接口名）、code（服务编码）、"
                + "purpose（一句话用途，说明替换页面上哪个静态数据点）、kind（限 list/query/relate/stats）；\n"
                + "   - 统计卡片/数字指标用 kind=stats，一个 stats 服务用一次查询返回全部指标（如 SELECT COUNT 各指标列）；\n"
                + "4. 服务编码按低代码平台命名规范生成：全小写蛇形，优先复用页面主表名做前缀，"
                + "格式为「业务模块编码_功能语义_动作后缀」：\n"
                + "   - 列表查询用 {主表}_list（如 kcxx_list_report）\n"
                + "   - 关联/选项查询用 {主表}_relate_query（如 bxjgndgzjhbsgzt_zycgjh_relate_query）\n"
                + "   - 存在性校验用 {主表}_relate_exist\n"
                + "   - 工作台主信息用 {主表}_workbench_info\n"
                + "   - 统计用 {主表}_stats_xxx（如 kcxx_stats_overview）\n"
                + "   禁止使用 api_ 前缀、禁止使用 camelCase、禁止臆造无前缀的短码；\n"
                + "5. 页面已有的保存/新增/编辑/删除等写操作不要设计数据服务：这些操作统一走通用 CRUD 接口"
                + "（POST/PUT/DELETE /lowCode/data/{表名}），由前端直接调用，无需后端数据服务；\n"
                + "6. 页面已是动态数据源的点不要重复设计；\n"
                + "7. 只输出 JSON 数组，禁止输出其它文字。";

        String userPrompt = "页面编码: " + page.getPageCode() + "\n"
                + "页面名称: " + page.getPageName() + "\n"
                + "页面主表: " + (page.getModelTableName() != null ? page.getModelTableName() : "-") + "\n\n"
                + "可用元数据（物理表及物理列白名单）:\n" + metadata + "\n\n"
                + "Vue 页面源码:\n" + truncate(vueSource, 60000);

        String result = generate(systemPrompt, userPrompt, "skill-s2-design", 0);
        return parseServiceDesigns(result);
    }

    private List<JSONObject> parseServiceDesigns(String text) {
        List<JSONObject> designs = new ArrayList<>();
        if (StringUtils.isEmpty(text)) {
            return designs;
        }
        String cleaned = text.trim();
        int start = cleaned.indexOf('[');
        int end = cleaned.lastIndexOf(']');
        if (start >= 0 && end > start) {
            cleaned = cleaned.substring(start, end + 1);
        }
        try {
            JSONArray arr = JSON.parseArray(cleaned);
            if (arr != null) {
                for (int i = 0; i < arr.size(); i++) {
                    JSONObject obj = arr.getJSONObject(i);
                    if (obj != null && StringUtils.isNotEmpty(obj.getString("code"))) {
                        designs.add(obj);
                    }
                }
            }
        } catch (Exception e) {
            log.warn("数据服务设计 JSON 解析失败，尝试宽松提取: {}", e.getMessage());
        }
        return designs;
    }

    /**
     * 按 SKILL.md 第六章命名规范兜底规范化服务编码：去 api_ 前缀、转全小写蛇形、
     * 清理非法字符。SKILL.md 允许「页面编码」或「模型表名」做前缀（如
     * bxjgndgzjhbsgzt_zycgjh_relate_query / kcxx_list_report），因此仅在编码为
     * 单段短码（如 list）时补页面主表前缀，避免破坏 LLM 已生成的规范编码。
     */
    private String normalizeServiceCode(String code, String mainTable) {
        if (StringUtils.isEmpty(code)) {
            return code;
        }
        String normalized = code.trim().toLowerCase()
                .replaceAll("(?i)^api_", "")
                .replaceAll("[^a-z0-9_]+", "_")
                .replaceAll("_+", "_")
                .replaceAll("^_+|_+$", "");
        if (StringUtils.isEmpty(normalized)) {
            return code;
        }
        boolean shortBareCode = !normalized.contains("_") && normalized.length() < 8;
        if (shortBareCode && StringUtils.isNotEmpty(mainTable)) {
            String tablePrefix = mainTable.toLowerCase();
            if (!normalized.equals(tablePrefix)) {
                return tablePrefix + "_" + normalized;
            }
        }
        return normalized;
    }

    // ============================ S3 生成与校验 SQL ============================

    private List<SysLcDataService> generateAndValidateServices(SysLcPageSource page,
            List<JSONObject> serviceDesigns, String metadata, SseEmitter emitter,
            AtomicBoolean cancelFlag) {
        List<SysLcDataService> services = new ArrayList<>();
        if (serviceDesigns == null || serviceDesigns.isEmpty()) {
            return services;
        }
        int idx = 0;
        for (JSONObject design : serviceDesigns) {
            checkCancelled(cancelFlag);
            idx++;
            String code = design.getString("code");
            String name = design.getString("name");
            String purpose = design.getString("purpose");
            String kind = design.getString("kind");
            sseHelper.sendProgress(emitter, "info",
                    "S3 生成 " + idx + "/" + serviceDesigns.size() + ": " + code + "（" + name + "）");

            String sql = generateSqlForDesign(page, code, name, purpose, kind, metadata);
            if (StringUtils.isEmpty(sql)) {
                sseHelper.sendProgress(emitter, "warning", "  未生成 SQL，跳过: " + code);
                continue;
            }
            // 校验失败时回传错误信息让 LLM 自动修复重试（对应 SKILL.md 第七步：有 bug 修复重测）
            String validateResult = sqlHelper.validateSql(sql, page);
            for (int attempt = 1; !LowcodeAgentConstants.SQL_VALIDATE_SUCCESS.equals(validateResult)
                    && attempt <= maxLlmRetry; attempt++) {
                sseHelper.sendProgress(emitter, "info",
                        "  SQL 校验失败（第 " + attempt + "/" + maxLlmRetry + " 次修复）: "
                                + truncate(validateResult, 500));
                sql = repairSqlForDesign(page, code, name, purpose, kind, metadata, sql, validateResult);
                if (StringUtils.isEmpty(sql)) {
                    break;
                }
                validateResult = sqlHelper.validateSql(sql, page);
            }
            if (!LowcodeAgentConstants.SQL_VALIDATE_SUCCESS.equals(validateResult)) {
                sseHelper.sendProgress(emitter, "warning",
                        "  SQL 校验失败，跳过该服务（不落库）: " + truncate(validateResult, 500));
                continue;
            }
            SysLcDataService service = new SysLcDataService();
            service.setCode(code);
            service.setName(StringUtils.isNotEmpty(name) ? name : code);
            service.setType("2");
            service.setCustomSql(sql);
            service.setPageId(page.getId());
            service.setModelId(page.getModelId());
            service.setRemark(purpose);
            service.setRequirementDesc(purpose);
            service.setReqParamsJson(buildReqParamsJson(sql));
            service.setResParamsJson("[]");
            services.add(service);
        }
        return services;
    }

    private String generateSqlForDesign(SysLcPageSource page, String code, String name,
            String purpose, String kind, String metadata) {
        String systemPrompt = "你是慧点点低代码平台的数据服务 SQL 生成器。"
                + "根据数据服务设计信息，生成一条可直接执行的 MySQL 查询 SQL。严格遵守：\n"
                + "1. 只引用给定元数据中存在的物理表和物理列；\n"
                + "2. 只允许 SELECT 查询（禁止 INSERT/UPDATE/DELETE 等写语句）；入参使用 :参数名 命名参数"
                + "（禁止 #{} 与 ${} 拼接）；判空用 IFNULL(:param,'')=''；\n"
                + "3. 不写自带 LIMIT/OFFSET（引擎自动追加分页）；ORDER BY 只用确定存在的物理列；\n"
                + "4. 业务表查询加 del_flag='0'；需要显示字典名称时 LEFT JOIN sys_category_tree 并 AS 别名+Name；\n"
                + "5. 【统计卡片/数字指标（kind=stats）规范】：用一次查询返回全部指标，"
                + "每个指标写一个 COUNT/SUM 标量子查询并 AS 明确别名（如 "
                + "SELECT (SELECT COUNT(1) FROM 主表 t WHERE t.del_flag='0' AND 条件) AS todoCount, "
                + "(SELECT COUNT(1) FROM 主表 t WHERE t.del_flag='0' AND 办结条件) AS doneCount），"
                + "别名与统计卡片标题语义一一对应（待办/已办结/逾期/关联数等）；"
                + "统计卡片的写死数字（如 128/965/13/342）必须动态化；\n"
                + "6. 别名/表名规范：表/子查询别名最后一个字符禁止为 t（如 latest/result/list/report/main_t 会触发引擎正则误匹配导致入参失效）；"
                + "物理表名最后字符为 t 的（如 lc_report/lc_chart）禁止裸用 表名.列，必须 FROM 表名 xx 后以 xx. 引用，且别名最后字符也非 t；"
                + "推荐别名 agg_row/sub_q/tbl/main_tbl/u/cat；主表默认别名固定用 t 除外；\n"
                + "7. 只输出单条 SELECT 语句，禁止 markdown、禁止解释文字。";

        String userPrompt = "服务编码: " + code + "\n"
                + "服务名称: " + name + "\n"
                + "用途: " + purpose + "\n"
                + "类型: " + (kind != null ? kind : "list") + "\n"
                + "页面主表: " + (page.getModelTableName() != null ? page.getModelTableName() : "-") + "\n\n"
                + "可用元数据（物理表及物理列白名单）:\n" + metadata;

        return generate(systemPrompt, userPrompt, "skill-s3-sql-" + code, 0);
    }

    /**
     * SQL 校验失败后的自动修复：将校验错误回传 LLM 修正（对应 SKILL.md 第十三章避坑指南）。
     */
    private String repairSqlForDesign(SysLcPageSource page, String code, String name,
            String purpose, String kind, String metadata, String brokenSql, String validateError) {
        String systemPrompt = "你是慧点点低代码平台的数据服务 SQL 修复专家。"
                + "给定有问题的 SELECT 查询 SQL 和校验错误信息，修复后输出修正后的单条 SELECT 语句。严格遵守：\n"
                + "1. 只引用给定元数据中存在的物理表和物理列，禁止臆造表名/字段；\n"
                + "2. 入参使用 :参数名 命名参数（禁止 #{} 与 ${} 拼接）；判空用 IFNULL(:param,'')=''；\n"
                + "3. 不写自带 LIMIT/OFFSET；ORDER BY 只用确定存在的物理列；业务表查询加 del_flag='0'；\n"
                + "4. 需要显示字典名称时 LEFT JOIN sys_category_tree 并 AS 别名+Name；\n"
                + "5. 别名/表名规范：表/子查询别名最后一个字符禁止为 t（如 latest/result/list/report/main_t 会触发引擎正则误匹配导致入参失效）；"
                + "物理表名最后字符为 t 的（如 lc_report/lc_chart）禁止裸用 表名.列，必须 FROM 表名 xx 后以 xx. 引用，且别名最后字符也非 t；"
                + "推荐别名 agg_row/sub_q/tbl/main_tbl/u/cat；主表默认别名固定用 t 除外；\n"
                + "6. 只输出修正后的单条 SELECT 语句，禁止 markdown、禁止解释文字。";

        String userPrompt = "服务编码: " + code + "\n"
                + "服务名称: " + name + "\n"
                + "用途: " + purpose + "\n"
                + "类型: " + (kind != null ? kind : "list") + "\n"
                + "页面主表: " + (page.getModelTableName() != null ? page.getModelTableName() : "-") + "\n\n"
                + "可用元数据（物理表及物理列白名单）:\n" + metadata + "\n\n"
                + "校验错误信息:\n" + truncate(validateError, 3000) + "\n\n"
                + "当前（有错）SQL:\n" + brokenSql;

        return generate(systemPrompt, userPrompt, "skill-s3-sql-repair-" + code, 1);
    }

    private String buildReqParamsJson(String sql) {
        if (StringUtils.isEmpty(sql)) {
            return "[]";
        }
        java.util.Set<String> params = sqlHelper.extractSqlParams(sql);
        if (params == null || params.isEmpty()) {
            return "[]";
        }
        // 按 SKILL.md 第八章规范生成：name / type / required / description。
        // 与主表主键/关联相关参数（id / *_id / *_Id / relate_*）默认 Long，其余 String；
        // 若该参数在 WHERE 中作可选过滤条件（IFNULL(:param,'')='' 或 :param IS NULL）则非必填。
        JSONArray arr = new JSONArray();
        for (String p : params) {
            JSONObject obj = new JSONObject();
            obj.put("name", p);
            String lower = p.toLowerCase();
            boolean isIdLike = "id".equals(lower) || lower.endsWith("_id")
                    || lower.startsWith("relate");
            if (isIdLike) {
                obj.put("type", "Long");
                obj.put("required", !isOptionalWhereParam(sql, p));
            } else {
                obj.put("type", "String");
                obj.put("required", false);
            }
            obj.put("description", p);
            arr.add(obj);
        }
        return arr.toJSONString();
    }

    /**
     * 判断参数是否用于可选过滤条件（SQL 中存在 IFNULL(:param,'')='' 或 :param IS NULL 包裹）。
     * 存在则视为可选（required=false），否则按主键/关联默认必填。
     */
    private boolean isOptionalWhereParam(String sql, String param) {
        if (StringUtils.isEmpty(sql)) {
            return true;
        }
        String lowerSql = sql.toLowerCase();
        return lowerSql.contains("ifnull(:" + param.toLowerCase() + ",'') = ''")
                || lowerSql.contains(":" + param.toLowerCase() + " is null")
                || lowerSql.contains("( :" + param.toLowerCase() + " is null");
    }

    // ============================ S4 落库 ============================

    private void saveDataServices(SysLcPageSource page, List<SysLcDataService> services, SseEmitter emitter) {
        if (services == null || services.isEmpty()) {
            return;
        }
        for (SysLcDataService service : services) {
            if (service == null || StringUtils.isEmpty(service.getCode())) {
                continue;
            }
            try {
                SysLcDataService exist = dataServiceService.selectSysLcDataServiceByCode(service.getCode());
                if (exist != null) {
                    service.setId(exist.getId());
                    dataServiceService.updateSysLcDataService(service);
                    sseHelper.sendEvent(emitter, "dataServiceSaved", "已更新数据服务: " + service.getCode(),
                            Map.of("code", service.getCode(), "id", exist.getId()));
                } else {
                    service.setId(IdUtils.getSnowflakeId());
                    service.setStatus("0");
                    service.setCreateBy(currentUsername());
                    dataServiceService.insertSysLcDataService(service);
                    sseHelper.sendEvent(emitter, "dataServiceSaved", "已新增数据服务: " + service.getCode(),
                            Map.of("code", service.getCode(), "id", service.getId()));
                }
                // 兜底清除 Spring Cache：update/insert 已带 @CacheEvict，此处防御 SQL 直改/缓存残留
                evictDataServiceCache(service.getCode());
            } catch (Exception ex) {
                log.warn("数据服务落库失败 code={}: {}", service.getCode(), ex.getMessage());
                sseHelper.sendProgress(emitter, "warning",
                        "数据服务落库失败，跳过: " + service.getCode() + "（" + ex.getMessage() + "）");
            }
        }
    }

    /**
     * 清除指定服务编码的 Spring Cache 缓存（lcDataServiceCode），
     * 对应 SKILL.md 10.2：直接落库/UPDATE 不会自动清缓存，引擎会执行缓存的旧 SQL。
     * MultiAppRedisCacheManager 按当前数据源 appKey 自动隔离命名空间，此处无需手工拼 appKey。
     */
    private void evictDataServiceCache(String code) {
        if (StringUtils.isEmpty(code) || cacheManager == null) {
            return;
        }
        try {
            org.springframework.cache.Cache cache = cacheManager.getCache("lcDataServiceCode");
            if (cache != null) {
                cache.evict(code);
                log.info("已清除数据服务缓存 code={}", code);
            }
        } catch (Exception ex) {
            log.warn("清除数据服务缓存失败 code={}: {}", code, ex.getMessage());
        }
    }

    /**
     * 组装 SKILL.md 第十二章产出物：数据服务接口清单（含 SQL / req_params_json）、
     * 落库脚本（INSERT + UPDATE 幂等写法）、改造说明要点。随 success 事件下发，供前端展示。
     */
    private Map<String, Object> buildArtifacts(SysLcPageSource page, List<SysLcDataService> services,
            String newVue, String vueSource) {
        Map<String, Object> artifacts = new LinkedHashMap<>();
        List<Map<String, Object>> serviceList = new ArrayList<>();
        for (SysLcDataService s : services) {
            if (s == null || StringUtils.isEmpty(s.getCode())) {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("code", s.getCode());
            item.put("name", s.getName());
            item.put("type", s.getType());
            item.put("customSql", s.getCustomSql());
            item.put("reqParamsJson", s.getReqParamsJson());
            item.put("purpose", s.getRemark());
            serviceList.add(item);
        }
        artifacts.put("services", serviceList);
        artifacts.put("cacheHint",
                "数据服务缓存已清除；若调用仍返回旧结果，请手工执行：redis-cli del \"{appKey}:{appKey}:lcDataServiceCode::<code>\"");
        artifacts.put("vueSourceChanged", StringUtils.isNotEmpty(newVue) && !newVue.equals(vueSource));
        artifacts.put("sqlScript", buildSqlScript(page, services));
        return artifacts;
    }

    /**
     * 生成可落地的数据服务落库 SQL 脚本（幂等 INSERT + UPDATE 兼容，对应 SKILL.md 十一.5）。
     * 页面 ID 以占位符标注，需按实际值替换。
     */
    private String buildSqlScript(SysLcPageSource page, List<SysLcDataService> services) {
        if (services == null || services.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("-- 数据服务落库脚本（SKILL.md 十一.5）\n");
        sb.append("-- 关联页面: ").append(page != null ? page.getPageName() : "-")
                .append(" (").append(page != null ? page.getPageCode() : "-").append(")\n");
        sb.append("-- 注意: 使用 SELECT UUID_SHORT() 生成唯一雪花ID；page_id 请替换为实际页面ID\n");
        sb.append("-- 执行完成后必须清除 Redis 数据服务缓存，否则引擎执行的是缓存的旧 SQL\n\n");
        for (SysLcDataService s : services) {
            if (s == null || StringUtils.isEmpty(s.getCode())) {
                continue;
            }
            String sql = s.getCustomSql() == null ? "" : s.getCustomSql().replace("'", "''");
            String reqParams = s.getReqParamsJson() == null ? "[]" : s.getReqParamsJson().replace("'", "''");
            String name = s.getName() == null ? s.getCode() : s.getName().replace("'", "''");
            String remark = s.getRemark() == null ? "" : s.getRemark().replace("'", "''");
            sb.append("-- 数据服务: ").append(name).append(" (").append(s.getCode()).append(")\n");
            sb.append("-- 调用方式: POST /api/lc/data-service/").append(s.getCode()).append("\n");
            sb.append("INSERT INTO sys_lc_data_service (id, name, code, type, page_id, custom_sql, req_params_json, "
                    + "res_params_json, status, create_time, remark) SELECT UUID_SHORT(), '").append(name)
                    .append("', '").append(s.getCode()).append("', '2', ").append(page != null && page.getId() != null
                            ? page.getId() : "<page_id>")
                    .append(", '").append(sql).append("', '").append(reqParams).append("', '[]', '0', NOW(), '")
                    .append(remark).append("' WHERE NOT EXISTS (SELECT 1 FROM sys_lc_data_service WHERE code='")
                    .append(s.getCode()).append("');\n");
            sb.append("UPDATE sys_lc_data_service SET custom_sql='").append(sql)
                    .append("', req_params_json='").append(reqParams)
                    .append("', name='").append(name)
                    .append("' WHERE code='").append(s.getCode()).append("';\n\n");
        }
        return sb.toString();
    }

    // ============================ S5 前端改造 ============================

    private String transformVueSource(SysLcPageSource page, String vueSource,
            List<SysLcDataService> services, String metadata, SseEmitter emitter,
            AtomicBoolean cancelFlag) {
        if (services == null || services.isEmpty()) {
            return vueSource;
        }
        // 组装数据服务清单（code/name/调用示例）
        StringBuilder serviceList = new StringBuilder();
        for (SysLcDataService s : services) {
            serviceList.append("- ").append(s.getCode()).append("（").append(s.getName()).append("）")
                    .append("\n  调用: POST /api/lc/data-service/").append(s.getCode())
                    .append("\n  SQL: ").append(truncate(s.getCustomSql(), 2000)).append("\n");
        }
        // 物理字段白名单 + 静态字段名→真实物理列 程序化映射提示（用户要求：从模块表/字段表取真实字段名替换）
        String fieldHint = buildFieldMappingHint(page, vueSource, metadata);

        String systemPrompt = "你是慧点点低代码平台的前端工程师，负责「静态转动态」页面改造。"
                + "给定 Vue 页面源码、数据服务清单和物理字段白名单，把页面中的硬编码数据、Mock 数据、"
                + "静态数组逐点替换为调用数据服务接口动态获取，同时把脚本中所有 Mock/语义字段名替换为"
                + "物理字段白名单中的真实列名。严格遵守：\n"
                + "1. 保留页面 <template> 整体结构、组件骨架、<style scoped> 样式与既有交互逻辑，"
                + "只改数据来源与必要脚本；使用原生 Vue 3 + Element Plus 组件，绝对禁止新增/引入任何 lc-* 前缀低代码组件"
                + "（lc-list/lc-form/lc-stats/lc-chart 等）；页面源码已存在的 lc-* 组件保持其 service-code 绑定不变；\n"
                + "2. 使用 <script setup> 语法；新增数据用 const xx = ref([])，请求用 "
                + "import request from '@/utils/request'；\n"
                + "3. 列表数据绑定示例：const res = await request({ url: '/api/lc/data-service/编码', method: 'post', data: {...} }); "
                + "tableData.value = Array.isArray(res.data) ? res.data : (res.rows || []);\n"
                + "   空数组场景要有兜底（默认 []）；数据服务返回行内如有 del_flag 字段可忽略；\n"
                + "4. 保存/新增/编辑/删除等写操作不改用数据服务：统一调通用 CRUD 接口——新增 POST /lowCode/data/{表名}、"
                + "编辑 PUT /lowCode/data/{表名}/{id}、删除 DELETE /lowCode/data/{表名}/{id}；"
                + "操作成功（code===200）后重新调用页面原有列表加载函数刷新数据；\n"
                + "5. 字典下拉等静态选项动态化：调 /system/categoryTree/tree?categoryType=xx 加载，"
                + "选项 value 必须是字典节点 ID（sys_category_tree.id），禁止用中文/1/2/3 等硬编码值；\n"
                + "6. 布尔字段（MySQL 返回 '0'/'1' 字符串）用 isTrue() 兼容函数判断，禁止 val === true 直判；\n"
                + "7. 详情/编辑回显时用 Object.assign(form, row)；相关字段（relate）回显必须无条件重置绑定状态："
                + "有值赋值、无值置 null，否则清除绑定后界面不刷新；\n"
                + "8. 关联字段数据从数据服务返回（SQL 已从 sys_lc_data_relation 中间表子查询），"
                + "前端直接使用返回的 关联字段 + 关联字段Name 展示；\n"
                + "9. 【字段名强制替换·用户红线】所有数据绑定字段（formData/form/queryParams/row 的属性）"
                + "必须使用「物理字段白名单」中的真实列名。对照下方「字段名映射」表逐项替换："
                + "把页面现有 Mock/语义名（如 orderName/orderType/supplierId/isUrgent）统一替换为物理列名"
                + "（如 order_name/order_type/supplier_id/is_urgent），resetForm 等初始化代码同样替换，"
                + "保持 JS 标识符风格与物理列一致；找不到映射的字段保留原样，禁止自造新字段名；\n"
                + "10. 【统计卡片动态化·用户红线】顶部统计卡片区域（el-card 中的写死数字，如 "
                + "<div class=\"stat-num\">128</div>）必须动态化：对 kind=stats 的数据服务，"
                + "在 <script setup> 中新增 const statData = ref({})，onMounted/加载时 request.post('/api/lc/data-service/{stats服务编码}')"
                + " 获取返回对象，再把模板中的写死数字替换为 {{ statData.待办别名 || 0 }}（别名对应 SQL 返回的列名，如 todoCount/doneCount），"
                + "找不到对应别名时数字兜底显示 0；\n"
                + "11. 【跳转目标必须真实存在】页面中涉及跳转到其他页面的功能（列表行跳详情、按钮跳转、消息点击跳业务表单等），"
                + "禁止硬编码/臆造目标路径：保留页面原有真实跳转地址；需新增跳转时使用固定路由规则"
                + "（动态页 /dynamic/{模型表名}/{页面编码}、通用数据管理 /lowCode/data/{表名}），不臆造不存在的路径；\n"
                + "12. 【待办/消息只读】页面需求涉及“待办事项”或“消息提醒”时，数据仅从系统消息表 sys_message 查询并以列表展示，"
                + "点击后跳转业务页面；绝对禁止实现已读/未读标记、办理/审批、删除/归档等任何消息状态变更逻辑；\n"
                + "13. 只输出改造后的完整 <template> + <script setup> + <style> 三段式 Vue 源码，禁止 markdown 围栏、禁止解释文字。";

        String userPrompt = "页面编码: " + page.getPageCode() + "\n"
                + "页面主表: " + (page.getModelTableName() != null ? page.getModelTableName() : "-") + "\n\n"
                + "可用的数据服务清单:\n" + serviceList + "\n"
                + "物理字段白名单与字段名映射:\n" + fieldHint + "\n"
                + "原 Vue 源码:\n" + truncate(vueSource, 90000);

        sseHelper.sendProgress(emitter, "info", "S5 正在调用大模型改写页面源码（耗时较长）...");
        String newVue = generate(systemPrompt, userPrompt, "skill-s5-vue", 0);
        if (StringUtils.isEmpty(newVue)) {
            return vueSource;
        }
        // 剥离 markdown 围栏（DeepSeek 常输出 ```vue / ```html 包裹），再校验是否完整 SFC
        String cleaned = stripCodeFence(newVue);
        if (!cleaned.startsWith("<template")) {
            sseHelper.sendProgress(emitter, "warning", "S5 大模型输出非完整 Vue 源码，已跳过改造");
            return vueSource;
        }
        // Vite 校验；失败时将报错回传 LLM 自动修复重试（对应 SKILL.md 第七步：有 bug 修复重测）
        String validate = buildServiceClient.validateVueSource(cleaned);
        int maxRepair = 2;
        for (int attempt = 1; !LowcodeBuildServiceClient.VALIDATE_SUCCESS.equals(validate) && attempt <= maxRepair; attempt++) {
            sseHelper.sendProgress(emitter, "warning",
                    "S5 Vite 校验失败（第 " + attempt + "/" + maxRepair + " 次修复）: " + truncate(validate, 500));
            cleaned = repairVueSource(cleaned, validate, page, serviceList, emitter, attempt);
            if (StringUtils.isEmpty(cleaned)) {
                break;
            }
            cleaned = stripCodeFence(cleaned);
            validate = buildServiceClient.validateVueSource(cleaned);
        }
        if (!LowcodeBuildServiceClient.VALIDATE_SUCCESS.equals(validate)) {
            sseHelper.sendProgress(emitter, "warning", "S5 Vite 校验未通过，保留原页面源码: " + truncate(validate, 300));
            return vueSource;
        }
        sseHelper.sendProgress(emitter, "info", "S5 Vite 校验通过，页面源码已更新。");
        return cleaned;
    }

    /**
     * S5 修复重试：把 Vite 报错回传 LLM，让其修复已改写的 Vue 源码。
     */
    private String repairVueSource(String brokenVue, String validateError, SysLcPageSource page,
            StringBuilder serviceList, SseEmitter emitter, int attempt) {
        String repairSystem = "你是慧点点低代码平台的 Vue 修复专家。给定有语法/编译错误的 Vue 源码和报错信息，"
                + "修复错误后输出完整 <template> + <script setup> + <style> 三段式源码。"
                + "只输出修复后的完整 Vue 源码，禁止 markdown 围栏、禁止解释文字。";
        String repairUser = "页面编码: " + page.getPageCode() + "\n"
                + "可用的数据服务清单:\n" + serviceList + "\n\n"
                + "Vite 编译报错:\n" + truncate(validateError, 3000) + "\n\n"
                + "当前（有错）Vue 源码:\n" + truncate(brokenVue, 90000);
        sseHelper.sendProgress(emitter, "info", "S5 正在自动修复页面源码（第 " + attempt + " 次）...");
        return generate(repairSystem, repairUser, "skill-s5-repair-" + attempt, attempt);
    }

    /**
     * 剥离 markdown 代码围栏（```vue / ```html / ``` 等），返回纯 SFC 文本。
     */
    private String stripCodeFence(String text) {
        if (text == null) {
            return "";
        }
        String cleaned = text.trim();
        // 移除开头 ```xxx 与结尾 ```
        cleaned = cleaned.replaceAll("(?ms)^```[a-zA-Z0-9]*\\s*", "");
        cleaned = cleaned.replaceAll("(?ms)\\s*```\\s*$", "");
        return cleaned.trim();
    }

    // ============================ 工具 ============================

    private String generate(String systemPrompt, String userPrompt, String stepName, int attempt) {
        DeepSeekGenerateOptions options = DeepSeekGenerateOptions.builder()
                .temperature(0.1)
                .thinkingEnabled(false)
                .build();
        AiGenerationResult result = deepSeekAiAdapter.generateTextMeasured(
                systemPrompt, userPrompt, modelName, options);
        String content = result != null ? result.getContent() : null;
        if (log.isDebugEnabled()) {
            log.debug("[{}] attempt={} responseChars={}", stepName, attempt,
                    content != null ? content.length() : 0);
        }
        return content;
    }

    private String truncate(String text, int max) {
        if (text == null) {
            return "";
        }
        return text.length() <= max ? text : text.substring(0, max) + "\n…(已截断)";
    }
}
