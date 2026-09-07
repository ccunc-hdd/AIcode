package com.huidiandian.sysintro.domain.dto;

import java.io.Serializable;
import java.util.List;

/**
 * 字段分组保存请求对象（向导步骤2：设置字段分组）
 *
 * @author huidiandian
 */
public class FieldGroupSaveDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 模块ID */
    private Long moduleId;

    /** 分组列表（按顺序渲染：每组先插入分组标题行，再排列组内字段） */
    private List<FieldGroupItem> groups;

    /**
     * 单个字段分组
     */
    public static class FieldGroupItem implements Serializable {
        private static final long serialVersionUID = 1L;

        /** 分组名称（生成 remark 说明字段的中文标题） */
        private String name;

        /** 组内字段（columnName 列表，按表单顺序） */
        private List<String> columns;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public List<String> getColumns() {
            return columns;
        }

        public void setColumns(List<String> columns) {
            this.columns = columns;
        }
    }

    public Long getModuleId() {
        return moduleId;
    }

    public void setModuleId(Long moduleId) {
        this.moduleId = moduleId;
    }

    public List<FieldGroupItem> getGroups() {
        return groups;
    }

    public void setGroups(List<FieldGroupItem> groups) {
        this.groups = groups;
    }
}
