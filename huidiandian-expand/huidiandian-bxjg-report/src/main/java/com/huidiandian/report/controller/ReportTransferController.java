package com.huidiandian.report.controller;

import com.huidiandian.common.annotation.Anonymous;
import com.huidiandian.common.annotation.RateLimiter;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.enums.LimitType;
import com.huidiandian.report.service.ReportImportService;
import com.huidiandian.report.service.ReportTransferService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 报送数据转移接口
 * <p>
 * 跨系统报送数据导出：无附件时返回 XML，有附件时返回 XML + 附件文件的 ZIP；
 * 本系统接收导入：其他系统导出的 XML/ZIP 在此导入，并支持报送记录级联删除。
 *
 * @author huidiandian
 */
@RateLimiter(time = 60, count = 120, limitType = LimitType.IP)
@RestController
@RequestMapping("/lowCode/report")
public class ReportTransferController {

    @Autowired
    private ReportTransferService reportTransferService;

    @Autowired
    private ReportImportService reportImportService;

    /**
     * 导出报送数据
     *
     * @param mainId   主表 lc_jcxxtbjd 记录 ID
     * @param response HTTP 响应
     */
    @Anonymous
    @GetMapping("/export/{mainId}")
    public void export(@PathVariable("mainId") Long mainId, HttpServletResponse response) {
        reportTransferService.exportReport(mainId, response);
    }

    /**
     * 导入报送数据（其他系统导出的 XML/ZIP 文件）
     *
     * @param file             上报的 XML/ZIP 文件
     * @param sourceSystemCode 来源子系统唯一编码（可选，未传时默认取用户名 admin005 的用户 id，用于 ID 映射与幂等控制）
     * @param importBatchNo    导入批次号（必填，同一批次可追溯）
     * @return 导入结果摘要（机构、年度、类型、行数、附件数、新增/更新行数）
     */
    @PostMapping("/import")
    public AjaxResult importReport(@RequestParam("file") MultipartFile file,
            @RequestParam(value = "sourceSystemCode", required = false) String sourceSystemCode,
            @RequestParam("importBatchNo") String importBatchNo) {
        ReportImportService.ImportResult result = reportImportService.importReport(file, sourceSystemCode, importBatchNo);
        return AjaxResult.success(result);
    }

    /**
     * 级联删除报送记录（主表 + 子表 + 中间表关系 + 附件解绑）
     *
     * @param mainIds 主表 lc_jcxxtbjd 记录 ID 列表（逗号分隔）
     * @return 删除的主表记录数
     */
    @DeleteMapping("/delete/{mainIds}")
    public AjaxResult deleteReport(@PathVariable("mainIds") List<Long> mainIds) {
        int rows = reportImportService.deleteReport(mainIds);
        return AjaxResult.success("删除成功", rows);
    }
}
