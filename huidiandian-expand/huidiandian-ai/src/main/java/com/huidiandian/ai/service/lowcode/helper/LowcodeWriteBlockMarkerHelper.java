package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.utils.StringUtils;

/**
 * 一键编写 W3 后兜底：为业务区域补齐 LC_BLOCK / NATIVE_BLOCK / BLOCK 标记，
 * 便于「页面优化」对话框识别并可一键插入目标代码。
 */
@Component
public class LowcodeWriteBlockMarkerHelper {

    private static final Pattern LC_TAG = Pattern.compile(
            "<(lc-[a-z0-9-]+)(\\s[^>]*)?(/?)>",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern EXISTING_BLOCK = Pattern.compile(
            "<!--\\s*(?:LC_DYNAMIC_START|LC_BLOCK|NATIVE_BLOCK|BLOCK)\\s*:\\s*([\\w_-]+)\\s*-->",
            Pattern.CASE_INSENSITIVE);

    /**
     * 按 W1 mapping_json 为缺失标记的组件/原生区块补齐注释。
     * 已有同名 blockId 时不重复包裹。
     */
    public String ensureBusinessBlockMarkers(String vueCode, JSONObject mapping) {
        if (StringUtils.isEmpty(vueCode) || mapping == null) {
            return vueCode;
        }
        String result = vueCode;
        Map<String, String> existing = collectExistingBlockIds(result);

        List<BlockSpec> specs = new ArrayList<>();
        collectFromArray(specs, mapping.getJSONArray("components"), "LC_BLOCK", true);
        collectFromArray(specs, mapping.getJSONArray("nativeBlocks"), "NATIVE_BLOCK", false);
        collectZones(specs, mapping.getJSONArray("layoutZones"));

        for (BlockSpec spec : specs) {
            if (StringUtils.isEmpty(spec.slot) || existing.containsKey(spec.slot)) {
                continue;
            }
            String wrapped = wrapFirstMatch(result, spec);
            if (wrapped != null && !wrapped.equals(result)) {
                result = wrapped;
                existing.put(spec.slot, spec.kind);
            }
        }
        return result;
    }

    private static Map<String, String> collectExistingBlockIds(String vue) {
        Map<String, String> map = new LinkedHashMap<>();
        Matcher m = EXISTING_BLOCK.matcher(vue);
        while (m.find()) {
            map.put(m.group(1), "exists");
        }
        return map;
    }

    private static void collectFromArray(List<BlockSpec> specs, JSONArray array, String kind,
            boolean isLcComponent) {
        if (array == null || array.isEmpty()) {
            return;
        }
        for (int i = 0; i < array.size(); i++) {
            JSONObject item = array.getJSONObject(i);
            if (item == null) {
                continue;
            }
            String slot = firstNonBlank(item.getString("slot"), item.getString("blockId"));
            if (StringUtils.isEmpty(slot)) {
                continue;
            }
            String label = firstNonBlank(item.getString("label"), item.getString("title"),
                    item.getString("description"), slot);
            String tagHint = isLcComponent
                    ? normalizeLcTag(item.getString("component"))
                    : null;
            specs.add(new BlockSpec(slot, label, kind, tagHint, isLcComponent));
        }
    }

    private static void collectZones(List<BlockSpec> specs, JSONArray zones) {
        if (zones == null || zones.isEmpty()) {
            return;
        }
        for (int i = 0; i < zones.size(); i++) {
            JSONObject zone = zones.getJSONObject(i);
            if (zone == null) {
                continue;
            }
            String slot = firstNonBlank(zone.getString("slot"), zone.getString("blockId"));
            if (StringUtils.isEmpty(slot)) {
                continue;
            }
            // 若 components 已同 slot，优先用 LC_BLOCK，跳过重复 zone
            boolean duplicate = false;
            for (BlockSpec s : specs) {
                if (slot.equals(s.slot)) {
                    duplicate = true;
                    break;
                }
            }
            if (duplicate) {
                continue;
            }
            String label = firstNonBlank(zone.getString("label"), zone.getString("role"), slot);
            specs.add(new BlockSpec(slot, label, "BLOCK", null, false));
        }
    }

    private static String wrapFirstMatch(String vue, BlockSpec spec) {
        if (spec.isLcComponent && StringUtils.isNotEmpty(spec.tagHint)) {
            return wrapFirstLcTag(vue, spec);
        }
        // native / zone：尝试按 class="zone-{slot}" 或 class 含 slot 的 div 包裹
        Pattern zoneDiv = Pattern.compile(
                "<div([^>]*\\bclass\\s*=\\s*[\"'][^\"']*\\b(?:zone-)?" + Pattern.quote(spec.slot)
                        + "\\b[^\"']*[\"'][^>]*)>",
                Pattern.CASE_INSENSITIVE);
        Matcher zm = zoneDiv.matcher(vue);
        if (zm.find()) {
            int start = zm.start();
            String element = extractElement(vue, start, "div");
            if (StringUtils.isNotEmpty(element) && !isAlreadyWrapped(vue, start)) {
                return replaceOnce(vue, start, element.length(), wrap(spec, element));
            }
        }
        return vue;
    }

    private static String wrapFirstLcTag(String vue, BlockSpec spec) {
        Matcher m = LC_TAG.matcher(vue);
        while (m.find()) {
            String tag = m.group(1).toLowerCase(Locale.ROOT);
            if (!tag.equals(spec.tagHint)) {
                continue;
            }
            int start = m.start();
            if (isAlreadyWrapped(vue, start)) {
                continue;
            }
            String selfClose = m.group(3);
            String element;
            if (StringUtils.isNotEmpty(selfClose) || (m.group(0) != null && m.group(0).endsWith("/>"))) {
                element = m.group(0);
            } else {
                element = extractElement(vue, start, tag);
            }
            if (StringUtils.isEmpty(element)) {
                continue;
            }
            return replaceOnce(vue, start, element.length(), wrap(spec, element));
        }
        return vue;
    }

    private static boolean isAlreadyWrapped(String vue, int elementStart) {
        int lookBack = Math.max(0, elementStart - 280);
        String prefix = vue.substring(lookBack, elementStart);
        return EXISTING_BLOCK.matcher(prefix).find();
    }

    private static String wrap(BlockSpec spec, String element) {
        String label = normalizeLabel(spec.label, spec.slot);
        return "<!-- 业务区域：" + label + " -->\n"
                + "<!-- " + spec.kind + ": " + spec.slot + " -->\n"
                + element + "\n"
                + "<!-- /" + (spec.kind.equals("LC_DYNAMIC_START") ? "LC_DYNAMIC_END" : spec.kind) + " -->";
    }

    private static String normalizeLabel(String label, String slot) {
        String raw = StringUtils.isNotEmpty(label) ? label.trim() : slot;
        raw = raw.replaceAll("[\\r\\n]+", " ").trim();
        if (raw.length() > 36) {
            raw = raw.substring(0, 36);
        }
        // 保证命中前端 isSectionComment（需含 栏/区域/…）
        if (!raw.contains("区域") && !raw.contains("栏") && !raw.contains("面板") && !raw.contains("区")) {
            raw = "业务区域-" + raw;
        }
        return raw;
    }

    private static String normalizeLcTag(String component) {
        if (StringUtils.isEmpty(component)) {
            return null;
        }
        String camel = component.trim();
        String kebab = camel.replaceAll("([a-z])([A-Z])", "$1-$2").toLowerCase(Locale.ROOT);
        if (kebab.startsWith("lc-")) {
            return kebab;
        }
        if (kebab.startsWith("lc") && kebab.length() > 2) {
            return "lc-" + kebab.substring(2);
        }
        return "lc-" + kebab;
    }

    private static String extractElement(String source, int start, String tagName) {
        if (start < 0 || start >= source.length()) {
            return "";
        }
        Pattern open = Pattern.compile("<" + Pattern.quote(tagName) + "\\b[^>]*>", Pattern.CASE_INSENSITIVE);
        Matcher om = open.matcher(source);
        if (!om.find(start) || om.start() != start) {
            // 允许 start 已对准开标签
            if (!source.regionMatches(true, start, "<" + tagName, 0, tagName.length() + 1)) {
                return "";
            }
        }
        int openEnd = source.indexOf('>', start);
        if (openEnd < 0) {
            return "";
        }
        String openTag = source.substring(start, openEnd + 1);
        if (openTag.endsWith("/>") || openTag.matches("(?is).*/\\s*>")) {
            return openTag;
        }
        Pattern openTagReg = Pattern.compile("<" + Pattern.quote(tagName) + "\\b[^>]*>", Pattern.CASE_INSENSITIVE);
        Pattern closeTagReg = Pattern.compile("</" + Pattern.quote(tagName) + "\\s*>", Pattern.CASE_INSENSITIVE);
        int pos = openEnd + 1;
        int depth = 1;
        while (depth > 0 && pos < source.length()) {
            Matcher nextOpen = openTagReg.matcher(source);
            Matcher nextClose = closeTagReg.matcher(source);
            boolean hasOpen = nextOpen.find(pos);
            boolean hasClose = nextClose.find(pos);
            if (!hasClose) {
                break;
            }
            if (hasOpen && nextOpen.start() < nextClose.start()) {
                depth++;
                pos = nextOpen.end();
                continue;
            }
            depth--;
            if (depth == 0) {
                return source.substring(start, nextClose.end());
            }
            pos = nextClose.end();
        }
        return "";
    }

    private static String replaceOnce(String source, int start, int length, String replacement) {
        return source.substring(0, start) + replacement + source.substring(start + length);
    }

    private static String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String v : values) {
            if (StringUtils.isNotEmpty(v)) {
                return v.trim();
            }
        }
        return null;
    }

    private static final class BlockSpec {
        private final String slot;
        private final String label;
        private final String kind;
        private final String tagHint;
        private final boolean isLcComponent;

        private BlockSpec(String slot, String label, String kind, String tagHint, boolean isLcComponent) {
            this.slot = slot;
            this.label = label;
            this.kind = kind;
            this.tagHint = tagHint;
            this.isLcComponent = isLcComponent;
        }
    }
}
