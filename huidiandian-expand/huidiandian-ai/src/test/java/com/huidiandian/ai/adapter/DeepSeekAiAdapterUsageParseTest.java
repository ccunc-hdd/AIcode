package com.huidiandian.ai.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.huidiandian.common.exception.ServiceException;

/**
 * DeepSeekAiAdapter：usage 与 content 解析。
 */
class DeepSeekAiAdapterUsageParseTest {

    private DeepSeekAiAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new DeepSeekAiAdapter();
    }

    @Test
    void parseGenerationResult_readsUsageAndRequestId() {
        String body = """
                {
                  "id": "req-abc-123",
                  "model": "deepseek-v4-pro",
                  "choices": [{
                    "message": { "content": "hello world" }
                  }],
                  "usage": {
                    "prompt_tokens": 120,
                    "completion_tokens": 45,
                    "total_tokens": 165
                  }
                }
                """;

        AiGenerationResult result = adapter.parseGenerationResult(body, "fallback-model", 321L);

        assertEquals("hello world", result.getContent());
        assertEquals("deepseek-v4-pro", result.getModel());
        assertEquals("req-abc-123", result.getRequestId());
        assertEquals(120, result.getInputTokens());
        assertEquals(45, result.getOutputTokens());
        assertEquals(165, result.getTotalTokens());
        assertEquals(321L, result.getElapsedMs());
    }

    @Test
    void parseGenerationResult_fallsBackToReasoningContent() {
        String body = """
                {
                  "id": "req-reason",
                  "model": "deepseek-v4-pro",
                  "choices": [{
                    "message": {
                      "content": "",
                      "reasoning_content": "reasoned answer"
                    }
                  }]
                }
                """;

        AiGenerationResult result = adapter.parseGenerationResult(body, "deepseek-v4-pro", 50L);

        assertEquals("reasoned answer", result.getContent());
        assertEquals("req-reason", result.getRequestId());
    }

    @Test
    void parseGenerationResult_emptyChoicesThrows() {
        assertThrows(ServiceException.class,
                () -> adapter.parseGenerationResult("{\"choices\":[]}", "m", 1L));
    }
}
