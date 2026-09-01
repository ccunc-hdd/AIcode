package com.huidiandian.report.importengine;

import lombok.Data;
import lombok.Getter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 跨系统导入 ID 映射记录（sys_import_id_mapping）
 * <p>
 * 同一来源系统 + 同一源表 + 同一源记录 ID 唯一映射到一个汇总平台雪花 ID，
 * 保证重复导入幂等复用（映射存在则 UPDATE 覆盖，不存在则生成新 ID 后 INSERT）。
 *
 * @author huidiandian
 */
@Data
public class SysImportIdMapping implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 来源子系统唯一编码（未传时默认 admin005 用户 id） */
    private String sourceSystemCode;

    /** 源表名（附件映射时为 sys_file） */
    private String sourceTable;

    /** 源记录 ID */
    private Long sourceOldId;

    /** 映射生成的目标（汇总平台）记录 ID */
    private Long targetNewId;

    /** 导入批次号 */
    private String importBatchNo;

}
