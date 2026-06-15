package com.huidiandian.ai.service.lowcode.helper;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * Vue 脚本修正与规范化辅助类（基于 LcList/LcForm 高阶组件简化版）
 * 
 * @author huidiandian
 */
@Component
public class LowcodeVueScriptFixer {

    private static final Logger log = LoggerFactory.getLogger(LowcodeVueScriptFixer.class);

    public String normalizeGeneratedScript(String script, String template, String originalSource, String formPagePath,
            String jsonConfig, java.util.List<com.huidiandian.lowcode.domain.SysLcDataService> services, 
            String step11Result, Map<String, String> fieldMapping, SysLcPageSource source, String formBindingsResult) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        String normalized = LowcodeVueTextUtil.stripTypeScriptAssertions(script);
        normalized = normalized.replaceAll("res\\.code\\s*===\\s*0\\b", "res.code === 200");
        normalized = normalized.replaceAll("res\\.code\\s*==\\s*0\\b", "res.code === 200");
        
        // 动态注入基础变量与缺失的高阶函数
        normalized = patchHighCodeVariables(normalized, template);
        
        return normalized;
    }

    private String patchHighCodeVariables(String script, String template) {
        if (StringUtils.isEmpty(template)) {
            return script;
        }
        
        StringBuilder inject = new StringBuilder();
        
        boolean needProps = false;
        boolean needEmit = false;
        boolean needRoute = false;
        boolean needRouter = false;
        
        if (template.contains("recordId") || template.contains("formMode") || template.contains("handleFormSuccess") || template.contains("handleCancel")) {
            needProps = true;
            needEmit = true;
            needRoute = true;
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
        
        if (template.contains("handleViewRequisition") && !script.contains("handleViewRequisition")) {
            inject.append("const handleViewRequisition = () => {\n")
                  .append("  if (requisitionId.value) {\n")
                  .append("    router.push({ path: '/dynamic/lc_cgsqd/form', query: { id: requisitionId.value, mode: 'view' } });\n")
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
                script = script.substring(0, idx + startTag.length()) + "\n" + inject.toString() + script.substring(idx + startTag.length());
            } else {
                script = inject.toString() + script;
            }
        }
        
        return script;
    }

    private String ensureVueRouterNamedImport(String script, String name) {
        if (StringUtils.isEmpty(script) || !script.contains(name + "(")) {
            return script;
        }
        java.util.regex.Pattern routerImport = java.util.regex.Pattern.compile("import\\s*\\{([^}]*)\\}\\s*from\\s*['\"]vue-router['\"]");
        java.util.regex.Matcher matcher = routerImport.matcher(script);
        if (matcher.find()) {
            String importList = matcher.group(1);
            if (java.util.regex.Pattern.compile("\\b" + java.util.regex.Pattern.quote(name) + "\\b").matcher(importList).find()) {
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

    public String deduplicateConstDeclarations(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        String[] lines = script.split("\n", -1);
        Pattern refPattern = Pattern.compile("^\\s*const\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*=\\s*ref\\s*\\(");
        Map<String, Integer> lastIndexByVar = new LinkedHashMap<>();
        int refDeclCount = 0;
        for (int i = 0; i < lines.length; i++) {
            Matcher matcher = refPattern.matcher(lines[i]);
            if (matcher.find()) {
                refDeclCount++;
                lastIndexByVar.put(matcher.group(1), i);
            }
        }
        if (refDeclCount <= lastIndexByVar.size()) {
            return script;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            Matcher matcher = refPattern.matcher(lines[i]);
            if (matcher.find()) {
                if (lastIndexByVar.get(matcher.group(1)) == i) {
                    sb.append(lines[i]).append("\n");
                }
            } else {
                sb.append(lines[i]).append("\n");
            }
        }
        return sb.toString();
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
}