package com.huidiandian.lowcode.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.huidiandian.common.core.redis.RedisCache;
import com.huidiandian.lowcode.domain.SysLcComponent;
import com.huidiandian.lowcode.mapper.SysLcComponentMapper;
import com.huidiandian.lowcode.service.ISysLcComponentService;

/**
 * 低代码组件管理Service业务层处理
 *
 * @author Antigravity
 */
@Service
public class SysLcComponentServiceImpl implements ISysLcComponentService {

    @Autowired
    private SysLcComponentMapper sysLcComponentMapper;

    @Autowired
    private RedisCache redisCache;

    private static final String REDIS_KEY_PREFIX = "lowcode:component:doc:";

    private String getDocCacheKey(String componentCode) {
        return REDIS_KEY_PREFIX + componentCode;
    }

    /**
     * 查询低代码组件管理
     *
     * @param id 低代码组件管理主键
     * @return 低代码组件管理
     */
    @Override
    public SysLcComponent selectSysLcComponentById(Long id) {
        return sysLcComponentMapper.selectSysLcComponentById(id);
    }

    /**
     * 查询低代码组件管理列表
     *
     * @param sysLcComponent 低代码组件管理
     * @return 低代码组件管理
     */
    @Override
    public List<SysLcComponent> selectSysLcComponentList(SysLcComponent sysLcComponent) {
        return sysLcComponentMapper.selectSysLcComponentList(sysLcComponent);
    }

    /**
     * 新增低代码组件管理
     *
     * @param sysLcComponent 低代码组件管理
     * @return 结果
     */
    @Override
    public int insertSysLcComponent(SysLcComponent sysLcComponent) {
        int rows = sysLcComponentMapper.insertSysLcComponent(sysLcComponent);
        if (rows > 0 && sysLcComponent.getComponentCode() != null) {
            redisCache.setCacheObject(getDocCacheKey(sysLcComponent.getComponentCode()), sysLcComponent.getDocContent());
        }
        return rows;
    }

    /**
     * 修改低代码组件管理
     *
     * @param sysLcComponent 低代码组件管理
     * @return 结果
     */
    @Override
    public int updateSysLcComponent(SysLcComponent sysLcComponent) {
        int rows = sysLcComponentMapper.updateSysLcComponent(sysLcComponent);
        if (rows > 0 && sysLcComponent.getComponentCode() != null) {
            redisCache.setCacheObject(getDocCacheKey(sysLcComponent.getComponentCode()), sysLcComponent.getDocContent());
        }
        return rows;
    }

    /**
     * 批量删除低代码组件管理
     *
     * @param ids 需要删除的低代码组件管理主键
     * @return 结果
     */
    @Override
    public int deleteSysLcComponentByIds(Long[] ids) {
        if (ids != null) {
            for (Long id : ids) {
                SysLcComponent component = sysLcComponentMapper.selectSysLcComponentById(id);
                if (component != null && component.getComponentCode() != null) {
                    redisCache.deleteObject(getDocCacheKey(component.getComponentCode()));
                }
            }
        }
        return sysLcComponentMapper.deleteSysLcComponentByIds(ids);
    }

    /**
     * 删除低代码组件管理信息
     *
     * @param id 低代码组件管理主键
     * @return 结果
     */
    @Override
    public int deleteSysLcComponentById(Long id) {
        SysLcComponent component = sysLcComponentMapper.selectSysLcComponentById(id);
        if (component != null && component.getComponentCode() != null) {
            redisCache.deleteObject(getDocCacheKey(component.getComponentCode()));
        }
        return sysLcComponentMapper.deleteSysLcComponentById(id);
    }

    /**
     * 校验组件编码是否唯一
     *
     * @param sysLcComponent 组件信息
     * @return 结果
     */
    @Override
    public boolean checkComponentCodeUnique(SysLcComponent sysLcComponent) {
        Long id = sysLcComponent.getId() == null ? -1L : sysLcComponent.getId();
        SysLcComponent info = sysLcComponentMapper.checkComponentCodeUnique(sysLcComponent.getComponentCode());
        if (info != null && !info.getId().equals(id)) {
            return false;
        }
        return true;
    }
}
