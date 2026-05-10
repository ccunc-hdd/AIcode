package com.huidiandian.thirdparty.service.impl;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.thirdparty.aliyun.AliyunAsrAdapter;
import com.huidiandian.thirdparty.aliyun.AliyunDhAdapter;
import com.huidiandian.thirdparty.aliyun.AliyunGreenAdapter;
import com.huidiandian.thirdparty.constant.ThirdpartyErrorMessages;
import com.huidiandian.thirdparty.domain.DhModel;
import com.huidiandian.thirdparty.domain.KgTask;
import com.huidiandian.thirdparty.mapper.DhModelMapper;
import com.huidiandian.thirdparty.mapper.KgTaskMapper;
import com.huidiandian.thirdparty.service.IAiJobService;
import com.huidiandian.thirdparty.utils.AliyunExceptionUtils;
import com.huidiandian.thirdparty.aliyun.DashScopeAdapter;
import com.huidiandian.thirdparty.mapper.DcProjectMapper;
import com.huidiandian.thirdparty.domain.DcProject;
import com.huidiandian.thirdparty.domain.DcScene;
import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.alibaba.fastjson2.JSONArray;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class AiJobServiceImpl implements IAiJobService {

    private static final Logger log = LoggerFactory.getLogger(AiJobServiceImpl.class);

    @Autowired
    private AliyunAsrAdapter asrAdapter;

    @Autowired
    private AliyunDhAdapter dhAdapter;

    @Autowired
    private com.huidiandian.thirdparty.aliyun.AliyunMattingAdapter mattingAdapter;

    @Autowired
    private AliyunGreenAdapter greenAdapter;

    @Autowired
    private KgTaskMapper kgTaskMapper;

    @Autowired
    private DhModelMapper dhModelMapper;

    @Autowired
    private DashScopeAdapter dashScopeAdapter;

    @Autowired
    private DcProjectMapper dcProjectMapper;

    @Value("${huidiandian.profile}")
    private String profile;

    @Override
    public KgTask createAsrJob(String bizId, String fileUrl) {
        KgTask task = new KgTask();
        task.setTaskType("ASR");
        task.setTaskName("语音识别_" + DateUtils.getDate());
        task.setBizId(bizId);
        task.setStatus("PENDING");
        task.setInputParams(fileUrl);
        task.setCreateTime(DateUtils.getNowDate());
        kgTaskMapper.insertKgTask(task);

        try {
            String providerTaskId = asrAdapter.submitAsrTask(fileUrl);
            task.setProviderTaskId(providerTaskId);
            task.setStatus("RUNNING");
            task.setUpdateTime(DateUtils.getNowDate());
            kgTaskMapper.updateKgTask(task);
        } catch (Exception e) {
            task.setStatus("FAILED");
            task.setErrorMsg(AliyunExceptionUtils.getErrorMessage(e));
            kgTaskMapper.updateKgTask(task);
        }
        return task;
    }

    @Override
    public KgTask createDhSynthesisJob(String bizId, Long modelId, String text) {
        // 1. 获取模型信息
        DhModel model = dhModelMapper.selectDhModelById(modelId);
        if (model == null) {
            throw new ServiceException(ThirdpartyErrorMessages.DH_MODEL_NOT_FOUND);
        }

        // 2. 创建本地任务
        KgTask task = new KgTask();
        task.setTaskType("DH_SYNTHESIS");
        task.setTaskName("视频合成_" + model.getModelName());
        task.setBizId(bizId);
        task.setStatus("PENDING");
        JSONObject input = new JSONObject();
        input.put("modelId", modelId);
        input.put("modelName", model.getModelName());
        input.put("text", text);
        task.setInputParams(input.toJSONString());
        task.setCreateTime(DateUtils.getNowDate());
        kgTaskMapper.insertKgTask(task);

        try {
            // 3. 提交阿里云合成 (根据模型类型选择接口)
            String providerTaskId;
            if (Integer.valueOf(1).equals(model.getModelType())) {
                providerTaskId = dhAdapter.submitTextTo2DTask(model.getModelCode(), "教学视频_" + bizId, text);
            } else {
                providerTaskId = dhAdapter.submitTextTo3DTask(model.getModelCode(), "教学视频_" + bizId, text);
            }
            
            // 4. 更新
            task.setProviderTaskId(providerTaskId);
            task.setStatus("RUNNING");
            task.setUpdateTime(DateUtils.getNowDate());
            kgTaskMapper.updateKgTask(task);
        } catch (Exception e) {
            task.setStatus("FAILED");
            task.setErrorMsg(AliyunExceptionUtils.getErrorMessage(e));
            kgTaskMapper.updateKgTask(task);
        }
        return task;
    }

    @Override
    public void syncJobStatus(Long taskId) {
        KgTask task = kgTaskMapper.selectKgTaskById(taskId);
        if (task == null || !"RUNNING".equals(task.getStatus())) {
            return;
        }

        // 防御性拦截：若尚未成功调用第三方接口（第三方任务标识 ID 为空），直接跳过同步，避免接口和 SDK 报错
        if (StringUtils.isEmpty(task.getProviderTaskId())) {
            log.warn("任务 ID: {} 的第三方任务标识 (providerTaskId) 为空，跳过云端状态同步", taskId);
            return;
        }

        try {
            if ("ASR".equals(task.getTaskType())) {
                syncAsrStatus(task);
            } else if ("DH_SYNTHESIS".equals(task.getTaskType()) || "DC_RENDER".equals(task.getTaskType())) {
                syncDhTaskStatus(task);
            } else if ("DH_VOICE_TRAIN".equals(task.getTaskType()) || "DH_AVATAR_TRAIN".equals(task.getTaskType())) {
                syncVoiceTrainStatus(task);
            } else if ("DH_MATTING".equals(task.getTaskType())) {
                syncMattingStatus(task);
            } else if ("DC_REMIX_ASR".equals(task.getTaskType())) {
                syncRemixAsrStatus(task);
            }
        } catch (Exception e) {
            task.setStatus("FAILED");
            task.setErrorMsg(AliyunExceptionUtils.getErrorMessage(e));
            kgTaskMapper.updateKgTask(task);
        }
    }

    private void syncAsrStatus(KgTask task) throws Exception {
        String resultStr = asrAdapter.getAsrResult(task.getProviderTaskId());
        JSONObject resultJson = JSON.parseObject(resultStr);
        if (resultJson == null) return;
        String status = resultJson.getString("StatusText");

        if ("SUCCESS".equals(status)) {
            task.setStatus("SUCCESS");
            task.setProgress(100);
            JSONObject dataObj = resultJson.getJSONObject("Data");
            if (dataObj != null) {
                task.setOutputResult(dataObj.getString("Result"));
            }
        } else if (!"RUNNING".equals(status) && !"QUEUEING".equals(status)) {
            task.setStatus("FAILED");
            task.setErrorMsg(status);
        }
        task.setUpdateTime(DateUtils.getNowDate());
        kgTaskMapper.updateKgTask(task);
    }

    /**
     * 同步 Task 体系任务 (2D/3D 文本合成)
     */
    private void syncDhTaskStatus(KgTask task) throws Exception {
        JSONObject data = dhAdapter.getTaskInfo(task.getProviderTaskId());
        if (data == null) {
            log.warn("任务状态同步失败: 云端未返回数据, taskId={}", task.getId());
            return;
        }
        
        // 阿里云最新状态码 (String): 1:等待执行, 2:执行中, 3:执行成功, 4:执行失败, 5:已取消, 6:已过期
        String status = data.getString("status");
        if (status == null) return;

        if ("3".equals(status)) {
            task.setStatus("SUCCESS");
            task.setProgress(100);
            JSONObject taskResult = data.getJSONObject("taskResult");
            if (taskResult != null) {
                // 自动下载数字人合成视频到本地服务器 (存入 dh_video 目录)
                String remoteUrl = taskResult.getString("videoUrl");
                String localUrl = downloadAndSaveFile(remoteUrl, task.getTaskName(), "dh_video");
                task.setOutputResult(localUrl);
            }
        } else if ("4".equals(status)) {
            task.setStatus("FAILED");
            JSONObject taskResult = data.getJSONObject("taskResult");
            task.setErrorMsg(taskResult != null ? taskResult.getString("failReason") : "未知错误");
        } else if ("2".equals(status)) {
            task.setStatus("RUNNING");
        }
        
        task.setUpdateTime(DateUtils.getNowDate());
        kgTaskMapper.updateKgTask(task);
    }

    /**
     * 同步资产训练任务状态（形象克隆/声音克隆）
     */
    private void syncVoiceTrainStatus(KgTask task) throws Exception {
        JSONObject data = dhAdapter.getTrainJobStatus(task.getProviderTaskId());
        if (data == null) {
            log.warn("声纹训练状态同步失败: 云端未返回数据, taskId={}", task.getId());
            return;
        }
        String status = data.getString("status");
        if (status == null) return;
        Integer progress = data.getInteger("progress");

        if (progress != null) {
            task.setProgress(progress);
        }

        if ("SUCCESS".equals(status)) {
            task.setStatus("SUCCESS");
            task.setProgress(100);
            String modelUrl = data.getString("modelUrl");
            String previewAudio = data.getString("previewAudio");
            // 优先保存预览音频到输出结果中，以便前端播放
            task.setOutputResult(previewAudio != null ? previewAudio : modelUrl);
            
            // 资产训练成功，激活对应的模型
            if (task.getBizId() != null) {
                DhModel model = new DhModel();
                model.setId(Long.valueOf(task.getBizId()));
                model.setStatus(1); // 激活为可用
                model.setPreviewUrl(modelUrl);
                dhModelMapper.updateDhModel(model);
            }
        } else if ("FAILED".equals(status)) {
            task.setStatus("FAILED");
            task.setErrorMsg(data.getString("failReason"));
        }

        task.setUpdateTime(DateUtils.getNowDate());
        kgTaskMapper.updateKgTask(task);
    }

    /**
     * 同步抠像任务状态（从阿里云视觉智能平台获取）
     */
    private void syncMattingStatus(KgTask task) {
        if (task.getProviderTaskId() == null || task.getProviderTaskId().startsWith("IMG_")) return;
        
        try {
            JSONObject result = mattingAdapter.getVideoTaskStatus(task.getProviderTaskId());
            if (result == null) return;
            
            // 阿里云视觉AI异步任务状态 (viapi20230117): QUEUING, PROCESSING, PROCESS_SUCCESS, PROCESS_FAILED
            String status = result.getString("Status");
            if ("PROCESS_SUCCESS".equals(status)) {
                task.setStatus("SUCCESS");
                task.setProgress(100);
                
                // 自动下载并转存到本地 (存入 matting 目录)
                String remoteUrl = result.getString("ResultUrl");
                String localUrl = downloadAndSaveFile(remoteUrl, task.getTaskName(), "matting");
                task.setOutputResult(localUrl);
            } else if ("PROCESS_FAILED".equals(status) || "TIMEOUT_FAILED".equals(status)) {
                task.setStatus("FAILED");
                task.setErrorMsg(result.getString("ErrorMessage"));
            } else if ("PROCESSING".equals(status)) {
                task.setStatus("RUNNING");
                // 如果云端没返回具体进度，默认显示 50%
                Integer progress = result.getInteger("Progress");
                task.setProgress(progress != null ? progress : 50);
            } else if ("QUEUING".equals(status)) {
                task.setStatus("RUNNING");
                task.setProgress(10); // 排队中显示 10%
            }
            
            task.setUpdateTime(DateUtils.getNowDate());
            kgTaskMapper.updateKgTask(task);
        } catch (Exception e) {
            log.error("同步阿里云抠像任务失败", e);
        }
    }

    /**
     * 同步录播重制 ASR 任务状态
     */
    private void syncRemixAsrStatus(KgTask task) throws Exception {
        String resultStr = asrAdapter.getAsrResult(task.getProviderTaskId());
        JSONObject resultJson = JSON.parseObject(resultStr);
        if (resultJson == null) return;
        String status = resultJson.getString("StatusText");

        if ("SUCCESS".equals(status)) {
            task.setStatus("SUCCESS");
            task.setProgress(100);
            
            JSONObject dataObj = resultJson.getJSONObject("Data");
            if (dataObj != null) {
                String fullText = dataObj.getString("Result");
                // 核心逻辑：触发 AI 解析并创建工程
                generateScriptAndCreateProject(task, fullText);
            }
        } else if (!"RUNNING".equals(status) && !"QUEUEING".equals(status)) {
            task.setStatus("FAILED");
            task.setErrorMsg(status);
        }
        task.setUpdateTime(DateUtils.getNowDate());
        kgTaskMapper.updateKgTask(task);
    }

    /**
     * 调用大模型生成脚本并自动创建工程
     */
    private void generateScriptAndCreateProject(KgTask task, String rawText) {
        if (StringUtils.isEmpty(rawText)) return;
        
        try {
            // 1. 调用大模型结构化文案
            String prompt = "你是一位专业的课程编导。请将以下录播课转写文本改写为适合数字人播报的分镜脚本，" +
                    "每段脚本长度适中（约100-200字）。输出格式必须是 JSON 数组，每项包含 contentText 字段。" +
                    "原文如下：\n" + rawText;
            String aiResult = dashScopeAdapter.generateText("你是一位分镜脚本专家", prompt);
            
            // 提取 JSON
            String jsonStr = aiResult;
            if (jsonStr.contains("[")) {
                jsonStr = jsonStr.substring(jsonStr.indexOf("["), jsonStr.lastIndexOf("]") + 1);
            }
            JSONArray scriptArray = JSON.parseArray(jsonStr);
            
            // 2. 解析原始参数（模型ID等）
            JSONObject inputParams = JSON.parseObject(task.getInputParams());
            Long modelId = inputParams.getLong("modelId");
            String videoUrl = inputParams.getString("videoUrl");
            
            // 3. 创建数字人工程
            DcProject project = new DcProject();
            project.setId(IdUtils.getSnowflakeId());
            project.setProjectName("录播重制_" + DateUtils.getDate());
            project.setModelId(modelId);
            project.setStatus(0); // 草稿
            project.setCreateTime(DateUtils.getNowDate());
            dcProjectMapper.insertDcProject(project);
            
            // 4. 创建场景
            for (int i = 0; i < scriptArray.size(); i++) {
                JSONObject item = scriptArray.getJSONObject(i);
                DcScene scene = new DcScene();
                scene.setId(IdUtils.getSnowflakeId());
                scene.setProjectId(project.getId());
                scene.setOrderNum(i);
                scene.setContentText(item.getString("contentText"));
                // 默认使用原视频作为背景（或者第一帧图片）
                scene.setBackgroundUrl(videoUrl); 
                dcProjectMapper.insertDcScene(scene);
            }
            
            // 5. 更新任务结果，存入工程ID
            task.setOutputResult(String.valueOf(project.getId()));
            log.info("录播重制 AI 解析完成，已自动创建工程 ID: {}", project.getId());
            
        } catch (Exception e) {
            log.error("AI 脚本重构失败", e);
            task.setErrorMsg("AI 脚本重构失败: " + e.getMessage());
        }
    }

    /**
     * 下载远程文件并保存到本地服务器 (带分类目录)
     */
    @Override
    public String downloadAndSaveFile(String remoteUrl, String taskName, String subDir) {
        try {
            // 1. 准备本地路径
            String prefix = subDir + "_";
            String extension = remoteUrl.toLowerCase().contains(".mp4") ? ".mp4" : ".png";
            String fileName = prefix + System.currentTimeMillis() + extension;
            
            String datePath = DateUtils.datePath();
            String localPath = profile + "/" + subDir + "/" + datePath + "/" + fileName;
            java.io.File desc = new java.io.File(localPath);
            if (!desc.getParentFile().exists()) desc.getParentFile().mkdirs();

            // 2. 下载文件
            log.info("正在分类转存 [{}] 到本地: {} -> {}", subDir, remoteUrl, localPath);
            java.net.URL url = new java.net.URL(remoteUrl);
            try (java.io.InputStream in = url.openStream();
                 java.io.FileOutputStream out = new java.io.FileOutputStream(localPath)) {
                byte[] buffer = new byte[8192];
                int bytesRead;
                while ((bytesRead = in.read(buffer)) != -1) {
                    out.write(buffer, 0, bytesRead);
                }
            }

            // 3. 返回本地访问路径 (带分类目录)
            return "/profile/" + subDir + "/" + datePath + "/" + fileName;
        } catch (Exception e) {
            log.error("分类转存失败: " + subDir, e);
            return remoteUrl;
        }
    }

    @Override
    public boolean auditContent(String content) {
        return greenAdapter.auditText(content);
    }
}
