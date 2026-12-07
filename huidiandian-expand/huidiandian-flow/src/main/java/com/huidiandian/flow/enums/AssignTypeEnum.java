package com.huidiandian.flow.enums;

/**
 * 审核人员类型枚举
 *
 * @author huidiandian
 */
public enum AssignTypeEnum {

    /** 角色 */
    ROLE("role", "角色"),
    /** 部门 */
    DEPT("dept", "部门"),
    /** 用户 */
    USER("user", "用户"),
    /** 所属部门负责人 */
    DEPT_LEADER("dept_leader", "所属部门负责人"),
    /** 所属单位负责人 */
    UNIT_LEADER("unit_leader", "所属单位负责人"),
    /** 提交者(发起人) */
    INITIATOR("initiator", "提交者"),
    /** 自定义审核人(SQL查询) */
    CUSTOM_SQL("custom_sql", "自定义审核人"),
    /** 相关负责人 */
    RELATED_PERSON("related_person", "相关负责人"),
    /** 前一环节审核人员 */
    PREV_APPROVER("prev_approver", "前一环节审核人员"),
    /** 上一环节人员指定 */
    PREV_APPOINT("prev_appoint", "上一环节人员指定");

    private final String code;
    private final String name;

    AssignTypeEnum(String code, String name) {
        this.code = code;
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public static AssignTypeEnum getByCode(String code) {
        for (AssignTypeEnum type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        return null;
    }

    public static String getNameByCode(String code) {
        AssignTypeEnum type = getByCode(code);
        return type != null ? type.getName() : code;
    }
}
