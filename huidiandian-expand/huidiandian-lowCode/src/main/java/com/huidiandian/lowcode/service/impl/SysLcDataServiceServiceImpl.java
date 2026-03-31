package com.huidiandian.lowcode.service.impl;

import java.util.List;
import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.huidiandian.lowcode.mapper.SysLcDataServiceMapper;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.service.ISysLcDataServiceService;
import com.huidiandian.common.constant.UserConstants;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.lowcode.engine.DataServiceExecutionEngine;

import jakarta.annotation.Resource;
import java.util.Map;

/**
 * 数据服务Service业务层处理
 */
@Service
public class SysLcDataServiceServiceImpl implements ISysLcDataServiceService {
    @Autowired
    private SysLcDataServiceMapper sysLcDataServiceMapper;

    @Resource
    private DataServiceExecutionEngine dataServiceExecutionEngine;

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

    @Override
    public int insertSysLcDataService(SysLcDataService sysLcDataService) {
        if ("2".equals(sysLcDataService.getType()) && StringUtils.isNotEmpty(sysLcDataService.getCustomSql())) {
            checkSqlSafe(sysLcDataService.getCustomSql());
        }
        sysLcDataService.setId(IdUtils.getSnowflakeId());
        sysLcDataService.setCreateTime(DateUtils.getNowDate());
        return sysLcDataServiceMapper.insertSysLcDataService(sysLcDataService);
    }

    /**
     * 批量新增数据服务
     *
     * @param sysLcDataServiceList 数据服务列表
     * @return 结果
     */
    @Override
    public int batchInsertSysLcDataService(List<SysLcDataService> sysLcDataServiceList) {
        if (sysLcDataServiceList == null || sysLcDataServiceList.isEmpty()) {
            return 0;
        }
        for (SysLcDataService service : sysLcDataServiceList) {
            if ("2".equals(service.getType()) && StringUtils.isNotEmpty(service.getCustomSql())) {
                checkSqlSafe(service.getCustomSql());
            }
            service.setId(IdUtils.getSnowflakeId());
            service.setCreateTime(DateUtils.getNowDate());
        }
        return sysLcDataServiceMapper.batchInsertSysLcDataService(sysLcDataServiceList);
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
            throw new ServiceException("数据服务[" + code + "]已停用！");
        }

        // 校验自定义SQL安全
        if ("2".equals(serviceConfig.getType()) && StringUtils.isNotEmpty(serviceConfig.getCustomSql())) {
            checkSqlSafe(serviceConfig.getCustomSql());
        }

        // 调用专用的执行引擎，引擎内部已封装限流与缓存处理
        return dataServiceExecutionEngine.execute(serviceConfig, params);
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
