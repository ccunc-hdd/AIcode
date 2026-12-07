package com.huidiandian.lowcode.mq;

import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.dto.DataServiceLogDTO;
import com.huidiandian.lowcode.service.log.ISysLcDataServiceLogService;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * 异步保存数据服务调用日志的 MQ 消费者
 */
@Service
@ConditionalOnProperty(name = "rocketmq.enabled", havingValue = "true")
@RocketMQMessageListener(topic = "${huidiandian.mq.dataServiceLogTopic:lc_data_service_log}", consumerGroup = "lc_data_service_log_group")
public class DataServiceLogConsumer implements RocketMQListener<DataServiceLogDTO> {
    private static final Logger log = LoggerFactory.getLogger(DataServiceLogConsumer.class);

    @Autowired
    private ISysLcDataServiceLogService sysLcDataServiceLogService;

    @Override
    public void onMessage(DataServiceLogDTO logDTO) {
        if (logDTO == null || logDTO.getLogEntity() == null) {
            return;
        }
        
        String dataSource = logDTO.getDataSource();
        boolean pushSource = StringUtils.isNotEmpty(dataSource) && !"master".equals(dataSource);
        
        try {
            // 还原多租户数据源上下文
            if (pushSource) {
                DynamicDataSourceContextHolder.push(dataSource);
            }
            
            // 执行落库保存
            sysLcDataServiceLogService.insertSysLcDataServiceLog(logDTO.getLogEntity());
            log.debug("成功异步保存数据服务调用日志: {}", logDTO.getLogEntity().getServiceCode());
            
        } catch (Exception e) {
            log.error("异步保存数据服务日志失败，服务编码: {}", logDTO.getLogEntity().getServiceCode(), e);
        } finally {
            if (pushSource) {
                DynamicDataSourceContextHolder.poll();
            }
        }
    }
}
