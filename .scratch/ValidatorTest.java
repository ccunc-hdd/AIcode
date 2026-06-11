
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.*;

public class ValidatorTest {

    private static final Pattern CONST_DECL = Pattern.compile(
            "^\\s*(?:const|let|var)\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*=",
            Pattern.MULTILINE);
    private static final Pattern FUNCTION_DECL = Pattern.compile(
            "^\\s*(?:async\\s+)?function\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*\\(",
            Pattern.MULTILINE);
    private static final Pattern COMPUTED_DECL = Pattern.compile(
            "^\\s*const\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*=\\s*computed\\s*\\(",
            Pattern.MULTILINE);

    private static final List<String> CRITICAL_REFS = Arrays.asList(
            "formMode", "formModeVal", "formId", "formOpen", "formTitle",
            "dialogVisible", "recordId", "queryParams", "advancedParams");

    public static void main(String[] args) throws IOException {
        String path = "c:/projects/base-ry/doc/target.vue";
        String content = new String(Files.readAllBytes(Paths.get(path)));
        String script = extractVueBlock(content, "script");
        String template = extractVueBlock(content, "template");

        Set<String> declared = collectDeclaredBindings(script);
        System.out.println("Declared: " + declared);

        String combined = script + "\n" + (template == null ? "" : template);
        for (String name : CRITICAL_REFS) {
            boolean used = usesIdentifier(combined, name);
            boolean isDeclared = declared.contains(name);
            System.out.println(name + " -> used: " + used + ", declared: " + isDeclared);
        }
    }

    private static boolean usesIdentifier(String text, String name) {
        return Pattern.compile("(?<!\\.)\\b" + Pattern.quote(name) + "\\b(?!\\s*:)").matcher(text).find();
    }

    private static Set<String> collectDeclaredBindings(String script) {
        Set<String> declared = new LinkedHashSet<>();
        Matcher constMatcher = CONST_DECL.matcher(script);
        while (constMatcher.find()) {
            declared.add(constMatcher.group(1));
        }
        Matcher destructureMatcher = Pattern.compile(
                "(?:const|let|var)\\s*\\{([^}]+)\\}\\s*=",
                Pattern.MULTILINE).matcher(script);
        while (destructureMatcher.find()) {
            for (String part : destructureMatcher.group(1).split(",")) {
                String name = part.trim();
                if (name.contains(":")) {
                    name = name.substring(name.indexOf(':') + 1).trim();
                }
                if (!name.isEmpty()) {
                    declared.add(name);
                }
            }
        }
        Matcher fnMatcher = FUNCTION_DECL.matcher(script);
        while (fnMatcher.find()) {
            declared.add(fnMatcher.group(1));
        }
        Matcher computedMatcher = COMPUTED_DECL.matcher(script);
        while (computedMatcher.find()) {
            declared.add(computedMatcher.group(1));
        }
        return declared;
    }

    private static String extractVueBlock(String source, String blockName) {
        Pattern pattern = Pattern.compile("<" + blockName + "[^>]*>([\\s\\S]*?)</" + blockName + ">",
                Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(source);
        return matcher.find() ? matcher.group(1).trim() : "";
    }
}
