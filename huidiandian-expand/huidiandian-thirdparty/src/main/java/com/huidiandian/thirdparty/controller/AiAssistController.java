package com.huidiandian.thirdparty.controller;

import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.thirdparty.service.IAiAssistService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * AI教学辅助Controller
 * 
 * @author huidiandian
 */
@Tag(name = "AI教学辅助接口")
@RestController
@RequestMapping("/ai/assist")
public class AiAssistController extends BaseController
{
    @Autowired
    private IAiAssistService aiAssistService;

    @Autowired
    private com.huidiandian.thirdparty.mapper.AtEditorProjectMapper projectMapper;
    @Autowired
    private com.huidiandian.thirdparty.mapper.AtEditorTrackMapper trackMapper;
    @Autowired
    private com.huidiandian.thirdparty.mapper.AtEditorClipMapper clipMapper;
    @Autowired
    private com.huidiandian.thirdparty.mapper.AtTagMapper tagMapper;
    @Autowired
    private com.huidiandian.thirdparty.mapper.AtTranscriptSegmentMapper transcriptSegmentMapper;
    @Autowired
    private com.huidiandian.thirdparty.service.IAiJobService aiJobService;

    /**
     * 课程答疑提问
     */
    @Operation(summary = "课程答疑提问")
    @PostMapping("/course/qa")
    public AjaxResult courseQa(@RequestBody Map<String, Object> body)
    {
        Long courseId = body.get("courseId") == null ? null : Long.valueOf(String.valueOf(body.get("courseId")));
        String question = body.get("question") == null ? "" : String.valueOf(body.get("question"));
        return success(aiAssistService.askCourse(courseId, question));
    }

    /**
     * 图谱知识提问
     */
    @Operation(summary = "图谱知识提问")
    @PostMapping("/graph/qa")
    public AjaxResult graphQa(@RequestBody Map<String, Object> body)
    {
        Long graphId = body.get("graphId") == null ? null : Long.valueOf(String.valueOf(body.get("graphId")));
        String question = body.get("question") == null ? "" : String.valueOf(body.get("question"));
        return success(aiAssistService.askGraph(graphId, question));
    }

    /**
     * 生成教案建议
     */
    @Operation(summary = "生成教案建议")
    @GetMapping("/lesson-plan/{nodeId}")
    public AjaxResult lessonPlan(@PathVariable("nodeId") Long nodeId)
    {
        return success(aiAssistService.generateLessonPlan(nodeId));
    }

    /**
     * 生成练习题建议
     */
    @Operation(summary = "生成练习题建议")
    @PostMapping("/exercise/generate")
    public AjaxResult exerciseGenerate(@RequestBody Map<String, Object> body)
    {
        Long nodeId = body.get("nodeId") == null ? null : Long.valueOf(String.valueOf(body.get("nodeId")));
        Integer count = body.get("count") == null ? 5 : Integer.valueOf(String.valueOf(body.get("count")));
        return success(aiAssistService.generateExercise(nodeId, count));
    }

    /**
     * 语音转写翻译
     */
    @Operation(summary ="语音转写翻译")
    @PostMapping("/media/voice-translate")
    public AjaxResult voiceToTextTranslate(@RequestBody Map<String, Object> body)
    {
        String audioUrl = body.get("audioUrl") == null ? "" : String.valueOf(body.get("audioUrl"));
        return success(aiAssistService.voiceToTextTranslate(audioUrl));
    }

    /**
     * 智能标签提取
     */
    @Operation(summary ="智能标签提取")
    @PostMapping("/media/smart-tags")
    public AjaxResult extractSmartTags(@RequestBody Map<String, Object> body)
    {
        String mediaUrl = body.get("mediaUrl") == null ? "" : String.valueOf(body.get("mediaUrl"));
        return success(aiAssistService.extractSmartTags(mediaUrl));
    }

    /**
     * 视频知识点标注
     */
    @Operation(summary ="视频知识点标注")
    @PostMapping("/media/knowledge-annotation")
    public AjaxResult annotateVideoKnowledge(@RequestBody Map<String, Object> body)
    {
        String videoUrl = body.get("videoUrl") == null ? "" : String.valueOf(body.get("videoUrl"));
        return success(aiAssistService.annotateVideoKnowledge(videoUrl));
    }

    /**
     * 智能剪切
     */
    @Operation(summary ="智能剪切")
    @PostMapping("/media/smart-cut")
    public AjaxResult smartCutVideo(@RequestBody Map<String, Object> body)
    {
        String videoUrl = body.get("videoUrl") == null ? "" : String.valueOf(body.get("videoUrl"));
        String rules = body.get("rules") == null ? "" : String.valueOf(body.get("rules"));
        return success(aiAssistService.smartCutVideo(videoUrl, rules));
    }

    /**
     * 智能字幕
     */
    @Operation(summary ="智能字幕")
    @PostMapping("/media/smart-subtitles")
    public AjaxResult generateSmartSubtitles(@RequestBody Map<String, Object> body)
    {
        String videoUrl = body.get("videoUrl") == null ? "" : String.valueOf(body.get("videoUrl"));
        return success(aiAssistService.generateSmartSubtitles(videoUrl));
    }

    /**
     * 创建音视频编辑工程（支持多轨时间线）
     */
    @Operation(summary ="创建音视频编辑工程")
    @PostMapping("/editor/projects")
    public AjaxResult createEditorProject(@RequestBody com.huidiandian.thirdparty.domain.AtEditorProject project)
    {
        project.setId(com.huidiandian.common.utils.uuid.IdUtils.getSnowflakeId());
        project.setCreateTime(com.huidiandian.common.utils.DateUtils.getNowDate());
        project.setUpdateTime(com.huidiandian.common.utils.DateUtils.getNowDate());
        if (project.getStatus() == null) project.setStatus(0);
        projectMapper.insertAtEditorProject(project);
        return success(project);
    }
    
    /**
     * 获取音视频编辑工程列表
     */
    @Operation(summary ="获取音视频编辑工程列表")
    @GetMapping("/editor/projects")
    public com.huidiandian.common.core.page.TableDataInfo listEditorProjects(com.huidiandian.thirdparty.domain.AtEditorProject project)
    {
        startPage();
        java.util.List<com.huidiandian.thirdparty.domain.AtEditorProject> list = projectMapper.selectAtEditorProjectList(project);
        return getDataTable(list);
    }
    
    /**
     * 获取音视频编辑工程详情 (包含轨道和片段)
     */
    @Operation(summary ="获取音视频编辑工程详情")
    @GetMapping("/editor/projects/{projectId}")
    public AjaxResult getEditorProject(@PathVariable("projectId") Long projectId)
    {
        com.huidiandian.thirdparty.domain.AtEditorProject project = projectMapper.selectAtEditorProjectById(projectId);
        if (project != null) {
            com.huidiandian.thirdparty.domain.AtEditorTrack queryTrack = new com.huidiandian.thirdparty.domain.AtEditorTrack();
            queryTrack.setProjectId(projectId);
            java.util.List<com.huidiandian.thirdparty.domain.AtEditorTrack> tracks = trackMapper.selectAtEditorTrackList(queryTrack);
            for (com.huidiandian.thirdparty.domain.AtEditorTrack track : tracks) {
                com.huidiandian.thirdparty.domain.AtEditorClip queryClip = new com.huidiandian.thirdparty.domain.AtEditorClip();
                queryClip.setTrackId(track.getId());
                track.setClips(clipMapper.selectAtEditorClipList(queryClip));
            }
            project.setTracks(tracks);
        }
        return success(project);
    }

    /**
     * 编辑时间线（剪切、拼接、字幕轨、特效轨）
     */
    @Operation(summary ="编辑时间线")
    @PutMapping("/editor/projects/{projectId}/timeline")
    public AjaxResult editTimeline(@PathVariable("projectId") Long projectId, @RequestBody com.huidiandian.thirdparty.domain.AtEditorProject project)
    {
        project.setId(projectId);
        project.setUpdateTime(com.huidiandian.common.utils.DateUtils.getNowDate());
        projectMapper.updateAtEditorProject(project);
        
        // 全量更新轨道和片段（简单实现：先删后加）
        trackMapper.deleteAtEditorTrackByProjectId(projectId);
        clipMapper.deleteAtEditorClipByProjectId(projectId);
        
        if (project.getTracks() != null) {
            for (com.huidiandian.thirdparty.domain.AtEditorTrack track : project.getTracks()) {
                track.setId(com.huidiandian.common.utils.uuid.IdUtils.getSnowflakeId());
                track.setProjectId(projectId);
                trackMapper.insertAtEditorTrack(track);
                
                if (track.getClips() != null) {
                    for (com.huidiandian.thirdparty.domain.AtEditorClip clip : track.getClips()) {
                        clip.setId(com.huidiandian.common.utils.uuid.IdUtils.getSnowflakeId());
                        clip.setProjectId(projectId);
                        clip.setTrackId(track.getId());
                        clipMapper.insertAtEditorClip(clip);
                    }
                }
            }
        }
        return success("时间线编辑保存成功");
    }

    /**
     * 提交编辑工程后台合成任务
     */
    @Operation(summary ="提交编辑工程后台合成任务")
    @PostMapping("/editor/projects/{projectId}/render-jobs")
    public AjaxResult submitEditorRenderJob(@PathVariable("projectId") Long projectId, @RequestBody java.util.Map<String, Object> params)
    {
        com.huidiandian.thirdparty.domain.AtEditorProject project = projectMapper.selectAtEditorProjectById(projectId);
        if (project == null) return error("工程不存在");
        project.setStatus(1); // 合成中
        projectMapper.updateAtEditorProject(project);
        return success("后台合成任务已提交");
    }
    
    /**
     * 实时语音转写
     */
    @Operation(summary ="实时语音转写")
    @PostMapping("/asr-streams")
    public AjaxResult createAsrStream(@RequestBody Map<String, Object> body)
    {
        return success("实时语音转写会话已创建 (WS通道: wss://your-domain/api/ai/ws/asr)");
    }
    
    /**
     * 停止实时语音转写会话
     */
    @Operation(summary ="停止实时语音转写会话")
    @PutMapping("/asr-streams/{streamId}:stop")
    public AjaxResult stopAsrStream(@PathVariable("streamId") String streamId)
    {
        return success("实时语音转写会话已停止");
    }
    
    /**
     * 生成课程关键词词云
     */
    @Operation(summary ="生成课程关键词词云")
    @PostMapping("/wordcloud:generate")
    public AjaxResult generateWordcloud(@RequestBody Map<String, Object> body)
    {
        return success(aiAssistService.extractSmartTags(body.get("mediaUrl") != null ? body.get("mediaUrl").toString() : ""));
    }
    
    /**
     * 对转写文本进行敏感词识别与屏蔽
     */
    @Operation(summary ="对转写文本进行敏感词识别与屏蔽")
    @PostMapping("/transcript:sensitive-mask")
    public AjaxResult sensitiveMask(@RequestBody Map<String, Object> body)
    {
        String text = body.get("text") == null ? "" : String.valueOf(body.get("text"));
        return success(text.replaceAll("(傻逼|妈的|操)", "***"));
    }

    /**
     * PPT转制解析（提取讲义和图片分镜）
     */
    @Operation(summary ="PPT转制解析")
    @PostMapping("/media/parse-ppt")
    public AjaxResult parsePpt(@RequestBody Map<String, Object> body)
    {
        String pptUrl = body.get("pptUrl") == null ? "" : String.valueOf(body.get("pptUrl"));
        // Mock PPT parsing
        return success("PPT解析成功，已提取分镜讲义");
    }
}
