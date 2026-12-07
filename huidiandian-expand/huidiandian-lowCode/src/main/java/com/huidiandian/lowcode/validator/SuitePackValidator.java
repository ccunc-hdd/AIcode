package com.huidiandian.lowcode.validator;

import com.alibaba.druid.sql.SQLUtils;
import com.alibaba.druid.sql.ast.SQLStatement;
import com.alibaba.druid.sql.visitor.SchemaStatVisitor;
import com.alibaba.druid.stat.TableStat;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import java.util.*;

/**
 * 后端级联依赖解析与强校验引擎
 * 遵守《阿里巴巴 Java 开发手册》规范
 */
@Component
public class SuitePackValidator {

    private static final Logger log = LoggerFactory.getLogger(SuitePackValidator.class);

    /**
     * 执行套件打包前的全方位强校验
     *
     * @param suiteCode      套件唯一编码
     * @param dependencies    依赖的套件编码列表
     * @param modelTables     模型表元数据列表
     * @param columns         各模型表字段列元数据列表
     * @param dataServices    关联的数据服务列表
     * @param ownedTables     套件内随包分发的非模型表（如资源分配表），校验数据服务 SQL 时视同套件自有表
     */
    public void validatePackScope(String suiteCode, List<String> dependencies, 
                                  List<SysLcModelTable> modelTables, 
                                  List<SysLcModelColumn> columns, 
                                  List<SysLcDataService> dataServices,
                                  List<String> ownedTables) {
        String expectedPrefix = "lc_" + suiteCode.toLowerCase() + "_";
        List<String> errorLogs = new ArrayList<>();

        if (modelTables == null || modelTables.isEmpty()) {
            return;
        }

        // 收集本套件自身包含的模型表名（小写）
        Set<String> ownTableNames = new HashSet<>();
        for (SysLcModelTable table : modelTables) {
            if (table.getTableName() != null) {
                ownTableNames.add(table.getTableName().toLowerCase().trim());
            }
        }
        // 资源分配表等随包分发的表不由模型元数据声明，其数据服务 SQL 引用的就是套件自有表
        if (ownedTables != null) {
            for (String ownedTable : ownedTables) {
                if (ownedTable != null && !ownedTable.trim().isEmpty()) {
                    ownTableNames.add(ownedTable.toLowerCase().trim());
                }
            }
        }

        // 1. 校验模型物理表命名空间：必须以 lc_ 开头且不能是系统公共表
        for (SysLcModelTable table : modelTables) {
            String tableName = table.getTableName();
            if (tableName == null || !tableName.toLowerCase().startsWith("lc_") || isSystemTable(tableName)) {
                errorLogs.add(String.format("模型表 [%s] 命名空间非法：必须以 [lc_] 开头且不能是系统公共表！", tableName));
            }
        }

        // 2. 校验字段列关联表 (relate)
        if (columns != null) {
            for (SysLcModelColumn col : columns) {
                String relateTable = col.getRelate();
                if (relateTable != null && !relateTable.trim().isEmpty()) {
                    String lowerRelate = relateTable.toLowerCase().trim();
                    // 如果不是系统表，且不属于本套件自身的表，则校验其外部依赖
                    if (!isSystemTable(lowerRelate) && !ownTableNames.contains(lowerRelate)) {
                        // 如果它也不符合本套件的代码命名规范前缀且不等于主表名，则需要检查依赖
                        if (!lowerRelate.startsWith(expectedPrefix) 
                                && !lowerRelate.equals("lc_" + suiteCode.toLowerCase())
                                && !lowerRelate.endsWith("_" + suiteCode.toLowerCase())) {
                            if (!isDependencyDeclared(lowerRelate, dependencies)) {
                                errorLogs.add(String.format("字段 [%s.%s] 关联了外部表 [%s]，但未在依赖列表中声明此表所属套件！", 
                                        col.getTableName(), col.getColumnName(), relateTable));
                            }
                        }
                    }
                }
            }
        }

        // 3. 校验数据服务 SQL 表名引用 (基于 Druid AST 解析)
        if (dataServices != null) {
            for (SysLcDataService ds : dataServices) {
                String executeSql = ds.getCustomSql();
                if (executeSql == null || executeSql.trim().isEmpty()) {
                    continue;
                }
                try {
                    List<SQLStatement> stmtList = SQLUtils.parseStatements(executeSql, "mysql");
                    SchemaStatVisitor visitor = SQLUtils.createSchemaStatVisitor(com.alibaba.druid.DbType.mysql);
                    for (SQLStatement stmt : stmtList) {
                        stmt.accept(visitor);
                    }
                    Map<TableStat.Name, TableStat> tables = visitor.getTables();
                    if (tables != null) {
                        for (TableStat.Name name : tables.keySet()) {
                            String table = name.getName();
                            String lowerTable = table.toLowerCase().trim();
                            // 如果不是系统表，且不属于本套件自身的表，则校验其外部依赖
                            if (!isSystemTable(lowerTable) && !ownTableNames.contains(lowerTable)) {
                                if (!lowerTable.startsWith(expectedPrefix) 
                                        && !lowerTable.equals("lc_" + suiteCode.toLowerCase())
                                        && !lowerTable.endsWith("_" + suiteCode.toLowerCase())) {
                                    if (!isDependencyDeclared(lowerTable, dependencies)) {
                                        errorLogs.add(String.format("数据服务 [%s](%s) SQL 关联了外部表 [%s]，但未在依赖列表中声明此表所属套件！", 
                                                ds.getName(), ds.getCode(), table));
                                    }
                                }
                            }
                        }
                    }
                } catch (Exception e) {
                    log.warn("数据服务 SQL 解析异常, sql: {}, err: {}", executeSql, e.getMessage());
                    // 语法解析错，可能是写了 Mybatis 动态标签的 SQL，进行退化后的正则匹配或简单包含校验
                    String cleanSql = executeSql.replaceAll("<[^>]+>", " "); // 去掉 xml 标签
                    boolean foundViolation = false;
                    for (String table : getPossibleTables(cleanSql)) {
                        String lowerTable = table.toLowerCase().trim();
                        if (lowerTable.startsWith("lc_") && !ownTableNames.contains(lowerTable)) {
                            if (!lowerTable.startsWith(expectedPrefix) 
                                    && !lowerTable.equals("lc_" + suiteCode.toLowerCase())
                                    && !lowerTable.endsWith("_" + suiteCode.toLowerCase())) {
                                if (!isDependencyDeclared(lowerTable, dependencies)) {
                                    errorLogs.add(String.format("数据服务 [%s] 动态SQL解析匹配到外部表 [%s]，但未声明依赖！", 
                                            ds.getCode(), table));
                                    foundViolation = true;
                                }
                            }
                        }
                    }
                    if (!foundViolation) {
                        log.info("数据服务 动态SQL 宽松匹配通过");
                    }
                }
            }
        }

        // 4. 汇总抛出错误
        if (!errorLogs.isEmpty()) {
            throw new ServiceException("【应用套件打包校验失败】:\n" + String.join("\n", errorLogs));
        }
    }

    private boolean isSystemTable(String tableName) {
        if (tableName == null) {
            return false;
        }
        String lower = tableName.toLowerCase();
        return lower.startsWith("sys_") || lower.startsWith("gen_") || "ry_config".equals(lower);
    }

    /**
     * 前缀匹配依赖：若 dependencies 含有 "kq"，表名等于 "lc_kq" 或以 "lc_kq_" 开头则说明已声明依赖
     */
    private boolean isDependencyDeclared(String tableName, List<String> declaredDependencies) {
        if (tableName == null || declaredDependencies == null || declaredDependencies.isEmpty()) {
            return false;
        }
        String lowerTable = tableName.toLowerCase().trim();
        for (String dep : declaredDependencies) {
            if (dep != null && !dep.trim().isEmpty()) {
                String lowerDep = dep.trim().toLowerCase();
                if (lowerTable.equals("lc_" + lowerDep) 
                        || lowerTable.startsWith("lc_" + lowerDep + "_") 
                        || lowerTable.endsWith("_" + lowerDep)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 针对动态 SQL，通过提取可能包含表名的字符串子段进行简单匹配
     */
    private Set<String> getPossibleTables(String sql) {
        Set<String> tables = new HashSet<>();
        // 使用正则或分词提取单词
        String[] words = sql.split("\\s+");
        for (int i = 0; i < words.length; i++) {
            String word = words[i].replaceAll("[`,;()\\'\"]", "");
            if (word.startsWith("lc_") || word.startsWith("LC_")) {
                tables.add(word);
            }
        }
        return tables;
    }
}
