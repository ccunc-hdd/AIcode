package com.huidiandian.visualization.service.impl;

import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.visualization.domain.entity.SysVisualizationComponent;
import com.huidiandian.visualization.domain.entity.SysVisualizationComponentConfig;
import com.huidiandian.visualization.mapper.SysVisualizationComponentConfigMapper;
import com.huidiandian.visualization.mapper.SysVisualizationComponentMapper;
import com.huidiandian.visualization.service.ISysVisualizationComponentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * 可视化组件业务实现类
 *
 * @author huidiandian
 * @date 2026-11-20
 */
@Service
public class SysVisualizationComponentServiceImpl implements ISysVisualizationComponentService {

    private static final Logger log = LoggerFactory.getLogger(SysVisualizationComponentServiceImpl.class);

    private final SysVisualizationComponentMapper componentMapper;
    private final SysVisualizationComponentConfigMapper configMapper;

    public SysVisualizationComponentServiceImpl(SysVisualizationComponentMapper componentMapper,
                                               SysVisualizationComponentConfigMapper configMapper) {
        this.componentMapper = componentMapper;
        this.configMapper = configMapper;
    }

    @Override
    public SysVisualizationComponent selectById(String id) {
        if (StringUtils.isEmpty(id)) {
            return null;
        }
        return componentMapper.selectById(id);
    }

    @Override
    public List<SysVisualizationComponent> listByType(String type) {
        return componentMapper.selectListByType(type);
    }

    @Override
    public SysVisualizationComponentConfig getComponentConfig(String componentId) {
        if (StringUtils.isEmpty(componentId)) {
            return null;
        }
        return configMapper.selectById(componentId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveOrUpdateComponentWithConfig(SysVisualizationComponent component, SysVisualizationComponentConfig config) {
        if (component == null) {
            throw new ServiceException("组件对象不能为空");
        }

        String username = "system";
        try {
            username = SecurityUtils.getUsername();
        } catch (Exception ignored) {
        }

        component.setUpdateBy(username);

        if (StringUtils.isEmpty(component.getId())) {
            component.setId(UUID.randomUUID().toString().replace("-", ""));
            component.setCreateBy(username);
            componentMapper.insert(component);
        } else {
            SysVisualizationComponent exist = componentMapper.selectById(component.getId());
            if (exist == null) {
                component.setCreateBy(username);
                componentMapper.insert(component);
            } else {
                componentMapper.update(component);
            }
        }

        if (config != null) {
            config.setId(component.getId());
            config.setUpdateBy(username);

            SysVisualizationComponentConfig exist = configMapper.selectById(component.getId());
            if (exist == null) {
                config.setCreateBy(username);
                configMapper.insert(config);
            } else {
                configMapper.update(config);
            }
        }
    }

    @Override
    public int deleteById(String id) {
        if (StringUtils.isEmpty(id)) {
            return 0;
        }
        configMapper.deleteById(id);
        return componentMapper.deleteById(id);
    }
}
