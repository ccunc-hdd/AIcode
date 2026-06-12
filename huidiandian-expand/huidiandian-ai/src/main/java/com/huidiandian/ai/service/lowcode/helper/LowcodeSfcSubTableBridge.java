package com.huidiandian.ai.service.lowcode.helper;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;

/**
 * 表单页内嵌子表：调用 build-service / pc-list.js 子表 SFC 生成 Template/Script 片段。
 */
@Component
public class LowcodeSfcSubTableBridge {

    private static final Logger log = LoggerFactory.getLogger(LowcodeSfcSubTableBridge.class);

    @Autowired
    private LowcodeBuildServiceClient buildServiceClient;

    @Autowired
    private LowcodeSfcListGenerator listGenerator;

    /**
     * 生成子表列表 Template 内联片段（toolbar + el-table + pagination）。
     */
    public String buildSubTableTemplate(SysLcModelTable table, List<SysLcModelColumn> columns, String varPrefix) {
        LowcodeSfcListPageParts parts = generateSubTableParts(table, columns);
        if (parts != null && StringUtils.isNotEmpty(parts.getTemplate())) {
            String inner = LowcodeVueTextUtil.extractVueBlock(parts.getTemplate(), "template");
            if (StringUtils.isNotEmpty(inner)) {
                log.info("子表 Template 由 pc-list.js 生成，table={}", table.getTableName());
                return inner.trim();
            }
        }
        return listGenerator.buildSubTableBlock(table, columns, varPrefix);
    }

    /**
     * 生成子表 Script 片段（无 script 标签），供平台 CRUD 块合并。
     */
    public String buildSubTableScript(SysLcModelTable table, List<SysLcModelColumn> columns) {
        LowcodeSfcListPageParts parts = generateSubTableParts(table, columns);
        if (parts == null || StringUtils.isEmpty(parts.getScript())) {
            return "";
        }
        String script = parts.getScript();
        if (script.contains("<script")) {
            script = LowcodeVueTextUtil.extractVueBlock(script, "script");
        }
        return StringUtils.defaultString(script).trim();
    }

    private LowcodeSfcListPageParts generateSubTableParts(SysLcModelTable table, List<SysLcModelColumn> columns) {
        if (table == null || columns == null || columns.isEmpty()) {
            return null;
        }
        JSONObject tableJson = new JSONObject();
        tableJson.put("id", table.getId());
        tableJson.put("tableName", table.getTableName());
        tableJson.put("tableComment", table.getTableComment());
        tableJson.put("isWorkflowEnabled", table.getIsWorkflowEnabled());
        JSONArray columnsJson = new JSONArray();
        for (SysLcModelColumn column : columns) {
            JSONObject col = new JSONObject();
            col.put("columnName", column.getColumnName());
            col.put("columnComment", column.getColumnComment());
            col.put("componentType", column.getComponentType());
            col.put("columnCategory", column.getColumnCategory());
            col.put("isList", column.getIsList());
            col.put("isQuery", column.getIsQuery());
            col.put("isRequired", column.getIsRequired());
            col.put("relateType", column.getRelateType());
            col.put("relate", column.getRelate());
            columnsJson.add(col);
        }
        return buildServiceClient.generateSubTableListSfc(tableJson, columnsJson);
    }
}
