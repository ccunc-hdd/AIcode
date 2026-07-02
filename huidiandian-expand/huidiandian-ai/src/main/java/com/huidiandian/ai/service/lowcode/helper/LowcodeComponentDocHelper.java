package com.huidiandian.ai.service.lowcode.helper;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.core.redis.RedisCache;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcComponent;
import com.huidiandian.lowcode.service.ISysLcComponentService;

/**
 * 低代码组件详细使用说明提取与生成辅助类 (仅从 Redis / 数据库读取，不再依赖 Classpath 本地静态 Markdown 文档)
 * 
 * @author Antigravity
 */
@Component
public class LowcodeComponentDocHelper {

    private static final Logger log = LoggerFactory.getLogger(LowcodeComponentDocHelper.class);

    @Autowired
    private RedisCache redisCache;

    @Autowired
    private ISysLcComponentService sysLcComponentService;

    private static final String REDIS_KEY_PREFIX = "lowcode:component:doc:";

    /**
     * 根据自定义组件名称列表，拼接出对应的详细使用文档
     */
    public String getComponentDocs(List<String> componentNames) {
        if (componentNames == null || componentNames.isEmpty()) {
            return "（页面中未识别到自定义组件或未配置 ref 属性）\n";
        }
        
        StringBuilder sb = new StringBuilder();
        sb.append("## 附录：当前页面所使用的低代码自定义组件库使用指南\n");
        sb.append("请在优化代码时，确保所有自定义组件严格遵守以下 API 参数设计，不要凭空猜测属性：\n\n");
        
        for (String compName : componentNames) {
            String lowerName = compName.toLowerCase();
            // 兼容 kebab-case (lc-form) 和 PascalCase (LcForm)，统一映射为数据库中的 PascalCase 编码
            String matchKey = null;
            if (lowerName.equals("lcform") || lowerName.equals("lc-form")) matchKey = "LcForm";
            else if (lowerName.equals("lclist") || lowerName.equals("lc-list")) matchKey = "LcList";
            else if (lowerName.equals("lcstats") || lowerName.equals("lc-stats")) matchKey = "LcStats";
            else if (lowerName.equals("lcchart") || lowerName.equals("lc-chart")) matchKey = "LcChart";
            else if (lowerName.equals("lcauditrecord") || lowerName.equals("lc-audit-record")) matchKey = "LcAuditRecord";
            else if (lowerName.equals("lctodolist") || lowerName.equals("lc-todo-list")) matchKey = "LcTodoList";
            else if (lowerName.equals("lcbuttonlink") || lowerName.equals("lc-button-link")) matchKey = "LcButtonLink";
            else if (lowerName.equals("lcrelateformlist") || lowerName.equals("lc-relate-form-list")) matchKey = "LcRelateFormList";
            
            // 如果不在内置组件列表中，直接使用原本的组件名称作为查询 Key
            String targetKey = matchKey != null ? matchKey : compName;
            
            String doc = getComponentDocWithCache(targetKey, compName);
            if (StringUtils.isNotEmpty(doc)) {
                sb.append(doc).append("\n\n");
            } else {
                sb.append("### ").append(compName).append("\n");
                sb.append("- 类型：低代码自定义扩展组件。\n");
                sb.append("- 使用指南：请遵循 Vue 3 组件规范和 Element Plus 使用规范传入 props 和监听 events。\n\n");
            }
        }
        
        return sb.toString();
    }

    /**
     * 优先从 Redis 缓存获取，不存在则通过 Service 层查询数据库并回填 Redis；
     * 若组件无 docContent，则从组件元数据自动生成说明文档。
     */
    private String getComponentDocWithCache(String targetKey, String originalName) {
        String cacheKey = REDIS_KEY_PREFIX + targetKey;
        try {
            String cachedDoc = redisCache.getCacheObject(cacheKey);
            if (StringUtils.isNotEmpty(cachedDoc)) {
                return cachedDoc;
            }
        } catch (Exception e) {
            log.error("Failed to read component doc from Redis cache, key: {}", cacheKey, e);
        }

        // 2. 通过 Service 层查询数据库（复用主应用的缓存写入与沙箱过滤逻辑）
        try {
            SysLcComponent component = queryComponentByCode(targetKey);
            if (component == null && !targetKey.equals(originalName)) {
                component = queryComponentByCode(originalName);
            }
            if (component != null) {
                String doc = buildComponentDoc(component);
                if (StringUtils.isNotEmpty(doc)) {
                    redisCache.setCacheObject(cacheKey, doc);
                    return doc;
                }
            }
        } catch (Exception e) {
            log.error("Failed to query component from DB, targetKey: {}", targetKey, e);
        }

        return null;
    }

    private SysLcComponent queryComponentByCode(String code) {
        // 切换到主应用数据源查询组件（组件表始终在主库，当前线程可能已被子应用上下文污染）
        DynamicDataSourceContextHolder.push("MASTER");
        try {
            SysLcComponent query = new SysLcComponent();
            query.setComponentCode(code);
            List<SysLcComponent> list = sysLcComponentService.selectSysLcComponentList(query);
            return (list != null && !list.isEmpty()) ? list.get(0) : null;
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }

    private String buildComponentDoc(SysLcComponent component) {
        // 有明确文档内容时直接返回
        if (StringUtils.isNotEmpty(component.getDocContent())) {
            return component.getDocContent();
        }

        // 无 docContent 时从组件元数据自动生成说明文档
        String name = StringUtils.isNotEmpty(component.getComponentName())
                ? component.getComponentName() : component.getComponentCode();
        StringBuilder sb = new StringBuilder();
        sb.append("### ").append(name).append("\n");
        sb.append("- 编码：`").append(component.getComponentCode()).append("`\n");
        if (StringUtils.isNotEmpty(component.getCategory())) {
            sb.append("- 分类：").append(component.getCategory()).append("\n");
        }
        if (StringUtils.isNotEmpty(component.getDescription())) {
            sb.append("- 描述：").append(component.getDescription()).append("\n");
        }
        if (StringUtils.isNotEmpty(component.getBackendType()) && !"NONE".equals(component.getBackendType())) {
            sb.append("- 后端类型：").append(component.getBackendType()).append("（支持后端动作调用，请参考组件后端脚本中声明的 action。后端调用前请传入 bizData/tableName/tableId 等必要参数。）\n");
        }
        sb.append("- 说明：该组件为低代码自定义扩展组件，请参照 Vue 3 组件标准规范使用，数据绑定和事件监听请以实际页面配置为准。\n");
        return sb.toString();
    }
}
