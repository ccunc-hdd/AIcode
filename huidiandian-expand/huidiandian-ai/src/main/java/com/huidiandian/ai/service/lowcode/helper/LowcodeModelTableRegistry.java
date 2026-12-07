package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.huidiandian.ai.domain.vo.AgentConvertReqVo;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.service.ISysLcModelService;

/**
 * 从 sys_lc_model_table 加载已注册物理表，供 SQL 校验与 Prompt 增强共用，避免 Bean 循环依赖。
 */
@Component
public class LowcodeModelTableRegistry {

    @Autowired
    private ISysLcModelService modelService;

    @Autowired
    private LowcodeModelScopeHelper modelScopeHelper;

    /**
     * 从 sys_lc_model_table 加载已注册物理表名（优先当前子系统 pageCategory，无结果时回退全库）。
     */
    public Set<String> loadRegisteredTableNames(SysLcPageSource source, AgentConvertReqVo vo) {
        Set<String> names = new LinkedHashSet<>();
        for (SysLcModelTable table : loadRegisteredModelTables(source, vo)) {
            if (table != null && StringUtils.isNotEmpty(table.getTableName())) {
                names.add(table.getTableName());
            }
        }
        return names;
    }

    /**
     * 从 sys_lc_model_table 加载已注册模型表（优先当前子系统，与附录 B {@code target_node_modules_tableNames} 同源）。
     */
    public List<SysLcModelTable> loadRegisteredModelTables(SysLcPageSource source, AgentConvertReqVo vo) {
        return modelScopeHelper.loadScopedModelTables(source, vo);
    }

    /**
     * 判断物理表是否已在 sys_lc_model_table 注册（按表名精确匹配）。
     */
    public boolean isRegisteredModelTable(String tableName) {
        if (StringUtils.isEmpty(tableName) || modelService == null) {
            return false;
        }
        SysLcModelTable query = new SysLcModelTable();
        query.setTableName(tableName);
        List<SysLcModelTable> tables = modelService.selectModelTableListWithParam(query);
        return tables != null && !tables.isEmpty();
    }

    /**
     * 从 sys_lc_model_column 加载指定表的物理列名（严格模式，不含臆造系统列）。
     */
    public Set<String> loadTableColumnsByName(String tableName) {
        if (StringUtils.isEmpty(tableName) || modelService == null) {
            return Set.of();
        }
        SysLcModelTable query = new SysLcModelTable();
        query.setTableName(tableName);
        List<SysLcModelTable> tables = modelService.selectModelTableListWithParam(query);
        if (tables == null || tables.isEmpty()) {
            return Set.of();
        }
        Set<String> columns = new LinkedHashSet<>();
        for (SysLcModelTable table : tables) {
            if (table == null || table.getId() == null) {
                continue;
            }
            List<SysLcModelColumn> modelColumns = modelService.selectModelColumnList(table.getId());
            if (modelColumns == null) {
                continue;
            }
            for (SysLcModelColumn column : modelColumns) {
                if (column != null && StringUtils.isNotEmpty(column.getColumnName())) {
                    columns.add(column.getColumnName());
                }
            }
        }
        return columns;
    }

    /**
     * 格式化列名提示（用于 LLM 自纠错反馈）。
     */
    public String formatColumnHint(Set<String> columns, int limit) {
        if (columns == null || columns.isEmpty()) {
            return "（无）";
        }
        List<String> sorted = new ArrayList<>(columns);
        sorted.sort(String::compareTo);
        int max = Math.min(limit, sorted.size());
        String joined = String.join(", ", sorted.subList(0, max));
        if (sorted.size() > max) {
            joined += " …";
        }
        return joined;
    }
}
