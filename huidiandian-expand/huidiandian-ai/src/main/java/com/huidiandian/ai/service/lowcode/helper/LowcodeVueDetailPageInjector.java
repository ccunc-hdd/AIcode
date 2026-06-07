package com.huidiandian.ai.service.lowcode.helper;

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

    /**
     * 为详情/表单页注入 props.id/mode 双兼容逻辑，确保 dynamic-renderer 弹窗打开时能加载数据
     */
    public String injectDetailPagePropsAndLoaders(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        String result = ensureComputedInScript(script);
        if (!result.contains("defineProps") && !result.contains("recordId")) {
            String propsBlock = "\nconst props = defineProps({ id: [String, Number], mode: { type: String } });\n"
                    + (result.contains("defineEmits") ? ""
                            : "const emit = defineEmits(['success']);\n")
                    + "const recordId = computed(() => props.id || route.query.id || route.params.id || '');\n"
                    + "const formMode = computed(() => {\n"
                    + "  let m = (props.mode || route.query.mode || route.params.mode || '').toString().toLowerCase().trim();\n"
                    + "  if (['edit', 'update', 'modify'].includes(m)) return 'update';\n"
                    + "  if (['add', 'create', 'new'].includes(m)) return 'add';\n"
                    + "  if (['copy', 'clone'].includes(m)) return 'copy';\n"
                    + "  if (['view', 'detail', 'read'].includes(m)) return 'view';\n"
                    + "  return recordId.value ? 'view' : 'add';\n"
                    + "});\n";
            if (result.contains("const route = useRoute()")) {
                result = result.replaceFirst("(const route = useRoute\\(\\);\\s*\\n)", "$1" + propsBlock);
            } else if (result.contains("const router = useRouter()")) {
                result = result.replaceFirst("(const router = useRouter\\(\\);\\s*\\n)", "$1" + propsBlock);
            } else {
                result = propsBlock + result;
            }
        } else if (!result.contains("recordId")) {
            if (!result.contains("const props = defineProps") && result.contains("defineProps")) {
                result = result.replaceFirst("defineProps\\(", "const props = defineProps(");
            }
            String recordBlock = "const recordId = computed(() => props.id || route.query.id || route.params.id || '');\n"
                    + "const formMode = computed(() => {\n"
                    + "  let m = (props.mode || route.query.mode || route.params.mode || '').toString().toLowerCase().trim();\n"
                    + "  if (['edit', 'update', 'modify'].includes(m)) return 'update';\n"
                    + "  if (['add', 'create', 'new'].includes(m)) return 'add';\n"
                    + "  if (['copy', 'clone'].includes(m)) return 'copy';\n"
                    + "  if (['view', 'detail', 'read'].includes(m)) return 'view';\n"
                    + "  return recordId.value ? 'view' : 'add';\n"
                    + "});\n";
            result = result.replaceFirst("(const props = defineProps\\([^;]+;\\s*\\n)", "$1" + recordBlock);
        }
        result = result.replaceAll(
                "const id = route\\.query\\.id \\|\\| route\\.params\\.id",
                "const id = recordId.value");
        result = result.replaceAll(
                "`/lowCode/data/\\$\\{tableName\\.value\\}/\\$\\{route\\.query\\.id(?: \\|\\| route\\.params\\.id)?\\}`",
                "`/lowCode/data/${tableName.value}/${recordId.value}`");
        result = result.replaceAll(
                "'/lowCode/data/' \\+ tableName\\.value \\+ '/' \\+ \\(route\\.query\\.id \\|\\| route\\.params\\.id\\)",
                "'/lowCode/data/' + tableName.value + '/' + recordId.value");
        if (!result.contains("watch(() => [recordId.value") && !result.contains("watch(recordId")) {
            String watchBlock = "\nwatch(() => [recordId.value, formMode.value], ([newId, newMode]) => {\n"
                    + "  if (newId && !['add', 'relate'].includes(newMode)) {\n"
                    + "    if (typeof getDetail === 'function') getDetail();\n"
                    + "    else if (typeof loadDetail === 'function') loadDetail();\n"
                    + "  }\n"
                    + "}, { immediate: true });\n";
            if (result.contains("onMounted(")) {
                result = result.replaceFirst("(onMounted\\()", watchBlock + "$1");
            } else {
                result = result + watchBlock;
            }
        }
        log.info("已为详情/表单页注入 props.id/mode 双兼容及 recordId 数据加载监听");
        return result;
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
