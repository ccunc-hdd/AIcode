package com.huidiandian.teach.mapper;

import java.util.Collection;
import java.util.List;

import com.huidiandian.teach.domain.WjstOption;
import org.apache.ibatis.annotations.Param;

/**
 * 试题选项Mapper接口
 *
 * @author huidiandian
 */
public interface WjstOptionMapper {

    /**
     * 根据试题编号集合批量查询选项（未删除，按排序升序）
     *
     * @param questionIds 试题编号集合
     * @return 选项列表
     */
    public List<WjstOption> selectWjstOptionByQuestionIds(@Param("questionIds") Collection<Long> questionIds);
}
