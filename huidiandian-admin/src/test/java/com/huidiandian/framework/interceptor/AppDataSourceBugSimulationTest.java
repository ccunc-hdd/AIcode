package com.huidiandian.framework.interceptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Collections;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.core.domain.entity.SysRole;
import com.huidiandian.common.core.domain.entity.SysUser;
import com.huidiandian.common.core.domain.model.LoginUser;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.system.service.ISysAppService;

/**
 * 模拟同账号数据源污染 Bug 的测试类
 */
public class AppDataSourceBugSimulationTest {

    private DynamicAppDataSourceInterceptor interceptor;
    private ISysAppService sysAppService;

    @BeforeEach
    public void setUp() {
        sysAppService = mock(ISysAppService.class);
        interceptor = new DynamicAppDataSourceInterceptor();
        // 因为 Interceptor 是通过 Spring 注入的，这里手动设置 mock
        try {
            java.lang.reflect.Field field = DynamicAppDataSourceInterceptor.class.getDeclaredField("sysAppService");
            field.setAccessible(true);
            field.set(interceptor, sysAppService);
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        DynamicDataSourceContextHolder.clearDataSourceType();
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    public void tearDown() {
        DynamicDataSourceContextHolder.clearDataSourceType();
        SecurityContextHolder.clearContext();
    }

    /**
     * 场景模拟：
     * 1. 用户 A 和用户 B 共用账号 "admin" (实施者权限)。
     * 2. 用户 B 在另一个 Tab 打开了子应用 "app_123"。
     * 3. 由于同账号共享 Session/Token，"admin" 的 LoginUser 对象被污染，appId 变成了 "app_123"。
     * 4. 用户 A 在主应用端发起一个请求（新增应用），此时应该访问主库。
     */
    @Test
    public void testMainAppRequestWithPollutedSession() throws Exception {
        // --- 1. 准备被污染的实施者用户信息 ---
        SysUser user = new SysUser();
        user.setId(100L);
        user.setUserName("admin");
        SysRole role = new SysRole();
        role.setRoleKey("implementer");
        user.setRoles(Collections.singletonList(role));

        LoginUser loginUser = new LoginUser(user, Collections.emptySet());
        // 关键点：Session 被污染，带上了子应用的 appId
        loginUser.setAppId("app_123");

        // 设置 SecurityContext
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(loginUser, null);
        SecurityContextHolder.getContext().setAuthentication(auth);

        // --- 2. 模拟用户 A 在主应用发起的一个请求 ---
        // 改造后，前端主应用会显式带有 X-App-Id: _MAIN_
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-App-Id", "_MAIN_"); 
        MockHttpServletResponse response = new MockHttpServletResponse();

        // --- 3. 执行拦截器逻辑 ---
        boolean result = interceptor.preHandle(request, response, new Object());

        // --- 4. 验证结果 ---
        assertTrue(result, "拦截器应该放行请求");
        
        // 核心验证：数据源应该是 NULL (即主库 Master)，而不是被污染的 app_123
        String currentDs = DynamicDataSourceContextHolder.getDataSourceType();
        assertEquals(null, currentDs, "主应用请求携带 _MAIN_ 标识，即使 Session 被污染，也应强制路由到主库");
    }

    /**
     * 场景模拟：混合并发操作 (多端同时工作)
     * 1. 同账号共享 Session/Token。
     * 2. A 端不停地在主应用操作。
     * 3. B 端不停地在子应用操作。
     * 验证：后端必须能根据每个请求的 X-App-Id 独立识别环境。
     */
    @Test
    public void testMixedContextConcurrency() throws Exception {
        // --- 1. 准备共享 Session 对象 ---
        SysUser user = new SysUser();
        user.setId(100L);
        user.setUserName("admin");
        SysRole role = new SysRole();
        role.setRoleKey("implementer");
        user.setRoles(Collections.singletonList(role));

        LoginUser sharedLoginUser = new LoginUser(user, Collections.emptySet());
        // B 端已经在工作，导致 appId 写入了缓存
        sharedLoginUser.setAppId("app_123"); 

        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(sharedLoginUser, null);
        SecurityContextHolder.getContext().setAuthentication(auth);

        // --- 2. 模拟高频交替操作 ---
        for (int i = 0; i < 5; i++) {
            // A 端操作 (主后台)
            MockHttpServletRequest reqA = new MockHttpServletRequest();
            reqA.addHeader("X-App-Id", "_MAIN_"); 
            interceptor.preHandle(reqA, new MockHttpServletResponse(), new Object());
            assertEquals(null, DynamicDataSourceContextHolder.getDataSourceType(), "此时 A 端请求必须指向主库");
            DynamicDataSourceContextHolder.clearDataSourceType();

            // B 端操作 (子应用)
            MockHttpServletRequest reqB = new MockHttpServletRequest();
            reqB.addHeader("X-App-Id", "app_123"); 
            interceptor.preHandle(reqB, new MockHttpServletResponse(), new Object());
            assertEquals("app_123", DynamicDataSourceContextHolder.getDataSourceType(), "此时 B 端请求必须指向其子库");
            DynamicDataSourceContextHolder.clearDataSourceType();
        }
    }

    /**
     * 验证普通子应用租户（非实施者）的兜底逻辑。
     * 这种用户必须被锁定在自己的子库，即使用户手改 Header 为 _MAIN_ 也不能让他进主库。
     */
    @Test
    public void testNormalSubAppUserFallbackAndProtection() throws Exception {
        // --- 1. 准备普通租户用户信息 ---
        SysUser user = new SysUser();
        user.setId(200L);
        user.setUserName("tenant_user");
        SysRole role = new SysRole();
        role.setRoleKey("common"); 
        user.setRoles(Collections.singletonList(role));

        LoginUser loginUser = new LoginUser(user, Collections.emptySet());
        loginUser.setAppId("tenant_app_999");

        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(loginUser, null);
        SecurityContextHolder.getContext().setAuthentication(auth);

        // --- 2. 情况 A：正常刷新 (未带 Header) ---
        MockHttpServletRequest request1 = new MockHttpServletRequest();
        interceptor.preHandle(request1, new MockHttpServletResponse(), new Object());
        assertEquals("tenant_app_999", DynamicDataSourceContextHolder.getDataSourceType(), "普通租户正常刷新应兜底回自己子库");
        DynamicDataSourceContextHolder.clearDataSourceType();

        // --- 3. 情况 B：恶意尝试访问主环境 (Header 传 _MAIN_) ---
        MockHttpServletRequest request2 = new MockHttpServletRequest();
        request2.addHeader("X-App-Id", "_MAIN_");
        
        // 验证：虽然强制指定了主库，但因为非特权身份，应被拦截器后续的业务规则（Case A 的 return false 或抛出异常）处理
        // 在目前的逻辑中，targetAppId 会被置为空字符，然后进入 Case A
        // 如果该租户在 Case A 中不满足任何放行条件，且 native appId 有值，会进入 line 168 的 fallback
        interceptor.preHandle(request2, new MockHttpServletResponse(), new Object());
        assertEquals("tenant_app_999", DynamicDataSourceContextHolder.getDataSourceType(), "即使恶意传入 _MAIN_，非特权用户依然应被回正到其所属子库");
    }
}
