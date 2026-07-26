package com.huidiandian.ai.domain.vo.convert;

/**
 * 数据源决策（节点级 bind / keep_mock / skip）。
 */
public class DataSourceDecision {

    private String nodePath;
    private String action;
    private String source;
    private String table;
    private String serviceCode;
    private NewServiceIntent newService;

    public String getNodePath() {
        return nodePath;
    }

    public void setNodePath(String nodePath) {
        this.nodePath = nodePath;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getTable() {
        return table;
    }

    public void setTable(String table) {
        this.table = table;
    }

    public String getServiceCode() {
        return serviceCode;
    }

    public void setServiceCode(String serviceCode) {
        this.serviceCode = serviceCode;
    }

    public NewServiceIntent getNewService() {
        return newService;
    }

    public void setNewService(NewServiceIntent newService) {
        this.newService = newService;
    }
}
