package com.huidiandian.teach.mapper;

import com.huidiandian.teach.domain.SjPaper;

/**
 * 试卷Mapper接口
 *
 * @author huidiandian
 */
public interface SjPaperMapper {

    /**
     * 根据编号查询试卷（未删除）
     *
     * @param id 试卷编号
     * @return 试卷
     */
    public SjPaper selectSjPaperById(Long id);
}
