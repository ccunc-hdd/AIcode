package com.huidiandian.lowcode.helper;

import com.huidiandian.common.utils.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 低代码套件表名及属性安全替换辅助工具类
 * 遵循《阿里巴巴 Java 开发手册》规范
 *
 * @author antigravity
 */
public class SuiteNameHelper {

    /** 与 sys_menu.menu_name 字段及 SysMenu 校验规则一致 */
    public static final int MENU_NAME_MAX_LENGTH = 50;

    /**
     * 截断菜单名称至数据库允许长度，避免套件安装/发布时 menu_name 超长失败。
     */
    public static String truncateMenuName(String menuName) {
        if (StringUtils.isEmpty(menuName) || menuName.length() <= MENU_NAME_MAX_LENGTH) {
            return menuName;
        }
        return menuName.substring(0, MENU_NAME_MAX_LENGTH);
    }

    /**
     * 安全地替换文本中的表名，防止重叠/双重替换 bug。
     * 按 Key 长度降序排序，确保长表名优先被处理，防止子串冲突。
     *
     * @param source           源文本内容
     * @param tableNameMapping 旧表名到新表名的映射 Map
     * @return 替换后的安全文本
     */
    public static String safeReplaceTableNames(String source, Map<String, String> tableNameMapping) {
        if (StringUtils.isEmpty(source) || tableNameMapping == null || tableNameMapping.isEmpty()) {
            return source;
        }

        List<Map.Entry<String, String>> sortedMapping = new ArrayList<>(tableNameMapping.entrySet());
        sortedMapping.sort((o1, o2) -> Integer.compare(o2.getKey().length(), o1.getKey().length()));

        String result = source;
        for (Map.Entry<String, String> entry : sortedMapping) {
            String oldT = entry.getKey();
            String newT = entry.getValue();

            // 匹配包含 oldT 作为子串的合法标识符（忽略大小写）
            String regex = "(?i)\\b[a-zA-Z0-9_]*" + Pattern.quote(oldT) + "[a-zA-Z0-9_]*\\b";
            Pattern pattern = Pattern.compile(regex);
            Matcher matcher = pattern.matcher(result);
            StringBuilder sb = new StringBuilder();

            while (matcher.find()) {
                String matched = matcher.group();
                boolean alreadyReplaced = false;

                // 核心安全检查：如果匹配到的完整词中已经包含了任何一个新表名（不区分大小写），则说明该位置已被替换，直接跳过
                for (String tNew : tableNameMapping.values()) {
                    if (matched.toLowerCase().contains(tNew.toLowerCase())) {
                        alreadyReplaced = true;
                        break;
                    }
                }

                String replacement;
                if (alreadyReplaced) {
                    replacement = matched;
                } else {
                    // 精准替换标识符内部的旧表名
                    replacement = matched.replaceAll("(?i)" + Pattern.quote(oldT), Matcher.quoteReplacement(newT));
                }
                matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
            }
            matcher.appendTail(sb);
            result = sb.toString();
        }
        return result;
    }

    /**
     * 替换元数据大 JSON 内部包含的所有表名及相关联的字段引用的属性值。
     *
     * @param bigMetadata      元数据大 JSON 对应的 Map 结构
     * @param tableNameMapping 旧表名到新表名的映射 Map
     */
    @SuppressWarnings("unchecked")
    public static void replaceMetadataTableNames(Map<String, Object> bigMetadata, Map<String, String> tableNameMapping) {
        if (tableNameMapping == null || tableNameMapping.isEmpty() || bigMetadata == null) {
            return;
        }

        // 1. 替换 sys_lc_model_table
        List<Map<String, Object>> modelTables = (List<Map<String, Object>>) bigMetadata.get("sys_lc_model_table");
        if (modelTables != null) {
            for (Map<String, Object> tableMap : modelTables) {
                String oldTableName = (String) tableMap.get("table_name");
                if (StringUtils.isNotEmpty(oldTableName) && tableNameMapping.containsKey(oldTableName)) {
                    tableMap.put("table_name", tableNameMapping.get(oldTableName));
                }
                String categoryType = (String) tableMap.get("category_type");
                if (StringUtils.isNotEmpty(categoryType)) {
                    tableMap.put("category_type", safeReplaceTableNames(categoryType, tableNameMapping));
                }
            }
        }

        // 2. 替换 sys_lc_model_column
        List<Map<String, Object>> columnsList = (List<Map<String, Object>>) bigMetadata.get("sys_lc_model_column");
        if (columnsList != null) {
            for (Map<String, Object> colMap : columnsList) {
                String oldTableName = (String) colMap.get("table_name");
                if (StringUtils.isNotEmpty(oldTableName) && tableNameMapping.containsKey(oldTableName)) {
                    colMap.put("table_name", tableNameMapping.get(oldTableName));
                }
                String relate = (String) colMap.get("relate");
                if (StringUtils.isNotEmpty(relate)) {
                    colMap.put("relate", safeReplaceTableNames(relate, tableNameMapping));
                }
            }
        }

        // 3. 替换 sys_lc_page_source
        List<Map<String, Object>> pagesList = (List<Map<String, Object>>) bigMetadata.get("sys_lc_page_source");
        if (pagesList != null) {
            for (Map<String, Object> pageMap : pagesList) {
                String vueSource = (String) pageMap.get("vue_source");
                if (StringUtils.isNotEmpty(vueSource)) {
                    pageMap.put("vue_source", safeReplaceTableNames(vueSource, tableNameMapping));
                }
                String modelTableName = (String) pageMap.get("model_table_name");
                if (StringUtils.isNotEmpty(modelTableName)) {
                    if (tableNameMapping.containsKey(modelTableName)) {
                        pageMap.put("model_table_name", tableNameMapping.get(modelTableName));
                    }
                }
            }
        }

        // 4. 替换 sys_lc_data_service
        List<Map<String, Object>> dsList = (List<Map<String, Object>>) bigMetadata.get("sys_lc_data_service");
        if (dsList != null) {
            for (Map<String, Object> dsMap : dsList) {
                String executeSql = (String) dsMap.get("execute_sql");
                if (StringUtils.isNotEmpty(executeSql)) {
                    dsMap.put("execute_sql", safeReplaceTableNames(executeSql, tableNameMapping));
                }
                String customSql = (String) dsMap.get("custom_sql");
                if (StringUtils.isNotEmpty(customSql)) {
                    dsMap.put("custom_sql", safeReplaceTableNames(customSql, tableNameMapping));
                }
            }
        }

        // 5. 替换 sys_lc_page_registry
        List<Map<String, Object>> registriesList = (List<Map<String, Object>>) bigMetadata.get("sys_lc_page_registry");
        if (registriesList != null) {
            for (Map<String, Object> regMap : registriesList) {
                String routePath = (String) regMap.get("route_path");
                if (StringUtils.isNotEmpty(routePath)) {
                    regMap.put("route_path", safeReplaceTableNames(routePath, tableNameMapping));
                }
            }
        }

        // 6. 替换 sys_menu
        List<Map<String, Object>> menusList = (List<Map<String, Object>>) bigMetadata.get("sys_menu");
        if (menusList != null) {
            for (Map<String, Object> menuMap : menusList) {
                String mPath = (String) menuMap.get("path");
                if (StringUtils.isNotEmpty(mPath)) {
                    menuMap.put("path", safeReplaceTableNames(mPath, tableNameMapping));
                }
                String mComponent = (String) menuMap.get("component");
                if (StringUtils.isNotEmpty(mComponent)) {
                    menuMap.put("component", safeReplaceTableNames(mComponent, tableNameMapping));
                }
            }
        }

        // 7. 替换 sys_category_tree
        List<Map<String, Object>> catTrees = (List<Map<String, Object>>) bigMetadata.get("sys_category_tree");
        if (catTrees != null) {
            for (Map<String, Object> catMap : catTrees) {
                String categoryType = (String) catMap.get("category_type");
                if (StringUtils.isNotEmpty(categoryType)) {
                    catMap.put("category_type", safeReplaceTableNames(categoryType, tableNameMapping));
                }
                String nodeValue = (String) catMap.get("node_value");
                if (StringUtils.isNotEmpty(nodeValue)) {
                    catMap.put("node_value", safeReplaceTableNames(nodeValue, tableNameMapping));
                }
                String extData = (String) catMap.get("ext_data");
                if (StringUtils.isNotEmpty(extData)) {
                    catMap.put("ext_data", safeReplaceTableNames(extData, tableNameMapping));
                }
            }
        }

        // 8. 替换自定义组件 Groovy/DDL/Vue 中的表名（套件安装后物理表会加后缀）
        replaceComponentTableNames((List<Map<String, Object>>) bigMetadata.get("components"), tableNameMapping);

        // 9. 替换资源分配配置中指向套件内物理表的分配表名（表名、数据服务 SQL、配置列三处口径必须一致）
        replaceResourceAllocTableNames((List<Map<String, Object>>) bigMetadata.get("sys_lc_resource_alloc_config"),
                tableNameMapping);
    }

    /**
     * 替换套件内资源分配配置行引用的分配表名。
     * <p>分配表由资源分配业务模型直接建表，不写入 {@code sys_lc_model_table}，其表名以模型表名派生，
     * 因此必须与模型表走同一套替换口径，否则安装后配置行、数据服务 SQL 与物理表名会互不匹配。</p>
     *
     * @param allocConfigs     资源分配配置行列表
     * @param tableNameMapping 旧表名到新表名的映射 Map
     */
    public static void replaceResourceAllocTableNames(List<Map<String, Object>> allocConfigs,
                                                      Map<String, String> tableNameMapping) {
        if (allocConfigs == null || allocConfigs.isEmpty() || tableNameMapping == null || tableNameMapping.isEmpty()) {
            return;
        }
        for (Map<String, Object> configMap : allocConfigs) {
            replaceMapTextField(configMap, "main_alloc_table", tableNameMapping);
            replaceMapTextField(configMap, "sub_alloc_table", tableNameMapping);
        }
    }

    /**
     * 替换套件内自定义组件脚本字段中的表名。
     * 兼容 JDBC 查出的 snake_case 与 JSON 反序列化后的 camelCase 键。
     */
    public static void replaceComponentTableNames(List<Map<String, Object>> components,
                                                  Map<String, String> tableNameMapping) {
        if (components == null || components.isEmpty() || tableNameMapping == null || tableNameMapping.isEmpty()) {
            return;
        }
        for (Map<String, Object> comp : components) {
            replaceMapTextField(comp, "backend_script", tableNameMapping);
            replaceMapTextField(comp, "backendScript", tableNameMapping);
            replaceMapTextField(comp, "vue_content", tableNameMapping);
            replaceMapTextField(comp, "vueContent", tableNameMapping);
            replaceMapTextField(comp, "ddl_script", tableNameMapping);
            replaceMapTextField(comp, "ddlScript", tableNameMapping);
        }
    }

    private static void replaceMapTextField(Map<String, Object> map, String key,
                                            Map<String, String> tableNameMapping) {
        Object val = map.get(key);
        if (val instanceof String && StringUtils.isNotEmpty((String) val)) {
            map.put(key, safeReplaceTableNames((String) val, tableNameMapping));
        }
    }
}
