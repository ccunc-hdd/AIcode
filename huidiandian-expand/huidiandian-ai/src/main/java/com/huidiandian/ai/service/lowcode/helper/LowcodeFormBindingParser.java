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

/**
 * 解析 AI 输出的表单字段绑定 JSON（&lt;form-bindings&gt; 围栏）。
 */
@Component
public class LowcodeFormBindingParser {

    private static final Pattern FORM_BINDINGS_BLOCK = Pattern.compile(
            "<form-bindings>\\s*([\\s\\S]*?)\\s*</form-bindings>",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern JSON_ARRAY = Pattern.compile("\\[\\s*\\{[\\s\\S]*\\}\\s*\\]");

    public List<LowcodeFormFieldBinding> parse(String content) {
        List<LowcodeFormFieldBinding> bindings = new ArrayList<>();
        if (StringUtils.isEmpty(content)) {
            return bindings;
        }
        String jsonText = extractJsonText(content);
        if (StringUtils.isEmpty(jsonText)) {
            return bindings;
        }
        try {
            Object root = JSON.parse(jsonText);
            if (root instanceof JSONArray array) {
                appendFromArray(bindings, array, null);
            } else if (root instanceof JSONObject object) {
                JSONArray fields = object.getJSONArray("fields");
                if (fields != null) {
                    appendFromArray(bindings, fields, object.getString("blockId"));
                }
                JSONArray blocks = object.getJSONArray("formBlocks");
                if (blocks != null) {
                    for (int i = 0; i < blocks.size(); i++) {
                        JSONObject block = blocks.getJSONObject(i);
                        if (block == null) {
                            continue;
                        }
                        String blockId = block.getString("blockId");
                        String tableName = block.getString("tableName");
                        JSONArray blockFields = block.getJSONArray("fields");
                        if (blockFields != null) {
                            appendFromBlockArray(bindings, blockFields, blockId, tableName);
                        }
                    }
                }
            }
        } catch (Exception ignored) {
            return bindings;
        }
        return bindings;
    }

    private void appendFromArray(List<LowcodeFormFieldBinding> bindings, JSONArray array, String defaultBlockId) {
        for (int i = 0; i < array.size(); i++) {
            JSONObject item = array.getJSONObject(i);
            LowcodeFormFieldBinding binding = toBinding(item, defaultBlockId, null);
            if (binding != null) {
                bindings.add(binding);
            }
        }
    }

    private void appendFromBlockArray(List<LowcodeFormFieldBinding> bindings, JSONArray array,
            String blockId, String tableName) {
        for (int i = 0; i < array.size(); i++) {
            JSONObject item = array.getJSONObject(i);
            LowcodeFormFieldBinding binding = toBinding(item, blockId, tableName);
            if (binding != null) {
                bindings.add(binding);
            }
        }
    }

    private LowcodeFormFieldBinding toBinding(JSONObject item, String defaultBlockId, String defaultTableName) {
        if (item == null || StringUtils.isEmpty(item.getString("columnName"))) {
            return null;
        }
        LowcodeFormFieldBinding binding = new LowcodeFormFieldBinding();
        binding.setColumnName(item.getString("columnName"));
        binding.setTableName(StringUtils.isNotEmpty(item.getString("tableName"))
                ? item.getString("tableName") : defaultTableName);
        binding.setMarkerId(item.getString("markerId"));
        binding.setBlockId(StringUtils.isNotEmpty(item.getString("blockId"))
                ? item.getString("blockId") : defaultBlockId);
        if (item.containsKey("span")) {
            binding.setSpan(item.getInteger("span"));
        }
        return binding;
    }

    private String extractJsonText(String content) {
        Matcher blockMatcher = FORM_BINDINGS_BLOCK.matcher(content);
        if (blockMatcher.find()) {
            return blockMatcher.group(1).trim();
        }
        Matcher arrayMatcher = JSON_ARRAY.matcher(content);
        if (arrayMatcher.find()) {
            return arrayMatcher.group(0).trim();
        }
        String trimmed = content.trim();
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            return trimmed;
        }
        return null;
    }
}
