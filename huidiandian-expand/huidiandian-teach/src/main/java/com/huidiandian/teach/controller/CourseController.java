package com.huidiandian.teach.controller;

import com.huidiandian.common.annotation.Anonymous;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.teach.service.ICourseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 课程Controller（课程后台功能）
 *
 * 数据源：随请求头 X-App-Id 切换应用库（lc_ 系列表）
 *
 * @author huidiandian
 */
@Anonymous
@RestController
@RequestMapping("/teach/course")
public class CourseController extends BaseController {

    @Autowired
    private ICourseService courseService;

    /**
     * 获取课程章节目录
     */
    @GetMapping("/chapters/{courseId}")
    public AjaxResult chapters(@PathVariable("courseId") Long courseId) {
        return success(courseService.selectChapters(courseId));
    }
}
