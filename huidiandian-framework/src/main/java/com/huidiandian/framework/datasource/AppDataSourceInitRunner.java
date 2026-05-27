package com.huidiandian.framework.datasource;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import com.alibaba.druid.pool.DruidDataSource;

/**
 * 应用启动时，自动将数据库中已有的子应用数据源挂载到动态数据源
 * 解决系统冷启动后子应用数据源丢失问题
 *
 * @author huidiandian
 */
@Component
public class AppDataSourceInitRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AppDataSourceInitRunner.class);

    @Autowired
    private DynamicDataSource dynamicDataSource;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Value("${spring.datasource.druid.master.username}")
    private String masterDbUsername;

    @Value("${spring.datasource.druid.master.password}")
    private String masterDbPassword;

    @Override
    public void run(ApplicationArguments args) {
        log.info("========== [多应用] 开始加载子应用数据源 ==========");
        try {
            if (!checkTableExists("sys_app")) {
                log.warn("[多应用] 监测到当前数据库中不存在 sys_app 表，跳过加载子应用数据源");
                return;
            }
            List<Map<String, Object>> apps = jdbcTemplate.queryForList(
                "select app_key, db_url, db_username, db_password from sys_app where status = '0'"
            );
            int success = 0;
            int fail = 0;
            for (Map<String, Object> app : apps) {
                String appKey = (String) app.get("app_key");
                String dbUrl = (String) app.get("db_url");
                String dbUsername = (String) app.get("db_username");
                String dbPassword = (String) app.get("db_password");

                // 如果数据源已经存在（首次启动不会存在），跳过
                if (dynamicDataSource.containsDataSource(appKey)) {
                    log.info("子应用 [{}] 数据源已存在，跳过加载", appKey);
                    continue;
                }
                try {
                    DruidDataSource dataSource = new DruidDataSource();
                    dataSource.setUrl(dbUrl);
                    dataSource.setUsername(dbUsername != null ? dbUsername : masterDbUsername);
                    dataSource.setPassword(dbPassword != null ? dbPassword : masterDbPassword);
                    dataSource.setInitialSize(2);
                    dataSource.setMaxActive(10);
                    dataSource.setMinIdle(1);
                    dataSource.setMaxWait(60000);
                    // 测试连接有效性
                    dataSource.setValidationQuery("SELECT 1");
                    dataSource.setTestOnBorrow(false);
                    dataSource.setTestWhileIdle(true);
                    dataSource.init();

                    dynamicDataSource.addDataSource(appKey, dataSource);
                    log.info("子应用 [{}] 数据源加载成功", appKey);
                    success++;
                } catch (Exception e) {
                    log.warn("子应用 [{}] 数据源加载失败（可能是数据库不存在或配置错误）: {}", appKey, e.getMessage());
                    fail++;
                }
            }
            log.info("========== [多应用] 数据源加载完成，成功: {}，失败/跳过: {} ==========", success, fail);
        } catch (Exception e) {
            log.error("[多应用] 启动时加载子应用数据源发生异常", e);
        }
    }

    private boolean checkTableExists(String tableName) {
        try {
            jdbcTemplate.queryForList("SELECT 1 FROM " + tableName + " LIMIT 1");
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
