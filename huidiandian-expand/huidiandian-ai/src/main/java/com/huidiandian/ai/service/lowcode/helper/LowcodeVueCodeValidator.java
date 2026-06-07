package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * Vue 代码静态校验辅助类
 * @author huidiandian
 */
@Component
public class LowcodeVueCodeValidator {

    @Autowired
    private LowcodeFieldMappingHelper fieldMappingHelper;
    @Autowired
    private LowcodePageContextHelper pageContextHelper;
    @Autowired
    private LowcodeDataServiceHelper dataServiceHelper;

    public String validateGeneratedVue(String vueCode, List<SysLcDataService> services,
            Map<String, String> fieldMapping, SysLcPageSource source, String originalVueSource) {
        if (StringUtils.isEmpty(vueCode)) {
            return "Vue 源码为空";
        }
        if (!vueCode.contains("<template") || !vueCode.contains("<script")) {
            return "Vue 源码缺少 <template> 或 <script setup> 区块";
        }
        int scriptSetupCount = LowcodeVueTextUtil.countOccurrences(vueCode.toLowerCase(), "<script setup");
        if (scriptSetupCount > 1) {
            return "Vue 源码存在 " + scriptSetupCount + " 个 <script setup> 区块，只能有一个";
        }
        if (Pattern.compile("res\\.code\\s*===\\s*0\\b").matcher(vueCode).find()
                || Pattern.compile("res\\.code\\s*==\\s*0\\b").matcher(vueCode).find()) {
            return "接口成功码应使用 res.code === 200，检测到 res.code === 0";
        }

        boolean usesDataService = vueCode.contains("/api/lc/data-service/");
        if (usesDataService) {
            // 拦截 res.data 直接为数组时仍用 records/list 取值的写法
            if (Pattern.compile("\\(res\\.data\\.records\\s*\\|\\|\\s*res\\.data\\.list\\s*\\|\\|\\s*\\[\\]\\)")
                    .matcher(vueCode).find()
                    && !vueCode.contains("Array.isArray(res.data)")) {
                return "数据服务列表解析错误：res.data 可能直接为数组，禁止使用 (res.data.records || res.data.list || [])，"
                        + "应写 Array.isArray(res.data) ? res.data : (res.rows || (res.data && (res.data.records || res.data.list)) || [])";
            }
            if (Pattern.compile("(tableData|dataList)\\.value\\s*=\\s*res\\.data\\.records").matcher(vueCode).find()) {
                return "列表赋值错误：禁止 tableData.value = res.data.records，应兼容 res.data 直接为数组的形态";
            }
            // 检测臆造的 Mock 字段映射（接口返回 camelCase 别名但表格 prop 为 snake_case 时未做转换）
            String fieldMismatch = detectDataServiceFieldMismatch(vueCode, services, fieldMapping);
            if (StringUtils.isNotEmpty(fieldMismatch)) {
                return fieldMismatch;
            }
        }

        if (vueCode.contains("router.push") && vueCode.contains("formPagePath")
                && !vueCode.contains("openFormDialog") && !vueCode.contains("openDialog")) {
            return "列表页跳转表单应使用 openDialog/openFormDialog 弹窗，检测到 router.push(formPagePath)";
        }
        if (pageContextHelper.isDetailOrFormPage(source, originalVueSource)) {
            if (!vueCode.contains("recordId")) {
                return "详情/表单页缺少 recordId（需兼容 dynamic-renderer 传入的 props.id 与路由 query.id）";
            }
            if (!vueCode.contains("getDetail") && !vueCode.contains("loadDetail")) {
                return "详情/表单页缺少 getDetail() 或 loadDetail() 方法用于加载初始化数据";
            }
            if (!vueCode.contains("defineProps") && !vueCode.contains("props.id")) {
                return "详情/表单页缺少 defineProps({ id, mode })，无法在弹窗模式下接收列表页传入的主键";
            }
            if (!vueCode.contains("watch(() => [recordId.value") && !vueCode.contains("watch(recordId")) {
                return "详情/表单页缺少 watch(recordId) 监听，弹窗复开时无法重新加载数据";
            }
            if (vueCode.contains("route.query.id") && !vueCode.contains("recordId.value")) {
                return "详情/表单页 getDetail 仍仅使用 route.query.id，未兼容 props.id（弹窗模式无效）";
            }
        }
        return LowcodeAgentConstants.VUE_VALIDATE_SUCCESS;
    }

    /**
     * 检测表格列 prop 与列表数据服务 SELECT 返回字段是否匹配
     */

    public String detectDataServiceFieldMismatch(String vueCode, List<SysLcDataService> services,
            Map<String, String> fieldMapping) {
        Set<String> tableProps = new LinkedHashSet<>();
        Pattern propPattern = Pattern.compile("<el-table-column[^>]+prop=\"([^\"]+)\"");
        Matcher propMatcher = propPattern.matcher(vueCode);
        while (propMatcher.find()) {
            String prop = propMatcher.group(1);
            if (!"id".equals(prop) && !prop.endsWith("_action")) {
                tableProps.add(prop);
            }
        }
        if (tableProps.isEmpty()) {
            return null;
        }

        SysLcDataService listService = dataServiceHelper.findListDataService(services);
        if (listService == null || StringUtils.isEmpty(listService.getCustomSql())) {
            return null;
        }
        Set<String> serviceFields = fieldMappingHelper.extractSelectOutputFields(listService.getCustomSql());
        if (serviceFields.isEmpty()) {
            return null;
        }

        Map<String, String> propToServiceField = fieldMappingHelper.buildPropToServiceFieldMapping(fieldMapping, listService);
        boolean hasRowMapping = hasListRowMapping(vueCode);
        List<String> unmatched = new ArrayList<>();
        for (String prop : tableProps) {
            if (serviceFields.contains(prop)) {
                continue;
            }
            String camelProp = LowcodeVueTextUtil.toCamelCase(prop);
            if (serviceFields.contains(camelProp)) {
                if (!hasRowMapping && !prop.equals(camelProp)) {
                    unmatched.add(prop + "(表格) vs " + camelProp + "(接口)");
                }
                continue;
            }
            String mappedServiceField = propToServiceField.get(prop);
            if (StringUtils.isEmpty(mappedServiceField)) {
                String physical = fieldMappingHelper.resolvePhysicalColumnName(prop, fieldMapping);
                mappedServiceField = propToServiceField.get(physical);
            }
            if (StringUtils.isNotEmpty(mappedServiceField)) {
                if (!hasRowMapping && !prop.equals(mappedServiceField) && !camelProp.equals(mappedServiceField)) {
                    unmatched.add(prop + "(表格) vs " + mappedServiceField + "(接口)");
                }
                continue;
            }
            if (!hasRowMapping) {
                unmatched.add(prop);
            }
        }
        if (!unmatched.isEmpty()) {
            return "表格列与数据服务返回字段不匹配（缺少 mapListRowFields 或 rows.map 转换）："
                    + String.join(", ", unmatched)
                    + "；接口字段为：" + String.join(", ", serviceFields);
        }
        return null;
    }

    /**
     * 是否已编写列表行字段映射（静态校验与自动注入对齐）
     */

    public boolean hasListRowMapping(String vueCode) {
        if (StringUtils.isEmpty(vueCode)) {
            return false;
        }
        if (vueCode.contains("mapListRowFields")) {
            return true;
        }
        return Pattern.compile("(?:dataList|tableData|detailList|selectableDetailList)\\.value\\s*=\\s*[^;]*\\.map\\s*\\(")
                .matcher(vueCode).find()
                || Pattern.compile("\\b(?:const\\s+)?(?:rows|list)\\s*=\\s*[^;]*\\.map\\s*\\(").matcher(vueCode).find();
    }

}