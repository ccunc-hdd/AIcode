package com.huidiandian.ai.service.lowcode.helper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.utils.StringUtils;

/**
 * 流水线产物指纹：规范化 JSON（稳定键序）+ 版本前缀 SHA-256。
 * <p>
 * 与 {@link LowcodeSchemaFingerprintHelper} 分离：后者仅用于 Golden SQL 列白名单身份，不可作为产物缓存键。
 */
@Component
public class LowcodeArtifactFingerprintHelper {

    private static final Logger log = LoggerFactory.getLogger(LowcodeArtifactFingerprintHelper.class);

    /** 算法版本前缀，变更 canonical 规则时必须递增 */
    public static final String VERSION_PREFIX = "v1:";

    private static final int SHA256_HEX_LEN = 64;

    /**
     * 对任意 JSON 可序列化对象计算指纹。
     */
    public String digest(Object input) {
        String canonical = canonicalizeJson(input);
        if (StringUtils.isEmpty(canonical)) {
            return "";
        }
        return VERSION_PREFIX + sha256Hex(canonical);
    }

    /**
     * 对原始文本（SQL / Vue / pageDescription 等）计算指纹。
     */
    public String digestText(String text) {
        if (StringUtils.isEmpty(text)) {
            return "";
        }
        return VERSION_PREFIX + sha256Hex(text.trim());
    }

    /**
     * 指纹是否具备缓存身份（含版本前缀且长度正确）。
     */
    public static boolean isValidDigest(String digest) {
        return StringUtils.isNotEmpty(digest)
                && digest.startsWith(VERSION_PREFIX)
                && digest.length() == VERSION_PREFIX.length() + SHA256_HEX_LEN;
    }

    /**
     * 两个有效指纹是否一致。
     */
    public static boolean matches(String digest, String expected) {
        return isValidDigest(digest) && isValidDigest(expected) && digest.equals(expected);
    }

    /**
     * 规范化 JSON 为稳定字符串（供单测断言算法输入形态）。
     */
    public static String canonicalizeJson(Object input) {
        if (input == null) {
            return "";
        }
        Object normalized = normalizeValue(input);
        if (normalized == null) {
            return "null";
        }
        return JSON.toJSONString(normalized);
    }

    private static Object normalizeValue(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof JSONObject jsonObject) {
            return normalizeObject(jsonObject);
        }
        if (value instanceof Map<?, ?> map) {
            return normalizeMap(map);
        }
        if (value instanceof JSONArray jsonArray) {
            return normalizeArray(jsonArray);
        }
        if (value instanceof Collection<?> collection) {
            List<Object> list = new ArrayList<>();
            for (Object item : collection) {
                list.add(normalizeValue(item));
            }
            return list;
        }
        if (value instanceof Object[] array) {
            List<Object> list = new ArrayList<>(array.length);
            for (Object item : array) {
                list.add(normalizeValue(item));
            }
            return list;
        }
        return value;
    }

    private static TreeMap<String, Object> normalizeObject(JSONObject jsonObject) {
        TreeMap<String, Object> sorted = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (String key : jsonObject.keySet()) {
            if (StringUtils.isEmpty(key)) {
                continue;
            }
            sorted.put(key.toLowerCase(Locale.ROOT), normalizeValue(jsonObject.get(key)));
        }
        return sorted;
    }

    private static TreeMap<String, Object> normalizeMap(Map<?, ?> map) {
        TreeMap<String, Object> sorted = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (entry.getKey() == null) {
                continue;
            }
            sorted.put(String.valueOf(entry.getKey()).toLowerCase(Locale.ROOT), normalizeValue(entry.getValue()));
        }
        return sorted;
    }

    private static List<Object> normalizeArray(JSONArray jsonArray) {
        List<Object> list = new ArrayList<>(jsonArray.size());
        for (int i = 0; i < jsonArray.size(); i++) {
            list.add(normalizeValue(jsonArray.get(i)));
        }
        return list;
    }

    private static String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            log.warn("SHA-256 不可用，产物指纹置空: {}", e.getMessage());
            return "";
        }
    }

    /**
     * 构建 W1 单服务 SQL 输入身份。
     */
    public String digestSqlServiceInput(String w1OutputDigest, PlannedServiceInputSpec spec) {
        if (!isValidDigest(w1OutputDigest) || spec == null || StringUtils.isEmpty(spec.getServiceCode())) {
            return "";
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("w1OutputDigest", w1OutputDigest);
        payload.put("serviceCode", spec.getServiceCode());
        payload.put("type", StringUtils.nvl(spec.getType(), ""));
        payload.put("expectedKeys", spec.getExpectedKeys());
        return digest(payload);
    }

    /**
     * 构建 W3 聚合输入身份。
     */
    public String digestVueAggregateInput(String w1OutputDigest, String servicesJson, String sqlAggregateDigest) {
        if (!isValidDigest(w1OutputDigest)) {
            return "";
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("w1OutputDigest", w1OutputDigest);
        payload.put("servicesJson", StringUtils.nvl(servicesJson, "[]"));
        if (isValidDigest(sqlAggregateDigest)) {
            payload.put("sqlAggregateDigest", sqlAggregateDigest);
        }
        return digest(payload);
    }

    /**
     * 按 serviceCode 顺序拼接各 SQL outputDigest。
     */
    public String digestSqlArtifactsAggregate(Map<String, SqlArtifactDigestView> byService) {
        if (byService == null || byService.isEmpty()) {
            return "";
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        byService.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> {
                    SqlArtifactDigestView view = entry.getValue();
                    if (view == null || !isValidDigest(view.getOutputDigest())) {
                        return;
                    }
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("serviceCode", entry.getKey());
                    row.put("outputDigest", view.getOutputDigest());
                    rows.add(row);
                });
        if (rows.isEmpty()) {
            return "";
        }
        return digest(rows);
    }

    /**
     * W2 单服务输入规格（仅用于指纹计算，避免 pipeline 包循环依赖）。
     */
    public static final class PlannedServiceInputSpec {

        private final String serviceCode;
        private final String type;
        private final List<String> expectedKeys;

        public PlannedServiceInputSpec(String serviceCode, String type, List<String> expectedKeys) {
            this.serviceCode = serviceCode;
            this.type = type;
            this.expectedKeys = expectedKeys == null ? List.of() : List.copyOf(expectedKeys);
        }

        public String getServiceCode() {
            return serviceCode;
        }

        public String getType() {
            return type;
        }

        public List<String> getExpectedKeys() {
            return expectedKeys;
        }
    }

    /**
     * SQL 产物 outputDigest 视图。
     */
    public static final class SqlArtifactDigestView {

        private final String outputDigest;

        public SqlArtifactDigestView(String outputDigest) {
            this.outputDigest = outputDigest;
        }

        public String getOutputDigest() {
            return outputDigest;
        }
    }
}
