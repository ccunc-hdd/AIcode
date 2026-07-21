package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.huidiandian.common.utils.StringUtils;

/**
 * 将 &lt;style scoped&gt; 中未穿透的 Element Plus 内部类名自动包上 :deep()。
 * 修复线上「样式补丁已应用但预览无效果」的高频根因。
 */
public final class PageOptimizeStyleDeepCorrector {

    private static final Pattern EL_CLASS = Pattern.compile("\\.el-[a-zA-Z0-9_-]+");

    private static final Pattern DEEP_BLOCK = Pattern.compile(":deep\\s*\\([^)]*\\)");

    private PageOptimizeStyleDeepCorrector() {
    }

    /**
     * @return 修正后的整页源码；无需修正时返回原文
     */
    public static String correct(String vueSource) {
        if (StringUtils.isEmpty(vueSource)) {
            return vueSource;
        }
        String style = LowcodeVueTextUtil.extractVueBlock(vueSource, "style");
        if (StringUtils.isEmpty(style)) {
            return vueSource;
        }
        // 仅处理 scoped；无 scoped 时组件库类名可直接命中，不必强行 :deep
        String lower = vueSource.toLowerCase();
        int styleOpen = lower.indexOf("<style");
        if (styleOpen < 0) {
            return vueSource;
        }
        int styleTagEnd = lower.indexOf('>', styleOpen);
        if (styleTagEnd < 0) {
            return vueSource;
        }
        String openTag = vueSource.substring(styleOpen, styleTagEnd + 1);
        if (!openTag.toLowerCase().contains("scoped")) {
            return vueSource;
        }

        String correctedStyle = wrapBareElSelectors(style);
        if (correctedStyle.equals(style)) {
            return vueSource;
        }
        return LowcodeVueTextUtil.replaceVueBlockInner(vueSource, "style", correctedStyle);
    }

    /**
     * 收集仍未 :deep 包裹的 .el-*（用于告警；correct 之后应为空）。
     */
    public static List<String> findBareElSelectors(String vueSource) {
        List<String> bare = new ArrayList<>();
        if (StringUtils.isEmpty(vueSource)) {
            return bare;
        }
        String style = LowcodeVueTextUtil.extractVueBlock(vueSource, "style");
        if (StringUtils.isEmpty(style)) {
            return bare;
        }
        String masked = maskDeepBlocks(style);
        Matcher m = EL_CLASS.matcher(masked);
        while (m.find()) {
            String cls = m.group();
            if (!bare.contains(cls)) {
                bare.add(cls);
            }
        }
        return bare;
    }

    static String wrapBareElSelectors(String styleContent) {
        if (StringUtils.isEmpty(styleContent) || !styleContent.contains(".el-")) {
            return styleContent;
        }
        // 先把已有 :deep(...) 换成占位，避免重复包裹
        List<String> deepBlocks = new ArrayList<>();
        StringBuilder masked = new StringBuilder();
        Matcher deepMatcher = DEEP_BLOCK.matcher(styleContent);
        int last = 0;
        while (deepMatcher.find()) {
            masked.append(styleContent, last, deepMatcher.start());
            String token = "\u0000DEEP" + deepBlocks.size() + "\u0000";
            deepBlocks.add(deepMatcher.group());
            masked.append(token);
            last = deepMatcher.end();
        }
        masked.append(styleContent.substring(last));

        StringBuilder out = new StringBuilder();
        Matcher elMatcher = EL_CLASS.matcher(masked.toString());
        last = 0;
        String maskedStr = masked.toString();
        while (elMatcher.find()) {
            out.append(maskedStr, last, elMatcher.start());
            out.append(":deep(").append(elMatcher.group()).append(")");
            last = elMatcher.end();
        }
        out.append(maskedStr.substring(last));

        String restored = out.toString();
        for (int i = 0; i < deepBlocks.size(); i++) {
            restored = restored.replace("\u0000DEEP" + i + "\u0000", deepBlocks.get(i));
        }
        // 清理可能出现的 :deep(:deep(.el-xxx))
        restored = restored.replaceAll(":deep\\(\\s*:deep\\((\\.el-[a-zA-Z0-9_-]+)\\)\\s*\\)", ":deep($1)");
        return restored;
    }

    private static String maskDeepBlocks(String styleContent) {
        return DEEP_BLOCK.matcher(styleContent).replaceAll(" ");
    }
}
