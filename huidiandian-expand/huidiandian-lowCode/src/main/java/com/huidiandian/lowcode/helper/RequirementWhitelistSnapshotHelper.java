package com.huidiandian.lowcode.helper;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.huidiandian.system.domain.SysCategoryTree;
import com.huidiandian.system.mapper.SysCategoryTreeMapper;

/**
 * 需求理解拆分保存时，根据「相关数据表」等平台确定性生成字段白名单快照并追加到文本末尾。
 *
 * @author huidiandian
 */
@Component
public class RequirementWhitelistSnapshotHelper {

    public static final String SNAPSHOT_BEGIN = "===字段白名单快照开始===";

    public static final String SNAPSHOT_END = "===字段白名单快照结束===";

    private static final String SNAPSHOT_HINT = "（以下由平台根据「相关数据表」自动生成，请勿手改）";

    private static final Pattern REQUIREMENT_TABLE_LINE =
            Pattern.compile("相关数据表[：:]\\s*([^\\n]+)");

    private static final Pattern DYNAMIC_ROUTE_TABLE =
            Pattern.compile("/dynamic/([a-z][a-z0-9_]*)/");

    private static final int MAX_TABLES = 20;

    private static final Logger log = LoggerFactory.getLogger(RequirementWhitelistSnapshotHelper.class);

    @Autowired
    private ISysLcModelService modelService;

    @Autowired(required = false)
    private SysCategoryTreeMapper categoryTreeMapper;

    @Autowired(required = false)
    private JdbcTemplate jdbcTemplate;

    /**
     * 保存页面时刷新需求理解拆分末尾的白名单快照。
     */
    public void refreshSnapshotOnSave(SysLcPageSource source) {
        if (source == null || StringUtils.isEmpty(source.getRequirementUnderstanding())) {
            return;
        }
        String human = stripSnapshot(source.getRequirementUnderstanding()).trim();
        if (human.isEmpty()) {
            return;
        }
        source.setRequirementUnderstanding(attachSnapshot(source, human));
    }

    /**
     * 去掉末尾快照块，保留人可编辑的需求理解正文。
     */
    public static String stripSnapshot(String text) {
        if (StringUtils.isEmpty(text)) {
            return "";
        }
        int begin = text.indexOf(SNAPSHOT_BEGIN);
        if (begin < 0) {
            return text;
        }
        return text.substring(0, begin).trim();
    }

    /**
     * 提取快照正文（含 tables / category_options 行，不含起止标记）。
     */
    public static String extractSnapshot(String text) {
        if (StringUtils.isEmpty(text)) {
            return "";
        }
        int begin = text.indexOf(SNAPSHOT_BEGIN);
        int end = text.indexOf(SNAPSHOT_END);
        if (begin < 0 || end <= begin) {
            return "";
        }
        return text.substring(begin + SNAPSHOT_BEGIN.length(), end).trim();
    }

    public static boolean hasSnapshot(String text) {
        return StringUtils.isNotEmpty(text)
                && text.contains(SNAPSHOT_BEGIN)
                && text.contains(SNAPSHOT_END);
    }

    public String attachSnapshot(SysLcPageSource page, String humanRequirement) {
        String body = buildSnapshotBody(page, humanRequirement);
        if (StringUtils.isEmpty(body)) {
            return humanRequirement.trim();
        }
        return humanRequirement.trim()
                + "\n\n"
                + SNAPSHOT_BEGIN + "\n"
                + SNAPSHOT_HINT + "\n"
                + body + "\n"
                + SNAPSHOT_END;
    }

    String buildSnapshotBody(SysLcPageSource page, String humanRequirement) {
        Set<String> categoryTypes = new LinkedHashSet<>();
        StringBuilder block = new StringBuilder();
        block.append("generated_at=").append(Instant.now()).append('\n');
        block.append("tables:\n");
        List<SysLcModelTable> tables = resolveTables(page, humanRequirement);
        if (tables.isEmpty()) {
            block.append("- （需求未解析到相关数据表）\n");
        } else {
            int count = 0;
            for (SysLcModelTable table : tables) {
                if (table == null || StringUtils.isEmpty(table.getTableName())) {
                    continue;
                }
                if (count >= MAX_TABLES) {
                    block.append("- …其余表已截断\n");
                    break;
                }
                count++;
                appendModelTableLine(block, table, categoryTypes);
            }
            appendPhysicalSystemTableLines(block, tables, humanRequirement);
        }
        appendCategoryOptions(block, categoryTypes);
        return block.toString().trim();
    }

    private List<SysLcModelTable> resolveTables(SysLcPageSource page, String humanRequirement) {
        List<SysLcModelTable> tables = new ArrayList<>();
        if (page != null) {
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
        }
        mergeRequirementTables(tables, humanRequirement);
        return tables;
    }

    private void mergeRequirementTables(List<SysLcModelTable> tables, String humanRequirement) {
        Set<String> seen = new LinkedHashSet<>();
        for (SysLcModelTable table : tables) {
            if (table != null && StringUtils.isNotEmpty(table.getTableName())) {
                seen.add(table.getTableName());
            }
        }
        for (String tableName : parseTablesFromPrompt(humanRequirement)) {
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

    private void appendModelTableLine(StringBuilder block, SysLcModelTable table, Set<String> categoryTypes) {
        block.append("- ").append(table.getTableName());
        if (StringUtils.isNotEmpty(table.getTableComment())) {
            block.append(" (").append(table.getTableComment()).append(')');
        }
        block.append(" id=").append(table.getId()).append(" columns: ");
        block.append(formatColumns(table.getId(), table.getTableName(), categoryTypes)).append('\n');
    }

    /**
     * 无快照时兜底：将需求提到但未注册模型表的物理表列写入 tables 段。
     */
    public void appendPhysicalSystemTablesTo(StringBuilder block, List<SysLcModelTable> modelTables,
                                             String humanRequirement) {
        appendPhysicalSystemTableLines(block, modelTables, humanRequirement);
    }

    private void appendPhysicalSystemTableLines(StringBuilder block, List<SysLcModelTable> modelTables,
                                                String humanRequirement) {
        Set<String> seen = new LinkedHashSet<>();
        if (modelTables != null) {
            for (SysLcModelTable table : modelTables) {
                if (table != null && StringUtils.isNotEmpty(table.getTableName())) {
                    seen.add(table.getTableName());
                }
            }
        }
        for (String tableName : parseTablesFromPrompt(humanRequirement)) {
            if (seen.contains(tableName)) {
                continue;
            }
            String columns = loadPhysicalColumnLine(tableName);
            if (StringUtils.isEmpty(columns)) {
                continue;
            }
            block.append("- ").append(tableName).append(" (物理表) columns: ")
                    .append(columns).append('\n');
            seen.add(tableName);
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
        for (SysLcModelColumn column : columns) {
            if (column == null || StringUtils.isEmpty(column.getColumnName())) {
                continue;
            }
            if (line.length() > 0) {
                line.append(", ");
            }
            line.append(column.getColumnName());
            if (StringUtils.isNotEmpty(column.getColumnComment())) {
                line.append('(').append(column.getColumnComment()).append(')');
            }
            String compType = column.getComponentType();
            // 自动编写字段（富文本/相关字段）行内标注，供 CLI Agent 生成 <AutoWrite>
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

    private String loadPhysicalColumnLine(String tableName) {
        if (jdbcTemplate == null || StringUtils.isEmpty(tableName)) {
            return "";
        }
        try {
            List<String> rows = jdbcTemplate.query(
                    "SELECT column_name, IFNULL(column_comment, '') FROM information_schema.columns "
                            + "WHERE table_schema = DATABASE() AND table_name = ? "
                            + "ORDER BY ordinal_position",
                    (rs, rowNum) -> {
                        String comment = rs.getString(2);
                        String col = rs.getString(1);
                        if (StringUtils.isEmpty(comment)) {
                            return col;
                        }
                        return col + '(' + comment + ')';
                    },
                    tableName);
            if (rows == null || rows.isEmpty()) {
                return "";
            }
            return String.join(", ", rows);
        } catch (Exception e) {
            log.warn("读取物理表列失败: table={}", tableName, e);
            return "";
        }
    }

    /**
     * 从需求文本解析表名：「相关数据表」行 + /dynamic/{表}/ 路径。
     */
    public static Set<String> parseTablesFromPrompt(String prompt) {
        Set<String> tables = new LinkedHashSet<>();
        if (StringUtils.isEmpty(prompt)) {
            return tables;
        }
        Matcher lineMatcher = REQUIREMENT_TABLE_LINE.matcher(prompt);
        while (lineMatcher.find()) {
            for (String part : lineMatcher.group(1).split("[、,，\\s]+")) {
                String name = part.trim();
                if (isValidTableName(name)) {
                    tables.add(name);
                }
            }
        }
        Matcher routeMatcher = DYNAMIC_ROUTE_TABLE.matcher(prompt);
        while (routeMatcher.find()) {
            String name = routeMatcher.group(1);
            if (!"form".equals(name) && !"list".equals(name) && isValidTableName(name)) {
                tables.add(name);
            }
        }
        return tables;
    }

    public static boolean isValidTableName(String name) {
        return name != null && name.matches("[a-z][a-z0-9_]*");
    }
}
