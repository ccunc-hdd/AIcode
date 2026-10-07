package com.huidiandian.ai.service.lowcode.helper;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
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
    private static final String WRITE_PIPELINE_CACHE_KEY = "lowcode:component:doc:write_pipeline";

    /**
     * 一键编写流水线内置组件编码列表（共 14 个，按选用优先级排序）
     */
    private static final List<String> WRITE_BUILTIN_COMPONENTS = Arrays.asList(
            "lc-list", "lc-form", "lc-stats", "lc-chart",
            "lc-x6-designer",
            "lc-button", "lc-button-link",
            "lc-audit-record", "lc-todo-list", "lc-message-list",
            "lc-relate-form-list",
            "lc-calendar", "lc-gantt", "city-select"
    );

    /**
     * 一键编写允许的组件编码集合（W1 硬校验白名单）。
     */
    public Set<String> getWriteBuiltinComponents() {
        return Collections.unmodifiableSet(new LinkedHashSet<>(WRITE_BUILTIN_COMPONENTS));
    }

    /**
     * 获取一键编写流水线（W1/W3）所需的全部 lc 组件使用文档。
     * 文档内容来自 sys_lc_component 表的 doc_content 字段，通过 Redis 缓存加速。
     * 若某组件无 docContent，则从组件元数据自动生成兜底说明。
     *
     * @return 格式化后的全部组件文档，可直接拼入提示词
     */
    public String getWritePipelineComponentDocs() {
        // 优先从 Redis 读取整份文档缓存
        try {
            String cached = redisCache.getCacheObject(WRITE_PIPELINE_CACHE_KEY);
            if (StringUtils.isNotEmpty(cached)) {
                return cached;
            }
        } catch (Exception e) {
            log.error("读取一键编写组件文档缓存失败", e);
        }

        StringBuilder sb = new StringBuilder();
        sb.append("## 3. lc 自定义组件选用规则与使用说明\n");
        sb.append("以下为平台所有可用 lc 自定义组件的详细文档，请在编排方案时严格参照各组件的 props、slots、events 说明：\n\n");

        for (String compName : WRITE_BUILTIN_COMPONENTS) {
            String doc = getComponentDocWithCache(resolveComponentKey(compName), compName);
            if (StringUtils.isNotEmpty(doc)) {
                sb.append(doc).append("\n\n");
            } else {
                sb.append("### ").append(compName).append("\n");
                sb.append("- 该组件的使用文档暂未配置，请参照 Vue 3 组件规范使用。\n\n");
            }
        }

        String result = sb.toString();
        // 写入 Redis 缓存（1 小时过期，组件文档变更后由管理后台主动清除）
        try {
            redisCache.setCacheObject(WRITE_PIPELINE_CACHE_KEY, result);
        } catch (Exception e) {
            log.error("缓存一键编写组件文档失败", e);
        }
        return result;
    }

    /**
     * 获取页面优化场景所需的全部 lc 组件使用文档。
     * 页面优化可能按修改需求增补新的自定义功能，因此加载全部组件而非仅当前页面使用的组件。
     * 文档内容来自 sys_lc_component 表的 doc_content 字段。
     *
     * @return 格式化后的全部组件文档，可直接拼入提示词
     */
    public String getAllComponentDocs() {
        // 优先从 Redis 读取整份文档缓存
        try {
            String cached = redisCache.getCacheObject("lowcode:component:doc:all");
            if (StringUtils.isNotEmpty(cached)) {
                return cached;
            }
        } catch (Exception e) {
            log.error("读取全部组件文档缓存失败", e);
        }

        StringBuilder sb = new StringBuilder();
        sb.append("以下为平台所有可用 lc 自定义组件的详细使用说明。");
        sb.append("页面优化可能需要增补新的自定义功能，请根据需求选择合适的组件，严格参照各组件的 props、slots、events 说明使用：\n\n");

        for (String compName : WRITE_BUILTIN_COMPONENTS) {
            String doc = getComponentDocWithCache(resolveComponentKey(compName), compName);
            if (StringUtils.isNotEmpty(doc)) {
                sb.append(doc).append("\n\n");
            } else {
                sb.append("### ").append(compName).append("\n");
                sb.append("- 该组件的使用文档暂未配置，请参照 Vue 3 组件规范使用。\n\n");
            }
        }

        String result = sb.toString();
        try {
            redisCache.setCacheObject("lowcode:component:doc:all", result);
        } catch (Exception e) {
            log.error("缓存全部组件文档失败", e);
        }
        return result;
    }

    /**
     * 将组件名（支持 kebab-case / PascalCase / 无连字符等多种格式）映射为数据库中的 PascalCase 编码
     */
    private String resolveComponentKey(String compName) {
        String lower = compName.toLowerCase().replace("-", "");
        return switch (lower) {
            case "lclist" -> "LcList";
            case "lcform" -> "LcForm";
            case "lcstats" -> "LcStats";
            case "lcchart" -> "LcChart";
            case "lcbutton" -> "LcButton";
            case "lcbuttonlink" -> "LcButtonLink";
            case "lcauditrecord" -> "LcAuditRecord";
            case "lctodolist" -> "LcTodoList";
            case "lcmessagelist" -> "LcMessageList";
            case "lcrelateformlist" -> "LcRelateFormList";
            case "lccalendar" -> "LcCalendar";
            case "lcgantt" -> "LcGantt";
            case "lcx6designer" -> "LcX6Designer";
            case "cityselect" -> "CitySelect";
            default -> compName;
        };
    }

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
            String targetKey = resolveComponentKey(compName);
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
