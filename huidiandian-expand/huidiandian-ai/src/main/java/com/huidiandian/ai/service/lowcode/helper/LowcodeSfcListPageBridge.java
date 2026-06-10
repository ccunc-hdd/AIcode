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
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.service.ISysLcModelService;

/**
 * 通过 build-service 调用 {@code pc-list-agent.js} 为一键转换生成标准列表页 SFC。
 */
@Component
public class LowcodeSfcListPageBridge {

    private static final Logger log = LoggerFactory.getLogger(LowcodeSfcListPageBridge.class);

    @Autowired
    private LowcodeBuildServiceClient buildServiceClient;
    @Autowired
    private ISysLcModelService modelService;
    @Autowired
    private LowcodeAgentListFieldExtractor fieldExtractor;

    public LowcodeSfcListPageParts generate(SysLcPageSource source, String originalVueSource) {
        if (source == null || source.getModelId() == null) {
            return null;
        }
        SysLcModelTable table = resolveTable(source);
        if (table == null) {
            log.warn("pc-list-agent 生成跳过：未找到模型表");
            return null;
        }
        List<SysLcModelColumn> columns = modelService.selectModelColumnList(table.getId());
        if (columns == null || columns.isEmpty()) {
            log.warn("pc-list-agent 生成跳过：模型列 empty");
            return null;
        }
        JSONObject tableJson = toTableJson(table);
        JSONArray columnsJson = new JSONArray();
        for (SysLcModelColumn column : columns) {
            columnsJson.add(toColumnJson(column));
        }
        LowcodeAgentListFieldExtractor.Spec spec = fieldExtractor.extract(originalVueSource, columns);
        log.info("pc-list-agent 字段规格：tree={}, query={}, list={}",
                spec.getTreeField(), spec.getQueryFields(), spec.getListFields());
        return buildServiceClient.generateAgentListSfc(tableJson, columnsJson,
                spec.getQueryFields(), spec.getListFields(), spec.getTreeField());
    }

    private SysLcModelTable resolveTable(SysLcPageSource source) {
        if (StringUtils.isNotEmpty(source.getModelTableName())) {
            SysLcModelTable byName = modelService.getModelTableByTableName(source.getModelTableName());
            if (byName != null) {
                return byName;
            }
        }
        return modelService.getModelTableById(source.getModelId());
    }

    private JSONObject toTableJson(SysLcModelTable table) {
        JSONObject json = new JSONObject();
        json.put("id", table.getId());
        json.put("tableName", table.getTableName());
        json.put("tableComment", table.getTableComment());
        json.put("isWorkflowEnabled", table.getIsWorkflowEnabled());
        return json;
    }

    private JSONObject toColumnJson(SysLcModelColumn column) {
        JSONObject json = new JSONObject();
        json.put("columnName", column.getColumnName());
        json.put("columnComment", column.getColumnComment());
        json.put("componentType", column.getComponentType());
        json.put("columnCategory", column.getColumnCategory());
        json.put("isList", column.getIsList());
        json.put("isQuery", column.getIsQuery());
        json.put("isRequired", column.getIsRequired());
        json.put("relateType", column.getRelateType());
        json.put("relate", column.getRelate());
        return json;
    }
}
