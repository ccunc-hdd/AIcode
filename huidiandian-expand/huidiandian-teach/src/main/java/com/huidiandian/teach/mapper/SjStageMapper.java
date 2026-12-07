package com.huidiandian.teach.mapper;

import java.util.List;

import com.huidiandian.teach.domain.SjStage;

/**
 * 试卷大题Mapper接口
 *
 * @author huidiandian
 */
public interface SjStageMapper {

    /**
     * 根据试卷编号查询大题列表（未删除，按排序升序）
     *
     * @param paperId 试卷编号
     * @return 大题列表
     */
    public List<SjStage> selectSjStageByPaperId(Long paperId);
}
