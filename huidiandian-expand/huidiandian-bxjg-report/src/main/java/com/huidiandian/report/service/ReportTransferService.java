package com.huidiandian.report.service;

import jakarta.servlet.http.HttpServletResponse;

/**
 * 报送数据转移服务
 * <p>
 * 支持跨系统报送数据导出：无附件时输出 XML，有附件时输出 XML + 附件文件的 ZIP 包。
 * 导出文件格式与目录结构为后续跨系统导入预留。
 *
 * @author huidiandian
 */
public interface ReportTransferService {

    /**
     * 导出报送数据
     *
     * @param mainId   主表 lc_jcxxtbjd 记录 ID
     * @param response HTTP 响应
     */
    void exportReport(Long mainId, HttpServletResponse response);
}
