package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.huidiandian.common.utils.StringUtils;

/**
 * 步骤 1.2 产出 SQL 后，校验 SELECT 输出别名是否覆盖静态页主列表 prop。
 */
@Component
public class LowcodeSqlAliasCoverageValidator {

    @Autowired
    private LowcodeSqlHelper sqlHelper;

    @Autowired
    private LowcodeFieldMappingHelper fieldMappingHelper;

    @Autowired
    private LowcodePageFieldHelper pageFieldHelper;

    /**
     * @return 校验失败原因；通过则返回 null
     */
    public String validateListSqlCoversTableProps(String step12Result, String vueSource) {
        if (StringUtils.isEmpty(step12Result) || StringUtils.isEmpty(vueSource)) {
            return null;
        }
        Set<String> requiredProps = pageFieldHelper.extractMainListTableProps(vueSource);
        if (requiredProps.isEmpty()) {
            return null;
        }
        List<String> sqlList = sqlHelper.extractSqls(step12Result);
        if (sqlList.isEmpty()) {
            return null;
        }
        Set<String> allOutputFields = new LinkedHashSet<>();
        for (String sql : sqlList) {
            allOutputFields.addAll(fieldMappingHelper.extractSelectOutputFields(sql));
        }
        if (allOutputFields.isEmpty()) {
            return "列表 SQL 未解析到 SELECT 输出字段，无法与表格 prop 对齐：" + String.join(", ", requiredProps);
        }
        List<String> missing = new ArrayList<>();
        for (String prop : requiredProps) {
            if (matchesOutputField(prop, allOutputFields)) {
                continue;
            }
            missing.add(prop);
        }
        if (missing.isEmpty()) {
            return null;
        }
        return "列表 SQL SELECT 输出别名未覆盖以下 el-table-column prop：" + String.join(", ", missing)
                + "；当前 SQL 输出字段为：" + String.join(", ", allOutputFields)
                + "。请按步骤 1.1 的 2.2 对照表修正 AS 别名，禁止 itemCode/itemName 等语义化英文名。";
    }

    private boolean matchesOutputField(String prop, Set<String> outputFields) {
        if (outputFields.contains(prop)) {
            return true;
        }
        String camel = LowcodeVueTextUtil.toCamelCase(prop);
        return outputFields.contains(camel);
    }
}
