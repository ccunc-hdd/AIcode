package com.huidiandian.lowcode.helper;

import com.huidiandian.common.utils.spring.SpringUtils;
import com.huidiandian.system.service.ISysCategoryTreeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;

/**
 * 低代码套件缓存管理辅助工具类
 * 遵循《阿里巴巴 Java 开发手册》规范
 *
 * @author antigravity
 */
public class SuiteCacheHelper {

    private static final Logger log = LoggerFactory.getLogger(SuiteCacheHelper.class);

    /**
     * 刷新特定子应用的低代码相关路由、元数据和分类树缓存
     *
     * @param subAppId               子应用 ID
     * @param sysCategoryTreeService 分类树服务
     */
    public static void refreshCache(String subAppId, ISysCategoryTreeService sysCategoryTreeService) {
        log.info("开始刷新租户 [{}] 的低代码系统路由与页面缓存...", subAppId);
        try {
            CacheManager cacheManager = SpringUtils.getBean(CacheManager.class);
            if (cacheManager != null) {
                String[] cacheNames = {"lcModelTable", "lcModelColumn", "lcModelTableByName", "lcDataServiceCode"};
                for (String name : cacheNames) {
                    Cache cache = cacheManager.getCache(name);
                    if (cache != null) {
                        cache.clear();
                    }
                }
                log.info("缓存清理刷新成功");
            }
            if (sysCategoryTreeService != null) {
                sysCategoryTreeService.clearCategoryTreeCache();
            }
        } catch (Exception e) {
            log.error("清空低代码缓存失败: {}", e.getMessage());
        }
    }
}
