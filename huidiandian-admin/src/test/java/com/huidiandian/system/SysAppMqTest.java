package com.huidiandian.system;

import com.huidiandian.HDDApplication;
import com.huidiandian.common.core.domain.entity.SysRole;
import com.huidiandian.common.core.domain.entity.SysUser;
import com.huidiandian.common.core.domain.model.LoginUser;
import com.huidiandian.system.domain.SysApp;
import com.huidiandian.system.mq.AppCreationConsumer;
import com.huidiandian.system.service.ISysAppService;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.*;

import org.springframework.test.annotation.DirtiesContext;
import org.junit.jupiter.api.AfterEach;

@SpringBootTest(classes = HDDApplication.class)
@TestPropertySource(properties = "rocketmq.enabled=false")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
public class SysAppMqTest {

    @Autowired
    private ISysAppService sysAppService;

    @Autowired(required = false)
    private AppCreationConsumer appCreationConsumer;

    @MockBean
    private RocketMQTemplate rocketMQTemplate;

    @MockBean
    private com.huidiandian.system.service.IAppDatabaseService appDatabaseService;

    private Long testAppId;

    @BeforeEach
    public void setUp() {
        // 强制开启 MQ 开关，但避开容器自动启动真实的生产者/消费者连接
        ReflectionTestUtils.setField(sysAppService, "mqEnabled", true);
        
        // 模拟登录用户 (超管 ID=1)
        SysUser user = new SysUser();
        user.setId(1L);
        user.setUserName("admin");
        List<SysRole> roles = new ArrayList<>();
        SysRole role = new SysRole();
        role.setRoleKey("admin");
        roles.add(role);
        user.setRoles(roles);

        LoginUser loginUser = new LoginUser(user, new HashSet<>());
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(loginUser, null, null);
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    @AfterEach
    public void tearDown() {
        if (testAppId != null) {
            try {
                // 清理主库记录 (子库由于 mock 了数据库服务，无需物理清理)
                sysAppService.deleteSysAppByAppIds(new Long[]{testAppId});
            } catch (Exception e) {}
        }
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testAppCreationWithMq() throws Exception {
        System.out.println("====== 开始并发创建应用与 MQ 流程测试 ======");

        // 1. 准备数据
        SysApp app = new SysApp();
        app.setAppName("MQ测试应用" + System.currentTimeMillis());
        app.setRemark("Testing MQ workflow");

        // 2. 执行插入
        int rows = sysAppService.insertSysApp(app);
        assertEquals(1, rows);
        assertNotNull(app.getAppId());
        this.testAppId = app.getAppId();
        
        // 3. 验证 MQ 消息发送
        // 使用 ArgumentCaptor 捕获消息
        ArgumentCaptor<String> destCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Object> messageCaptor = ArgumentCaptor.forClass(Object.class);
        
        // 稍微等待确保 afterCommit 执行
        verify(rocketMQTemplate, timeout(5000).times(1)).convertAndSend(destCaptor.capture(), messageCaptor.capture());
        
        String destination = destCaptor.getValue();
        Object sentMessage = messageCaptor.getValue();
        
        System.out.println("MQ 发送目标: " + destination);
        System.out.println("MQ 发送内容: " + sentMessage);
        
        assertEquals("huidiandian_app_topic:app_creation", destination);
        
        // 4. 模拟消费者处理
        String jsonMsg = (String) sentMessage;
        SysApp msgApp = com.alibaba.fastjson2.JSON.parseObject(jsonMsg, SysApp.class);
        sysAppService.initAppDatabase(msgApp);
        
        // 5. 验证数据库状态
        // 重新从数据库拉取，避免缓存
        SysApp dbApp = sysAppService.selectSysAppByAppId(app.getAppId());
        assertNotNull(dbApp, "应用记录应存在");
        System.out.println("最终应用状态: " + dbApp.getStatus());
        
        // 注意：由于是物理库测试逻辑，如果 initAppDatabase 内部由于没有物理连接报错，状态可能是 2。
        // 在该 Mock 环境下，我们重点测试的是 MQ 的分发逻辑。
        assertEquals("1", dbApp.getStatus(), "应用状态应为正常(1)");
        
        System.out.println("====== MQ 流程测试完成 ======");
    }
}
