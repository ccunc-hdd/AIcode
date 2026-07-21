package com.huidiandian.ai.service.lowcode.helper;

import java.util.Map;
import java.util.Set;

/**
 * 页面优化补丁应用后的确定性修正链。
 */
public final class PageOptimizePostApplyHelper {

    private PageOptimizePostApplyHelper() {
    }

    public static String correctAll(String vueSource, Map<String, String> commentToColumn,
            Set<String> allowedColumns, String requirement) {
        if (vueSource == null) {
            return null;
        }
        String corrected = PageOptimizeFieldNameCorrector.correct(
                vueSource, commentToColumn, allowedColumns, requirement);
        corrected = PageOptimizeResetCorrector.correct(corrected, requirement);
        corrected = PageOptimizeDisplayNullCorrector.correct(corrected, requirement);
        return corrected;
    }
}
