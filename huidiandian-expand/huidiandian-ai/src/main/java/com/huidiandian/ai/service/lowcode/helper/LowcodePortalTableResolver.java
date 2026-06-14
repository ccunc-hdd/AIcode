package com.huidiandian.ai.service.lowcode.helper;

import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Component;

import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcModelTable;

/**
 * 工作门户页：将 AI 臆造的物理表名映射到分类下已注册的真实表。
 */
@Component
public class LowcodePortalTableResolver {

    /**
     * 在分类模型表范围内解析可用物理表名；无法解析时返回原值。
     */
    public String resolveRegisteredTableName(String requestedTable, String descHint, List<SysLcModelTable> scopedTables) {
        if (StringUtils.isEmpty(requestedTable) || scopedTables == null || scopedTables.isEmpty()) {
            return requestedTable;
        }
        for (SysLcModelTable table : scopedTables) {
            if (table != null && requestedTable.equals(table.getTableName())) {
                return requestedTable;
            }
        }
        String combined = (requestedTable + " " + StringUtils.defaultString(descHint)).toLowerCase(Locale.ROOT);
        SysLcModelTable matched = matchByKeyword(combined, scopedTables);
        if (matched != null) {
            return matched.getTableName();
        }
        return requestedTable;
    }

    private SysLcModelTable matchByKeyword(String combined, List<SysLcModelTable> scopedTables) {
        if (containsAny(combined, "party_member", "party member", "人员", "党员")) {
            SysLcModelTable hit = findByTableSuffix(scopedTables, "ryxx");
            if (hit != null) {
                return hit;
            }
            return findByComment(scopedTables, "人员", "党员");
        }
        if (containsAny(combined, "application", "申请", "rdsq")) {
            SysLcModelTable hit = findByTableSuffix(scopedTables, "rdsq");
            if (hit != null) {
                return hit;
            }
            return findByComment(scopedTables, "申请");
        }
        if (containsAny(combined, "workflow_task", "todo", "待办", "任务")) {
            SysLcModelTable hit = findByTableSuffix(scopedTables, "todo");
            if (hit != null) {
                return hit;
            }
            hit = findByTableSuffix(scopedTables, "db");
            if (hit != null) {
                return hit;
            }
            return findByComment(scopedTables, "待办", "任务");
        }
        if (containsAny(combined, "party_talk", "talk_record", "谈话")) {
            SysLcModelTable hit = findByTableSuffix(scopedTables, "th");
            if (hit != null) {
                return hit;
            }
            return findByComment(scopedTables, "谈话");
        }
        return null;
    }

    private SysLcModelTable findByTableSuffix(List<SysLcModelTable> scopedTables, String suffix) {
        for (SysLcModelTable table : scopedTables) {
            if (table == null || StringUtils.isEmpty(table.getTableName())) {
                continue;
            }
            if (table.getTableName().toLowerCase(Locale.ROOT).contains(suffix.toLowerCase(Locale.ROOT))) {
                return table;
            }
        }
        return null;
    }

    private SysLcModelTable findByComment(List<SysLcModelTable> scopedTables, String... keywords) {
        for (SysLcModelTable table : scopedTables) {
            if (table == null || StringUtils.isEmpty(table.getTableComment())) {
                continue;
            }
            String comment = table.getTableComment();
            for (String keyword : keywords) {
                if (comment.contains(keyword)) {
                    return table;
                }
            }
        }
        return null;
    }

    private boolean containsAny(String text, String... parts) {
        for (String part : parts) {
            if (text.contains(part.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }
}
