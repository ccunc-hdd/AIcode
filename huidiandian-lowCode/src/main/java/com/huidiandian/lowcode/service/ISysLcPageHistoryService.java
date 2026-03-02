package com.huidiandian.lowcode.service;

import com.huidiandian.lowcode.domain.SysLcPageHistory;
import java.util.List;

/**
 * 低代码页面历史记录服务接口
 */
public interface ISysLcPageHistoryService {

    /**
     * 根据页面 ID 获取历史记录列表
     * 
     * @param pageId 页面ID
     * @return 历史记录集合
     */
    List<SysLcPageHistory> getHistoryListByPageId(Long pageId);

    /**
     * 保存页面历史记录
     * 
     * @param history 历史记录信息
     * @return 结果
     */
    int saveHistory(SysLcPageHistory history);
}
