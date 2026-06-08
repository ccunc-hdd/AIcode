package com.huidiandian.ai.service.lowcode.helper;

import java.util.Collections;
import java.util.List;
import com.huidiandian.lowcode.domain.SysLcDataService;

/**
 * 步骤 0 预检/初始化结果，用于主流程判断是否跳过 1～3 步。
 */
public final class LowcodeAgentStep0Result {

    public enum Mode {
        /** 预检通过，使用现有静态页 */
        PASSED,
        /** API 优先生成已完成 0a～0d，且已产出 analysis/sql/services */
        API_FIRST
    }

    private final Mode mode;
    private final String step11Result;
    private final String step12Result;
    private final List<SysLcDataService> services;

    private LowcodeAgentStep0Result(Mode mode, String step11Result, String step12Result,
            List<SysLcDataService> services) {
        this.mode = mode;
        this.step11Result = step11Result;
        this.step12Result = step12Result;
        this.services = services != null ? services : Collections.emptyList();
    }

    public static LowcodeAgentStep0Result passed() {
        return new LowcodeAgentStep0Result(Mode.PASSED, null, null, null);
    }

    public static LowcodeAgentStep0Result apiFirst(String step11Result, String step12Result,
            List<SysLcDataService> services) {
        return new LowcodeAgentStep0Result(Mode.API_FIRST, step11Result, step12Result, services);
    }

    public boolean isApiFirstCompleted() {
        return mode == Mode.API_FIRST;
    }

    public String getStep11Result() {
        return step11Result;
    }

    public String getStep12Result() {
        return step12Result;
    }

    public List<SysLcDataService> getServices() {
        return services;
    }
}
