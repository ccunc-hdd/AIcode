package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * 静态 Vue 页面质量预检：决定一键转换前是否需重新生成初始化静态页。
 */
@Component
public class LowcodeStaticPageQualityChecker {

    private static final int MIN_VUE_SOURCE_LENGTH = 800;

    @Autowired
    private LowcodePageFieldHelper pageFieldHelper;

    /**
     * 预检结果
     */
    public static final class QualityResult {
        private final boolean needsRegeneration;
        private final List<String> issues;

        public QualityResult(boolean needsRegeneration, List<String> issues) {
            this.needsRegeneration = needsRegeneration;
            this.issues = issues != null ? issues : new ArrayList<>();
        }

        public boolean isNeedsRegeneration() {
            return needsRegeneration;
        }

        public List<String> getIssues() {
            return issues;
        }
    }

    public QualityResult evaluate(String vueSource) {
        return evaluate(null, vueSource);
    }

    public QualityResult evaluate(SysLcPageSource source, String vueSource) {
        List<String> issues = new ArrayList<>();
        boolean needsRegeneration = false;
        if (StringUtils.isEmpty(vueSource) || vueSource.trim().length() < MIN_VUE_SOURCE_LENGTH) {
            issues.add("页面源码为空或过短");
            needsRegeneration = true;
        }
        if (StringUtils.isNotEmpty(vueSource)) {
            String lower = vueSource.toLowerCase();
            if (!lower.contains("<template")) {
                issues.add("缺少 <template> 区块");
                needsRegeneration = true;
            }
            if (!lower.contains("<script")) {
                issues.add("缺少 <script setup> 区块");
                needsRegeneration = true;
            }
            if (!vueSource.contains("data-lc-type=") && !vueSource.contains("LC_DYNAMIC_START")) {
                issues.add("缺少低代码动态边界标记（data-lc-type 或 LC_DYNAMIC_START）");
            }
        }
        if (source != null && StringUtils.isNotEmpty(vueSource)) {
            List<String> fieldIssues = pageFieldHelper.collectStaticPageFieldIssues(source, vueSource);
            if (fieldIssues != null && !fieldIssues.isEmpty()) {
                issues.addAll(fieldIssues);
                needsRegeneration = true;
            }
        }
        return new QualityResult(needsRegeneration, issues);
    }
}
