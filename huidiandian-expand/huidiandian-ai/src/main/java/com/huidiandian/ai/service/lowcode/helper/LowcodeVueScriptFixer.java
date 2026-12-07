package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * Vue 脚本修正与规范化辅助类（基于 LcList/LcForm 高阶组件简化版）
 * 
 * @author huidiandian
 */
@Component
public class LowcodeVueScriptFixer {

    private static final Logger log = LoggerFactory.getLogger(LowcodeVueScriptFixer.class);

    private static final Pattern ROUTE_USAGE_PATTERN = Pattern
            .compile("\\broute\\.(?:query|params|path|fullPath|hash|meta)\\b");
    private static final Pattern ROUTE_DECL_PATTERN = Pattern.compile("\\b(?:const|let|var)\\s+route\\b");
    private static final Pattern ROUTER_USAGE_PATTERN = Pattern
            .compile("\\brouter\\.(?:push|replace|go|back|forward|resolve)\\b");
    private static final Pattern ROUTER_DECL_PATTERN = Pattern.compile("\\b(?:const|let|var)\\s+router\\b");

    /**
     * 匹配并清除 Vue 页面中由于 AI 幻觉误写在 setup 顶层的非法 mode 判断 return 语句。
     */
    private static final Pattern ORPHAN_MODE_RETURN_PATTERN = Pattern.compile(
            "(?s)(?:const|let|var)\\s+(\\w+)\\s*=\\s*\\(?\\s*props\\.mode\\s*\\|\\|[^;\\n]+;?\\s*"
                    + "if\\s*\\(\\s*\\[\\s*'edit'\\s*,\\s*'update'\\s*,\\s*'modify'\\s*\\]\\s*\\.includes\\(\\s*\\1\\s*\\)\\s*\\)\\s*return\\s*['\"]update['\"]\\s*;?\\s*"
                    + "if\\s*\\(\\s*\\[\\s*'add'\\s*,\\s*'create'\\s*,\\s*'new'\\s*\\]\\s*\\.includes\\(\\s*\\1\\s*\\)\\s*\\)\\s*return\\s*['\"]add['\"]\\s*;?\\s*"
                    + "if\\s*\\(\\s*\\[\\s*'view'\\s*,\\s*'detail'\\s*,\\s*'read'\\s*\\]\\s*\\.includes\\(\\s*\\1\\s*\\)\\s*\\)\\s*return\\s*['\"]view['\"]\\s*;?");

    public String normalizeGeneratedScript(String script, String template, String originalSource, String formPagePath,
            String jsonConfig, List<SysLcDataService> services,
            String step11Result, Map<String, String> fieldMapping, SysLcPageSource source, String formBindingsResult) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }

        // 清理 setup 顶层非法的无头 mode 判断 return 语句，防止 Vite dry-run 报错 'return' outside of
        // function。不可误伤 const formMode = computed(() => { ... }) 内部的同构代码。
        String cleanScript = script;
        if (cleanScript.contains("return 'update'") || cleanScript.contains("return \"update\"")) {
            Matcher matcher = ORPHAN_MODE_RETURN_PATTERN.matcher(cleanScript);
            StringBuffer sb = new StringBuffer();
            boolean removed = false;
            while (matcher.find()) {
                if (isInsideComputedCall(cleanScript, matcher.start())) {
                    matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
                    continue;
                }
                log.info("检测到顶层非法的 mode 判断 return 语句，已自动清除。变量名: {}", matcher.group(1));
                matcher.appendReplacement(sb, "");
                removed = true;
            }
            if (removed) {
                matcher.appendTail(sb);
                cleanScript = sb.toString();
            }
        }

        String normalized = LowcodeVueTextUtil.stripTypeScriptAssertions(cleanScript);
        normalized = LowcodeVueTextUtil.repairMultilineStringLiterals(normalized);
        normalized = normalized.replaceAll("res\\.code\\s*===\\s*0\\b", "res.code === 200");
        normalized = normalized.replaceAll("res\\.code\\s*==\\s*0\\b", "res.code === 200");

        // 主表主键路由契约：臆造 query 键（reportId 等）纠偏为平台标准 id
        normalized = normalizeMainTableRouteIdContract(normalized);

        // 动态注入基础变量与缺失的高阶函数
        normalized = patchHighCodeVariables(normalized, template, source);

        // 兜底清理孤立 reactive 残留字段行
        normalized = LowcodeVueTextUtil.repairOrphanReactiveOpenings(normalized);
        // 对象字面量未闭合就写入语句（如 queryParams={...x, fetchData()}）→ Vite expected ","
        normalized = LowcodeVueTextUtil.repairStatementIntrudingObjectLiterals(normalized);
        // 顶层重复 const（如 const map = {...}）确定性去重，避免烧 AI 修复轮次
        normalized = LowcodeVueTextUtil.deduplicateConstDeclarations(normalized);

        return normalized;
    }

    public String normalizeTemplateFormBindings(String template, SysLcPageSource source) {
        if (StringUtils.isEmpty(template)) {
            return template;
        }
        // 自动将 <el-button> 强转为 <lc-button> 并兜底补全缺失的 link 路由属性
        template = normalizeLcButtonsAndLinks(template, source);
        // 确定性去掉 lc-list 上禁止的 show-search=false（AI 常误关内置查询面板）
        template = LowcodeVueTextUtil.stripForbiddenLcListShowSearchFalse(template);
        // 确定性去掉 lc-list 内部插槽（#card/#toolbar 等），统一自闭合
        template = LowcodeVueTextUtil.stripLcListInnerSlots(template);
        // 确定性去掉 lc-list 外部多余查询区（AI 常手写 el-form + queryParams）
        template = LowcodeVueTextUtil.stripRedundantPageLevelQueryFormsOutsideLcList(template);
        // 确定性去掉 show-tree 时外层空白侧栏占位（AI 常再画 zone-left_tree 空壳）
        template = LowcodeVueTextUtil.stripEmptyOuterSidebarZonesWhenLcListShowTree(template);
        // 列表/链接上臆造的主表主键 query 键纠偏为 id（与内容页 recordId 读取一致）
        template = normalizeMainTableRouteIdContract(template);
        if (!template.toLowerCase().contains("<lc-form")) {
            return template;
        }

        boolean isMasterDetail = source != null && "master_detail".equals(source.getPageType());
        String targetIdBind = isMasterDetail ? ":id=\"activeId\"" : ":id=\"recordId\"";
        String targetModeBind = isMasterDetail ? ":mode=\"activeMode\"" : ":mode=\"formMode\"";

        Pattern formPattern = Pattern.compile("(?i)<lc-form\\b([^>]*)>");
        Matcher matcher = formPattern.matcher(template);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String attrs = matcher.group(1);
            boolean isSelfClosing = matcher.group(0).endsWith("/>");
            if (attrs.endsWith("/")) {
                attrs = attrs.substring(0, attrs.length() - 1);
            }

            // 处理 id 绑定
            Pattern idPattern = Pattern.compile("(?::id|\\bid)\\s*=\\s*\"[^\"]*\"|(?::id|\\bid)\\s*=\\s*'[^']*'");
            Matcher idMatcher = idPattern.matcher(attrs);
            if (idMatcher.find()) {
                attrs = idMatcher.replaceAll(targetIdBind);
            } else {
                attrs = attrs + " " + targetIdBind;
            }

            // 处理 mode 绑定
            Pattern modePattern = Pattern
                    .compile("(?::mode|\\bmode)\\s*=\\s*\"[^\"]*\"|(?::mode|\\bmode)\\s*=\\s*'[^']*'");
            Matcher modeMatcher = modePattern.matcher(attrs);
            if (modeMatcher.find()) {
                attrs = modeMatcher.replaceAll(targetModeBind);
            } else {
                attrs = attrs + " " + targetModeBind;
            }

            // 规范化空格，避免由于追加属性导致多空格
            attrs = attrs.replaceAll("\\s+", " ").trim();
            // 如果是自闭合标签，在末尾加上斜杠
            String replacement;
            if (isSelfClosing) {
                replacement = "<lc-form " + attrs + " />";
            } else {
                replacement = "<lc-form " + attrs + ">";
            }
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    /**
     * 自动将模板中的 <el-button> 转换为平台规范组件 <lc-button>，并兜底补全缺失的 link 路由属性。
     */
    public String normalizeLcButtonsAndLinks(String template, SysLcPageSource source) {
        if (StringUtils.isEmpty(template)) {
            return template;
        }
        String fixed = template;
        if (fixed.contains("<el-button")) {
            fixed = fixed.replaceAll("<el-button\\b", "<lc-button");
            fixed = fixed.replaceAll("</el-button>", "</lc-button>");
            log.info("已自动将模板中的 <el-button> 转换为 <lc-button>");
        }
        if (fixed.contains("<lc-button")) {
            String defaultTable = extractTableNameFromTemplate(fixed, source);
            String fallbackLink = StringUtils.isNotEmpty(defaultTable)
                    ? "/dynamic/" + defaultTable + "/list"
                    : "/dynamic/common/list";

            Pattern btnPattern = Pattern.compile("(?i)<lc-button\\b([^>]*?)(\\s*/?>)");
            Matcher matcher = btnPattern.matcher(fixed);
            StringBuffer sb = new StringBuffer();
            while (matcher.find()) {
                String attrs = matcher.group(1);
                String closing = matcher.group(2);
                boolean hasLink = attrs.contains("link=") || attrs.contains(":link=");
                boolean isSubmit = attrs.contains("native-type=\"submit\"") || attrs.contains("native-type='submit'");

                if (!hasLink && !isSubmit) {
                    attrs = attrs + " link=\"" + fallbackLink + "\"";
                }
                matcher.appendReplacement(sb, Matcher.quoteReplacement("<lc-button" + attrs + closing));
            }
            matcher.appendTail(sb);
            fixed = sb.toString();
        }
        return fixed;
    }

    /**
     * 平台主表主键路由契约：列表传参与内容页取参统一为 {@code id}（另可有 {@code mode}）。
     * <p>
     * AI 常臆造 {@code reportId}/{@code bizId} 等，导致列表 {@code ?id=} 与内容页 {@code route.query.reportId}
     * 不一致；此处做确定性纠偏。保留工作流键 {@code instanceId}/{@code taskId}。
     */
    static String normalizeMainTableRouteIdContract(String source) {
        if (StringUtils.isEmpty(source)) {
            return source;
        }
        String fixed = source;
        // route.query.reportId / route.params.bizId → *.id
        fixed = INVENTED_MAIN_ID_ROUTE_ACCESS.matcher(fixed).replaceAll("route.$1.id");
        // ?reportId= / &reportId= → id=
        fixed = INVENTED_MAIN_ID_QUERY_STRING.matcher(fixed).replaceAll("$1id=");
        // query: { reportId: row.id → query: { id: row.id
        fixed = INVENTED_MAIN_ID_QUERY_OBJECT.matcher(fixed).replaceAll("$1id:");
        return fixed;
    }

    /** AI 常见臆造的主表主键 query/params 访问 */
    private static final Pattern INVENTED_MAIN_ID_ROUTE_ACCESS = Pattern.compile(
            "\\broute\\.(query|params)\\.(reportId|recordId|mainId|bizId|dataId|formId|entityId)\\b");

    /** URL query 串中的臆造主键键名 */
    private static final Pattern INVENTED_MAIN_ID_QUERY_STRING = Pattern.compile(
            "([?&])(reportId|recordId|mainId|bizId|dataId|formId|entityId)=");

    /** 对象字面量中的臆造主键键（常出现在 router/query 构造） */
    private static final Pattern INVENTED_MAIN_ID_QUERY_OBJECT = Pattern.compile(
            "(\\bquery\\s*:\\s*\\{[^\\}]*?)\\b(reportId|recordId|mainId|bizId|dataId|formId|entityId)\\s*:");

    private String stripVariableDeclaration(String script, String varName) {
        if (StringUtils.isEmpty(script) || !script.contains(varName)) {
            return script;
        }
        // 优先按完整块剥离 computed/ref/reactive（含多行箭头函数体）。
        // 若先用单行正则，会只删掉 "const formMode = computed(() => {"，
        // 留下 "return ...; });" 导致 Vite 报 'return' outside of function。
        Pattern complexPattern = Pattern.compile(
                "(?m)^\\s*(?:const|let|var)\\s+" + Pattern.quote(varName) + "\\s*=\\s*(?:computed|ref|reactive)\\s*\\(");
        Matcher cm = complexPattern.matcher(script);
        if (cm.find()) {
            int start = cm.start();
            int openParen = script.indexOf('(', cm.end() - 1);
            if (openParen >= 0) {
                int closeParen = findMatchingParenEnd(script, openParen);
                if (closeParen >= 0) {
                    int end = closeParen + 1;
                    if (end < script.length() && script.charAt(end) == ';') {
                        end++;
                    }
                    while (end < script.length() && (script.charAt(end) == '\r' || script.charAt(end) == '\n')) {
                        end++;
                    }
                    return script.substring(0, start) + script.substring(end);
                }
            }
        }

        // 单行声明（须已在同行闭合，避免误伤多行块首行）
        Pattern p = Pattern
                .compile("(?m)^\\s*(?:const|let|var)\\s+" + Pattern.quote(varName) + "\\s*=([^\\n\\r]+);?\\r?\\n?");
        Matcher m = p.matcher(script);
        if (m.find()) {
            String rhs = m.group(1);
            if (isBalancedOnLine(rhs)) {
                script = script.substring(0, m.start()) + script.substring(m.end());
            }
        }
        return script;
    }

    /** 粗判单行 RHS 括号是否闭合，未闭合则不是完整单行声明。 */
    private boolean isBalancedOnLine(String rhs) {
        if (StringUtils.isEmpty(rhs)) {
            return true;
        }
        int paren = 0;
        int brace = 0;
        int bracket = 0;
        boolean inSingle = false;
        boolean inDouble = false;
        boolean inTemplate = false;
        for (int i = 0; i < rhs.length(); i++) {
            char c = rhs.charAt(i);
            char prev = i > 0 ? rhs.charAt(i - 1) : '\0';
            if (prev == '\\' && (inSingle || inDouble)) {
                continue;
            }
            if (c == '\'' && !inDouble && !inTemplate) {
                inSingle = !inSingle;
                continue;
            }
            if (c == '"' && !inSingle && !inTemplate) {
                inDouble = !inDouble;
                continue;
            }
            if (c == '`' && !inSingle && !inDouble) {
                inTemplate = !inTemplate;
                continue;
            }
            if (inSingle || inDouble || inTemplate) {
                continue;
            }
            if (c == '(') {
                paren++;
            } else if (c == ')') {
                paren--;
            } else if (c == '{') {
                brace++;
            } else if (c == '}') {
                brace--;
            } else if (c == '[') {
                bracket++;
            } else if (c == ']') {
                bracket--;
            }
            if (paren < 0 || brace < 0 || bracket < 0) {
                return false;
            }
        }
        return paren == 0 && brace == 0 && bracket == 0;
    }

    private int findMatchingParenEnd(String str, int openParenIndex) {
        int count = 1;
        for (int i = openParenIndex + 1; i < str.length(); i++) {
            char c = str.charAt(i);
            if (c == '(') {
                count++;
            } else if (c == ')') {
                count--;
                if (count == 0) {
                    return i;
                }
            }
        }
        return -1;
    }

    /** 判断 pos 是否落在某个 computed(...) 调用参数内（含多行箭头函数体）。 */
    private boolean isInsideComputedCall(String script, int pos) {
        if (StringUtils.isEmpty(script) || pos < 0 || pos >= script.length()) {
            return false;
        }
        int from = 0;
        while (true) {
            int idx = script.indexOf("computed(", from);
            if (idx < 0 || idx >= pos) {
                return false;
            }
            int openParen = script.indexOf('(', idx);
            if (openParen < 0) {
                return false;
            }
            int closeParen = findMatchingParenEnd(script, openParen);
            if (closeParen < 0) {
                // 未闭合时视为仍在该 computed 内
                return pos > openParen;
            }
            if (pos > openParen && pos < closeParen) {
                return true;
            }
            from = idx + 1;
        }
    }

    private String patchHighCodeVariables(String script, String template, SysLcPageSource source) {
        if (StringUtils.isEmpty(template)) {
            return script;
        }

        boolean isMasterDetail = source != null && "master_detail".equals(source.getPageType());
        if (template.toLowerCase().contains("<lc-form") && !isMasterDetail) {
            script = stripVariableDeclaration(script, "recordId");
            script = stripVariableDeclaration(script, "formMode");
        }

        StringBuilder inject = new StringBuilder();

        boolean needProps = false;
        boolean needEmit = false;
        boolean needRoute = false;
        boolean needRouter = false;

        if (template.contains("recordId") || template.contains("formMode") || template.contains("handleFormSuccess")
                || template.contains("handleCancel")
                || template.contains("props.id") || template.contains("props.mode")
                || template.toLowerCase().contains("<lc-form")) {
            needProps = true;
            needEmit = true;
            needRoute = true;
            needRouter = true;
        }

        if (ROUTE_USAGE_PATTERN.matcher(script).find() && !ROUTE_DECL_PATTERN.matcher(script).find()) {
            needRoute = true;
        }
        if (ROUTER_USAGE_PATTERN.matcher(script).find() && !ROUTER_DECL_PATTERN.matcher(script).find()) {
            needRouter = true;
        }

        if (needRoute && !script.contains("useRoute")) {
            script = ensureVueRouterNamedImport(script, "useRoute");
        }
        if (needRouter && !script.contains("useRouter")) {
            script = ensureVueRouterNamedImport(script, "useRouter");
        }

        if (needProps && !script.contains("defineProps")) {
            inject.append("const props = defineProps({\n")
                    .append("  id: { type: [String, Number], default: undefined },\n")
                    .append("  mode: { type: String, default: undefined }\n")
                    .append("});\n\n");
        }

        if (needEmit && !script.contains("defineEmits")) {
            inject.append("const emit = defineEmits(['success', 'cancel']);\n\n");
        }

        if (needRoute && !script.contains("const route = useRoute()")) {
            inject.append("const route = useRoute();\n");
        }
        if (needRouter && !script.contains("const router = useRouter()")) {
            inject.append("const router = useRouter();\n");
        }
        if (needRoute || needRouter) {
            inject.append("\n");
        }

        if (template.contains("recordId") && !script.contains("const recordId")) {
            inject.append("const recordId = computed(() => props.id || route.query.id || route.params.id || '');\n\n");
            script = ensureVueNamedImport(script, "computed");
        }

        if (template.contains("formMode") && !script.contains("const formMode")) {
            inject.append("const formMode = computed(() => {\n")
                    .append("  let m = (props.mode || route.query.mode || route.params.mode || '').toString().toLowerCase().trim();\n")
                    .append("  if (['edit', 'update', 'modify'].includes(m)) return 'update';\n")
                    .append("  if (['add', 'create', 'new'].includes(m)) return 'add';\n")
                    .append("  if (['view', 'detail', 'read'].includes(m)) return 'view';\n")
                    .append("  return recordId.value ? 'view' : 'add';\n")
                    .append("});\n\n");
            script = ensureVueNamedImport(script, "computed");
        }

        if (template.contains("activeTab") && !script.contains("const activeTab")) {
            inject.append("const activeTab = ref('basic');\n\n");
            script = ensureVueNamedImport(script, "ref");
        }

        if (template.contains("ref=\"basicFormRef\"") && !script.contains("basicFormRef")) {
            inject.append("const basicFormRef = ref(null);\n");
            script = ensureVueNamedImport(script, "ref");
        }
        if (template.contains("ref=\"itemsListRef\"") && !script.contains("itemsListRef")) {
            inject.append("const itemsListRef = ref(null);\n");
            script = ensureVueNamedImport(script, "ref");
        }
        if (template.contains("ref=\"lcListRef\"") && !script.contains("lcListRef")) {
            inject.append("const lcListRef = ref(null);\n");
            script = ensureVueNamedImport(script, "ref");
        }
        if (template.contains("ref=\"requisitionFormRef\"") && !script.contains("requisitionFormRef")) {
            inject.append("const requisitionFormRef = ref(null);\n");
            script = ensureVueNamedImport(script, "ref");
        }
        if (template.contains("ref=\"ordersListRef\"") && !script.contains("ordersListRef")) {
            inject.append("const ordersListRef = ref(null);\n");
            script = ensureVueNamedImport(script, "ref");
        }

        if (template.contains("requisitionId") && !script.contains("requisitionId")) {
            inject.append("const requisitionId = computed(() => basicFormRef.value?.form?.cgsqd_id || '');\n\n");
            script = ensureVueNamedImport(script, "computed");
        }

        if (template.contains("handleFormSuccess") && !script.contains("handleFormSuccess")) {
            inject.append("const handleFormSuccess = (data) => {\n")
                    .append("  const newId = data?.id || data;\n")
                    .append("  if (newId) {\n")
                    .append("    emit('success', newId);\n")
                    .append("    if (!props.id) {\n")
                    .append("      router.replace({ path: route.path, query: { ...route.query, id: newId } });\n")
                    .append("    }\n")
                    .append("  }\n")
                    .append("};\n\n");
        }

        if (template.contains("handleSave") && !script.contains("handleSave")) {
            inject.append("const handleSave = () => {\n")
                    .append("  if (basicFormRef.value) {\n")
                    .append("    basicFormRef.value.handleSubmit();\n")
                    .append("  }\n")
                    .append("};\n\n");
        }

        if (template.contains("handleCancel") && !script.contains("handleCancel")) {
            inject.append("const handleCancel = () => {\n")
                    .append("  emit('cancel');\n")
                    .append("};\n\n");
        }

        if (template.contains("activeId") && !script.contains("const activeId")) {
            inject.append("const activeId = ref(null);\n");
            script = ensureVueNamedImport(script, "ref");
        }
        if (template.contains("activeMode") && !script.contains("const activeMode")) {
            inject.append("const activeMode = ref('view');\n");
            script = ensureVueNamedImport(script, "ref");
        }
        if (template.contains("activeLeftTab") && !script.contains("const activeLeftTab")) {
            inject.append("const activeLeftTab = ref('list');\n");
            script = ensureVueNamedImport(script, "ref");
        }
        if (template.contains("activeRightTab") && !script.contains("const activeRightTab")) {
            inject.append("const activeRightTab = ref('edit');\n");
            script = ensureVueNamedImport(script, "ref");
        }
        if (template.contains("leftActiveTab") && !script.contains("const leftActiveTab")) {
            inject.append("const leftActiveTab = ref('list');\n");
            script = ensureVueNamedImport(script, "ref");
        }
        if (template.contains("rightActiveTab") && !script.contains("const rightActiveTab")) {
            inject.append("const rightActiveTab = ref('edit');\n");
            script = ensureVueNamedImport(script, "ref");
        }
        if ((template.contains("selectedRows") || script.contains("selectedRows.value"))
                && !script.contains("const selectedRows")) {
            inject.append("const selectedRows = ref([]);\n");
            script = ensureVueNamedImport(script, "ref");
        }
        if (template.contains("selectedRowId") && !script.contains("const selectedRowId")) {
            inject.append("const selectedRowId = computed(() => {\n")
                    .append("  if (activeMode.value === 'add') {\n")
                    .append("    return 'new';\n")
                    .append("  }\n")
                    .append("  return activeId.value;\n")
                    .append("});\n\n");
            script = ensureVueNamedImport(script, "computed");
        }
        if (template.contains("form.") && !script.contains("const form =")) {
            inject.append("const form = ref({});\n");
            script = ensureVueNamedImport(script, "ref");
            if (!script.contains("loadDetail")) {
                String defaultTable = extractTableNameFromTemplate(template, source);
                inject.append("const loadDetail = async () => {\n")
                        .append("  if (!activeId.value) {\n")
                        .append("    form.value = {};\n")
                        .append("    return;\n")
                        .append("  }\n")
                        .append("  try {\n")
                        .append("    const res = await request.get(`/lowCode/data/").append(defaultTable)
                        .append("/${activeId.value}`);\n")
                        .append("    if (res.code === 200) {\n")
                        .append("      form.value = res.data || {};\n")
                        .append("    }\n")
                        .append("  } catch (e) {\n")
                        .append("    console.error('加载详情失败', e);\n")
                        .append("  }\n")
                        .append("};\n\n");

                if (!script.contains("watch(activeId")) {
                    inject.append("watch(activeId, () => {\n")
                            .append("  loadDetail();\n")
                            .append("}, { immediate: true });\n\n");
                    script = ensureVueNamedImport(script, "watch");
                }
            }
        }
        if (template.contains("previewData") && !script.contains("const previewData")) {
            inject.append("const previewData = ref({});\n");
            script = ensureVueNamedImport(script, "ref");
        }
        if (template.contains("previewNrmxList") && !script.contains("const previewNrmxList")) {
            inject.append("const previewNrmxList = ref([]);\n");
            script = ensureVueNamedImport(script, "ref");
        }
        if (template.contains("ref=\"listRef\"") && !script.contains("const listRef")) {
            inject.append("const listRef = ref(null);\n");
            script = ensureVueNamedImport(script, "ref");
        }
        if (template.contains("ref=\"formRef\"") && !script.contains("const formRef")) {
            inject.append("const formRef = ref(null);\n");
            script = ensureVueNamedImport(script, "ref");
        }
        if (template.contains("ref=\"detailListRef\"") && !script.contains("const detailListRef")) {
            inject.append("const detailListRef = ref(null);\n");
            script = ensureVueNamedImport(script, "ref");
        }
        if (template.contains("ref=\"auditListRef\"") && !script.contains("const auditListRef")) {
            inject.append("const auditListRef = ref(null);\n");
            script = ensureVueNamedImport(script, "ref");
        }

        if (template.contains("handleSelectionChange") && !script.contains("handleSelectionChange")) {
            inject.append("const handleSelectionChange = (selection) => {\n")
                    .append("  selectedRows.value = selection || [];\n")
                    .append("};\n\n");
        }
        if (template.contains("handleRowClick") && !script.contains("handleRowClick")) {
            inject.append("const handleRowClick = (row) => {\n")
                    .append("  activeId.value = row.id;\n")
                    .append("  activeMode.value = 'view';\n");
            if (template.contains("rightActiveTab")) {
                inject.append("  rightActiveTab.value = 'edit';\n");
            } else if (template.contains("activeRightTab")) {
                inject.append("  activeRightTab.value = 'edit';\n");
            }
            inject.append("};\n\n");
        }
        if (template.contains("handleView") && !script.contains("handleView")) {
            inject.append("const handleView = (row) => {\n")
                    .append("  activeId.value = row.id;\n")
                    .append("  activeMode.value = 'view';\n")
                    .append("};\n\n");
        }
        if (template.contains("handleEdit") && !script.contains("handleEdit")) {
            inject.append("const handleEdit = (row) => {\n")
                    .append("  activeId.value = row.id;\n")
                    .append("  activeMode.value = 'edit';\n");
            if (template.contains("rightActiveTab")) {
                inject.append("  rightActiveTab.value = 'edit';\n");
            } else if (template.contains("activeRightTab")) {
                inject.append("  activeRightTab.value = 'edit';\n");
            }
            inject.append("};\n\n");
        }
        if (template.contains("handleAdd") && !script.contains("handleAdd")) {
            inject.append("const handleAdd = () => {\n")
                    .append("  activeId.value = null;\n")
                    .append("  activeMode.value = 'add';\n");
            if (template.contains("rightActiveTab")) {
                inject.append("  rightActiveTab.value = 'edit';\n");
            } else if (template.contains("activeRightTab")) {
                inject.append("  activeRightTab.value = 'edit';\n");
            }
            inject.append("};\n\n");
        }
        if (template.contains("handleDeleteSuccess") && !script.contains("handleDeleteSuccess")) {
            inject.append("const handleDeleteSuccess = () => {\n")
                    .append("  if (activeId.value) {\n")
                    .append("    activeId.value = null;\n")
                    .append("    activeMode.value = 'view';\n")
                    .append("  }\n")
                    .append("};\n\n");
        }
        if (template.contains("handleDialogClose") && !script.contains("handleDialogClose")) {
            inject.append("const handleDialogClose = () => {\n")
                    .append("  if (listRef.value) {\n")
                    .append("    listRef.value.getList();\n")
                    .append("  }\n")
                    .append("};\n\n");
        }
        if (template.contains("handleFormSuccess") && !script.contains("handleFormSuccess")) {
            inject.append("const handleFormSuccess = () => {\n")
                    .append("  activeId.value = null;\n")
                    .append("  activeMode.value = 'view';\n")
                    .append("  if (lcListRef.value) {\n")
                    .append("    lcListRef.value.getList();\n")
                    .append("  } else if (listRef.value) {\n")
                    .append("    listRef.value.getList();\n")
                    .append("  }\n")
                    .append("};\n\n");
        }
        if (template.contains("handleFormCancel") && !script.contains("handleFormCancel")) {
            inject.append("const handleFormCancel = () => {\n")
                    .append("  activeId.value = null;\n")
                    .append("  activeMode.value = 'view';\n")
                    .append("};\n\n");
        }

        if (template.contains("previewData") && !script.contains("loadPreviewData")) {
            String defaultTable = extractTableNameFromTemplate(template, source);
            inject.append("const loadPreviewData = async () => {\n")
                    .append("  if (!activeId.value) {\n")
                    .append("    previewData.value = {};\n");
            if (template.contains("previewNrmxList")) {
                inject.append("    previewNrmxList.value = [];\n");
            }
            inject.append("    return;\n")
                    .append("  }\n")
                    .append("  try {\n")
                    .append("    const res = await request.get(`/lowCode/data/").append(defaultTable)
                    .append("/${activeId.value}`);\n")
                    .append("    if (res.code === 200) {\n")
                    .append("      previewData.value = res.data || {};\n")
                    .append("    }\n");
            if (template.contains("previewNrmxList")) {
                String childTable = extractChildTableNameFromTemplate(template, source);
                inject.append(
                        "    const mxRes = await request.get(`/lowCode/data/").append(childTable).append("/list`, { params: { nrfb_id: activeId.value, pageSize: 999 } });\n")
                        .append("    if (mxRes.code === 200) {\n")
                        .append("      previewNrmxList.value = mxRes.data.records || mxRes.data || [];\n")
                        .append("    }\n");
            }
            inject.append("  } catch (e) {\n")
                    .append("    console.error('加载预览数据失败', e);\n")
                    .append("  }\n")
                    .append("};\n\n");

            if (!script.contains("watch(activeId")) {
                inject.append("watch(activeId, () => {\n")
                        .append("  loadPreviewData();\n")
                        .append("}, { immediate: true });\n\n");
                script = ensureVueNamedImport(script, "watch");
            }
        }

        if (template.contains("handleViewRequisition") && !script.contains("handleViewRequisition")) {
            String requisitionTable = deriveRelatedTableName("lc_cgsqd", source);
            inject.append("const handleViewRequisition = () => {\n")
                    .append("  if (requisitionId.value) {\n")
                    .append("    router.push({ path: '/dynamic/").append(requisitionTable).append("/form', query: { id: requisitionId.value, mode: 'view' } });\n")
                    .append("  } else {\n")
                    .append("    ElMessage.warning('暂无关联采购申请单');\n")
                    .append("  }\n")
                    .append("};\n\n");
        }

        if (template.contains("handleChangeRequisition") && !script.contains("handleChangeRequisition")) {
            inject.append("const handleChangeRequisition = () => {\n")
                    .append("  ElMessage.info('更换申请单功能开发中');\n")
                    .append("};\n\n");
        }

        if (script.contains("nextTick") && !script.contains("nextTick(")) {
            script = ensureVueNamedImport(script, "nextTick");
        }

        if (inject.length() > 0) {
            String startTag = "/* __LC_CUSTOM_START__ */";
            int idx = script.indexOf(startTag);
            if (idx >= 0) {
                script = script.substring(0, idx + startTag.length()) + "\n" + inject.toString()
                        + script.substring(idx + startTag.length());
            } else {
                script = inject.toString() + script;
            }
        }

        // 统一在拼接完成后，根据整个 script 中实际使用的 API，再次确保导入，防止由于 inject 注入新 API 或 AI 原本缺失导入导致
        // ReferenceError
        if (script.contains("useRoute(")) {
            script = ensureVueRouterNamedImport(script, "useRoute");
        }
        if (script.contains("useRouter(")) {
            script = ensureVueRouterNamedImport(script, "useRouter");
        }
        if (script.contains("computed(")) {
            script = ensureVueNamedImport(script, "computed");
        }
        if (script.contains("ref(")) {
            script = ensureVueNamedImport(script, "ref");
        }
        if (script.contains("watch(")) {
            script = ensureVueNamedImport(script, "watch");
        }
        if (script.contains("nextTick(")) {
            script = ensureVueNamedImport(script, "nextTick");
        }

        return script;
    }

    private String ensureVueRouterNamedImport(String script, String name) {
        if (StringUtils.isEmpty(script) || !script.contains(name + "(")) {
            return script;
        }
        java.util.regex.Pattern routerImport = java.util.regex.Pattern
                .compile("import\\s*\\{([^}]*)\\}\\s*from\\s*['\"]vue-router['\"]");
        java.util.regex.Matcher matcher = routerImport.matcher(script);
        if (matcher.find()) {
            String importList = matcher.group(1);
            if (java.util.regex.Pattern.compile("\\b" + java.util.regex.Pattern.quote(name) + "\\b").matcher(importList)
                    .find()) {
                return script;
            }
            String patched = matcher.group(0).replaceFirst("\\{", "{ " + name + ", ");
            return script.replace(matcher.group(0), patched);
        }
        return "import { " + name + " } from 'vue-router';\n" + script;
    }

    public String finalizeQueryParamsBinding(String script, String template) {
        return LowcodeVueTextUtil.finalizeQueryParamsBinding(script, template);
    }

    public String ensureWatchImport(String script) {
        return ensureVueNamedImport(script, "watch");
    }

    /**
     * 删除重复的 const 声明（保留最后一次）。
     * 覆盖单行 ref，以及多行 reactive/computed/对象字面量等（页面优化 SEARCH/REPLACE 常见漏删旧声明）。
     */
    public String deduplicateConstDeclarations(String script) {
        return LowcodeVueTextUtil.deduplicateConstDeclarations(script);
    }

    private String ensureVueNamedImport(String script, String name) {
        if (StringUtils.isEmpty(script) || !script.contains(name + "(")) {
            return script;
        }
        Pattern vueImport = Pattern.compile("import\\s*\\{([^}]*)\\}\\s*from\\s*['\"]vue['\"]");
        Matcher matcher = vueImport.matcher(script);
        if (matcher.find()) {
            String importList = matcher.group(1);
            if (Pattern.compile("\\b" + Pattern.quote(name) + "\\b").matcher(importList).find()) {
                return script;
            }
            String patched = matcher.group(0).replaceFirst("\\{", "{ " + name + ", ");
            return script.replace(matcher.group(0), patched);
        }
        return "import { " + name + " } from 'vue';\n" + script;
    }

    private List<String> extractAllTableNamesFromTemplate(String template) {
        List<String> result = new ArrayList<>();
        if (StringUtils.isEmpty(template)) {
            return result;
        }
        Pattern p = Pattern.compile("table-name=\"([^\"]+)\"");
        Matcher m = p.matcher(template);
        while (m.find()) {
            result.add(m.group(1));
        }
        return result;
    }

    private String extractTableNameFromTemplate(String template, SysLcPageSource source) {
        List<String> allNames = extractAllTableNamesFromTemplate(template);
        if (!allNames.isEmpty()) {
            return allNames.get(0);
        }
        return resolveTableName(source);
    }

    private String extractChildTableNameFromTemplate(String template, SysLcPageSource source) {
        List<String> allNames = extractAllTableNamesFromTemplate(template);
        if (allNames.size() > 1) {
            return allNames.get(1);
        }
        return resolveTableName(source);
    }

    private String resolveTableName(SysLcPageSource source) {
        if (source != null && StringUtils.isNotEmpty(source.getModelTableName())) {
            return source.getModelTableName();
        }
        log.warn("无法从模板或 pageSource 获取模型表名，将使用空值，可能导致数据查询异常");
        return "";
    }

    /**
     * 从主表名推导关联表名，自动携带套件后缀。
     * 例如主表 lc_nrfb_suitecode → 关联表 lc_cgsqd_suitecode
     */
    private String deriveRelatedTableName(String baseRelatedTable, SysLcPageSource source) {
        String mainTable = (source != null) ? source.getModelTableName() : null;
        if (mainTable == null || !mainTable.startsWith("lc_")) {
            return baseRelatedTable;
        }
        String afterLc = mainTable.substring(mainTable.indexOf('_') + 1);
        int secondUnderscore = afterLc.indexOf('_');
        if (secondUnderscore > 0) {
            return baseRelatedTable + afterLc.substring(secondUnderscore);
        }
        return baseRelatedTable;
    }
}