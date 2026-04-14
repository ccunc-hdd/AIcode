package com.huidiandian.lowcode.mq;

import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.dto.ModelDdlDTO;
import com.huidiandian.lowcode.service.ISysLcModelService;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * 低代码物理模型 DDL 消息消费者
 */
@Service
@ConditionalOnProperty(name = "rocketmq.enabled", havingValue = "true")
@RocketMQMessageListener(topic = "${huidiandian.mq.modelDdlTopic:lc_model_ddl}", consumerGroup = "lc_model_ddl_group")
public class ModelDdlConsumer implements RocketMQListener<ModelDdlDTO> {
    private static final Logger log = LoggerFactory.getLogger(ModelDdlConsumer.class);

    @Autowired
    private ISysLcModelService sysLcModelService;

    @Override
    public void onMessage(ModelDdlDTO ddlDTO) {
        log.info("接收到物理模型 DDL 异步消息: actionType={}, tableName={}", ddlDTO.getActionType(), ddlDTO.getTableName());
        
        try {
            // 1. 还原上下文环境 (数据源)
            if (StringUtils.isNotEmpty(ddlDTO.getDataSource())) {
                DynamicDataSourceContextHolder.push(ddlDTO.getDataSource());
            }

            // 2. 执行具体 DDL 操作
            if ("CREATE_TABLE".equals(ddlDTO.getActionType())) {
                sysLcModelService.executeCreateTableDdl(ddlDTO.getTableName(), ddlDTO.getTableComment());
                log.info("物理建表 DDL 执行成功: {}", ddlDTO.getTableName());
            } else if ("ADD_COLUMN".equals(ddlDTO.getActionType())) {
                sysLcModelService.executeAddColumnDdl(ddlDTO.getTableName(), ddlDTO.getColumnName(), ddlDTO.getColumnType(), ddlDTO.getColumnComment());
                log.info("新增物理字段 DDL 执行成功: {} - {}", ddlDTO.getTableName(), ddlDTO.getColumnName());
            } else {
                log.warn("未知的 DDL 动作类型: {}", ddlDTO.getActionType());
            }
        } catch (Exception e) {
            log.error("物理模型 DDL 异步执行失败: actionType={}, tableName={}, error={}", 
                    ddlDTO.getActionType(), ddlDTO.getTableName(), e.getMessage(), e);
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }
}
