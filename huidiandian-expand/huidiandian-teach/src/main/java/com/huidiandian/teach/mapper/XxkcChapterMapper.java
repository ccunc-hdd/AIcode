package com.huidiandian.teach.mapper;

import java.util.List;

import com.huidiandian.teach.domain.XxkcChapter;

/**
 * 课程章节Mapper接口
 *
 * @author huidiandian
 */
public interface XxkcChapterMapper {

    /**
     * 根据课程编号查询章节列表（未删除，按排序升序）
     *
     * @param courseId 课程编号
     * @return 章节列表
     */
    public List<XxkcChapter> selectXxkcChapterByCourseId(Long courseId);
}
