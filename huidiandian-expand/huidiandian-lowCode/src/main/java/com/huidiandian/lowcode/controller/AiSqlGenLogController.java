package com.huidiandian.lowcode.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.lowcode.domain.AiSqlGenLog;
import com.huidiandian.lowcode.service.IAiSqlGenLogService;

/**
 * Golden SQL 生成日志查看入口（不含页面审核操作）。
 */
@RestController
@RequestMapping("/lowcode/aiSqlGenLog")
public class AiSqlGenLogController extends BaseController {

    @Autowired
    private IAiSqlGenLogService aiSqlGenLogService;

    /**
     * 分页查询 SQL 生成日志。
     */
    @PreAuthorize("@ss.hasPermi('lowcode:aiSqlGenLog:list')")
    @GetMapping("/list")
    public TableDataInfo list(AiSqlGenLog query) {
        startPage();
        List<AiSqlGenLog> rows = aiSqlGenLogService.selectReviewList(query);
        return getDataTable(rows);
    }
}
