package com.huidiandian.ai.service.lowcode.helper;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.huidiandian.common.utils.StringUtils;

/**
 * 解包/页面优化后处理：工作台上方信息栏禁止用 {@code getLcData('api_native_header_*')} 拉主表，
 * 改为标准单表查询 {@code request({ url: '/lowCode/data/{table}/{id}' })}。
 * <p>
 * W3 常为 nativeBlocks.header 臆造 {@code api_native_header_*}；该服务常未落库或 SQL 不符，
 * 导致信息栏全空。主表单条记录应走平台 CRUD。
 */
public final class PageOptimizeNativeHeaderCorrector {

    private static final Pattern NATIVE_HEADER_CALL = Pattern.compile(
            "getLcData\\(\\s*['\"]api_native_header[_a-zA-Z0-9]*['\"]\\s*,\\s*\\{([^}]*)\\}\\s*\\)",
            Pattern.DOTALL);

    /** 解包后主表：relate-form-list / form / list 的 tableName 字面量（含 create*Runtime opts） */
    private static final Pattern TABLE_LITERAL = Pattern.compile(
            "prop_tableName\\s*=\\s*(?:computed\\(\\(\\)\\s*=>\\s*"
                    + "__unpackNormalizeProp\\(\\s*[\"']tableName[\"']\\s*,\\s*)?"
                    + "(?:ref\\()?\\s*['\"]([a-zA-Z_][\\w]*)['\"]");

    private static final Pattern RUNTIME_TABLE_LITERAL = Pattern.compile(
            "createLc(?:List|Form)Runtime\\s*\\(\\s*\\{[\\s\\S]{0,800}?\\btableName\\s*:\\s*['\"]([a-zA-Z_][\\w]*)['\"]");

    private static final Pattern GET_LC_DATA_IMPORT = Pattern.compile(
            "import\\s*\\{\\s*getLcData\\s*\\}\\s*from\\s*['\"]@/api/lc/dataService['\"]\\s*;?\\s*\\r?\\n?");

    private PageOptimizeNativeHeaderCorrector() {
    }

    public static String correct(String vueSource) {
        if (StringUtils.isEmpty(vueSource) || !vueSource.contains("api_native_header")) {
            return vueSource;
        }
        if (!vueSource.contains("getLcData")) {
            return vueSource;
        }
        String tableName = resolveMainTable(vueSource);
        if (StringUtils.isEmpty(tableName)) {
            return vueSource;
        }

        Matcher matcher = NATIVE_HEADER_CALL.matcher(vueSource);
        StringBuffer buffer = new StringBuffer();
        boolean changed = false;
        while (matcher.find()) {
            String idExpr = resolveIdExpr(matcher.group(1));
            if (StringUtils.isEmpty(idExpr)) {
                matcher.appendReplacement(buffer, Matcher.quoteReplacement(matcher.group(0)));
                continue;
            }
            String replacement = "request({\n"
                    + "        url: '/lowCode/data/" + tableName + "/' + " + idExpr + ",\n"
                    + "        method: 'get'\n"
                    + "      })";
            matcher.appendReplacement(buffer, Matcher.quoteReplacement(replacement));
            changed = true;
        }
        if (!changed) {
            return vueSource;
        }
        matcher.appendTail(buffer);
        String result = buffer.toString();
        result = ensureRequestImport(result);
        result = dropUnusedGetLcDataImport(result);
        return result;
    }

    static String resolveMainTable(String vueSource) {
        Matcher m = TABLE_LITERAL.matcher(vueSource);
        while (m.find()) {
            String table = m.group(1);
            // 跳过关联子表 activeField.relate 动态绑定（无字面量表名）
            if (StringUtils.isNotEmpty(table) && table.startsWith("lc_")) {
                return table;
            }
        }
        Matcher runtime = RUNTIME_TABLE_LITERAL.matcher(vueSource);
        while (runtime.find()) {
            String table = runtime.group(1);
            if (StringUtils.isNotEmpty(table) && table.startsWith("lc_")) {
                return table;
            }
        }
        return "";
    }

    static String resolveIdExpr(String paramsBody) {
        if (StringUtils.isEmpty(paramsBody)) {
            return "";
        }
        Matcher activeId = Pattern.compile("activeId\\s*:\\s*([^,\\n}]+)")
                .matcher(paramsBody);
        if (activeId.find()) {
            return activeId.group(1).trim();
        }
        Matcher id = Pattern.compile("(?<!\\w)id\\s*:\\s*([^,\\n}]+)")
                .matcher(paramsBody);
        if (id.find()) {
            return id.group(1).trim();
        }
        return "";
    }

    private static String ensureRequestImport(String vueSource) {
        if (vueSource.contains("@/utils/request")) {
            return vueSource;
        }
        Matcher script = Pattern.compile("(<script[^>]*>\\s*)").matcher(vueSource);
        if (script.find()) {
            return script.replaceFirst(Matcher.quoteReplacement(
                    script.group(1) + "import request from '@/utils/request'\n"));
        }
        return "import request from '@/utils/request'\n" + vueSource;
    }

    private static String dropUnusedGetLcDataImport(String vueSource) {
        if (vueSource.contains("getLcData(") || vueSource.contains("getLcData (")) {
            return vueSource;
        }
        return GET_LC_DATA_IMPORT.matcher(vueSource).replaceFirst("");
    }
}
