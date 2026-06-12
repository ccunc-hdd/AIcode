package com.huidiandian.ai.service.lowcode.helper;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import com.huidiandian.common.utils.StringUtils;
/**
 * 详情/表单页 Script 注入辅助类
 *
 * @author huidiandian
 */
@Component
public class LowcodeVueDetailPageInjector {
    private static final Logger log = LoggerFactory.getLogger(LowcodeVueDetailPageInjector.class);
    private static final String SYSTEM_INFO_MARKER = "__LC_SYSTEM_INFO_FILL__";
    private static final String GETDETAIL_ENRICH_MARKER = "__LC_GETDETAIL_ENRICH_PATCHED__";

    private static final String DEFINE_PROPS_LINE =
            "const props = defineProps({ id: [String, Number], mode: { type: String } });";

    private static final String RECORD_ID_COMPUTED =
            "const recordId = computed(() => props.id || route.query.id || route.params.id || '');";

    private static final String FORM_MODE_COMPUTED =
            "const formMode = computed(() => {\n"
                    + "  let m = (props.mode || route.query.mode || route.params.mode || '').toString().toLowerCase().trim();\n"
                    + "  if (['edit', 'update', 'modify'].includes(m)) return 'update';\n"
                    + "  if (['add', 'create', 'new'].includes(m)) return 'add';\n"
                    + "  if (['copy', 'clone'].includes(m)) return 'copy';\n"
                    + "  if (['view', 'detail', 'read'].includes(m)) return 'view';\n"
                    + "  return recordId.value ? 'view' : 'add';\n"
                    + "});";

    /**
     * 系统信息字段线索：不依赖固定字段清单，使用“部门/单位/组织”等 id/name 组合特征判断。
     * 说明：这里只做“是否值得注入”的启发式判断，真正执行仍由注入代码的 typeof 兜底保证安全。
     */
    private static final Pattern SYSTEM_INFO_FIELD_HINT = Pattern.compile(
            "(?i)\\b(dept|unit|org)\\w*(?:_id|Id|_name|Name)\\b"
                    + "|\\bcreate_(?:by|dept)\\b"
                    + "|\\bcreate(?:By|Dept)\\b");

    /** 原始页面语义线索（中文）：创建者相关的部门/单位/组织 */
    private static final Pattern SYSTEM_INFO_SOURCE_HINT = Pattern.compile("创建.*?(部门|单位|组织)");
    private static final Pattern BROKEN_USER_STORE_WATCH = Pattern.compile(
            "(?is)//[^\\n]*系统信息[^\\n]*\\n\\s*watch\\([^)]*\\)[\\s\\S]*?userStore\\.(?:deptName|companyName|orgName)[\\s\\S]*?\\},\\s*\\{\\s*immediate:\\s*true\\s*\\}\\s*\\);\\s*");
    private static final Pattern BROKEN_USER_STORE_FILL = Pattern.compile(
            "(?is)watch\\(\\s*(?:\\(\\)\\s*=>\\s*)?formMode(?:\\.value)?[\\s\\S]*?userStore\\.(?:deptName|companyName|orgName)[\\s\\S]*?\\},\\s*\\{\\s*immediate:\\s*true\\s*\\}\\s*\\);\\s*");

    /**
     * 为含创建者/部门/单位等默认信息展示字段的表单页注入填充逻辑。
     * 通过 /getInfo 与 /system/user/deptTree 解析部门、单位名称（userStore 无 deptName 字段）。
     */
    public String injectCurrentUserAutoFill(String script) {
        return injectCurrentUserAutoFill(script, null);
    }
    public String injectCurrentUserAutoFill(String script, String originalSource) {
        if (StringUtils.isEmpty(script) || !needsSystemInfoFill(script, originalSource)) {
            return script;
        }
        try {
            String result = removeBrokenUserStoreFill(script);
            result = removeOrphanSetupEnrichCall(result);
            if (result.contains(SYSTEM_INFO_MARKER)) {
                String repaired = LowcodeVueTextUtil.repairUnclosedLcSystemInfoFill(result);
                if (!repaired.equals(result)) {
                    log.info("已修复未闭合的 __lcFillSystemDisplayFieldsForAdd 函数体");
                }
                return repaired;
            }
            result = patchGetDetailForSystemDisplay(result);
            result = injectSystemInfoHelperBlock(result);
            result = ensureWatchImport(result);
            log.info("已为表单页注入系统默认信息（创建者/部门/单位）填充逻辑");
            return result;
        } catch (Exception e) {
            log.warn("系统默认信息注入失败，已跳过并返回原脚本: {}", e.getMessage());
            return script;
        }
    }
    private boolean needsSystemInfoFill(String script, String originalSource) {
        if (StringUtils.isEmpty(script)) {
            return false;
        }
        // 1) 脚本线索：出现 form 字段 + “部门/单位/组织”等 id/name 特征
        if (script.contains("form.") && SYSTEM_INFO_FIELD_HINT.matcher(script).find()) {
            return true;
        }
        // 2) 原始页面语义线索：包含“创建…部门/单位/组织”
        if (StringUtils.isNotEmpty(originalSource) && SYSTEM_INFO_SOURCE_HINT.matcher(originalSource).find()) {
            return true;
        }
        return false;
    }
    private String removeBrokenUserStoreFill(String script) {
        String result = BROKEN_USER_STORE_WATCH.matcher(script).replaceAll("");
        result = BROKEN_USER_STORE_FILL.matcher(result).replaceAll("");
        result = result.replaceAll("form\\.dept_name\\s*=\\s*userStore\\.deptName[^;]*;", "");
        result = result.replaceAll("form\\.deptName\\s*=\\s*userStore\\.deptName[^;]*;", "");
        result = result.replaceAll("form\\.org_name\\s*=\\s*userStore\\.(?:orgName|companyName)[^;]*;", "");
        result = result.replaceAll("form\\.orgName\\s*=\\s*userStore\\.(?:orgName|companyName)[^;]*;", "");
        result = result.replaceAll("form\\.unit_name\\s*=\\s*userStore\\.(?:unitName|companyName)[^;]*;", "");
        return result;
    }
    private String injectSystemInfoHelperBlock(String script) {
        String block = "\n// " + SYSTEM_INFO_MARKER + "\n"
                + "let __lcDeptTreeCache = null;\n"
                + "function __lcResolveDeptTreeLabel(tree, id) {\n"
                + "  if (id === undefined || id === null || id === '' || !tree?.length) return '';\n"
                + "  const stack = [...tree];\n"
                + "  while (stack.length) {\n"
                + "    const node = stack.pop();\n"
                + "    if (String(node.id) === String(id)) return node.label || node.deptName || node.name || '';\n"
                + "    if (node.children?.length) stack.push(...node.children);\n"
                + "  }\n"
                + "  return '';\n"
                + "}\n"
                + "async function __lcLoadDeptTreeCache() {\n"
                + "  if (__lcDeptTreeCache) return __lcDeptTreeCache;\n"
                + "  try {\n"
                + "    const res = await request.get('/system/user/deptTree');\n"
                + "    if (res.code === 200) __lcDeptTreeCache = res.data || [];\n"
                + "  } catch (e) { /* ignore */ }\n"
                + "  return __lcDeptTreeCache || [];\n"
                + "}\n"
                + "function __lcFirstExistingKey(obj, keys) {\n"
                + "  for (const k of keys) {\n"
                + "    if (k && Object.prototype.hasOwnProperty.call(obj, k)) return k;\n"
                + "  }\n"
                + "  return '';\n"
                + "}\n"
                + "function __lcIsEmpty(v) { return v === undefined || v === null || v === ''; }\n"
                + "function __lcTryFillDisplayFromId(tree, idKey, idVal) {\n"
                + "  const m = String(idKey).match(/^(.*?)(?:_id|Id)$/);\n"
                + "  if (!m) return;\n"
                + "  const prefix = m[1];\n"
                + "  if (!prefix) return;\n"
                + "  const candidates = [\n"
                + "    prefix + '_name',\n"
                + "    prefix + 'Name',\n"
                + "    prefix + '_label',\n"
                + "    prefix + 'Label',\n"
                + "  ];\n"
                + "  const nameKey = __lcFirstExistingKey(form, candidates);\n"
                + "  if (!nameKey) return;\n"
                + "  if (!__lcIsEmpty(form[nameKey])) return;\n"
                + "  const label = __lcResolveDeptTreeLabel(tree, idVal);\n"
                + "  if (!__lcIsEmpty(label)) form[nameKey] = label;\n"
                + "}\n"
                + "async function __lcEnrichSystemDisplayFields() {\n"
                + "  const tree = await __lcLoadDeptTreeCache();\n"
                + "  Object.keys(form || {}).forEach((key) => {\n"
                + "    if (!key || !/(?:_id|Id)$/.test(key)) return;\n"
                + "    const idVal = form[key];\n"
                + "    if (__lcIsEmpty(idVal)) return;\n"
                + "    __lcTryFillDisplayFromId(tree, key, idVal);\n"
                + "  });\n"
                + "}\n"
                + "async function __lcFillSystemDisplayFieldsForAdd() {\n"
                + "  try {\n"
                + "    const res = await request.get('/getInfo');\n"
                + "    if (res.code !== 200 || !res.user) return;\n"
                + "    const user = res.user;\n"
                + "    const tree = await __lcLoadDeptTreeCache();\n"
                + "    const creatorKey = __lcFirstExistingKey(form, ['create_by', 'createBy', 'creator', 'creatorName']);\n"
                + "    if (creatorKey && __lcIsEmpty(form[creatorKey])) form[creatorKey] = user.userName || user.nickName || '';\n"
                + "    // 常见 id 字段回填（如果表单存在对应字段再赋值，避免写死强依赖）\n"
                + "    const deptIdKey = __lcFirstExistingKey(form, ['dept_id', 'deptId']);\n"
                + "    if (deptIdKey && user.deptId && __lcIsEmpty(form[deptIdKey])) form[deptIdKey] = user.deptId;\n"
                + "    const unitIdKey = __lcFirstExistingKey(form, ['unit_id', 'unitId', 'org_id', 'orgId']);\n"
                + "    if (unitIdKey && user.unitId && __lcIsEmpty(form[unitIdKey])) form[unitIdKey] = user.unitId;\n"
                + "    const userIdKey = __lcFirstExistingKey(form, ['user_id', 'userId', 'create_user_id', 'createUserId']);\n"
                + "    if (userIdKey && user.id && __lcIsEmpty(form[userIdKey])) form[userIdKey] = user.id;\n"
                + "    // 将新增模式补齐的 id 再统一回填显示字段\n"
                + "    Object.keys(form || {}).forEach((key) => {\n"
                + "      if (!key || !/(?:_id|Id)$/.test(key)) return;\n"
                + "      const idVal = form[key];\n"
                + "      if (__lcIsEmpty(idVal)) return;\n"
                + "      __lcTryFillDisplayFromId(tree, key, idVal);\n"
                + "    });\n"
                + "  } catch (e) { /* ignore */ }\n"
                + "}\n";
        if (hasFormModeDeclaration(script)) {
            block = block + "watch(() => formMode.value, (mode) => {\n"
                    + "  if (mode === 'add' || mode === 'copy') {\n"
                    + "    if (typeof fillSystemDisplayFieldsForAdd === 'function') fillSystemDisplayFieldsForAdd();\n"
                    + "    else __lcFillSystemDisplayFieldsForAdd();\n"
                    + "  }\n"
                    + "}, { immediate: true });\n";
        } else {
            log.warn("跳过 formMode watch 注入：Script 中未声明 formMode");
        }
        if (script.contains("watch(() => [recordId.value")) {
            return insertBeforeGroup1(script, "(watch\\(\\(\\) => \\[recordId\\.value)", block);
        }
        if (script.contains("onMounted(")) {
            return insertBeforeGroup1(script, "(onMounted\\()", block);
        }
        return script + block;
    }

    /** 移除 setup 顶层误注入的 enrich，避免在 helper 声明前执行并触发 TDZ */
    private String removeOrphanSetupEnrichCall(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        String result = script.replaceAll(
                "(?m)^[ \\t]*await \\(typeof enrichSystemDisplayFields === 'function' \\? enrichSystemDisplayFields\\(\\) : __lcEnrichSystemDisplayFields\\(\\)\\);\\s*\\n?",
                "");
        if (!result.equals(script)) {
            log.info("已移除 setup 顶层误注入的系统信息 enrich 调用");
        }
        return result;
    }

    /** 在首个捕获组前插入内容（用字符串拼接，避免 replacement 中 $ 被误解析） */
    private String insertBeforeGroup1(String script, String regex, String insertion) {
        Matcher matcher = Pattern.compile(regex).matcher(script);
        if (!matcher.find()) {
            return script;
        }
        int pos = matcher.start(1);
        return script.substring(0, pos) + insertion + script.substring(pos);
    }

    /** 在首个捕获组后追加内容 */
    private String appendAfterGroup1(String script, String regex, String suffix) {
        Matcher matcher = Pattern.compile(regex).matcher(script);
        if (!matcher.find()) {
            return script;
        }
        int pos = matcher.end(1);
        return script.substring(0, pos) + suffix + script.substring(pos);
    }

    private String patchGetDetailForSystemDisplay(String script) {
        if (script.contains(GETDETAIL_ENRICH_MARKER)) {
            return script;
        }
        String enrichCall = "\n      // " + GETDETAIL_ENRICH_MARKER + "\n"
                + "      await (typeof enrichSystemDisplayFields === 'function' ? enrichSystemDisplayFields() : __lcEnrichSystemDisplayFields());";
        String patched = appendAfterGroup1(script,
                "(Object\\.keys\\(form\\)\\.forEach\\(\\s*key\\s*=>\\s*\\{[\\s\\S]*?\\}\\s*\\)\\s*;)",
                enrichCall);
        if (!patched.equals(script)) {
            return patched;
        }
        return appendAfterGroup1(script, "(Object\\.assign\\(\\s*form\\s*,\\s*[^)]+\\)\\s*;)", enrichCall);
    }



    /**

     * 为详情/表单页注入 props.id/mode 双兼容逻辑，确保 dynamic-renderer 弹窗打开时能加载数据

     */

    public String injectDetailPagePropsAndLoaders(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        try {
            return doInjectDetailPagePropsAndLoaders(script);
        } catch (Exception e) {
            log.warn("详情页 props/loader 注入失败，已跳过并返回原脚本: {}", e.getMessage());
            return script;
        }
    }

    /**
     * 列表页误注入的 recordId watch 会导致 ReferenceError，在无 getDetail/loadDetail 时移除。
     */
    public String removeOrphanRecordIdWatch(String script) {
        if (StringUtils.isEmpty(script) || script.contains("getDetail") || script.contains("loadDetail")) {
            return script;
        }
        String result = script.replaceAll(
                "(?s)\\nwatch\\(\\(\\) => \\[recordId\\.value, formMode\\.value\\],.*?\\}, \\{ immediate: true \\}\\);\\s*",
                "\n");
        if (!result.equals(script)) {
            log.info("已移除列表页误注入的 recordId watch");
        }
        return result;
    }

    private String doInjectDetailPagePropsAndLoaders(String script) {
        String result = removeSubTableIdSyncFromRecordIdWatch(script);
        result = ensureComputedInScript(result);
        result = ensureDefineProps(result);
        result = ensureRecordIdAndFormMode(result);
        result = normalizeDetailLoadUrls(result);
        result = ensureDetailIdFromProps(result);
        result = removeSubTableIdSyncFromRecordIdWatch(result);
        result = normalizeRecordIdWatch(result);
        result = ensureWatchImport(result);
        result = injectFormSubmitSuccessHandler(result);
        result = ensureRouteAndRouterSetup(result);
        log.info("已为详情/表单页注入 props.id/mode 双兼容及 recordId 数据加载监听");
        return result;
    }

    private String injectFormSubmitSuccessHandler(String script) {
        if (StringUtils.isEmpty(script) || script.contains("handleFormSubmitSuccess")) {
            return script;
        }
        String handler = "\nconst handleFormSubmitSuccess = (savedId) => {\n"
                + "  const targetId = savedId || recordId.value;\n"
                + "  emit('success', targetId);\n"
                + "  if (!props.id) {\n"
                + "    router.replace({ path: route.path, query: { ...route.query, mode: 'view', id: targetId } });\n"
                + "  }\n"
                + "};\n";
        if (script.contains("onMounted(")) {
            return insertBeforeGroup1(script, "(onMounted\\()", handler);
        }
        return script + handler;
    }

    private String ensureDefineProps(String script) {
        if (script.contains("defineProps")) {
            if (!script.contains("const props = defineProps") && !script.contains("const props=defineProps")) {
                return script.replaceFirst("defineProps\\(", "const props = defineProps(");
            }
            return script;
        }
        String propsBlock = "\n" + DEFINE_PROPS_LINE + "\n"
                + (script.contains("defineEmits") ? "" : "const emit = defineEmits(['success']);\n");
        return insertAfterRouteSetup(script, propsBlock);
    }

    private String ensureRecordIdAndFormMode(String script) {
        if (!hasRecordIdDeclaration(script)) {
            StringBuilder block = new StringBuilder(RECORD_ID_COMPUTED).append("\n");
            if (!hasFormModeDeclaration(script)) {
                block.append(FORM_MODE_COMPUTED).append("\n");
            }
            String blockStr = block.toString();
            
            Pattern propsPattern = Pattern.compile("(const props\\s*=\\s*defineProps\\([^;]+;?\\s*\\r?\\n?)");
            Matcher propsMatcher = propsPattern.matcher(script);
            if (propsMatcher.find()) {
                return script.substring(0, propsMatcher.end()) + blockStr + script.substring(propsMatcher.end());
            }
            
            Pattern propsPattern2 = Pattern.compile("(const props\\s*=\\s*__props;?\\s*\\r?\\n?)");
            Matcher propsMatcher2 = propsPattern2.matcher(script);
            if (propsMatcher2.find()) {
                return script.substring(0, propsMatcher2.end()) + blockStr + script.substring(propsMatcher2.end());
            }
            
            return insertAfterRouteSetup(script, blockStr);
        }
        // 已有 ref(...) 风格的 recordId → 升级为 computed
        if (script.contains("const recordId = ref(")) {
            Pattern recordRefPattern = Pattern.compile("(const recordId\\s*=\\s*ref\\([^;]+;?\\s*\\r?\\n?)");
            Matcher recordRefMatcher = recordRefPattern.matcher(script);
            if (recordRefMatcher.find()) {
                script = script.substring(0, recordRefMatcher.start()) + RECORD_ID_COMPUTED + "\n" + script.substring(recordRefMatcher.end());
            }
        } else if (!Pattern.compile("const\\s+recordId\\s*=\\s*computed\\s*\\(").matcher(script).find()) {
            // 普通常量赋值（如 const recordId = route.params.id || ...）→ 同样升级为 computed
            // 这样可避免 watch(() => [recordId.value, ...]) 注入后出现 ReferenceError
            Pattern plainPattern = Pattern.compile("(?m)^[ \\t]*const\\s+recordId\\s*=[^;\\n]+;?[ \\t]*\\r?\\n?");
            Matcher plainMatcher = plainPattern.matcher(script);
            if (plainMatcher.find()) {
                log.info("将普通常量 recordId 升级为 computed 声明，避免 recordId.value 的 ReferenceError");
                script = script.substring(0, plainMatcher.start()) + RECORD_ID_COMPUTED + "\n" + script.substring(plainMatcher.end());
            }
        }
        if (!hasFormModeDeclaration(script)) {
            return insertAfterRouteSetup(script, FORM_MODE_COMPUTED + "\n");
        }
        // 平台 CRUD 注入的 ref('add') 不会随 props.mode / route.query.mode 变化，须升级为 computed
        if (Pattern.compile("const\\s+formMode\\s*=\\s*ref\\s*\\(\\s*['\"]add['\"]\\s*\\)").matcher(script).find()) {
            Pattern formModeRefPattern = Pattern.compile("(const\\s+formMode\\s*=\\s*ref\\s*\\(\\s*['\"]add['\"]\\s*\\)\\s*;?\\s*\\r?\\n?)");
            Matcher formModeRefMatcher = formModeRefPattern.matcher(script);
            if (formModeRefMatcher.find()) {
                log.info("将 formMode ref('add') 升级为 computed，以支持查看/修改/复制模式数据加载");
                script = script.substring(0, formModeRefMatcher.start()) + FORM_MODE_COMPUTED + "\n"
                        + script.substring(formModeRefMatcher.end());
            }
        }
        return script;
    }

    private boolean hasRecordIdDeclaration(String script) {
        return Pattern.compile("^[ \\t]*const\\s+recordId\\s*=", Pattern.MULTILINE).matcher(script).find();
    }

    private boolean hasFormModeDeclaration(String script) {
        return Pattern.compile("^[ \\t]*const\\s+formMode\\s*=", Pattern.MULTILINE).matcher(script).find();
    }

    private String ensureDetailIdFromProps(String script) {
        String result = script;
        result = result.replaceAll(
                "const id = route\\.params\\.id \\|\\| route\\.query\\.id \\|\\| ''",
                "const id = props.id || route.params.id || route.query.id || ''");
        result = result.replaceAll(
                "const id = route\\.query\\.id \\|\\| route\\.params\\.id \\|\\| ''",
                "const id = props.id || route.params.id || route.query.id || ''");
        return result;
    }

    private static final java.util.Set<String> NON_DETAIL_ID_VARS = new java.util.HashSet<>(
            java.util.Arrays.asList("draftCategoryId", "pendingCategoryId", "categoryId", "formId"));

    /** 子表弹窗 dynamic-renderer 的 id（detailNrmxFormId 等），非主表 getDetail 主键。 */
    private static final Pattern SUB_TABLE_DIALOG_FORM_ID = Pattern.compile("^detail[A-Z][a-zA-Z0-9]*FormId$");

    /**
     * 移除 recordId watch 中误同步子表弹窗 FormId 的行（会导致 TDZ 且语义错误）。
     */
    private String removeSubTableIdSyncFromRecordIdWatch(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        String result = script.replaceAll(
                "(?m)^[ \\t]*detail[A-Z][a-zA-Z0-9]*FormId\\.value = newId;\\s*\\r?\\n?", "");
        if (!result.equals(script)) {
            log.info("已移除 recordId watch 中误注入的子表 detail*FormId 同步赋值");
        }
        return result;
    }

    private String detectDetailIdVar(String script) {
        String loadBody = extractFunctionBody(script, "getDetail");
        if (StringUtils.isEmpty(loadBody)) {
            loadBody = extractFunctionBody(script, "loadDetail");
        }
        if (StringUtils.isEmpty(loadBody)) {
            return null;
        }
        if (loadBody.contains("recordId.value") || loadBody.contains("recordId?.value")) {
            return null;
        }
        Pattern p = Pattern.compile("const\\s+([a-zA-Z][a-zA-Z0-9]*Id)\\s*=\\s*ref\\s*\\(");
        Matcher m = p.matcher(script);
        while (m.find()) {
            String name = m.group(1);
            if (NON_DETAIL_ID_VARS.contains(name) || "recordId".equals(name)) {
                continue;
            }
            if (SUB_TABLE_DIALOG_FORM_ID.matcher(name).matches()) {
                continue;
            }
            if (loadBody.contains(name + ".value") || loadBody.contains(name + "?.")) {
                return name;
            }
        }
        return null;
    }

    private String extractFunctionBody(String script, String fnName) {
        int declIdx = script.indexOf("const " + fnName + " =");
        if (declIdx < 0) {
            declIdx = script.indexOf("async function " + fnName);
        }
        if (declIdx < 0) {
            return null;
        }
        int braceStart = script.indexOf('{', declIdx);
        if (braceStart < 0) {
            return null;
        }
        int depth = 0;
        for (int i = braceStart; i < script.length(); i++) {
            char c = script.charAt(i);
            if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0) {
                    return script.substring(braceStart, i + 1);
                }
            }
        }
        return null;
    }

    private String normalizeDetailLoadUrls(String script) {
        String result = script;
        result = result.replaceAll(
                "const id = route\\.query\\.id \\|\\| route\\.params\\.id",
                "const id = recordId.value");
        result = result.replaceAll(
                "`/lowCode/data/\\$\\{tableName\\.value\\}/\\$\\{route\\.query\\.id(?: \\|\\| route\\.params\\.id)?\\}`",
                Matcher.quoteReplacement("`/lowCode/data/${tableName.value}/${recordId.value}`"));
        result = result.replaceAll(
                "'/lowCode/data/' \\+ tableName\\.value \\+ '/' \\+ \\(route\\.query\\.id \\|\\| route\\.params\\.id\\)",
                "'/lowCode/data/' + tableName.value + '/' + recordId.value");
        return result;
    }

    private String buildRecordIdWatchBlock(String script) {
        String detailIdVar = detectDetailIdVar(script);
        StringBuilder watchBlock = new StringBuilder(
                "watch(() => [recordId.value, formMode.value], ([newId, newMode]) => {\n");
        watchBlock.append("  if (typeof isReadOnly !== 'undefined') isReadOnly.value = newMode === 'view';\n");
        watchBlock.append("  if (typeof isReadonly !== 'undefined') isReadonly.value = newMode === 'view';\n");
        watchBlock.append("  if (newId && !['add', 'relate'].includes(newMode)) {\n");
        if (StringUtils.isNotEmpty(detailIdVar)) {
            watchBlock.append("    ").append(detailIdVar).append(".value = newId;\n");
        } else if (script.contains("form.id")) {
            watchBlock.append("    form.id = newId;\n");
        }
        watchBlock.append("    if (typeof isNew !== 'undefined') isNew.value = false;\n");
        watchBlock.append("    if (typeof getDetail === 'function') getDetail();\n");
        watchBlock.append("    else if (typeof loadDetail === 'function') loadDetail();\n");
        watchBlock.append("  }\n");
        watchBlock.append("}, { immediate: true });\n");
        return watchBlock.toString();
    }

    /**
     * 移除全部 recordId watch 并插入唯一规范块，修复 AI 产出或历史 patch 导致的括号错位。
     */
    public String normalizeRecordIdWatch(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        boolean needsWatch = script.contains("getDetail") || script.contains("loadDetail");
        if (!needsWatch) {
            String stripped = LowcodeVueTextUtil.removeAllRecordIdWatchBlocks(script);
            if (!stripped.equals(script)) {
                log.info("详情页无 getDetail/loadDetail，已移除 recordId watch");
            }
            return stripped;
        }
        String canonical = buildRecordIdWatchBlock(script);
        boolean hadWatch = script.contains("watch(() => [recordId.value");
        String stripped = hadWatch ? LowcodeVueTextUtil.removeAllRecordIdWatchBlocks(script) : script;
        String result = insertCanonicalRecordIdWatch(stripped, canonical);
        if (!result.equals(script)) {
            log.info("已规范化 recordId watch 块（{}）", hadWatch ? "替换" : "新增");
        }
        return result;
    }

    private String insertCanonicalRecordIdWatch(String script, String canonical) {
        String block = canonical.endsWith("\n") ? canonical : canonical + "\n";
        int crudEndIdx = script.indexOf(LowcodeSfcScriptContract.PLATFORM_CRUD_END);
        if (crudEndIdx >= 0) {
            return script.substring(0, crudEndIdx) + block + script.substring(crudEndIdx);
        }
        int crudStartIdx = script.indexOf(LowcodeSfcScriptContract.PLATFORM_CRUD_START);
        if (crudStartIdx >= 0) {
            int insertPos = crudStartIdx + LowcodeSfcScriptContract.PLATFORM_CRUD_START.length();
            while (insertPos < script.length()
                    && (script.charAt(insertPos) == '\n' || script.charAt(insertPos) == '\r')) {
                insertPos++;
            }
            return script.substring(0, insertPos) + "\n" + block + script.substring(insertPos);
        }
        Pattern mountedPattern = Pattern.compile("(onMounted\\([^)]*\\)\\s*;?\\s*\\r?\\n?)");
        Matcher mountedMatcher = mountedPattern.matcher(script);
        if (mountedMatcher.find()) {
            int pos = mountedMatcher.start(1);
            return script.substring(0, pos) + block + script.substring(pos);
        }
        return script + "\n" + block;
    }

    private String ensureRouteAndRouterSetup(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        boolean needsRouter = script.contains("router.") && !Pattern.compile("^[ \\t]*const\\s+router\\s*=", Pattern.MULTILINE).matcher(script).find();
        boolean needsRoute = script.contains("route.") && !Pattern.compile("^[ \\t]*const\\s+route\\s*=", Pattern.MULTILINE).matcher(script).find();

        if (!needsRoute && !needsRouter) {
            return script;
        }

        Pattern vueRouterImport = Pattern.compile("import\\s*\\{([^}]*)\\}\\s*from\\s*['\"]vue-router['\"]");
        Matcher matcher = vueRouterImport.matcher(script);
        
        String result = script;
        if (matcher.find()) {
            String importList = matcher.group(1);
            boolean hasRouteImport = importList.contains("useRoute");
            boolean hasRouterImport = importList.contains("useRouter");
            
            List<String> importsToAdd = new ArrayList<>();
            if (needsRoute && !hasRouteImport) {
                importsToAdd.add("useRoute");
            }
            if (needsRouter && !hasRouterImport) {
                importsToAdd.add("useRouter");
            }
            
            if (!importsToAdd.isEmpty()) {
                String patched = matcher.group(0).replaceFirst("\\{", "{ " + String.join(", ", importsToAdd) + ", ");
                result = result.replace(matcher.group(0), patched);
            }
        } else {
            List<String> imports = new ArrayList<>();
            if (needsRoute) imports.add("useRoute");
            if (needsRouter) imports.add("useRouter");
            if (!imports.isEmpty()) {
                result = "import { " + String.join(", ", imports) + " } from 'vue-router';\n" + result;
            }
        }

        StringBuilder decls = new StringBuilder();
        if (needsRoute && !result.contains("const route = useRoute()")) {
            decls.append("const route = useRoute();\n");
        }
        if (needsRouter && !result.contains("const router = useRouter()")) {
            decls.append("const router = useRouter();\n");
        }
        if (decls.length() > 0) {
            Pattern routerImport = Pattern.compile("import\\s*\\{[^}]*\\}\\s*from\\s*['\"]vue-router['\"];?\\s*\\r?\\n?");
            Matcher rim = routerImport.matcher(result);
            if (rim.find()) {
                String matchedStr = rim.group();
                String normalizedImport = matchedStr.trim();
                if (!normalizedImport.endsWith(";")) {
                    normalizedImport += ";";
                }
                normalizedImport += "\n";
                result = result.replace(matchedStr, normalizedImport + decls.toString());
            } else {
                result = decls.toString() + result;
            }
        }
        return result;
    }

    public String ensureWatchImport(String script) {
        if (StringUtils.isEmpty(script) || !script.contains("watch(")) {
            return script;
        }
        Pattern vueImport = Pattern.compile("import\\s*\\{([^}]*)\\}\\s*from\\s*['\"]vue['\"]");
        Matcher matcher = vueImport.matcher(script);
        if (matcher.find()) {
            String importList = matcher.group(1);
            if (Pattern.compile("\\bwatch\\b").matcher(importList).find()) {
                return script;
            }
            String patched = matcher.group(0).replaceFirst("\\{", "{ watch, ");
            return script.replace(matcher.group(0), patched);
        }
        return "import { watch } from 'vue';\n" + script;
    }

    private String insertAfterRouteSetup(String script, String block) {
        Pattern routePattern = Pattern.compile("(const route\\s*=\\s*useRoute\\(\\);?\\s*\\r?\\n?)");
        Matcher routeMatcher = routePattern.matcher(script);
        if (routeMatcher.find()) {
            return script.substring(0, routeMatcher.end()) + block + script.substring(routeMatcher.end());
        }
        Pattern routerPattern = Pattern.compile("(const router\\s*=\\s*useRouter\\(\\);?\\s*\\r?\\n?)");
        Matcher routerMatcher = routerPattern.matcher(script);
        if (routerMatcher.find()) {
            return script.substring(0, routerMatcher.end()) + block + script.substring(routerMatcher.end());
        }
        return block + script;
    }

    private String ensureComputedInScript(String script) {
        if (script.contains("computed")) {
            return script;
        }
        if (script.contains("window.__HC_VUE__")) {
            return script.replaceFirst("const \\{", "const { computed, ");
        }
        if (script.contains("from 'vue'") || script.contains("from \"vue\"")) {
            return script.replaceFirst("(import\\s*\\{)", "$1 computed, ");
        }
        return "import { computed } from 'vue';\n" + script;
    }
}


