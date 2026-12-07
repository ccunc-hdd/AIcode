package com.huidiandian.lowcode.service.impl.helper;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcResourceAllocConfig;
import com.huidiandian.lowcode.mapper.SysLcModelColumnMapper;
import com.huidiandian.lowcode.mapper.SysLcModelTableMapper;
import com.huidiandian.lowcode.service.IResourceAllocFieldDesigner;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 资源分配工作台：主/子模块分配表生成器
 * <p>
 * 基础字段严格按资源分配工作台的需求定义，业务字段由大模型根据配置信息与
 * 用户填写的业务字段说明生成（提示词模板存放在 ai_prompt 表中）。
 */
@Component
public class ResourceAllocTableGenerator {

    private static final Logger log = LoggerFactory.getLogger(ResourceAllocTableGenerator.class);

    /** 分配表业务字段设计提示词模板ID（ai_prompt.id） */
    private static final Long FIELD_PROMPT_ID = 352030000000000001L;

    /** 合法字段物理名：小写字母开头，仅含小写字母、数字与下划线 */
    private static final Pattern COLUMN_NAME_PATTERN = Pattern.compile("^[a-z][a-z0-9_]{1,40}$");

    private static final int MAX_BUSINESS_COLUMNS = 20;

    /** 主模块分配表基础字段（字段名 -> [类型, 注释]） */
    private static final Map<String, String[]> MAIN_BASE_COLUMNS = new LinkedHashMap<>();

    /** 子模块分配表基础字段 */
    private static final Map<String, String[]> SUB_BASE_COLUMNS = new LinkedHashMap<>();

    static {
        MAIN_BASE_COLUMNS.put("id", new String[] {"bigint NOT NULL", "主键ID"});
        MAIN_BASE_COLUMNS.put("resource_table", new String[] {"varchar(100) NOT NULL", "资源模块表名"});
        MAIN_BASE_COLUMNS.put("resource_id", new String[] {"bigint NOT NULL", "资源数据ID"});
        MAIN_BASE_COLUMNS.put("user_id", new String[] {"bigint NOT NULL", "用户ID"});
        MAIN_BASE_COLUMNS.put("dept_id", new String[] {"bigint NULL", "用户部门ID"});
        MAIN_BASE_COLUMNS.put("unit_id", new String[] {"bigint NULL", "用户单位ID"});
        MAIN_BASE_COLUMNS.put("alloc_status", new String[] {"char(1) NULL DEFAULT '1'", "分配状态：1已分配 2已取消"});
        MAIN_BASE_COLUMNS.put("alloc_time", new String[] {"datetime NULL", "分配时间"});
        MAIN_BASE_COLUMNS.put("cancel_time", new String[] {"datetime NULL", "取消时间"});
        MAIN_BASE_COLUMNS.put("use_duration", new String[] {"int NULL DEFAULT 0", "使用时长(秒)"});
        MAIN_BASE_COLUMNS.put("use_start_time", new String[] {"datetime NULL", "开始使用时间"});
        MAIN_BASE_COLUMNS.put("use_last_time", new String[] {"datetime NULL", "最后使用时间"});

        SUB_BASE_COLUMNS.put("id", new String[] {"bigint NOT NULL", "主键ID"});
        SUB_BASE_COLUMNS.put("resource_table", new String[] {"varchar(100) NOT NULL", "资源模块表名"});
        SUB_BASE_COLUMNS.put("resource_id", new String[] {"bigint NOT NULL", "资源数据ID"});
        SUB_BASE_COLUMNS.put("sub_table", new String[] {"varchar(100) NOT NULL", "子模块表名"});
        SUB_BASE_COLUMNS.put("sub_id", new String[] {"bigint NOT NULL", "子模块数据ID"});
        SUB_BASE_COLUMNS.put("user_id", new String[] {"bigint NOT NULL", "用户ID"});
        SUB_BASE_COLUMNS.put("dept_id", new String[] {"bigint NULL", "用户部门ID"});
        SUB_BASE_COLUMNS.put("unit_id", new String[] {"bigint NULL", "用户单位ID"});
        SUB_BASE_COLUMNS.put("alloc_status", new String[] {"char(1) NULL DEFAULT '1'", "分配状态：1已分配 2已取消"});
        SUB_BASE_COLUMNS.put("alloc_time", new String[] {"datetime NULL", "分配时间"});
        SUB_BASE_COLUMNS.put("use_duration", new String[] {"int NULL DEFAULT 0", "使用时长(秒)"});
        SUB_BASE_COLUMNS.put("use_start_time", new String[] {"datetime NULL", "开始使用时间"});
        SUB_BASE_COLUMNS.put("use_last_time", new String[] {"datetime NULL", "最后使用时间"});
        SUB_BASE_COLUMNS.put("session_start_time", new String[] {"datetime NULL", "本次开始时间"});
        SUB_BASE_COLUMNS.put("session_end_time", new String[] {"datetime NULL", "本次结束时间"});
    }

    @Autowired
    private SysLcModelTableMapper modelTableMapper;

    @Autowired
    private SysLcModelColumnMapper modelColumnMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private IResourceAllocFieldDesigner fieldDesigner;

    /**
     * 创建（或复用）主模块分配表与子模块分配表
     *
     * @param config 资源分配工作台配置
     * @return key: mainTable / subTable，value: 表名
     */
    public Map<String, String> buildTables(SysLcResourceAllocConfig config) {
        if (config.getMainModelId() == null) {
            throw new ServiceException("请先选择资源模块");
        }
        SysLcModelTable mainModel = modelTableMapper.selectById(config.getMainModelId());
        if (mainModel == null) {
            throw new ServiceException("资源模块不存在，请重新选择");
        }
        SysLcModelTable subModel = null;
        if (config.getSubModelId() != null) {
            subModel = modelTableMapper.selectById(config.getSubModelId());
        }

        String mainTable = mainModel.getTableName() + "_alloc";
        String subTable = null;
        if (subModel != null) {
            String candidate = subModel.getTableName() + "_alloc";
            // 同一模块在不同配置中可能分别作为主模块与子模块：按模块表名生成的分配表名会重复，
            // 而两类分配表结构不同（子表含 sub_table/sub_id），复用会导致数据服务 SQL 执行失败。
            // 因此当目标表已存在但不是子表结构时，追加主模块表名以区分。
            if (!candidate.equals(mainTable) && isExistingNonSubTable(candidate)) {
                String renamed = mainModel.getTableName() + "_" + subModel.getTableName() + "_alloc";
                log.warn("[ResourceAlloc] 子模块分配表 {} 已存在且不是子模块分配表结构，改用 {} 以免结构冲突",
                        candidate, renamed);
                candidate = renamed;
            }
            subTable = candidate;
        }
        Map<String, String> result = new LinkedHashMap<>();

        if (modelTableMapper.checkPhysicalTableExists(mainTable) > 0) {
            log.info("[ResourceAlloc] 主模块分配表已存在，跳过建表: {}", mainTable);
        } else {
            List<ColumnDef> business = designBusinessColumns(config, mainModel, subModel, mainTable, "主模块分配表",
                    MAIN_BASE_COLUMNS.keySet());
            String ddl = buildCreateSql(mainTable, config.getConfigName() + "-主模块分配表", MAIN_BASE_COLUMNS, business, "resource_id", "user_id");
            jdbcTemplate.execute(ddl);
            log.info("[ResourceAlloc] 主模块分配表创建成功: {}，业务字段 {} 个", mainTable, business.size());
        }
        result.put("mainTable", mainTable);

        if (subTable != null) {
            if (modelTableMapper.checkPhysicalTableExists(subTable) > 0) {
                log.info("[ResourceAlloc] 子模块分配表已存在，跳过建表: {}", subTable);
            } else {
                List<ColumnDef> business = designBusinessColumns(config, mainModel, subModel, subTable, "子模块分配表",
                        SUB_BASE_COLUMNS.keySet());
                String ddl = buildCreateSql(subTable, config.getConfigName() + "-子模块分配表", SUB_BASE_COLUMNS, business, "resource_id", "sub_id", "user_id");
                jdbcTemplate.execute(ddl);
                log.info("[ResourceAlloc] 子模块分配表创建成功: {}，业务字段 {} 个", subTable, business.size());
            }
            result.put("subTable", subTable);
        }
        return result;
    }

    /**
     * 判断目标表是否已存在且不属于子模块分配表结构（缺少 sub_id 列）
     */
    private boolean isExistingNonSubTable(String tableName) {
        if (modelTableMapper.checkPhysicalTableExists(tableName) <= 0) {
            return false;
        }
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() "
                        + "AND table_name = ? AND column_name = 'sub_id'",
                Integer.class, tableName);
        return count == null || count == 0;
    }

    /**
     * 调用大模型设计分配表业务字段
     *
     * @param config       配置
     * @param mainModel    资源模块
     * @param subModel     子资源模块（可为空）
     * @param allocTable   目标分配表名
     * @param tableRole    分配表角色描述
     * @param baseColumns  基础字段名集合（避免重复生成）
     * @return 业务字段定义列表
     */
    private List<ColumnDef> designBusinessColumns(SysLcResourceAllocConfig config, SysLcModelTable mainModel,
            SysLcModelTable subModel, String allocTable, String tableRole, Set<String> baseColumns) {
        String template = queryPromptTemplate();
        String prompt = fillTemplate(template, config, mainModel, subModel, allocTable, tableRole);
        log.info("[ResourceAlloc] 调用大模型设计 {} 的业务字段，提示词长度 {} 字符", allocTable, prompt.length());
        String aiText = fieldDesigner.designFields(prompt);
        List<ColumnDef> columns = parseColumns(aiText, baseColumns);
        if (columns.isEmpty()) {
            throw new ServiceException("大模型未返回有效的业务字段定义，请检查业务字段说明后重试");
        }
        return columns;
    }

    /**
     * 读取提示词模板内容
     */
    private String queryPromptTemplate() {
        try {
            String content = jdbcTemplate.queryForObject(
                    "SELECT content FROM ai_prompt WHERE id = ? AND del_flag = '0'", String.class, FIELD_PROMPT_ID);
            if (content == null || content.trim().isEmpty()) {
                throw new ServiceException("提示词模板为空");
            }
            return content;
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException("未找到分配表字段设计提示词模板（id=" + FIELD_PROMPT_ID + "），请先执行初始化脚本");
        }
    }

    /**
     * 替换提示词占位符
     */
    private String fillTemplate(String template, SysLcResourceAllocConfig config, SysLcModelTable mainModel,
            SysLcModelTable subModel, String allocTable, String tableRole) {
        String mainColumns = describeColumns(mainModel);
        String subColumns = subModel == null ? "（无子资源模块）" : describeColumns(subModel);
        StringBuilder baseColumns = new StringBuilder();
        Map<String, String[]> baseDefs = "子模块分配表".equals(tableRole) ? SUB_BASE_COLUMNS : MAIN_BASE_COLUMNS;
        for (Map.Entry<String, String[]> entry : baseDefs.entrySet()) {
            baseColumns.append(entry.getKey()).append("（").append(entry.getValue()[1]).append("）、");
        }
        String businessDesc = config.getBusinessFieldDesc() == null || config.getBusinessFieldDesc().trim().isEmpty()
                ? "（用户未填写，请按资源模块的实际业务自行推断）" : config.getBusinessFieldDesc().trim();

        return template
                .replace("{config_name}", nullToEmpty(config.getConfigName()))
                .replace("{main_module_name}", nullToEmpty(mainModel.getModuleName()))
                .replace("{main_module_table}", nullToEmpty(mainModel.getTableName()))
                .replace("{main_module_columns}", mainColumns)
                .replace("{sub_module_name}", subModel == null ? "（无）" : nullToEmpty(subModel.getModuleName()))
                .replace("{sub_module_table}", subModel == null ? "（无）" : nullToEmpty(subModel.getTableName()))
                .replace("{sub_module_columns}", subColumns)
                .replace("{business_field_desc}", businessDesc)
                .replace("{alloc_table_name}", allocTable)
                .replace("{alloc_table_role}", tableRole)
                .replace("{base_columns}", baseColumns.toString());
    }

    /**
     * 描述模型字段，供提示词使用
     */
    private String describeColumns(SysLcModelTable model) {
        List<SysLcModelColumn> columns = modelColumnMapper.selectByTableId(model.getId());
        if (columns == null || columns.isEmpty()) {
            return "（暂无字段元数据）";
        }
        StringBuilder sb = new StringBuilder();
        for (SysLcModelColumn column : columns) {
            if (column.getColumnName() == null) {
                continue;
            }
            sb.append(column.getColumnName()).append("（")
                    .append(column.getColumnComment() == null ? "" : column.getColumnComment()).append("）、");
        }
        return sb.length() == 0 ? "（暂无字段元数据）" : sb.toString();
    }

    /**
     * 解析大模型返回的业务字段定义
     */
    private List<ColumnDef> parseColumns(String aiText, Set<String> baseColumns) {
        String json = extractJson(aiText);
        if (json == null) {
            throw new ServiceException("无法解析大模型返回的业务字段定义");
        }
        JSONObject root = JSON.parseObject(json);
        JSONArray arr = root.getJSONArray("columns");
        if (arr == null) {
            throw new ServiceException("大模型返回结果中缺少 columns 字段");
        }
        Set<String> used = new HashSet<>(baseColumns);
        used.addAll(Arrays.asList("create_by", "create_time", "update_by", "update_time", "del_flag"));
        List<ColumnDef> result = new ArrayList<>();
        for (int i = 0; i < arr.size() && result.size() < MAX_BUSINESS_COLUMNS; i++) {
            JSONObject item = arr.getJSONObject(i);
            if (item == null) {
                continue;
            }
            String name = item.getString("name");
            String desc = item.getString("desc");
            String type = item.getString("type");
            if (name == null) {
                continue;
            }
            name = name.trim().toLowerCase();
            if (!COLUMN_NAME_PATTERN.matcher(name).matches() || used.contains(name)) {
                log.warn("[ResourceAlloc] 忽略非法或重复字段名: {}", name);
                continue;
            }
            used.add(name);
            ColumnDef def = new ColumnDef();
            def.setName(name);
            def.setComment(desc == null || desc.trim().isEmpty() ? name : desc.trim());
            def.setMysqlType(mapMysqlType(type));
            result.add(def);
        }
        return result;
    }

    /**
     * 从大模型返回文本中提取 JSON 对象
     */
    private String extractJson(String aiText) {
        if (aiText == null) {
            return null;
        }
        String text = aiText.trim();
        if (text.startsWith("```")) {
            int first = text.indexOf('{');
            int last = text.lastIndexOf('}');
            if (first >= 0 && last > first) {
                text = text.substring(first, last + 1);
            }
        }
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start < 0 || end <= start) {
            return null;
        }
        return text.substring(start, end + 1);
    }

    /**
     * 业务字段类型映射为 MySQL 类型
     */
    private String mapMysqlType(String type) {
        String t = type == null ? "" : type.trim();
        if (t.contains("多行文本") || t.equalsIgnoreCase("text")) {
            return "text";
        }
        if (t.contains("小数") || t.contains("金额") || t.contains("decimal")) {
            return "decimal(12,2)";
        }
        if (t.contains("数字") || t.contains("整数") || t.equalsIgnoreCase("int") || t.equalsIgnoreCase("bigint")) {
            return "int";
        }
        if (t.contains("日期") || t.contains("时间") || t.equalsIgnoreCase("datetime")) {
            return "datetime";
        }
        if (t.contains("开关") || t.contains("boolean")) {
            return "char(1)";
        }
        return "varchar(255)";
    }

    /**
     * 组装建表 DDL
     */
    private String buildCreateSql(String tableName, String tableComment, Map<String, String[]> baseColumns,
            List<ColumnDef> businessColumns, String... indexColumns) {
        StringBuilder sb = new StringBuilder();
        sb.append("CREATE TABLE `").append(tableName).append("` (\n");
        for (Map.Entry<String, String[]> entry : baseColumns.entrySet()) {
            sb.append("  `").append(entry.getKey()).append("` ").append(entry.getValue()[0])
                    .append(" COMMENT '").append(entry.getValue()[1]).append("',\n");
        }
        for (ColumnDef def : businessColumns) {
            sb.append("  `").append(def.getName()).append("` ").append(def.getMysqlType())
                    .append(" NULL COMMENT '").append(def.getComment().replace("'", "")).append("',\n");
        }
        sb.append("  `create_by` varchar(64) NULL COMMENT '创建者',\n");
        sb.append("  `create_time` datetime NULL COMMENT '创建时间',\n");
        sb.append("  `update_by` varchar(64) NULL COMMENT '更新者',\n");
        sb.append("  `update_time` datetime NULL COMMENT '更新时间',\n");
        sb.append("  `del_flag` char(1) NULL DEFAULT '0' COMMENT '逻辑删除标识（0存在 2删除）',\n");
        sb.append("  PRIMARY KEY (`id`) USING BTREE");
        for (String indexColumn : indexColumns) {
            if (baseColumns.containsKey(indexColumn)) {
                sb.append(",\n  KEY `idx_").append(indexColumn).append("` (`").append(indexColumn).append("`) USING BTREE");
            }
        }
        sb.append("\n) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '")
                .append(tableComment).append("' ROW_FORMAT = DYNAMIC");
        return sb.toString();
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    /**
     * 业务字段定义
     */
    private static class ColumnDef {
        private String name;
        private String comment;
        private String mysqlType;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getComment() {
            return comment;
        }

        public void setComment(String comment) {
            this.comment = comment;
        }

        public String getMysqlType() {
            return mysqlType;
        }

        public void setMysqlType(String mysqlType) {
            this.mysqlType = mysqlType;
        }
    }
}
