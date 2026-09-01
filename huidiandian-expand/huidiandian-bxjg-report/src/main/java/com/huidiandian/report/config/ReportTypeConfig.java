package com.huidiandian.report.config;

import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;

import java.util.List;

/**
 * 报送类型表配置
 * <p>
 * 定义各报送类型导出/导入涉及的主表与关联表清单。
 * 子表通过外键字段（如 xxbsbh）关联主表 lc_jcxxtbjd 的记录 ID。
 * 后续新增报送类型（季度报送、年度验收等）在此扩展。
 *
 * @author huidiandian
 */
public enum ReportTypeConfig {

    /** 基础信息报送：主表 lc_jcxxtbjd，子表通过 xxbsbh 关联主表（含资源基础信息流水） */
    BASIC_REPORT("基础信息报送", "lc_jcxxtbjd",
            List.of(new TableConfig("lc_jgjcxx", "xxbsbh"),
                    new TableConfig("lc_ztxtxx", "xxbsbh"),
                    new TableConfig("lc_xtjcxx", "xxbsbh"),
                    new TableConfig("lc_zyjcxx", "xxbsbh"))),

    /** 年度改造计划报送：主表 lc_jcxxtbjd，子表通过 xxbsbh 关联主表 */
    ANNUAL_REFORM_REPORT("年度改造计划报送", "lc_jcxxtbjd",
            List.of(new TableConfig("lc_trjh", "xxbsbh"),
                    new TableConfig("lc_zycgjh", "xxbsbh"),
                    new TableConfig("lc_xtgzjh", "xxbsbh"))),

    /** 一季度信息报送：主表 lc_jcxxtbjd，子表通过 xxbsbh 关联主表 */
    Q1_REPORT("一季度信息报送", "lc_jcxxtbjd", quarterTables()),

    /** 二季度信息报送：主表 lc_jcxxtbjd，子表通过 xxbsbh 关联主表 */
    Q2_REPORT("二季度信息报送", "lc_jcxxtbjd", quarterTables()),

    /** 三季度信息报送：主表 lc_jcxxtbjd，子表通过 xxbsbh 关联主表 */
    Q3_REPORT("三季度信息报送", "lc_jcxxtbjd", quarterTables()),

    /** 四季度信息报送：主表 lc_jcxxtbjd，子表通过 xxbsbh 关联主表 */
    Q4_REPORT("四季度信息报送", "lc_jcxxtbjd", quarterTables()),

    /** 年度验收信息报送：主表 lc_jcxxtbjd；前段子表 xxbsbh 直接关联，后段子表经 sys_lc_data_relation 中间表关联 */
    ANNUAL_ACCEPTANCE_REPORT("年度验收信息报送", "lc_jcxxtbjd",
            List.of(
                    // 直接关联：xxbsbh = 主表 id
                    new TableConfig("lc_xcgzwcqk", "xxbsbh"),
                    new TableConfig("lc_zbwcqk", "xxbsbh"),
                    new TableConfig("lc_xctdlxqk", "xxbsbh"),
                    new TableConfig("lc_cgzbqk", "xxbsbh"),
                    new TableConfig("lc_xcjyfxqk", "xxbsbh"),
                    new TableConfig("lc_xcsjqk", "xxbsbh"),
                    new TableConfig("lc_kyzllsqk", "xxbsbh"),
                    new TableConfig("lc_ndrwzbwcqk", "xxbsbh"),
                    new TableConfig("lc_sxqkxq", "xxbsbh"),
                    new TableConfig("lc_jswcqk", "xxbsbh"),
                    new TableConfig("lc_gcgcp", "xxbsbh"),
                    new TableConfig("lc_sbcgblwcqk", "xxbsbh"),
                    // 中间表关联：lc_jswcqk 记录经 sys_lc_data_relation 关联
                    new TableConfig("lc_jslxqr", "lc_jswcqk", "bdhbsjslxqr"),
                    new TableConfig("lc_jslxqr", "lc_jswcqk", "yhbsjslxqr"),
                    new TableConfig("lc_wdzlqk", "lc_jswcqk", "xgwd"),
                    // 中间表关联：lc_wdzlqk 同时被主表 lc_jcxxtbjd.ssfa 字段引用
                    new TableConfig("lc_wdzlqk", "lc_jcxxtbjd", "ssfa"),
                    new TableConfig("lc_yyrjxx", "lc_jswcqk", "yyrjxxbdbs"),
                    new TableConfig("lc_yyrjxx", "lc_jswcqk", "yyrjxxybs"),
                    new TableConfig("lc_xtsyqk", "lc_jswcqk", "xtsyqk"),
                    // 中间表关联：lc_xtsyqk 记录经 sys_lc_data_relation 关联（二级）
                    new TableConfig("lc_xtsyqkywlqr", "lc_xtsyqk", "ywlqr"),
                    new TableConfig("lc_xtsyqksjlqr", "lc_xtsyqk", "sjlqr"),
                    new TableConfig("lc_xtsyqksjsyyhsqr", "lc_xtsyqk", "sjsyyhsqr")));

    /** 报送类型名称（与 lc_jcxxtbjd.infotype 字段值一致） */
    private final String infotype;

    /** 主表名 */
    private final String mainTable;

    /** 关联表清单 */
    private final List<TableConfig> tables;

    ReportTypeConfig(String infotype, String mainTable, List<TableConfig> tables) {
        this.infotype = infotype;
        this.mainTable = mainTable;
        this.tables = tables;
    }

    public String getInfotype() {
        return infotype;
    }

    public String getMainTable() {
        return mainTable;
    }

    public List<TableConfig> getTables() {
        return tables;
    }

    /**
     * 根据报送类型获取表配置
     *
     * @param infotype 报送类型名称
     * @return 报表配置
     */
    public static ReportTypeConfig getByInfotype(String infotype) {
        if (StringUtils.isEmpty(infotype)) {
            throw new ServiceException("报送类型不能为空");
        }
        for (ReportTypeConfig config : values()) {
            if (config.infotype.equals(infotype)) {
                return config;
            }
        }
        throw new ServiceException("暂不支持的报送类型: " + infotype);
    }

    /**
     * 季度报送子表清单：7 张表均通过 xxbsbh 关联主表 lc_jcxxtbjd
     * <p>
     * 使用静态方法而非静态字段，避免枚举常量初始化顺序导致字段未初始化。
     */
    private static List<TableConfig> quarterTables() {
        return List.of(new TableConfig("lc_ztjz", "xxbsbh"),
                new TableConfig("lc_cltdqk", "xxbsbh"),
                new TableConfig("lc_xttdqk", "xxbsbh"),
                new TableConfig("lc_xcryjcgtj", "xxbsbh"),
                new TableConfig("lc_xccpjdcgqk", "xxbsbh"),
                new TableConfig("lc_cpsywttz", "xxbsbh"),
                new TableConfig("lc_kyjssyqk", "xxbsbh"));
    }

    /**
     * 报表关联表配置
     * <p>
     * 支持两种关联方式：
     * 1. 直接关联：子表通过外键字段（如 xxbsbh）等值匹配主表记录 ID；
     * 2. 中间表关联：子表记录 ID 存于 sys_lc_data_relation.relate_id，
     *    通过 main_table / main_id / field_name 定位父表记录与字段。
     */
    public static class TableConfig {

        /** 子表名 */
        private final String table;

        /** 直接关联主表的外键字段名（如 xxbsbh）；中间表关联时为 null */
        private final String relateField;

        /** 中间表关联：父表名（sys_lc_data_relation.main_table） */
        private final String relationMainTable;

        /** 中间表关联：父表字段名（sys_lc_data_relation.field_name） */
        private final String relationField;

        public TableConfig(String table, String relateField) {
            this.table = table;
            this.relateField = relateField;
            this.relationMainTable = null;
            this.relationField = null;
        }

        public TableConfig(String table, String relationMainTable, String relationField) {
            this.table = table;
            this.relateField = null;
            this.relationMainTable = relationMainTable;
            this.relationField = relationField;
        }

        /** 是否通过 sys_lc_data_relation 中间表关联 */
        public boolean isRelationMode() {
            return relationMainTable != null;
        }

        public String getTable() {
            return table;
        }

        public String getRelateField() {
            return relateField;
        }

        public String getRelationMainTable() {
            return relationMainTable;
        }

        public String getRelationField() {
            return relationField;
        }
    }
}
