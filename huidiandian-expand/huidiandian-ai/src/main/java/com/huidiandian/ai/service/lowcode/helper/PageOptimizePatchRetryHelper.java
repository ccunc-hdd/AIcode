package com.huidiandian.ai.service.lowcode.helper;

import java.util.List;

import com.huidiandian.common.utils.StringUtils;

/**
 * 补丁未命中或未产生变化时，构造带诊断信息的重试 Prompt（适用于任意优化需求）。
 */
public final class PageOptimizePatchRetryHelper {

    private static final int MAX_DIAG_BLOCKS = 4;

    private PageOptimizePatchRetryHelper() {
    }

    /**
     * 是否值得做一次「匹配修正」重试（与需求内容无关的通用条件）。
     */
    public static boolean shouldRetry(PageOptimizePatchApplier.ApplyResult applyResult,
            String corrected, String originalVue, String aiOutput) {
        if (StringUtils.isEmpty(aiOutput) || PageOptimizePatchApplier.parsePatches(aiOutput).isEmpty()) {
            return false;
        }
        if (applyResult == null) {
            return true;
        }
        if (applyResult.getAppliedCount() == 0) {
            return true;
        }
        if (!applyResult.getErrors().isEmpty()) {
            return true;
        }
        return StringUtils.isNotEmpty(originalVue)
                && StringUtils.isNotEmpty(corrected)
                && corrected.equals(originalVue);
    }

    /**
     * 在原始 userPrompt 后追加失败诊断，要求 AI 仅重输出可匹配的 SEARCH/REPLACE。
     */
    public static String buildRetryPrompt(String userPrompt, String workingVue,
            PageOptimizePatchApplier.ApplyResult applyResult, String priorAiOutput) {
        StringBuilder sb = new StringBuilder(userPrompt.length() + 2048);
        sb.append(userPrompt);
        sb.append("\n\n【补丁匹配失败 — 必须修正 SEARCH 原文后重试】\n");
        sb.append("上一次输出的差异块未能全部应用到「5. 待优化的当前页面源码」。\n");
        sb.append("现在禁止解释、禁止完整 Vue、禁止重复清单。\n");
        sb.append("必须重新输出差异块；每个 SEARCH 必须从上面源码中**逐字复制**（含缩进/空格/换行）。\n");
        sb.append("REPLACE 只写该片段修改后的内容。\n");
        sb.append("若上一次输出含数据服务 ```json```，本次须一并重新输出（修改已有服务时 code 保持一致）。\n\n");

        List<PageOptimizePatchApplier.Patch> patches = PageOptimizePatchApplier.parsePatches(priorAiOutput);
        if (applyResult != null && !applyResult.getStatuses().isEmpty()) {
            appendStatusDiagnostics(sb, workingVue, applyResult.getStatuses(), patches);
        } else if (applyResult != null && !applyResult.getErrors().isEmpty()) {
            for (int i = 0; i < Math.min(applyResult.getErrors().size(), MAX_DIAG_BLOCKS); i++) {
                sb.append("- ").append(applyResult.getErrors().get(i)).append('\n');
            }
        } else {
            for (int i = 0; i < Math.min(patches.size(), MAX_DIAG_BLOCKS); i++) {
                PageOptimizePatchApplier.Patch patch = patches.get(i);
                sb.append(PageOptimizePatchApplier.diagnoseSearchMiss(workingVue, patch.getFind(), i));
                sb.append('\n');
            }
        }
        return sb.toString();
    }

    private static void appendStatusDiagnostics(StringBuilder sb, String workingVue,
            List<PageOptimizePatchApplier.PatchStatus> statuses,
            List<PageOptimizePatchApplier.Patch> patches) {
        int emitted = 0;
        for (PageOptimizePatchApplier.PatchStatus status : statuses) {
            if (status.isSuccess()) {
                continue;
            }
            if (emitted >= MAX_DIAG_BLOCKS) {
                sb.append("- （其余失败块已省略，请优先修正以上块）\n");
                break;
            }
            int idx = status.getIndex() - 1;
            if (StringUtils.isNotEmpty(status.getReason())) {
                sb.append("- ").append(status.getReason()).append('\n');
            }
            if (idx >= 0 && idx < patches.size()) {
                sb.append(PageOptimizePatchApplier.diagnoseSearchMiss(
                        workingVue, patches.get(idx).getFind(), idx));
                sb.append('\n');
            }
            emitted++;
        }
    }
}
