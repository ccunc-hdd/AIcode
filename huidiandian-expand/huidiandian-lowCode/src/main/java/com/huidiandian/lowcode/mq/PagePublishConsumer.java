package com.huidiandian.lowcode.mq;

import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.core.domain.entity.SysUser;
import com.huidiandian.common.core.domain.model.LoginUser;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.dto.PagePublishDTO;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;
import com.huidiandian.system.domain.SysNotice;
import com.huidiandian.system.service.ISysNoticeService;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.Date;

/**
 * 低代码页面发布消息消费者
 */
@Service
@ConditionalOnProperty(name = "rocketmq.enabled", havingValue = "true")
@RocketMQMessageListener(topic = "${huidiandian.mq.pagePublishTopic:lc_page_publish}", consumerGroup = "lc_page_publish_group")
public class PagePublishConsumer implements RocketMQListener<PagePublishDTO> {
    private static final Logger log = LoggerFactory.getLogger(PagePublishConsumer.class);

    @Autowired
    private SysLcDynamicPageService dynamicPageService;

    @Autowired
    private ISysNoticeService noticeService;

    @Override
    public void onMessage(PagePublishDTO publishDTO) {
        log.info("接收到页面发布异步消息: pageCode={}, version={}", publishDTO.getPageCode(), publishDTO.getVersionNum());
        
        try {
            // 1. 还原上下文环境 (数据源 + 用户)
            if (StringUtils.isNotEmpty(publishDTO.getDataSource())) {
                DynamicDataSourceContextHolder.push(publishDTO.getDataSource());
            }
            
            if (publishDTO.getUserId() != null) {
                LoginUser loginUser = new LoginUser();
                SysUser user = new SysUser();
                user.setId(publishDTO.getUserId());
                user.setUserName(publishDTO.getUsername());
                loginUser.setUser(user);
                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(loginUser, null, null);
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }

            // 2. 执行发布发布
            dynamicPageService.executePublish(publishDTO);

            // 3. 发送成功通知给用户
            sendPublishNotice(publishDTO, true, null);
            log.info("页面发布成功: pageCode={}, version={}", publishDTO.getPageCode(), publishDTO.getVersionNum());

        } catch (Exception e) {
            log.error("页面异步发布失败: {}", e.getMessage(), e);
            // 4. 发送失败通知给用户
            sendPublishNotice(publishDTO, false, e.getMessage());
        } finally {
            DynamicDataSourceContextHolder.poll();
            SecurityContextHolder.clearContext();
        }
    }

    /**
     * 发送系统通知
     */
    private void sendPublishNotice(PagePublishDTO dto, boolean success, String errorMsg) {
        try {
            SysNotice notice = new SysNotice();
            notice.setNoticeTitle("页面发布" + (success ? "成功" : "失败"));
            String content = String.format("您的页面 [%s] 版本 [%s] %s。", 
                    dto.getPageCode(), dto.getVersionNum(), (success ? "已成功发布" : "发布失败"));
            if (!success && errorMsg != null) {
                content += " 错误原因: " + errorMsg;
            }
            notice.setNoticeContent(content);
            notice.setNoticeType("2"); // 2=公告 (或根据业务定义新的类型)
            notice.setCreateBy("SYSTEM");
            notice.setCreateTime(new Date());
            notice.setStatus("0");
            // 注意：RuoYi 原生 Notice 是全局的。如果需要定向给用户，可能需要扩展通知表。
            // 这里的实现是插入一条全局通知，前端 HeaderNotice 会拉取最新的显示。
            noticeService.insertNotice(notice);
        } catch (Exception e) {
            log.error("发送系统通知失败", e);
        }
    }
}
