package com.huidiandian.teach.mapper;

import java.util.Collection;
import java.util.List;

import com.huidiandian.teach.domain.WjstQuestion;
import org.apache.ibatis.annotations.Param;

/**
 * 试题Mapper接口
 *
 * @author huidiandian
 */
public interface WjstQuestionMapper {

    /**
     * 根据试题编号集合批量查询试题（未删除）
     *
     * @param ids 试题编号集合
     * @return 试题列表
     */
    public List<WjstQuestion> selectWjstQuestionByIds(@Param("ids") Collection<Long> ids);
}
