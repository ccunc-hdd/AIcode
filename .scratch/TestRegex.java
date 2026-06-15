package com.huidiandian.ai.service.lowcode.helper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TestRegex {
    public static void main(String[] args) throws IOException {
        String vueCode = new String(Files.readAllBytes(Paths.get("c:/projects/base-ry/doc/target.vue")), "UTF-8");
        String template = extractVueBlock(vueCode, "template");
        String script = extractVueBlock(vueCode, "script");
        
        System.out.println("Template length: " + template.length());
        System.out.println("Script length: " + script.length());
        
        Set<String> scriptDeclared = collectScriptBindings(script);
        System.out.println("Script declared bindings: " + scriptDeclared);
        
        Set<String> platformGlobals = new LinkedHashSet<>();
        platformGlobals.add("proxy");
        platformGlobals.add("route");
        platformGlobals.add("router");
        platformGlobals.add("getRoutePath");
        platformGlobals.add("getDictLabel");
        platformGlobals.add("getLabel");
        platformGlobals.add("getUploadAction");
        platformGlobals.add("isReadOnly");
        platformGlobals.add("queryParams");
        platformGlobals.add("activeTab");

        Set<String> templateRefs = new LinkedHashSet<>();
        Matcher vmodelMatcher = Pattern.compile("v-model=\"([a-zA-Z_][a-zA-Z0-9_]*)").matcher(template);
        while (vmodelMatcher.find()) {
            templateRefs.add(vmodelMatcher.group(1));
        }
        Matcher atMatcher = Pattern.compile("@[a-zA-Z-]+=\"([a-zA-Z_][a-zA-Z0-9_]*)(?:\\(|\")").matcher(template);
        while (atMatcher.find()) {
            templateRefs.add(atMatcher.group(1));
        }
        
        System.out.println("Template refs: " + templateRefs);

        List<String> missing = new ArrayList<>();
        for (String ref : templateRefs) {
            if (ref.length() <= 1) {
                continue;
            }
            if (platformGlobals.contains(ref)) {
                continue;
            }
            if (!scriptDeclared.contains(ref)) {
                missing.add(ref);
            }
        }
        
        System.out.println("Missing references: " + missing);
    }
    
    private static Set<String> collectScriptBindings(String script) {
        Set<String> scriptDeclared = new LinkedHashSet<>();
        Matcher constMatcher = Pattern.compile("^\\s*(?:const|let|var)\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*=",
                Pattern.MULTILINE).matcher(script);
        while (constMatcher.find()) {
            scriptDeclared.add(constMatcher.group(1));
        }
        Matcher fnMatcher = Pattern.compile("^\\s*(?:async\\s+)?function\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*\\(",
                Pattern.MULTILINE).matcher(script);
        while (fnMatcher.find()) {
            scriptDeclared.add(fnMatcher.group(1));
        }
        return scriptDeclared;
    }
    
    private static String extractVueBlock(String source, String blockName) {
        if (source == null || source.isEmpty()) {
            return "";
        }
        if ("template".equalsIgnoreCase(blockName)) {
            int start = source.toLowerCase().indexOf("<template");
            int end = source.toLowerCase().lastIndexOf("</template>");
            if (start >= 0 && end > start) {
                int startTagClose = source.indexOf('>', start);
                if (startTagClose >= 0 && startTagClose < end) {
                    return source.substring(startTagClose + 1, end).trim();
                }
            }
            return "";
        }
        Pattern pattern = Pattern.compile("<" + blockName + "[^>]*>([\\s\\S]*?)</" + blockName + ">",
                Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(source);
        return matcher.find() ? matcher.group(1).trim() : "";
    }
}
