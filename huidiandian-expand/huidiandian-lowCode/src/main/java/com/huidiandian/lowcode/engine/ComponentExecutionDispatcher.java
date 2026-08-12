package com.huidiandian.lowcode.engine;

import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcComponent;
import com.huidiandian.lowcode.domain.SysLcComponentSubApp;
import com.huidiandian.lowcode.mapper.SysLcComponentMapper;
import com.huidiandian.lowcode.mapper.SysLcComponentSubAppMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 自定义组件后端动作执行分发器
 * 负责统一校验组件合法性、校验子应用启用/草稿授权状态、并路由分发至对应脚本执行引擎
 * 遵守《阿里巴巴 Java 开发手册》规范
 * 
 * @author Antigravity
 */
@Component
public class ComponentExecutionDispatcher {

    private static final Logger log = LoggerFactory.getLogger(ComponentExecutionDispatcher.class);

    @Autowired
    private SysLcComponentMapper sysLcComponentMapper;

    @Autowired
    private SysLcComponentSubAppMapper sysLcComponentSubAppMapper;

    @Autowired
    private GroovyScriptExecutor groovyScriptExecutor;

    /**
     * 网关分发动作执行入口
     * 
     * @param componentCode 组件编码
     * @param actionName    动作名称
     * @param params        执行参数
     * @param subAppId      发起请求的子应用ID
     * @return 执行结果
     */
    public Object dispatch(String componentCode, String actionName, Map<String, Object> params, String subAppId) {
        if (StringUtils.isEmpty(componentCode) || StringUtils.isEmpty(actionName)) {
            throw new ServiceException("组件编码或执行动作名称不能为空");
        }

        // 1. 查询组件是否存在
        SysLcComponent component = sysLcComponentMapper.checkComponentCodeUnique(componentCode);
        if (component == null) {
            throw new ServiceException("未找到编码为 [" + componentCode + "] 的自定义组件");
        }
        if ("1".equals(component.getStatus())) {
            throw new ServiceException("组件已被停用");
        }

        // 2. 安全与隔离校验：确认该组件在当前子应用是否可用
        // 套件安装到其他子应用后，组件 owner_app 仍可能是源应用，且不会上架组件市场。
        // 允许：1) 源应用 owner；2) 当前子应用已启用（套件安装/市场激活写入关联）；
        // 3) 已切到目标子库且能查出该组件（租户库中的套件安装副本）。
        boolean isOwnerApp = StringUtils.isNotEmpty(subAppId) && subAppId.equals(component.getOwnerApp());
        if (!isOwnerApp) {
            boolean enabledForApp = isComponentEnabledForApp(subAppId, componentCode);
            if (!enabledForApp) {
                boolean isMarketPublished = "1".equals(component.getIsMarket());
                if (isMarketPublished) {
                    throw new ServiceException("该自定义组件在当前子应用中未启用，请在组件市场激活后重试");
                }
                if (isSharedMainDataSource()) {
                    throw new ServiceException("您无权访问该自定义组件");
                }
            }
        }

        // 3. 根据后端动作类型进行路由分发
        String backendType = component.getBackendType();
        if ("GROOVY".equalsIgnoreCase(backendType)) {
            log.info("组件分发器: 路由组件 [{}] 动作 [{}] 至 Groovy 沙箱引擎执行", componentCode, actionName);
            return groovyScriptExecutor.execute(component, actionName, params);
        } else if ("SQL".equalsIgnoreCase(backendType)) {
            // 已有的普通 SQL 类型的低代码功能通常由已有的 DataServiceExecutionEngine 处理
            throw new ServiceException("该组件后端为 SQL 配置，请通过数据服务 API 进行访问");
        } else {
            throw new ServiceException("该组件未配置有效的后端脚本逻辑 (backend_type: " + backendType + ")");
        }
    }

    /**
     * 当前子应用是否已启用该组件（套件安装或组件市场激活）
     */
    private boolean isComponentEnabledForApp(String subAppId, String componentCode) {
        try {
            SysLcComponentSubApp relation = sysLcComponentSubAppMapper.selectByAppAndCode(subAppId, componentCode);
            return relation != null && "1".equals(relation.getStatus());
        } catch (Exception e) {
            log.debug("查询组件 [{}] 在子应用 [{}] 的启用关系失败: {}", componentCode, subAppId, e.getMessage());
            return false;
        }
    }

    /**
     * 是否落在主库共享表。执行网关通常已切到子库；主库才需要按 owner_app / 市场规则隔离。
     */
    private boolean isSharedMainDataSource() {
        String ds = DynamicDataSourceContextHolder.getDataSourceType();
        return StringUtils.isEmpty(ds) || "MASTER".equalsIgnoreCase(ds) || "main".equalsIgnoreCase(ds);
    }
}
