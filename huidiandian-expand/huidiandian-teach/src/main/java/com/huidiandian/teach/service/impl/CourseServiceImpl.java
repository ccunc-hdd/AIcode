package com.huidiandian.teach.service.impl;

import com.huidiandian.teach.domain.XxkcChapter;
import com.huidiandian.teach.mapper.XxkcChapterMapper;
import com.huidiandian.teach.service.ICourseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 课程Service业务层处理
 *
 * @author huidiandian
 */
@Service
public class CourseServiceImpl implements ICourseService {

    @Autowired
    private XxkcChapterMapper xxkcChapterMapper;

    @Override
    public List<XxkcChapter> selectChapters(Long courseId) {
        if (courseId == null) {
            return new ArrayList<>();
        }
        return xxkcChapterMapper.selectXxkcChapterByCourseId(courseId);
    }
}
