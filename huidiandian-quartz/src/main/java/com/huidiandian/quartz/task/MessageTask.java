package com.huidiandian.quartz.task;

import java.util.Date;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.huidiandian.system.domain.SysMessage;
import com.huidiandian.system.service.ISysMessageService;

/**
 * 消息定时发送任务
 * 
 * @author huidiandian
 */
@Component("messageTask")
public class MessageTask {
    
    @Autowired
    private ISysMessageService messageService;
    
    /**
     * 扫描并发送到期的定时消息
     * 建议配置为每分钟执行一次：0 * * * * ?
     */
    public void sendScheduledMessages() {
        System.out.println("[MessageTask] 开始扫描定时发送消息...");
        
        try {
            // 查询所有待发送且时间已到的消息
            List<SysMessage> scheduledMessages = messageService.selectPendingScheduledMessages(new Date());
            
            if (scheduledMessages == null || scheduledMessages.isEmpty()) {
                System.out.println("[MessageTask] 没有待发送的定时消息");
                return;
            }
            
            System.out.println("[MessageTask] 找到 " + scheduledMessages.size() + " 条待发送消息，开始处理...");
            
            int successCount = 0;
            int failCount = 0;
            
            for (SysMessage message : scheduledMessages) {
                try {
                    // 更新消息：移到已发送文件夹，状态为 sent，清除定时时间
                    message.setFolder("sent");
                    message.setStatus("sent");
                    message.setScheduledSendTime(null);
                    messageService.updateMessage(message);
                    
                    // 更新收件人状态为已送达
                    messageService.updateRecipientsStatus(message.getId(), "delivered");
                    
                    // 记录发送轨迹
                    messageService.recordSendTimeline(message.getId(), message.getSenderId(), message.getSenderName());
                    
                    successCount++;
                    System.out.println("[MessageTask] 消息发送成功 - ID: " + message.getId() + ", 主题: " + message.getSubject());
                    
                } catch (Exception e) {
                    failCount++;
                    System.err.println("[MessageTask] 消息发送失败 - ID: " + message.getId() + ", 错误: " + e.getMessage());
                    e.printStackTrace();
                }
            }
            
            System.out.println("[MessageTask] 定时发送任务完成 - 成功: " + successCount + ", 失败: " + failCount);
            
        } catch (Exception e) {
            System.err.println("[MessageTask] 定时发送任务异常: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
