package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PromptTemplateLoaderTest {

    @Test
    void load_readsFromClasspath() {
        PromptTemplateLoader loader = new PromptTemplateLoader();

        String content = loader.load("prompts/optimize/system-prompt.txt");
        assertTrue(content != null && !content.isEmpty());
        assertTrue(content.length() > 20);
    }

    @Test
    void load_cachesSamePath() {
        PromptTemplateLoader loader = new PromptTemplateLoader();

        String first = loader.load("prompts/optimize/system-prompt.txt");
        String second = loader.load("prompts/optimize/system-prompt.txt");
        assertEquals(first, second);
    }

    @Test
    void load_emptyPathReturnsEmpty() {
        PromptTemplateLoader loader = new PromptTemplateLoader();
        assertEquals("", loader.load(""));
        assertEquals("", loader.load(null));
    }
}
