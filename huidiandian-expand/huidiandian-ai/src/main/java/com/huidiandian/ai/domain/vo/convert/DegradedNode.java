package com.huidiandian.ai.domain.vo.convert;

/**
 * 降级节点（最终未成功绑定）。
 */
public class DegradedNode {

    private String nodePath;
    private String reason;

    public String getNodePath() {
        return nodePath;
    }

    public void setNodePath(String nodePath) {
        this.nodePath = nodePath;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
