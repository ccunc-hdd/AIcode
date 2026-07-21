package com.huidiandian.ai.service.lowcode.helper;

import com.huidiandian.common.utils.StringUtils;

/**
 * 页面优化输出策略：补丁 / 整页 / 自动（补丁失败后整页）。
 */
public enum PageOptimizeOutputMode {

    /** 仅 SEARCH/REPLACE 增量补丁 */
    PATCH,
    /** 直接输出完整 .vue（接近对话式改代码） */
    FULL,
    /** 先补丁，未生效时自动降级整页（默认） */
    AUTO;

    public static PageOptimizeOutputMode fromConfig(String value) {
        if (StringUtils.isEmpty(value)) {
            return AUTO;
        }
        String normalized = value.trim().toLowerCase();
        if ("patch".equals(normalized)) {
            return PATCH;
        }
        if ("full".equals(normalized) || "full_page".equals(normalized) || "full-page".equals(normalized)) {
            return FULL;
        }
        return AUTO;
    }

    public boolean allowsFullPage() {
        return this == FULL || this == AUTO;
    }
}
