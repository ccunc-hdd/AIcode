package com.huidiandian.ai.service.lowcode.helper;

/**
 * 转换前预检结果
 *
 * @author huidiandian
 */
public class LowcodePrecheckResult {

    public enum Action {
        /** 继续执行完整流水线 */
        CONTINUE,
        /** 流水线已结束（跳过或快速修复成功） */
        FINISHED
    }

    private final Action action;
    private final boolean success;

    private LowcodePrecheckResult(Action action, boolean success) {
        this.action = action;
        this.success = success;
    }

    public static LowcodePrecheckResult continuePipeline() {
        return new LowcodePrecheckResult(Action.CONTINUE, false);
    }

    public static LowcodePrecheckResult finished(boolean success) {
        return new LowcodePrecheckResult(Action.FINISHED, success);
    }

    public Action getAction() {
        return action;
    }

    public boolean isSuccess() {
        return success;
    }

    public boolean shouldContinue() {
        return action == Action.CONTINUE;
    }
}
