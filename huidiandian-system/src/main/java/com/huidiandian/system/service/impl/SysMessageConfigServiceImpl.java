package com.huidiandian.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.system.domain.SysMessageConfig;
import com.huidiandian.system.mapper.SysMessageConfigMapper;
import com.huidiandian.system.service.ISysMessageConfigService;

/**
 * 消息配置 服务层实现
 *
 * @author huidiandian
 */
@Service
public class SysMessageConfigServiceImpl implements ISysMessageConfigService {
    @Autowired
    private SysMessageConfigMapper messageConfigMapper;

    @Override
    public SysMessageConfig selectMessageConfigById(Long id) {
        return messageConfigMapper.selectMessageConfigById(id);
    }

    @Override
    public List<SysMessageConfig> selectMessageConfigList(SysMessageConfig config) {
        return messageConfigMapper.selectMessageConfigList(config);
    }

    @Override
    public List<SysMessageConfig> selectTemplateList(String createBy) {
        return messageConfigMapper.selectTemplateList(createBy);
    }

    @Override
    public SysMessageConfig selectMessageConfigByKey(String configKey) {
        return messageConfigMapper.selectMessageConfigByKey(configKey);
    }

    @Override
    public int insertMessageConfig(SysMessageConfig config) {
        config.setId(IdUtils.getSnowflakeId());
        return messageConfigMapper.insertMessageConfig(config);
    }

    @Override
    public int updateMessageConfig(SysMessageConfig config) {
        return messageConfigMapper.updateMessageConfig(config);
    }

    @Override
    public int deleteMessageConfigById(Long id) {
        return messageConfigMapper.deleteMessageConfigById(id);
    }

    @Override
    public int deleteMessageConfigByIds(Long[] ids) {
        return messageConfigMapper.deleteMessageConfigByIds(ids);
    }

    @Override
    public boolean checkConfigNameUnique(SysMessageConfig config) {
        Long configId = config.getId() == null ? -1L : config.getId();
        SysMessageConfig info = messageConfigMapper.checkConfigNameUnique(config.getConfigName(), config.getConfigType(), config.getCreateBy());
        if (info != null && info.getId().longValue() != configId.longValue()) {
            return false;
        }
        return true;
    }
}