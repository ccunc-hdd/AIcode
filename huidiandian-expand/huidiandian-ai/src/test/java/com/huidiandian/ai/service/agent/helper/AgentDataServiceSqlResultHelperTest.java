package com.huidiandian.ai.service.agent.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AgentDataServiceSqlResultHelperTest {

    private final AgentDataServiceSqlResultHelper helper = new AgentDataServiceSqlResultHelper();

    @Test
    void normalizeOutput_stripsAiPropertiesAndMarkdown() {
        String raw = "```sql\nSELECT id FROM t_user\n"
                + "-- <ai_properties>\n"
                + "-- {\"functionType\":\"select\"}\n"
                + "-- </ai_properties>\n```";
        String sql = AgentDataServiceSqlResultHelper.normalizeOutput(raw);
        assertTrue(sql.contains("SELECT id FROM t_user"));
        assertTrue(!sql.contains("ai_properties"));
        assertTrue(!sql.contains("```"));
    }

    @Test
    void extractAiPropertiesJson_parsesCommentWrappedBlock() {
        String raw = "SELECT 1\n-- <ai_properties>\n-- {\"functionType\":\"insert\"}\n-- </ai_properties>";
        String json = AgentDataServiceSqlResultHelper.extractAiPropertiesJson(raw);
        assertEquals("{\"functionType\":\"insert\"}", json);
    }
}
