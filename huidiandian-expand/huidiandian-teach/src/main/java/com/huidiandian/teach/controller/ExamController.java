package com.huidiandian.teach.controller;

import com.huidiandian.common.annotation.Anonymous;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.teach.domain.KcfpRecord;
import com.huidiandian.teach.domain.vo.PaperAnswerVO;
import com.huidiandian.teach.service.IExamService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 考试Controller（考试闭环：取卷/交卷判分/考试记录）
 *
 * 数据源：随请求头 X-App-Id 切换应用库（lc_ 系列表）
 *
 * @author huidiandian
 */
@Anonymous
@RestController
@RequestMapping("/teach/exam")
public class ExamController extends BaseController {

    @Autowired
    private IExamService examService;

    /**
     * 获取试卷全景（考生作答，不含答案）
     */
    @GetMapping("/paper/{id}")
    public AjaxResult paperInfo(@PathVariable("id") Long id) {
        return success(examService.getPaper(id));
    }

    /**
     * 提交答卷并自动判分，回写考试记录
     */
    @PostMapping("/submit")
    public AjaxResult submit(@RequestBody PaperAnswerVO answerVO) {
        return success(examService.submitPaper(answerVO));
    }

    /**
     * 查询考试记录列表
     */
    @GetMapping("/records")
    public TableDataInfo records(KcfpRecord query) {
        startPage();
        return getDataTable(examService.selectKcfpList(query));
    }

    /**
     * 获取考试记录详情
     */
    @GetMapping("/record/{id}")
    public AjaxResult recordInfo(@PathVariable("id") Long id) {
        return success(examService.selectKcfpById(id));
    }
}
