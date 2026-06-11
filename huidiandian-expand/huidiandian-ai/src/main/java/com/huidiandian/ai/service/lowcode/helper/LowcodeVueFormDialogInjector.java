package com.huidiandian.ai.service.lowcode.helper;

import java.util.List;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcDataService;

/**
 * 表单弹窗与列表数据服务 Script 注入辅助类
 *
 * @author huidiandian
 */
@Component
public class LowcodeVueFormDialogInjector {

    private static final Logger log = LoggerFactory.getLogger(LowcodeVueFormDialogInjector.class);

    /**
     * 注入专属表单页路由及弹窗状态变量
     */
    public String injectFormPagePathAndDialog(String script, String formPagePath) {
        if (StringUtils.isEmpty(formPagePath)) {
            return script;
        }
        String escapedPath = formPagePath.replace("\\", "\\\\").replace("'", "\\'");
        if (script.contains("formPagePath")) {
            script = script.replaceAll("const formPagePath = ref\\([^)]*\\)",
                    "const formPagePath = ref('" + escapedPath + "')");
            script = script.replaceAll("formPagePath = ref\\([^)]*\\)",
                    "formPagePath = ref('" + escapedPath + "')");
        } else {
            script = script.replaceFirst("(const tableName = ref\\([^)]+\\);)",
                    "$1\nconst formPagePath = ref('" + escapedPath + "');");
        }
        boolean useFormDialog = script.contains("formDialogVisible");
        String visibleVar = useFormDialog ? "formDialogVisible" : "dialogVisible";
        if (!script.contains("dialogVisible") && !script.contains("formDialogVisible")) {
            script = script.replaceFirst("(const formPagePath = ref\\([^)]+\\);)",
                    "$1\nconst dialogVisible = ref(false);");
            visibleVar = "dialogVisible";
        }
        if (!hasConstBinding(script, "formId")) {
            script = script.replaceFirst("(const formPagePath = ref\\([^)]+\\);)",
                    "$1\nconst formId = ref('');");
        }
        if (!hasConstBinding(script, "formModeVal") && !hasConstBinding(script, "formMode")) {
            script = script.replaceFirst("(const formPagePath = ref\\([^)]+\\);)",
                    "$1\nconst formModeVal = ref('add');");
        }
        if (!script.contains("handleFormSuccess")) {
            script = script.replaceFirst("(const formPagePath = ref\\([^)]+\\);)",
                    "$1\nconst handleFormSuccess = () => { " + visibleVar + ".value = false; getList(); };");
        }
        if (!script.contains("getRoutePath")) {
            script = script.replaceFirst("(const formPagePath = ref\\([^)]+\\);)",
                    "$1\nconst getRoutePath = (path) => path.startsWith('/') ? path : '/' + path;");
        }
        return script;
    }

    private boolean hasConstBinding(String script, String name) {
        return Pattern.compile("(?:^|\\n)\\s*(?:const|let|var)\\s+" + Pattern.quote(name) + "\\b",
                Pattern.MULTILINE).matcher(script).find();
    }

    /**
     * 若步骤 1.3 生成了列表数据服务，确保 getList 使用 POST 调用该服务编码
     */
    public String injectListDataServiceCode(String script, String jsonConfig, List<SysLcDataService> services) {
        if (services == null || services.isEmpty()) {
            return script;
        }
        String listServiceCode = null;
        for (SysLcDataService service : services) {
            if (service.getCode() != null && service.getCode().contains("list")) {
                listServiceCode = service.getCode();
                break;
            }
        }
        if (listServiceCode == null && !services.isEmpty()) {
            listServiceCode = services.get(0).getCode();
        }
        if (StringUtils.isEmpty(listServiceCode)) {
            return script;
        }
        if (script.contains("/api/lc/data-service/" + listServiceCode)) {
            script = script.replaceAll(
                    "request\\.get\\(([`'\"])/api/lc/data-service/([a-zA-Z0-9_]+)\\1,\\s*\\{\\s*params\\s*\\}\\)",
                    "request.post($1/api/lc/data-service/$2$1, params)");
            script = script.replaceAll(
                    "request\\.get\\(([`'\"])/api/lc/data-service/([a-zA-Z0-9_]+)\\1,\\s*params\\)",
                    "request.post($1/api/lc/data-service/$2$1, params)");
            return script;
        }
        if (script.contains("/lowCode/data/${tableName.value}/list")
                || script.contains("/lowCode/data/`${tableName.value}/list`")
                || script.contains("/lowCode/data/${tableName}/list")
                || script.contains("applyQuery")) {
            log.info("注入列表数据服务编码: {}", listServiceCode);
            script = script.replaceAll(
                    "method:\\s*['\"]get['\"]",
                    "method: 'post'");
            script = script.replaceAll(
                    "url:\\s*[`'\"]/lowCode/data/\\$\\{tableName\\.value\\}/list[`'\"]",
                    "url: `/api/lc/data-service/" + listServiceCode + "`");
            script = script.replaceAll(
                    "url:\\s*[`'\"]/lowCode/data/\\$\\{tableName\\}/list[`'\"]",
                    "url: `/api/lc/data-service/" + listServiceCode + "`");
        }
        return script;
    }
}
