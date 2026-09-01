package com.huidiandian.report.mapper;

import com.huidiandian.report.importengine.SysImportIdMapping;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 子系统导入 ID 映射 Mapper
 * <p>
 * 除映射表 CRUD 外，还包含导入完成后的外键完整性校验查询
 * （xxbsbh 外键 / sys_lc_data_relation main_id 引用完整性）。
 * <p>
 * 注意：必须位于 {@code com.huidiandian.**.mapper} 包内，ApplicationConfig 的
 * {@code @MapperScan("com.huidiandian.**.mapper")} 只扫描该包。
 *
 * @author huidiandian
 */
@Mapper
public interface SysImportIdMappingMapper {

    /**
     * 按唯一索引查询映射记录（幂等控制核心查询）
     *
     * @param sourceSystemCode 来源子系统编码
     * @param sourceTable      源表名
     * @param sourceOldId      源系统原始主键 id
     * @return 映射记录，不存在返回 null
     */
    SysImportIdMapping selectByUk(@Param("sourceSystemCode") String sourceSystemCode,
            @Param("sourceTable") String sourceTable, @Param("sourceOldId") Long sourceOldId);

    /**
     * 批量查询映射记录（按表 + ID 列表，减少单条查询次数）
     *
     * @param sourceSystemCode 来源子系统编码
     * @param sourceTable      源表名
     * @param sourceOldIds     源系统原始主键 id 列表
     * @return 映射记录列表
     */
    List<SysImportIdMapping> selectByTableAndIds(@Param("sourceSystemCode") String sourceSystemCode,
            @Param("sourceTable") String sourceTable, @Param("sourceOldIds") List<Long> sourceOldIds);

    /**
     * 忽略来源系统编码查询最新映射记录（兼容来源系统编码变化场景）
     * <p>
     * admin005 用户 id 可能被启动修正（子系统默认 id → 汇总平台雪花 id）或跨实例变化，
     * 导致历史映射的 source_system_code 与当前导入不一致；此时按 表+源id 忽略编码回查，
     * 命中多条时取最新一条（id 最大），保证中间表关系重建与幂等复用不受编码变化影响。
     *
     * @param sourceTable  源表名
     * @param sourceOldId  源系统原始主键 id
     * @return 最新映射记录，不存在返回 null
     */
    SysImportIdMapping selectLatestByTableAndOldId(@Param("sourceTable") String sourceTable,
            @Param("sourceOldId") Long sourceOldId);

    /**
     * 插入映射记录（依赖唯一索引 uk_src_sys_table_id 保证幂等）
     *
     * @param mapping 映射记录
     * @return 影响行数
     */
    int insertMapping(SysImportIdMapping mapping);

    /**
     * 按唯一索引删除映射记录（如附件文件映射指向的文件已被清理时，删除失效映射以便重新建立）
     *
     * @param sourceSystemCode 来源子系统编码
     * @param sourceTable      源表名
     * @param sourceOldId      源系统原始主键 id
     * @return 影响行数
     */
    int deleteByUk(@Param("sourceSystemCode") String sourceSystemCode,
            @Param("sourceTable") String sourceTable, @Param("sourceOldId") Long sourceOldId);

    /**
     * 按汇总平台目标 ID 批量删除映射记录（报送记录级联删除时同步清理，
     * 保证删除后重新导入同一文件按首次导入处理，而不是 UPDATE 已逻辑删除的记录）
     *
     * @param targetIds 汇总平台目标 ID 列表
     * @return 影响行数
     */
    int deleteByTargetIds(@Param("targetIds") List<Long> targetIds);

    /**
     * 校验指定子表的 xxbsbh 外键完整性（xxbsbh 指向的主表记录不存在即为脏数据）
     *
     * @param tableName 子表表名
     * @return 脏数据行列表（含 record_id、xxbsbh）
     */
    List<Map<String, Object>> selectInvalidXxbsbh(@Param("tableName") String tableName);

    /**
     * 校验 sys_lc_data_relation 的 main_id 引用完整性
     *
     * @param mainTable 中间表 main_table 指向的物理表名
     * @return 脏数据行列表（含 id、main_table、main_id、field_name、relate_table、relate_id）
     */
    List<Map<String, Object>> selectInvalidRelationMain(@Param("mainTable") String mainTable);

    /**
     * 校验 sys_lc_data_relation 的 relate_id 引用完整性
     *
     * @param relateTable 中间表 relate_table 指向的物理表名
     * @return 脏数据行列表
     */
    List<Map<String, Object>> selectInvalidRelationRelate(@Param("relateTable") String relateTable);
}
