package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.vo.SysLcModelColumnSimpleVo;
import com.huidiandian.lowcode.service.ISysLcModelService;

/**
 * 解包前按页面主表名加载静态列定义，供 unpack 引擎写死进解包后源码，
 * 并附带关联字段清单以便 tabs 下按子表拆面板、展开 form/list 字段。
 *
 * <p>relateFields 为编排期全量（不过滤 view）；运行时 tab 显隐仍走 getRelateFields。
 */
@Component
public class LowcodeUnpackMetadataHelper {

    private static final Logger log = LoggerFactory.getLogger(LowcodeUnpackMetadataHelper.class);

    /** 解包后源码：__unpackNormalizeProp("tableName", 'lc_xxx') */
    private static final Pattern UNPACK_TABLE_LITERAL = Pattern.compile(
            "__unpackNormalizeProp\\(\\s*[\"']tableName[\"']\\s*,\\s*[\"']([\\w]+)[\"']\\s*\\)");

    /** 解包前：&lt;lc-relate-form-list table-name="lc_xxx" */
    private static final Pattern RELATE_TAG_TABLE = Pattern.compile(
            "<lc-relate-form-list\\b[^>]*\\btable-name\\s*=\\s*[\"']([\\w]+)[\"']",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    /** 解包前：&lt;lc-form table-name="lc_xxx" */
    private static final Pattern FORM_TAG_TABLE = Pattern.compile(
            "<lc-form\\b[^>]*\\btable-name\\s*=\\s*[\"']([\\w]+)[\"']",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    @Autowired
    private ISysLcModelService modelService;

    /**
     * 解析解包用主表名：优先页面源上的 modelTableName，否则从 Vue 源码字面量回退。
     */
    public String resolveMainTableName(String modelTableName, String vueSource) {
        if (StringUtils.isNotEmpty(modelTableName)) {
            return modelTableName;
        }
        if (StringUtils.isEmpty(vueSource)) {
            return null;
        }
        Matcher m = UNPACK_TABLE_LITERAL.matcher(vueSource);
        if (m.find()) {
            return m.group(1);
        }
        m = RELATE_TAG_TABLE.matcher(vueSource);
        if (m.find()) {
            return m.group(1);
        }
        m = FORM_TAG_TABLE.matcher(vueSource);
        if (m.find()) {
            return m.group(1);
        }
        return null;
    }

    /**
     * 按主表名构建静态列元数据（含关联子表列与 relateFields）。
     *
     * @param mainTableName 页面主表名
     * @return {@code { mainTableName, columns: { table: [...] }, relateFields: [...] }}
     */
    public JSONObject buildTableMetadata(String mainTableName) {
        JSONObject result = new JSONObject();
        JSONObject columns = new JSONObject();
        JSONArray relateFields = new JSONArray();
        if (StringUtils.isNotEmpty(mainTableName)) {
            List<SysLcModelColumnSimpleVo> mainCols = modelService.selectBusinessColumnSimpleList(mainTableName);
            if (mainCols != null && !mainCols.isEmpty()) {
                columns.put(mainTableName, mainCols);
                for (SysLcModelColumnSimpleVo col : mainCols) {
                    if (!isRelateDetailColumn(col)) {
                        continue;
                    }
                    String relateTable = col.getRelate();
                    List<SysLcModelColumnSimpleVo> subCols = modelService.selectBusinessColumnSimpleList(relateTable);
                    if (subCols == null) {
                        subCols = new ArrayList<>();
                    }
                    if (!subCols.isEmpty() && !columns.containsKey(relateTable)) {
                        columns.put(relateTable, subCols);
                    }
                    JSONObject rf = new JSONObject();
                    rf.put("columnName", col.getColumnName());
                    rf.put("columnComment", col.getColumnComment());
                    rf.put("relate", relateTable);
                    rf.put("relateType", col.getRelateType());
                    rf.put("selectLimit", col.getSelectLimit());
                    rf.put("componentType", col.getComponentType());
                    rf.put("sortOrder", col.getSortOrder());
                    rf.put("subColumns", subCols);
                    relateFields.add(rf);
                }
            } else {
                log.warn("解包元数据：主表 {} 业务列为空，静态展开将无法生效", mainTableName);
            }
            result.put("mainTableName", mainTableName);
        } else {
            log.warn("解包元数据：主表名为空，无法构建 columns/relateFields");
        }
        result.put("columns", columns);
        result.put("relateFields", relateFields);
        log.info("解包元数据：main={} columnTables={} relateFields={}",
                mainTableName, columns.size(), relateFields.size());
        return result;
    }

    /**
     * 关联明细列：有 relate 且详情可见；componentType 兼容 input-relate / related 等。
     */
    private boolean isRelateDetailColumn(SysLcModelColumnSimpleVo col) {
        if (col == null || StringUtils.isEmpty(col.getRelate())) {
            return false;
        }
        if (col.getIsDetail() == null || col.getIsDetail() != 1) {
            return false;
        }
        String ct = col.getComponentType();
        if (StringUtils.isEmpty(ct)) {
            return true;
        }
        return "input-relate".equals(ct)
                || "related".equals(ct)
                || "input-realte".equals(ct)
                || ct.contains("relate");
    }
}
