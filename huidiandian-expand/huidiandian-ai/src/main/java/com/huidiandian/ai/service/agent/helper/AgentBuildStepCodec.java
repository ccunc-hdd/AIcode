package com.huidiandian.ai.service.agent.helper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.huidiandian.ai.domain.agent.AgentBuildStep;

/**
 * 构建步骤编解码与错误码解析（R2/R4 共用）。
 *
 * @author huidiandian
 */
public final class AgentBuildStepCodec {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private AgentBuildStepCodec() {
    }

    /** 步骤列表序列化为 JSON，落 ai_agent_build.steps_json */
    public static String toJson(List<AgentBuildStep> steps) {
        if (steps == null) {
            return "[]";
        }
        try {
            return MAPPER.writeValueAsString(steps);
        } catch (Exception e) {
            return "[]";
        }
    }

    /** 从 steps_json 反序列化步骤列表；异常或空返回空列表 */
    public static List<AgentBuildStep> fromJson(String json) {
        if (json == null || json.isBlank()) {
            return new ArrayList<>();
        }
        try {
            return MAPPER.readValue(json, new TypeReference<List<AgentBuildStep>>() {
            });
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    /**
     * R2：从构建异常消息解析机器可判别状态码（OCTOP 未返回结构化步骤时的文本兜底）。
     * <ul>
     *   <li>{@code url is required} → {@code MCP_NO_SERVER_URL}</li>
     *   <li>{@code KNOWLEDGE_BASE_LIMIT} → {@code KNOWLEDGE_LIMIT}</li>
     * </ul>
     */
    public static String errorCodeOf(String msg) {
        if (msg == null) {
            return null;
        }
        if (msg.contains("url is required")) {
            return "MCP_NO_SERVER_URL";
        }
        if (msg.contains("KNOWLEDGE_BASE_LIMIT")) {
            return "KNOWLEDGE_LIMIT";
        }
        return null;
    }

    /** R4：内容 SHA-256，用于知识库复用决策（内容一致 → 复用已有库） */
    public static String sha256(String content) {
        if (content == null) {
            return null;
        }
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(content.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }
}
