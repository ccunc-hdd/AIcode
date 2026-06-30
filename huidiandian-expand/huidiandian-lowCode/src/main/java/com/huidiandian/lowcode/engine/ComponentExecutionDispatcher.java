package com.huidiandian.lowcode.engine;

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
        boolean isOwnerApp = subAppId.equals(component.getOwnerApp());
        boolean isMarketPublished = "1".equals(component.getIsMarket());

        // 如果既不是自己开发的私有草稿，也不是已发布市场的组件，直接拦截（防越权）
        if (!isOwnerApp && !isMarketPublished) {
            throw new ServiceException("您无权访问该自定义组件");
        }

        // 如果是市场组件（不是自己开发的私有组件），需要校验当前子应用是否在市场中启用激活了该组件
        if (!isOwnerApp) {
            SysLcComponentSubApp relation = sysLcComponentSubAppMapper.selectByAppAndCode(subAppId, componentCode);
            if (relation == null || !"1".equals(relation.getStatus())) {
                throw new ServiceException("该自定义组件在当前子应用中未启用，请在组件市场激活后重试");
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
}
