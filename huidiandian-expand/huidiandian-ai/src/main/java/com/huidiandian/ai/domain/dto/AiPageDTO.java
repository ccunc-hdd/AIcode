package com.huidiandian.ai.domain.dto;

import java.io.Serializable;

/**
 * 页面创建结构 DTO
 *
 * @author antigravity
 * @date 2026-03-16
 */
public class AiPageDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * 页面名称
     */
    private String name;
    /**
     * 页面类型
     */
    private String type;
    /**
     * 页面内容/描述
     */
    private String content;
    /**
     * 层级级别 (模块/子系统)
     */
    private String level;
    /**
     * 所属层级名称
     */
    private String belong;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getLevel() {
        return level;
    }

    public void setLevel(String level) {
        this.level = level;
    }

    public String getBelong() {
        return belong;
    }

    public void setBelong(String belong) {
        this.belong = belong;
    }

    @Override
    public String toString() {
        return "AiPageDTO{" +
                "name='" + name + '\'' +
                ", type='" + type + '\'' +
                ", content='" + content + '\'' +
                ", level='" + level + '\'' +
                ", belong='" + belong + '\'' +
                '}';
    }
}
