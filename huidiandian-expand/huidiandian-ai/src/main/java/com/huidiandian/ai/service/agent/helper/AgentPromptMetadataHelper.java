package com.huidiandian.ai.service.agent.helper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.helper.RequirementWhitelistSnapshotHelper;
import com.huidiandian.lowcode.constant.LowCodeConstants;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageRegistry;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.mapper.SysLcDataServiceMapper;
import com.huidiandian.lowcode.mapper.SysLcPageRegistryMapper;
import com.huidiandian.lowcode.mapper.SysLcPageSourceMapper;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.huidiandian.system.domain.SysCategoryTree;
import com.huidiandian.system.mapper.SysCategoryTreeMapper;

/**
 * 一键编写任务提交前，把页面与模型白名单写入提示词，减少 Agent 查库轮次。
 *
 * @author huidiandian
 */
@Component
public class AgentPromptMetadataHelper {

    public static final String SKILL_ONLINE_WRITE = "vue-one-click-write-online";
    public static final String SKILL_PAGE_OPTIMIZE = "vue-page-optimize-online";
    /** CLI 静态转动态：共用平台落库与回灌机制；任务语义为增量改 Mock，与一键编写全量重写无关 */
    public static final String SKILL_STATIC_TO_DYNAMIC = "lowcode-static-to-dynamic";

    /** 数据服务配置对话框：仅编写单条 custom_sql，不落库 */
    public static final String SKILL_DATA_SERVICE_SQL_WRITE = "data-service-sql-write";

    private static final Pattern SELECTED_MODEL_IDS_PATTERN = Pattern.compile(
            "(?m)^\\s*selected_model_ids\\s*[:=]\\s*([0-9,\\s]+)\\s*$");

    /** 前端轻量优化提示词标记：只改样式/前端小修，跳过表字段白名单注入 */
    public static final String LIGHT_OPTIMIZE_MARKER = "【轻量优化】";

    static final int MAX_METADATA_CHARS = 20000;

    /** 轻量优化把 vue_source 塞进提示词的上限；超长只落工作区文件 */
    static final int MAX_VUE_PROMPT_CHARS = 120000;

    static final int MAX_TABLES = 12;

    static final int MAX_ROUTES = 20;

    static final int MAX_DATA_SERVICES = 15;

    /** 单条已有数据服务注入的 custom_sql 预览上限，避免撑爆元数据 */
    static final int MAX_SQL_PREVIEW_CHARS = 280;

    /**
     * 单个分类树注入的选项节点上限。
     * <p>
     * 字段白名单（tables/columns）宁可超长也不截断——缺列会让 Agent 臆造字段、G4 干跑失败后回灌重跑；
     * 而选项节点截断是安全的：Agent 可按 category_type 自行查树。
     */
    static final int MAX_CATEGORY_NODES = 50;

    private static final Pattern SQL_TABLE_PATTERN = Pattern.compile(
            "(?i)\\b(?:from|join)\\s+`?([a-zA-Z_][\\w]*)`?");

    private static final Pattern SQL_NAMED_PARAM_PATTERN = Pattern.compile(
            ":([a-zA-Z_][\\w]*)");

    private static final Pattern REQ_PARAM_NAME_PATTERN = Pattern.compile(
            "\"name\"\\s*:\\s*\"([^\"]+)\"");

    private static final Logger log = LoggerFactory.getLogger(AgentPromptMetadataHelper.class);

    @Autowired
    private RequirementWhitelistSnapshotHelper whitelistSnapshotHelper;

    @Autowired
    private SysLcPageSourceMapper pageSourceMapper;

    @Autowired
    private SysLcPageRegistryMapper pageRegistryMapper;

    @Autowired
    private ISysLcModelService modelService;

    @Autowired(required = false)
    private SysCategoryTreeMapper categoryTreeMapper;

    @Autowired(required = false)
    private SysLcDataServiceMapper dataServiceMapper;

    /**
     * 仅在线一键编写时追加【元数据已注入】；失败不阻断任务。
     *
     * @return prompt 可能已追加元数据；pageCategory / vueSource 供工作区落盘
     */
    public Enrichment enrich(String skillCode, String appKey, Long pageId, String pageCode, String prompt) {
        if (SKILL_DATA_SERVICE_SQL_WRITE.equals(skillCode)) {
            return enrichDataServiceSqlWrite(appKey, pageCode, prompt);
        }
        if (!isOnlinePageSkill(skillCode) || StringUtils.isEmpty(prompt)) {
            return new Enrichment(prompt, null, null, null);
        }
        if (isLightOptimize(skillCode, prompt)) {
            return enrichLightOptimize(appKey, pageId, pageCode, prompt);
        }
        if (hasPlatformInjectedMetadata(prompt)) {
            String vueFromDb = resolveVueSourceFromPage(skillCode, appKey, pageId, pageCode);
            return new Enrichment(stripMetadataBlock(prompt), extractMetadataBlock(prompt),
                    extractFolderHint(prompt), vueSourceForSkill(skillCode, vueFromDb));
        }
        try {
            return doEnrich(skillCode, appKey, pageId, pageCode, prompt);
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            log.warn("预注入元数据失败，Agent 将自行查库: pageId={}, pageCode={}", pageId, pageCode, e);
            return new Enrichment(prompt + "\n\n【元数据已注入失败】请按 G2 自行查询 sys_lc_model_table / column。\n",
                    null, null, null);
        }
    }

    /**
     * 平台已注入的完整元数据块（须含 page_id 与白名单），区别于提示词正文中 incidental 的「【元数据已注入】」字样。
     */
    static boolean hasPlatformInjectedMetadata(String prompt) {
        if (StringUtils.isEmpty(prompt)) {
            return false;
        }
        int idx = prompt.indexOf("【元数据已注入 —");
        if (idx < 0) {
            return false;
        }
        String block = prompt.substring(idx);
        return block.contains("page_id=")
                && (block.contains("tables:") || block.contains("【字段白名单快照"));
    }

    /** 静态转动态须已有含 template 的 vue_source，禁止在无源码时从零写页。 */
    public static boolean hasValidVueSource(String vueSource) {
        return StringUtils.isNotEmpty(vueSource) && vueSource.contains("<template");
    }

    public static void validateVueSourceForStaticToDynamic(String skillCode, String vueSource) {
        if (!SKILL_STATIC_TO_DYNAMIC.equals(skillCode)) {
            return;
        }
        if (!hasValidVueSource(vueSource)) {
            throw new ServiceException(
                    "静态转动态需要库中已有静态页面源码（vue_source 须含 <template>）；"
                            + "请先在代码编辑器编写并保存静态页，勿使用「CLI 一键编写」（该技能为全量重写，与本任务无关）");
        }
    }

    Enrichment doEnrich(String skillCode, String appKey, Long pageId, String pageCode, String prompt) {
        String dsKey = AgentSnapshotHelper.resolveDataSourceKey(appKey);
        try {
            DynamicDataSourceContextHolder.push(dsKey);
            SysLcPageSource page = loadPageWithVue(pageId, pageCode);
            if (page == null) {
                return new Enrichment(prompt + "\n\n【元数据已注入失败】未找到页面记录，请按 G2 自行查库。\n",
                        null, null, null);
            }
            validateVueSourceForStaticToDynamic(skillCode, page.getVueSource());
            String folder = folderName(page);
            StringBuilder block = new StringBuilder();
            block.append("【元数据已注入 — 以本清单为字段白名单；写 custom_sql 前须字段审计；禁止臆造】\n");
            appendEnvironment(block, appKey);
            if (SKILL_ONLINE_WRITE.equals(skillCode)) {
                block.append("【全量重写】按需求从零编写 Vue 并覆盖 vue_path；禁止 Read/参考库中 vue_source、")
                        .append("禁止 mysql 导出旧源码、禁止抄袭其它页面。\n");
            } else if (SKILL_STATIC_TO_DYNAMIC.equals(skillCode)) {
                block.append("【增量改造】输入仅为库 vue_source（仓库无本页 .vue 文件）；平台已将其写入 vue_path，")
                        .append("须 Read vue_path 后在原骨架上改 Mock→动态；禁止整页重写、禁止在仓库 find 其它页面；")
                        .append("工作区无 vue_path 文件时立即 [STOP]。\n");
            }
            block.append("page_id=").append(page.getId()).append('\n');
            block.append("page_code=").append(nvl(page.getPageCode())).append('\n');
            block.append("page_category=").append(folder).append('\n');
            block.append("model_id=").append(page.getModelId() == null ? "" : page.getModelId()).append('\n');
            block.append("terminal_type=").append(nvl(page.getTerminalType(), "pc")).append('\n');
            block.append("vue_path=huidiandian-ui/src/views/pc/dynamic/")
                    .append(folder).append('/').append(nvl(page.getPageCode())).append(".vue\n");
            appendDataServices(block, page.getId());
            String whitelistSnapshot = resolveWhitelistSnapshot(prompt, page);
            Set<String> categoryTypes = new LinkedHashSet<>();
            List<SysLcModelTable> tables = new ArrayList<>();
            if (StringUtils.isNotEmpty(whitelistSnapshot)) {
                block.append("【字段白名单快照 — 来自需求理解拆分，编写阶段禁止再查库核对】\n");
                block.append(whitelistSnapshot).append('\n');
                tables = collectTables(page);
                mergeRequirementTables(tables, RequirementWhitelistSnapshotHelper.stripSnapshot(prompt));
            } else {
                tables = collectTables(page);
                mergeRequirementTables(tables, prompt);
                appendTables(block, tables, categoryTypes);
                appendPhysicalSystemTables(block, tables, prompt, categoryTypes);
                appendCategoryOptions(block, categoryTypes);
            }
            appendFormNav(block, page, tables);
            appendRoutes(block, page, folder);
            appendAutoWriteInfo(block, tables);
            block.append("【G2 已通过】以上白名单由平台注入；编写 Vue/SQL 时表名/字段名必须 ⊆ 本清单，")
                    .append(StringUtils.isNotEmpty(whitelistSnapshot)
                            ? "快照已固化，禁止为核对白名单查库。\n"
                            : "缺项时 G4 干跑失败后再补查，禁止臆造。\n");
            if (SKILL_ONLINE_WRITE.equals(skillCode) || SKILL_STATIC_TO_DYNAMIC.equals(skillCode)) {
                block.append("【G2 零查库】编写阶段禁止一切 mysql（含 SHOW DATABASES、枚举表、核对白名单、查库读取 custom_sql）；")
                        .append("已有数据服务是否够用，以本清单 data_services 摘要为准；直接按本清单写 Vue/dataServiceSql。")
                        .append("仅当 G4 custom_sql 干跑失败（Unknown column/语法错）或平台回灌校验失败时，")
                        .append("才允许针对失败项补查字段，禁止探路查库。\n");
            }
            String text = block.toString();
            if (text.length() > MAX_METADATA_CHARS) {
                // 不截断：缺表/缺列会让 Agent 臆造字段。仅告警，便于据实际分布再决定降级策略
                log.warn("注入元数据超出建议上限，Agent 每轮上下文将显著增大: pageId={}, pageCode={}, chars={}, limit={}",
                        pageId, pageCode, text.length(), MAX_METADATA_CHARS);
            }
            return new Enrichment(prompt, text, folder, vueSourceForSkill(skillCode, page.getVueSource()));
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }

    /**
     * 一键编写为全量重写，不向工作区预写旧 vue_source；其它页面类 skill 仍预写便于增量修改。
     */
    static String vueSourceForSkill(String skillCode, String vueSource) {
        if (SKILL_ONLINE_WRITE.equals(skillCode)) {
            return null;
        }
        return vueSource;
    }

    private void appendEnvironment(StringBuilder block, String appKey) {
        block.append("【环境已就绪 — 禁止探查】\n");
        block.append("app_key=").append(nvl(appKey)).append('\n');
        block.append("target_db=").append(resolveTargetDb(appKey)).append('\n');
        block.append("X-App-Id: ").append(nvl(appKey)).append("（curl 必须用 app_key，禁止用数字 app_id 或库名）\n");
        block.append("JAVA_BACKEND_URL: 取环境变量 $JAVA_BACKEND_URL\n");
        block.append("mysql: 编写阶段禁止连接；G4 干跑与失败补查时只连 target_db；禁止 SHOW DATABASES、禁止查 base-ry.sys_app\n");
    }

    private String resolveWhitelistSnapshot(String prompt, SysLcPageSource page) {
        String snapshot = RequirementWhitelistSnapshotHelper.extractSnapshot(prompt);
        if (StringUtils.isEmpty(snapshot) && page != null) {
            snapshot = RequirementWhitelistSnapshotHelper.extractSnapshot(page.getRequirementUnderstanding());
        }
        return snapshot;
    }

    /**
     * 从需求文本解析表名（委托 lowCode 模块）。
     */
    static Set<String> parseTablesFromPrompt(String prompt) {
        return RequirementWhitelistSnapshotHelper.parseTablesFromPrompt(prompt);
    }

    static boolean isValidTableName(String name) {
        return RequirementWhitelistSnapshotHelper.isValidTableName(name);
    }

    private void mergeRequirementTables(List<SysLcModelTable> tables, String prompt) {
        if (tables == null || StringUtils.isEmpty(prompt)) {
            return;
        }
        Set<String> seen = new LinkedHashSet<>();
        for (SysLcModelTable table : tables) {
            if (table != null && StringUtils.isNotEmpty(table.getTableName())) {
                seen.add(table.getTableName());
            }
        }
        for (String tableName : parseTablesFromPrompt(prompt)) {
            if (seen.contains(tableName)) {
                continue;
            }
            SysLcModelTable table = modelService.getModelTableByTableName(tableName);
            if (table != null && table.getId() != null) {
                tables.add(table);
                seen.add(tableName);
            }
        }
    }

    /**
     * 无快照时兜底：需求提到但未注册为模型表的系统物理表。
     */
    private void appendPhysicalSystemTables(StringBuilder block, List<SysLcModelTable> modelTables, String prompt,
                                          Set<String> categoryTypes) {
        if (whitelistSnapshotHelper == null) {
            return;
        }
        String human = RequirementWhitelistSnapshotHelper.stripSnapshot(prompt);
        whitelistSnapshotHelper.appendPhysicalSystemTablesTo(block, modelTables, human);
    }

    static String resolveTargetDb(String appKey) {
        if (StringUtils.isEmpty(appKey)
                || "main".equalsIgnoreCase(appKey)
                || "master".equalsIgnoreCase(appKey)
                || "_MAIN_".equalsIgnoreCase(appKey)) {
            return "base-ry";
        }
        return "db_" + appKey;
    }

    private void appendDataServices(StringBuilder block, Long pageId) {
        block.append("data_services:\n");
        block.append("- 判定: 对照需求数据点核摘要（tables/params/uses_relation_middle_table/sql_preview）；")
                .append("四项均够 → 只调该 code、禁止再为该点写/改 SQL；")
                .append("缺表/缺参/缺中间表关联/字段不足 → 不够，新建 code 或同 code 幂等覆盖；")
                .append("禁止查库读 custom_sql 正文\n");
        if (pageId == null || dataServiceMapper == null) {
            block.append("- （未注入，需求涉及统计时再写 dataServiceSql）\n");
            return;
        }
        SysLcDataService query = new SysLcDataService();
        query.setPageId(pageId);
        List<SysLcDataService> services = dataServiceMapper.selectSysLcDataServiceList(query);
        if (services == null || services.isEmpty()) {
            block.append("- （本页暂无数据服务，按需新建；dataServiceSql 须幂等 upsert）\n");
            return;
        }
        int count = 0;
        for (SysLcDataService service : services) {
            if (service == null || StringUtils.isEmpty(service.getCode())) {
                continue;
            }
            if (count >= MAX_DATA_SERVICES) {
                block.append("- …其余数据服务已截断\n");
                break;
            }
            count++;
            block.append("- ").append(service.getCode());
            if (StringUtils.isNotEmpty(service.getName())) {
                block.append(" (").append(service.getName()).append(')');
            }
            block.append(" type=").append(nvl(service.getType(), "2"));
            int sqlLen = service.getCustomSql() == null ? 0 : service.getCustomSql().length();
            if (sqlLen > 0) {
                block.append(" sql_len=").append(sqlLen);
            }
            block.append('\n');
            appendDataServiceCapabilitySummary(block, service);
        }
        block.append("- 说明: Vue 调用 POST /api/lc/data-service/${code}；")
                .append("能力够用只复用；不够才 dataServiceSql 按 code 幂等 upsert（会覆盖旧 SQL）或换新 code\n");
    }

    /**
     * 注入已有数据服务能力摘要，供 Agent 判断是否够用（不查库读正文）。
     */
    void appendDataServiceCapabilitySummary(StringBuilder block, SysLcDataService service) {
        if (block == null || service == null) {
            return;
        }
        String customSql = service.getCustomSql();
        String params = joinDistinct(extractReqParamNames(service.getReqParamsJson()),
                extractSqlNamedParams(customSql));
        String tables = joinDistinct(extractSqlTables(customSql));
        boolean usesRelation = customSql != null
                && customSql.toLowerCase(Locale.ROOT).contains("sys_lc_data_relation");
        block.append("  params: ").append(StringUtils.isEmpty(params) ? "（无）" : params).append('\n');
        block.append("  tables: ").append(StringUtils.isEmpty(tables) ? "（未解析到）" : tables).append('\n');
        block.append("  uses_relation_middle_table: ").append(usesRelation ? "yes" : "no").append('\n');
        String preview = previewSql(customSql);
        if (StringUtils.isNotEmpty(preview)) {
            block.append("  sql_preview: ").append(preview).append('\n');
        }
    }

    /**
     * 压缩 SQL 为单行预览，超长截断。
     */
    static String previewSql(String customSql) {
        if (StringUtils.isEmpty(customSql)) {
            return "";
        }
        String oneLine = customSql.replace('\r', ' ').replace('\n', ' ').replaceAll("\\s+", " ").trim();
        if (oneLine.length() <= MAX_SQL_PREVIEW_CHARS) {
            return oneLine;
        }
        return oneLine.substring(0, MAX_SQL_PREVIEW_CHARS) + "…";
    }

    static List<String> extractSqlTables(String customSql) {
        List<String> tables = new ArrayList<>();
        if (StringUtils.isEmpty(customSql)) {
            return tables;
        }
        Matcher matcher = SQL_TABLE_PATTERN.matcher(customSql);
        while (matcher.find()) {
            String table = matcher.group(1);
            if (StringUtils.isEmpty(table) || tables.contains(table)) {
                continue;
            }
            tables.add(table);
        }
        return tables;
    }

    static List<String> extractSqlNamedParams(String customSql) {
        List<String> params = new ArrayList<>();
        if (StringUtils.isEmpty(customSql)) {
            return params;
        }
        Matcher matcher = SQL_NAMED_PARAM_PATTERN.matcher(customSql);
        while (matcher.find()) {
            String name = matcher.group(1);
            if (StringUtils.isEmpty(name) || name.startsWith("_") || params.contains(name)) {
                continue;
            }
            params.add(name);
        }
        return params;
    }

    static List<String> extractReqParamNames(String reqParamsJson) {
        List<String> params = new ArrayList<>();
        if (StringUtils.isEmpty(reqParamsJson)) {
            return params;
        }
        Matcher matcher = REQ_PARAM_NAME_PATTERN.matcher(reqParamsJson);
        while (matcher.find()) {
            String name = matcher.group(1);
            if (StringUtils.isEmpty(name) || params.contains(name)) {
                continue;
            }
            params.add(name);
        }
        return params;
    }

    static String joinDistinct(List<String> first, List<String> second) {
        LinkedHashSet<String> set = new LinkedHashSet<>();
        addNonEmpty(set, first);
        addNonEmpty(set, second);
        return String.join(",", set);
    }

    static String joinDistinct(List<String> list) {
        LinkedHashSet<String> set = new LinkedHashSet<>();
        addNonEmpty(set, list);
        return String.join(",", set);
    }

    private static void addNonEmpty(LinkedHashSet<String> set, List<String> list) {
        if (list == null) {
            return;
        }
        for (String item : list) {
            if (StringUtils.isNotEmpty(item)) {
                set.add(item);
            }
        }
    }

    /**
     * CLI 页面类 skill：一键编写 / 优化页面 / 静态转动态。
     * 共用元数据注入、平台落库、校验失败回灌 AI 修复。
     */
    public static boolean isOnlinePageSkill(String skillCode) {
        return SKILL_ONLINE_WRITE.equals(skillCode)
                || SKILL_PAGE_OPTIMIZE.equals(skillCode)
                || SKILL_STATIC_TO_DYNAMIC.equals(skillCode);
    }

    public static boolean isDataServiceSqlWriteSkill(String skillCode) {
        return SKILL_DATA_SERVICE_SQL_WRITE.equals(skillCode);
    }

    /**
     * 数据服务 SQL 编写：按提示词中的 selected_model_ids 注入字段白名单，不依赖页面记录。
     */
    Enrichment enrichDataServiceSqlWrite(String appKey, String serviceCode, String prompt) {
        String dsKey = AgentSnapshotHelper.resolveDataSourceKey(appKey);
        try {
            DynamicDataSourceContextHolder.push(dsKey);
            StringBuilder block = new StringBuilder();
            block.append("【元数据已注入 — 数据服务 SQL 编写；表名/字段名必须 ⊆ 本清单】\n");
            appendEnvironment(block, appKey);
            block.append("service_code=").append(nvl(serviceCode)).append('\n');
            block.append("output_path=dataServiceSql/").append(nvl(serviceCode)).append(".sql\n");
            List<SysLcModelTable> tables = collectTablesByModelIds(parseSelectedModelIds(prompt));
            mergeRequirementTables(tables, prompt);
            Set<String> categoryTypes = new LinkedHashSet<>();
            appendTables(block, tables, categoryTypes);
            appendPhysicalSystemTables(block, tables, prompt, categoryTypes);
            appendCategoryOptions(block, categoryTypes);
            block.append("【G2 已通过】编写 custom_sql 前须字段审计；编写阶段禁止 mysql 探路查库。\n");
            block.append("【G4】干跑通过后再写 output_path；禁止 INSERT sys_lc_data_service。\n");
            return new Enrichment(prompt, block.toString(), null, null);
        } catch (Exception e) {
            log.warn("数据服务 SQL 元数据注入失败: serviceCode={}", serviceCode, e);
            return new Enrichment(prompt + "\n\n【元数据已注入失败】请仅使用 task-prompt 中已列出的表/字段。\n",
                    null, null, null);
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }

    static List<Long> parseSelectedModelIds(String prompt) {
        if (StringUtils.isEmpty(prompt)) {
            return List.of();
        }
        Matcher matcher = SELECTED_MODEL_IDS_PATTERN.matcher(prompt);
        if (!matcher.find()) {
            return List.of();
        }
        String raw = matcher.group(1);
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(Long::valueOf)
                .collect(Collectors.toList());
    }

    private List<SysLcModelTable> collectTablesByModelIds(List<Long> modelIds) {
        List<SysLcModelTable> tables = new ArrayList<>();
        if (modelIds == null || modelIds.isEmpty()) {
            return tables;
        }
        Set<Long> seen = new LinkedHashSet<>();
        for (Long modelId : modelIds) {
            if (modelId == null || !seen.add(modelId)) {
                continue;
            }
            SysLcModelTable table = modelService.getModelTableById(modelId);
            if (table != null) {
                tables.add(table);
            }
        }
        return tables;
    }

    public static boolean isLightOptimize(String skillCode, String prompt) {
        return SKILL_PAGE_OPTIMIZE.equals(skillCode)
                && prompt != null
                && prompt.contains(LIGHT_OPTIMIZE_MARKER);
    }

    /**
     * 轻量优化：把当前 vue_source 写入提示词，不注入表/字段白名单。
     */
    Enrichment enrichLightOptimize(String appKey, Long pageId, String pageCode, String prompt) {
        String dsKey = AgentSnapshotHelper.resolveDataSourceKey(appKey);
        try {
            DynamicDataSourceContextHolder.push(dsKey);
            SysLcPageSource page = loadPageWithVue(pageId, pageCode);
            if (page == null) {
                return new Enrichment(prompt + "\n\n【当前页面源码缺失】未找到页面记录，禁止全仓搜索，禁止宣告完成。\n",
                        null, null, null);
            }
            String folder = folderName(page);
            String vuePath = "huidiandian-ui/src/views/pc/dynamic/" + folder + "/"
                    + nvl(page.getPageCode()) + ".vue";
            String vueSource = page.getVueSource();
            StringBuilder block = new StringBuilder();
            block.append("\n\n【当前页面源码已注入 — 禁止 find/grep 全仓，禁止读 page.js / public/modules / lowcode-build-service】\n");
            block.append("vue_path=").append(vuePath).append('\n');
            if (StringUtils.isEmpty(vueSource) || !vueSource.contains("<template")) {
                block.append("【当前页面源码缺失】库中 vue_source 为空或不完整，禁止宣告完成。\n");
                return new Enrichment(prompt + block, null, folder, vueSource);
            }
            block.append("平台已将下列源码写入工作区 vue_path；只按【本次优化需求】做最小修改后覆盖写回同一文件。\n");
            if (vueSource.length() > MAX_VUE_PROMPT_CHARS) {
                block.append("源码过长未写入提示词，请直接 Read vue_path，不要搜索其它目录。\n");
                return new Enrichment(prompt + block, null, folder, vueSource);
            }
            block.append("\n【当前页面源码】\n```vue\n").append(vueSource).append("\n```\n");
            return new Enrichment(prompt + block, null, folder, vueSource);
        } catch (Exception e) {
            log.warn("轻量优化注入页面源码失败: pageId={}, pageCode={}", pageId, pageCode, e);
            return new Enrichment(prompt + "\n\n【当前页面源码缺失】读取 vue_source 失败，禁止全仓搜索。\n",
                    null, null, null);
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }

    private SysLcPageSource loadPageWithVue(Long pageId, String pageCode) {
        SysLcPageSource page = pageId != null ? pageSourceMapper.selectById(pageId) : null;
        if (page == null && StringUtils.isNotEmpty(pageCode)) {
            page = pageSourceMapper.selectByPageCode(pageCode);
        }
        return page;
    }

    private List<SysLcModelTable> collectTables(SysLcPageSource page) {
        List<SysLcModelTable> tables = new ArrayList<>();
        if (page.getModelId() != null) {
            SysLcModelTable byId = modelService.getModelTableById(page.getModelId());
            if (byId != null) {
                tables.add(byId);
            }
        }
        if (page.getPageCategory() != null) {
            SysLcModelTable byCat = new SysLcModelTable();
            byCat.setCategoryId(page.getPageCategory());
            List<SysLcModelTable> catTables = modelService.selectModelTableListWithParam(byCat);
            if (catTables != null) {
                for (SysLcModelTable table : catTables) {
                    if (table == null || table.getId() == null) {
                        continue;
                    }
                    boolean exists = tables.stream().anyMatch(item -> table.getId().equals(item.getId()));
                    if (!exists) {
                        tables.add(table);
                    }
                }
            }
        }
        return tables;
    }

    private void appendTables(StringBuilder block, List<SysLcModelTable> tables, Set<String> categoryTypes) {
        block.append("tables:\n");
        categoryTypes.clear();
        if (tables == null || tables.isEmpty()) {
            block.append("- （未注入模型表；编写阶段禁止查库，按需求 default_list/default_form 写跳转；G4 失败后再补查）\n");
            return;
        }
        int count = 0;
        for (SysLcModelTable table : tables) {
            if (count >= MAX_TABLES) {
                block.append("- …其余表已截断\n");
                break;
            }
            count++;
            block.append("- ").append(nvl(table.getTableName()));
            if (StringUtils.isNotEmpty(table.getTableComment())) {
                block.append(" (").append(table.getTableComment()).append(')');
            }
            block.append(" id=").append(table.getId()).append(" columns: ");
            block.append(formatColumns(table.getId(), table.getTableName(), categoryTypes)).append('\n');
        }
    }

    private String formatColumns(Long tableId, String tableName, Set<String> categoryTypes) {
        if (tableId == null) {
            return "";
        }
        List<SysLcModelColumn> columns = modelService.selectModelColumnList(tableId);
        if (columns == null || columns.isEmpty()) {
            return "(无列)";
        }
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < columns.size(); i++) {
            SysLcModelColumn column = columns.get(i);
            if (column == null || StringUtils.isEmpty(column.getColumnName())) {
                continue;
            }
            if (line.length() > 0) {
                line.append(", ");
            }
            // 白名单行只保留 column_name(注释)，压缩体积避免截断丢列；
            // component_type 等仍用于收集 category_options，不写入 columns 行；
            // 例外：自动编写字段必须带标记，否则 Agent 无从得知要生成 <AutoWrite>
            line.append(column.getColumnName());
            if (StringUtils.isNotEmpty(column.getColumnComment())) {
                line.append('(').append(column.getColumnComment()).append(')');
            }
            // 收集需要预查的分类树 categoryType
            String compType = column.getComponentType();
            if (isAutoWriteEnabled(column, compType)) {
                line.append("[自动编写(");
                if (column.getAutoWritePromptId() != null) {
                    line.append("prompt-id=").append(column.getAutoWritePromptId()).append(',');
                }
                line.append("column-id=").append(column.getId()).append(")]");
            }
            if (tableName != null && compType != null
                    && ("select".equals(compType) || "radio".equals(compType)
                        || "checkbox-group".equals(compType) || "cascader".equals(compType)
                        || "tree-select".equals(compType))) {
                categoryTypes.add(tableName + "_" + column.getColumnName());
            }
        }
        return line.toString();
    }

    /** 是否启用自动编写（仅富文本 editor 与相关字段 input-relate 支持，对齐 pc-element.js） */
    private static boolean isAutoWriteEnabled(SysLcModelColumn column, String componentType) {
        if (column == null || !Integer.valueOf(1).equals(column.getAutoWrite())) {
            return false;
        }
        return "editor".equals(componentType) || "input-relate".equals(componentType);
    }

    /**
     * 白名单检出自动编写字段（editor/input-relate）时追加生成规则，
     * 引导 Agent 按 pc-element.js 生成全局 <AutoWrite> 组件；无此类字段时不输出。
     */
    private void appendAutoWriteInfo(StringBuilder block, List<SysLcModelTable> tables) {
        List<String> lines = new ArrayList<>();
        if (tables != null) {
            for (SysLcModelTable table : tables) {
                if (table == null || table.getId() == null) {
                    continue;
                }
                List<SysLcModelColumn> columns = modelService.selectModelColumnList(table.getId());
                if (columns == null) {
                    continue;
                }
                for (SysLcModelColumn column : columns) {
                    String compType = column.getComponentType();
                    if (!isAutoWriteEnabled(column, compType)) {
                        continue;
                    }
                    StringBuilder line = new StringBuilder("- ").append(table.getTableName()).append('.')
                            .append(column.getColumnName())
                            .append(" mode=\"").append("editor".equals(compType) ? "editor" : "relate").append('\"')
                            .append(" column-id=\"").append(column.getId()).append('\"');
                    if (column.getAutoWritePromptId() != null) {
                        line.append(" prompt-id=\"").append(column.getAutoWritePromptId()).append('\"');
                    }
                    lines.add(line.toString());
                }
            }
        }
        if (lines.isEmpty()) {
            return;
        }
        block.append("【自动编写】以下字段已配置 AI 自动编写：\n");
        for (String line : lines) {
            block.append(line).append('\n');
        }
        block.append("- 编写编辑表单时须在对应控件前放置全局组件 <AutoWrite>（禁止 import @/components/*）\n");
        block.append("- editor：<AutoWrite v-model=\"form.列名\" mode=\"editor\" field-comment=\"字段注释\" prompt-id=\"ID\" column-id=\"ID\" :module-id=\"modelId\" :data-id=\"currentId\" :form-data=\"form\" :read-only=\"isReadOnly\" />\n");
        block.append("- input-relate：同上但 mode=\"relate\"，并增加 table-name=\"主表物理名\" column-name=\"列名\"，位置须在 <RelatedField> 之前\n");
        block.append("- prompt-id、column-id 必须写成静态字符串属性（雪花ID超出 JS 安全整数范围，禁止数字字面量或数字绑定）；")
                .append(":data-id 传当前数据 ID（route.query.id 或 form.id），新增态为空时按钮自动隐藏\n");
    }

    private void appendCategoryOptions(StringBuilder block, Set<String> categoryTypes) {
        if (categoryTypes.isEmpty() || categoryTreeMapper == null) {
            return;
        }
        block.append("category_options:\n");
        for (String catType : categoryTypes) {
            SysCategoryTree query = new SysCategoryTree();
            query.setCategoryType(catType);
            List<SysCategoryTree> nodes = categoryTreeMapper.selectSysCategoryTreeList(query);
            if (nodes == null || nodes.isEmpty()) {
                continue;
            }
            block.append("- ").append(catType).append(": ");
            boolean first = true;
            int written = 0;
            boolean truncated = false;
            for (SysCategoryTree node : nodes) {
                if (node.getId() == null || StringUtils.isEmpty(node.getNodeName())) {
                    continue;
                }
                // 跳过根节点（parentId=0 或与分类根同名的节点通常是容器）
                if (node.getParentId() != null && node.getParentId() == 0L) {
                    continue;
                }
                // 省市区等超大分类树会撑爆元数据；截断后由 Agent 按 category_type 查树
                if (written >= MAX_CATEGORY_NODES) {
                    truncated = true;
                    break;
                }
                if (!first) {
                    block.append(", ");
                }
                first = false;
                written++;
                block.append(node.getNodeName()).append('=').append(node.getId());
            }
            if (truncated) {
                block.append(", …选项已截断，需完整列表时按 category_type='")
                        .append(catType).append("' 查 sys_category_tree");
            }
            block.append('\n');
        }
    }

    /**
     * 表单/列表跳转：优先模块自定义页，找不到则用系统生成的 form / list 兜底。
     */
    private void appendFormNav(StringBuilder block, SysLcPageSource page, List<SysLcModelTable> tables) {
        block.append("form_nav:\n");
        block.append("- 规则: 表单路径优先 data_detail，无则 default_form=/dynamic/{表}/form（系统生成）；")
                .append("列表路径优先 data_list，无则 default_list=/dynamic/{表}/list（系统生成）；")
                .append("添加/修改/查看须 router.push 表单路径；禁止自写 form dialog；禁止臆造其它路径\n");
        if (tables == null || tables.isEmpty()) {
            return;
        }
        String terminal = nvl(page.getTerminalType(), "pc");
        int count = 0;
        for (SysLcModelTable table : tables) {
            if (table == null || StringUtils.isEmpty(table.getTableName())) {
                continue;
            }
            if (count >= MAX_TABLES) {
                block.append("- …其余表单跳转已截断\n");
                break;
            }
            count++;
            String tableName = table.getTableName();
            String detailRoute = resolveFuncRoute(
                    table.getId(), tableName, terminal, LowCodeConstants.PAGE_FUNC_ID_DATA_DETAIL);
            String listRoute = resolveFuncRoute(
                    table.getId(), tableName, terminal, LowCodeConstants.PAGE_FUNC_ID_MANAGE);
            block.append("- ").append(tableName)
                    .append(" data_detail=").append(detailRoute == null ? "（无）" : detailRoute)
                    .append(" default_form=/dynamic/").append(tableName).append("/form")
                    .append(" data_list=").append(listRoute == null ? "（无）" : listRoute)
                    .append(" default_list=/dynamic/").append(tableName).append("/list\n");
        }
    }

    /**
     * 按页面功能类型解析已发布路由；无自定义页时返回 null（由调用方使用系统 form/list 兜底）。
     */
    private String resolveFuncRoute(Long modelId, String tableName, String terminal, Long pageFunctionType) {
        if (modelId == null || pageFunctionType == null) {
            return null;
        }
        SysLcPageSource query = new SysLcPageSource();
        query.setModelId(modelId);
        query.setPageFunctionType(pageFunctionType);
        query.setTerminalType(terminal);
        query.setPageType("dynamic");
        List<SysLcPageSource> list = pageSourceMapper.selectList(query);
        if (list == null || list.isEmpty()) {
            return null;
        }
        SysLcPageSource source = list.get(0);
        if (source == null || StringUtils.isEmpty(source.getPageCode())) {
            return null;
        }
        String termPart = "mobile".equals(nvl(source.getTerminalType(), terminal)) ? "/mobile" : "";
        String subCat = StringUtils.isNotEmpty(source.getModelTableName())
                ? source.getModelTableName()
                : (StringUtils.isNotEmpty(tableName) ? tableName : "common");
        String defaultRoutePath = termPart + "/dynamic/" + subCat + "/" + source.getPageCode();
        SysLcPageRegistry byCode = pageRegistryMapper.selectByPageCode(
                source.getPageCode(), nvl(source.getTerminalType(), terminal), modelId, null);
        if (byCode != null && StringUtils.isNotEmpty(byCode.getRoutePath())) {
            return byCode.getRoutePath();
        }
        SysLcPageRegistry byPath = pageRegistryMapper.selectByRoutePath(defaultRoutePath);
        if (byPath != null && StringUtils.isNotEmpty(byPath.getRoutePath())) {
            return byPath.getRoutePath();
        }
        return defaultRoutePath;
    }

    private void appendRoutes(StringBuilder block, SysLcPageSource page, String folder) {
        block.append("routes:\n");
        SysLcPageRegistry query = new SysLcPageRegistry();
        query.setPageCategory(folder);
        query.setTerminalType(nvl(page.getTerminalType(), "pc"));
        List<SysLcPageRegistry> routes = pageRegistryMapper.selectList(query);
        if (routes == null || routes.isEmpty()) {
            block.append("- （同分类暂无 route_path；优先用 form_nav/default_list/default_form 与需求中的 →/dynamic/ 链接）\n");
            return;
        }
        int count = 0;
        for (SysLcPageRegistry route : routes) {
            if (route == null || StringUtils.isEmpty(route.getRoutePath())) {
                continue;
            }
            if (count >= MAX_ROUTES) {
                block.append("- …其余路由已截断\n");
                break;
            }
            count++;
            block.append("- ").append(nvl(route.getPageCode())).append(' ')
                    .append(route.getRoutePath()).append('\n');
        }
    }

    static String folderName(SysLcPageSource page) {
        if (StringUtils.isNotEmpty(page.getModelTableName())) {
            return page.getModelTableName();
        }
        if (page.getPageCategory() != null) {
            return String.valueOf(page.getPageCategory());
        }
        return nvl(page.getPageCode());
    }

    private static String extractFolderHint(String prompt) {
        int idx = prompt.indexOf("page_category=");
        if (idx < 0) {
            return null;
        }
        int start = idx + "page_category=".length();
        int end = prompt.indexOf('\n', start);
        if (end < 0) {
            end = prompt.length();
        }
        String value = prompt.substring(start, end).trim();
        return value.isEmpty() ? null : value;
    }

    static String truncate(String text, int max) {
        if (text == null || text.length() <= max) {
            return text;
        }
        return text.substring(0, max)
                + "\n…（元数据过长已截断；编写阶段禁止补查，G4 干跑失败后再针对失败项补查，禁止臆造列名）\n";
    }

    private static String nvl(String value) {
        return value == null ? "" : value;
    }

    private static String nvl(String value, String fallback) {
        return StringUtils.isEmpty(value) ? fallback : value;
    }

    static String extractMetadataBlock(String prompt) {
        if (StringUtils.isEmpty(prompt)) {
            return null;
        }
        int idx = prompt.indexOf("【元数据已注入 —");
        if (idx < 0) {
            return null;
        }
        return prompt.substring(idx).trim();
    }

    static String stripMetadataBlock(String prompt) {
        if (StringUtils.isEmpty(prompt)) {
            return prompt;
        }
        int idx = prompt.indexOf("【元数据已注入 —");
        if (idx < 0) {
            return prompt;
        }
        return prompt.substring(0, idx).trim();
    }

    private String resolveVueSourceFromPage(String skillCode, String appKey, Long pageId, String pageCode) {
        if (SKILL_ONLINE_WRITE.equals(skillCode)) {
            return null;
        }
        String dsKey = AgentSnapshotHelper.resolveDataSourceKey(appKey);
        try {
            DynamicDataSourceContextHolder.push(dsKey);
            SysLcPageSource page = loadPageWithVue(pageId, pageCode);
            return page == null ? null : page.getVueSource();
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }

    /**
     * @param basePrompt     门禁与需求正文（写入 task-prompt.md）
     * @param metadataBlock  【元数据已注入】块（写入 metadata-injected.md，可为 null）
     * @param pageCategory   工作区目录名（表名或 page_category）
     * @param vueSource      库中当前页面源码，供工作区预写入 .vue
     */
    public record Enrichment(String basePrompt, String metadataBlock, String pageCategory, String vueSource) {

        /** 审计留痕用完整提示词（base + metadata）。 */
        public String prompt() {
            if (StringUtils.isEmpty(metadataBlock)) {
                return basePrompt == null ? "" : basePrompt;
            }
            if (StringUtils.isEmpty(basePrompt)) {
                return metadataBlock;
            }
            return basePrompt + "\n\n" + metadataBlock;
        }
    }
}
