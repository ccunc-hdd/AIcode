package com.huidiandian.file.mq;

import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.core.domain.dto.FileProcessDTO;
import com.huidiandian.common.utils.StringUtils;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * 异步文件处理消费者
 * 处理文件上传后的耗时任务（如：OCR识别、扫描、缩略图生成等）
 */
@Service
@ConditionalOnProperty(name = "rocketmq.enabled", havingValue = "true")
@RocketMQMessageListener(topic = "${huidiandian.mq.fileProcessTopic:sys_file_process}", consumerGroup = "sys_file_process_group")
public class FileProcessConsumer implements RocketMQListener<FileProcessDTO> {
    private static final Logger log = LoggerFactory.getLogger(FileProcessConsumer.class);

    @Override
    public void onMessage(FileProcessDTO dto) {
        log.info("【异步文件处理】开始处理文件: {}", dto.getFileName());

        try {
            // 还原数据源上下文
            if (StringUtils.isNotEmpty(dto.getDataSource())) {
                DynamicDataSourceContextHolder.push(dto.getDataSource());
            }

            // 1. OCR 识别逻辑入口 (待实现)
            // performOcrAnalysis(dto);

            // 2. 病毒/合规扫描入口 (待实现)
            // performFileScan(dto);

            // 3. 缩略图生成入口 (待实现)
            // generateThumbnail(dto);

            log.info("【异步文件处理】处理成功: {}", dto.getFileName());
        } catch (Exception e) {
            log.error("【异步文件处理】执行异常: {}", dto.getFileName(), e);
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }
}
