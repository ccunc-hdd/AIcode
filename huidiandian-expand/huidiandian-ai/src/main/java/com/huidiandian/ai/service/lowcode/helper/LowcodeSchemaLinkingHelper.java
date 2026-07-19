package com.huidiandian.ai.service.lowcode.helper;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.service.ISysLcModelService;

/**
 * W2 按需 Schema linking：按 W1 mapping 表集合缩小附录 B，降低 Token 与噪声。
 * <p>
 * 仅缩小提示词上下文，不替代白名单硬校验。选表为空或构建失败时回退原 prompt。
 */
@Component
public class LowcodeSchemaLinkingHelper {

    private static final Logger log = LoggerFactory.getLogger(LowcodeSchemaLinkingHelper.class);

    @Autowired
    private ISysLcModelService modelService;

    /**
     * 用 mapping 选中表重建附录 B 字段明细；失败则原样返回。
     *
     * @return 缩小后的 prompt；未改动时返回入参
     */
    public String narrowAppendixB(String renderedPrompt, JSONObject mappingJson) {
        if (StringUtils.isEmpty(renderedPrompt) || mappingJson == null) {
            return renderedPrompt;
        }
        Set<String> tables = collectSelectedTables(mappingJson);
        if (tables.isEmpty()) {
            log.warn("Schema linking: mapping 未解析到表名，回退全量附录 B");
            return renderedPrompt;
        }
        String narrowedBody = buildColumnsText(tables);
        if (StringUtils.isEmpty(narrowedBody)) {
            log.warn("Schema linking: 选中表 {} 无法加载列元数据，回退全量附录 B", tables);
            return renderedPrompt;
        }
        String replaced = replaceAppendixBBody(renderedPrompt, narrowedBody);
        if (replaced.equals(renderedPrompt)) {
            log.warn("Schema linking: 未定位到附录 B 段落，回退全量");
            return renderedPrompt;
        }
        log.info("Schema linking: 已按 W1 规划缩小附录 B，表数={}", tables.size());
        return replaced;
    }

    /**
     * 从 mapping_json 收集物理表名（zone/components/nativeBlocks/subTables/根 tableName/fieldMappings）。
     */
    public static Set<String> collectSelectedTables(JSONObject mapping) {
        Set<String> tables = new LinkedHashSet<>();
        if (mapping == null) {
            return tables;
        }
        addTable(tables, mapping.getString("tableName"));
        collectTableNames(mapping.getJSONArray("zoneTableMappings"), tables);
        collectTableNames(mapping.getJSONArray("components"), tables);
        collectTableNames(mapping.getJSONArray("nativeBlocks"), tables);
        collectTableNames(mapping.getJSONArray("subTables"), tables);
        JSONArray fieldMappings = mapping.getJSONArray("fieldMappings");
        if (fieldMappings != null) {
            for (int i = 0; i < fieldMappings.size(); i++) {
                JSONObject item = fieldMappings.getJSONObject(i);
                if (item != null) {
                    addTable(tables, item.getString("table"));
                    addTable(tables, item.getString("tableName"));
                }
            }
        }
        return tables;
    }

    /**
     * 替换「附录 B」到下一附录（或文末）之间的正文为 newBody。
     */
    public static String replaceAppendixBBody(String prompt, String newBody) {
        if (StringUtils.isEmpty(prompt) || newBody == null) {
            return prompt;
        }
        int start = indexOfAppendix(prompt, "附录 B");
        if (start < 0) {
            start = indexOfAppendix(prompt, "附录B");
        }
        if (start < 0) {
            return prompt;
        }
        // 定位附录 B 标题行起点（含前导 #）
        int headerLineStart = prompt.lastIndexOf('\n', start);
        headerLineStart = headerLineStart < 0 ? 0 : headerLineStart + 1;
        int headerLineEnd = prompt.indexOf('\n', start);
        if (headerLineEnd < 0) {
            return prompt.substring(0, headerLineStart)
                    + "附录 B：物理字段白名单（按需）\n" + newBody;
        }
        String headerLine = prompt.substring(headerLineStart, headerLineEnd);
        int bodyStart = headerLineEnd + 1;
        int nextHeader = findNextAppendixHeader(prompt, bodyStart);
        int end = nextHeader >= 0 ? nextHeader : prompt.length();
        String body = newBody.endsWith("\n") || end >= prompt.length() ? newBody : newBody + "\n";
        return prompt.substring(0, headerLineStart) + headerLine + "\n" + body + prompt.substring(end);
    }

    /**
     * 从 from 起查找下一附录标题行（以换行后的 #*附录 开头，且不是附录 B）。
     */
    static int findNextAppendixHeader(String prompt, int from) {
        if (StringUtils.isEmpty(prompt) || from >= prompt.length()) {
            return -1;
        }
        int cursor = from;
        while (cursor < prompt.length()) {
            int lineStart = cursor;
            int lineEnd = prompt.indexOf('\n', lineStart);
            if (lineEnd < 0) {
                lineEnd = prompt.length();
            }
            String line = prompt.substring(lineStart, lineEnd).trim();
            if (line.matches("^#{0,6}\\s*附录\\s*[A-Z0-9].*")
                    && !line.matches("^#{0,6}\\s*附录\\s*B.*")
                    && !line.matches("^#{0,6}\\s*附录B.*")) {
                return lineStart;
            }
            if (lineEnd >= prompt.length()) {
                break;
            }
            cursor = lineEnd + 1;
        }
        return -1;
    }

    String buildColumnsText(Set<String> tableNames) {
        if (tableNames == null || tableNames.isEmpty() || modelService == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("（以下为按 W1 规划表缩小后的字段白名单，物理列名须逐字使用）\n");
        for (String tableName : tableNames) {
            if (StringUtils.isEmpty(tableName)) {
                continue;
            }
            SysLcModelTable query = new SysLcModelTable();
            query.setTableName(tableName);
            List<SysLcModelTable> tables = modelService.selectModelTableListWithParam(query);
            if (tables == null || tables.isEmpty()) {
                continue;
            }
            SysLcModelTable table = tables.get(0);
            if (table == null || table.getId() == null) {
                continue;
            }
            List<SysLcModelColumn> columns = modelService.selectModelColumnList(table.getId());
            if (columns == null || columns.isEmpty()) {
                continue;
            }
            String cols = columns.stream()
                    .filter(c -> c != null && StringUtils.isNotEmpty(c.getColumnName()))
                    .filter(c -> !"system".equals(c.getColumnCategory()))
                    .map(c -> {
                        String comment = StringUtils.isNotEmpty(c.getColumnComment())
                                ? c.getColumnComment() : c.getColumnName();
                        String type = StringUtils.isNotEmpty(c.getColumnType()) ? c.getColumnType() : "";
                        if (StringUtils.isNotEmpty(type)) {
                            return comment + "[" + c.getColumnName() + "," + type + "]";
                        }
                        return comment + "[" + c.getColumnName() + "]";
                    })
                    .collect(Collectors.joining("、"));
            if (cols.isEmpty()) {
                continue;
            }
            String moduleName = StringUtils.isNotEmpty(table.getModuleName())
                    ? table.getModuleName() : tableName;
            sb.append("- **").append(moduleName).append("(").append(tableName).append(")**：")
                    .append(cols).append("\n");
        }
        return sb.toString();
    }

    private static void collectTableNames(JSONArray arr, Set<String> tables) {
        if (arr == null) {
            return;
        }
        for (int i = 0; i < arr.size(); i++) {
            JSONObject item = arr.getJSONObject(i);
            if (item != null) {
                addTable(tables, item.getString("tableName"));
            }
        }
    }

    private static void addTable(Set<String> tables, String tableName) {
        if (StringUtils.isNotEmpty(tableName)) {
            tables.add(tableName.trim());
        }
    }

    private static int indexOfAppendix(String text, String marker) {
        if (StringUtils.isEmpty(text)) {
            return -1;
        }
        return text.indexOf(marker);
    }
}
