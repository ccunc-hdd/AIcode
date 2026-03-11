package com.huidiandian.ai.service.impl;

import java.util.Collections;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.domain.AiModelConfig;
import com.huidiandian.ai.service.IAiChatService;
import com.huidiandian.ai.service.IAiModelConfigService;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.sse.EventSource;
import okhttp3.sse.EventSourceListener;
import okhttp3.sse.EventSources;

/**
 * AI对话Service业务层处理
 * 
 * @author huidiandian
 */
@Service
public class AiChatServiceImpl implements IAiChatService 
{
    private static final Logger log = LoggerFactory.getLogger(AiChatServiceImpl.class);

    @Autowired
    private IAiModelConfigService modelConfigService;

    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(60, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build();

    @Override
    public SseEmitter streamChat(String content) {
        AiModelConfig config = modelConfigService.getDefaultConfig();
        if (config == null) {
            throw new RuntimeException("请先配置默认的大模型API Key");
        }

        SseEmitter emitter = new SseEmitter(0L);
        // 防止 onEvent([DONE]) 与 onClosed() 重复调用 complete()
        AtomicBoolean completed = new AtomicBoolean(false);

        // 构造 OpenAI 兼容协议请求体
        JSONObject requestBody = new JSONObject();
        requestBody.put("model", config.getModelName());
        requestBody.put("stream", true);
        requestBody.put("messages", Collections.singletonList(
                new JSONObject() {{
                    put("role", "user");
                    put("content", content);
                }}
        ));

        String baseUrl = config.getBaseUrl();
        String url = baseUrl + (baseUrl.endsWith("/") ? "" : "/") + "v1/chat/completions";
        // 特殊处理：如果配置中已经带了完整路径，则不拼接
        if (baseUrl.contains("chat/completions")) {
            url = baseUrl;
        }

        Request request = new Request.Builder()
                .url(url)
                .header("Authorization", "Bearer " + config.getApiKey())
                .post(RequestBody.create(requestBody.toJSONString(), MediaType.parse("application/json")))
                .build();

        EventSource.Factory factory = EventSources.createFactory(client);
        factory.newEventSource(request, new EventSourceListener() {
            @Override
            public void onEvent(EventSource eventSource, String id, String type, String data) {
                if ("[DONE]".equals(data)) {
                    completeEmitter(emitter, completed);
                    return;
                }

                try {
                    JSONObject json = JSON.parseObject(data);
                    String delta = json.getJSONArray("choices")
                            .getJSONObject(0)
                            .getJSONObject("delta")
                            .getString("content");
                    
                    if (delta != null) {
                        emitter.send(delta);
                    }
                } catch (Exception e) {
                    log.error("解析流式响应异常", e);
                }
            }

            @Override
            public void onFailure(EventSource eventSource, Throwable t, Response response) {
                log.error("大模型流式调用失败", t);
                if (completed.compareAndSet(false, true)) {
                    try {
                        emitter.completeWithError(t);
                    } catch (Exception e) {
                        // 忽略
                    }
                }
            }

            @Override
            public void onClosed(EventSource eventSource) {
                // onClosed 可能在 onEvent([DONE]) 之后触发，用 AtomicBoolean 防止重复 complete
                completeEmitter(emitter, completed);
            }
        });

        return emitter;
    }

    /**
     * 安全地完成 SseEmitter，通过 AtomicBoolean 保证只执行一次
     *
     * @param emitter   SSE 发射器
     * @param completed 是否已完成的标志位
     */
    private void completeEmitter(SseEmitter emitter, AtomicBoolean completed) {
        if (completed.compareAndSet(false, true)) {
            try {
                emitter.complete();
            } catch (Exception e) {
                log.warn("SseEmitter complete 调用异常（可忽略）: {}", e.getMessage());
            }
        }
    }
}
