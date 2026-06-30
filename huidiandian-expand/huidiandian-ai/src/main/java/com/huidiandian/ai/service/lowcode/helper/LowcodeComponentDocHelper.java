package com.huidiandian.ai.service.lowcode.helper;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.huidiandian.common.core.redis.RedisCache;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcComponent;
import com.huidiandian.lowcode.mapper.SysLcComponentMapper;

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
    private SysLcComponentMapper sysLcComponentMapper;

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
            // 兼容 kebab-case (lc-form) 和 PascalCase (LcForm)
            String matchKey = null;
            if (lowerName.equals("lcform") || lowerName.equals("lc-form")) matchKey = "lc-form";
            else if (lowerName.equals("lclist") || lowerName.equals("lc-list")) matchKey = "lc-list";
            else if (lowerName.equals("lcstats") || lowerName.equals("lc-stats")) matchKey = "lc-stats";
            else if (lowerName.equals("lcchart") || lowerName.equals("lc-chart")) matchKey = "lc-chart";
            else if (lowerName.equals("lcauditrecord") || lowerName.equals("lc-audit-record")) matchKey = "lc-audit-record";
            else if (lowerName.equals("lctodolist") || lowerName.equals("lc-todo-list")) matchKey = "lc-todo-list";
            else if (lowerName.equals("lcbuttonlink") || lowerName.equals("lc-button-link")) matchKey = "lc-button-link";
            else if (lowerName.equals("lcrelateformlist") || lowerName.equals("lc-relate-form-list")) matchKey = "lc-relate-form-list";
            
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
     * 优先从 Redis 缓存获取，不存在则从数据库查询并回填 Redis；若再不存在，直接返回 null
     */
    private String getComponentDocWithCache(String targetKey, String originalName) {
        String cacheKey = REDIS_KEY_PREFIX + targetKey;
        try {
            // 1. 尝试从 Redis 中获取
            String cachedDoc = redisCache.getCacheObject(cacheKey);
            if (StringUtils.isNotEmpty(cachedDoc)) {
                return cachedDoc;
            }
        } catch (Exception e) {
            log.error("Failed to read component doc from Redis cache, key: {}", cacheKey, e);
        }

        // 2. 从数据库中查询组件
        try {
            SysLcComponent component = sysLcComponentMapper.checkComponentCodeUnique(targetKey);
            if (component == null && !targetKey.equals(originalName)) {
                component = sysLcComponentMapper.checkComponentCodeUnique(originalName);
            }
            if (component != null && StringUtils.isNotEmpty(component.getDocContent())) {
                String docContent = component.getDocContent();
                // 写入 Redis 缓存以便下次直接获取
                redisCache.setCacheObject(cacheKey, docContent);
                return docContent;
            }
        } catch (Exception e) {
            log.error("Failed to query component from DB, targetKey: {}", targetKey, e);
        }

        return null;
    }
}
