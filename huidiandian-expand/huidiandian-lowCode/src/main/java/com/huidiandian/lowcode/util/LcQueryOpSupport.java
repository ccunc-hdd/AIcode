package com.huidiandian.lowcode.util;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import com.huidiandian.common.utils.StringUtils;

/**
 * 低代码内置 list 查询比较运算符后缀支持。
 * <p>
 * 传参约定（物理列名 + 后缀）：
 * <ul>
 *   <li>{@code col_ne} → {@code <>}；值为 Collection 时 → {@code NOT IN}</li>
 *   <li>{@code col_gt} → {@code >}</li>
 *   <li>{@code col_gte} / {@code col_start} → {@code >=}</li>
 *   <li>{@code col_lt} → {@code <}</li>
 *   <li>{@code col_lte} / {@code col_end} → {@code <=}</li>
 * </ul>
 */
public final class LcQueryOpSupport {

    /**
     * 比较运算符后缀（较长的放前面，便于匹配时优先）。
     */
    public static final List<String> COMPARE_SUFFIXES = Collections.unmodifiableList(Arrays.asList(
            "_start", "_end", "_gte", "_lte", "_ne", "_gt", "_lt"));

    private LcQueryOpSupport() {
    }

    /**
     * 若 data 中存在「合法列名 + 比较后缀」的键，则写入 safeData（防注入：基列名必须在白名单）。
     *
     * @param columnName 物理列名
     * @param data       原始请求参数
     * @param safeData   过滤后的安全参数
     */
    public static void putCompareOpParams(String columnName, Map<String, Object> data, Map<String, Object> safeData) {
        if (StringUtils.isEmpty(columnName) || data == null || safeData == null) {
            return;
        }
        for (String suffix : COMPARE_SUFFIXES) {
            String opKey = columnName + suffix;
            if (!data.containsKey(opKey)) {
                continue;
            }
            Object opVal = data.get(opKey);
            if (opVal == null) {
                continue;
            }
            if (opVal instanceof String && ((String) opVal).isEmpty()) {
                continue;
            }
            safeData.put(opKey, opVal);
        }
    }

    /**
     * 从带后缀的查询键解析物理列名；非比较后缀则返回 null。
     */
    public static String resolveBaseColumn(String key) {
        if (StringUtils.isEmpty(key)) {
            return null;
        }
        for (String suffix : COMPARE_SUFFIXES) {
            if (key.endsWith(suffix) && key.length() > suffix.length()) {
                return key.substring(0, key.length() - suffix.length());
            }
        }
        return null;
    }
}
