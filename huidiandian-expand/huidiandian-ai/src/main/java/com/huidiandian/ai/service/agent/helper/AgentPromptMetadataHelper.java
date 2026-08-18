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

    static final int MAX_METADATA_CHARS = 8000;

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
     * @return prompt 可能已追加元数据；pageCategory 供工作区按需复制
     */
    public Enrichment enrich(String skillCode, String appKey, Long pageId, String pageCode, String prompt) {
        if (!SKILL_ONLINE_WRITE.equals(skillCode) || StringUtils.isEmpty(prompt)) {
            return new Enrichment(prompt, null);
        }
        if (prompt.contains("【元数据已注入")) {
            return new Enrichment(prompt, extractFolderHint(prompt));
        }
        try {
            return doEnrich(appKey, pageId, pageCode, prompt);
        } catch (Exception e) {
            log.warn("预注入元数据失败，Agent 将自行查库: pageId={}, pageCode={}", pageId, pageCode, e);
            return new Enrichment(prompt + "\n\n【元数据已注入失败】请按 G2 自行查询 sys_lc_model_table / column。\n",
                    null);
        }
    }

    Enrichment doEnrich(String appKey, Long pageId, String pageCode, String prompt) {
        String dsKey = AgentSnapshotHelper.resolveDataSourceKey(appKey);
        try {
            DynamicDataSourceContextHolder.push(dsKey);
            SysLcPageSource page = pageId != null ? pageSourceMapper.selectByIdLite(pageId) : null;
            if (page == null && StringUtils.isNotEmpty(pageCode)) {
                page = pageSourceMapper.selectByPageCode(pageCode);
            }
            if (page == null) {
                return new Enrichment(prompt + "\n\n【元数据已注入失败】未找到页面记录，请按 G2 自行查库。\n",
                        null);
            }
            String folder = folderName(page);
            StringBuilder block = new StringBuilder();
            block.append("【元数据已注入 — 禁止再查库确认字段；仅当需求表不在下列清单时才允许补查一次】\n");
            block.append("page_id=").append(page.getId()).append('\n');
            block.append("page_code=").append(nvl(page.getPageCode())).append('\n');
            block.append("page_category=").append(folder).append('\n');
            block.append("model_id=").append(page.getModelId() == null ? "" : page.getModelId()).append('\n');
            block.append("terminal_type=").append(nvl(page.getTerminalType(), "pc")).append('\n');
            block.append("vue_path=huidiandian-ui/src/views/pc/dynamic/")
                    .append(folder).append('/').append(nvl(page.getPageCode())).append(".vue\n");
            Set<String> categoryTypes = new LinkedHashSet<>();
            appendTables(block, page, categoryTypes);
            appendCategoryOptions(block, categoryTypes);
            appendRoutes(block, page, folder);
            block.append("【G2 已通过】以上白名单由平台注入，编写 Vue 时表名/字段名必须来自此清单。\n");
            String text = truncate(block.toString(), MAX_METADATA_CHARS);
            return new Enrichment(prompt + "\n\n" + text, folder);
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }

    private void appendTables(StringBuilder block, SysLcPageSource page, Set<String> categoryTypes) {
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
        block.append("tables:\n");
        categoryTypes.clear();
        if (tables.isEmpty()) {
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
            // 格式: column_name(注释):component_type:column_type[relate→relate_type]
            line.append(column.getColumnName());
            if (StringUtils.isNotEmpty(column.getColumnComment())) {
                line.append('(').append(column.getColumnComment()).append(')');
            }
            if (StringUtils.isNotEmpty(column.getComponentType())) {
                line.append(':').append(column.getComponentType());
            }
            if (StringUtils.isNotEmpty(column.getColumnType())) {
                line.append(':').append(column.getColumnType());
            }
            if (StringUtils.isNotEmpty(column.getRelate())) {
                line.append("[→").append(column.getRelate());
                if (StringUtils.isNotEmpty(column.getRelateType())) {
                    line.append(':').append(column.getRelateType());
                }
                line.append(']');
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
        if (page.getPageCategory() != null) {
            return String.valueOf(page.getPageCategory());
        }
        if (StringUtils.isNotEmpty(page.getModelTableName())) {
            return page.getModelTableName();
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

    private static String truncate(String text, int max) {
        if (text == null || text.length() <= max) {
            return text;
        }
        return text.substring(0, max) + "\n…（元数据过长已截断）\n";
    }

    private static String nvl(String value) {
        return value == null ? "" : value;
    }

    private static String nvl(String value, String fallback) {
        return StringUtils.isEmpty(value) ? fallback : value;
    }

    /**
     * @param prompt       提交给 CLI 的完整提示词
     * @param pageCategory 工作区目录名（page_category 或表名）
     */
    public record Enrichment(String prompt, String pageCategory) {
    }
}
