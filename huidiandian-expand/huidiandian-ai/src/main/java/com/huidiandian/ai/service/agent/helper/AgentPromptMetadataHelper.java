package com.huidiandian.ai.service.agent.helper;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.constant.LowCodeConstants;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageRegistry;
import com.huidiandian.lowcode.domain.SysLcPageSource;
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
    /** CLI 静态转动态：与一键编写同走平台落库 + AI 回灌修复 */
    public static final String SKILL_STATIC_TO_DYNAMIC = "lowcode-static-to-dynamic";

    /** 前端轻量优化提示词标记：只改样式/前端小修，跳过表字段白名单注入 */
    public static final String LIGHT_OPTIMIZE_MARKER = "【轻量优化】";

    static final int MAX_METADATA_CHARS = 20000;

    /** 轻量优化把 vue_source 塞进提示词的上限；超长只落工作区文件 */
    static final int MAX_VUE_PROMPT_CHARS = 120000;

    static final int MAX_TABLES = 12;

    static final int MAX_ROUTES = 20;

    private static final Logger log = LoggerFactory.getLogger(AgentPromptMetadataHelper.class);

    @Autowired
    private SysLcPageSourceMapper pageSourceMapper;

    @Autowired
    private SysLcPageRegistryMapper pageRegistryMapper;

    @Autowired
    private ISysLcModelService modelService;

    @Autowired(required = false)
    private SysCategoryTreeMapper categoryTreeMapper;

    /**
     * 仅在线一键编写时追加【元数据已注入】；失败不阻断任务。
     *
     * @return prompt 可能已追加元数据；pageCategory / vueSource 供工作区落盘
     */
    public Enrichment enrich(String skillCode, String appKey, Long pageId, String pageCode, String prompt) {
        if (!isOnlinePageSkill(skillCode) || StringUtils.isEmpty(prompt)) {
            return new Enrichment(prompt, null, null);
        }
        if (isLightOptimize(skillCode, prompt)) {
            return enrichLightOptimize(appKey, pageId, pageCode, prompt);
        }
        if (prompt.contains("【元数据已注入")) {
            return new Enrichment(prompt, extractFolderHint(prompt), null);
        }
        try {
            return doEnrich(appKey, pageId, pageCode, prompt);
        } catch (Exception e) {
            log.warn("预注入元数据失败，Agent 将自行查库: pageId={}, pageCode={}", pageId, pageCode, e);
            return new Enrichment(prompt + "\n\n【元数据已注入失败】请按 G2 自行查询 sys_lc_model_table / column。\n",
                    null, null);
        }
    }

    Enrichment doEnrich(String appKey, Long pageId, String pageCode, String prompt) {
        String dsKey = AgentSnapshotHelper.resolveDataSourceKey(appKey);
        try {
            DynamicDataSourceContextHolder.push(dsKey);
            SysLcPageSource page = loadPageWithVue(pageId, pageCode);
            if (page == null) {
                return new Enrichment(prompt + "\n\n【元数据已注入失败】未找到页面记录，请按 G2 自行查库。\n",
                        null, null);
            }
            String folder = folderName(page);
            StringBuilder block = new StringBuilder();
            block.append("【元数据已注入 — 以本清单为字段白名单；写 custom_sql 前须字段审计；")
                    .append("表/列不在清单或清单已截断时允许补查一次 sys_lc_model_table/column，禁止臆造】\n");
            block.append("page_id=").append(page.getId()).append('\n');
            block.append("page_code=").append(nvl(page.getPageCode())).append('\n');
            block.append("page_category=").append(folder).append('\n');
            block.append("model_id=").append(page.getModelId() == null ? "" : page.getModelId()).append('\n');
            block.append("terminal_type=").append(nvl(page.getTerminalType(), "pc")).append('\n');
            block.append("vue_path=huidiandian-ui/src/views/pc/dynamic/")
                    .append(folder).append('/').append(nvl(page.getPageCode())).append(".vue\n");
            Set<String> categoryTypes = new LinkedHashSet<>();
            List<SysLcModelTable> tables = collectTables(page);
            appendTables(block, tables, categoryTypes);
            appendCategoryOptions(block, categoryTypes);
            appendFormNav(block, page, tables);
            appendRoutes(block, page, folder);
            block.append("【G2 已通过】以上白名单由平台注入；编写 Vue/SQL 时表名/字段名必须 ⊆ 本清单，")
                    .append("缺项或已截断时补查，禁止臆造。\n");
            String text = truncate(block.toString(), MAX_METADATA_CHARS);
            return new Enrichment(prompt + "\n\n" + text, folder, page.getVueSource());
        } finally {
            DynamicDataSourceContextHolder.poll();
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
                        null, null);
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
                return new Enrichment(prompt + block, folder, vueSource);
            }
            block.append("平台已将下列源码写入工作区 vue_path；只按【本次优化需求】做最小修改后覆盖写回同一文件。\n");
            if (vueSource.length() > MAX_VUE_PROMPT_CHARS) {
                block.append("源码过长未写入提示词，请直接 Read vue_path，不要搜索其它目录。\n");
                return new Enrichment(prompt + block, folder, vueSource);
            }
            block.append("\n【当前页面源码】\n```vue\n").append(vueSource).append("\n```\n");
            return new Enrichment(prompt + block, folder, vueSource);
        } catch (Exception e) {
            log.warn("轻量优化注入页面源码失败: pageId={}, pageCode={}", pageId, pageCode, e);
            return new Enrichment(prompt + "\n\n【当前页面源码缺失】读取 vue_source 失败，禁止全仓搜索。\n",
                    null, null);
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
            block.append("- （未查到模型表，需求涉及的表请补查 sys_lc_model_table）\n");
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
            // component_type 等仍用于收集 category_options，不写入 columns 行。
            line.append(column.getColumnName());
            if (StringUtils.isNotEmpty(column.getColumnComment())) {
                line.append('(').append(column.getColumnComment()).append(')');
            }
            // 收集需要预查的分类树 categoryType
            String compType = column.getComponentType();
            if (tableName != null && compType != null
                    && ("select".equals(compType) || "radio".equals(compType)
                        || "checkbox-group".equals(compType) || "cascader".equals(compType)
                        || "tree-select".equals(compType))) {
                categoryTypes.add(tableName + "_" + column.getColumnName());
            }
        }
        return line.toString();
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
            for (SysCategoryTree node : nodes) {
                if (node.getId() == null || StringUtils.isEmpty(node.getNodeName())) {
                    continue;
                }
                // 跳过根节点（parentId=0 或与分类根同名的节点通常是容器）
                if (node.getParentId() != null && node.getParentId() == 0L) {
                    continue;
                }
                if (!first) {
                    block.append(", ");
                }
                first = false;
                block.append(node.getNodeName()).append('=').append(node.getId());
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
            block.append("- （同分类暂无 route_path，跳转前需按约束 15 补查）\n");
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
                + "\n…（元数据过长已截断；被截断的表必须补查 sys_lc_model_column，禁止臆造列名）\n";
    }

    private static String nvl(String value) {
        return value == null ? "" : value;
    }

    private static String nvl(String value, String fallback) {
        return StringUtils.isEmpty(value) ? fallback : value;
    }

    /**
     * @param prompt       提交给 CLI 的完整提示词
     * @param pageCategory 工作区目录名（表名或 page_category）
     * @param vueSource    库中当前页面源码，供工作区预写入 .vue
     */
    public record Enrichment(String prompt, String pageCategory, String vueSource) {
    }
}
