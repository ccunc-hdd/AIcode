package com.huidiandian.ai.service.lowcode;

import com.huidiandian.lowcode.domain.event.SuitePublishedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * 套件审核通过事件监听器。
 * 监听 lowcode 模块发布的 {@link SuitePublishedEvent}，
 * 触发 AI 静默编译以生成 vue_source 并回写到元数据大 JSON 文件。
 */
@Component
public class SuitePublishedEventListener {

    private static final Logger log = LoggerFactory.getLogger(SuitePublishedEventListener.class);

    @Autowired
    private SuiteAiCompileService suiteAiCompileService;

    @EventListener
    public void onSuitePublished(SuitePublishedEvent event) {
        Long suiteId = event.getSuiteId();
        log.info("[SuiteCompile] 收到套件发布事件，suiteId={}", suiteId);
        suiteAiCompileService.compileAsync(suiteId);
    }
}
