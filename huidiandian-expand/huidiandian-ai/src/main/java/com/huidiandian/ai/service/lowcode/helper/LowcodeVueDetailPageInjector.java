package com.huidiandian.ai.service.lowcode.helper;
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
            if (result.contains(SYSTEM_INFO_MARKER)) {
                return result;
            }
            result = injectSystemInfoHelperBlock(result);
            result = patchGetDetailForSystemDisplay(result);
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
                + "const __lcResolveDeptTreeLabel = (tree, id) => {\n"
                + "  if (id === undefined || id === null || id === '' || !tree?.length) return '';\n"
                + "  const stack = [...tree];\n"
                + "  while (stack.length) {\n"
                + "    const node = stack.pop();\n"
                + "    if (String(node.id) === String(id)) return node.label || node.deptName || node.name || '';\n"
                + "    if (node.children?.length) stack.push(...node.children);\n"
                + "  }\n"
                + "  return '';\n"
                + "};\n"
                + "const __lcLoadDeptTreeCache = async () => {\n"
                + "  if (__lcDeptTreeCache) return __lcDeptTreeCache;\n"
                + "  try {\n"
                + "    const res = await request.get('/system/user/deptTree');\n"
                + "    if (res.code === 200) __lcDeptTreeCache = res.data || [];\n"
                + "  } catch (e) { /* ignore */ }\n"
                + "  return __lcDeptTreeCache || [];\n"
                + "};\n"
                + "const __lcFirstExistingKey = (obj, keys) => {\n"
                + "  for (const k of keys) {\n"
                + "    if (k && Object.prototype.hasOwnProperty.call(obj, k)) return k;\n"
                + "  }\n"
                + "  return '';\n"
                + "};\n"
                + "const __lcIsEmpty = (v) => v === undefined || v === null || v === '';\n"
                + "const __lcTryFillDisplayFromId = (tree, idKey, idVal) => {\n"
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
                + "};\n"
                + "const __lcEnrichSystemDisplayFields = async () => {\n"
                + "  const tree = await __lcLoadDeptTreeCache();\n"
                + "  Object.keys(form || {}).forEach((key) => {\n"
                + "    if (!key || !/(?:_id|Id)$/.test(key)) return;\n"
                + "    const idVal = form[key];\n"
                + "    if (__lcIsEmpty(idVal)) return;\n"
                + "    __lcTryFillDisplayFromId(tree, key, idVal);\n"
                + "  });\n"
                + "};\n"
                + "const __lcFillSystemDisplayFieldsForAdd = async () => {\n"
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
                + "};\n"
                + "watch(() => formMode.value, (mode) => {\n"
                + "  if (mode === 'add' || mode === 'copy') {\n"
                + "    if (typeof fillSystemDisplayFieldsForAdd === 'function') fillSystemDisplayFieldsForAdd();\n"
                + "    else __lcFillSystemDisplayFieldsForAdd();\n"
                + "  }\n"
                + "}, { immediate: true });\n";
        if (script.contains("onMounted(")) {
            return insertBeforeGroup1(script, "(onMounted\\()", block);
        }
        return script + block;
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
        if (script.contains("__lcEnrichSystemDisplayFields(")
                || script.contains("typeof enrichSystemDisplayFields")
                || script.contains("await enrichSystemDisplayFields();")) {
            return script;
        }
        String enrichCall = "\n      await (typeof enrichSystemDisplayFields === 'function' ? enrichSystemDisplayFields() : __lcEnrichSystemDisplayFields());";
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

    private String doInjectDetailPagePropsAndLoaders(String script) {
        String result = ensureComputedInScript(script);
        result = ensureRouteSetup(result);
        result = ensureDefineProps(result);
        result = ensureRecordIdAndFormMode(result);
        result = normalizeDetailLoadUrls(result);
        result = ensureRecordIdWatch(result);
        result = ensureWatchImport(result);
        result = injectFormSubmitSuccessHandler(result);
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
        if (!script.contains("recordId")) {
            String block = RECORD_ID_COMPUTED + "\n" + FORM_MODE_COMPUTED + "\n";
            if (script.contains("const props = defineProps")) {
                return script.replaceFirst("(const props = defineProps\\([^;]+;\\s*\\n)", "$1" + block);
            }
            return insertAfterRouteSetup(script, block);
        }
        if (!script.contains("props.id") && !script.contains("props?.id")) {
            String block = RECORD_ID_COMPUTED + "\n" + FORM_MODE_COMPUTED + "\n";
            if (script.contains("const recordId = ref(")) {
                return script.replaceFirst("const recordId = ref\\([^;]+;\\s*\\n", block);
            }
            if (script.contains("const recordId = computed(")) {
                return script.replaceFirst("const recordId = computed\\([^;]+;\\s*\\n", RECORD_ID_COMPUTED + "\n");
            }
            return insertAfterRouteSetup(script, block);
        }
        if (!script.contains("const formMode = computed")) {
            return insertAfterRouteSetup(script, FORM_MODE_COMPUTED + "\n");
        }
        return script;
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

    private String ensureRecordIdWatch(String script) {
        if (script.contains("watch(() => [recordId.value") || script.contains("watch(recordId")) {
            return script;
        }
        String watchBlock = "\nwatch(() => [recordId.value, formMode.value], ([newId, newMode]) => {\n"
                + "  if (newId && !['add', 'relate'].includes(newMode)) {\n"
                + "    if (typeof getDetail === 'function') getDetail();\n"
                + "    else if (typeof loadDetail === 'function') loadDetail();\n"
                + "  }\n"
                + "}, { immediate: true });\n";
        if (script.contains("onMounted(")) {
            return script.replaceFirst("(onMounted\\()", watchBlock + "$1");
        }
        return script + watchBlock;
    }

    private String ensureRouteSetup(String script) {
        if (script.contains("useRoute()")) {
            return script;
        }
        String routeBlock = "const route = useRoute();\n";
        if (script.contains("useRouter()")) {
            return script.replaceFirst("(const router = useRouter\\(\\);\\s*\\n)", "$1" + routeBlock);
        }
        if (script.contains("from 'vue-router'") || script.contains("from \"vue-router\"")) {
            return "const route = useRoute();\n" + script;
        }
        return "import { useRoute } from 'vue-router';\nconst route = useRoute();\n" + script;
    }

    private String ensureWatchImport(String script) {
        if (!script.contains("watch(")) {
            return script;
        }
        if (script.contains(" watch,") || script.contains(" watch }") || script.contains("{ watch,")
                || script.contains(", watch,") || script.contains(", watch }")) {
            return script;
        }
        if (script.contains("from 'vue'") || script.contains("from \"vue\"")) {
            return script.replaceFirst("(import\\s*\\{)", "$1 watch, ");
        }
        return "import { watch } from 'vue';\n" + script;
    }

    private String insertAfterRouteSetup(String script, String block) {
        if (script.contains("const route = useRoute()")) {
            return script.replaceFirst("(const route = useRoute\\(\\);\\s*\\n)", "$1" + block);
        }
        if (script.contains("const router = useRouter()")) {
            return script.replaceFirst("(const router = useRouter\\(\\);\\s*\\n)", "$1" + block);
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


