package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.List;

/**
 * 页面区域布局描述符：AI 只标记区域与字段，组件由 sfc-generator 生成。
 */
public class LowcodePageLayoutDescriptor {

    private List<LowcodeFormBlockBinding> formBlocks = new ArrayList<>();

    private List<LowcodeListBlockBinding> listBlocks = new ArrayList<>();

    public List<LowcodeFormBlockBinding> getFormBlocks() {
        return formBlocks;
    }

    public void setFormBlocks(List<LowcodeFormBlockBinding> formBlocks) {
        this.formBlocks = formBlocks != null ? formBlocks : new ArrayList<>();
    }

    public List<LowcodeListBlockBinding> getListBlocks() {
        return listBlocks;
    }

    public void setListBlocks(List<LowcodeListBlockBinding> listBlocks) {
        this.listBlocks = listBlocks != null ? listBlocks : new ArrayList<>();
    }

    public static class LowcodeFormBlockBinding {

        private String blockId;
        private String tableName;
        private List<LowcodeFormFieldBinding> fields = new ArrayList<>();

        public String getBlockId() {
            return blockId;
        }

        public void setBlockId(String blockId) {
            this.blockId = blockId;
        }

        public String getTableName() {
            return tableName;
        }

        public void setTableName(String tableName) {
            this.tableName = tableName;
        }

        public List<LowcodeFormFieldBinding> getFields() {
            return fields;
        }

        public void setFields(List<LowcodeFormFieldBinding> fields) {
            this.fields = fields != null ? fields : new ArrayList<>();
        }
    }
}
