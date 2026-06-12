package com.huidiandian.ai.service.lowcode.helper;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import com.huidiandian.common.utils.StringUtils;

/**
 * Vue 模板特殊组件替换辅助类：将 AI 生成的通用 Element 控件替换为平台封装组件。
 * 相关字段、附件/图片上传的写法与 {@code huidiandian-ui/src/utils/sfc-generator/mapping/pc-element.js} 保持一致。
 *
 * @author huidiandian
 */
@Component
public class LowcodeVueComponentReplacer {

    private static final Logger log = LoggerFactory.getLogger(LowcodeVueComponentReplacer.class);

    private static final Pattern LC_RELATE_BLOCK = Pattern.compile(
            "<!--\\s*LC_DYNAMIC_START:\\s*relate_(\\w+)\\s*-->([\\s\\S]*?)<!--\\s*LC_DYNAMIC_END\\s*-->",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern RELATE_FORM_ITEM = Pattern.compile(
            "<el-form-item\\b([^>]*\\bprop=\"([^\"]+)\"[^>]*)>([\\s\\S]*?)</el-form-item>",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern V_MODEL_PATTERN = Pattern.compile(
            "v-model=\"((?:queryParams|form|advancedParams)\\.([a-zA-Z0-9_]+))\"");

    private static final Pattern UPLOAD_FIELD_PATTERN = Pattern.compile(
            "(\\w+)\\[(?:[^,\\]]+,)?(文件上传|图片上传|upload|upload-image|image-upload|audio|video)\\]");

    private static final Pattern HTML_UPLOAD_PROP_BEFORE = Pattern.compile(
            "prop=\"([^\"]+)\"[^>]*data-lc-type=\"(upload|image-upload|file-upload|file|audio|video|图片上传|文件上传)\"",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern HTML_UPLOAD_TYPE_BEFORE = Pattern.compile(
            "data-lc-type=\"(upload|image-upload|file-upload|file|audio|video|图片上传|文件上传)\"[^>]*prop=\"([^\"]+)\"",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern LC_TABLE_ATTR = Pattern.compile(
            "data-lc-table=\"([^\"]+)\"", Pattern.CASE_INSENSITIVE);

    private static final Pattern LC_DESC_ATTR = Pattern.compile(
            "data-lc-desc=\"([^\"]+)\"", Pattern.CASE_INSENSITIVE);

    private static final Pattern LC_RELATE_TYPE_ATTR = Pattern.compile(
            "data-lc-relate-type=\"([^\"]+)\"", Pattern.CASE_INSENSITIVE);

    private static final Pattern FORM_ITEM_PATTERN = Pattern.compile(
            "<el-form-item\\b([^>]*\\bprop=\"([^\"]+)\"[^>]*)>([\\s\\S]*?)</el-form-item>",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern PAGE_TABLE_PATTERN = Pattern.compile(
            "data-lc-table=\"([a-zA-Z0-9_]+)\"");

    private static final Pattern UPLOAD_COMPONENT_TAG = Pattern.compile(
            "<(FileUpload|file-upload|ImageUpload|image-upload|AudioUpload|audio-upload|VideoUpload|video-upload)\\b([^>]*)(/?>)",
            Pattern.CASE_INSENSITIVE);

    /** 仅匹配真实函数定义，避免注释/说明文字中的 getUploadAction 误判为已定义 */
    private static final Pattern GET_UPLOAD_ACTION_DEF = Pattern.compile(
            "^[ \\t]*const\\s+getUploadAction\\s*=\\s*(?:async\\s*)?\\([^)]*\\)\\s*=>",
            Pattern.MULTILINE);

    private static final Pattern UPLOAD_HEADERS_DEF = Pattern.compile(
            "^[ \\t]*const\\s+uploadHeaders\\s*=",
            Pattern.MULTILINE);

    /**
     * file-upload/image-upload 组件内部会再拼接 VITE_APP_BASE_API，getUploadAction 只返回相对路径。
     * 原生 el-upload 须在模板中用 (window.__HC_BASE_API__ || '') + getUploadAction(...) 拼完整地址。
     */
    private static final String UPLOAD_HELPER_BLOCK =
            "\nconst getToken = () => { const m = document.cookie.match(/Admin-Token=([^;]+)/);"
                    + " return m ? decodeURIComponent(m[1]) : ((window.__HC_STORES__ && window.__HC_STORES__.user"
                    + " && window.__HC_STORES__.user.token) || ''); };\n"
                    + "const getUploadAction = (tName) => `/lowCode/file/upload/${tName}`;\n"
                    + "const uploadHeaders = computed(() => {"
                    + " const h = { Authorization: 'Bearer ' + getToken(), Accept: 'application/json' };"
                    + " const appId = sessionStorage.getItem('App-Id');"
                    + " if (appId) h['X-App-Id'] = appId;"
                    + " return h;"
                    + " });\n";

    /**
     * 将模板中的相关字段、附件/图片上传控件替换为平台封装组件。
     */
    public String replaceSpecialComponents(String template, String originalSource, String step11Result,
            String modelTableName, String defaultDisabledExpr) {
        if (StringUtils.isEmpty(template)) {
            return template;
        }
        String tableName = resolveModelTableName(modelTableName, originalSource, template);
        Map<String, RelateFieldMeta> relateMetas = buildRelateFieldMetas(originalSource, template, tableName,
                defaultDisabledExpr);
        Map<String, UploadFieldMeta> uploadMetas = buildUploadFieldMetas(step11Result, originalSource, template,
                tableName);

        String result = replaceRelateBlocks(template, relateMetas, tableName, defaultDisabledExpr);
        result = replaceRelateFormItems(result, relateMetas, tableName, defaultDisabledExpr);
        result = replaceUploadFormItems(result, uploadMetas, tableName, defaultDisabledExpr);
        result = ensureUploadComponentActions(result, tableName, originalSource);
        return result;
    }

    /**
     * 为 FileUpload 等封装上传组件补全 :action，避免走默认 /common/upload 与 BASE_API 拼接成 /common/common/upload。
     */
    public String ensureUploadComponentActions(String template, String modelTableName, String originalSource) {
        if (StringUtils.isEmpty(template) || !UPLOAD_COMPONENT_TAG.matcher(template).find()) {
            return template;
        }
        String defaultTable = resolveModelTableName(modelTableName, originalSource, template);
        Matcher matcher = UPLOAD_COMPONENT_TAG.matcher(template);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String tag = matcher.group(1);
            String attrs = matcher.group(2);
            String closing = matcher.group(3);
            if (hasUploadActionAttr(attrs) && !attrs.contains("/common/upload")) {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
                continue;
            }
            String table = resolveTableNearPosition(template, matcher.start(), defaultTable);
            String cleanedAttrs = stripUploadActionAttrs(attrs);
            String normalizedTag = normalizeUploadTag(tag);
            String actionAttr = " :action=\"getUploadAction('" + table + "')\"";
            matcher.appendReplacement(sb,
                    Matcher.quoteReplacement("<" + normalizedTag + cleanedAttrs + actionAttr + closing));
            log.info("已为上传组件补全 action: table={}, tag={}", table, tag);
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private boolean hasUploadActionAttr(String attrs) {
        return attrs.contains(":action") || Pattern.compile("\\baction\\s*=").matcher(attrs).find();
    }

    private String stripUploadActionAttrs(String attrs) {
        String result = attrs.replaceAll("\\s*:action\\s*=\\s*\"[^\"]*\"", "");
        result = result.replaceAll("\\s*action\\s*=\\s*\"[^\"]*\"", "");
        return result;
    }

    private String resolveTableNearPosition(String template, int position, String defaultTable) {
        int start = Math.max(0, position - 1000);
        String context = template.substring(start, position);
        Matcher tableMatcher = PAGE_TABLE_PATTERN.matcher(context);
        String nearest = defaultTable;
        while (tableMatcher.find()) {
            nearest = tableMatcher.group(1);
        }
        return StringUtils.isNotEmpty(nearest) ? nearest : "lc_unknown";
    }

    private String resolveModelTableName(String modelTableName, String originalSource, String template) {
        if (StringUtils.isNotEmpty(modelTableName)) {
            return modelTableName;
        }
        String fromOriginal = extractFirstPageTableName(originalSource);
        if (StringUtils.isNotEmpty(fromOriginal)) {
            return fromOriginal;
        }
        return extractFirstPageTableName(template);
    }

    private String extractFirstPageTableName(String source) {
        if (StringUtils.isEmpty(source)) {
            return null;
        }
        Matcher matcher = PAGE_TABLE_PATTERN.matcher(source);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }

    private Map<String, RelateFieldMeta> buildRelateFieldMetas(String originalSource, String template,
            String tableName, String defaultDisabledExpr) {
        Map<String, RelateFieldMeta> metas = new LinkedHashMap<>();
        String source = StringUtils.isNotEmpty(originalSource) ? originalSource : template;
        if (StringUtils.isEmpty(source)) {
            return metas;
        }
        Matcher blockMatcher = LC_RELATE_BLOCK.matcher(source);
        while (blockMatcher.find()) {
            String block = blockMatcher.group(2);
            RelateFieldMeta meta = parseRelateBlock(block, tableName, defaultDisabledExpr);
            if (meta != null && StringUtils.isNotEmpty(meta.columnName)) {
                metas.putIfAbsent(meta.columnName, meta);
            }
        }
        Matcher formMatcher = RELATE_FORM_ITEM.matcher(source);
        while (formMatcher.find()) {
            String attrs = formMatcher.group(1);
            if (!attrs.contains("data-lc-type=\"relate\"")) {
                continue;
            }
            String columnName = formMatcher.group(2);
            String inner = formMatcher.group(3);
            RelateFieldMeta meta = parseRelateBlock(attrs + inner, tableName, defaultDisabledExpr);
            if (meta != null) {
                meta.columnName = columnName;
                metas.putIfAbsent(columnName, meta);
            }
        }
        return metas;
    }

    private RelateFieldMeta parseRelateBlock(String block, String tableName, String defaultDisabledExpr) {
        if (StringUtils.isEmpty(block)) {
            return null;
        }
        RelateFieldMeta meta = new RelateFieldMeta();
        meta.modelTableName = tableName;

        Matcher propMatcher = Pattern.compile("\\bprop=\"([^\"]+)\"").matcher(block);
        if (propMatcher.find()) {
            meta.columnName = propMatcher.group(1);
        }

        Matcher vModelMatcher = V_MODEL_PATTERN.matcher(block);
        if (vModelMatcher.find()) {
            meta.vModel = vModelMatcher.group(1);
            if (StringUtils.isEmpty(meta.columnName)) {
                meta.columnName = vModelMatcher.group(2);
            }
        }

        meta.dialogType = inferRelateDialogType(block);
        meta.showType = resolveRelateShowType(meta.dialogType);
        meta.placeholder = extractRelatePlaceholder(block, meta.columnName);
        meta.disabledExpr = detectDisabledExpr(block, defaultDisabledExpr);
        meta.modelTableName = resolveRelateTableName(block, tableName);
        return meta;
    }

    /** 与 pc-element.js input-relate：dialogType = relateType || 'select' */
    private String inferRelateDialogType(String block) {
        Matcher relateTypeMatcher = LC_RELATE_TYPE_ATTR.matcher(block);
        if (relateTypeMatcher.find() && StringUtils.isNotEmpty(relateTypeMatcher.group(1))) {
            return relateTypeMatcher.group(1);
        }
        Matcher dialogTypeMatcher = Pattern.compile("dialog-type=\"([^\"]+)\"").matcher(block);
        if (dialogTypeMatcher.find()) {
            return dialogTypeMatcher.group(1);
        }
        if (block.contains("<el-table")) {
            return "insert";
        }
        if (block.contains("<el-select")) {
            return "select";
        }
        return "select";
    }

    /** 与 pc-element.js：dialogType === 'select' ? 'title' : 'table' */
    private String resolveRelateShowType(String dialogType) {
        return "select".equals(dialogType) ? "title" : "table";
    }

    /**
     * 与 pc-element.js relate-user / input-relate：优先 data-lc-table（如 sys_user），否则用当前模型表。
     */
    private String resolveRelateTableName(String block, String modelTableName) {
        Matcher tableMatcher = LC_TABLE_ATTR.matcher(block);
        if (tableMatcher.find()) {
            String relateTable = tableMatcher.group(1);
            if (StringUtils.isNotEmpty(relateTable)) {
                if ("sys_user".equals(relateTable) || "sys_dept".equals(relateTable)) {
                    return relateTable;
                }
                if (!relateTable.equals(modelTableName)) {
                    return relateTable;
                }
            }
        }
        return modelTableName;
    }

    private String extractRelatePlaceholder(String block, String columnName) {
        Matcher placeholderMatcher = Pattern.compile("placeholder=\"([^\"]+)\"").matcher(block);
        if (placeholderMatcher.find()) {
            return placeholderMatcher.group(1);
        }
        Matcher descMatcher = LC_DESC_ATTR.matcher(block);
        if (descMatcher.find() && StringUtils.isNotEmpty(descMatcher.group(1))) {
            return "请选择" + descMatcher.group(1);
        }
        return "请选择" + (StringUtils.isNotEmpty(columnName) ? columnName : "");
    }

    private String detectDisabledExpr(String block, String defaultDisabledExpr) {
        Matcher disabledMatcher = Pattern.compile(":disabled=\"([^\"]+)\"").matcher(block);
        if (disabledMatcher.find()) {
            return disabledMatcher.group(1);
        }
        return StringUtils.isNotEmpty(defaultDisabledExpr) ? defaultDisabledExpr : "formMode === 'view'";
    }

    private Map<String, UploadFieldMeta> buildUploadFieldMetas(String step11Result, String originalSource,
            String template, String tableName) {
        Map<String, UploadFieldMeta> metas = new LinkedHashMap<>();
        parseUploadFieldsFromText(step11Result, tableName, metas);
        parseUploadFieldsFromText(originalSource, tableName, metas);
        parseUploadFieldsFromOriginalVue(originalSource, tableName, metas);
        parseUploadFieldsFromTemplate(template, tableName, metas);
        if (metas.isEmpty() && StringUtils.isNotEmpty(originalSource) && originalSource.contains("prop=\"attachment\"")) {
            UploadFieldMeta attachment = new UploadFieldMeta();
            attachment.columnName = "attachment";
            attachment.componentTag = "FileUpload";
            attachment.modelTableName = tableName;
            metas.put("attachment", attachment);
        }
        return metas;
    }

    private void parseUploadFieldsFromTemplate(String template, String tableName,
            Map<String, UploadFieldMeta> metas) {
        if (StringUtils.isEmpty(template)) {
            return;
        }
        Matcher matcher = FORM_ITEM_PATTERN.matcher(template);
        while (matcher.find()) {
            String attrs = matcher.group(1);
            String columnName = matcher.group(2);
            String inner = matcher.group(3);
            if (!inner.contains("<el-upload") || isImportUploadContext(inner, attrs)) {
                continue;
            }
            UploadFieldMeta meta = new UploadFieldMeta();
            meta.columnName = columnName;
            meta.modelTableName = tableName;
            meta.componentTag = isImageUploadComponent(inner) ? "image-upload" : "file-upload";
            metas.putIfAbsent(columnName, meta);
        }
    }

    private boolean isImportUploadContext(String inner, String attrs) {
        String block = attrs + inner;
        return block.contains("importUploadUrl")
                || block.contains("handleImport")
                || block.contains("importData")
                || block.contains("导入");
    }

    private void parseUploadFieldsFromOriginalVue(String originalSource, String tableName,
            Map<String, UploadFieldMeta> metas) {
        if (StringUtils.isEmpty(originalSource)) {
            return;
        }
        Matcher matcher = FORM_ITEM_PATTERN.matcher(originalSource);
        while (matcher.find()) {
            String columnName = matcher.group(2);
            String inner = matcher.group(3);
            if (!containsUploadComponent(inner)) {
                continue;
            }
            UploadFieldMeta meta = new UploadFieldMeta();
            meta.columnName = columnName;
            meta.modelTableName = tableName;
            meta.componentTag = isImageUploadComponent(inner) ? "ImageUpload" : "FileUpload";
            metas.putIfAbsent(columnName, meta);
        }
    }

    private boolean containsUploadComponent(String inner) {
        return inner.contains("<FileUpload") || inner.contains("<file-upload")
                || inner.contains("<ImageUpload") || inner.contains("<image-upload")
                || inner.contains("<el-upload");
    }

    private boolean isImageUploadComponent(String inner) {
        return inner.contains("<ImageUpload") || inner.contains("<image-upload");
    }

    private void parseUploadFieldsFromText(String text, String tableName, Map<String, UploadFieldMeta> metas) {
        if (StringUtils.isEmpty(text)) {
            return;
        }
        // 匹配分析报告中的 fieldName[..., 文件上传] 格式
        Matcher matcher = UPLOAD_FIELD_PATTERN.matcher(text);
        while (matcher.find()) {
            String columnName = matcher.group(1);
            String typeLabel = matcher.group(2);
            UploadFieldMeta meta = new UploadFieldMeta();
            meta.columnName = columnName;
            meta.modelTableName = tableName;
            meta.componentTag = resolveUploadComponentTag(typeLabel);
            metas.putIfAbsent(columnName, meta);
        }
        Matcher htmlMatcher1 = HTML_UPLOAD_PROP_BEFORE.matcher(text);
        while (htmlMatcher1.find()) {
            String columnName = htmlMatcher1.group(1);
            String typeLabel = htmlMatcher1.group(2);
            UploadFieldMeta meta = new UploadFieldMeta();
            meta.columnName = columnName;
            meta.modelTableName = tableName;
            meta.componentTag = resolveUploadComponentTag(typeLabel);
            metas.putIfAbsent(columnName, meta);
        }
        Matcher htmlMatcher2 = HTML_UPLOAD_TYPE_BEFORE.matcher(text);
        while (htmlMatcher2.find()) {
            String typeLabel = htmlMatcher2.group(1);
            String columnName = htmlMatcher2.group(2);
            UploadFieldMeta meta = new UploadFieldMeta();
            meta.columnName = columnName;
            meta.modelTableName = tableName;
            meta.componentTag = resolveUploadComponentTag(typeLabel);
            metas.putIfAbsent(columnName, meta);
        }
    }

    private boolean isImageUpload(String typeLabel) {
        if (StringUtils.isEmpty(typeLabel)) {
            return false;
        }
        String normalized = typeLabel.toLowerCase();
        return "图片上传".equals(typeLabel) || "upload-image".equals(normalized)
                || "image-upload".equals(normalized) || "imageupload".equals(normalized);
    }

    /**
     * 与 pc-element.js 上传组件映射：upload→file-upload，image-upload→image-upload，audio→audio-upload，video→video-upload。
     */
    private String resolveUploadComponentTag(String typeLabel) {
        if (StringUtils.isEmpty(typeLabel)) {
            return "file-upload";
        }
        String normalized = typeLabel.toLowerCase();
        if (isImageUpload(typeLabel)) {
            return "image-upload";
        }
        if ("audio".equals(normalized) || "audio-upload".equals(normalized)) {
            return "audio-upload";
        }
        if ("video".equals(normalized) || "video-upload".equals(normalized)) {
            return "video-upload";
        }
        return "file-upload";
    }

    private String replaceRelateBlocks(String template, Map<String, RelateFieldMeta> metas, String tableName,
            String defaultDisabledExpr) {
        if (metas.isEmpty()) {
            return template;
        }
        Matcher matcher = LC_RELATE_BLOCK.matcher(template);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String columnHint = matcher.group(1);
            String block = matcher.group(2);
            RelateFieldMeta meta = findRelateMeta(metas, columnHint, block);
            if (meta == null) {
                meta = parseRelateBlock(block, tableName, defaultDisabledExpr);
            }
            if (meta == null || StringUtils.isEmpty(meta.columnName)) {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
                continue;
            }
            if (block.contains("<RelatedField")) {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
                continue;
            }
            String replacement;
            if (block.contains("<el-form-item")) {
                replacement = replaceRelateFormItemInner(block, meta);
            } else {
                replacement = buildRelatedFieldTag(meta);
            }
            matcher.appendReplacement(sb, Matcher.quoteReplacement(
                    "<!-- LC_DYNAMIC_START: relate_" + columnHint + " -->\n" + replacement
                            + "\n<!-- LC_DYNAMIC_END -->"));
            log.info("已替换相关字段组件: {}", meta.columnName);
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private RelateFieldMeta findRelateMeta(Map<String, RelateFieldMeta> metas, String columnHint, String block) {
        if (metas.containsKey(columnHint)) {
            return metas.get(columnHint);
        }
        Matcher propMatcher = Pattern.compile("\\bprop=\"([^\"]+)\"").matcher(block);
        if (propMatcher.find() && metas.containsKey(propMatcher.group(1))) {
            return metas.get(propMatcher.group(1));
        }
        Matcher vModelMatcher = V_MODEL_PATTERN.matcher(block);
        if (vModelMatcher.find() && metas.containsKey(vModelMatcher.group(2))) {
            return metas.get(vModelMatcher.group(2));
        }
        return null;
    }

    private String replaceRelateFormItemInner(String block, RelateFieldMeta meta) {
        Matcher matcher = RELATE_FORM_ITEM.matcher(block);
        if (!matcher.find()) {
            return buildRelatedFieldTag(meta);
        }
        String attrs = matcher.group(1);
        String inner = matcher.group(3);
        if (inner.contains("<RelatedField")) {
            return block;
        }
        String newInner = "\n        " + buildRelatedFieldTag(meta) + "\n      ";
        return "<el-form-item" + attrs + ">" + newInner + "</el-form-item>";
    }

    private String replaceRelateFormItems(String template, Map<String, RelateFieldMeta> metas, String tableName,
            String defaultDisabledExpr) {
        if (metas.isEmpty()) {
            return template;
        }
        Matcher matcher = RELATE_FORM_ITEM.matcher(template);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String attrs = matcher.group(1);
            String columnName = matcher.group(2);
            String inner = matcher.group(3);
            if (!attrs.contains("data-lc-type=\"relate\"") || inner.contains("<RelatedField")) {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
                continue;
            }
            if (template.contains("LC_DYNAMIC_START: relate_" + columnName)) {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
                continue;
            }
            RelateFieldMeta meta = metas.getOrDefault(columnName,
                    parseRelateBlock(attrs + inner, tableName, defaultDisabledExpr));
            if (meta == null) {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
                continue;
            }
            meta.columnName = columnName;
            String replacement = "<el-form-item" + attrs + ">\n        " + buildRelatedFieldTag(meta)
                    + "\n      </el-form-item>";
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
            log.info("已替换相关字段表单项: {}", columnName);
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private String replaceUploadFormItems(String template, Map<String, UploadFieldMeta> metas, String tableName,
            String defaultDisabledExpr) {
        if (metas.isEmpty()) {
            return template;
        }
        Matcher matcher = FORM_ITEM_PATTERN.matcher(template);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String attrs = matcher.group(1);
            String columnName = matcher.group(2);
            String inner = matcher.group(3);
            UploadFieldMeta meta = metas.get(columnName);
            if (meta == null && inner.contains("<el-upload") && !isImportUploadContext(inner, attrs)) {
                meta = new UploadFieldMeta();
                meta.columnName = columnName;
                meta.modelTableName = tableName;
                meta.componentTag = isImageUploadComponent(inner) ? "image-upload" : "file-upload";
            }
            if (meta == null) {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
                continue;
            }
            if (inner.contains("<file-upload") || inner.contains("<image-upload")
                    || inner.contains("<audio-upload") || inner.contains("<video-upload")
                    || inner.contains("<FileUpload") || inner.contains("<ImageUpload")) {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(ensureUploadActionOnBlock(matcher.group(0), tableName)));
                continue;
            }
            if (!containsUploadCandidateControl(inner)) {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
                continue;
            }
            String vModel = extractVModel(inner, columnName);
            String disabledExpr = detectDisabledExpr(inner, defaultDisabledExpr);
            String uploadTag = buildUploadComponentTag(meta, vModel, disabledExpr, tableName);
            String replacement = "<el-form-item" + attrs + ">\n        " + uploadTag + "\n      </el-form-item>";
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
            log.info("已替换上传组件: {} -> {}", columnName, meta.componentTag);
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private boolean containsUploadCandidateControl(String inner) {
        return inner.contains("<el-input") || inner.contains("<el-upload")
                || inner.contains("<input") || inner.contains("v-model")
                || inner.contains("data-lc-type=\"upload\"")
                || inner.contains("data-lc-type=\"image-upload\"")
                || inner.contains("data-lc-type=\"file-upload\"")
                || inner.contains("data-lc-type=\"file\"")
                || containsUploadComponent(inner);
    }

    private String extractVModel(String inner, String columnName) {
        Matcher matcher = V_MODEL_PATTERN.matcher(inner);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return "form." + columnName;
    }

    /**
     * 与 pc-element.js input-relate / relate-user 一致。
     */
    private String buildRelatedFieldTag(RelateFieldMeta meta) {
        String vModel = StringUtils.isNotEmpty(meta.vModel) ? meta.vModel : "form." + meta.columnName;
        String table = StringUtils.isNotEmpty(meta.modelTableName) ? meta.modelTableName : "";
        String placeholder = StringUtils.isNotEmpty(meta.placeholder) ? meta.placeholder : "请选择";
        return "<RelatedField"
                + " v-model=\"" + vModel + "\""
                + " table-name=\"" + table + "\""
                + " column-name=\"" + meta.columnName + "\""
                + " dialog-type=\"" + meta.dialogType + "\""
                + " show-type=\"" + meta.showType + "\""
                + " placeholder=\"" + placeholder + "\""
                + " :disabled=\"" + meta.disabledExpr + "\" />";
    }

    /**
     * 与 pc-element.js upload / image-upload 一致：v-model + :action="getUploadAction('表名')" + :disabled。
     */
    private String buildUploadComponentTag(UploadFieldMeta meta, String vModel, String disabledExpr,
            String tableName) {
        String table = StringUtils.isNotEmpty(meta.modelTableName) ? meta.modelTableName : tableName;
        if (StringUtils.isEmpty(table)) {
            table = "lc_unknown";
        }
        String tag = normalizeUploadTag(meta.componentTag);
        return "<" + tag
                + " v-model=\"" + vModel + "\""
                + " :action=\"getUploadAction('" + table + "')\""
                + " :disabled=\"" + disabledExpr + "\" />";
    }

    private String normalizeUploadTag(String tag) {
        if (StringUtils.isEmpty(tag)) {
            return "file-upload";
        }
        switch (tag.toLowerCase()) {
            case "fileupload":
            case "upload":
                return "file-upload";
            case "imageupload":
                return "image-upload";
            case "audioupload":
                return "audio-upload";
            case "videoupload":
                return "video-upload";
            default:
                return tag.toLowerCase();
        }
    }

    /**
     * 为模板中的 FileUpload / el-upload 补全低代码上传 action。
     */
    public String ensureUploadComponentAction(String template, String modelTableName, String originalSource) {
        if (StringUtils.isEmpty(template)) {
            return template;
        }
        String tableName = resolveModelTableName(modelTableName, originalSource, template);
        if (StringUtils.isEmpty(tableName)) {
            return template;
        }
        String result = template;
        result = ensureUploadActionOnUploadTags(result, tableName);
        result = ensureUploadActionOnComponentTags(result, tableName);
        result = fixWrongUploadActionLiteral(result, tableName);
        return result;
    }

    private String buildElUploadActionAttr(String tableName) {
        return " :action=\"(window.__HC_BASE_API__ || '') + getUploadAction('" + tableName + "')\"";
    }

    private String ensureUploadActionOnUploadTags(String template, String tableName) {
        Pattern uploadPattern = Pattern.compile("(<el-upload\\b)([^>/]*)(/?>)", Pattern.CASE_INSENSITIVE);
        Matcher matcher = uploadPattern.matcher(template);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String attrs = matcher.group(2);
            if (isImportUploadContext("", attrs)) {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
                continue;
            }
            String newAttrs = attrs;
            if (!attrs.contains(":action") && !attrs.contains(" action=")) {
                newAttrs += buildElUploadActionAttr(tableName);
            } else if (attrs.contains("getUploadAction(") && !attrs.contains("__HC_BASE_API__")) {
                newAttrs = attrs.replaceAll(
                        ":action\\s*=\\s*\"getUploadAction\\('([^']+)'\\)\"",
                        ":action=\"(window.__HC_BASE_API__ || '') + getUploadAction('$1')\"");
                newAttrs = newAttrs.replaceAll(
                        ":action\\s*=\\s*\"\\$\\{getUploadAction\\('([^']+)'\\)\\}\"",
                        ":action=\"(window.__HC_BASE_API__ || '') + getUploadAction('$1')\"");
            }
            if (!attrs.contains(":headers") && !attrs.contains(" headers=")) {
                newAttrs += " :headers=\"uploadHeaders\"";
            }
            if (!newAttrs.equals(attrs)) {
                matcher.appendReplacement(sb,
                        Matcher.quoteReplacement(matcher.group(1) + newAttrs + matcher.group(3)));
            } else {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
            }
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private String ensureUploadActionOnComponentTags(String template, String tableName) {
        Pattern componentPattern = Pattern.compile(
                "(<(?:FileUpload|file-upload|ImageUpload|image-upload)\\b)([^>/]*)(/?>)",
                Pattern.CASE_INSENSITIVE);
        Matcher matcher = componentPattern.matcher(template);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String attrs = matcher.group(2);
            if (attrs.contains(":action") || attrs.contains(" action=")) {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
                continue;
            }
            String actionAttr = " :action=\"getUploadAction('" + tableName + "')\"";
            matcher.appendReplacement(sb,
                    Matcher.quoteReplacement(matcher.group(1) + attrs + actionAttr + matcher.group(3)));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private String fixWrongUploadActionLiteral(String template, String tableName) {
        Pattern componentPattern = Pattern.compile(
                "(<(?:FileUpload|file-upload|ImageUpload|image-upload|AudioUpload|audio-upload|VideoUpload|video-upload)\\b)([^>/]*)(/?>)",
                Pattern.CASE_INSENSITIVE);
        Matcher matcher = componentPattern.matcher(template);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String attrs = matcher.group(2);
            String fixedAttrs = attrs
                    .replaceAll("action=\"/common/lowCode/file/upload/" + Pattern.quote(tableName) + "\"",
                            ":action=\"getUploadAction('" + tableName + "')\"")
                    .replaceAll("action=\"/lowCode/file/upload/" + Pattern.quote(tableName) + "\"",
                            ":action=\"getUploadAction('" + tableName + "')\"")
                    .replaceAll(
                            ":action=\"\\(window\\.__HC_BASE_API__ \\|\\| ''\\) \\+ getUploadAction\\('"
                                    + Pattern.quote(tableName) + "'\\)\"",
                            ":action=\"getUploadAction('" + tableName + "')\"");
            matcher.appendReplacement(sb,
                    Matcher.quoteReplacement(matcher.group(1) + fixedAttrs + matcher.group(3)));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private String ensureUploadActionOnBlock(String block, String tableName) {
        if (StringUtils.isEmpty(tableName) || block.contains(":action") || block.contains("getUploadAction")) {
            return block;
        }
        return block.replaceFirst(
                "(<(?:FileUpload|file-upload|ImageUpload|image-upload)\\b)([^>/]*)(/?>)",
                "$1$2 :action=\"getUploadAction('" + tableName + "')\"$3");
    }

    /**
     * 当模板使用上传组件或 el-upload 时，确保 Script 中存在 getUploadAction / uploadHeaders helper。
     */
    public String ensureUploadActionHelper(String script, String template) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        boolean templateNeeds = StringUtils.isNotEmpty(template)
                && (template.contains("getUploadAction(")
                        || template.contains("uploadHeaders")
                        || UPLOAD_COMPONENT_TAG.matcher(template).find()
                        || template.contains("file-upload") || template.contains("image-upload")
                        || template.contains("FileUpload") || template.contains("ImageUpload")
                        || template.contains("<el-upload"));
        if (!templateNeeds && !script.contains("getUploadAction(") && !script.contains("uploadHeaders")) {
            return script;
        }
        String result = script;
        boolean needsAction = !hasGetUploadActionDefinition(result);
        boolean needsHeaders = !hasUploadHeadersDefinition(result)
                && StringUtils.isNotEmpty(template) && template.contains("<el-upload");
        if (needsAction && needsHeaders) {
            result = injectAtAnchor(result, UPLOAD_HELPER_BLOCK);
            log.info("已为 Script 注入上传地址与认证 headers helper");
        } else {
            if (needsHeaders) {
                result = injectAtAnchor(result, UPLOAD_HEADERS_ONLY_BLOCK);
                log.info("已为 Script 注入 uploadHeaders 认证 helper");
            }
            if (needsAction) {
                result = injectAtAnchor(result, UPLOAD_ACTION_ONLY_BLOCK);
                log.info("已为 Script 注入 getUploadAction helper");
            } else {
                result = normalizeGetUploadAction(result);
            }
        }
        return result;
    }

    private static final String UPLOAD_ACTION_ONLY_BLOCK =
            "\nconst getUploadAction = (tName) => `/lowCode/file/upload/${tName}`;\n";

    private static final String UPLOAD_HEADERS_ONLY_BLOCK =
            "\nconst getToken = () => { const m = document.cookie.match(/Admin-Token=([^;]+)/);"
                    + " return m ? decodeURIComponent(m[1]) : ((window.__HC_STORES__ && window.__HC_STORES__.user"
                    + " && window.__HC_STORES__.user.token) || ''); };\n"
                    + "const uploadHeaders = computed(() => {"
                    + " const h = { Authorization: 'Bearer ' + getToken(), Accept: 'application/json' };"
                    + " const appId = sessionStorage.getItem('App-Id');"
                    + " if (appId) h['X-App-Id'] = appId;"
                    + " return h;"
                    + " });\n";

    private String injectAtAnchor(String script, String helper) {
        String[] anchors = {
                "(const router = useRouter\\(\\);\\s*\\n)",
                "(const route = useRoute\\(\\);\\s*\\n)",
                "(const request = [^\\n]+;\\s*\\n)",
                "(const \\{[^}]*\\} = window\\.ElementPlus[^;]*;\\s*\\n)"
        };
        for (String anchor : anchors) {
            Matcher matcher = Pattern.compile(anchor).matcher(script);
            if (matcher.find()) {
                int pos = matcher.end(1);
                return script.substring(0, pos) + helper + script.substring(pos);
            }
        }
        Matcher importMatcher = Pattern.compile("^(import .+;\\s*\\n)+", Pattern.MULTILINE).matcher(script);
        if (importMatcher.find()) {
            int pos = importMatcher.end();
            return script.substring(0, pos) + helper + script.substring(pos);
        }
        int platformStart = script.indexOf(LowcodeSfcScriptContract.PLATFORM_CRUD_START);
        if (platformStart >= 0) {
            return script.substring(0, platformStart) + helper + script.substring(platformStart);
        }
        int scriptEnd = script.lastIndexOf("</script>");
        if (scriptEnd > 0) {
            return script.substring(0, scriptEnd) + helper + script.substring(scriptEnd);
        }
        return script + helper;
    }

    /**
     * file-upload 组件内部会拼接 BASE_API，getUploadAction 须只返回 /lowCode/file/upload/... 相对路径。
     * 移除误加的 __HC_BASE_API__ 前缀，避免 /common/common/... 双前缀。
     */
    private String normalizeGetUploadAction(String script) {
        return script.replaceAll(
                "(const\\s+getUploadAction\\s*=\\s*(?:async\\s*)?\\([^)]*\\)\\s*=>\\s*)"
                        + "(?:\\(window\\.__HC_BASE_API__\\s*\\|\\|\\s*''\\)\\s*\\+\\s*)?`(/lowCode/file/upload/\\$\\{tName\\})`",
                "$1`$2`");
    }

    private boolean hasGetUploadActionDefinition(String script) {
        return GET_UPLOAD_ACTION_DEF.matcher(script).find();
    }

    private boolean hasUploadHeadersDefinition(String script) {
        return UPLOAD_HEADERS_DEF.matcher(script).find();
    }

    private static final class RelateFieldMeta {
        private String columnName;
        private String modelTableName;
        private String dialogType = "select";
        private String showType = "title";
        private String placeholder;
        private String disabledExpr = "formMode === 'view'";
        private String vModel;
    }

    private static final class UploadFieldMeta {
        private String columnName;
        private String modelTableName;
        private String componentTag = "file-upload";
    }
}
