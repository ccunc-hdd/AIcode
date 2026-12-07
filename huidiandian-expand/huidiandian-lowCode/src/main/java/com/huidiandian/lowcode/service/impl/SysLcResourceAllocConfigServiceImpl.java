package com.huidiandian.lowcode.service.impl;

import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.domain.SysLcResourceAllocConfig;
import com.huidiandian.lowcode.mapper.SysLcResourceAllocConfigMapper;
import com.huidiandian.lowcode.service.ISysLcResourceAllocConfigService;
import com.huidiandian.lowcode.service.impl.helper.ResourceAllocPageGenerator;
import com.huidiandian.lowcode.service.impl.helper.ResourceAllocTableGenerator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 资源分配工作台配置Service实现
 */
@Service
public class SysLcResourceAllocConfigServiceImpl implements ISysLcResourceAllocConfigService {

    @Autowired
    private SysLcResourceAllocConfigMapper configMapper;

    @Autowired
    private ResourceAllocTableGenerator tableGenerator;

    @Autowired
    private ResourceAllocPageGenerator pageGenerator;

    @Override
    public List<SysLcResourceAllocConfig> selectList(SysLcResourceAllocConfig query) {
        return configMapper.selectList(query);
    }

    @Override
    public SysLcResourceAllocConfig selectById(Long id) {
        return configMapper.selectById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int save(SysLcResourceAllocConfig config) {
        // 业务功能版本未指定时按完整版处理，兼容历史数据
        if (StringUtils.isEmpty(config.getEditionType())) {
            config.setEditionType("full");
        }
        // 子资源、详情页面、资源使用工作台页面允许被清空，需强写这三个字段
        config.getParams().put("updateNullable", Boolean.TRUE);
        if (config.getId() == null) {
            config.setId(IdUtils.getSnowflakeId());
            config.setCreateTime(DateUtils.getNowDate());
            config.setCreateBy(SecurityUtils.getUsername());
            if (config.getPublishStatus() == null) {
                config.setPublishStatus("0");
            }
            return configMapper.insert(config);
        }
        config.setUpdateTime(DateUtils.getNowDate());
        config.setUpdateBy(SecurityUtils.getUsername());
        return configMapper.update(config);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteByIds(Long[] ids) {
        return configMapper.deleteByIds(ids);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, String> buildAllocTables(Long configId) {
        SysLcResourceAllocConfig config = configMapper.selectById(configId);
        if (config == null) {
            throw new ServiceException("资源分配工作台配置不存在");
        }
        Map<String, String> tables = tableGenerator.buildTables(config);
        SysLcResourceAllocConfig update = new SysLcResourceAllocConfig();
        update.setId(configId);
        update.setMainAllocTable(tables.get("mainTable"));
        update.setSubAllocTable(tables.get("subTable"));
        update.setUpdateBy(SecurityUtils.getUsername());
        update.setUpdateTime(DateUtils.getNowDate());
        configMapper.update(update);
        return tables;
    }

    @Override
    public Map<String, Object> buildPageConfigJson(Long configId) {
        return pageGenerator.buildConfigJson(requireConfig(configId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long generateWorkbenchPage(Long configId, String vueSource, String terminalType) throws Exception {
        SysLcResourceAllocConfig config = requireConfig(configId);
        Long pageId = pageGenerator.generateWorkbenchPage(config, vueSource, terminalType);
        // 配置表只记录电脑版页面 id，生成手机版不回写（与平台通用工作台保持一致）
        if (!"mobile".equals(terminalType)) {
            SysLcResourceAllocConfig update = new SysLcResourceAllocConfig();
            update.setId(configId);
            update.setPageId(pageId);
            update.setPublishStatus("1");
            update.setUpdateBy(SecurityUtils.getUsername());
            update.setUpdateTime(DateUtils.getNowDate());
            configMapper.update(update);
        }
        return pageId;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long generateMyListPage(Long configId, String vueSource, String terminalType) throws Exception {
        SysLcResourceAllocConfig config = requireConfig(configId);
        Long pageId = pageGenerator.generateMyListPage(config, vueSource, terminalType);
        // 配置表只记录电脑版页面 id，生成手机版不回写（与平台通用工作台保持一致）
        if (!"mobile".equals(terminalType)) {
            SysLcResourceAllocConfig update = new SysLcResourceAllocConfig();
            update.setId(configId);
            update.setMyPageId(pageId);
            update.setPublishStatus("1");
            update.setUpdateBy(SecurityUtils.getUsername());
            update.setUpdateTime(DateUtils.getNowDate());
            configMapper.update(update);
        }
        return pageId;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Long> generateUsagePages(Long configId, String overviewVueSource, String workbenchVueSource,
            String terminalType) throws Exception {
        SysLcResourceAllocConfig config = requireConfig(configId);
        boolean mobile = "mobile".equals(terminalType);
        Map<String, Long> result = new LinkedHashMap<>();
        Long overviewPageId = pageGenerator.generateUsageOverviewPage(config, overviewVueSource, terminalType);
        Long workbenchPageId = pageGenerator.generateUsageWorkbenchPage(config, workbenchVueSource, terminalType);
        result.put("overviewPageId", overviewPageId);
        result.put("workbenchPageId", workbenchPageId);

        // 仅电脑版回写配置（配置表保存的是电脑版页面 id）
        if (!mobile) {
            // 回写页面关联：使用工作台页面固定回写；详情页面未配置时以使用概况页兜底，
            // 保证「我的资源」列表的「查看详情 / 参加培训」按钮能解析到路由
            SysLcResourceAllocConfig update = new SysLcResourceAllocConfig();
            update.setId(configId);
            update.setUsageWorkbenchPageId(workbenchPageId);
            if (config.getDetailPageId() == null) {
                update.setDetailPageId(overviewPageId);
            }
            update.setUpdateBy(SecurityUtils.getUsername());
            update.setUpdateTime(DateUtils.getNowDate());
            configMapper.update(update);
        }
        return result;
    }

    /**
     * 校验配置存在
     */
    private SysLcResourceAllocConfig requireConfig(Long configId) {        SysLcResourceAllocConfig config = configMapper.selectById(configId);
        if (config == null) {
            throw new ServiceException("资源分配工作台配置不存在");
        }
        return config;
    }
}
