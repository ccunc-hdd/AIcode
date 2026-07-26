package com.huidiandian.ai.domain.vo.convert;

import java.util.List;

/**
 * 新建数据服务意图（确认后由服务端分配 serviceCode）。
 */
public class NewServiceIntent {

    private List<String> tables;
    private String purpose;

    public List<String> getTables() {
        return tables;
    }

    public void setTables(List<String> tables) {
        this.tables = tables;
    }

    public String getPurpose() {
        return purpose;
    }

    public void setPurpose(String purpose) {
        this.purpose = purpose;
    }
}
