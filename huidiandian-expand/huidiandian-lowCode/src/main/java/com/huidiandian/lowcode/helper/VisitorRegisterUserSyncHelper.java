package com.huidiandian.lowcode.helper;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.core.domain.entity.SysUser;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysVisitorRegisterConfig;
import com.huidiandian.lowcode.mapper.SysVisitorRegisterConfigMapper;
import com.huidiandian.system.service.ISysUserService;

/**
 * 业务表更新后，按注册字段映射回写 sys_user（业务表为源）。
 */
@Component
public class VisitorRegisterUserSyncHelper {

    private static final Logger log = LoggerFactory.getLogger(VisitorRegisterUserSyncHelper.class);

    private static final Pattern SAFE_IDENT = Pattern.compile("^[a-zA-Z_][a-zA-Z0-9_]*$");

    @Autowired
    private SysVisitorRegisterConfigMapper configMapper;

    @Autowired
    private ISysUserService userService;

    @Autowired
    private NamedParameterJdbcTemplate namedParameterJdbcTemplate;

    /**
     * 数据服务非查询 SQL 执行成功后调用。
     */
    public void afterDataServiceWrite(String sql, Map<String, Object> params) {
        if (StringUtils.isEmpty(sql) || params == null || params.isEmpty()) {
            return;
        }
        String lowSql = sql.toLowerCase(Locale.ROOT);
        if (!lowSql.contains("update ")) {
            return;
        }
        List<SysVisitorRegisterConfig> configs = loadActiveConfigs();
        if (configs.isEmpty()) {
            return;
        }
        for (SysVisitorRegisterConfig config : configs) {
            String table = config.getTableName();
            if (StringUtils.isEmpty(table) || !SAFE_IDENT.matcher(table).matches()) {
                continue;
            }
            if (!tableMatched(lowSql, table)) {
                continue;
            }
            trySync(config, params);
        }
    }

    /**
     * 低代码表单修改成功后调用（PUT /lowCode/data/{table}/{id}）。
     * 这是业务回写的主路径：表单页不走自定义 SQL 数据服务。
     */
    public void afterBizTableUpdate(String tableName, Long id, Map<String, Object> updatedFields) {
        if (StringUtils.isEmpty(tableName) || id == null || !SAFE_IDENT.matcher(tableName).matches()) {
            return;
        }
        List<SysVisitorRegisterConfig> configs = loadActiveConfigs();
        if (configs.isEmpty()) {
            return;
        }
        String target = tableName.toLowerCase(Locale.ROOT);
        for (SysVisitorRegisterConfig config : configs) {
            String table = config.getTableName();
            if (StringUtils.isEmpty(table) || !target.equalsIgnoreCase(table)) {
                continue;
            }
            Map<String, Object> params = new HashMap<>();
            if (updatedFields != null) {
                params.putAll(updatedFields);
            }
            params.put("id", id);
            trySync(config, params);
        }
    }

    private List<SysVisitorRegisterConfig> loadActiveConfigs() {
        try {
            List<SysVisitorRegisterConfig> configs = configMapper.selectActiveWithTable();
            return configs != null ? configs : List.of();
        } catch (Exception e) {
            log.debug("自定义注册回写跳过（配置表不可用）: {}", e.getMessage());
            return List.of();
        }
    }

    private void trySync(SysVisitorRegisterConfig config, Map<String, Object> params) {
        try {
            syncOne(config, params);
        } catch (Exception e) {
            log.warn("自定义注册回写用户失败, pageCode={}, table={}: {}",
                    config.getPageCode(), config.getTableName(), e.getMessage());
        }
    }

    private boolean tableMatched(String lowSql, String table) {
        String t = table.toLowerCase(Locale.ROOT);
        // 兼容 `table` / table 及前后非标识字符边界，避免短表名误匹配
        int idx = 0;
        while ((idx = lowSql.indexOf(t, idx)) >= 0) {
            char before = idx == 0 ? ' ' : lowSql.charAt(idx - 1);
            char after = idx + t.length() >= lowSql.length() ? ' ' : lowSql.charAt(idx + t.length());
            if (!isIdentChar(before) && !isIdentChar(after)) {
                return true;
            }
            idx += t.length();
        }
        return false;
    }

    private boolean isIdentChar(char c) {
        return (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_';
    }

    private void syncOne(SysVisitorRegisterConfig config, Map<String, Object> params) {
        JSONObject root = VisitorRegisterMappingSupport.parseMappingRoot(config.getFieldMapping());
        List<JSONObject> syncMappings = VisitorRegisterMappingSupport.listSyncOnBizUpdate(root);
        if (syncMappings.isEmpty()) {
            return;
        }
        String table = config.getTableName();
        String linkCol = root.getString("userLinkColumn");
        if (StringUtils.isEmpty(linkCol)) {
            linkCol = "user_id";
        }
        if (!SAFE_IDENT.matcher(linkCol).matches()) {
            log.warn("自定义注册回写跳过：非法关联列名 {}", linkCol);
            return;
        }

        Long bizId = VisitorRegisterMappingSupport.parseLong(
                VisitorRegisterMappingSupport.resolveParam(params, "id"));
        Long userId = VisitorRegisterMappingSupport.parseLong(
                VisitorRegisterMappingSupport.resolveParam(params, linkCol));

        // 业务更新接口通常只传主键 id，不传 user_id：按主键回查关联用户
        Map<String, Object> row = null;
        if (bizId != null) {
            Set<String> cols = new HashSet<>();
            cols.add(linkCol);
            for (JSONObject m : syncMappings) {
                String bizColumn = m.getString("bizColumn");
                if (StringUtils.isNotEmpty(bizColumn) && SAFE_IDENT.matcher(bizColumn).matches()) {
                    cols.add(bizColumn);
                }
            }
            row = loadBizRow(table, bizId, cols);
            if (userId == null && row != null) {
                userId = VisitorRegisterMappingSupport.parseLong(
                        VisitorRegisterMappingSupport.resolveParam(row, linkCol));
            }
        }
        if (userId == null) {
            log.warn("自定义注册回写跳过：未解析到关联用户, pageCode={}, table={}, bizId={}",
                    config.getPageCode(), table, bizId);
            return;
        }

        // 以库中最新行为准，params 中同名字段覆盖（本趟更新值）
        Map<String, Object> source = new HashMap<>();
        if (row != null) {
            source.putAll(row);
        }
        // params 非空值覆盖（避免表单里 upload 被置 null 冲掉库中有效值）
        for (Map.Entry<String, Object> e : params.entrySet()) {
            if (e.getKey() != null && e.getValue() != null) {
                source.put(e.getKey(), e.getValue());
            }
        }
        if (bizId != null) {
            source.put("id", bizId);
        }

        SysUser patch = new SysUser();
        patch.setId(userId);
        boolean changed = false;
        for (JSONObject m : syncMappings) {
            String userField = m.getString("userField");
            String bizColumn = m.getString("bizColumn");
            if (StringUtils.isEmpty(userField) || StringUtils.isEmpty(bizColumn)) {
                continue;
            }
            if ("userName".equals(userField) || "password".equals(userField)) {
                continue;
            }
            Object value = VisitorRegisterMappingSupport.resolveParam(source, bizColumn);
            if (value == null) {
                continue;
            }
            String str = String.valueOf(value);
            switch (userField) {
                case "nickName":
                    patch.setNickName(str);
                    changed = true;
                    break;
                case "email":
                    patch.setEmail(str);
                    changed = true;
                    break;
                case "phonenumber":
                    patch.setPhonenumber(str);
                    changed = true;
                    break;
                case "sex":
                    patch.setSex(str);
                    changed = true;
                    break;
                case "avatar":
                    patch.setAvatar(str);
                    changed = true;
                    break;
                default:
                    break;
            }
        }
        if (changed) {
            userService.updateUserProfile(patch);
            log.info("自定义注册回写用户成功, pageCode={}, userId={}, bizId={}",
                    config.getPageCode(), userId, bizId);
        } else {
            log.debug("自定义注册回写无字段变更, pageCode={}, userId={}", config.getPageCode(), userId);
        }
    }

    private Map<String, Object> loadBizRow(String table, Long bizId, Set<String> columns) {
        if (bizId == null || columns == null || columns.isEmpty()) {
            return null;
        }
        String colSql = columns.stream().sorted().collect(Collectors.joining(", "));
        String sql = "SELECT " + colSql + " FROM " + table + " WHERE id = :id LIMIT 1";
        Map<String, Object> queryParams = new HashMap<>(2);
        queryParams.put("id", bizId);
        try {
            List<Map<String, Object>> list = namedParameterJdbcTemplate.queryForList(sql, queryParams);
            if (list == null || list.isEmpty()) {
                return null;
            }
            return list.get(0);
        } catch (Exception e) {
            log.warn("自定义注册回写回查业务行失败, table={}, id={}: {}", table, bizId, e.getMessage());
            return null;
        }
    }
}
