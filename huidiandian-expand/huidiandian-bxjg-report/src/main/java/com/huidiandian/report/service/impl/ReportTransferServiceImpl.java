package com.huidiandian.report.service.impl;

import com.huidiandian.common.config.Config;
import com.huidiandian.common.constant.Constants;
import com.huidiandian.common.core.domain.entity.SysUser;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.core.text.Convert;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.file.FileUtils;
import com.huidiandian.file.domain.SysFileEntity;
import com.huidiandian.file.service.ISysFileService;
import com.huidiandian.lowcode.constant.LowCodeConstants;
import com.huidiandian.lowcode.domain.SysLcDataRelation;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.mapper.SysLcDataMapper;
import com.huidiandian.lowcode.mapper.SysLcDataRelationMapper;
import com.huidiandian.lowcode.service.ISysLcDataService;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.huidiandian.report.config.ReportTypeConfig;
import com.huidiandian.report.service.ReportTransferService;
import com.huidiandian.system.mapper.SysUserMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * 报送数据转移服务实现
 * <p>
 * 导出流程：查询主表与关联子表原始数据，识别上传组件字段并收集附件文件，
 * 生成标准化 XML（无附件）或 XML + 附件文件的 ZIP（有附件）。
 * 子表按配置的外键字段（xxbsbh）关联主表记录。
 *
 * @author huidiandian
 */
@Service
public class ReportTransferServiceImpl implements ReportTransferService {

    private static final Logger log = LoggerFactory.getLogger(ReportTransferServiceImpl.class);

    private static final String DATE_TIME_FORMAT = "yyyy-MM-dd HH:mm:ss";

    /** ZIP 内 XML 文件名 */
    private static final String ZIP_ENTRY_XML = "data.xml";

    /** ZIP 内附件目录 */
    private static final String ZIP_ENTRY_ATTACH_DIR = "attachments/";

    /** 主表名：信息报送进度 */
    private static final String MAIN_TABLE = "lc_jcxxtbjd";

    /** 导出数据 user_id 统一归属的目标用户账号 */
    private static final String ADMIN_USER_NAME = "admin005";

    @Autowired
    private SysLcDataMapper sysLcDataMapper;

    @Autowired
    private SysUserMapper sysUserMapper;

    @Autowired
    private SysLcDataRelationMapper sysLcDataRelationMapper;

    @Autowired
    private ISysLcDataService sysLcDataService;

    @Autowired
    private ISysLcModelService sysLcModelService;

    @Autowired
    private ISysFileService sysFileService;

    @Override
    public void exportReport(Long mainId, HttpServletResponse response) {
        if (mainId == null) {
            throw new ServiceException("缺少报送记录ID");
        }

        // 1. 查询主表数据（原始物理数据，不做前端展示转换）
        Map<String, Object> mainRow = sysLcDataMapper.selectById(MAIN_TABLE, mainId, null);
        if (mainRow == null || mainRow.isEmpty()) {
            throw new ServiceException("报送记录不存在: " + mainId);
        }
        mainRow.put("category_id", "已完成");


        // 2. 根据报送类型获取表配置
        Object infotypeObj = mainRow.get("infotype");
        String infotype = infotypeObj == null ? "" : String.valueOf(infotypeObj);
        ReportTypeConfig config = ReportTypeConfig.getByInfotype(infotype);

        // 3. 查询各表数据（主表 + 直接关联子表 + 中间表关联子表）
        Map<String, List<Map<String, Object>>> tableRows = new LinkedHashMap<>();
        tableRows.put(config.getMainTable(), List.of(mainRow));
        List<RelationInfo> relations = new ArrayList<>();
        for (ReportTypeConfig.TableConfig tableConfig : config.getTables()) {
            if (tableConfig.isRelationMode()) {
                continue;
            }
            tableRows.put(tableConfig.getTable(), querySubTableRows(tableConfig, mainId));
        }
        // 中间表关联子表依赖父表数据，配置顺序保证父表在前
        for (ReportTypeConfig.TableConfig tableConfig : config.getTables()) {
            if (!tableConfig.isRelationMode()) {
                continue;
            }
            tableRows.put(tableConfig.getTable(), queryRelationTableRows(tableConfig, tableRows, relations));
        }

        // 4. 所有行 user_id 统一调整为 admin005 用户 ID
        applyAdminUserId(tableRows);

        // 5. 识别每张表的上传组件字段
        Map<String, List<String>> uploadFields = new HashMap<>();
        for (String tableName : tableRows.keySet()) {
            uploadFields.put(tableName, getUploadFields(tableName));
        }

        // 5. 收集附件元数据与文件字节
        List<AttachmentInfo> attachments = new ArrayList<>();
        Map<Long, byte[]> attachmentBytes = new LinkedHashMap<>();
        collectAttachments(tableRows, uploadFields, attachments, attachmentBytes);

        // 6. 生成 XML
        String xml = buildXml(infotype, tableRows, attachments, relations);

        // 7. 输出响应
        String ext = attachments.isEmpty() ? "xml" : "zip";
        String fileName = buildFileName(mainRow, infotype, ext);
        try {
            writeResponse(response, xml, attachments, attachmentBytes, fileName);
        } catch (IOException e) {
            log.error("导出报送数据响应写入失败, mainId: {}, infotype: {}", mainId, infotype, e);
            throw new ServiceException("导出报送数据失败: " + e.getMessage());
        }
    }

    /**
     * 将所有表数据行的 user_id 统一调整为 admin005 用户 ID（子系统导入后归属汇总平台用户）
     */
    private void applyAdminUserId(Map<String, List<Map<String, Object>>> tableRows) {
        SysUser adminUser = sysUserMapper.selectUserByUserName(ADMIN_USER_NAME);
        if (adminUser == null || adminUser.getId() == null) {
            log.warn("导出报送数据时用户 {} 不存在，user_id 保持原值", ADMIN_USER_NAME);
            return;
        }
        Long adminUserId = adminUser.getId();
        for (List<Map<String, Object>> rows : tableRows.values()) {
            for (Map<String, Object> row : rows) {
                if (row != null) {
                    row.put("user_id", adminUserId);
                }
            }
        }
    }

    /**
     * 查询关联子表数据（按外键字段等值匹配主表 ID）
     */
    private List<Map<String, Object>> querySubTableRows(ReportTypeConfig.TableConfig tableConfig, Long mainId) {
        Map<String, Object> queryParams = new HashMap<>();
        queryParams.put(tableConfig.getRelateField(), mainId);
        return sysLcDataMapper.selectList(tableConfig.getTable(), null, queryParams, new HashMap<>(), null);
    }

    /**
     * 查询中间表关联的子表数据
     * <p>
     * 子表记录 ID 存于 sys_lc_data_relation.relate_id（main_table / field_name 定位），
     * 父表行中对应字段统一输出为逗号分隔的 relate_id 列表（供导入重建中间表关系），
     * 同时收集关系明细用于 XML &lt;relations&gt; 段导出。
     */
    private List<Map<String, Object>> queryRelationTableRows(ReportTypeConfig.TableConfig tableConfig,
            Map<String, List<Map<String, Object>>> tableRows, List<RelationInfo> relations) {
        List<Map<String, Object>> parentRows = tableRows.get(tableConfig.getRelationMainTable());
        if (parentRows == null || parentRows.isEmpty()) {
            return List.of();
        }
        Set<Long> relateIds = new LinkedHashSet<>();
        for (Map<String, Object> parentRow : parentRows) {
            Long parentId = Convert.toLong(parentRow.get("id"));
            if (parentId == null) {
                continue;
            }
            List<Long> rowRelateIds = new ArrayList<>();
            try {
                List<SysLcDataRelation> rels = sysLcDataRelationMapper.selectRelations(
                        tableConfig.getRelationMainTable(), parentId, tableConfig.getRelationField());
                if (rels != null) {
                    for (SysLcDataRelation rel : rels) {
                        if (rel.getRelateId() != null) {
                            relateIds.add(rel.getRelateId());
                            rowRelateIds.add(rel.getRelateId());
                            relations.add(new RelationInfo(tableConfig.getRelationMainTable(), parentId,
                                    tableConfig.getRelationField(), tableConfig.getTable(), rel.getRelateId()));
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("查询关联中间表失败, mainTable: {}, mainId: {}, field: {}, error: {}",
                        tableConfig.getRelationMainTable(), parentId, tableConfig.getRelationField(), e.getMessage());
            }
            // 物理列兜底（兼容历史数据）
            Object physical = parentRow.get(tableConfig.getRelationField());
            if (physical != null && StringUtils.isNotEmpty(physical.toString())) {
                for (String idStr : physical.toString().split(",")) {
                    if (StringUtils.isNumeric(idStr.trim())) {
                        relateIds.add(Long.parseLong(idStr.trim()));
                        rowRelateIds.add(Long.parseLong(idStr.trim()));
                    }
                }
            }
            // 父表行中该字段统一输出为逗号分隔的 relate_id（供导入重建中间表关系）
            if (!rowRelateIds.isEmpty()) {
                parentRow.put(tableConfig.getRelationField(),
                        rowRelateIds.stream().distinct().map(String::valueOf).collect(Collectors.joining(",")));
            }
        }
        if (relateIds.isEmpty()) {
            return List.of();
        }
        Map<String, Object> queryParams = new HashMap<>();
        queryParams.put("ids", relateIds.stream().map(String::valueOf).collect(Collectors.joining(",")));
        List<Map<String, Object>> rows = sysLcDataMapper.selectList(tableConfig.getTable(), null, queryParams,
                new HashMap<>(), null);
        // 过滤失效引用：中间表/物理列引用的 relate_id 对应行可能已被逻辑删除（del_flag != '0'），
        // selectList 查询不到；若不剔除，导入端重建中间表关系时会因映射缺失而终止导入
        Set<Long> existIds = new LinkedHashSet<>();
        if (rows != null) {
            for (Map<String, Object> row : rows) {
                Long rowId = Convert.toLong(row.get("id"));
                if (rowId != null) {
                    existIds.add(rowId);
                }
            }
        }
        if (existIds.size() < relateIds.size()) {
            List<Long> missing = relateIds.stream().filter(id -> !existIds.contains(id))
                    .collect(Collectors.toList());
            log.warn("导出报送数据时中间表关联子表 {} 存在失效引用（对应行已删除）, 失效 relateId: {}, 已剔除对应关系",
                    tableConfig.getTable(), missing);
            // 仅剔除当前字段的失效关系（同一子表可被多个父表字段引用，如 lc_jslxqr 的 bdhbsjslxqr/yhbsjslxqr，避免误删其他字段的有效关系）
            relations.removeIf(rel -> tableConfig.getRelationField().equals(rel.getField())
                    && tableConfig.getTable().equals(rel.getRelateTable())
                    && !existIds.contains(rel.getRelateId()));
            relateIds.removeIf(id -> !existIds.contains(id));
            // 父表行中该字段值同步收敛为存在的 relate_id（与 relations 段保持一致，保证 XML 自洽）
            for (Map<String, Object> parentRow : parentRows) {
                Object physical = parentRow.get(tableConfig.getRelationField());
                if (physical == null || StringUtils.isEmpty(physical.toString())) {
                    continue;
                }
                List<String> valid = new ArrayList<>();
                for (String idStr : physical.toString().split(",")) {
                    String t = idStr.trim();
                    if (StringUtils.isNumeric(t) && existIds.contains(Long.parseLong(t))) {
                        valid.add(t);
                    }
                }
                if (valid.isEmpty()) {
                    parentRow.remove(tableConfig.getRelationField());
                } else {
                    parentRow.put(tableConfig.getRelationField(), String.join(",", valid));
                }
            }
        }
        // 同一子表被多个父表/字段关联引用（如 lc_wdzlqk 同时被 lc_jswcqk.xgwd 与 lc_jcxxtbjd.ssfa 引用）时，
        // 合并已查询的行集，避免后续关联条目覆盖前一次结果导致数据丢失
        List<Map<String, Object>> existRows = tableRows.get(tableConfig.getTable());
        if (existRows != null && !existRows.isEmpty()) {
            Map<Long, Map<String, Object>> merged = new LinkedHashMap<>();
            for (Map<String, Object> row : existRows) {
                Long id = Convert.toLong(row.get("id"));
                if (id != null) {
                    merged.put(id, row);
                }
            }
            if (rows != null) {
                for (Map<String, Object> row : rows) {
                    Long id = Convert.toLong(row.get("id"));
                    if (id != null) {
                        merged.put(id, row);
                    }
                }
            }
            rows = new ArrayList<>(merged.values());
        }
        return rows;
    }

    /**
     * 获取表的上传组件字段列表（component_type 属于 upload/image-upload）
     */
    private List<String> getUploadFields(String tableName) {
        Long modelId = sysLcDataService.getModelIdByTableName(tableName);
        if (modelId == null) {
            return List.of();
        }
        List<SysLcModelColumn> columns = sysLcModelService.selectModelColumnList(modelId);
        if (columns == null || columns.isEmpty()) {
            return List.of();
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
     * 收集附件：合并中间表与物理列中的文件 ID，读取物理文件字节
     */
    private void collectAttachments(Map<String, List<Map<String, Object>>> tableRows,
            Map<String, List<String>> uploadFields, List<AttachmentInfo> attachments,
            Map<Long, byte[]> attachmentBytes) {
        for (Map.Entry<String, List<Map<String, Object>>> tableEntry : tableRows.entrySet()) {
            String tableName = tableEntry.getKey();
            List<String> fields = uploadFields.get(tableName);
            if (fields == null || fields.isEmpty()) {
                continue;
            }
            for (Map<String, Object> row : tableEntry.getValue()) {
                Long rowId = Convert.toLong(row.get("id"));
                if (rowId == null) {
                    continue;
                }
                for (String fieldName : fields) {
                    Set<Long> fileIds = resolveFileIds(tableName, rowId, fieldName, row.get(fieldName));
                    if (fileIds.isEmpty()) {
                        continue;
                    }
                    // 行数据中该字段统一输出为逗号分隔的文件 ID，供导入时替换重建
                    row.put(fieldName, fileIds.stream().map(String::valueOf).collect(Collectors.joining(",")));
                    for (Long fileId : fileIds) {
                        SysFileEntity file = sysFileService.selectById(fileId);
                        if (file == null) {
                            log.warn("导出报送数据时附件记录不存在, table: {}, recordId: {}, field: {}, fileId: {}",
                                    tableName, rowId, fieldName, fileId);
                            continue;
                        }
                        byte[] bytes = readFileBytes(file);
                        AttachmentInfo info = new AttachmentInfo(tableName, String.valueOf(rowId), fieldName, file);
                        attachments.add(info);
                        if (bytes != null) {
                            attachmentBytes.put(fileId, bytes);
                        } else {
                            log.warn("导出报送数据时附件文件缺失, table: {}, recordId: {}, field: {}, fileId: {}",
                                    tableName, rowId, fieldName, fileId);
                        }
                    }
                }
            }
        }
    }

    /**
     * 解析上传字段关联的文件 ID：中间表关系 + 物理列值（逗号分隔），去重
     */
    private Set<Long> resolveFileIds(String tableName, Long rowId, String fieldName, Object physicalValue) {
        Set<Long> fileIds = new LinkedHashSet<>();
        // 1. 中间表关系
        try {
            List<SysLcDataRelation> relations = sysLcDataRelationMapper.selectRelations(tableName, rowId, fieldName);
            if (relations != null) {
                for (SysLcDataRelation relation : relations) {
                    if (relation.getRelateId() != null) {
                        fileIds.add(relation.getRelateId());
                    }
                }
            }
        } catch (Exception e) {
            log.warn("查询附件中间表关系失败, table: {}, recordId: {}, error: {}", tableName, rowId, e.getMessage());
        }
        // 2. 物理列兜底（兼容历史数据）
        if (physicalValue != null && StringUtils.isNotEmpty(physicalValue.toString())) {
            for (String idStr : physicalValue.toString().split(",")) {
                if (StringUtils.isNumeric(idStr.trim())) {
                    fileIds.add(Long.parseLong(idStr.trim()));
                }
            }
        }
        return fileIds;
    }

    /**
     * 读取附件物理文件字节
     */
    private byte[] readFileBytes(SysFileEntity file) {
        try {
            String resource = file.getFilePath();
            if (StringUtils.isEmpty(resource) || !FileUtils.checkAllowDownload(resource)) {
                return null;
            }
            String localPath = Config.getProfilePath();
            String downloadPath = localPath + StringUtils.substringAfter(resource, Constants.RESOURCE_PREFIX);
            File target = new File(downloadPath);
            if (!target.exists() || !target.isFile()) {
                return null;
            }
            return Files.readAllBytes(Paths.get(downloadPath));
        } catch (Exception e) {
            log.warn("读取附件文件失败, fileId: {}, path: {}, error: {}", file.getId(), file.getFilePath(),
                    e.getMessage());
            return null;
        }
    }

    /**
     * 生成导出 XML
     */
    private String buildXml(String infotype, Map<String, List<Map<String, Object>>> tableRows,
            List<AttachmentInfo> attachments, List<RelationInfo> relations) {
        SimpleDateFormat dateFormat = new SimpleDateFormat(DATE_TIME_FORMAT);
        StringBuilder sb = new StringBuilder(1024);
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<report>\n");
        // 元信息
        sb.append("  <meta>\n");
        sb.append("    <infotype>").append(escapeXml(infotype)).append("</infotype>\n");
        sb.append("    <exportTime>").append(dateFormat.format(new Date())).append("</exportTime>\n");
        sb.append("    <schemaVersion>1.0</schemaVersion>\n");
        sb.append("  </meta>\n");
        // 表数据
        sb.append("  <tables>\n");
        for (Map.Entry<String, List<Map<String, Object>>> tableEntry : tableRows.entrySet()) {
            sb.append("    <table name=\"").append(tableEntry.getKey()).append("\">\n");
            for (Map<String, Object> row : tableEntry.getValue()) {
                sb.append("      <row>\n");
                for (Map.Entry<String, Object> fieldEntry : row.entrySet()) {
                    String key = fieldEntry.getKey();
                    Object val = fieldEntry.getValue();
                    if (val == null) {
                        continue;
                    }
                    String strValue = formatValue(val, dateFormat);
                    if (strValue.isEmpty()) {
                        continue;
                    }
                    sb.append("        <").append(key).append(">").append(escapeXml(strValue))
                            .append("</").append(key).append(">\n");
                }
                sb.append("      </row>\n");
            }
            sb.append("    </table>\n");
        }
        sb.append("  </tables>\n");
        // 中间表关系（供导入重建 sys_lc_data_relation）
        sb.append("  <relations>\n");
        for (RelationInfo rel : relations) {
            sb.append("    <relation mainTable=\"").append(rel.getMainTable())
                    .append("\" mainId=\"").append(rel.getMainId())
                    .append("\" field=\"").append(rel.getField())
                    .append("\" relateTable=\"").append(rel.getRelateTable())
                    .append("\" relateId=\"").append(rel.getRelateId())
                    .append("\"/>\n");
        }
        sb.append("  </relations>\n");
        // 附件元数据
        sb.append("  <attachments>\n");
        for (AttachmentInfo att : attachments) {
            SysFileEntity file = att.getFile();
            sb.append("    <attachment table=\"").append(att.getTable())
                    .append("\" recordId=\"").append(att.getRecordId())
                    .append("\" field=\"").append(att.getField())
                    .append("\" fileId=\"").append(file.getId())
                    .append("\" fileName=\"").append(escapeXml(file.getOriginalName() == null ? "" : file.getOriginalName()))
                    .append("\" fileSize=\"").append(file.getFileSize() == null ? 0 : file.getFileSize())
                    .append("\" fileExt=\"").append(escapeXml(file.getFileExt() == null ? "" : file.getFileExt()))
                    .append("\" filePath=\"").append(escapeXml(file.getFilePath() == null ? "" : file.getFilePath()))
                    .append("\"/>\n");
        }
        sb.append("  </attachments>\n");
        sb.append("</report>");
        return sb.toString();
    }

    /**
     * 字段值序列化：日期格式化为 yyyy-MM-dd HH:mm:ss，其余转字符串
     */
    private String formatValue(Object val, SimpleDateFormat dateFormat) {
        if (val instanceof Date) {
            return dateFormat.format((Date) val);
        }
        return String.valueOf(val);
    }

    /**
     * XML 特殊字符转义
     */
    private String escapeXml(String str) {
        if (str == null) {
            return "";
        }
        return str.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }

    /**
     * 构建导出文件名：{机构名称}_{报送年度}年{报送类型}.{xml|zip}
     */
    private String buildFileName(Map<String, Object> mainRow, String infotype, String ext) {
        String jgmc = String.valueOf(mainRow.get("jgmc") == null ? "报送数据" : mainRow.get("jgmc"));
        String reportyear = String.valueOf(mainRow.get("reportyear") == null ? "" : mainRow.get("reportyear"));
        String base = jgmc + "_" + reportyear + "年" + infotype;
        // 去除文件名非法字符
        base = base.replaceAll("[\\\\/:*?\"<>|]", "_");
        return base + "." + ext;
    }

    /**
     * 写入响应：无附件输出 XML，有附件输出 ZIP
     */
    private void writeResponse(HttpServletResponse response, String xml, List<AttachmentInfo> attachments,
            Map<Long, byte[]> attachmentBytes, String fileName) throws IOException {
        FileUtils.setAttachmentResponseHeader(response, fileName);
        byte[] xmlBytes = xml.getBytes(StandardCharsets.UTF_8);
        if (attachments.isEmpty()) {
            response.setContentType("application/xml;charset=utf-8");
            response.setContentLength(xmlBytes.length);
            response.getOutputStream().write(xmlBytes);
            return;
        }
        response.setContentType("application/zip");
        try (ZipOutputStream zos = new ZipOutputStream(response.getOutputStream())) {
            zos.putNextEntry(new ZipEntry(ZIP_ENTRY_XML));
            zos.write(xmlBytes);
            zos.closeEntry();
            for (AttachmentInfo att : attachments) {
                byte[] bytes = attachmentBytes.get(att.getFile().getId());
                if (bytes == null) {
                    continue;
                }
                String ext = att.getFile().getFileExt();
                String entryName = ZIP_ENTRY_ATTACH_DIR + att.getFile().getId()
                        + (StringUtils.isEmpty(ext) ? "" : "." + ext);
                zos.putNextEntry(new ZipEntry(entryName));
                zos.write(bytes);
                zos.closeEntry();
            }
        }
    }

    /**
     * 中间表关系信息
     */
    public static class RelationInfo {

        /** 父表名 */
        private final String mainTable;

        /** 父表记录 ID */
        private final Long mainId;

        /** 父表字段名 */
        private final String field;

        /** 子表名 */
        private final String relateTable;

        /** 子表记录 ID */
        private final Long relateId;

        public RelationInfo(String mainTable, Long mainId, String field, String relateTable, Long relateId) {
            this.mainTable = mainTable;
            this.mainId = mainId;
            this.field = field;
            this.relateTable = relateTable;
            this.relateId = relateId;
        }

        public String getMainTable() {
            return mainTable;
        }

        public Long getMainId() {
            return mainId;
        }

        public String getField() {
            return field;
        }

        public String getRelateTable() {
            return relateTable;
        }

        public Long getRelateId() {
            return relateId;
        }
    }

    /**
     * 附件元信息
     */
    public static class AttachmentInfo {

        /** 附件所属表名 */
        private final String table;

        /** 附件所属记录 ID（导出系统原 ID） */
        private final String recordId;

        /** 附件所属上传字段名 */
        private final String field;

        /** 附件记录 */
        private final SysFileEntity file;

        public AttachmentInfo(String table, String recordId, String field, SysFileEntity file) {
            this.table = table;
            this.recordId = recordId;
            this.field = field;
            this.file = file;
        }

        public String getTable() {
            return table;
        }

        public String getRecordId() {
            return recordId;
        }

        public String getField() {
            return field;
        }

        public SysFileEntity getFile() {
            return file;
        }
    }
}
