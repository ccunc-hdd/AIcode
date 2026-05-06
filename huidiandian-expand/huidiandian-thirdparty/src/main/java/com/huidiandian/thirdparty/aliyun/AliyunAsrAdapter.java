package com.huidiandian.thirdparty.aliyun;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.aliyuncs.CommonRequest;
import com.aliyuncs.CommonResponse;
import com.aliyuncs.DefaultAcsClient;
import com.aliyuncs.IAcsClient;
import com.aliyuncs.http.MethodType;
import com.aliyuncs.profile.DefaultProfile;
import com.huidiandian.thirdparty.config.AliyunAiConfig;
import com.huidiandian.common.exception.ServiceException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;

/**
 * 阿里云语音离线转写 (ASR) 适配器
 */
@Component
public class AliyunAsrAdapter {

    @Autowired
    private AliyunAiConfig config;

    private IAcsClient client;

    @PostConstruct
    public void init() {
        DefaultProfile profile = DefaultProfile.getProfile("cn-shanghai", config.getAccessKeyId(), config.getAccessKeySecret());
        this.client = new DefaultAcsClient(profile);
    }

    /**
     * 提交录音文件识别任务
     * @param fileUrl 录音文件URL
     * @return 阿里云任务ID
     */
    public String submitAsrTask(String fileUrl) {
        try {
            CommonRequest request = new CommonRequest();
            request.setSysMethod(MethodType.POST);
            request.setSysDomain("filetrans.cn-shanghai.aliyuncs.com");
            request.setSysAction("SubmitTask");
            request.setSysVersion("2018-08-14");

            JSONObject task = new JSONObject();
            task.put("app_key", config.getNlsAppKey());
            task.put("file_link", fileUrl);
            task.put("enable_words", true); // 是否包含词信息

            request.putQueryParameter("Task", task.toJSONString());
            CommonResponse response = client.getCommonResponse(request);
            
            JSONObject result = JSON.parseObject(response.getData());
            if (result != null && "SUCCESS".equals(result.getString("StatusText"))) {
                JSONObject dataObj = result.getJSONObject("Data");
                if (dataObj == null) {
                    throw new ServiceException("ASR 任务提交成功但未返回有效 Data 数据");
                }
                return dataObj.getString("TaskId");
            } else {
                String error = (result != null) ? result.getString("StatusText") : "未知错误";
                throw new ServiceException("ASR 任务提交失败: " + error);
            }
        } catch (Exception e) {
            throw new ServiceException("阿里云 ASR 调用异常: " + e.getMessage());
        }
    }

    /**
     * 查询任务结果
     * @param taskId 任务ID
     * @return 结果 JSON 字符串
     */
    public String getAsrResult(String taskId) {
        try {
            CommonRequest request = new CommonRequest();
            request.setSysMethod(MethodType.GET);
            request.setSysDomain("filetrans.cn-shanghai.aliyuncs.com");
            request.setSysAction("GetTaskResult");
            request.setSysVersion("2018-08-14");
            request.putQueryParameter("TaskId", taskId);

            CommonResponse response = client.getCommonResponse(request);
            return response.getData();
        } catch (Exception e) {
            throw new ServiceException("查询 ASR 结果失败: " + e.getMessage());
        }
    }
}
