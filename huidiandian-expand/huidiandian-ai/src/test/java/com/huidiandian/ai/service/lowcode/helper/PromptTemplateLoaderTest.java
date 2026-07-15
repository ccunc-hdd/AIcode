package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PromptTemplateLoaderTest {

    @TempDir
    Path tempDir;

    @Test
    void load_prefersExternalFileOverClasspath() throws Exception {
        Path optimizeDir = tempDir.resolve("optimize");
        Files.createDirectories(optimizeDir);
        Files.writeString(optimizeDir.resolve("system-prompt.txt"), "EXTERNAL_SYSTEM_PROMPT");

        PromptTemplateLoader loader = newLoader(tempDir.toString(), true);

        String content = loader.load("prompts/optimize/system-prompt.txt");
        assertEquals("EXTERNAL_SYSTEM_PROMPT", content);
    }

    @Test
    void load_hotReloadPicksUpFileChangeImmediately() throws Exception {
        Path optimizeDir = tempDir.resolve("optimize");
        Files.createDirectories(optimizeDir);
        Path promptFile = optimizeDir.resolve("user-prompt.txt");
        Files.writeString(promptFile, "V1");

        PromptTemplateLoader loader = newLoader(tempDir.toString(), true);

        assertEquals("V1", loader.load("prompts/optimize/user-prompt.txt"));

        Files.writeString(promptFile, "V2");
        assertEquals("V2", loader.load("prompts/optimize/user-prompt.txt"));
    }

    @Test
    void load_fallsBackToClasspathWhenExternalMissing() throws Exception {
        PromptTemplateLoader loader = newLoader(tempDir.resolve("missing").toString(), false);

        String content = loader.load("prompts/optimize/system-prompt.txt");
        assertTrue(content != null && !content.isEmpty());
        assertTrue(content.length() > 20);
    }

    private static PromptTemplateLoader newLoader(String externalDir, boolean hotReload) throws Exception {
        PromptTemplateLoader loader = new PromptTemplateLoader();
        setField(loader, "externalDir", externalDir);
        setField(loader, "hotReload", hotReload);
        return loader;
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = PromptTemplateLoader.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
