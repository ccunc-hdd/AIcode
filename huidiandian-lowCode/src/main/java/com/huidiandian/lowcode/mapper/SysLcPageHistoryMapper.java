package com.huidiandian.lowcode.mapper;

import com.huidiandian.lowcode.domain.SysLcPageHistory;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 低代码页面历史记录 Mapper 接口
 */
@Mapper
public interface SysLcPageHistoryMapper {

    /**
     * 插入页面历史记录
     *
     * @param sysLcPageHistory 页面历史记录
     * @return 结果
     */
    int insertSysLcPageHistory(SysLcPageHistory sysLcPageHistory);

    /**
     * 根据页面 ID 查询历史记录列表（按创建时间倒序排）
     *
     * @param pageId 页面ID
     * @return 页面历史记录集合
     */
    List<SysLcPageHistory> selectByPageId(Long pageId);
}
