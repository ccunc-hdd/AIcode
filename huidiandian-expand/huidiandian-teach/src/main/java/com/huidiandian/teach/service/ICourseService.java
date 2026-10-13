package com.huidiandian.teach.service;

import com.huidiandian.teach.domain.XxkcChapter;

import java.util.List;

/**
 * 课程Service接口
 *
 * @author huidiandian
 */
public interface ICourseService {

    /**
     * 根据课程编号获取章节目录
     *
     * @param courseId 课程编号
     * @return 章节列表（按排序升序）
     */
    List<XxkcChapter> selectChapters(Long courseId);
}
