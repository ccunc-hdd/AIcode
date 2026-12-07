package com.huidiandian.thirdparty.service.impl;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.thirdparty.aliyun.AliyunDhAdapter;
import com.huidiandian.thirdparty.aliyun.AliyunAsrAdapter;
import com.huidiandian.thirdparty.aliyun.DashScopeAdapter;
import com.huidiandian.thirdparty.constant.ThirdpartyErrorMessages;
import com.huidiandian.thirdparty.domain.DcProject;
import com.huidiandian.thirdparty.domain.DcScene;
import com.huidiandian.thirdparty.domain.DhModel;
import com.huidiandian.thirdparty.domain.KgTask;
import com.huidiandian.thirdparty.mapper.DcProjectMapper;
import com.huidiandian.thirdparty.mapper.DhModelMapper;
import com.huidiandian.thirdparty.mapper.KgTaskMapper;
import com.huidiandian.thirdparty.service.IDcProjectService;
import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class DcProjectServiceImpl implements IDcProjectService {

    private static final Logger log = LoggerFactory.getLogger(DcProjectServiceImpl.class);

    @Autowired
    private DcProjectMapper dcProjectMapper;

    @Autowired
    private DhModelMapper dhModelMapper;

    @Autowired
    private AliyunAsrAdapter asrAdapter;

    @Autowired
    private DashScopeAdapter dashScopeAdapter;

    @Autowired
    private KgTaskMapper kgTaskMapper;
    
    @Autowired
    private AliyunDhAdapter dhAdapter;

    @Override
    public DcProject selectDcProjectById(Long id) {
        DcProject project = dcProjectMapper.selectDcProjectById(id);
        if (project != null) {
            project.setScenes(dcProjectMapper.selectSceneListByProjectId(id));
        }
        return project;
    }

    @Override
    public List<DcProject> selectDcProjectList(DcProject dcProject) {
        return dcProjectMapper.selectDcProjectList(dcProject);
    }

    @Override
    @Transactional
    public int insertDcProject(DcProject dcProject) {
        dcProject.setId(IdUtils.getSnowflakeId());
        dcProject.setCreateTime(DateUtils.getNowDate());
        int rows = dcProjectMapper.insertDcProject(dcProject);
        saveScenes(dcProject);
        return rows;
    }

    @Override
    @Transactional
    public int updateDcProject(DcProject dcProject) {
        dcProject.setUpdateTime(DateUtils.getNowDate());
        int rows = dcProjectMapper.updateDcProject(dcProject);
        dcProjectMapper.deleteSceneByProjectId(dcProject.getId());
        saveScenes(dcProject);
        return rows;
    }

    @Override
    @Transactional
    public int deleteDcProjectById(Long id) {
        dcProjectMapper.deleteSceneByProjectId(id);
        return dcProjectMapper.deleteDcProjectById(id);
    }

    @Override
    @Transactional
    public int deleteDcProjectByIds(Long[] ids) {
        for (Long id : ids) {
            dcProjectMapper.deleteSceneByProjectId(id);
        }
        return dcProjectMapper.deleteDcProjectByIds(ids);
    }

    private void saveScenes(DcProject project) {
        List<DcScene> scenes = project.getScenes();
        if (scenes != null && !scenes.isEmpty()) {
            for (int i = 0; i < scenes.size(); i++) {
                DcScene scene = scenes.get(i);
                scene.setId(IdUtils.getSnowflakeId());
                scene.setProjectId(project.getId());
                scene.setOrderNum(i);
                
                // 关键点：将前端传来的 texts/styleConfig 等属性序列化存储
                if (scene.getStyleConfig() == null && scene.getParams() != null && scene.getParams().containsKey("texts")) {
                    scene.setStyleConfig(JSON.toJSONString(scene.getParams().get("texts")));
                }
                
                dcProjectMapper.insertDcScene(scene);
            }
        }
    }

    /**
     * 实现高级合成任务提交
     * 对标方案中的“创课工程”渲染流程
     */
    @Override
    @Transactional
    public KgTask submitRender(Long projectId) {
        DcProject project = selectDcProjectById(projectId);
        if (project == null) {
            throw new ServiceException(ThirdpartyErrorMessages.PROJECT_NOT_FOUND);
        }
        DhModel model = dhModelMapper.selectDhModelById(project.getModelId());
        if (model == null) {
            throw new ServiceException(ThirdpartyErrorMessages.MODEL_NOT_FOUND);
        }
        if (project.getScenes() == null || project.getScenes().isEmpty()) {
            throw new ServiceException(ThirdpartyErrorMessages.PROJECT_SCENES_EMPTY);
        }

        // 构建高级合成参数 (阿里云分镜格式)
        JSONObject advancedParams = new JSONObject();
        
        // 注入全局配置 (字幕样式等)
        if (project.getVideoConfig() != null) {
            advancedParams.putAll(JSON.parseObject(project.getVideoConfig()));
        }

        // 构造多场景列表 (阿里云 Scenes 字段)
        JSONArray scenesArray = new JSONArray();
        for (DcScene scene : project.getScenes()) {
            JSONObject s = new JSONObject();
            s.put("Text", scene.getContentText());
            // 特别处理：将场景背景 URL 封装到阿里云预期的 videoInfo 结构中
            if (scene.getBackgroundUrl() != null) {
                JSONObject vInfo = new JSONObject();
                vInfo.put("backgroundImageUrl", scene.getBackgroundUrl());
                s.put("videoInfo", vInfo);
            }
            // 场景个性化配置 (如文字图层 texts 等)
            if (StringUtils.isNotEmpty(scene.getStyleConfig())) {
                try {
                    JSONObject config = JSON.parseObject(scene.getStyleConfig());
                    JSONObject vInfo = s.getJSONObject("videoInfo");
                    if (vInfo == null) {
                        vInfo = new JSONObject();
                        s.put("videoInfo", vInfo);
                    }
                    
                    // 将文字图层存入 videoInfo 下，适配器会从这里提取
                    if (config.containsKey("texts")) {
                        vInfo.put("texts", config.get("texts"));
                    } else {
                        vInfo.putAll(config);
                    }
                } catch (Exception e) {
                    log.warn("解析场景样式配置失败: {}", scene.getStyleConfig());
                }
            }
            scenesArray.add(s);
        }
        
        // 如果有多个场景，使用场景数组；否则退化为普通模式
        if (scenesArray.size() > 1) {
            advancedParams.put("Scenes", scenesArray);
        }
        String sceneText = scenesArray.size() > 1 ? null : project.getScenes().get(0).getContentText();

        // 提交渲染 (根据模型类型路由 2D/3D)
        String providerTaskId;
        if (Integer.valueOf(1).equals(model.getModelType())) {
            providerTaskId = dhAdapter.submitTextTo2DTask(
                model.getModelCode(), 
                project.getProjectName(),
                sceneText,
                advancedParams
            );
        } else {
            providerTaskId = dhAdapter.submitTextTo3DTask(
                model.getModelCode(), 
                project.getProjectName(),
                sceneText,
                advancedParams
            );
        }

        // 创建异步监控任务
        KgTask task = new KgTask();
        task.setId(IdUtils.getSnowflakeId());
        task.setTaskType("DC_RENDER");
        task.setTaskName(project.getProjectName());
        task.setBizId(String.valueOf(projectId));
        task.setProviderTaskId(providerTaskId);
        task.setStatus("RUNNING");
        task.setCreateTime(DateUtils.getNowDate());
        kgTaskMapper.insertKgTask(task);

        // 更新工程状态
        project.setStatus(1); // 合成中
        dcProjectMapper.updateDcProject(project);

        return task;
    }

    @Override
    @Transactional
    public String aiGenerateScript(Long projectId, java.util.Map<String, Object> params) {
        DcProject project = selectDcProjectById(projectId);
        if (project == null) {
            throw new ServiceException(ThirdpartyErrorMessages.PROJECT_NOT_FOUND);
        }

        String theme = params != null && params.get("theme") != null ? params.get("theme").toString() : project.getProjectName();
        String style = params != null && params.get("style") != null ? params.get("style").toString() : "专业严谨";

        String systemPrompt = "你是一位专业的课程分镜脚本编导专家。";
        String userPrompt = String.format("请为主题为“%s”的视频课程生成分镜脚本，风格要求：%s。请以标准的 JSON 数组格式输出，每项必须包含 contentText (播报文案)。例如：[{\"contentText\":\"大家好，今天我们来学习...\"}]", theme, style);

        String result = dashScopeAdapter.generateText(systemPrompt, userPrompt);
        
        try {
            // 尝试解析 JSON 并保存到数据库
            String jsonStr = result;
            if (jsonStr.contains("[")) {
                jsonStr = jsonStr.substring(jsonStr.indexOf("["), jsonStr.lastIndexOf("]") + 1);
            }
            JSONArray arr = JSON.parseArray(jsonStr);
            
            // 清空旧分镜
            dcProjectMapper.deleteSceneByProjectId(projectId);
            
            for (int i = 0; i < arr.size(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                DcScene scene = new DcScene();
                scene.setId(IdUtils.getSnowflakeId());
                scene.setProjectId(projectId);
                scene.setOrderNum(i);
                scene.setContentText(obj.getString("contentText"));
                if (obj.containsKey("backgroundUrl")) {
                    scene.setBackgroundUrl(obj.getString("backgroundUrl"));
                }
                dcProjectMapper.insertDcScene(scene);
            }
            return "分镜脚本已由 AI 生成并成功应用到工程。";
        } catch (Exception e) {
            return "AI生成成功，但未应用到时间线，请手动检查格式：\n" + result;
        }
    }

    @Override
    @Transactional
    public KgTask createRemixJob(java.util.Map<String, Object> params) {
        String videoUrl = params != null && params.get("videoUrl") != null ? params.get("videoUrl").toString() : "";
        Long modelId = params != null && params.get("modelId") != null ? Long.valueOf(params.get("modelId").toString()) : null;
        
        if (StringUtils.isEmpty(videoUrl)) {
            throw new ServiceException("录播视频地址不能为空");
        }

        // 1. 提交阿里云录音文件识别任务 (ASR)
        // 这里的任务类型设为 DC_REMIX_ASR，以便在同步时触发后续的 AI 脚本生成
        KgTask task = new KgTask();
        task.setId(IdUtils.getSnowflakeId());
        task.setTaskType("DC_REMIX_ASR");
        task.setTaskName("录播重制分析：" + DateUtils.getDate());
        task.setBizId(videoUrl); // 暂存视频地址
        
        // 存储关联的模型ID，供后续生成工程使用
        JSONObject input = new JSONObject();
        input.put("videoUrl", videoUrl);
        input.put("modelId", modelId);
        task.setInputParams(input.toJSONString());
        
        task.setStatus("PENDING");
        task.setCreateTime(DateUtils.getNowDate());
        kgTaskMapper.insertKgTask(task);

        try {
            // 调用 ASR 适配器提交真实任务
            String providerTaskId = asrAdapter.submitAsrTask(videoUrl); 
            task.setProviderTaskId(providerTaskId);
            task.setStatus("RUNNING");
            kgTaskMapper.updateKgTask(task);
        } catch (Exception e) {
            task.setStatus("FAILED");
            task.setErrorMsg("ASR 提交失败: " + e.getMessage());
            kgTaskMapper.updateKgTask(task);
            throw new ServiceException("发起录播解析失败，请检查语音服务配置");
        }

        return task;
    }
}
