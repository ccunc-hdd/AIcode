package com.huidiandian.lowcode.service.impl;

import java.util.List;
import com.huidiandian.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.huidiandian.lowcode.mapper.SysLcDataServiceMapper;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.service.ISysLcDataServiceService;
import com.huidiandian.common.constant.UserConstants;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.service.ISysLcDataService;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import com.huidiandian.common.exception.ServiceException;
import java.util.Map;

/**
 * 数据服务Service业务层处理
 */
@Service
public class SysLcDataServiceServiceImpl implements ISysLcDataServiceService {
    @Autowired
    private SysLcDataServiceMapper sysLcDataServiceMapper;

    @Autowired
    private ISysLcDataService sysLcDataService;

    @Autowired
    private NamedParameterJdbcTemplate namedParameterJdbcTemplate;

    /**
     * 查询数据服务
     *
     * @param id 数据服务主键
     * @return 数据服务
     */
    @Override
    public SysLcDataService selectSysLcDataServiceById(Long id) {
        return sysLcDataServiceMapper.selectSysLcDataServiceById(id);
    }

    /**
     * 根据编码查询数据服务
     *
     * @param code 数据服务编码
     * @return 数据服务
     */
    @Override
    public SysLcDataService selectSysLcDataServiceByCode(String code) {
        return sysLcDataServiceMapper.selectSysLcDataServiceByCode(code);
    }

    /**
     * 查询数据服务列表
     *
     * @param sysLcDataService 数据服务
     * @return 数据服务
     */
    @Override
    public List<SysLcDataService> selectSysLcDataServiceList(SysLcDataService sysLcDataService) {
        return sysLcDataServiceMapper.selectSysLcDataServiceList(sysLcDataService);
    }

    /**
     * 新增数据服务
     *
     * @param sysLcDataService 数据服务
     * @return 结果
     */
    @Override
    public int insertSysLcDataService(SysLcDataService sysLcDataService) {
        if ("2".equals(sysLcDataService.getType()) && StringUtils.isNotEmpty(sysLcDataService.getCustomSql())) {
            checkSqlSafe(sysLcDataService.getCustomSql());
        }
        sysLcDataService.setCreateTime(DateUtils.getNowDate());
        return sysLcDataServiceMapper.insertSysLcDataService(sysLcDataService);
    }

    /**
     * 修改数据服务
     *
     * @param sysLcDataService 数据服务
     * @return 结果
     */
    @Override
    public int updateSysLcDataService(SysLcDataService sysLcDataService) {
        if ("2".equals(sysLcDataService.getType()) && StringUtils.isNotEmpty(sysLcDataService.getCustomSql())) {
            checkSqlSafe(sysLcDataService.getCustomSql());
        }
        sysLcDataService.setUpdateTime(DateUtils.getNowDate());
        return sysLcDataServiceMapper.updateSysLcDataService(sysLcDataService);
    }

    /**
     * 批量删除数据服务
     *
     * @param ids 需要删除的数据服务主键
     * @return 结果
     */
    @Override
    public int deleteSysLcDataServiceByIds(Long[] ids) {
        return sysLcDataServiceMapper.deleteSysLcDataServiceByIds(ids);
    }

    /**
     * 删除数据服务信息
     *
     * @param id 数据服务主键
     * @return 结果
     */
    @Override
    public int deleteSysLcDataServiceById(Long id) {
        return sysLcDataServiceMapper.deleteSysLcDataServiceById(id);
    }

    /**
     * 校验编码是否唯一
     */
    @Override
    public boolean checkCodeUnique(SysLcDataService sysLcDataService) {
        Long id = StringUtils.isNull(sysLcDataService.getId()) ? -1L : sysLcDataService.getId();
        SysLcDataService info = sysLcDataServiceMapper.selectSysLcDataServiceByCode(sysLcDataService.getCode());
        if (StringUtils.isNotNull(info) && info.getId().longValue() != id.longValue()) {
            return UserConstants.NOT_UNIQUE;
        }
        return UserConstants.UNIQUE;
    }

    /**
     * 执行数据服务 (对外API调用)
     *
     * @param code   服务编码
     * @param params 请求参数
     * @return 结果集
     */
    @Override
    public Object executeDataService(String code, Map<String, Object> params) {
        SysLcDataService serviceConfig = sysLcDataServiceMapper.selectSysLcDataServiceByCode(code);
        if (serviceConfig == null) {
            throw new ServiceException("未找到编码为[" + code + "]的数据服务配置！");
        }
        if ("1".equals(serviceConfig.getStatus())) {
            throw new ServiceException("数据服务[" + code + "]已被停用！");
        }

        // 类型 1: 基于模型配置
        if ("1".equals(serviceConfig.getType())) {
            Long modelId = serviceConfig.getModelId();
            if (modelId == null) {
                throw new ServiceException("基于模型配置的数据服务[" + code + "]未指定模型ID！");
            }
            // 使用通用的模型查询能力
            return sysLcDataService.selectList(modelId, params);
        }
        // 类型 2: 自定义 SQL
        else if ("2".equals(serviceConfig.getType())) {
            String sql = serviceConfig.getCustomSql();
            if (StringUtils.isEmpty(sql)) {
                throw new ServiceException("自定义数据服务[" + code + "]未配置SQL！");
            }

            String trimmedSql = sql.trim().toLowerCase();
            boolean isQuery = trimmedSql.startsWith("select") || trimmedSql.startsWith("show")
                    || trimmedSql.startsWith("desc");

            // 利用 NamedParameterJdbcTemplate 执行带参数的查询，原生支持 :paramName
            if (isQuery && params != null && params.containsKey("page") && params.containsKey("perPage")) {
                // 处理分页
                int page = Integer.parseInt(params.get("page").toString());
                int pageSize = Integer.parseInt(params.get("perPage").toString());
                int offset = (page - 1) * pageSize;
                params.put("limit", pageSize);
                params.put("offset", offset);
                // 暂时简单的分页处理，如果用户的 sql 不带 limit 则尝试追加
                if (!sql.toLowerCase().contains("limit ")) {
                    sql = sql + " LIMIT :limit OFFSET :offset";
                }
            }

            if (isQuery) {
                return namedParameterJdbcTemplate.queryForList(sql, params);
            } else {
                // 执行 INSERT, UPDATE, DELETE 等变更语句
                return namedParameterJdbcTemplate.update(sql, params);
            }
        } else {
            throw new ServiceException("未知的数据服务类型！");
        }
    }

    /**
     * 校验自定义 SQL 的安全性，禁止配置包含数据修改或变更结构的语句
     *
     * @param sql 待校验的 SQL
     */
    private void checkSqlSafe(String sql) {
        if (StringUtils.isEmpty(sql)) {
            return;
        }

        // 允许以 SELECT, SHOW, DESC, DESCRIBE 等开头的单纯查询查询。
        // 为了严格防范，我们过滤掉含有导致更改数据库结构和执行敏感操作的常见关键字
        String lowerCaseSql = sql.toLowerCase().trim();

        // 我们需要确保这条语句不是变更型语句
        String[] dangerousKeywords = {
                "delete", "drop", "alter",
                "truncate", "create", "replace", "rename", "comment",
                "grant", "revoke", "commit", "rollback"
        };

        for (String keyword : dangerousKeywords) {
            // 使用正则全字匹配，并支持 (?s) 跨行模式
            String regex = "(?s).*\\b" + keyword + "\\b.*";
            if (lowerCaseSql.matches(regex)) {
                throw new ServiceException("安全拦截：数据服务不允许执行修改数据库结构或高危管理操作！检测到敏感词: " + keyword);
            }
        }
    }
}
