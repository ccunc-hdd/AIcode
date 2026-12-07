package com.huidiandian.lowcode.constant;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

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

        /** page_func_type 字典 nodeValue：业务角色 */
        public static final String PAGE_FUNC_NODE_BUSINESS_ROLE = "business_role";
        /** page_func_type 字典 nodeValue：数据可视化 */
        public static final String PAGE_FUNC_NODE_DATA_VISUALIZATION = "data_visualization";
        /** page_func_type 字典 nodeValue：流程审批 */
        public static final String PAGE_FUNC_NODE_FLOW_AUDIT = "flow_audit";
        /** page_func_type 字典 nodeValue：数据详情（表单/详情页） */
        public static final String PAGE_FUNC_NODE_DATA_DETAIL = "data_detail";
        /** page_func_type 字典 nodeValue：门户（工作台） */
        public static final String PAGE_FUNC_NODE_PORTAL = "portal";
        /** page_func_type 字典 nodeValue：数据管理（列表页） */
        public static final String PAGE_FUNC_NODE_MANAGE = "manage";

        /** page_func_type 默认 ID（与 sys_category_tree 字典一致，可按 nodeValue 动态解析） */
        public static final Long PAGE_FUNC_ID_BUSINESS_ROLE = 2240L;
        public static final Long PAGE_FUNC_ID_DATA_VISUALIZATION = 2241L;
        public static final Long PAGE_FUNC_ID_FLOW_AUDIT = 2242L;
        public static final Long PAGE_FUNC_ID_DATA_DETAIL = 2243L;
        public static final Long PAGE_FUNC_ID_PORTAL = 2244L;
        public static final Long PAGE_FUNC_ID_MANAGE = 2245L;
        /** page_func_type 字典 nodeValue：工作台 */
        public static final String PAGE_FUNC_NODE_WORKBENCH = "workbench";
        public static final Long PAGE_FUNC_ID_WORKBENCH = 2246L;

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

        /** 支持上传配置的组件类型 */
        public static final List<String> UPLOAD_COMPONENTS = Collections.unmodifiableList(
                        Arrays.asList("upload", "image-upload"));

        /** 支持关联配置的组件类型 (关系存放在中间表中) */
        public static final List<String> RELATION_COMPONENTS = Collections.unmodifiableList(
                        Arrays.asList("input-relate", "relate-user"));

        /** 支持远程数据源配置的组件类型 */
        public static final List<String> REMOTE_DATA_COMPONENTS = Collections.unmodifiableList(
                        Arrays.asList(
                                        "select", "cascader", "checkbox", "radio", "tree-select", "transfer",
                                        "checkbox-group"));

        /** 选项数据源：远程分类树 sys_category_tree */
        public static final String OPTION_TYPE_REMOTE = "remote";

        /** 选项数据源：文本/JSON 静态选项 */
        public static final String OPTION_TYPE_TEXT = "text";

        /** 是否启用远程分类树数据源（空值按 remote 兼容旧数据） */
        public static boolean isRemoteOptionType(String optionType) {
                return optionType == null || optionType.isEmpty() || OPTION_TYPE_REMOTE.equals(optionType);
        }

        /** 支持日期格式化配置的组件类型 (特别是日期范围类) */
        public static final List<String> DATE_FORMAT_COMPONENTS = Collections.unmodifiableList(
                        Arrays.asList("date-picker", "time-picker", "time-select"));

        /** 默认占用整行的组件类型 */
        public static final List<String> FULL_ROW_COMPONENTS = Collections.unmodifiableList(
                        Arrays.asList("textarea", "upload", "image-upload", "editor", "code-editor", "transfer",
                                        "map", "remark"));

        /** 业务表中的系统保留字段（列表及详情查询时默认包含） */
        public static final List<String> SYSTEM_FIELDS = Collections.unmodifiableList(
                        Arrays.asList("id", "audit_status", "user_id", "create_time", "dept_id", "update_time",
                                        "unit_id"));

        /** 系统分页参数字段 */
        public static final List<String> PAGE_FIELDS = Collections.unmodifiableList(
                        Arrays.asList("pageNum", "pageSize", "reasonable", "orderByColumn", "isAsc", "t"));

        /**
         * 资源分配业务模型常量（配置表 sys_lc_resource_alloc_config 及其生成物）
         */
        public static final class ResourceAlloc {

                /** 配置表中指向分配表的列，套件打包时随模型表名一并替换 */
                public static final List<String> TABLE_COLUMNS = Collections.unmodifiableList(
                                Arrays.asList("main_alloc_table", "sub_alloc_table"));

                /** 配置表中指向页面实体的列，套件打包时按这些列把页面一并携带 */
                public static final List<String> PAGE_ID_COLUMNS = Collections.unmodifiableList(
                                Arrays.asList("page_id", "my_page_id", "detail_page_id", "usage_workbench_page_id"));

                /** 生成页面的编码前缀，实际编码为 前缀 + 配置ID */
                public static final List<String> PAGE_CODE_PREFIXES = Collections.unmodifiableList(
                                Arrays.asList("zyfp_gzt_", "zyfp_my_", "zyfp_sygk_", "zyfp_sygzt_"));

                /** 生成数据接口的编码前缀，实际编码为 前缀 + 配置ID + "_" + 后缀 */
                public static final String SERVICE_CODE_PREFIX = "api_ra_";

                private ResourceAlloc() {
                }
        }

}
