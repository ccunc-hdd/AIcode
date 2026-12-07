package com.huidiandian.lowcode.domain.event;

import org.springframework.context.ApplicationEvent;

/**
 * 套件审核通过事件。
 * lowcode 模块发布，ai 模块监听并触发静默编译。
 */
public class SuitePublishedEvent extends ApplicationEvent {

    private final Long suiteId;

    public SuitePublishedEvent(Object source, Long suiteId) {
        super(source);
        this.suiteId = suiteId;
    }

    public Long getSuiteId() {
        return suiteId;
    }
}
