package com.huidiandian.ai.service.lowcode.helper;

import java.util.Map;
import java.util.Set;

/**
 * 页面优化补丁应用后的确定性修正链。
 */
public final class PageOptimizePostApplyHelper {

    private PageOptimizePostApplyHelper() {
    }

    /**
     * 修正结果：是否做了非样式结构修正、是否补了 :deep。
     */
    public static final class CorrectResult {
        private final String source;
        private final boolean structuralFixed;
        private final boolean styleDeepFixed;

        public CorrectResult(String source, boolean structuralFixed, boolean styleDeepFixed) {
            this.source = source;
            this.structuralFixed = structuralFixed;
            this.styleDeepFixed = styleDeepFixed;
        }

        public String getSource() {
            return source;
        }

        public boolean isStructuralFixed() {
            return structuralFixed;
        }

        public boolean isStyleDeepFixed() {
            return styleDeepFixed;
        }

        public boolean isChanged() {
            return structuralFixed || styleDeepFixed;
        }
    }

    public static String correctAll(String vueSource, Map<String, String> commentToColumn,
            Set<String> allowedColumns, String requirement) {
        return correctAllDetailed(vueSource, commentToColumn, allowedColumns, requirement).getSource();
    }

    public static CorrectResult correctAllDetailed(String vueSource, Map<String, String> commentToColumn,
            Set<String> allowedColumns, String requirement) {
        if (vueSource == null) {
            return new CorrectResult(null, false, false);
        }
        String corrected = PageOptimizeFieldNameCorrector.correct(
                vueSource, commentToColumn, allowedColumns, requirement);
        corrected = PageOptimizeResetCorrector.correct(corrected, requirement);
        corrected = PageOptimizeRelateQueryParamsCorrector.correct(corrected);
        corrected = PageOptimizeNativeHeaderCorrector.correct(corrected);
        corrected = PageOptimizeDisplayNullCorrector.correct(corrected, requirement);
        boolean structuralFixed = !corrected.equals(vueSource);
        String withDeep = PageOptimizeStyleDeepCorrector.correct(corrected);
        boolean styleDeepFixed = !withDeep.equals(corrected);
        return new CorrectResult(withDeep, structuralFixed, styleDeepFixed);
    }
}
