package com.huidiandian.lowcode.constant;

/**
 * 低代码模块相关常量
 *
 * @author antigravity
 * @date 2026-03-16
 */
public class LowCodeConstants {

    /**
     * 模块类型分类标识
     */
    public static final String CATEGORY_TYPE_MODULE = "module_type";

    /**
     * 页面功能类型分类标识
     */
    public static final String CATEGORY_TYPE_PAGE_FUNC = "page_func_type";

    /**
     * 节点类型：子系统 (分类)
     */
    public static final String NODE_TYPE_SUBSYSTEM = "1";

    /**
     * 节点类型：模块 (模型)
     */
    public static final String NODE_TYPE_MODULE = "2";

    /**
     * 节点类型：页面
     */
    public static final String NODE_TYPE_PAGE = "3";

    /**
     * 终端类型：PC
     */
    public static final String TERMINAL_PC = "pc";

    /**
     * 终端类型：Mobile
     */
    public static final String TERMINAL_MOBILE = "mobile";

    /**
     * 手机端页面名称后缀
     */
    public static final String NAME_SUFFIX_MOBILE = "(手机端)";

    /**
     * 页面编码后缀：PC
     */
    public static final String CODE_SUFFIX_PC = "_pc";

    /**
     * 页面编码后缀：Mobile
     */
    public static final String CODE_SUFFIX_MOBILE = "_mobile";

    /**
     * 状态：正常 (0)
     */
    public static final String STATUS_NORMAL = "0";

    /**
     * 状态：停用/废弃 (1)
     */
    public static final String STATUS_DISABLE = "1";

    /**
     * 节点归属层级：模块
     */
    public static final String LEVEL_MODULE = "模块";

    /**
     * 创建类型：子系统层级
     */
    public static final String TYPE_SYS = "sys";

    /**
     * 创建类型：模块层级
     */
    public static final String TYPE_MODULE = "module";

    /**
     * 初始 Map 容量
     */
    public static final int DEFAULT_CAPACITY = 16;

    /**
     * 页面代码前缀
     */
    public static final String PAGE_CODE_PREFIX = "WP_";
}
