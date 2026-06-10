package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.ai.service.lowcode.helper.LowcodePageLayoutDescriptor.LowcodeFormBlockBinding;

/**
 * 解析 AI 页面布局 JSON（&lt;page-layout&gt; 或兼容 &lt;form-bindings&gt;）。
 */
@Component
public class LowcodePageLayoutParser {

    private static final Pattern PAGE_LAYOUT_BLOCK = Pattern.compile(
            "<page-layout>\\s*([\\s\\S]*?)\\s*</page-layout>",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern FORM_BINDINGS_BLOCK = Pattern.compile(
            "<form-bindings>\\s*([\\s\\S]*?)\\s*</form-bindings>",
            Pattern.CASE_INSENSITIVE);

    public LowcodePageLayoutDescriptor parse(String content) {
        LowcodePageLayoutDescriptor descriptor = new LowcodePageLayoutDescriptor();
        if (StringUtils.isEmpty(content)) {
            return descriptor;
        }
        String jsonText = extractJsonText(content);
        if (StringUtils.isEmpty(jsonText)) {
            return descriptor;
        }
        try {
            Object root = JSON.parse(jsonText);
            if (root instanceof JSONObject object) {
                JSONObject layout = object.containsKey("pageLayout") ? object.getJSONObject("pageLayout") : object;
                if (layout == null) {
                    return descriptor;
                }
                parseFormBlocks(descriptor, layout.getJSONArray("formBlocks"));
                parseListBlocks(descriptor, layout.getJSONArray("listBlocks"));
                if (descriptor.getFormBlocks().isEmpty() && layout.containsKey("fields")) {
                    LowcodeFormBlockBinding block = new LowcodeFormBlockBinding();
                    block.setBlockId(layout.getString("blockId"));
                    block.setTableName(layout.getString("tableName"));
                    block.setFields(parseFields(layout.getJSONArray("fields"), block.getBlockId(), block.getTableName()));
                    descriptor.getFormBlocks().add(block);
                }
            }
        } catch (Exception ignored) {
            return descriptor;
        }
        return descriptor;
    }

    /** 兼容旧版：仅表单字段列表 */
    public List<LowcodeFormFieldBinding> parseFormFieldsOnly(String content) {
        List<LowcodeFormFieldBinding> fields = new ArrayList<>();
        LowcodePageLayoutDescriptor descriptor = parse(content);
        for (LowcodeFormBlockBinding block : descriptor.getFormBlocks()) {
            fields.addAll(block.getFields());
        }
        return fields;
    }

    private void parseFormBlocks(LowcodePageLayoutDescriptor descriptor, JSONArray blocks) {
        if (blocks == null) {
            return;
        }
        for (int i = 0; i < blocks.size(); i++) {
            JSONObject blockJson = blocks.getJSONObject(i);
            if (blockJson == null) {
                continue;
            }
            LowcodeFormBlockBinding block = new LowcodeFormBlockBinding();
            block.setBlockId(blockJson.getString("blockId"));
            block.setTableName(blockJson.getString("tableName"));
            block.setFields(parseFields(blockJson.getJSONArray("fields"), block.getBlockId(), block.getTableName()));
            descriptor.getFormBlocks().add(block);
        }
    }

    private void parseListBlocks(LowcodePageLayoutDescriptor descriptor, JSONArray blocks) {
        if (blocks == null) {
            return;
        }
        for (int i = 0; i < blocks.size(); i++) {
            JSONObject item = blocks.getJSONObject(i);
            if (item == null || StringUtils.isEmpty(item.getString("tableName"))) {
                continue;
            }
            LowcodeListBlockBinding binding = new LowcodeListBlockBinding();
            binding.setMarkerId(item.getString("markerId"));
            binding.setTableName(item.getString("tableName"));
            binding.setMode(StringUtils.isNotEmpty(item.getString("mode")) ? item.getString("mode") : "table-only");
            if (item.containsKey("useDefault")) {
                binding.setUseDefault(item.getBoolean("useDefault"));
            }
            if (item.containsKey("subTable")) {
                binding.setSubTable(item.getBoolean("subTable"));
            }
            binding.setParentKey(item.getString("parentKey"));
            binding.setVarPrefix(item.getString("varPrefix"));
            descriptor.getListBlocks().add(binding);
        }
    }

    private List<LowcodeFormFieldBinding> parseFields(JSONArray fields, String blockId, String tableName) {
        List<LowcodeFormFieldBinding> result = new ArrayList<>();
        if (fields == null) {
            return result;
        }
        for (int i = 0; i < fields.size(); i++) {
            JSONObject item = fields.getJSONObject(i);
            if (item == null || StringUtils.isEmpty(item.getString("columnName"))) {
                continue;
            }
            LowcodeFormFieldBinding binding = new LowcodeFormFieldBinding();
            binding.setColumnName(item.getString("columnName"));
            binding.setTableName(StringUtils.isNotEmpty(item.getString("tableName"))
                    ? item.getString("tableName") : tableName);
            binding.setMarkerId(item.getString("markerId"));
            binding.setBlockId(StringUtils.isNotEmpty(item.getString("blockId"))
                    ? item.getString("blockId") : blockId);
            if (item.containsKey("span")) {
                binding.setSpan(item.getInteger("span"));
            }
            result.add(binding);
        }
        return result;
    }

    private String extractJsonText(String content) {
        Matcher pageMatcher = PAGE_LAYOUT_BLOCK.matcher(content);
        if (pageMatcher.find()) {
            return pageMatcher.group(1).trim();
        }
        Matcher formMatcher = FORM_BINDINGS_BLOCK.matcher(content);
        if (formMatcher.find()) {
            return formMatcher.group(1).trim();
        }
        String trimmed = content.trim();
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            return trimmed;
        }
        return null;
    }
}
