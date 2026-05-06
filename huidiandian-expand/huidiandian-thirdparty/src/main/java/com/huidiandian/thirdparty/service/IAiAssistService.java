package com.huidiandian.thirdparty.service;

/**
 * AI 教学辅助 Service
 * 
 * @author huidiandian
 */
public interface IAiAssistService {

    /**
     * 针对知识图谱进行提问
     * 
     * @param graphId 图谱ID
     * @param question 问题内容
     * @return AI回复
     */
    public String askGraph(Long graphId, String question);

    /**
     * 针对课程内容进行提问
     * 
     * @param courseId 课程ID
     * @param question 问题内容
     * @return AI回复
     */
    public String askCourse(Long courseId, String question);

    /**
     * 根据节点内容自动生成教案
     * 
     * @param nodeId 知识节点ID
     * @return 建议教案内容
     */
    public String generateLessonPlan(Long nodeId);

    /**
     * 根据知识点智能出题
     * 
     * @param nodeId 知识点ID
     * @param count 题目数量
     * @return 题目 JSON
     */
    public String generateExercise(Long nodeId, Integer count);

    /**
     * 语音转写翻译
     * 
     * @param audioUrl 音频资源URL
     * @return 转写与翻译结果
     */
    public String voiceToTextTranslate(String audioUrl);

    /**
     * 智能标签提取
     * 
     * @param mediaUrl 媒体资源URL
     * @return 智能标签列表
     */
    public String extractSmartTags(String mediaUrl);

    /**
     * 视频知识点标注
     * 
     * @param videoUrl 视频URL
     * @return 知识点标注信息时间轴
     */
    public String annotateVideoKnowledge(String videoUrl);

    /**
     * 智能剪切视频（根据无声片段或选中片段剪切）
     * 
     * @param videoUrl 视频URL
     * @param rules 剪切规则
     * @return 剪切后生成的视频任务或URL
     */
    public String smartCutVideo(String videoUrl, String rules);

    /**
     * 智能生成字幕
     * 
     * @param videoUrl 视频URL
     * @return 带有时间戳的字幕文件或JSON
     */
    public String generateSmartSubtitles(String videoUrl);
}
