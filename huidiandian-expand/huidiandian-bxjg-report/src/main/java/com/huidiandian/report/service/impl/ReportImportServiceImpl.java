package com.huidiandian.report.service.impl;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import com.huidiandian.report.importengine.SysImportIdMapping;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import com.huidiandian.common.config.Config;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.core.domain.entity.SysUser;
import com.huidiandian.common.core.text.Convert;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.file.FileUploadUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.common.utils.uuid.Snowflake;
import com.huidiandian.file.domain.SysFileEntity;
import com.huidiandian.file.mapper.SysFileMapper;
import com.huidiandian.file.service.ISysFileService;
import com.huidiandian.lowcode.constant.LowCodeConstants;
import com.huidiandian.lowcode.domain.SysLcDataRelation;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.mapper.SysLcDataMapper;
import com.huidiandian.lowcode.mapper.SysLcDataRelationMapper;
import com.huidiandian.lowcode.service.ISysLcDataService;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.huidiandian.report.config.ReportTypeConfig;
import com.huidiandian.report.mapper.SysImportIdMappingMapper;
import com.huidiandian.report.service.ReportImportService;
import com.huidiandian.system.mapper.SysUserMapper;

/**
 * 报送数据接收服务实现
 * <p>
 * 导入流程：解析 XML（或 ZIP 中的 data.xml）→ 校验报送类型与入参（sourceSystemCode / importBatchNo）→
 * 保存附件并建立文件 ID 映射 → 主表/子表逐行经 sys_import_id_mapping 做全量 ID 映射
 * （映射存在则复用 target_new_id 走 UPDATE 覆盖，不存在则雪花生成新 ID 并写入映射后 INSERT）→
 * 重建中间表关系（sys_lc_data_relation，先删后建保证重复导入幂等）→ 绑定附件关系。
 * 删除流程：按报送类型表配置递归级联逻辑删除主表、子表及附件关系，并同步清理 ID 映射记录。
 *
 * @author huidiandian
 */
@Service
public class ReportImportServiceImpl implements ReportImportService {

    private static final Logger log = LoggerFactory.getLogger(ReportImportServiceImpl.class);

    /** 主表名：信息报送进度 */
    private static final String MAIN_TABLE = "lc_jcxxtbjd";

    /** ZIP 内 XML 文件名 */
    private static final String ZIP_ENTRY_XML = "data.xml";

    /** ZIP 内附件目录 */
    private static final String ZIP_ENTRY_ATTACH_DIR = "attachments/";

    /** 导入时重建/忽略的字段：id 由系统重新生成（外键映射需要），update_time 由系统维护；其余字段存在值即原样导入 */
    private static final Set<String> SYSTEM_FIELDS = Set.of("id", "update_time");

    /** 附件文件 ID 映射在 sys_import_id_mapping 中的 source_table 标识（与业务表区分） */
    private static final String FILE_MAPPING_TABLE = "sys_file";

    /**
     * 跨表引用字段 → 引用目标源表：字段值存的是目标表记录 id（如 lc_jswcqk.xtjcxxbh = lc_xtjcxx 记录 id），
     * 导入时需经 sys_import_id_mapping 映射为目标表的新 id；引用目标通常不在本次 XML（跨报送类型引用），依赖历史映射。
     */
    private static final Map<String, String> REF_FIELD_SOURCE_TABLES = Map.of(
            "xtjcxxbh", "lc_xtjcxx",
            "xtgzjhxx", "lc_xtgzjh",
            "xtgzjhbh", "lc_xtgzjh");

    /** 默认来源系统用户名：系统启动时其用户 id 会被动态维护，需实时查询后作为 source_system_code */
    private static final String ADMIN_USER_NAME = "admin005";

    @Autowired
    private SysLcDataMapper sysLcDataMapper;

    @Autowired
    private SysLcDataRelationMapper sysLcDataRelationMapper;

    @Autowired
    private ISysLcDataService sysLcDataService;

    @Autowired
    private ISysLcModelService sysLcModelService;

    @Autowired
    private ISysFileService sysFileService;

    @Autowired
    private SysFileMapper sysFileMapper;

    @Autowired
    private SysImportIdMappingMapper importIdMappingMapper;

    @Autowired
    private SysUserMapper sysUserMapper;

    /** 汇总平台统一雪花 ID 生成器 workerId（由配置文件传入，多实例部署时各实例必须不同） */
    @Value("${huidiandian.import.snowflake.worker-id:1}")
    private long snowflakeWorkerId;

    private Snowflake snowflake;

    @PostConstruct
    public void initSnowflake() {
        this.snowflake = new Snowflake(snowflakeWorkerId, 1L);
    }

    // ==================== 导入 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ImportResult importReport(MultipartFile file, String sourceSystemCode, String importBatchNo) {
        // 入参校验：sourceSystemCode 未显式传入时，默认取用户名 admin005 的用户 id（系统启动时动态维护，必须实时查询）
        if (StringUtils.isEmpty(sourceSystemCode)) {
            sourceSystemCode = resolveDefaultSourceSystemCode();
        }
        if (StringUtils.isEmpty(importBatchNo)) {
            throw new ServiceException("importBatchNo（导入批次号）不能为空");
        }
        if (file == null || file.isEmpty()) {
            throw new ServiceException("请选择要导入的文件");
        }
        String originalName = file.getOriginalFilename();
        if (StringUtils.isEmpty(originalName)) {
            throw new ServiceException("文件名为空");
        }
        String lowerName = originalName.toLowerCase();
        ParsedReport parsed;
        try {
            if (lowerName.endsWith(".zip")) {
                parsed = parseZip(file.getBytes());
            } else if (lowerName.endsWith(".xml")) {
                parsed = parseXml(new String(file.getBytes(), StandardCharsets.UTF_8), Collections.emptyMap());
            } else {
                throw new ServiceException("仅支持导入 .xml 或 .zip 文件");
            }
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            log.error("解析报送导入文件失败, fileName: {}, error: {}", originalName, e.getMessage(), e);
            throw new ServiceException("解析报送文件失败: " + e.getMessage());
        }

        // 校验报送类型
        try {
            ReportTypeConfig.getByInfotype(parsed.infotype);
        } catch (Exception e) {
            throw new ServiceException("导入失败：" + e.getMessage());
        }
        List<Map<String, Object>> mainRows = parsed.tableRows.get(MAIN_TABLE);
        if (mainRows == null || mainRows.isEmpty()) {
            throw new ServiceException("导入文件缺少主表数据（lc_jcxxtbjd）");
        }
        Map<String, Object> mainRow = mainRows.get(0);

        String jgmc = strVal(mainRow.get("jgmc"));
        String reportyear = strVal(mainRow.get("reportyear"));
        String infotype = StringUtils.isNotEmpty(strVal(mainRow.get("infotype")))
                ? strVal(mainRow.get("infotype"))
                : parsed.infotype;
        if (StringUtils.isEmpty(reportyear)) {
            throw new ServiceException("导入数据缺少报送年度（reportyear）");
        }

        // 1. 先保存附件文件并建立 旧文件ID → 新文件ID 映射（行数据中的文件 ID 列表按此替换）
        Map<Long, Long> fileIdMapping = new HashMap<>();
        if (!parsed.attachments.isEmpty()) {
            for (AttachmentRow att : parsed.attachments) {
                String entry = findAttachmentEntry(att, parsed.attachmentFiles);
                if (entry == null) {
                    log.warn("导入报送数据时附件文件缺失或命名不匹配, table: {}, recordId: {}, field: {}, fileId: {}, 期望文件名: {}.{}",
                            att.table, att.recordId, att.field, att.fileId, att.fileId,
                            StringUtils.isEmpty(att.fileExt) ? "?" : att.fileExt);
                    continue;
                }
                // 扩展名兜底：XML 未声明扩展名时按 ZIP 内文件名提取
                if (StringUtils.isEmpty(att.fileExt)) {
                    att.fileExt = extractExt(entry);
                }
                Long newFileId = saveAttachmentFile(parsed.attachmentFiles.get(entry), att, sourceSystemCode,
                        importBatchNo);
                if (newFileId != null) {
                    fileIdMapping.put(att.fileId, newFileId);
                }
            }
        }

        // 1.5 附件元数据兜底：XML attachments 段缺失/字段不完整时，按模型配置的上传组件字段识别行内文件 ID 并保存
        supplementAttachments(parsed, fileIdMapping, sourceSystemCode, importBatchNo);

        // 上传字段与关联字段集合（按表名:字段名维度，附件补充完成后构建，供行内文件 ID 替换）
        Set<String> uploadFields = parsed.attachments.stream()
                .map(a -> a.table + ":" + a.field)
                .collect(Collectors.toSet());
        Set<String> relationFields = parsed.relations.stream()
                .map(r -> r.mainTable + ":" + r.field)
                .collect(Collectors.toSet());
        parsed.uploadFields = uploadFields;
        parsed.relationFields = relationFields;

        // 2. 主表写入：全量 ID 映射（映射存在 → 复用 target_new_id 走 UPDATE 覆盖；不存在 → 雪花生成 + 写映射 + INSERT）
        Map<String, Long> idMapping = new HashMap<>(); // "表名:旧ID" → 导入ID
        int insertCount = 0;
        int updateCount = 0;
        String oldMainId = strVal(mainRow.get("id"));
        MapEntry mainEntry = resolveMappedId(sourceSystemCode, importBatchNo, MAIN_TABLE, oldMainId);
        Long newMainId = mainEntry.targetId;
        if (StringUtils.isNotEmpty(oldMainId)) {
            idMapping.put(MAIN_TABLE + ":" + oldMainId, newMainId);
        }
        Map<String, Object> mainInsert = buildInsertRow(mainRow, MAIN_TABLE, newMainId, parsed, idMapping, fileIdMapping,
                sourceSystemCode);
        mainInsert.put("id", newMainId);
        // 数据中存在 create_time 则保留原值，缺失时补当前时间
        if (StringUtils.isEmpty(strVal(mainInsert.get("create_time")))) {
            mainInsert.put("create_time", DateUtils.getTime());
        }
        mainInsert.put("del_flag", "0");
        mainInsert.put("audit_status", "0");
        if (mainEntry.isNew) {
            sysLcDataMapper.insertData(MAIN_TABLE, mainInsert);
            insertCount++;
        } else {
            sysLcDataMapper.updateData(MAIN_TABLE, newMainId, mainInsert);
            updateCount++;
        }
        int rowCount = 1;

        // 3. 子表写入（按配置顺序：直接关联在前，中间表关联在后；同样全部经 ID 映射幂等写入）
        for (ReportTypeConfig.TableConfig tc : configTables(infotype)) {
            List<Map<String, Object>> rows = parsed.tableRows.get(tc.getTable());
            if (rows == null || rows.isEmpty()) {
                continue;
            }
            for (Map<String, Object> row : rows) {
                // 子表主键同样进入 sys_import_id_mapping（含 sys_lc_data_relation 引用的子表），绝不直接使用源 id
                String oldId = strVal(row.get("id"));
                MapEntry entry = resolveMappedId(sourceSystemCode, importBatchNo, tc.getTable(), oldId);
                Long newId = entry.targetId;
                if (StringUtils.isNotEmpty(oldId)) {
                    idMapping.put(tc.getTable() + ":" + oldId, newId);
                }
                // 构建插入行：xxbsbh 等直接外键由主表导入后的 ID 覆盖（不可传子表自身 newId）
                Map<String, Object> insertRow = buildInsertRow(row, tc.getTable(), newMainId, parsed, idMapping, fileIdMapping,
                        sourceSystemCode);
                insertRow.put("id", newId);
                // 数据中存在 create_time 则保留原值，缺失时补当前时间
                if (StringUtils.isEmpty(strVal(insertRow.get("create_time")))) {
                    insertRow.put("create_time", DateUtils.getTime());
                }
                insertRow.put("del_flag", "0");
                if (entry.isNew) {
                    sysLcDataMapper.insertData(tc.getTable(), insertRow);
                    insertCount++;
                } else {
                    sysLcDataMapper.updateData(tc.getTable(), newId, insertRow);
                    updateCount++;
                }
                rowCount++;
            }
        }

        // 4. 统一补写关联字段：父表行导入时子表映射尚未生成，行内关联字段延后重建，
        //    与中间表关系共用同一映射来源，保证行内字段值与关系完全一致
        updateRelationFields(parsed, idMapping, sourceSystemCode);

        // 5. 重建中间表关系（sys_lc_data_relation）
        rebuildRelations(parsed.relations, idMapping, sourceSystemCode);

        // 6. 绑定附件归属（业务表记录 → sys_file.record_id，不写中间表关系）
        int attachmentCount = bindAttachmentRelations(parsed.attachments, idMapping, fileIdMapping);

        ImportResult result = new ImportResult();
        result.setJgmc(jgmc);
        result.setReportyear(reportyear);
        result.setInfotype(infotype);
        result.setMainId(newMainId);
        result.setRowCount(rowCount);
        result.setAttachmentCount(attachmentCount);
        result.setSourceSystemCode(sourceSystemCode);
        result.setImportBatchNo(importBatchNo);
        result.setInsertCount(insertCount);
        result.setUpdateCount(updateCount);
        log.info("报送数据导入成功, 机构: {}, 年度: {}, 类型: {}, 系统: {}, 批次: {}, 行数: {}, 新增: {}, 更新: {}, 附件: {}",
                jgmc, reportyear, infotype, sourceSystemCode, importBatchNo, rowCount, insertCount, updateCount,
                attachmentCount);
        return result;
    }

    /**
     * 获取报送类型的表配置
     */
    private List<ReportTypeConfig.TableConfig> configTables(String infotype) {
        return ReportTypeConfig.getByInfotype(infotype).getTables();
    }

    /**
     * 默认来源系统编码：用户名 admin005 的用户 id（导出端统一将数据归属该用户，
     * 其 id 在系统启动时会被动态更新，因此必须实时查询而不能硬编码）
     */
    private String resolveDefaultSourceSystemCode() {
        SysUser adminUser = sysUserMapper.selectUserByUserName(ADMIN_USER_NAME);
        if (adminUser == null || adminUser.getId() == null) {
            throw new ServiceException("默认来源系统用户 " + ADMIN_USER_NAME + " 不存在，无法确定来源系统编码");
        }
        return String.valueOf(adminUser.getId());
    }

    /**
     * 解析导入记录 ID（幂等核心）：
     * 查询 sys_import_id_mapping —— 映射存在则复用 target_new_id（isNew=false，走 UPDATE 覆盖）；
     * 不存在则用汇总平台雪花算法生成 target_new_id 并写入映射（isNew=true，走 INSERT）。
     * 同一子系统 + 同一表 + 同一源 id 永远映射到同一个汇总 ID，重复导入不会重复新增。
     * 源 id 缺失/非数字时无法映射，直接生成新雪花 ID 按首次导入处理。
     */
    private MapEntry resolveMappedId(String sourceSystemCode, String importBatchNo, String tableName,
            String oldIdStr) {
        if (StringUtils.isEmpty(oldIdStr) || !StringUtils.isNumeric(oldIdStr.trim())) {
            return new MapEntry(snowflake.nextId(), true);
        }
        Long oldId = Long.parseLong(oldIdStr.trim());
        SysImportIdMapping mapping = selectMappedRecord(sourceSystemCode, tableName, oldId);
        if (mapping != null) {
            return new MapEntry(mapping.getTargetNewId(), false);
        }
        Long newId = snowflake.nextId();
        SysImportIdMapping insert = new SysImportIdMapping();
        insert.setSourceSystemCode(sourceSystemCode);
        insert.setSourceTable(tableName);
        insert.setSourceOldId(oldId);
        insert.setTargetNewId(newId);
        insert.setImportBatchNo(importBatchNo);
        try {
            importIdMappingMapper.insertMapping(insert);
        } catch (DuplicateKeyException e) {
            // 并发重复导入同一源数据：唯一索引 uk_src_sys_table_id 兜底，回查复用已存在的映射
            log.warn("映射唯一索引冲突，回查复用: system={}, table={}, oldId={}", sourceSystemCode, tableName, oldId);
            SysImportIdMapping exist = selectMappedRecord(sourceSystemCode, tableName, oldId);
            if (exist != null) {
                return new MapEntry(exist.getTargetNewId(), false);
            }
            throw e;
        }
        return new MapEntry(newId, true);
    }

    /**
     * 查询映射记录：优先按当前来源系统编码精确查询，查不到时忽略编码按 表+源id 查询最新映射
     * <p>
     * admin005 用户 id 可能被启动修正（子系统默认 id → 汇总平台雪花 id）或跨实例变化，
     * 导致历史映射的 source_system_code 与当前导入不一致，按编码查不到但映射表确有记录；
     * 忽略编码回查保证幂等复用与中间表关系重建不受编码变化影响。
     * 防御：查询结果 target_new_id 为 null（列映射异常等场景）时视为未命中，避免 null 值传播。
     */
    private SysImportIdMapping selectMappedRecord(String sourceSystemCode, String tableName, Long oldId) {
        SysImportIdMapping mapping = importIdMappingMapper.selectByUk(sourceSystemCode, tableName, oldId);
        if (mapping != null && mapping.getTargetNewId() != null) {
            return mapping;
        }
        SysImportIdMapping latest = importIdMappingMapper.selectLatestByTableAndOldId(tableName, oldId);
        if (latest != null && latest.getTargetNewId() != null) {
            return latest;
        }
        return null;
    }

    /**
     * 构建插入行：剔除重建字段（id/update_time）、外键/关联字段重建、上传字段文件 ID 映射；其余字段存在值即原样导入
     */
    private Map<String, Object> buildInsertRow(Map<String, Object> row, String tableName, Long newMainId,
            ParsedReport parsed, Map<String, Long> idMapping, Map<Long, Long> fileIdMapping, String sourceSystemCode) {
        Map<String, Object> data = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : row.entrySet()) {
            String key = entry.getKey();
            if (SYSTEM_FIELDS.contains(key)) {
                continue;
            }
            Object value = entry.getValue();
            // 直接关联外键：由主表导入后的 ID 覆盖（保留原 id 时即为原 id）
            if ("xxbsbh".equals(key)) {
                if (newMainId != null) {
                    data.put(key, newMainId);
                }
                continue;
            }
            // 跨表引用字段：值存的是目标表（lc_xtjcxx/lc_xtgzjh 等）记录 id，映射为目标表新 id（内存 + 映射表回查兜底）
            String refSourceTable = REF_FIELD_SOURCE_TABLES.get(key);
            if (refSourceTable != null) {
                data.put(key, mapRefFieldIds(value, refSourceTable, sourceSystemCode, idMapping));
                continue;
            }
            // 附件上传字段：值中旧文件 ID 替换为新文件 ID
            if (parsed.uploadFields.contains(tableName + ":" + key)) {
                data.put(key, mapFileIds(value, fileIdMapping));
                continue;
            }
            // 关联字段（ref_* / *_ids 等由中间表关系维护）：行导入完成后统一补写（updateRelationFields），
            // 此处不写原值——父表行导入时子表映射尚未生成，直接重建会丢失关联
            if (parsed.relationFields.contains(tableName + ":" + key)) {
                continue;
            }
            data.put(key, value);
        }
        return data;
    }

    /**
     * 跨表引用字段值映射：逗号分隔的目标表记录 id 逐个映射为新 id（内存映射 + sys_import_id_mapping 回查兜底）
     * <p>
     * 如 lc_jswcqk.xtjcxxbh 存 lc_xtjcxx 记录 id、lc_jswcqk.xtgzjhxx 存 lc_xtgzjh 记录 id；
     * 引用目标通常不在本次导入 XML（跨报送类型引用，如年度验收引用基础信息报送的 lc_xtjcxx），
     * 依赖历史导入生成的映射记录完成新旧 id 转换；映射缺失时保留原值并告警（不静默丢弃）。
     */
    private String mapRefFieldIds(Object value, String sourceTable, String sourceSystemCode,
            Map<String, Long> idMapping) {
        if (value == null) {
            return null;
        }
        String str = value.toString();
        if (StringUtils.isEmpty(str)) {
            return null;
        }
        List<String> newIds = new ArrayList<>();
        for (String part : str.split(",")) {
            String p = part.trim();
            if (StringUtils.isEmpty(p)) {
                continue;
            }
            if (!StringUtils.isNumeric(p)) {
                newIds.add(p);
                continue;
            }
            Long newId = lookupMappedId(idMapping, sourceSystemCode, sourceTable, Long.parseLong(p));
            if (newId != null) {
                newIds.add(String.valueOf(newId));
            } else {
                log.warn("跨表引用字段映射缺失，保留原值: {} 记录(id={}) 内存映射与映射表均无对应记录", sourceTable, p);
                newIds.add(p);
            }
        }
        return newIds.isEmpty() ? null : String.join(",", newIds);
    }

    /**
     * 旧文件 ID 列表 → 新文件 ID 列表
     * <p>
     * 映射缺失的文件 ID 保留原值并告警（附件为报送数据的一部分，不静默丢弃）；
     * 非数字值（兼容路径等历史数据）原样保留。
     */
    private String mapFileIds(Object value, Map<Long, Long> fileIdMapping) {
        if (value == null) {
            return null;
        }
        String str = value.toString();
        if (StringUtils.isEmpty(str)) {
            return null;
        }
        List<String> newIds = new ArrayList<>();
        for (String part : str.split(",")) {
            String p = part.trim();
            if (StringUtils.isEmpty(p)) {
                continue;
            }
            if (!StringUtils.isNumeric(p)) {
                newIds.add(p);
                continue;
            }
            Long newId = fileIdMapping == null ? null : fileIdMapping.get(Long.parseLong(p));
            if (newId != null) {
                newIds.add(String.valueOf(newId));
            } else {
                log.warn("附件文件 ID 映射缺失，保留原值: {}", p);
                newIds.add(p);
            }
        }
        return newIds.isEmpty() ? null : String.join(",", newIds);
    }

    /**
     * 附件元数据兜底补充：XML attachments 段缺失或字段不完整时，
     * 按模型配置的上传组件字段遍历行数据，识别行内文件 ID 并尝试在 ZIP 附件中匹配保存，
     * 保证附件字段值替换与绑定关系不依赖 XML 附件元数据完整性。
     */
    private void supplementAttachments(ParsedReport parsed, Map<Long, Long> fileIdMapping,
            String sourceSystemCode, String importBatchNo) {
        if (parsed.attachmentFiles == null || parsed.attachmentFiles.isEmpty()) {
            return;
        }
        // 已有附件元数据的 表:字段 组合，跳过避免重复保存
        Set<String> known = parsed.attachments.stream()
                .map(a -> a.table + ":" + a.field)
                .collect(Collectors.toSet());
        for (Map.Entry<String, List<Map<String, Object>>> tableEntry : parsed.tableRows.entrySet()) {
            String tableName = tableEntry.getKey();
            List<String> modelUploadFields;
            try {
                modelUploadFields = getUploadFieldsByModel(tableName);
            } catch (Exception e) {
                log.warn("查询模型上传字段失败, table: {}, error: {}", tableName, e.getMessage());
                continue;
            }
            for (String field : modelUploadFields) {
                if (known.contains(tableName + ":" + field)) {
                    continue;
                }
                for (Map<String, Object> row : tableEntry.getValue()) {
                    Object val = row.get(field);
                    if (val == null || StringUtils.isEmpty(val.toString())) {
                        continue;
                    }
                    for (String part : val.toString().split(",")) {
                        Long fileId = toLong(part);
                        if (fileId == null || fileIdMapping.containsKey(fileId)) {
                            continue;
                        }
                        AttachmentRow att = new AttachmentRow();
                        att.table = tableName;
                        att.recordId = strVal(row.get("id"));
                        att.field = field;
                        att.fileId = fileId;
                        String entry = findAttachmentEntry(att, parsed.attachmentFiles);
                        if (entry == null) {
                            log.warn("附件兜底匹配失败（ZIP 内无对应文件）, table: {}, recordId: {}, field: {}, fileId: {}",
                                    tableName, att.recordId, field, fileId);
                            continue;
                        }
                        att.fileExt = extractExt(entry);
                        Long newFileId = saveAttachmentFile(parsed.attachmentFiles.get(entry), att,
                                sourceSystemCode, importBatchNo);
                        if (newFileId != null) {
                            fileIdMapping.put(fileId, newFileId);
                            parsed.attachments.add(att);
                        }
                    }
                }
            }
        }
    }

    /**
     * 查询表的上传组件字段列表（模型列组件类型属于 upload/image-upload，与导出端识别口径一致）
     */
    private List<String> getUploadFieldsByModel(String tableName) {
        Long modelId = sysLcDataService.getModelIdByTableName(tableName);
        if (modelId == null) {
            return Collections.emptyList();
        }
        List<SysLcModelColumn> columns = sysLcModelService.selectModelColumnList(modelId);
        if (columns == null || columns.isEmpty()) {
            return Collections.emptyList();
        }
        return columns.stream()
                .filter(col -> col.getComponentType() != null
                        && LowCodeConstants.UPLOAD_COMPONENTS.contains(col.getComponentType()))
                .map(SysLcModelColumn::getColumnName)
                .filter(StringUtils::isNotEmpty)
                .distinct()
                .collect(Collectors.toList());
    }

    /**
     * 在 ZIP 附件中查找与附件元数据匹配的文件条目名
     * <p>
     * 匹配优先级：fileId.ext 精确 → fileId 精确 → 大小写不敏感及文件名变体（fileId.ext / fileId_原文件名等）
     * → 原始文件名（fileName 属性）精确匹配。
     */
    private String findAttachmentEntry(AttachmentRow att, Map<String, byte[]> attachmentFiles) {
        if (attachmentFiles == null || attachmentFiles.isEmpty() || att.fileId == null) {
            return null;
        }
        String fileIdStr = String.valueOf(att.fileId);
        String ext = att.fileExt == null ? "" : att.fileExt.trim();
        // 1. 精确匹配：fileId.ext / fileId
        String exact = ext.isEmpty() ? fileIdStr : fileIdStr + "." + ext;
        if (attachmentFiles.containsKey(exact)) {
            return exact;
        }
        // 2. 大小写不敏感 + 文件名变体匹配
        String lowerId = fileIdStr.toLowerCase();
        String lowerExt = ext.toLowerCase();
        for (String key : attachmentFiles.keySet()) {
            if (key == null) {
                continue;
            }
            String lower = key.toLowerCase();
            if (lower.equals(lowerId)
                    || lower.equals(lowerId + "." + lowerExt)
                    || lower.startsWith(lowerId + ".")
                    || lower.startsWith(lowerId + "_")) {
                return key;
            }
        }
        // 3. 原始文件名匹配（不区分大小写）
        if (StringUtils.isNotEmpty(att.fileName)) {
            String lowerName = att.fileName.toLowerCase();
            for (String key : attachmentFiles.keySet()) {
                if (key != null && key.toLowerCase().equals(lowerName)) {
                    return key;
                }
            }
        }
        return null;
    }

    /**
     * 从 ZIP 文件名提取扩展名（无扩展名或非常规字符时返回空串）
     */
    private String extractExt(String entryName) {
        if (StringUtils.isEmpty(entryName)) {
            return "";
        }
        int idx = entryName.lastIndexOf('.');
        if (idx < 0 || idx == entryName.length() - 1) {
            return "";
        }
        String ext = entryName.substring(idx + 1);
        return ext.matches("[A-Za-z0-9]+") ? ext : "";
    }

    /**
     * 保存附件物理文件并登记 sys_file 记录，返回新文件 ID
     * <p>
     * 附件文件 ID 同样经 sys_import_id_mapping 幂等映射（source_table='sys_file'）：
     * 同一子系统同一旧文件 ID 重复导入时复用已导入的新文件，不重复落盘、不产生孤儿文件。
     */
    private Long saveAttachmentFile(byte[] bytes, AttachmentRow att, String sourceSystemCode, String importBatchNo) {
        try {
            // 1. 附件文件 ID 映射复用（重复导入幂等；复用前校验文件记录仍存在，
            //    删除报送后临时文件可能已被定时清理，失效映射需删除后重新保存）
            if (att.fileId != null) {
                SysImportIdMapping fileMapping = importIdMappingMapper.selectByUk(sourceSystemCode,
                        FILE_MAPPING_TABLE, att.fileId);
                if (fileMapping != null) {
                    SysFileEntity exist = sysFileService.selectById(fileMapping.getTargetNewId());
                    if (exist != null) {
                        return fileMapping.getTargetNewId();
                    }
                    log.warn("附件文件映射指向的记录已不存在, oldFileId: {}, target: {}，删除失效映射重新保存",
                            att.fileId, fileMapping.getTargetNewId());
                    importIdMappingMapper.deleteByUk(sourceSystemCode, FILE_MAPPING_TABLE, att.fileId);
                }
            }
            Long modelId = sysLcDataService.getModelIdByTableName(att.table);
            if (modelId == null) {
                log.warn("导入附件时模型不存在, table: {}", att.table);
                return null;
            }
            String baseDir = Config.getUploadPath();
            String appId = DynamicDataSourceContextHolder.getDataSourceType();
            if (StringUtils.isNotEmpty(appId) && !"master".equals(appId)) {
                baseDir += "/" + appId;
            }
            baseDir += "/lowCode/" + modelId;

            String ext = att.fileExt == null ? "" : att.fileExt;
            String innerName = DateUtils.datePath() + "/" + IdUtils.fastSimpleUUID()
                    + (StringUtils.isEmpty(ext) ? "" : "." + ext);
            File desc = FileUploadUtils.getAbsoluteFile(baseDir, innerName);
            Files.write(desc.toPath(), bytes);
            String filePath = FileUploadUtils.getPathFileName(baseDir, innerName);

            SysFileEntity sysFile = new SysFileEntity();
            // 不预置 id：insertFile 内部统一生成雪花 id 并覆盖实体，插入后经 getId() 取回，
            // 保证映射表 / 行内字段值 / 绑定关系与 sys_file 实际记录 id 完全一致
            sysFile.setOriginalName(StringUtils.isEmpty(att.fileName) ? innerName : att.fileName);
            sysFile.setFilePath(filePath);
            sysFile.setFileSize((long) bytes.length);
            sysFile.setFileExt(ext);
            sysFile.setModelId(modelId);
            sysFile.setModuleName("lowCode");
            sysFile.setStatus("1");
            try {
                sysFile.setUserId(SecurityUtils.getUserId());
            } catch (Exception e) {
                sysFile.setUserId(-1L);
            }
            sysFileService.insertFile(sysFile);
            Long newFileId = sysFile.getId();
            if (newFileId == null) {
                throw new ServiceException("附件文件记录插入后未生成 ID");
            }
            // 2. 写入附件文件 ID 映射（并发冲突回查复用，保证幂等）
            if (att.fileId != null) {
                insertFileMapping(sourceSystemCode, importBatchNo, att.fileId, newFileId);
            }
            return newFileId;
        } catch (Exception e) {
            log.error("导入附件保存失败, table: {}, fileId: {}, error: {}", att.table, att.fileId, e.getMessage(), e);
            throw new ServiceException("附件保存失败: " + e.getMessage());
        }
    }

    /**
     * 写入附件文件 ID 映射（source_table='sys_file'），并发冲突时回查复用已存在的映射
     */
    private void insertFileMapping(String sourceSystemCode, String importBatchNo, Long oldFileId, Long newFileId) {
        SysImportIdMapping insert = new SysImportIdMapping();
        insert.setSourceSystemCode(sourceSystemCode);
        insert.setSourceTable(FILE_MAPPING_TABLE);
        insert.setSourceOldId(oldFileId);
        insert.setTargetNewId(newFileId);
        insert.setImportBatchNo(importBatchNo);
        try {
            importIdMappingMapper.insertMapping(insert);
        } catch (DuplicateKeyException e) {
            // 并发导入同一文件：唯一索引 uk_src_sys_table_id 兜底，复用已存在的映射
            log.warn("附件文件映射唯一索引冲突，回查复用: system={}, oldFileId={}", sourceSystemCode, oldFileId);
            SysImportIdMapping exist = importIdMappingMapper.selectByUk(sourceSystemCode, FILE_MAPPING_TABLE,
                    oldFileId);
            if (exist == null) {
                throw e;
            }
        }
    }

    /**
     * 解析映射 ID：内存映射优先，缺失时回查 sys_import_id_mapping 兜底并回填内存映射
     * <p>
     * 本次导入 XML tables 段未携带对应表行（第三方 XML/历史文件）时内存映射缺失，
     * 但映射表可能已有历史映射记录（此前导入生成），回查兜底保证中间表关系与关联字段仍能重建；
     * 回查忽略来源系统编码（selectMappedRecord），兼容 admin005 用户 id 修正导致的编码不一致。
     */
    private Long lookupMappedId(Map<String, Long> idMapping, String sourceSystemCode, String tableName, Long oldId) {
        Long newId = idMapping.get(tableName + ":" + oldId);
        if (newId != null) {
            return newId;
        }
        SysImportIdMapping mapping = selectMappedRecord(sourceSystemCode, tableName, oldId);
        if (mapping == null) {
            return null;
        }
        idMapping.put(tableName + ":" + oldId, mapping.getTargetNewId());
        return mapping.getTargetNewId();
    }

    /**
     * 统一补写关联字段（XML relations → 行内字段值，如 lc_jcxxtbjd.ssfa = 逗号分隔的新子表 ID 列表）
     * <p>
     * 父表行导入时子表映射尚未生成，buildInsertRow 对关联字段跳过原值，
     * 必须等全部表行导入完成后统一 UPDATE 补写；映射缺失时回查映射表兜底，
     * 保证行内字段值与中间表关系（rebuildRelations）完全一致。
     */
    private void updateRelationFields(ParsedReport parsed, Map<String, Long> idMapping, String sourceSystemCode) {
        if (parsed.relations == null || parsed.relations.isEmpty()) {
            return;
        }
        // 表:字段 → (新主记录ID → 新关联ID列表)
        Map<String, Map<Long, List<String>>> updates = new LinkedHashMap<>();
        for (RelationRow rel : parsed.relations) {
            Long newMainId = lookupMappedId(idMapping, sourceSystemCode, rel.mainTable, rel.mainId);
            Long newRelateId = lookupMappedId(idMapping, sourceSystemCode, rel.relateTable, rel.relateId);
            if (newMainId == null || newRelateId == null) {
                log.warn("补写关联字段时跳过失效关系: {}.{} 引用的 {} 记录(id={}) 内存映射与映射表均无对应记录",
                        rel.mainTable, rel.field, rel.relateTable, rel.relateId);
                continue;
            }
            updates.computeIfAbsent(rel.mainTable + ":" + rel.field, k -> new LinkedHashMap<>())
                    .computeIfAbsent(newMainId, k -> new ArrayList<>())
                    .add(String.valueOf(newRelateId));
        }
        // 物理列存在性缓存：ssfa 等虚拟关联字段（仅存于 sys_lc_data_relation 中间表）无物理列，跳过 UPDATE 避免 Unknown column
        Map<String, Set<String>> columnCache = new HashMap<>();
        for (Map.Entry<String, Map<Long, List<String>>> entry : updates.entrySet()) {
            String table = entry.getKey().substring(0, entry.getKey().indexOf(':'));
            String field = entry.getKey().substring(entry.getKey().indexOf(':') + 1);
            Set<String> columns = columnCache.computeIfAbsent(table,
                    t -> new HashSet<>(sysLcDataMapper.selectColumnNames(t)));
            if (!columns.contains(field)) {
                log.info("关联字段 {}.{} 无物理列（虚拟关联，仅存中间表关系），跳过行内补写", table, field);
                continue;
            }
            for (Map.Entry<Long, List<String>> rowEntry : entry.getValue().entrySet()) {
                Map<String, Object> data = new HashMap<>();
                List<String> ids = rowEntry.getValue();
                // updateData 动态 SQL 对 null 值同样写入（SET field = NULL），空关联时清空旧值保证幂等
                data.put(field, ids.isEmpty() ? null : String.join(",", ids));
                sysLcDataMapper.updateData(table, rowEntry.getKey(), data);
            }
        }
    }

    /**
     * 重建中间表关系（XML relations → sys_lc_data_relation，ID 映射到新记录）
     * <p>
     * 重复导入幂等：先删除本次主记录原有关系，再按映射后的 ID 重建；
     * 映射缺失（内存映射 + 映射表回查均无记录）的关系跳过并告警，不阻断整批导入。
     */
    private void rebuildRelations(List<RelationRow> relations, Map<String, Long> idMapping,
            String sourceSystemCode) {
        if (relations == null || relations.isEmpty()) {
            return;
        }
        // 1. 收集本次涉及的主记录（按 main_table 分组；映射缺失的关系跳过并告警）
        Map<String, Set<Long>> mainIdsByTable = new LinkedHashMap<>();
        for (RelationRow rel : relations) {
            Long newMainId = lookupMappedId(idMapping, sourceSystemCode, rel.mainTable, rel.mainId);
            if (newMainId == null) {
                log.warn("重建中间表关系时跳过失效关系: {} 记录(id={}) 内存映射与映射表均无对应记录",
                        rel.mainTable, rel.mainId);
                continue;
            }
            mainIdsByTable.computeIfAbsent(rel.mainTable, k -> new LinkedHashSet<>()).add(newMainId);
        }
        // 2. 先删除旧关系（重复导入覆盖，避免中间表重复数据）
        for (Map.Entry<String, Set<Long>> entry : mainIdsByTable.entrySet()) {
            sysLcDataRelationMapper.deleteRelationsByMainIds(entry.getKey(), new ArrayList<>(entry.getValue()));
        }
        // 3. 重建关系（relate_id 映射缺失同样跳过并告警；导出端已剔除同类失效引用，此处兜底兼容历史文件/第三方 XML）
        List<SysLcDataRelation> list = new ArrayList<>();
        int sortOrder = 1;
        for (RelationRow rel : relations) {
            Long newMainId = lookupMappedId(idMapping, sourceSystemCode, rel.mainTable, rel.mainId);
            Long newRelateId = lookupMappedId(idMapping, sourceSystemCode, rel.relateTable, rel.relateId);
            if (newMainId == null || newRelateId == null) {
                log.warn("重建中间表关系时跳过失效关系: {}.{} 引用的 {} 记录(id={}) 内存映射与映射表均无对应记录",
                        rel.mainTable, rel.field, rel.relateTable, rel.relateId);
                continue;
            }
            SysLcDataRelation r = new SysLcDataRelation();
            r.setId(snowflake.nextId());
            r.setMainTable(rel.mainTable);
            r.setMainId(newMainId);
            r.setFieldName(rel.field);
            r.setRelateTable(rel.relateTable);
            r.setRelateId(newRelateId);
            r.setSortOrder(sortOrder++);
            list.add(r);
        }
        if (!list.isEmpty()) {
            sysLcDataRelationMapper.insertBatch(list);
        }
    }

    /**
     * 绑定附件归属（业务表记录 → sys_file.record_id）
     * <p>
     * 附件关系不写入 sys_lc_data_relation：该中间表仅承载 input-relate/relate-user 关联，
     * 页面保存机制同样不写附件；列表/详情展示与导出收集均以物理列文件 ID + sys_file.record_id 为数据源。
     * 原"先删除再重插中间表附件关系"逻辑已移除，避免 deleteRelationsByMainIds 误删同记录 input-relate 关联。
     *
     * @return 成功绑定的附件数
     */
    private int bindAttachmentRelations(List<AttachmentRow> attachments, Map<String, Long> idMapping,
            Map<Long, Long> fileIdMapping) {
        if (attachments == null || attachments.isEmpty()) {
            return 0;
        }
        // 1. 绑定 sys_file.record_id（与页面保存 autoBindAttachments 机制一致，供 selectFilesByRecord 查询，重复导入 UPDATE 覆盖）
        bindFileRecordIds(attachments, idMapping, fileIdMapping);
        // 2. 统计成功绑定的附件数（文件映射与记录映射均存在）
        int count = 0;
        for (AttachmentRow att : attachments) {
            Long newFileId = fileIdMapping.get(att.fileId);
            if (newFileId == null) {
                continue;
            }
            Long newRecordId = idMapping.get(att.table + ":" + att.recordId);
            if (newRecordId == null) {
                log.warn("绑定附件归属时记录 ID 映射缺失, table: {}, recordId: {}", att.table, att.recordId);
                continue;
            }
            count++;
        }
        return count;
    }

    /**
     * 绑定 sys_file.record_id：按新业务记录 ID 分组，把导入的附件文件归属到对应记录
     * （与页面保存时 autoBindAttachments 的机制一致，重复导入时 UPDATE 覆盖）
     */
    private void bindFileRecordIds(List<AttachmentRow> attachments, Map<String, Long> idMapping,
            Map<Long, Long> fileIdMapping) {
        Map<Long, List<Long>> fileIdsByRecord = new LinkedHashMap<>();
        for (AttachmentRow att : attachments) {
            Long newFileId = fileIdMapping.get(att.fileId);
            if (newFileId == null) {
                continue;
            }
            Long newRecordId = idMapping.get(att.table + ":" + att.recordId);
            if (newRecordId == null) {
                continue;
            }
            fileIdsByRecord.computeIfAbsent(newRecordId, k -> new ArrayList<>()).add(newFileId);
        }
        for (Map.Entry<Long, List<Long>> entry : fileIdsByRecord.entrySet()) {
            try {
                sysFileMapper.bindRecord(String.valueOf(entry.getKey()), entry.getValue());
            } catch (Exception e) {
                log.warn("绑定附件文件记录归属失败, recordId: {}, error: {}", entry.getKey(), e.getMessage());
            }
        }
    }

    // ==================== 解析 ====================

    /**
     * 解析 ZIP：data.xml + attachments/ 附件
     */
    private ParsedReport parseZip(byte[] bytes) throws Exception {
        Map<String, byte[]> attachmentFiles = new HashMap<>();
        String xmlContent = null;
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(bytes), StandardCharsets.UTF_8)) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                String name = entry.getName();
                if (entry.isDirectory()) {
                    continue;
                }
                // 统一分隔符，兼容不同打包工具生成的反斜杠目录
                String normalized = name.replace('\\', '/');
                byte[] data = readAll(zis);
                if (ZIP_ENTRY_XML.equals(normalized)) {
                    xmlContent = new String(data, StandardCharsets.UTF_8);
                } else if (normalized.toLowerCase().startsWith(ZIP_ENTRY_ATTACH_DIR)) {
                    String rel = normalized.substring(ZIP_ENTRY_ATTACH_DIR.length());
                    if (StringUtils.isNotEmpty(rel)) {
                        attachmentFiles.put(rel, data);
                        // 兼容嵌套子目录：同时按文件名登记，便于与附件元数据匹配
                        int idx = rel.lastIndexOf('/');
                        if (idx >= 0) {
                            String base = rel.substring(idx + 1);
                            if (StringUtils.isNotEmpty(base)) {
                                attachmentFiles.putIfAbsent(base, data);
                            }
                        }
                    }
                }
                zis.closeEntry();
            }
        }
        if (xmlContent == null) {
            throw new ServiceException("ZIP 文件中缺少 data.xml");
        }
        return parseXml(xmlContent, attachmentFiles);
    }

    /**
     * 解析导出 XML（防 XXE）
     */
    private ParsedReport parseXml(String xml, Map<String, byte[]> attachmentFiles) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document doc = builder.parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));

        ParsedReport parsed = new ParsedReport();
        parsed.attachmentFiles = attachmentFiles;

        // meta/infotype（段元素允许出现在任意层级，兼容不同导出端的 XML 结构）
        Element meta = findElement(doc, "meta");
        if (meta != null) {
            Element infotypeEl = firstChildElement(meta, "infotype");
            if (infotypeEl != null) {
                parsed.infotype = infotypeEl.getTextContent();
            }
        }

        // tables
        Element tables = findElement(doc, "tables");
        if (tables != null) {
            NodeList tableNodes = tables.getElementsByTagName("table");
            for (int i = 0; i < tableNodes.getLength(); i++) {
                Element tableEl = (Element) tableNodes.item(i);
                String name = tableEl.getAttribute("name");
                if (StringUtils.isEmpty(name)) {
                    continue;
                }
                List<Map<String, Object>> rows = new ArrayList<>();
                NodeList rowNodes = tableEl.getElementsByTagName("row");
                for (int j = 0; j < rowNodes.getLength(); j++) {
                    Element rowEl = (Element) rowNodes.item(j);
                    Map<String, Object> row = new LinkedHashMap<>();
                    NodeList fieldNodes = rowEl.getChildNodes();
                    for (int k = 0; k < fieldNodes.getLength(); k++) {
                        Node node = fieldNodes.item(k);
                        if (node.getNodeType() == Node.ELEMENT_NODE) {
                            row.put(node.getNodeName(), node.getTextContent());
                        }
                    }
                    if (!row.isEmpty()) {
                        rows.add(row);
                    }
                }
                parsed.tableRows.put(name, rows);
            }
        }

        // relations
        Element relationsEl = findElement(doc, "relations");
        if (relationsEl != null) {
            NodeList relNodes = relationsEl.getElementsByTagName("relation");
            for (int i = 0; i < relNodes.getLength(); i++) {
                Element relEl = (Element) relNodes.item(i);
                RelationRow rel = new RelationRow();
                rel.mainTable = relEl.getAttribute("mainTable").trim();
                rel.field = relEl.getAttribute("field").trim();
                rel.relateTable = relEl.getAttribute("relateTable").trim();
                rel.mainId = toLong(relEl.getAttribute("mainId"));
                rel.relateId = toLong(relEl.getAttribute("relateId"));
                if (rel.mainId == null || rel.relateId == null || StringUtils.isEmpty(rel.mainTable)) {
                    continue;
                }
                parsed.relations.add(rel);
            }
        }

        // attachments
        Element attsEl = findElement(doc, "attachments");
        if (attsEl != null) {
            NodeList attNodes = attsEl.getElementsByTagName("attachment");
            for (int i = 0; i < attNodes.getLength(); i++) {
                Element attEl = (Element) attNodes.item(i);
                AttachmentRow att = new AttachmentRow();
                att.table = attEl.getAttribute("table").trim();
                att.recordId = attEl.getAttribute("recordId").trim();
                att.field = attEl.getAttribute("field").trim();
                att.fileId = toLong(attEl.getAttribute("fileId"));
                att.fileName = attEl.getAttribute("fileName");
                att.fileExt = attEl.getAttribute("fileExt");
                att.filePath = attEl.getAttribute("filePath");
                if (att.fileId == null || StringUtils.isEmpty(att.table) || StringUtils.isEmpty(att.field)) {
                    continue;
                }
                parsed.attachments.add(att);
            }
        }
        return parsed;
    }

    /**
     * 深度查找第一个指定标签的元素（兼容段元素位于任意层级）
     */
    private Element findElement(Document doc, String tagName) {
        NodeList list = doc.getElementsByTagName(tagName);
        return list.getLength() > 0 ? (Element) list.item(0) : null;
    }

    private Element firstChildElement(Element parent, String tagName) {
        if (parent == null) {
            return null;
        }
        NodeList children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node node = children.item(i);
            if (node.getNodeType() == Node.ELEMENT_NODE && tagName.equals(node.getNodeName())) {
                return (Element) node;
            }
        }
        return null;
    }

    private byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) {
            bos.write(buf, 0, n);
        }
        return bos.toByteArray();
    }

    private String strVal(Object obj) {
        return obj == null ? "" : obj.toString().trim();
    }

    private Long toLong(String str) {
        if (StringUtils.isEmpty(str) || !StringUtils.isNumeric(str.trim())) {
            return null;
        }
        return Long.parseLong(str.trim());
    }

    // ==================== 级联删除 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteReport(List<Long> mainIds) {
        if (mainIds == null || mainIds.isEmpty()) {
            throw new ServiceException("请选择要删除的记录");
        }
        String updateBy = SecurityUtils.getUsername();
        // 收集被删除记录的目标 ID（主表 + 各子表），删除后同步清理 ID 映射，保证重导按首次导入处理
        List<Long> deletedTargetIds = new ArrayList<>();
        int count = 0;
        for (Long mainId : mainIds) {
            Map<String, Object> mainRow = sysLcDataMapper.selectById(MAIN_TABLE, mainId, null);
            if (mainRow == null || mainRow.isEmpty()) {
                continue;
            }
            String infotype = strVal(mainRow.get("infotype"));
            ReportTypeConfig config = null;
            if (StringUtils.isNotEmpty(infotype)) {
                try {
                    config = ReportTypeConfig.getByInfotype(infotype);
                } catch (Exception e) {
                    log.warn("删除报送记录时未知报送类型, infotype: {}, mainId: {}", infotype, mainId);
                }
            }
            if (config != null) {
                // 直接关联子表：按外键字段查询并递归删除（含中间表关联子表）
                for (ReportTypeConfig.TableConfig tc : config.getTables()) {
                    if (tc.isRelationMode()) {
                        continue;
                    }
                    List<Long> childIds = queryIdsByRelateField(tc.getTable(), tc.getRelateField(), mainId);
                    deleteTableRows(tc.getTable(), childIds, config, updateBy, deletedTargetIds);
                }
                // 主表作为中间表父表时递归删除其关联子表（如 lc_jcxxtbjd.ssfa → lc_wdzlqk）
                for (ReportTypeConfig.TableConfig tc : config.getTables()) {
                    if (!tc.isRelationMode() || !MAIN_TABLE.equals(tc.getRelationMainTable())) {
                        continue;
                    }
                    List<SysLcDataRelation> rels = sysLcDataRelationMapper.selectRelationsByMainIds(MAIN_TABLE,
                            List.of(mainId), tc.getRelationField());
                    List<Long> relateIds = rels == null ? Collections.emptyList()
                            : rels.stream().map(SysLcDataRelation::getRelateId)
                                    .filter(Objects::nonNull).distinct().collect(Collectors.toList());
                    deleteTableRows(tc.getTable(), relateIds, config, updateBy, deletedTargetIds);
                }
            }
            // 主表逻辑删除
            sysLcDataMapper.logicalDeleteDataByIds(MAIN_TABLE, List.of(mainId), updateBy);
            deletedTargetIds.add(mainId);
            // 清理主表附件与中间表关系
            cleanupRelationsAndFiles(MAIN_TABLE, List.of(mainId));
            count++;
        }
        // 同步清理 ID 映射（避免删除后重导同文件变成 UPDATE 已逻辑删除的记录）
        if (!deletedTargetIds.isEmpty()) {
            importIdMappingMapper.deleteByTargetIds(deletedTargetIds);
        }
        return count;
    }

    /**
     * 按外键字段查询子表记录 ID（del_flag=0）
     */
    private List<Long> queryIdsByRelateField(String tableName, String relateField, Long mainId) {
        Map<String, Object> params = new HashMap<>();
        params.put(relateField, mainId);
        List<Map<String, Object>> rows = sysLcDataMapper.selectList(tableName, List.of("id"), params,
                new HashMap<>(), new HashMap<>());
        if (rows == null || rows.isEmpty()) {
            return Collections.emptyList();
        }
        return rows.stream()
                .map(r -> Convert.toLong(r.get("id")))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    /**
     * 递归删除某表记录（含该表作为中间表父表时关联的子表记录），并收集被删目标 ID 用于清理映射
     */
    private void deleteTableRows(String tableName, List<Long> ids, ReportTypeConfig config, String updateBy,
            List<Long> deletedTargetIds) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        // 1. 该表作为中间表父表时，先递归删除关联子表
        for (ReportTypeConfig.TableConfig tc : config.getTables()) {
            if (tc.isRelationMode() && tc.getRelationMainTable().equals(tableName)) {
                List<SysLcDataRelation> rels = sysLcDataRelationMapper.selectRelationsByMainIds(tableName, ids,
                        tc.getRelationField());
                List<Long> relateIds = rels.stream()
                        .map(SysLcDataRelation::getRelateId)
                        .filter(Objects::nonNull)
                        .distinct()
                        .collect(Collectors.toList());
                if (!relateIds.isEmpty()) {
                    deleteTableRows(tc.getTable(), relateIds, config, updateBy, deletedTargetIds);
                }
            }
        }
        // 2. 逻辑删除本表记录
        sysLcDataMapper.logicalDeleteDataByIds(tableName, ids, updateBy);
        deletedTargetIds.addAll(ids);
        // 3. 清理中间表关系与附件
        cleanupRelationsAndFiles(tableName, ids);
    }

    /**
     * 清理记录的中间表关系与附件绑定
     */
    private void cleanupRelationsAndFiles(String tableName, List<Long> ids) {
        try {
            sysLcDataRelationMapper.deleteRelationsByMainIds(tableName, ids);
        } catch (Exception e) {
            log.warn("清理关联关系失败, table: {}, ids: {}, error: {}", tableName, ids, e.getMessage());
        }
        try {
            Long modelId = sysLcDataService.getModelIdByTableName(tableName);
            if (modelId != null) {
                for (Long id : ids) {
                    sysFileService.unbindByRecord(modelId, String.valueOf(id));
                }
            }
        } catch (Exception e) {
            log.warn("解绑附件失败, table: {}, ids: {}, error: {}", tableName, ids, e.getMessage());
        }
    }

    // ==================== 内部数据结构 ====================

    /**
     * 解析后的报送数据
     */
    private static class ParsedReport {

        /** 报送类型 */
        String infotype = "";

        /** 表名 → 行列表（行含旧 ID） */
        Map<String, List<Map<String, Object>>> tableRows = new LinkedHashMap<>();

        /** 中间表关系（旧 ID） */
        List<RelationRow> relations = new ArrayList<>();

        /** 附件元数据（旧文件 ID） */
        List<AttachmentRow> attachments = new ArrayList<>();

        /** ZIP 内附件条目名 → 字节 */
        Map<String, byte[]> attachmentFiles = Collections.emptyMap();

        /** 上传字段集合（"表名:字段名"） */
        Set<String> uploadFields = Collections.emptySet();

        /** 关联字段集合（"表名:字段名"） */
        Set<String> relationFields = Collections.emptySet();
    }

    /**
     * 中间表关系行
     */
    private static class RelationRow {

        String mainTable;
        Long mainId;
        String field;
        String relateTable;
        Long relateId;
    }

    /**
     * 附件元数据行
     */
    private static class AttachmentRow {

        String table;
        String recordId;
        String field;
        Long fileId;
        String fileName;
        String fileExt;
        String filePath;
    }

    /**
     * ID 映射结果：目标 ID + 是否首次新增（true=INSERT，false=UPDATE 覆盖）
     */
    private static class MapEntry {

        final Long targetId;
        final boolean isNew;

        MapEntry(Long targetId, boolean isNew) {
            this.targetId = targetId;
            this.isNew = isNew;
        }
    }
}
