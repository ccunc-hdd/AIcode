package com.huidiandian.lowcode.helper;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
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

    @Autowired
    private SysVisitorRegisterConfigMapper configMapper;

    @Autowired
    private ISysUserService userService;

    /**
     * 数据服务非查询 SQL 执行成功后调用。
     */
    public void afterDataServiceWrite(String sql, Map<String, Object> params) {
        if (StringUtils.isEmpty(sql) || params == null || params.isEmpty()) {
            return;
        }
        String lowSql = sql.toLowerCase();
        if (!lowSql.contains("update ")) {
            return;
        }
        List<SysVisitorRegisterConfig> configs;
        try {
            configs = configMapper.selectActiveWithTable();
        } catch (Exception e) {
            // 表未建时不影响数据服务主流程
            log.debug("自定义注册回写跳过（配置表不可用）: {}", e.getMessage());
            return;
        }
        if (configs == null || configs.isEmpty()) {
            return;
        }
        for (SysVisitorRegisterConfig config : configs) {
            String table = config.getTableName();
            if (StringUtils.isEmpty(table)) {
                continue;
            }
            if (!lowSql.contains(table.toLowerCase())) {
                continue;
            }
            try {
                syncOne(config, params);
            } catch (Exception e) {
                log.warn("自定义注册回写用户失败, pageCode={}, table={}: {}",
                        config.getPageCode(), table, e.getMessage());
            }
        }
    }

    private void syncOne(SysVisitorRegisterConfig config, Map<String, Object> params) {
        JSONObject root = VisitorRegisterMappingSupport.parseMappingRoot(config.getFieldMapping());
        List<JSONObject> syncMappings = VisitorRegisterMappingSupport.listSyncOnBizUpdate(root);
        if (syncMappings.isEmpty()) {
            return;
        }
        String linkCol = root.getString("userLinkColumn");
        if (StringUtils.isEmpty(linkCol)) {
            linkCol = "user_id";
        }
        Long userId = VisitorRegisterMappingSupport.parseLong(
                VisitorRegisterMappingSupport.resolveParam(params, linkCol));
        if (userId == null) {
            log.debug("自定义注册回写跳过：未找到关联用户列 {} 参数", linkCol);
            return;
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
            Object value = VisitorRegisterMappingSupport.resolveParam(params, bizColumn);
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
        }
    }
}
