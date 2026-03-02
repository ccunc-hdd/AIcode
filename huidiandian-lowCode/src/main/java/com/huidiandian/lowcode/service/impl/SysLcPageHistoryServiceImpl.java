package com.huidiandian.lowcode.service.impl;

import com.huidiandian.lowcode.domain.SysLcPageHistory;
import com.huidiandian.lowcode.mapper.SysLcPageHistoryMapper;
import com.huidiandian.lowcode.service.ISysLcPageHistoryService;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.Date;
import java.util.List;

/**
 * 低代码页面历史记录服务实现类
 */
@Service
public class SysLcPageHistoryServiceImpl implements ISysLcPageHistoryService {

    @Resource
    private SysLcPageHistoryMapper sysLcPageHistoryMapper;

    @Override
    public List<SysLcPageHistory> getHistoryListByPageId(Long pageId) {
        return sysLcPageHistoryMapper.selectByPageId(pageId);
    }

    @Override
    public int saveHistory(SysLcPageHistory history) {
        history.setCreateTime(new Date());
        return sysLcPageHistoryMapper.insertSysLcPageHistory(history);
    }
}
