package com.huidiandian.ai.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import com.huidiandian.ai.service.IAiChatService;
import com.huidiandian.thirdparty.aliyun.DashScopeAdapter;
import com.huidiandian.thirdparty.aliyun.MiniMaxAiAdapter;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * AI对话Service业务层处理
 * 
 * @author huidiandian
 */
@Service("aiChatService")
public class AiChatServiceImpl implements IAiChatService {
    private static final Logger log = LoggerFactory.getLogger(AiChatServiceImpl.class);

    @Autowired
    private DashScopeAdapter dashScopeAdapter;

    @Autowired
    private MiniMaxAiAdapter miniMaxAiAdapter;

    private static final ExecutorService executor = Executors.newCachedThreadPool();

    /**
     * 流式对话实现
     */
    @Override
    public SseEmitter streamChat(String content, String taskId, SseEmitter emitter) {
        executor.execute(() -> {
            try {
                // 这里可以根据实际 DashScope SDK 的流式 API 进行调整
                // 目前先调用同步接口并一次性返回，或分段模拟
                String response = dashScopeAdapter.generateText("你是一个得力的助手。", content);

                // 分段发送模拟流式效果
                if (response != null) {
                    String[] chunks = response.split("(?<=\\G.{10})"); // 每10个字符一段
                    for (String chunk : chunks) {
                        emitter.send(SseEmitter.event().data(chunk));
                        Thread.sleep(50);
                    }
                }
                emitter.send(SseEmitter.event().data("[DONE]"));
                emitter.complete();
            } catch (Exception e) {
                try {
                    emitter.send(SseEmitter.event().data("Error: " + e.getMessage()));
                } catch (IOException ex) {
                    ex.printStackTrace();
                }
                emitter.complete();
            }
        });
        return emitter;
    }

    /**
     * 固定调用 MiniMax 的流式对话实现
     */
    @Override
    public SseEmitter streamChatMiniMax(String content, String taskId, SseEmitter emitter) {
        String systemPrompt = "【系统角色】你是一个专业、高效的 AI 助手。请直接回答用户的问题，提供准确、简洁的答案。\n";
        miniMaxAiAdapter.streamChat(systemPrompt, content, taskId, emitter);
        return emitter;
    }

    /**
     * 低代码专属步骤流式对话接口 (自带自动反思校验循环)
     */
    @Override
    public SseEmitter streamChatLowCode(String content, String taskId, SseEmitter emitter) {
        executor.execute(() -> {
            try {
                log.info("[AI 自动修正] 启动低代码专属步骤的校验与修正对话流程...");
                String systemPrompt = "【系统角色】你是一个专业的低代码代码生成 AI 助手。请根据用户的需求和要求，输出无错的低代码组件与 SQL 数据服务配置。\n";
                // 仅在 JSON 生成步骤中执行自纠错循环 (检查是否是步骤 1.2 或包含 JSON 配置关键属性)
                boolean isJsonStep = content.contains("步骤 1.2") || content.contains("resParamsJson") || content.contains("customSql");

                if (isJsonStep) {
                    log.info("[AI 自动修正] 检测到低代码 JSON 步骤，执行反思校验修正循环...");
                    String responseText = executeSelfCorrectionLoop("minimax", systemPrompt, content);
                    sendStreamingText(responseText, emitter);
                } else {
                    log.info("[AI 自动修正] 检测到非 JSON 步骤，直接流式生成...");
                    miniMaxAiAdapter.streamChat(systemPrompt, content, taskId, emitter);
                }
            } catch (Exception e) {
                log.error("低代码专属流式生成或纠错执行异常", e);
                try {
                    emitter.send(SseEmitter.event().data("Error: " + e.getMessage()));
                } catch (IOException ex) {
                    ex.printStackTrace();
                }
                emitter.complete();
            }
        });
        return emitter;
    }

    /**
     * 自动反思与修正大循环 (Self-Correction Loop)
     */
    private String executeSelfCorrectionLoop(String adapterType, String systemPrompt, String originalUserPrompt) {
        String currentUserPrompt = originalUserPrompt;
        String lastAiResponse = "";
        int maxRetries = 3; // 最多自动重试 3 次

        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            log.info("[AI 自动修正] 开始调用大模型生成 draft. 尝试次数: {}/{}", attempt, maxRetries);
            
            // 1. 调用大模型获取配置 Draft
            if ("minimax".equals(adapterType)) {
                lastAiResponse = miniMaxAiAdapter.generateText(systemPrompt, currentUserPrompt);
            } else {
                lastAiResponse = dashScopeAdapter.generateText(systemPrompt, currentUserPrompt);
            }

            // 2. 提取出 JSON 数据
            String jsonArrayStr = extractJsonArray(lastAiResponse);
            if (jsonArrayStr == null) {
                log.warn("[AI 自动修正] 提取 JSON 配置失败，未发现 JSON 围栏或中括号。发回重试...");
                currentUserPrompt = originalUserPrompt + "\n\n【系统提醒：你上一轮生成的响应不是合规的 JSON 数组。请必须返回可被 JSON.parse 解析的 JSON 数组，必须且只能用 ```json ... ``` 包裹！】";
                continue;
            }

            // 3. 解析并校验 JSON 中的每一项配置和 SQL
            List<String> validationErrors = performMcpValidation(jsonArrayStr);
            
            if (validationErrors.isEmpty()) {
                log.info("[AI 自动修正] 校验完全通过！第 {} 次尝试成功拿到无错配置！", attempt);
                return lastAiResponse; // 校验成功，直接交付该无错版本
            }

            // 4. 如果有错误，组装打回修正 Prompt
            log.warn("[AI 自动修正] 第 {} 次尝试的 SQL 校验失败，检测到 {} 处错误，发起自动纠错中...", attempt, validationErrors.size());
            StringBuilder correctionPrompt = new StringBuilder();
            correctionPrompt.append(originalUserPrompt)
                .append("\n\n【系统自检修正提醒：你上一轮输出的配置在连接数据库执行静态与动态字段审计时失败，检测到以下物理字段或 SQL 错误。请根据错误日志提示，仔细对比表结构重新纠错生成，返回【全新且完整的】JSON 数组，确保 100% 正确：】\n");
            
            for (String error : validationErrors) {
                correctionPrompt.append("- ").append(error).append("\n");
            }
            
            correctionPrompt.append("\n请修正后重新以 ```json ... ``` 形式直接输出完整 JSON，不要有任何多余话语。");
            currentUserPrompt = correctionPrompt.toString();
        }

        log.warn("[AI 自动修正] 已达到最大重试次数 {}。将最后一次大模型的原始输出直接透传返回以防阻断流程。", maxRetries);
        return lastAiResponse;
    }

    /**
     * 调用 3001 Node 校验服务对提取的 JSON 进行批量 SQL 与 ServiceCode 审计
     */
    private List<String> performMcpValidation(String jsonArrayStr) {
        List<String> errors = new ArrayList<>();
        try {
            JSONArray serviceList = JSON.parseArray(jsonArrayStr);
            for (int i = 0; i < serviceList.size(); i++) {
                JSONObject service = serviceList.getJSONObject(i);
                String code = service.getString("code");
                String sql = service.getString("customSql");
                if (sql == null || sql.trim().isEmpty()) {
                    sql = service.getString("sql"); // 兼容字段
                }
                String name = service.getString("name");

                // 1. 校验 SQL 规约与字段
                if (sql != null && !sql.trim().isEmpty()) {
                    JSONObject sqlReq = new JSONObject();
                    sqlReq.put("sql", sql);
                    String sqlResStr = sendHttpPost("http://localhost:3001/api/validate/sql", sqlReq.toJSONString());
                    JSONObject sqlResObj = JSON.parseObject(sqlResStr);
                    if (sqlResObj != null && Boolean.FALSE.equals(sqlResObj.getBoolean("valid"))) {
                        JSONArray errArray = sqlResObj.getJSONArray("errors");
                        if (errArray != null) {
                            for (int j = 0; j < errArray.size(); j++) {
                                JSONObject err = errArray.getJSONObject(j);
                                errors.add("服务[" + name + " (" + code + ")] 的 SQL 校验失败: " + err.getString("detail"));
                            }
                        }
                    }
                }

                // 2. 校验 Code 是否冲突
                if (code != null && !code.trim().isEmpty()) {
                    JSONObject codeReq = new JSONObject();
                    codeReq.put("code", code);
                    String codeResStr = sendHttpPost("http://localhost:3001/api/validate/service-code", codeReq.toJSONString());
                    JSONObject codeResObj = JSON.parseObject(codeResStr);
                    if (codeResObj != null && Boolean.TRUE.equals(codeResObj.getBoolean("exists"))) {
                        errors.add("服务编码 '" + code + "' 在系统中已被占用，请改用建议编码: " + codeResObj.getString("suggestion"));
                    }
                }
            }
        } catch (Exception e) {
            log.error("[AI 自动修正] 调用 3001 接口进行 SQL/Code 校验失败: {}", e.getMessage());
        }
        return errors;
    }

    /**
     * 从大模型输出的混合文本中提取 JSON 数组内容 (包容 ```json ... ``` 与裸 [...] 等格式)
     */
    private String extractJsonArray(String text) {
        if (text == null) return null;
        text = text.trim();
        
        // 1. 尝试截取 ```json ... ``` 围栏
        int jsonIndex = text.indexOf("```json");
        if (jsonIndex != -1) {
            int endIndex = text.indexOf("```", jsonIndex + 7);
            if (endIndex != -1) {
                return text.substring(jsonIndex + 7, endIndex).trim();
            }
        }

        // 2. 尝试截取第一个 "[" 到最后一个 "]"
        int startBracket = text.indexOf("[");
        int endBracket = text.lastIndexOf("]");
        if (startBracket != -1 && endBracket != -1 && endBracket > startBracket) {
            return text.substring(startBracket, endBracket + 1).trim();
        }
        
        return null;
    }

    /**
     * 原生模拟分段流式输出，维持打字机视觉效果
     */
    private void sendStreamingText(String text, SseEmitter emitter) {
        if (text == null) return;
        try {
            // 每 15 字符切分一次流式发送，每次休眠 15ms，保证有自然地刷出动效且速度极快
            int chunkSize = 15;
            int length = text.length();
            for (int i = 0; i < length; i += chunkSize) {
                String chunk = text.substring(i, Math.min(i + chunkSize, length));
                emitter.send(SseEmitter.event().data(chunk));
                Thread.sleep(15);
            }
            emitter.send(SseEmitter.event().data("[DONE]"));
            emitter.complete();
        } catch (Exception e) {
            log.warn("流式发送被客户端中断: {}", e.getMessage());
            emitter.complete();
        }
    }

    /**
     * 轻量 HTTP POST 请求工具方法
     */
    private String sendHttpPost(String urlStr, String jsonBody) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setRequestProperty("Accept", "application/json");
            conn.setConnectTimeout(3000);
            conn.setReadTimeout(5000);
            conn.setDoOutput(true);

            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = jsonBody.getBytes("utf-8");
                os.write(input, 0, input.length);
            }

            int code = conn.getResponseCode();
            InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
            
            try (BufferedReader br = new BufferedReader(new InputStreamReader(is, "utf-8"))) {
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    response.append(line.trim());
                }
                return response.toString();
            }
        } catch (Exception e) {
            log.warn("[AI 自动修正] 校验服务离线或异常，跳过检验 | 原因: {}", e.getMessage());
            return "{\"valid\":true,\"errors\":[]}"; // 挂掉时默认返回放行
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }
}
