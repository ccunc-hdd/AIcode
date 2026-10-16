package com.huidiandian.teach.service;

import com.huidiandian.teach.domain.KcfpRecord;
import com.huidiandian.teach.domain.vo.ExamResultVO;
import com.huidiandian.teach.domain.vo.PaperAnswerVO;
import com.huidiandian.teach.domain.vo.PaperVO;

import java.util.List;

/**
 * 考试Service接口（取卷/交卷判分/考试记录）
 *
 * @author huidiandian
 */
public interface IExamService {

    /**
     * 根据试卷编号获取试卷全景（不含答案，供考生作答）
     *
     * @param paperId 试卷编号
     * @return 试卷全景
     */
    PaperVO getPaper(Long paperId);

    /**
     * 提交答卷并自动判分，回写考试记录 lc_kcfp
     *
     * @param answerVO 交卷请求
     * @return 判分结果
     */
    ExamResultVO submitPaper(PaperAnswerVO answerVO);

    /**
     * 查询考试记录列表
     *
     * @param query 查询条件（考场/考生姓名/考试状态）
     * @return 考试记录列表
     */
    List<KcfpRecord> selectKcfpList(KcfpRecord query);

    /**
     * 根据编号获取考试记录
     *
     * @param id 考试记录编号
     * @return 考试记录
     */
    KcfpRecord selectKcfpById(Long id);
}
