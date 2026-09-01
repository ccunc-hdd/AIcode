package com.huidiandian.report.service;

import java.util.List;

import org.springframework.web.multipart.MultipartFile;

/**
 * 报送数据接收服务
 * <p>
 * 支持跨系统报送数据导入（与 /lowCode/report/export 导出的 XML/ZIP 格式对应），
 * 以及报送记录的级联删除（主表 + 关联子表 + 附件关系）。
 *
 * @author huidiandian
 */
public interface ReportImportService {

    /**
     * 导入报送数据文件（XML 或 ZIP）
     * <p>
     * 全量 ID 映射 + 幂等：每行主键经 sys_import_id_mapping 映射为汇总平台雪花新 ID，
     * 映射已存在则复用 target_new_id 走 UPDATE 覆盖，不存在则生成新 ID 写入映射后 INSERT。
     *
     * @param file            上报的 XML/ZIP 文件
     * @param sourceSystemCode 来源子系统唯一编码（必填，幂等映射的唯一键之一）
     * @param importBatchNo    导入批次号（必填）
     * @return 导入结果摘要
     */
    ImportResult importReport(MultipartFile file, String sourceSystemCode, String importBatchNo);

    /**
     * 级联删除报送记录（主表 + 子表 + 中间表关系 + 附件解绑）
     *
     * @param mainIds 主表 lc_jcxxtbjd 记录 ID 列表
     * @return 删除的主表记录数
     */
    int deleteReport(List<Long> mainIds);

    /**
     * 导入结果摘要
     */
    class ImportResult {

        /** 机构名称 */
        private String jgmc;

        /** 报送年度 */
        private String reportyear;

        /** 报送类型 */
        private String infotype;

        /** 新生成的主表记录 ID */
        private Long mainId;

        /** 导入的数据行数（主表 + 子表） */
        private int rowCount;

        /** 导入的附件数 */
        private int attachmentCount;

        /** 来源子系统编码 */
        private String sourceSystemCode;

        /** 导入批次号 */
        private String importBatchNo;

        /** 新增行数（首次导入 INSERT） */
        private int insertCount;

        /** 更新行数（重复导入 UPDATE 覆盖） */
        private int updateCount;

        public String getJgmc() {
            return jgmc;
        }

        public void setJgmc(String jgmc) {
            this.jgmc = jgmc;
        }

        public String getReportyear() {
            return reportyear;
        }

        public void setReportyear(String reportyear) {
            this.reportyear = reportyear;
        }

        public String getInfotype() {
            return infotype;
        }

        public void setInfotype(String infotype) {
            this.infotype = infotype;
        }

        public Long getMainId() {
            return mainId;
        }

        public void setMainId(Long mainId) {
            this.mainId = mainId;
        }

        public int getRowCount() {
            return rowCount;
        }

        public void setRowCount(int rowCount) {
            this.rowCount = rowCount;
        }

        public int getAttachmentCount() {
            return attachmentCount;
        }

        public void setAttachmentCount(int attachmentCount) {
            this.attachmentCount = attachmentCount;
        }

        public String getSourceSystemCode() {
            return sourceSystemCode;
        }

        public void setSourceSystemCode(String sourceSystemCode) {
            this.sourceSystemCode = sourceSystemCode;
        }

        public String getImportBatchNo() {
            return importBatchNo;
        }

        public void setImportBatchNo(String importBatchNo) {
            this.importBatchNo = importBatchNo;
        }

        public int getInsertCount() {
            return insertCount;
        }

        public void setInsertCount(int insertCount) {
            this.insertCount = insertCount;
        }

        public int getUpdateCount() {
            return updateCount;
        }

        public void setUpdateCount(int updateCount) {
            this.updateCount = updateCount;
        }
    }
}
