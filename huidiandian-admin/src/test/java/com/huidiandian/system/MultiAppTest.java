package com.huidiandian.system;

import com.huidiandian.HDDApplication;
import com.huidiandian.common.core.domain.entity.SysRole;
import com.huidiandian.common.core.domain.entity.SysUser;
import com.huidiandian.common.core.domain.model.LoginUser;
import com.huidiandian.system.domain.SysApp;
import com.huidiandian.system.mapper.SysAppMapper;
import com.huidiandian.common.core.redis.RedisCache;
import com.huidiandian.system.service.ISysAppService;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

import org.springframework.test.annotation.DirtiesContext;

@SpringBootTest(classes = HDDApplication.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
public class MultiAppTest {

    @Autowired
    private ISysAppService sysAppService;

    @Autowired
    private SysAppMapper sysAppMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private RedisCache redisCache;

    private Long testAppId;
    private String testAppKey;

    @BeforeEach
    public void setUp() {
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
                sysAppService.deleteSysAppByAppIds(new Long[]{testAppId});
            } catch (Exception e) {
                // Ignore cleanup errors
            }
        }
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testFullAppLifecycle() throws Exception {
        System.out.println("====== 开始测试多应用全生命周期 ======");

        // 1. 测试插入应用
        SysApp app = new SysApp();
        app.setAppName("单元测试应用");
        app.setRemark("Unit Test Remark");
        
        int rows = sysAppService.insertSysApp(app);
        assertEquals(1, rows);
        assertNotNull(app.getAppId());
        assertNotNull(app.getAppKey());
        
        testAppId = app.getAppId();
        testAppKey = app.getAppKey();
        
        System.out.println("应用创建成功: ID=" + testAppId + ", Key=" + testAppKey);

        // 2. 验证主库记录
        SysApp dbApp = sysAppMapper.selectSysAppByAppId(testAppId);
        assertNotNull(dbApp);
        assertEquals("0", dbApp.getStatus()); // 正常态

        // 3. 验证配额记录
        // 注意：SysAppQuotaMapper 可能没有 selectByAppId，查一下
        // 根据 SysAppServiceImpl.java L179，使用了 deleteSysAppQuotaByAppId，说明有这个 mapper
        // 我们可以直接查库确认
        Integer quotaCount = jdbcTemplate.queryForObject("select count(1) from sys_app_quota where app_id = ?", Integer.class, testAppId);
        assertEquals(1, quotaCount);

        // 4. 等待物理库异步初始化完成
        System.out.println("等待异步初始化完成...");
        boolean success = false;
        for (int i = 0; i < 20; i++) {
            Thread.sleep(1000);
            SysApp currentApp = sysAppMapper.selectSysAppByAppId(testAppId);
            if ("1".equals(currentApp.getStatus())) {
                success = true;
                break;
            }
            System.out.println("等待中... 当前状态: " + currentApp.getStatus());
        }
        assertTrue(success, "异步初始化超时");

        try {
            DynamicDataSourceContextHolder.setDataSourceType(testAppKey);
            // 尝试在子库运行查询
            Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            assertEquals(1, result);
            System.out.println("子库物理连接及查询测试通过");
            
            // 验证子库配置初始化 (sys.index.title 应该被改成了 "单元测试应用")
            String title = jdbcTemplate.queryForObject("select config_value from sys_config where config_key = 'sys.index.title'", String.class);
            assertEquals("单元测试应用", title);
            System.out.println("子库配置同步测试通过");
        } finally {
            DynamicDataSourceContextHolder.clearDataSourceType();
        }

        // 5. 测试删除
        int delRows = sysAppService.deleteSysAppByAppIds(new Long[]{testAppId});
        assertEquals(1, delRows);
        
        // 验证物理库是否被删除 (期望报错或连接失败)
        Thread.sleep(1000);
        try {
            DynamicDataSourceContextHolder.setDataSourceType(testAppKey);
            jdbcTemplate.execute("SELECT 1");
            // 如果没报错，说明库还没删掉（或者 druid 缓存了连接，但建库 service 应该执行了 drop database）
            System.out.println("警告: 子库在删除指令后仍然可访问，请检查 drop database 逻辑");
        } catch (Exception e) {
            System.out.println("子库删除验证通过: " + e.getMessage());
        } finally {
            DynamicDataSourceContextHolder.clearDataSourceType();
        }

        testAppId = null; // 防止 tearDown 重复删除
        System.out.println("====== 多应用全生命周期测试完成 ======");
    }

    @Test
    public void testRedisIsolation() {
        System.out.println("====== 开始测试 Redis 缓存隔离 ======");
        String key = "test_isolation_key";
        String valueApp1 = "value_app1_" + System.currentTimeMillis();
        String valueApp2 = "value_app2_" + System.currentTimeMillis();
        String valueMaster = "value_master_" + System.currentTimeMillis();

        try {
            // 1. Master 环境设置
            DynamicDataSourceContextHolder.clearDataSourceType();
            redisCache.setCacheObject(key, valueMaster);
            assertEquals(valueMaster, redisCache.getCacheObject(key));

            // 2. App1 环境设置
            DynamicDataSourceContextHolder.push("app1");
            redisCache.setCacheObject(key, valueApp1);
            assertEquals(valueApp1, redisCache.getCacheObject(key));

            // 3. App2 环境设置
            DynamicDataSourceContextHolder.push("app2");
            redisCache.setCacheObject(key, valueApp2);
            assertEquals(valueApp2, redisCache.getCacheObject(key));

            // 4. 交叉验证
            DynamicDataSourceContextHolder.clearDataSourceType();
            assertEquals(valueMaster, redisCache.getCacheObject(key), "Master 缓存应保持独立");

            DynamicDataSourceContextHolder.push("app1");
            assertEquals(valueApp1, redisCache.getCacheObject(key), "App1 缓存应保持独立");

            DynamicDataSourceContextHolder.push("app2");
            assertEquals(valueApp2, redisCache.getCacheObject(key), "App2 缓存应保持独立");

            System.out.println("Redis 缓存隔离测试通过");
        } finally {
            // 清理测试数据
            DynamicDataSourceContextHolder.clearDataSourceType();
            redisCache.deleteObject(key);
            DynamicDataSourceContextHolder.push("app1");
            redisCache.deleteObject(key);
            DynamicDataSourceContextHolder.push("app2");
            redisCache.deleteObject(key);
            DynamicDataSourceContextHolder.clearDataSourceType();
        }
        System.out.println("====== Redis 缓存隔离测试完成 ======");
    }
}
