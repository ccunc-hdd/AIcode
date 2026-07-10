package com.huidiandian.lowcode.util;

import java.util.List;

import com.huidiandian.lowcode.constant.LowCodeConstants;
import com.huidiandian.system.domain.SysCategoryTree;

/**
 * 页面功能类型（page_func_type 字典）解析工具。
 */
public final class PageFunctionTypeUtil {

    private PageFunctionTypeUtil() {
    }

    /**
     * 按 nodeValue 从字典列表解析功能类型 ID，未命中时返回 fallback。
     */
    public static Long resolveTypeId(List<SysCategoryTree> types, String nodeValue, Long fallbackId) {
        if (types == null || types.isEmpty() || nodeValue == null) {
            return fallbackId;
        }
        return types.stream()
                .filter(t -> t.getParentId() != null && t.getParentId() != 0L)
                .filter(t -> nodeValue.equals(t.getNodeValue()))
                .map(SysCategoryTree::getId)
                .findFirst()
                .orElse(fallbackId);
    }

    public static boolean isPortalType(Long pageFunctionTypeId) {
        if (pageFunctionTypeId == null) {
            return false;
        }
        return LowCodeConstants.PAGE_FUNC_ID_PORTAL.equals(pageFunctionTypeId)
                || LowCodeConstants.PAGE_FUNC_ID_BUSINESS_ROLE.equals(pageFunctionTypeId)
                || LowCodeConstants.PAGE_FUNC_ID_DATA_VISUALIZATION.equals(pageFunctionTypeId);
    }

    public static boolean isDetailType(Long pageFunctionTypeId) {
        if (pageFunctionTypeId == null) {
            return false;
        }
        return LowCodeConstants.PAGE_FUNC_ID_DATA_DETAIL.equals(pageFunctionTypeId)
                || LowCodeConstants.PAGE_FUNC_ID_FLOW_AUDIT.equals(pageFunctionTypeId);
    }

    public static boolean isManageType(Long pageFunctionTypeId) {
        return LowCodeConstants.PAGE_FUNC_ID_MANAGE.equals(pageFunctionTypeId);
    }

    /**
     * 一键编写 W1/W3 使用的 pageType 编码。
     */
    public static String resolveWritePageType(Long pageFunctionTypeId) {
        if (pageFunctionTypeId == null) {
            return null;
        }
        if (isPortalType(pageFunctionTypeId)) {
            return "portal";
        }
        if (isDetailType(pageFunctionTypeId)) {
            return "standalone_form";
        }
        if (isManageType(pageFunctionTypeId)) {
            return "classic_list";
        }
        return "classic_list";
    }
}
