package com.huidiandian.thirdparty.aliyun;

import com.aliyun.imageseg20191230.Client;
import com.aliyun.imageseg20191230.models.SegmentBodyAdvanceRequest;
import com.aliyun.imageseg20191230.models.SegmentBodyResponse;
import com.aliyun.teaopenapi.models.Config;
import com.aliyun.viapi20230117.models.GetAsyncJobResultRequest;
import com.aliyun.viapi20230117.models.GetAsyncJobResultResponse;
import com.aliyun.viapi20230117.models.GetAsyncJobResultResponseBody;
import com.aliyun.videoseg20200320.models.SegmentVideoBodyAdvanceRequest;
import com.aliyun.videoseg20200320.models.SegmentVideoBodyResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;

/**
 * 阿里云视觉 AI 抠像适配器
 */
@Component
public class AliyunMattingAdapter {
    private static final Logger log = LoggerFactory.getLogger(AliyunMattingAdapter.class);

    @Value("${aliyun.ai.accessKeyId}")
    private String accessKeyId;

    @Value("${aliyun.ai.accessKeySecret}")
    private String accessKeySecret;

    @Value("${aliyun.ai.imagesegEndpoint:imageseg.cn-shanghai.aliyuncs.com}")
    private String imagesegEndpoint;

    @Value("${aliyun.ai.videorecogEndpoint:videorecog.cn-shanghai.aliyuncs.com}")
    private String videorecogEndpoint;

    private Client imageClient;
    private com.aliyun.videoseg20200320.Client videoClient;
    private com.aliyun.viapi20230117.Client viapiClient;

    @PostConstruct
    public void init() throws Exception {
        Config config = new Config()
                .setAccessKeyId(accessKeyId)
                .setAccessKeySecret(accessKeySecret);
        
        // 图片分割 Endpoint
        config.endpoint = imagesegEndpoint;
        this.imageClient = new Client(config);

        // 视频分割 Endpoint
        Config videoConfig = new Config()
                .setAccessKeyId(accessKeyId)
                .setAccessKeySecret(accessKeySecret);
        videoConfig.endpoint = "videoseg.cn-shanghai.aliyuncs.com";
        this.videoClient = new com.aliyun.videoseg20200320.Client(videoConfig);

        // 异步任务查询客户端
        Config viapiConfig = new Config()
                .setAccessKeyId(accessKeyId)
                .setAccessKeySecret(accessKeySecret);
        viapiConfig.endpoint = "viapi.cn-shanghai.aliyuncs.com";
        this.viapiClient = new com.aliyun.viapi20230117.Client(viapiConfig);
    }

    /**
     * 提交图片抠像任务 (支持本地文件流)
     */
    public String segmentImage(java.io.InputStream inputStream) throws Exception {
        log.info("开始上传并调用阿里云图片人像分割...");
        com.aliyun.imageseg20191230.models.SegmentBodyAdvanceRequest request = 
                new com.aliyun.imageseg20191230.models.SegmentBodyAdvanceRequest()
                .setImageURLObject(inputStream)
                .setReturnForm("png");
        
        com.aliyun.teautil.models.RuntimeOptions runtime = new com.aliyun.teautil.models.RuntimeOptions();
        SegmentBodyResponse response = imageClient.segmentBodyAdvance(request, runtime);
        // 使用 toMap() 确保 100% 兼容字段名
        return (String) response.getBody().data.toMap().get("ImageURL");
    }

    /**
     * 提交视频抠像任务 (支持本地文件流)
     */
    public String segmentVideo(java.io.InputStream inputStream) throws Exception {
        log.info("开始上传并调用阿里云视频人像分割 (videoseg)...");
        SegmentVideoBodyAdvanceRequest request = new SegmentVideoBodyAdvanceRequest()
                .setVideoUrlObject(inputStream);
        
        com.aliyun.teautil.models.RuntimeOptions runtime = new com.aliyun.teautil.models.RuntimeOptions();
        SegmentVideoBodyResponse response = videoClient.segmentVideoBodyAdvance(request, runtime);
        // 使用 toMap() 绕过字段名大小写问题，这是 Tea SDK 的通用做法
        return (String) response.getBody().data.toMap().get("JobId");
    }

    /**
     * 查询视频任务状态
     */
    public com.alibaba.fastjson2.JSONObject getVideoTaskStatus(String jobId) throws Exception {
        log.info("正在查询阿里云异步任务状态 (viapi20230117): {}", jobId);
        GetAsyncJobResultRequest request = new GetAsyncJobResultRequest()
                .setJobId(jobId);
        
        GetAsyncJobResultResponse response = viapiClient.getAsyncJobResult(request);
        GetAsyncJobResultResponseBody body = response.getBody();
        
        if (body == null || body.getData() == null) {
            return null;
        }

        com.alibaba.fastjson2.JSONObject result = new com.alibaba.fastjson2.JSONObject();
        result.put("Status", body.getData().getStatus()); // QUEUING, RUNNING, SUCCESS, FAILED
        result.put("ErrorMessage", body.getData().getErrorMessage());
        
        if ("PROCESS_SUCCESS".equals(body.getData().getStatus())) {
            // 解析结果链接
            String resultStr = body.getData().getResult();
            if (resultStr != null) {
                com.alibaba.fastjson2.JSONObject resultObj = com.alibaba.fastjson2.JSONObject.parseObject(resultStr);
                // videoseg 返回的结果通常在 videoUrl 字段 (增加大小写兼容)
                String videoUrl = resultObj.getString("videoUrl");
                if (videoUrl == null) {
                    videoUrl = resultObj.getString("VideoUrl");
                }
                result.put("ResultUrl", videoUrl);
            }
        }
        
        return result;
    }
}
