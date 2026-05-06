package com.huidiandian.thirdparty.aliyun;

import com.aliyun.green20220302.Client;
import com.aliyun.green20220302.models.TextModerationRequest;
import com.aliyun.green20220302.models.TextModerationResponse;
import com.aliyun.green20220302.models.TextModerationResponseBody;
import com.aliyun.teautil.models.RuntimeOptions;
import com.huidiandian.thirdparty.config.AliyunAiConfig;
import com.huidiandian.common.exception.ServiceException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.util.HashMap;
import java.util.Map;

/**
 * 阿里云内容安全 (Green) 2.0 适配器
 */
@Component
public class AliyunGreenAdapter {

    @Autowired
    private AliyunAiConfig config;

    private Client client;

    @PostConstruct
    public void init() throws Exception {
        com.aliyun.teaopenapi.models.Config aliyunConfig = new com.aliyun.teaopenapi.models.Config()
                .setAccessKeyId(config.getAccessKeyId())
                .setAccessKeySecret(config.getAccessKeySecret());
        // 接入区域，默认北京
        aliyunConfig.endpoint = "green-cip.cn-beijing.aliyuncs.com";
        this.client = new Client(aliyunConfig);
    }

    /**
     * 文本内容审核
     * @param content 待审核文本
     * @return 是否通过 (true: 合规, false: 违规)
     */
    public boolean auditText(String content) {
        try {
            Map<String, String> serviceParameters = new HashMap<>();
            serviceParameters.put("content", content);
            
            TextModerationRequest request = new TextModerationRequest()
                    .setService("comment_detection") // 默认使用通用评论检测
                    .setServiceParameters(com.aliyun.teautil.Common.toJSONString(serviceParameters));

            RuntimeOptions runtime = new RuntimeOptions();
            TextModerationResponse response = client.textModerationWithOptions(request, runtime);
            TextModerationResponseBody body = response.getBody();

            if (body != null && "200".equals(String.valueOf(body.getCode()))) {
                TextModerationResponseBody.TextModerationResponseBodyData data = body.getData();
                // labels 为空或者包含 pass 建议则认为通过
                return data == null || "pass".equals(data.getLabels());
            }
            return false;
        } catch (Exception e) {
            throw new ServiceException("内容安全审核失败: " + e.getMessage());
        }
    }
}
