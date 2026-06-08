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
     * 为详情/表单页注入 props.id/mode 双兼容逻辑，确保 dynamic-renderer 弹窗打开时能加载数据
     */
    public String injectDetailPagePropsAndLoaders(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        String result = ensureComputedInScript(script);
        result = ensureRouteSetup(result);
        result = ensureDefineProps(result);
        result = ensureRecordIdAndFormMode(result);
        result = normalizeDetailLoadUrls(result);
        result = ensureRecordIdWatch(result);
        result = ensureWatchImport(result);
        log.info("已为详情/表单页注入 props.id/mode 双兼容及 recordId 数据加载监听");
        return result;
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
                "`/lowCode/data/${tableName.value}/${recordId.value}`");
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
