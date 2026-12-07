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
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.utils.StringUtils;

/**
 * Schema 指纹：基于 W1 已确认/实际注入的表字段白名单做规范化排序后 SHA-256。
 * <p>
 * 不含时间戳；列集合使用有序结构，避免 HashMap 随机顺序导致指纹漂移。
 */
@Component
public class LowcodeSchemaFingerprintHelper {

    private static final Logger log = LoggerFactory.getLogger(LowcodeSchemaFingerprintHelper.class);

    /** 平台默认方言（与 W2 system prompt「MySQL DBA」一致） */
    public static final String DIALECT_MYSQL = "mysql";

    @Autowired
    private LowcodeModelTableRegistry modelTableRegistry;

    /**
     * 从 mapping 选中表加载物理列并计算指纹。
     * <p>
     * 任一选中表列加载失败或为空时整指纹失败（返回空串），禁止静默漏表。
     */
    public String fingerprintFromMapping(JSONObject mappingJson) {
        Set<String> tables = LowcodeSchemaLinkingHelper.collectSelectedTables(mappingJson);
        if (tables.isEmpty()) {
            return "";
        }
        Map<String, Collection<String>> tableColumns = new LinkedHashMap<>();
        for (String table : tables) {
            if (StringUtils.isEmpty(table)) {
                continue;
            }
            Set<String> columns = modelTableRegistry != null
                    ? modelTableRegistry.loadTableColumnsByName(table) : null;
            if (columns == null || columns.isEmpty()) {
                log.warn("Schema 指纹失败：表 {} 列白名单为空或加载失败，禁止漏表", table);
                return "";
            }
            tableColumns.put(table, columns);
        }
        if (tableColumns.isEmpty()) {
            return "";
        }
        return fingerprint(tableColumns);
    }

    /**
     * 对 table → columns 白名单计算稳定指纹。
     * <p>
     * 任一表列集合为空则整指纹失败（返回 ""），不得跳过该表继续哈希。
     *
     * @return 64 位小写 hex；入参为空或任一表无有效列时返回 ""
     */
    public static String fingerprint(Map<String, ? extends Collection<String>> tableColumns) {
        if (tableColumns == null || tableColumns.isEmpty()) {
            return "";
        }
        TreeMap<String, TreeSet<String>> normalized = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Map.Entry<String, ? extends Collection<String>> entry : tableColumns.entrySet()) {
            if (entry == null || StringUtils.isEmpty(entry.getKey())) {
                return "";
            }
            if (entry.getValue() == null) {
                return "";
            }
            TreeSet<String> cols = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            for (String col : entry.getValue()) {
                if (StringUtils.isNotEmpty(col)) {
                    cols.add(col.trim());
                }
            }
            if (cols.isEmpty()) {
                return "";
            }
            normalized.put(entry.getKey().trim(), cols);
        }
        if (normalized.isEmpty()) {
            return "";
        }
        StringBuilder canonical = new StringBuilder();
        boolean firstTable = true;
        for (Map.Entry<String, TreeSet<String>> entry : normalized.entrySet()) {
            if (!firstTable) {
                canonical.append('|');
            }
            firstTable = false;
            canonical.append(entry.getKey().toLowerCase(Locale.ROOT)).append(':');
            boolean firstCol = true;
            for (String col : entry.getValue()) {
                if (!firstCol) {
                    canonical.append(',');
                }
                firstCol = false;
                canonical.append(col.toLowerCase(Locale.ROOT));
            }
        }
        return sha256Hex(canonical.toString());
    }

    /**
     * 规范化规范串（供单测断言算法输入形态）。
     */
    public static String canonicalize(Map<String, ? extends Collection<String>> tableColumns) {
        if (tableColumns == null || tableColumns.isEmpty()) {
            return "";
        }
        TreeMap<String, TreeSet<String>> normalized = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Map.Entry<String, ? extends Collection<String>> entry : tableColumns.entrySet()) {
            if (entry == null || StringUtils.isEmpty(entry.getKey()) || entry.getValue() == null) {
                continue;
            }
            TreeSet<String> cols = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            for (String col : entry.getValue()) {
                if (StringUtils.isNotEmpty(col)) {
                    cols.add(col.trim());
                }
            }
            if (!cols.isEmpty()) {
                normalized.put(entry.getKey().trim(), cols);
            }
        }
        List<String> parts = new ArrayList<>();
        for (Map.Entry<String, TreeSet<String>> entry : normalized.entrySet()) {
            parts.add(entry.getKey().toLowerCase(Locale.ROOT) + ":"
                    + entry.getValue().stream()
                    .map(c -> c.toLowerCase(Locale.ROOT))
                    .collect(Collectors.joining(",")));
        }
        return String.join("|", parts);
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
            log.warn("SHA-256 不可用，schema_fingerprint 置空: {}", e.getMessage());
            return "";
        }
    }
}
