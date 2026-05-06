package com.huidiandian.thirdparty.aliyun;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.utils.http.HttpUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.util.HashMap;
import java.util.Map;

/**
 * AI 抠像算法服务器适配器
 */
@Component
public class AiMattingAdapter {
    private static final Logger log = LoggerFactory.getLogger(AiMattingAdapter.class);

    @Value("${ai.matting.endpoint:http://localhost:8000/matting}")
    private String endpoint;

    /**
     * 提交抠像任务
     * @param fileUrl 原始素材公网/内网可访问地址
     * @param type 素材类型 (video/image)
     * @return 算法服务器返回的任务ID
     */
    public String submitMattingTask(String fileUrl, String type) throws Exception {
        log.info("向 AI 算法服务器提交抠像任务: url={}, type={}", fileUrl, type);
        
        Map<String, Object> params = new HashMap<>();
        params.put("input_url", fileUrl);
        params.put("material_type", type);
        params.put("precision", "high"); // 高精度模式
        
        // 调用算法服务器接口 (此处使用标准 POST 请求)
        try {
            String response = HttpUtils.sendPost(endpoint + "/submit", JSON.toJSONString(params));
            JSONObject json = JSON.parseObject(response);
            
            if (json != null && "0".equals(json.getString("code"))) {
                return json.getJSONObject("data").getString("task_id");
            } else {
                throw new Exception("AI 算法服务器返回错误: " + (json != null ? json.getString("msg") : "未知"));
            }
        } catch (Exception e) {
            log.error("对接 AI 算法服务器失败", e);
            throw e;
        }
    }

    /**
     * 查询抠像任务进度
     */
    public JSONObject getTaskStatus(String taskId) {
        try {
            String response = HttpUtils.sendGet(endpoint + "/status", "task_id=" + taskId);
            return JSON.parseObject(response);
        } catch (Exception e) {
            log.error("查询算法任务状态失败: taskId={}", taskId, e);
            return null;
        }
    }
}
