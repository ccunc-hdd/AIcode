package com.huidiandian.ai.service.lowcode.helper;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.huidiandian.common.utils.StringUtils;

/**
 * 分类树/部门树/选项加载 Script 注入辅助类
 *
 * @author huidiandian
 */
@Component
public class LowcodeVueTreeLoaderInjector {

    private static final Logger log = LoggerFactory.getLogger(LowcodeVueTreeLoaderInjector.class);

    /**
     * 若 AI 未生成分类树/选项加载逻辑，根据原始模板 data-lc-* 标记自动注入
     */
    public String injectCategoryTreeLoaders(String script, String originalSource, Map<String, String> fieldMapping) {
        if (StringUtils.isEmpty(script) || StringUtils.isEmpty(originalSource)) {
            return script;
        }
        if (hasLoaderFunction(script, "loadOptions")
                || (script.contains(LowcodeSfcScriptContract.PLATFORM_CRUD_START)
                        && script.contains(LowcodeSfcScriptContract.PLATFORM_CRUD_END))) {
            return script;
        }
        String tableName = LowcodeVueTextUtil.extractPrimaryTableName(originalSource);
        if (StringUtils.isEmpty(tableName)) {
            return script;
        }
        Set<String> injectedCategoryTypes = new HashSet<>();
        Pattern loadedPattern = Pattern.compile("categoryType:\\s*['\"]([^'\"]+)['\"]");
        Matcher loadedMatcher = loadedPattern.matcher(script);
        while (loadedMatcher.find()) {
            injectedCategoryTypes.add(loadedMatcher.group(1));
        }

        StringBuilder injectBlock = new StringBuilder();
        StringBuilder mountCalls = new StringBuilder();

        Pattern treePattern = Pattern.compile(
                "data-lc-type=\"tree\"[^>]*data-lc-category-type=\"([^\"]+)\"|data-lc-category-type=\"([^\"]+)\"[^>]*data-lc-type=\"tree\"",
                Pattern.CASE_INSENSITIVE);
        Matcher treeMatcher = treePattern.matcher(originalSource);
        while (treeMatcher.find()) {
            String rawType = treeMatcher.group(1) != null ? treeMatcher.group(1) : treeMatcher.group(2);
            String categoryType = resolveCategoryType(tableName, "category_id", rawType);
            if (injectedCategoryTypes.contains(categoryType)) {
                continue;
            }
            injectedCategoryTypes.add(categoryType);
            if (!script.contains("loadCategoryTree") && !script.contains("loadPurchaseTypeTree")) {
                injectBlock.append("\nconst categoryTreeData = ref([]);\n")
                        .append("const loadCategoryTree = async () => {\n")
                        .append("  const res = await request.get('/system/categoryTree/tree', { params: { categoryType: '")
                        .append(categoryType).append("' } });\n")
                        .append("  if (res.code === 200) { categoryTreeData.value = res.data || res.rows || []; }\n")
                        .append("};\n");
                mountCalls.append("loadCategoryTree(), ");
            }
        }

        Pattern optionsBlockPattern = Pattern.compile(
                "data-lc-type=\"options\"[\\s\\S]{0,400}?v-model=\"(?:queryParams|form|advancedParams)\\.([a-zA-Z0-9_]+)\"",
                Pattern.CASE_INSENSITIVE);
        Matcher optionsMatcher = optionsBlockPattern.matcher(originalSource);
        while (optionsMatcher.find()) {
            String rawField = optionsMatcher.group(1);
            String physicalField = fieldMapping != null ? fieldMapping.getOrDefault(rawField, rawField) : rawField;
            injectRemoteOptionsField(originalSource, tableName, rawField, physicalField, fieldMapping,
                    injectedCategoryTypes, injectBlock, mountCalls, script, false);
        }

        injectOptionsFromComponents(originalSource, tableName, fieldMapping, injectedCategoryTypes, injectBlock, mountCalls, script,
                "<el-select\\b[^>]*v-model=\"(?:queryParams|form|advancedParams)\\.([a-zA-Z0-9_]+)\"");
        injectOptionsFromComponents(originalSource, tableName, fieldMapping, injectedCategoryTypes, injectBlock, mountCalls, script,
                "<el-radio(?:-group)?\\b[^>]*v-model=\"(?:queryParams|form|advancedParams)\\.([a-zA-Z0-9_]+)\"");
        injectOptionsFromComponents(originalSource, tableName, fieldMapping, injectedCategoryTypes, injectBlock, mountCalls, script,
                "<el-checkbox(?:-group)?\\b[^>]*v-model=\"(?:queryParams|form|advancedParams)\\.([a-zA-Z0-9_]+)\"");
        injectCascaderFromComponents(originalSource, tableName, fieldMapping, injectedCategoryTypes, injectBlock, mountCalls, script);
        injectTreeSelectFromComponents(originalSource, tableName, fieldMapping, injectedCategoryTypes, injectBlock, mountCalls, script);

        if (injectBlock.length() == 0 && mountCalls.length() == 0) {
            return script;
        }
        log.info("自动注入分类树/选项加载逻辑，categoryTypes: {}", injectedCategoryTypes);
        String result = script;
        if (injectBlock.length() > 0) {
            if (result.contains("const tableName = ref(")) {
                result = result.replaceFirst("(const tableName = ref\\([^)]+\\);)", "$1" + injectBlock);
            } else {
                result = injectBlock + result;
            }
        }
        if (mountCalls.length() > 0) {
            String calls = mountCalls.substring(0, mountCalls.length() - 2);
            result = ensureOptionsLoadOnMounted(result, calls);
        }
        return result;
    }

    /**
     * 若 AI 未生成部门树加载逻辑，根据模板 sys_dept / deptTree 标记自动注入
     */
    public String injectDeptTreeLoaders(String script, String originalSource) {
        if (StringUtils.isEmpty(script) || StringUtils.isEmpty(originalSource)) {
            return script;
        }
        boolean needsDept = originalSource.contains("data-lc-table=\"sys_dept\"")
                || originalSource.contains("/system/user/deptTree")
                || originalSource.contains("deptTree")
                || Pattern.compile("prop=\"(?:sqbm|dept_id|fzbm|zzbm)\"").matcher(originalSource).find();
        if (!needsDept) {
            return script;
        }
        if (LowcodeVueTextUtil.hasRefDeclaration(script, "deptTree")
                || hasLoaderFunction(script, "getDeptTree")
                || hasLoaderFunction(script, "loadDeptTree")) {
            return fixDeptTreeMountIntegration(script);
        }
        String optionsVar = resolveDeptOptionsVarName(originalSource, script);
        String loadFn = "load" + Character.toUpperCase(optionsVar.charAt(0)) + optionsVar.substring(1);
        if (LowcodeVueTextUtil.hasRefDeclaration(script, optionsVar)
                || hasLoaderFunction(script, loadFn)
                || hasLoaderFunction(script, "loadDeptTree")) {
            return fixDeptTreeMountIntegration(script);
        }
        StringBuilder injectBlock = new StringBuilder();
        injectBlock.append("\nconst ").append(optionsVar).append(" = ref([]);\n")
                .append("const ").append(loadFn).append(" = async () => {\n")
                .append("  const res = await request.get('/system/user/deptTree');\n")
                .append("  if (res.code === 200) {\n")
                .append("    const raw = res.data || res.rows || [];\n")
                .append("    ").append(optionsVar).append(".value = Array.isArray(raw) ? raw : [raw];\n")
                .append("  }\n")
                .append("};\n");
        String result = script;
        if (result.contains("const tableName = ref(")) {
            result = result.replaceFirst("(const tableName = ref\\([^)]+\\);)", "$1" + injectBlock);
        } else {
            result = injectBlock + result;
        }
        if (result.contains("onMounted(")) {
            result = prependAwaitToOnMounted(result, "await " + loadFn + "(); ");
        }
        log.info("自动注入部门树加载逻辑，optionsVar: {}", optionsVar);
        return result;
    }

    public String ensureFlattenTreeHelper(String script) {
        if (script.contains("flattenTreeToOptions")) {
            return script;
        }
        String helper = "\nconst resolveTreeNodeLabel = (node) => node?.name || node?.label || node?.deptName || node?.nodeName || '';\n"
                + "const flattenTreeToOptions = (nodes) => {\n"
                + "  const flat = [];\n"
                + "  const traverse = (list) => {\n"
                + "    (list || []).forEach(node => {\n"
                + "      flat.push({ id: node.id, name: resolveTreeNodeLabel(node) });\n"
                + "      if (node.children && node.children.length) traverse(node.children);\n"
                + "    });\n"
                + "  };\n"
                + "  traverse(nodes);\n"
                + "  return flat;\n"
                + "};\n";
        if (script.contains("const tableName = ref(")) {
            return script.replaceFirst("(const tableName = ref\\([^)]+\\);)", "$1" + helper);
        }
        return helper + script;
    }

    private void injectOptionsFromComponents(String source, String tableName, Map<String, String> fieldMapping,
            Set<String> injectedCategoryTypes, StringBuilder injectBlock, StringBuilder mountCalls, String script,
            String componentPattern) {
        Pattern pattern = Pattern.compile(componentPattern, Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(source);
        while (matcher.find()) {
            String rawField = matcher.group(1);
            String physicalField = fieldMapping != null ? fieldMapping.getOrDefault(rawField, rawField) : rawField;
            injectRemoteOptionsField(source, tableName, rawField, physicalField, fieldMapping, injectedCategoryTypes,
                    injectBlock, mountCalls, script, false);
        }
    }

    private void injectCascaderFromComponents(String source, String tableName, Map<String, String> fieldMapping,
            Set<String> injectedCategoryTypes, StringBuilder injectBlock, StringBuilder mountCalls, String script) {
        Pattern pattern = Pattern.compile(
                "<el-cascader\\b[^>]*v-model=\"(?:queryParams|form|advancedParams)\\.([a-zA-Z0-9_]+)\"",
                Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(source);
        while (matcher.find()) {
            String rawField = matcher.group(1);
            String physicalField = fieldMapping != null ? fieldMapping.getOrDefault(rawField, rawField) : rawField;
            injectRemoteOptionsField(source, tableName, rawField, physicalField, fieldMapping, injectedCategoryTypes,
                    injectBlock, mountCalls, script, true);
        }
    }

    /**
     * 注入远程分类树 Options：若 Template 兜底已声明 ref([]) 但无加载函数，仍补全 loadXxx 与 onMounted 调用。
     */
    private void injectRemoteOptionsField(String source, String tableName, String rawField, String physicalField,
            Map<String, String> fieldMapping, Set<String> injectedCategoryTypes, StringBuilder injectBlock,
            StringBuilder mountCalls, String script, boolean useFullTree) {
        String categoryType = resolveCategoryType(tableName, physicalField,
                extractCategoryTypeNearField(source, rawField));
        if (injectedCategoryTypes.contains(categoryType)) {
            return;
        }
        String optionsVar = resolveOptionsVarName(source, rawField, physicalField);
        String loadFn = "load" + Character.toUpperCase(optionsVar.charAt(0)) + optionsVar.substring(1);
        if (isRelateOrSystemUserDeptField(source, rawField, physicalField, tableName)) {
            return;
        }
        String mergedScript = script + injectBlock;
        if (LowcodeVueTextUtil.hasRefDeclaration(script, optionsVar) && hasLoaderFunction(script, "loadOptions")) {
            injectedCategoryTypes.add(categoryType);
            return;
        }
        if (hasLoaderFunction(mergedScript, loadFn)) {
            injectedCategoryTypes.add(categoryType);
            appendMountCallIfMissing(mountCalls, mergedScript, loadFn);
            return;
        }
        injectedCategoryTypes.add(categoryType);
        boolean declareRef = !LowcodeVueTextUtil.hasRefDeclaration(script, optionsVar)
                && !LowcodeVueTextUtil.hasRefDeclaration(injectBlock.toString(), optionsVar);
        if (useFullTree) {
            appendTreeSelectLoader(injectBlock, optionsVar, loadFn, categoryType, declareRef);
        } else {
            appendOptionsLoader(injectBlock, optionsVar, loadFn, categoryType, declareRef);
        }
        appendMountCallIfMissing(mountCalls, mergedScript, loadFn);
    }

    private void appendMountCallIfMissing(StringBuilder mountCalls, String script, String loadFn) {
        String token = loadFn + "()";
        if (mountCalls.indexOf(token) >= 0 || script.contains(token)) {
            return;
        }
        mountCalls.append(loadFn).append("(), ");
    }

    private void injectTreeSelectFromComponents(String source, String tableName, Map<String, String> fieldMapping,
            Set<String> injectedCategoryTypes, StringBuilder injectBlock, StringBuilder mountCalls, String script) {
        Pattern pattern = Pattern.compile(
                "<el-tree-select\\b[^>]*v-model=\"(?:queryParams|form|advancedParams)\\.([a-zA-Z0-9_]+)\"",
                Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(source);
        while (matcher.find()) {
            String rawField = matcher.group(1);
            String physicalField = fieldMapping != null ? fieldMapping.getOrDefault(rawField, rawField) : rawField;
            String categoryType = resolveCategoryType(tableName, physicalField, extractCategoryTypeNearField(source, rawField));
            if (injectedCategoryTypes.contains(categoryType)) {
                continue;
            }
            String treeVar = resolveTreeSelectDataVarName(source, rawField, physicalField);
            String loadFn = "load" + Character.toUpperCase(treeVar.charAt(0)) + treeVar.substring(1);
            boolean treeRefExists = hasRefDeclaration(script, treeVar) || hasRefDeclaration(injectBlock.toString(), treeVar);
            if (treeRefExists && hasLoaderFunction(script + injectBlock, loadFn)) {
                if (isDeptTreeDataVar(treeVar, source) && hasLoaderFunction(script, "getDeptTree")) {
                    appendMountCallIfMissing(mountCalls, script, "getDeptTree");
                }
                injectedCategoryTypes.add(categoryType);
                continue;
            }
            if (treeRefExists && !isDeptTreeDataVar(treeVar, source)) {
                injectedCategoryTypes.add(categoryType);
                appendTreeSelectLoader(injectBlock, treeVar, loadFn, categoryType, false);
                appendMountCallIfMissing(mountCalls, script + injectBlock, loadFn);
                continue;
            }
            if (isDeptTreeDataVar(treeVar, source)) {
                injectedCategoryTypes.add(categoryType);
                appendDeptTreeSelectLoader(injectBlock, treeVar, resolveDeptTreeLoadFn(treeVar, script), mountCalls);
                continue;
            }
            if (hasLoaderFunction(script, loadFn)) {
                injectedCategoryTypes.add(categoryType);
                continue;
            }
            injectedCategoryTypes.add(categoryType);
            appendTreeSelectLoader(injectBlock, treeVar, loadFn, categoryType, true);
            appendMountCallIfMissing(mountCalls, script + injectBlock, loadFn);
        }
    }

    private void appendOptionsLoader(StringBuilder injectBlock, String optionsVar, String loadFn, String categoryType,
            boolean declareRef) {
        if (hasLoaderFunction(injectBlock.toString(), loadFn)) {
            return;
        }
        if (declareRef && injectBlock.indexOf("const " + optionsVar + " = ref([]);") < 0) {
            injectBlock.append("\nconst ").append(optionsVar).append(" = ref([]);\n");
        }
        injectBlock.append("const ").append(loadFn).append(" = async () => {\n")
                .append("  const res = await request.get('/system/categoryTree/tree', { params: { categoryType: '")
                .append(categoryType).append("' } });\n")
                .append("  if (res.code === 200) {\n")
                .append("    const raw = res.data || res.rows || [];\n")
                .append("    const list = Array.isArray(raw) ? raw : (raw[0]?.children || []);\n")
                .append("    ").append(optionsVar).append(".value = flattenTreeToOptions(list);\n")
                .append("  }\n")
                .append("};\n");
    }

    private boolean hasRefDeclaration(String script, String varName) {
        if (StringUtils.isEmpty(script) || StringUtils.isEmpty(varName)) {
            return false;
        }
        return Pattern.compile("const\\s+" + Pattern.quote(varName) + "\\s*=\\s*ref\\s*\\(").matcher(script).find()
                || Pattern.compile("\\b" + Pattern.quote(varName) + "\\s*=\\s*ref\\s*\\(").matcher(script).find();
    }

    /**
     * 关联字段（RelatedField / sys_dept / sys_user）不使用分类树下拉，跳过选项注入
     */
    /**
     * 关联字段（RelatedField / sys_dept / sys_user）不使用分类树下拉，跳过选项注入
     */
    private boolean isRelateOrSystemUserDeptField(String source, String rawField, String physicalField) {
        return isRelateOrSystemUserDeptField(source, rawField, physicalField, null);
    }

    private boolean isRelateOrSystemUserDeptField(String source, String rawField, String physicalField, String tableName) {
        for (String field : new String[] { rawField, physicalField }) {
            if (StringUtils.isEmpty(field)) {
                continue;
            }
            
            // 检查附近的 data-lc-type="relate"，并排除 data-lc-table 等于当前主表的情况
            Pattern relatePattern = Pattern.compile(
                    "data-lc-type=\"relate\"[\\s\\S]{0,400}?v-model=\"(?:queryParams|form|advancedParams)\\." + Pattern.quote(field) + "\""
                    + "|v-model=\"(?:queryParams|form|advancedParams)\\." + Pattern.quote(field) + "\"[\\s\\S]{0,400}?data-lc-type=\"relate\"",
                    Pattern.CASE_INSENSITIVE);
            Matcher matcher = relatePattern.matcher(source);
            boolean isTrueRelateField = false;
            while (matcher.find()) {
                String matchSegment = matcher.group();
                Matcher tableMatcher = Pattern.compile("data-lc-table=\"([^\"]+)\"", Pattern.CASE_INSENSITIVE).matcher(matchSegment);
                if (tableMatcher.find()) {
                    String refTable = tableMatcher.group(1);
                    if (StringUtils.isNotEmpty(tableName) && refTable.equalsIgnoreCase(tableName)) {
                        // 如果关联的表正是当前主表，则其非跨表外键，不予视为 relate
                        continue;
                    }
                }
                isTrueRelateField = true;
                break;
            }
            if (isTrueRelateField) {
                return true;
            }

            Pattern sysTableNear = Pattern.compile(
                    "v-model=\"(?:queryParams|form|advancedParams)\\." + Pattern.quote(field) + "\"[\\s\\S]{0,400}?data-lc-table=\"(?:sys_dept|sys_user)\"",
                    Pattern.CASE_INSENSITIVE);
            if (sysTableNear.matcher(source).find()) {
                return true;
            }
            Pattern sysTableNear2 = Pattern.compile(
                    "data-lc-table=\"(?:sys_dept|sys_user)\"[\\s\\S]{0,400}?v-model=\"(?:queryParams|form|advancedParams)\\." + Pattern.quote(field) + "\"",
                    Pattern.CASE_INSENSITIVE);
            if (sysTableNear2.matcher(source).find()) {
                return true;
            }
        }
        return false;
    }

    private void appendTreeSelectLoader(StringBuilder injectBlock, String treeVar, String loadFn, String categoryType,
            boolean declareRef) {
        if (hasLoaderFunction(injectBlock.toString(), loadFn)) {
            return;
        }
        if (declareRef && injectBlock.indexOf("const " + treeVar + " = ref([]);") < 0) {
            injectBlock.append("\nconst ").append(treeVar).append(" = ref([]);\n");
        }
        injectBlock.append("const ").append(loadFn).append(" = async () => {\n")
                .append("  const res = await request.get('/system/categoryTree/tree', { params: { categoryType: '")
                .append(categoryType).append("' } });\n")
                .append("  if (res.code === 200) {\n")
                .append("    ").append(treeVar).append(".value = res.data || res.rows || [];\n")
                .append("  }\n")
                .append("};\n");
    }

    private boolean hasLoaderFunction(String script, String loadFn) {
        if (StringUtils.isEmpty(script) || StringUtils.isEmpty(loadFn)) {
            return false;
        }
        return script.contains("const " + loadFn)
                || script.contains("function " + loadFn)
                || script.contains("async function " + loadFn)
                || Pattern.compile(Pattern.quote(loadFn) + "\\s*=\\s*async").matcher(script).find();
    }

    private String resolveCategoryType(String tableName, String fieldName, String dataLcCategoryType) {
        if (StringUtils.isNotEmpty(dataLcCategoryType) && dataLcCategoryType.matches("lc_[a-z0-9_]+_[a-z0-9_]+")) {
            return dataLcCategoryType;
        }
        if (StringUtils.isNotEmpty(tableName) && StringUtils.isNotEmpty(fieldName)) {
            return tableName + "_" + fieldName;
        }
        return dataLcCategoryType;
    }

    private String resolveOptionsVarName(String source, String rawField, String physicalField) {
        Pattern vforNearField = Pattern.compile(
                "v-model=\"(?:queryParams|form|advancedParams)\\." + Pattern.quote(rawField) + "\"[\\s\\S]{0,600}?v-for=\"\\w+ in ([a-zA-Z0-9_]+)\"",
                Pattern.CASE_INSENSITIVE);
        Matcher m = vforNearField.matcher(source);
        if (m.find()) {
            return m.group(1);
        }
        Pattern vforNearPhysical = Pattern.compile(
                "v-model=\"(?:queryParams|form|advancedParams)\\." + Pattern.quote(physicalField) + "\"[\\s\\S]{0,600}?v-for=\"\\w+ in ([a-zA-Z0-9_]+)\"",
                Pattern.CASE_INSENSITIVE);
        m = vforNearPhysical.matcher(source);
        if (m.find()) {
            return m.group(1);
        }
        return LowcodeVueTextUtil.toCamelCase(physicalField) + "Options";
    }

    private String extractCategoryTypeNearField(String source, String fieldName) {
        Pattern nearPattern = Pattern.compile(
                "v-model=\"(?:queryParams|form|advancedParams)\\." + Pattern.quote(fieldName) + "\"[\\s\\S]{0,400}?data-lc-category-type=\"([^\"]+)\"",
                Pattern.CASE_INSENSITIVE);
        Matcher m = nearPattern.matcher(source);
        if (m.find()) {
            return m.group(1);
        }
        Pattern nearPattern2 = Pattern.compile(
                "data-lc-category-type=\"([^\"]+)\"[\\s\\S]{0,400}?v-model=\"(?:queryParams|form|advancedParams)\\." + Pattern.quote(fieldName) + "\"",
                Pattern.CASE_INSENSITIVE);
        m = nearPattern2.matcher(source);
        return m.find() ? m.group(1) : null;
    }

    private String resolveDeptOptionsVarName(String source, String script) {
        String dataVar = resolveDeptTreeDataVarName(source, script);
        if (StringUtils.isNotEmpty(dataVar)) {
            return dataVar;
        }
        Pattern vforPattern = Pattern.compile(
                "v-for=\"\\w+ in ([a-zA-Z0-9_]+)\"[\\s\\S]{0,400}?data-lc-table=\"sys_dept\"",
                Pattern.CASE_INSENSITIVE);
        Matcher m = vforPattern.matcher(source);
        if (m.find()) {
            return m.group(1);
        }
        Pattern vforPattern2 = Pattern.compile(
                "data-lc-table=\"sys_dept\"[\\s\\S]{0,400}?v-for=\"\\w+ in ([a-zA-Z0-9_]+)\"",
                Pattern.CASE_INSENSITIVE);
        m = vforPattern2.matcher(source);
        if (m.find()) {
            return m.group(1);
        }
        if (script.contains("sqbmOptions")) {
            return "sqbmOptions";
        }
        if (script.contains("deptOptions")) {
            return "deptOptions";
        }
        return "deptTree";
    }

    private String resolveDeptTreeDataVarName(String source, String script) {
        Pattern dataPattern = Pattern.compile(
                "<el-tree-select\\b[^>]*:data=\"([a-zA-Z0-9_]+)\"",
                Pattern.CASE_INSENSITIVE);
        Matcher m = dataPattern.matcher(source);
        while (m.find()) {
            String var = m.group(1);
            if ("deptTree".equals(var) || script.contains("const " + var + " = ref(")) {
                return var;
            }
        }
        if (LowcodeVueTextUtil.hasRefDeclaration(script, "deptTree") || script.contains("deptTree")) {
            return "deptTree";
        }
        return null;
    }

    private boolean isDeptTreeDataVar(String treeVar, String source) {
        return "deptTree".equals(treeVar)
                || source.contains(":data=\"" + treeVar + "\"")
                        && (source.contains("/system/user/deptTree") || source.contains("data-lc-table=\"sys_dept\""));
    }

    private String resolveDeptTreeLoadFn(String treeVar, String script) {
        if (hasLoaderFunction(script, "getDeptTree")) {
            return "getDeptTree";
        }
        if (hasLoaderFunction(script, "loadDeptTree")) {
            return "loadDeptTree";
        }
        return "load" + Character.toUpperCase(treeVar.charAt(0)) + treeVar.substring(1);
    }

    private void appendDeptTreeSelectLoader(StringBuilder injectBlock, String treeVar, String loadFn,
            StringBuilder mountCalls) {
        if (injectBlock.indexOf("const " + treeVar + " = ref([]);") < 0
                && !hasLoaderFunction(injectBlock.toString(), loadFn)) {
            injectBlock.append("\nconst ").append(treeVar).append(" = ref([]);\n")
                    .append("const ").append(loadFn).append(" = async () => {\n")
                    .append("  const res = await request.get('/system/user/deptTree');\n")
                    .append("  if (res.code === 200) {\n")
                    .append("    const raw = res.data || res.rows || [];\n")
                    .append("    ").append(treeVar).append(".value = Array.isArray(raw) ? raw : [raw];\n")
                    .append("  }\n")
                    .append("};\n");
        }
        mountCalls.append(loadFn).append("(), ");
    }

    /**
     * 移除错误的 loadDeptTreeOptions 调用，并确保已有 getDeptTree 会在 onMounted 中执行。
     */
    private String fixDeptTreeMountIntegration(String script) {
        String result = script.replaceAll("await\\s+loadDeptTreeOptions\\(\\)\\s*;\\s*", "");
        if (hasLoaderFunction(result, "getDeptTree") && result.contains("onMounted(")
                && !result.contains("getDeptTree()")) {
            result = prependAwaitToOnMounted(result, "await getDeptTree(); ");
            log.info("已修正部门树 onMounted：改为调用 getDeptTree()");
        }
        return result;
    }

    /**
     * 在首个 onMounted 回调开头注入 await 语句，并确保回调为 async（否则 Vue SFC 编译报错）。
     */
    private String prependAwaitToOnMounted(String script, String awaitStatement) {
        if (!script.contains("onMounted(")) {
            return script;
        }
        if (script.contains(awaitStatement.trim())) {
            return script;
        }
        return script.replaceFirst(
                "onMounted\\((?:async\\s*)?\\(\\)\\s*=>\\s*\\{",
                "onMounted(async () => { " + awaitStatement);
    }

    private String ensureOptionsLoadOnMounted(String script, String calls) {
        String awaitStatement = "await Promise.all([" + calls + "]); ";
        if (script.contains("onMounted(")) {
            return prependAwaitToOnMounted(script, awaitStatement);
        }
        script = ensureVueOnMountedImport(script);
        String hook = "\nonMounted(async () => {\n  " + awaitStatement.trim() + "\n});\n";
        if (script.contains("const tableName = ref(")) {
            return script.replaceFirst("(const tableName = ref\\([^)]+\\);)", "$1" + hook);
        }
        return LowcodeVueTextUtil.injectBeforeScriptClose(script, hook);
    }

    private String ensureVueOnMountedImport(String script) {
        if (!script.contains("onMounted(")) {
            return script;
        }
        Pattern vueImport = Pattern.compile("import\\s*\\{([^}]*)\\}\\s*from\\s*['\"]vue['\"]");
        Matcher matcher = vueImport.matcher(script);
        if (matcher.find()) {
            String importList = matcher.group(1);
            if (Pattern.compile("\\bonMounted\\b").matcher(importList).find()) {
                return script;
            }
            String patched = matcher.group(0).replaceFirst("\\{", "{ onMounted, ");
            return script.replace(matcher.group(0), patched);
        }
        return "import { onMounted } from 'vue';\n" + script;
    }

    private String resolveTreeSelectDataVarName(String source, String rawField, String physicalField) {
        Pattern dataNearField = Pattern.compile(
                "v-model=\"(?:queryParams|form|advancedParams)\\." + Pattern.quote(rawField) + "\"[\\s\\S]{0,400}:data=\"([a-zA-Z0-9_]+)\"",
                Pattern.CASE_INSENSITIVE);
        Matcher m = dataNearField.matcher(source);
        if (m.find()) {
            return m.group(1);
        }
        Pattern dataNearPhysical = Pattern.compile(
                "v-model=\"(?:queryParams|form|advancedParams)\\." + Pattern.quote(physicalField) + "\"[\\s\\S]{0,400}:data=\"([a-zA-Z0-9_]+)\"",
                Pattern.CASE_INSENSITIVE);
        m = dataNearPhysical.matcher(source);
        if (m.find()) {
            return m.group(1);
        }
        return "categoryTreeData";
    }
}
