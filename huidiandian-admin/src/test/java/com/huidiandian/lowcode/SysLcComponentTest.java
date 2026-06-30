package com.huidiandian.lowcode;

import com.huidiandian.HDDApplication;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.lowcode.domain.SysLcComponent;
import com.huidiandian.lowcode.engine.ComponentExecutionDispatcher;
import com.huidiandian.lowcode.engine.GroovyScriptExecutor;
import com.huidiandian.lowcode.service.ISysLcComponentImportService;
import com.huidiandian.lowcode.service.ISysLcComponentService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * 低代码自定义组件上传导入、子库 DDL 激活与 Groovy 安全沙箱执行集成测试类
 * 遵守《阿里巴巴 Java 开发手册》规范
 * 
 * @author Antigravity
 */
@SpringBootTest(classes = HDDApplication.class)
@ActiveProfiles("druid")
public class SysLcComponentTest {

    private static final Logger log = LoggerFactory.getLogger(SysLcComponentTest.class);

    @Autowired
    private ISysLcComponentImportService sysLcComponentImportService;

    @Autowired
    private ISysLcComponentService sysLcComponentService;

    @Autowired
    private ComponentExecutionDispatcher componentExecutionDispatcher;

    @Autowired
    private GroovyScriptExecutor groovyScriptExecutor;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    public void setup() {
        log.info(">>> 单元测试前置准备：自动原子化刷新测试主表扩展字段...");
        String[] alterSqls = {
            "ALTER TABLE `sys_lc_component` ADD COLUMN `backend_type` varchar(32) NOT NULL DEFAULT 'NONE' COMMENT '后端类型'",
            "ALTER TABLE `sys_lc_component` ADD COLUMN `backend_script` longtext DEFAULT NULL COMMENT '后端 Groovy 脚本'",
            "ALTER TABLE `sys_lc_component` ADD COLUMN `vue_content` longtext DEFAULT NULL COMMENT '前端 Vue 页面源码'",
            "ALTER TABLE `sys_lc_component` ADD COLUMN `ddl_script` text DEFAULT NULL COMMENT '组件专属建表 DDL'",
            "ALTER TABLE `sys_lc_component` ADD COLUMN `owner_app` varchar(64) DEFAULT 'main' COMMENT '源子应用ID'",
            "ALTER TABLE `sys_lc_component` ADD COLUMN `is_market` char(1) DEFAULT '0' COMMENT '是否发布到组件市场'",
            "CREATE TABLE IF NOT EXISTS `sys_lc_component_sub_app` (\n" +
            "    `id` bigint NOT NULL COMMENT '主键ID',\n" +
            "    `component_code` varchar(64) NOT NULL COMMENT '组件编码',\n" +
            "    `sub_app_id` varchar(64) NOT NULL COMMENT '子应用ID',\n" +
            "    `status` char(1) DEFAULT '1' COMMENT '启用状态',\n" +
            "    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',\n" +
            "    PRIMARY KEY (`id`),\n" +
            "    UNIQUE KEY `ukey_app_comp` (`sub_app_id`, `component_code`)\n" +
            ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='子应用低代码组件启用关系表'"
        };

        for (String sql : alterSqls) {
            try {
                jdbcTemplate.execute(sql);
            } catch (Exception e) {
                // 忽略字段已存在等常见警告，只记录诊断
                log.info("执行列刷新 [{}...]: {}", sql.substring(0, Math.min(sql.length(), 40)), e.getMessage());
            }
        }
    }

    @Test
    public void testComponentUploadAndExecutionFlow() throws IOException {
        log.info(">>> 开始执行低代码组件上传与沙箱激活测试...");

        // 1. 内存中 Mock 组装一个合法的组件 Zip 压缩包
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            // 写入 manifest.json
            zos.putNextEntry(new ZipEntry("manifest.json"));
            String manifest = "{\n" +
                    "  \"componentCode\": \"test_comp_antigravity\",\n" +
                    "  \"componentName\": \"AI自定义测试组件\",\n" +
                    "  \"category\": \"common\",\n" +
                    "  \"description\": \"Antigravity 自动化集成测试组件\",\n" +
                    "  \"icon\": \"star\",\n" +
                    "  \"backendType\": \"GROOVY\"\n" +
                    "}";
            zos.write(manifest.getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();

            // 写入 index.vue
            zos.putNextEntry(new ZipEntry("index.vue"));
            String vue = "<template>\n" +
                    "  <div class=\"my-comp\">\n" +
                    "    <h3>Hello Antigravity LowCode Component</h3>\n" +
                    "  </div>\n" +
                    "</template>\n" +
                    "<script>\n" +
                    "export default {\n" +
                    "  name: 'TestComp'\n" +
                    "}\n" +
                    "</script>";
            zos.write(vue.getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();

            // 写入 backend.groovy
            zos.putNextEntry(new ZipEntry("backend.groovy"));
            String groovy = "import java.util.Map\n" +
                    "class test_comp_antigravityScript {\n" +
                    "    def helloAction(Map params) {\n" +
                    "        String inputName = params.get(\"name\")\n" +
                    "        return [code: 200, msg: \"Success from Groovy\", name: inputName, time: new Date().toString()]\n" +
                    "    }\n" +
                    "}";
            zos.write(groovy.getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();

            // 写入 init.sql (专属数据库建表 SQL)
            zos.putNextEntry(new ZipEntry("init.sql"));
            String sql = "CREATE TABLE IF NOT EXISTS test_comp_antigravity_tbl (\n" +
                    "  id BIGINT NOT NULL,\n" +
                    "  comp_name VARCHAR(100) DEFAULT NULL,\n" +
                    "  PRIMARY KEY (id)\n" +
                    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='自定义组件自动建表测试';";
            zos.write(sql.getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        }

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test_comp_antigravity.zip",
                "application/zip",
                baos.toByteArray()
        );

        // 2. 调用在线导入 API：将其上传并注册为 main 主应用的草稿组件，会自动触发 main 应用的 DDL 专属建表
        log.info(">>> 2. 模拟在线上传 ZIP 包解析与注册...");
        SysLcComponent component = sysLcComponentImportService.importComponentZip(file, "main");
        
        Assertions.assertNotNull(component);
        Assertions.assertEquals("test_comp_antigravity", component.getComponentCode());
        Assertions.assertEquals("0", component.getIsMarket()); // 私有草稿状态

        // 3. 校验主库是否已正常持久化
        SysLcComponent dbComp = sysLcComponentService.selectSysLcComponentById(component.getId());
        Assertions.assertNotNull(dbComp);
        Assertions.assertTrue(dbComp.getVueContent().contains("Hello Antigravity"));

        // 4. 通过网关分发执行 Groovy 后端动作
        log.info(">>> 4. 模拟网关路由至 Groovy 动作执行...");
        Map<String, Object> params = new HashMap<>();
        params.put("name", "Antigravity AI Agent");

        Object responseObj = componentExecutionDispatcher.dispatch(
                "test_comp_antigravity",
                "helloAction",
                params,
                "main"
        );

        Assertions.assertNotNull(responseObj);
        Assertions.assertTrue(responseObj instanceof Map);
        Map<?, ?> responseMap = (Map<?, ?>) responseObj;
        Assertions.assertEquals(200, responseMap.get("code"));
        Assertions.assertEquals("Antigravity AI Agent", responseMap.get("name"));
        log.info(">>> 组件动作执行输出验证成功: {}", responseObj);

        // 5. 物理清理测试脏数据
        log.info(">>> 5. 回滚清理测试数据...");
        sysLcComponentImportService.disableComponent("test_comp_antigravity", "main");
        sysLcComponentService.deleteSysLcComponentByIds(new Long[]{component.getId()});
    }

    @Test
    public void testGroovySandboxSecurityRceBlock() {
        log.info(">>> 开始执行 Groovy 安全沙箱 RCE 越权拦截测试...");

        // 试图调用 System.exit(0) 的恶意脚本
        SysLcComponent badComponent = new SysLcComponent();
        badComponent.setComponentCode("bad_comp");
        badComponent.setBackendType("GROOVY");
        badComponent.setBackendScript(
                "class bad_compScript {\n" +
                "    def execute(java.util.Map p) {\n" +
                "        System.exit(0);\n" +
                "    }\n" +
                "}"
        );

        // 试图加载 Runtime 命令执行的恶意脚本
        SysLcComponent rceComponent = new SysLcComponent();
        rceComponent.setComponentCode("rce_comp");
        rceComponent.setBackendType("GROOVY");
        rceComponent.setBackendScript(
                "class rce_compScript {\n" +
                "    def execute(java.util.Map p) {\n" +
                "        java.lang.Runtime.getRuntime().exec(\"calc.exe\");\n" +
                "    }\n" +
                "}"
        );

        // 校验：安全沙箱应该在编译期直接拦截非白名单类（System, Runtime）并抛出 ServiceException 异常
        Assertions.assertThrows(ServiceException.class, () -> {
            groovyScriptExecutor.execute(badComponent, "execute", new HashMap<>());
        }, "沙箱未能拦截 System.exit()");

        Assertions.assertThrows(ServiceException.class, () -> {
            groovyScriptExecutor.execute(rceComponent, "execute", new HashMap<>());
        }, "沙箱未能拦截 Runtime 命令执行");

        log.info(">>> RCE 安全沙箱拦截测试全部通过！系统已安全阻断越权操作。");
    }
}
