package com.huidiandian.teach.service.impl;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.teach.domain.KcRoom;
import com.huidiandian.teach.domain.KcfpRecord;
import com.huidiandian.teach.domain.SjPaper;
import com.huidiandian.teach.domain.SjStage;
import com.huidiandian.teach.domain.WjstOption;
import com.huidiandian.teach.domain.WjstQuestion;
import com.huidiandian.teach.domain.vo.ExamResultVO;
import com.huidiandian.teach.domain.vo.PaperAnswerVO;
import com.huidiandian.teach.domain.vo.PaperVO;
import com.huidiandian.teach.mapper.KcRoomMapper;
import com.huidiandian.teach.mapper.KcfpRecordMapper;
import com.huidiandian.teach.mapper.SjPaperMapper;
import com.huidiandian.teach.mapper.SjStageMapper;
import com.huidiandian.teach.mapper.WjstOptionMapper;
import com.huidiandian.teach.mapper.WjstQuestionMapper;
import com.huidiandian.teach.service.IExamService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 考试Service业务层处理（取卷/交卷判分/考试记录）
 *
 * 试卷结构约定：lc_sj.big_questions 存大题结构JSON，形如
 * [{"stageId":123,"stageName":"单选题","sortOrder":1,"score":2,"questionIds":[1001,1002]}]
 * 解析失败时兜底读取 lc_sj_stage（paper_id 关联，无题目归属信息）。
 *
 * 判分约定：选择题/判断题优先取 lc_wjst_option.is_correct='1' 的选项标号，
 * 其次取 lc_wjst.answer_json；填空/简答按 answer_json 文本比较；简答/组合题不自动判分。
 *
 * @author huidiandian
 */
@Service
public class ExamServiceImpl implements IExamService {

    private static final Logger log = LoggerFactory.getLogger(ExamServiceImpl.class);

    /** 逻辑删除标识：已删除 */
    private static final String DEL_FLAG_DELETED = "2";

    @Autowired
    private SjPaperMapper sjPaperMapper;

    @Autowired
    private SjStageMapper sjStageMapper;

    @Autowired
    private WjstQuestionMapper wjstQuestionMapper;

    @Autowired
    private WjstOptionMapper wjstOptionMapper;

    @Autowired
    private KcfpRecordMapper kcfpRecordMapper;

    @Autowired
    private KcRoomMapper kcRoomMapper;

    @Override
    public PaperVO getPaper(Long paperId) {
        PaperContext context = loadPaperContext(paperId);
        return toPaperVO(context);
    }

    @Override
    public ExamResultVO submitPaper(PaperAnswerVO answerVO) {
        if (answerVO == null || answerVO.getPaperId() == null) {
            throw new ServiceException("试卷编号不能为空");
        }
        PaperContext context = loadPaperContext(answerVO.getPaperId());

        // 学生答案：试题ID -> 作答内容
        Map<Long, String> studentAnswers = new HashMap<>();
        if (answerVO.getItems() != null) {
            for (PaperAnswerVO.Item item : answerVO.getItems()) {
                if (item != null && item.getQuestionId() != null) {
                    studentAnswers.put(item.getQuestionId(), item.getAnswer());
                }
            }
        }

        // 逐题判分
        ExamResultVO result = new ExamResultVO();
        BigDecimal totalScore = BigDecimal.ZERO;
        for (StagePart part : context.stages) {
            for (QPart qPart : part.questions) {
                BigDecimal questionScore = resolveQuestionScore(qPart.question, part.score);
                ExamResultVO.Item item = gradeQuestion(qPart, studentAnswers.get(qPart.question.getId()), questionScore);
                result.getItems().add(item);
                totalScore = totalScore.add(item.getScore());
            }
        }
        totalScore = totalScore.setScale(2, RoundingMode.HALF_UP);

        // 满分：试卷配置总分，缺省为各题分值之和
        BigDecimal fullScore = context.paper.getTotalScore();
        if (fullScore == null) {
            fullScore = totalScore;
        }

        // 及格线：优先取考场 lc_kc.pass_score，缺省为满分的60%
        KcRoom room = selectRoom(answerVO.getExamRoomId());
        BigDecimal passScore = room != null ? room.getPassScore() : null;
        if (passScore == null) {
            passScore = fullScore.multiply(new BigDecimal("0.6")).setScale(2, RoundingMode.HALF_UP);
        }
        String isPass = totalScore.compareTo(passScore) >= 0 ? "1" : "0";

        // 回写考试记录（同考场+同考生视为同一次考试，存在则更新）
        KcfpRecord record = saveExamRecord(answerVO, room, totalScore, isPass);

        result.setRecordId(record.getId());
        result.setScore(totalScore);
        result.setTotalScore(fullScore);
        result.setPassScore(passScore);
        result.setIsPass(isPass);
        result.setExamStatus(record.getExamStatus());
        return result;
    }

    @Override
    public List<KcfpRecord> selectKcfpList(KcfpRecord query) {
        KcfpRecord condition = query == null ? new KcfpRecord() : query;
        return kcfpRecordMapper.selectKcfpList(condition);
    }

    @Override
    public KcfpRecord selectKcfpById(Long id) {
        return kcfpRecordMapper.selectKcfpById(id);
    }

    /**
     * 加载试卷结构（试卷 + 大题 + 试题 + 选项，含答案信息，供服务端内部使用）
     */
    private PaperContext loadPaperContext(Long paperId) {
        if (paperId == null) {
            throw new ServiceException("试卷编号不能为空");
        }
        SjPaper paper = sjPaperMapper.selectSjPaperById(paperId);
        if (paper == null || DEL_FLAG_DELETED.equals(paper.getDelFlag())) {
            throw new ServiceException("试卷不存在或已删除");
        }

        List<StagePart> stages = new ArrayList<>();
        List<StageDef> stageDefs = parseStageDefs(paper.getBigQuestions());
        if (!stageDefs.isEmpty()) {
            for (StageDef def : stageDefs) {
                StagePart part = new StagePart();
                part.stageId = def.stageId;
                part.stageName = def.stageName;
                part.sortOrder = def.sortOrder;
                part.score = def.score;
                part.description = def.description;
                part.questionIds = def.questionIds;
                stages.add(part);
            }
        } else {
            // 兜底：big_questions 无有效结构时取 lc_sj_stage 大题骨架
            List<SjStage> stageRows = sjStageMapper.selectSjStageByPaperId(paperId);
            for (SjStage row : stageRows) {
                StagePart part = new StagePart();
                part.stageId = row.getId();
                part.stageName = row.getStageName();
                part.sortOrder = row.getSortOrder();
                part.score = row.getScore();
                part.description = row.getDescription();
                stages.add(part);
            }
        }

        // 收集题目ID并批量加载试题、选项
        Set<Long> questionIds = new LinkedHashSet<>();
        for (StagePart part : stages) {
            questionIds.addAll(part.questionIds);
        }
        Map<Long, WjstQuestion> questionMap = new HashMap<>();
        Map<Long, List<WjstOption>> optionMap = new HashMap<>();
        if (!questionIds.isEmpty()) {
            List<WjstQuestion> questions = wjstQuestionMapper.selectWjstQuestionByIds(questionIds);
            for (WjstQuestion question : questions) {
                questionMap.put(question.getId(), question);
            }
            List<WjstOption> options = wjstOptionMapper.selectWjstOptionByQuestionIds(questionIds);
            for (WjstOption option : options) {
                optionMap.computeIfAbsent(option.getQuestionId(), k -> new ArrayList<>()).add(option);
            }
        }
        for (StagePart part : stages) {
            for (Long qid : part.questionIds) {
                WjstQuestion question = questionMap.get(qid);
                if (question == null) {
                    continue;
                }
                QPart qPart = new QPart();
                qPart.question = question;
                qPart.options = optionMap.getOrDefault(qid, new ArrayList<>());
                part.questions.add(qPart);
            }
        }

        PaperContext context = new PaperContext();
        context.paper = paper;
        context.stages = stages;
        return context;
    }

    /**
     * 解析大题结构JSON
     */
    private List<StageDef> parseStageDefs(String raw) {
        List<StageDef> list = new ArrayList<>();
        if (StringUtils.isBlank(raw)) {
            return list;
        }
        String text = raw.trim();
        if (!(text.startsWith("[") || text.startsWith("{"))) {
            return list;
        }
        JSONArray array;
        try {
            Object parsed = JSON.parse(text);
            if (parsed instanceof JSONArray) {
                array = (JSONArray) parsed;
            } else if (parsed instanceof JSONObject) {
                array = ((JSONObject) parsed).getJSONArray("stages");
            } else {
                return list;
            }
        } catch (Exception e) {
            log.warn("试卷大题信息解析失败，将兜底读取 lc_sj_stage。raw={}", StringUtils.substring(text, 0, 200));
            return list;
        }
        if (array == null) {
            return list;
        }
        for (Object obj : array) {
            if (!(obj instanceof JSONObject)) {
                continue;
            }
            JSONObject node = (JSONObject) obj;
            StageDef def = new StageDef();
            def.stageId = toLong(node.get("stageId"));
            def.stageName = node.getString("stageName");
            def.sortOrder = node.getInteger("sortOrder");
            def.score = node.getBigDecimal("score");
            def.description = node.getString("description");
            Object questionIds = node.get("questionIds");
            if (questionIds instanceof JSONArray) {
                for (Object qid : (JSONArray) questionIds) {
                    Long value = toLong(qid);
                    if (value != null) {
                        def.questionIds.add(value);
                    }
                }
            } else if (questionIds != null) {
                for (String segment : String.valueOf(questionIds).split("[,，]")) {
                    String value = segment.trim();
                    if (!value.isEmpty()) {
                        try {
                            def.questionIds.add(Long.valueOf(value));
                        } catch (NumberFormatException ignored) {
                            // 忽略非法题目ID
                        }
                    }
                }
            }
            list.add(def);
        }
        return list;
    }

    /**
     * 组装考生端试卷全景（脱敏：不含答案）
     */
    private PaperVO toPaperVO(PaperContext context) {
        PaperVO vo = new PaperVO();
        vo.setId(context.paper.getId());
        vo.setName(context.paper.getName());
        vo.setDuration(context.paper.getDuration());
        vo.setTotalScore(context.paper.getTotalScore());
        vo.setQuestionCount(context.paper.getQuestionCount());
        vo.setDescription(context.paper.getDescription());
        List<PaperVO.Stage> stageVos = new ArrayList<>();
        for (StagePart part : context.stages) {
            PaperVO.Stage stageVo = new PaperVO.Stage();
            stageVo.setStageId(part.stageId);
            stageVo.setStageName(part.stageName);
            stageVo.setSortOrder(part.sortOrder);
            stageVo.setScore(part.score);
            stageVo.setDescription(part.description);
            List<PaperVO.Question> questionVos = new ArrayList<>();
            for (QPart qPart : part.questions) {
                WjstQuestion question = qPart.question;
                PaperVO.Question questionVo = new PaperVO.Question();
                questionVo.setId(question.getId());
                questionVo.setName(question.getName());
                questionVo.setQuestionType(question.getQuestionType());
                questionVo.setScore(question.getScore());
                questionVo.setDisplayType(question.getDisplayType());
                questionVo.setHint(question.getHint());
                questionVo.setIsRequired(question.getIsRequired());
                questionVo.setMultiLimit(question.getMultiLimit());
                questionVo.setRichContent(question.getRichContent());
                questionVo.setAnnex(question.getAnnex());
                List<PaperVO.Option> optionVos = new ArrayList<>();
                for (WjstOption option : qPart.options) {
                    PaperVO.Option optionVo = new PaperVO.Option();
                    optionVo.setOptionLabel(option.getOptionLabel());
                    optionVo.setOptionContent(option.getOptionContent());
                    optionVo.setSortOrder(option.getSortOrder());
                    optionVos.add(optionVo);
                }
                questionVo.setOptions(optionVos);
                questionVos.add(questionVo);
            }
            stageVo.setQuestions(questionVos);
            stageVos.add(stageVo);
        }
        vo.setStages(stageVos);
        return vo;
    }

    /**
     * 单题判分
     */
    private ExamResultVO.Item gradeQuestion(QPart qPart, String studentAnswer, BigDecimal questionScore) {
        WjstQuestion question = qPart.question;
        String questionType = question.getQuestionType() == null ? "" : question.getQuestionType();

        // 标准答案：选项表优先，其次 answer_json
        List<String> rightAnswers = new ArrayList<>();
        boolean choiceQuestion = questionType.contains("选择") || questionType.contains("单选")
                || questionType.contains("多选") || questionType.contains("判断");
        List<WjstOption> correctOptions = new ArrayList<>();
        for (WjstOption option : qPart.options) {
            if ("1".equals(option.getIsCorrect())) {
                correctOptions.add(option);
            }
        }
        correctOptions.sort(Comparator.comparing(WjstOption::getSortOrder, Comparator.nullsLast(Comparator.naturalOrder())));
        if (choiceQuestion && !correctOptions.isEmpty()) {
            for (WjstOption option : correctOptions) {
                if (StringUtils.isNotBlank(option.getOptionLabel())) {
                    rightAnswers.add(option.getOptionLabel().trim());
                }
            }
        } else {
            rightAnswers = parseAnswerList(question.getAnswerJson());
        }

        ExamResultVO.Item item = new ExamResultVO.Item();
        item.setQuestionId(question.getId());
        item.setRightAnswer(String.join(",", rightAnswers));

        // 简答/组合题不自动判分，标记待批阅
        if (questionType.contains("简答") || questionType.contains("组合")) {
            item.setResult("待批阅");
            item.setScore(BigDecimal.ZERO);
            return item;
        }
        // 无标准答案不判分
        if (rightAnswers.isEmpty()) {
            item.setResult("待批阅");
            item.setScore(BigDecimal.ZERO);
            return item;
        }
        List<String> studentAnswers = parseAnswerList(studentAnswer);
        boolean correct = answersEqual(rightAnswers, studentAnswers);
        item.setResult(correct ? "正确" : "错误");
        item.setScore(correct ? questionScore : BigDecimal.ZERO);
        return item;
    }

    /**
     * 每题分值：试题分值优先，其次大题每题分值
     */
    private BigDecimal resolveQuestionScore(WjstQuestion question, BigDecimal stageScore) {
        if (question.getScore() != null) {
            return question.getScore();
        }
        return stageScore != null ? stageScore : BigDecimal.ZERO;
    }

    /**
     * 答案解析：支持 JSON 数组、JSON 对象与逗号/分号分隔文本
     */
    private List<String> parseAnswerList(String raw) {
        List<String> list = new ArrayList<>();
        if (StringUtils.isBlank(raw)) {
            return list;
        }
        String text = raw.trim();
        if (text.startsWith("[") || text.startsWith("{")) {
            try {
                Object parsed = JSON.parse(text);
                if (parsed instanceof JSONArray) {
                    for (Object obj : (JSONArray) parsed) {
                        addAnswer(list, obj);
                    }
                    return list;
                }
                if (parsed instanceof JSONObject) {
                    JSONObject node = (JSONObject) parsed;
                    for (String key : new String[]{"value", "answer", "label", "content"}) {
                        if (node.containsKey(key)) {
                            addAnswer(list, node.get(key));
                            break;
                        }
                    }
                    return list;
                }
            } catch (Exception ignored) {
                // 非合法JSON，按分隔符处理
            }
        }
        for (String segment : text.split("[,，;；|]")) {
            String value = segment.trim();
            if (!value.isEmpty()) {
                list.add(value);
            }
        }
        return list;
    }

    private void addAnswer(List<String> list, Object obj) {
        if (obj == null) {
            return;
        }
        String value;
        if (obj instanceof JSONObject) {
            JSONObject node = (JSONObject) obj;
            value = node.getString("value");
            if (StringUtils.isBlank(value)) {
                value = node.getString("answer");
            }
            if (StringUtils.isBlank(value)) {
                value = node.getString("label");
            }
            if (StringUtils.isBlank(value)) {
                value = node.getString("content");
            }
        } else {
            value = String.valueOf(obj);
        }
        if (StringUtils.isNotBlank(value)) {
            list.add(value.trim());
        }
    }

    /**
     * 答案集合比较（忽略顺序与大小写）
     */
    private boolean answersEqual(List<String> rightAnswers, List<String> studentAnswers) {
        if (rightAnswers.size() != studentAnswers.size()) {
            return false;
        }
        return normalize(rightAnswers).equals(normalize(studentAnswers));
    }

    private List<String> normalize(List<String> answers) {
        List<String> normalized = new ArrayList<>();
        for (String answer : answers) {
            normalized.add(answer.trim().toLowerCase(Locale.ROOT));
        }
        normalized.sort(Comparator.naturalOrder());
        return normalized;
    }

    /**
     * 查询考场（取考场名称与及格线）
     */
    private KcRoom selectRoom(Long examRoomId) {
        if (examRoomId == null) {
            return null;
        }
        KcRoom room = kcRoomMapper.selectKcRoomById(examRoomId);
        if (room == null || DEL_FLAG_DELETED.equals(room.getDelFlag())) {
            return null;
        }
        return room;
    }

    /**
     * 回写考试记录：同考场+同考生已存在记录则更新，否则新增
     */
    private KcfpRecord saveExamRecord(PaperAnswerVO answerVO, KcRoom room, BigDecimal score, String isPass) {
        String examineeName = resolveExamineeName(answerVO);
        Date now = new Date();

        KcfpRecord record = new KcfpRecord();
        record.setExamRoomId(answerVO.getExamRoomId());
        record.setExamRoomName(room != null ? room.getRoomName() : null);
        record.setExamineeName(examineeName);
        record.setExamineeDept(answerVO.getExamineeDept());
        record.setCourseNo(answerVO.getCourseNo());
        record.setProjectNo(answerVO.getProjectNo());
        record.setStartTime(answerVO.getStartTime());
        record.setEndTime(now);
        record.setScore(score);
        record.setIsPass(isPass);
        record.setExamStatus("已考试");
        record.setDelFlag("0");
        record.setUpdateTime(now);

        KcfpRecord existing = null;
        if (answerVO.getExamRoomId() != null && StringUtils.isNotBlank(examineeName)) {
            existing = kcfpRecordMapper.selectKcfpByRoomAndExaminee(answerVO.getExamRoomId(), examineeName);
        }
        if (existing != null) {
            record.setId(existing.getId());
            record.setUserId(existing.getUserId());
            record.setCreateTime(existing.getCreateTime());
            kcfpRecordMapper.updateKcfp(record);
        } else {
            Long userId = SecurityUtils.getUserId();
            if (userId != null && userId > 0) {
                record.setUserId(userId);
            }
            record.setCreateTime(now);
            record.setId(IdUtils.getSnowflakeId());
            kcfpRecordMapper.insertKcfp(record);
        }
        return record;
    }

    /**
     * 考生姓名：请求优先，缺省取登录用户（匿名返回"游客"）
     */
    private String resolveExamineeName(PaperAnswerVO answerVO) {
        if (StringUtils.isNotBlank(answerVO.getExamineeName())) {
            return answerVO.getExamineeName().trim();
        }
        return SecurityUtils.getUsername();
    }

    private Long toLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        try {
            return Long.valueOf(String.valueOf(value).trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 试卷结构上下文（服务端内部使用）
     */
    private static class PaperContext {
        SjPaper paper;
        List<StagePart> stages = new ArrayList<>();
    }

    /**
     * 大题解析定义
     */
    private static class StageDef {
        Long stageId;
        String stageName;
        Integer sortOrder;
        BigDecimal score;
        String description;
        List<Long> questionIds = new ArrayList<>();
    }

    /**
     * 大题（含试题）
     */
    private static class StagePart {
        Long stageId;
        String stageName;
        Integer sortOrder;
        BigDecimal score;
        String description;
        List<Long> questionIds = new ArrayList<>();
        List<QPart> questions = new ArrayList<>();
    }

    /**
     * 试题（含选项）
     */
    private static class QPart {
        WjstQuestion question;
        List<WjstOption> options = new ArrayList<>();
    }
}
