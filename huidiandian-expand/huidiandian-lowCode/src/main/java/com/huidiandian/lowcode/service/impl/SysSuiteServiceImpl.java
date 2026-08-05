package com.huidiandian.lowcode.service.impl;

import com.huidiandian.common.annotation.DataSource;
import com.huidiandian.common.enums.DataSourceType;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.lowcode.domain.SysSuite;
import com.huidiandian.lowcode.domain.SysSuiteSubApp;
import com.huidiandian.lowcode.domain.SysSuiteVersion;
import com.huidiandian.lowcode.domain.event.SuitePublishedEvent;
import com.huidiandian.lowcode.mapper.SysSuiteAllowedAppsMapper;
import com.huidiandian.lowcode.mapper.SysSuiteMapper;
import com.huidiandian.lowcode.mapper.SysSuiteSubAppMapper;
import com.huidiandian.lowcode.mapper.SysSuiteVersionMapper;
import com.huidiandian.lowcode.service.ISysSuiteService;
import com.huidiandian.lowcode.service.impl.helper.SuiteInstaller;
import com.huidiandian.lowcode.service.impl.helper.SuitePacker;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

/**
 * 应用套件生命周期及核心管理服务实现类
 * 遵循《阿里巴巴 Java 开发手册》规范，实现了职责单一化重构，核心流程由专门的子组件委派执行
 *
 * @author antigravity
 */
@Service
public class SysSuiteServiceImpl implements ISysSuiteService {

    private static final Logger log = LoggerFactory.getLogger(SysSuiteServiceImpl.class);

    @Autowired
    private SysSuiteMapper sysSuiteMapper;

    @Autowired
    private SysSuiteVersionMapper sysSuiteVersionMapper;

    @Autowired
    private SysSuiteSubAppMapper sysSuiteSubAppMapper;

    @Autowired
    private SysSuiteAllowedAppsMapper sysSuiteAllowedAppsMapper;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Autowired
    private SuitePacker suitePacker;

    @Autowired
    private SuiteInstaller suiteInstaller;



    @Override
    @DataSource(DataSourceType.MASTER)
    public SysSuite selectById(Long id) {
        return sysSuiteMapper.selectById(id);
    }

    @Override
    @DataSource(DataSourceType.MASTER)
    public SysSuite selectByCode(String suiteCode) {
        return sysSuiteMapper.selectByCode(suiteCode);
    }

    @Override
    @DataSource(DataSourceType.MASTER)
    public List<SysSuite> selectList(SysSuite sysSuite) {
        return sysSuiteMapper.selectList(sysSuite);
    }

    @Override
    @DataSource(DataSourceType.MASTER)
    public List<SysSuite> selectMarketList(String subAppId, String suiteName, String suiteCode) {
        return sysSuiteMapper.selectMarketList(subAppId, suiteName, suiteCode);
    }

    @Override
    public SysSuiteVersion applyUpload(String suiteCode, String suiteName, String description, String icon,
                                       List<String> dependencies, String versionNum, String releaseNote,
                                       List<Long> modelTableIds, List<Long> pageIds) {
        return suitePacker.applyUpload(suiteCode, suiteName, description, icon, dependencies, versionNum,
                releaseNote, modelTableIds, pageIds);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @DataSource(DataSourceType.MASTER)
    public void publish(Long suiteId) {
        SysSuite suite = sysSuiteMapper.selectById(suiteId);
        if (suite == null) {
            throw new ServiceException("套件不存在");
        }
        suite.setStatus("3"); // AI 编译中
        suite.setUpdateTime(new Date());
        sysSuiteMapper.update(suite);
        log.info("套件 [{}] 审核通过，触发 AI 静默编译...", suite.getSuiteCode());
        eventPublisher.publishEvent(new SuitePublishedEvent(this, suiteId));
    }

    @Override
    public void preCheck(String subAppId, Long suiteId, String versionNum, boolean isUpgrade) {
        suiteInstaller.preCheck(subAppId, suiteId, versionNum, isUpgrade);
    }

    @Override
    public void install(String subAppId, Long suiteId, String versionNum) {
        suiteInstaller.install(subAppId, suiteId, versionNum);
    }

    @Override
    public void upgrade(String subAppId, Long suiteId, String versionNum) {
        suiteInstaller.upgrade(subAppId, suiteId, versionNum);
    }

    @Override
    public void uninstall(String subAppId, Long suiteId, boolean isHard) {
        suiteInstaller.uninstall(subAppId, suiteId, isHard);
    }



    @Override
    @DataSource(DataSourceType.MASTER)
    public List<SysSuiteSubApp> selectInstallList(SysSuiteSubApp query) {
        return sysSuiteSubAppMapper.selectList(query);
    }

    @Override
    @DataSource(DataSourceType.MASTER)
    public List<SysSuiteSubApp> selectAllInstallList(String subAppId) {
        SysSuiteSubApp query = new SysSuiteSubApp();
        query.setSubAppId(subAppId);
        return sysSuiteSubAppMapper.selectList(query);
    }

    @Override
    @DataSource(DataSourceType.MASTER)
    public List<SysSuiteVersion> selectVersionList(Long suiteId) {
        return sysSuiteVersionMapper.selectListBySuiteId(suiteId);
    }

    @Override
    public List<com.huidiandian.lowcode.domain.SysLcPageSource> selectRelatedPagesByModelIds(List<Long> modelIds) {
        return suitePacker.selectRelatedPagesByModelIds(modelIds);
    }
}
