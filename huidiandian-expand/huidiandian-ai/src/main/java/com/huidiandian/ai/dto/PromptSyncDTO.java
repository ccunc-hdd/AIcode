package com.huidiandian.ai.dto;

import com.huidiandian.ai.domain.Prompt;
import java.io.Serializable;

/**
 * AI提示词同步消息DTO
 */
public class PromptSyncDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 操作类型: add, update, delete */
    private String type;

    /** 提示词数据 (add/update时使用) */
    private Prompt prompt;

    /** 待删除的ID列表 (delete时使用) */
    private Long[] ids;

    /** 发送者数据源 (通常为 master) */
    private String dataSource;

    /** 目标应用 Key (仅在 type=init 或特定定向同步时使用) */
    private String targetAppKey;

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Prompt getPrompt() {
        return prompt;
    }

    public void setPrompt(Prompt prompt) {
        this.prompt = prompt;
    }

    public Long[] getIds() {
        return ids;
    }

    public void setIds(Long[] ids) {
        this.ids = ids;
    }

    public String getDataSource() {
        return dataSource;
    }

    public void setDataSource(String dataSource) {
        this.dataSource = dataSource;
    }

    public String getTargetAppKey() {
        return targetAppKey;
    }

    public void setTargetAppKey(String targetAppKey) {
        this.targetAppKey = targetAppKey;
    }

    @Override
    public String toString() {
        return "PromptSyncDTO{" +
                "type='" + type + '\'' +
                ", prompt=" + prompt +
                ", ids=" + (ids != null ? ids.length : 0) +
                ", dataSource='" + dataSource + '\'' +
                ", targetAppKey='" + targetAppKey + '\'' +
                '}';
    }
}
