package com.huidiandian;

import org.junit.jupiter.api.Test;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.io.PrintWriter;
import java.io.File;

public class SyncPromptTest {
    @Test
    public void testSync() throws Exception {
        Class.forName("com.mysql.cj.jdbc.Driver");
        String url = "jdbc:mysql://localhost:3306/db_5ahq0a?useUnicode=true&characterEncoding=utf8&zeroDateTimeBehavior=convertToNull&useSSL=false&serverTimezone=GMT%2B8&allowPublicKeyRetrieval=true";
        try (Connection conn = DriverManager.getConnection(url, "root", "root");
             Statement stmt = conn.createStatement()) {
            
            syncPrompt(stmt, "320000000000000020", "/Volumes/MacData/projects/base-ry/doc/agent/write/prompt_write_w1_plan.text");
            syncPrompt(stmt, "320000000000000021", "/Volumes/MacData/projects/base-ry/doc/agent/write/prompt_write_w2_sql.text");
            syncPrompt(stmt, "320000000000000022", "/Volumes/MacData/projects/base-ry/doc/agent/write/prompt_write_w3_vue.text");
        }
    }

    private void syncPrompt(Statement stmt, String id, String filePath) throws Exception {
        try (ResultSet rs = stmt.executeQuery("SELECT content FROM ai_prompt WHERE id = '" + id + "'")) {
            if (rs.next()) {
                String content = rs.getString("content");
                if (content != null) {
                    // 判断是否有 ```text 围栏包裹，如果是，剥离首尾围栏
                    if (content.startsWith("```text\n")) {
                        content = content.substring("```text\n".length());
                    } else if (content.startsWith("```text\r\n")) {
                        content = content.substring("```text\r\n".length());
                    } else if (content.startsWith("```\n")) {
                        content = content.substring("```\n".length());
                    } else if (content.startsWith("```\r\n")) {
                        content = content.substring("```\r\n".length());
                    }
                    
                    if (content.endsWith("\n```")) {
                        content = content.substring(0, content.length() - "\n```".length());
                    } else if (content.endsWith("\r\n```")) {
                        content = content.substring(0, content.length() - "\r\n```".length());
                    } else if (content.endsWith("```")) {
                        content = content.substring(0, content.length() - 3);
                    }
                    
                    File file = new File(filePath);
                    try (PrintWriter out = new PrintWriter(file, "UTF-8")) {
                        out.print(content);
                    }
                    System.out.println("Successfully synchronized prompt " + id + " to " + filePath + " (Length: " + content.length() + ")");
                }
            } else {
                System.out.println("WARN: Prompt with ID " + id + " not found!");
            }
        }
    }
}
