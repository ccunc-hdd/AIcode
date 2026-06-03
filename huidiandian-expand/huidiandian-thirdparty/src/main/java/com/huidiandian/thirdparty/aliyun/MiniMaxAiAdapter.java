package com.huidiandian.thirdparty.aliyun;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.thirdparty.config.MiniMaxAiConfig;
import okhttp3.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import jakarta.annotation.PostConstruct;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

@Component
public class MiniMaxAiAdapter {

    private static final Logger log = LoggerFactory.getLogger(MiniMaxAiAdapter.class);

    private static final String CHAT_COMPLETION_PATH = "/v1/text/chatcompletion_v2";
    private static final MediaType JSON_MEDIA = MediaType.get("application/json; charset=utf-8");

    private static final String DEFAULT_MODEL = "MiniMax-M2.5-highspeed";
    private static final int DEFAULT_MAX_TOKENS = 4096;

    private final ExecutorService executor = Executors.newCachedThreadPool();

    @Autowired
    private MiniMaxAiConfig config;

    private OkHttpClient client;

    @PostConstruct
    public void init() {
        String apiKey = config.getApiKey();
        if (apiKey == null || apiKey.trim().isEmpty()) {
            log.error("MiniMax API Key 未配置！请检查 ai.minimax.apiKey 配置项");
            return;
        }
        this.client = new OkHttpClient.Builder()
                .protocols(Collections.singletonList(Protocol.HTTP_1_1))
                .connectTimeout(60, TimeUnit.SECONDS)
                .readTimeout(1800, TimeUnit.SECONDS)
                .writeTimeout(300, TimeUnit.SECONDS)
                .callTimeout(3600, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .connectionPool(new ConnectionPool(5, 30, TimeUnit.MINUTES))
                .addInterceptor(chain -> {
                    Request request = chain.request().newBuilder()
                            .addHeader("Authorization", "Bearer " + config.getApiKey())
                            .addHeader("Connection", "keep-alive")
                            .addHeader("Accept-Encoding", "identity")
                            .addHeader("Accept", "text/event-stream")
                            .build();
                    return chain.proceed(request);
                })
                .build();
        log.info("MiniMaxAiAdapter 初始化完成，API地址：{}", config.getBaseUrl());
    }

    /**
     * 同步文本生成 (用于低代码自动修正场景)
     */
    public String generateText(String systemPrompt, String userPrompt) {
        try {
            String url = config.getBaseUrl() + CHAT_COMPLETION_PATH;
            Map<String, Object> reqMap = buildRequestParams(systemPrompt, userPrompt);
            reqMap.put("stream", false); // 设为同步
            String reqJson = JSON.toJSONString(reqMap);

            RequestBody body = RequestBody.create(JSON_MEDIA, reqJson);
            Request okRequest = new Request.Builder()
                    .url(url)
                    .post(body)
                    .addHeader("Content-Type", "application/json")
                    .build();

            try (okhttp3.Response okResponse = client.newCall(okRequest).execute()) {
                if (!okResponse.isSuccessful()) {
                    String errorContent = okResponse.body() != null ? okResponse.body().string() : "无错误内容";
                    throw new RuntimeException("MiniMax 同步请求失败：" + errorContent);
                }
                String resStr = okResponse.body().string();
                JSONObject jsonObject = JSON.parseObject(resStr);
                
                // 解析返回内容choices[0].message.content
                if (jsonObject.containsKey("choices")) {
                    JSONArray choicesArray = jsonObject.getJSONArray("choices");
                    if (choicesArray != null && !choicesArray.isEmpty()) {
                        JSONObject firstChoice = choicesArray.getJSONObject(0);
                        if (firstChoice != null && firstChoice.containsKey("message")) {
                            JSONObject msgObj = firstChoice.getJSONObject("message");
                            if (msgObj != null && msgObj.containsKey("content")) {
                                return msgObj.getString("content");
                            }
                        }
                    }
                }
                
                if (jsonObject.containsKey("reply")) {
                    return jsonObject.getString("reply");
                }
                return resStr;
            }
        } catch (Exception e) {
            log.error("MiniMax 同步生成异常", e);
            throw new RuntimeException("MiniMax 同步对话失败: " + e.getMessage());
        }
    }

    public void streamChat(String systemPrompt, String userPrompt, String taskId, SseEmitter emitter) {
        executor.execute(() -> {
            try {
                String url = config.getBaseUrl() + CHAT_COMPLETION_PATH;
                Map<String, Object> reqMap = buildRequestParams(systemPrompt, userPrompt);
                String reqJson = JSON.toJSONString(reqMap);

                log.info("发起 MiniMax 流式请求 | 模型：{} | 请求体大小：{}KB",
                        reqMap.get("model"), reqJson.getBytes(StandardCharsets.UTF_8).length / 1024);

                RequestBody body = RequestBody.create(JSON_MEDIA, reqJson);
                Request okRequest = new Request.Builder()
                        .url(url)
                        .post(body)
                        .addHeader("Content-Type", "application/json")
                        .addHeader("Accept", "text/event-stream")
                        .build();

                try (okhttp3.Response okResponse = client.newCall(okRequest).execute()) {
                    if (!okResponse.isSuccessful()) {
                        String errorContent = okResponse.body() != null ? okResponse.body().string() : "无错误内容";
                        String errorMsg = String.format("MiniMax 流式请求失败：HTTP %d，错误信息：%s",
                                okResponse.code(), errorContent);
                        log.error(errorMsg);
                        emitter.send(SseEmitter.event().data("Error: " + errorMsg));
                        emitter.complete();
                        return;
                    }
                    if (okResponse.body() == null) {
                        emitter.send(SseEmitter.event().data("Error: 响应体为空"));
                        emitter.complete();
                        return;
                    }
                    try (BufferedReader reader = new BufferedReader(
                            new InputStreamReader(okResponse.body().byteStream(), StandardCharsets.UTF_8))) {
                        String line;
                        int segmentCount = 0;
                        StringBuilder fullContent = new StringBuilder();
                        while ((line = reader.readLine()) != null) {
                            line = line.trim();
                            if (line.isEmpty()) { continue; }
                            if (line.startsWith("id:") || line.startsWith("event:") || line.startsWith(":")) { continue; }
                            if (!line.startsWith("data:")) { continue; }
                            String jsonSegment = line.substring(5).trim();
                            if ("[DONE]".equals(jsonSegment)) { break; }
                            String deltaContent = parseStreamSegment(jsonSegment);
                            if (deltaContent != null && !deltaContent.isEmpty()) {
                                fullContent.append(deltaContent);
                                segmentCount++;
                                try {
                                    emitter.send(SseEmitter.event().data(deltaContent));
                                } catch (IOException e) {
                                    log.warn("客户端已断开连接，停止流式发送");
                                    return;
                                }
                            }
                        }
                        log.info("MiniMax 流式响应完成 | 有效分段：{} | 总字符数：{}", segmentCount, fullContent.length());
                        emitter.send(SseEmitter.event().data("[DONE]"));
                        emitter.complete();
                    }
                }
            } catch (Exception e) {
                log.error("MiniMax 流式处理异常", e);
                try {
                    emitter.send(SseEmitter.event().data("Error: " + e.getMessage()));
                } catch (IOException ex) {
                    log.error("发送错误信息失败", ex);
                }
                emitter.complete();
            }
        });
    }

    private Map<String, Object> buildRequestParams(String systemPrompt, String userPrompt) {
        Map<String, Object> reqMap = new HashMap<>(16);
        reqMap.put("model", DEFAULT_MODEL);
        List<Map<String, String>> messages = new ArrayList<>();
        if (systemPrompt != null && !systemPrompt.isEmpty()) {
            Map<String, String> systemMsg = new HashMap<>();
            systemMsg.put("role", "system");
            systemMsg.put("content", systemPrompt);
            messages.add(systemMsg);
        }
        Map<String, String> userMsg = new HashMap<>();
        userMsg.put("role", "user");
        userMsg.put("content", userPrompt);
        messages.add(userMsg);
        reqMap.put("messages", messages);
        reqMap.put("stream", true);
        reqMap.put("temperature", 0.5);
        reqMap.put("max_tokens", DEFAULT_MAX_TOKENS);
        reqMap.put("max_completion_tokens", DEFAULT_MAX_TOKENS);
        reqMap.put("web_search", false);
        return reqMap;
    }

    private String parseStreamSegment(String jsonSegment) {
        try {
            JSONObject jsonObject = JSON.parseObject(jsonSegment);
            if (jsonObject.containsKey("reply")) {
                String reply = jsonObject.getString("reply");
                if (reply != null && !reply.isEmpty()) { return reply; }
            }
            if (jsonObject.containsKey("choices")) {
                JSONArray choicesArray = jsonObject.getJSONArray("choices");
                if (choicesArray != null && !choicesArray.isEmpty()) {
                    JSONObject firstChoice = choicesArray.getJSONObject(0);
                    if (firstChoice != null && firstChoice.containsKey("delta")) {
                        JSONObject delta = firstChoice.getJSONObject("delta");
                        if (delta != null && delta.containsKey("content")) {
                            String content = delta.getString("content");
                            if (content != null && !content.isEmpty()) { return content; }
                        }
                    }
                }
            }
            return null;
        } catch (Exception e) {
            log.warn("单段流式响应解析失败，跳过该段 | 异常：{}", e.getMessage());
            return null;
        }
    }
}
