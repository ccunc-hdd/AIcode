package com.huidiandian.lowcode.utils;

import java.util.List;
import java.util.Map;

public class SchemaGen {

    public static void main(String[] args) {
        System.out.println("public static final Map<String, Object> ADD_FORM_SCHEMA_MAP = "
                + toJavaMap(AmisSchemaTemplates.ADD_FORM_SCHEMA_MAP, 2) + ";");
        System.out.println("public static final Map<String, Object> EDIT_FORM_SCHEMA_MAP = "
                + toJavaMap(AmisSchemaTemplates.EDIT_FORM_SCHEMA_MAP, 2) + ";");
        System.out.println("public static final Map<String, Object> VIEW_FORM_SCHEMA_MAP = "
                + toJavaMap(AmisSchemaTemplates.VIEW_FORM_SCHEMA_MAP, 2) + ";");
        System.out.println("public static final Map<String, Object> LIST_PAGE_SCHEMA_MAP = "
                + toJavaMap(AmisSchemaTemplates.LIST_PAGE_SCHEMA_MAP, 2) + ";");
    }

    private static String toJavaMap(Object obj, int indentLevel) {
        String ind = " ".repeat(indentLevel * 4);
        String nextInd = " ".repeat((indentLevel + 1) * 4);
        if (obj == null) {
            return "null";
        }
        if (obj instanceof Map) {
            Map<?, ?> map = (Map<?, ?>) obj;
            if (map.isEmpty()) {
                return "java.util.Map.of()";
            } else if (map.size() <= 10) {
                StringBuilder sb = new StringBuilder("java.util.Map.of(\n");
                int count = 0;
                for (Map.Entry<?, ?> entry : map.entrySet()) {
                    sb.append(nextInd).append("\"").append(entry.getKey()).append("\", ")
                            .append(toJavaMap(entry.getValue(), indentLevel + 1));
                    if (++count < map.size()) {
                        sb.append(",\n");
                    }
                }
                sb.append("\n").append(ind).append(")");
                return sb.toString();
            } else {
                StringBuilder sb = new StringBuilder("java.util.Map.ofEntries(\n");
                int count = 0;
                for (Map.Entry<?, ?> entry : map.entrySet()) {
                    sb.append(nextInd).append("java.util.Map.entry(\"").append(entry.getKey()).append("\", ")
                            .append(toJavaMap(entry.getValue(), indentLevel + 1)).append(")");
                    if (++count < map.size()) {
                        sb.append(",\n");
                    }
                }
                sb.append("\n").append(ind).append(")");
                return sb.toString();
            }
        } else if (obj instanceof List) {
            List<?> list = (List<?>) obj;
            if (list.isEmpty()) {
                return "java.util.List.of()";
            }
            StringBuilder sb = new StringBuilder("java.util.List.of(\n");
            for (int i = 0; i < list.size(); i++) {
                sb.append(nextInd).append(toJavaMap(list.get(i), indentLevel + 1));
                if (i < list.size() - 1) {
                    sb.append(",\n");
                }
            }
            sb.append("\n").append(ind).append(")");
            return sb.toString();
        } else if (obj instanceof String) {
            String str = (String) obj;
            str = str.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
            return "\"" + str + "\"";
        } else if (obj instanceof Boolean) {
            return obj.toString();
        } else if (obj instanceof Integer || obj instanceof Long || obj instanceof Double || obj instanceof Float
                || obj instanceof Short || obj instanceof Byte) {
            // For safety, let's treat numbers properly, but Jackson might have parsed them
            // as int/double
            if (obj instanceof Long)
                return obj + "L";
            if (obj instanceof Double)
                return obj + "d";
            if (obj instanceof Float)
                return obj + "f";
            return obj.toString();
        } else {
            return "\"" + obj.toString() + "\""; // fallback to string
        }
    }
}
