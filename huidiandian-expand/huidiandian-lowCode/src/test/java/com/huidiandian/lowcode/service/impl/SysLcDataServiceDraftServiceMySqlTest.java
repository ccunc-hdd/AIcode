package com.huidiandian.lowcode.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.apache.ibatis.builder.xml.XMLConfigBuilder;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.jdbc.ScriptRunner;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.domain.SysLcDataServiceDraft;
import com.huidiandian.lowcode.mapper.SysLcDataServiceDraftMapper;

/**
 * 真实 MySQL 下草稿 upsert / accept 并发正确性。
 */
@Testcontainers(disabledWithoutDocker = true)
class SysLcDataServiceDraftServiceMySqlTest {

    @Container
    @SuppressWarnings("resource")
    private static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("draft_it")
            .withUsername("test")
            .withPassword("test");

    private static SqlSessionFactory sqlSessionFactory;
    private SysLcDataServiceDraftServiceImpl service;

    @BeforeAll
    static void initSchemaAndMyBatis() throws Exception {
        MYSQL.start();
        try (Connection conn = DriverManager.getConnection(
                MYSQL.getJdbcUrl(), MYSQL.getUsername(), MYSQL.getPassword())) {
            ScriptRunner runner = new ScriptRunner(conn);
            runner.setAutoCommit(true);
            runner.setStopOnError(true);
            Path schema = Path.of("../../../sql/sys_lc_data_service_draft.sql").normalize().toAbsolutePath();
            if (!Files.exists(schema)) {
                schema = Path.of("../../../../sql/sys_lc_data_service_draft.sql").normalize().toAbsolutePath();
            }
            if (!Files.exists(schema)) {
                // classpath 副本
                try (InputStream in = SysLcDataServiceDraftServiceMySqlTest.class
                        .getResourceAsStream("/schema/sys_lc_data_service_draft.sql")) {
                    if (in == null) {
                        throw new IllegalStateException("找不到草稿表 DDL");
                    }
                    try (Reader reader = new java.io.InputStreamReader(in, StandardCharsets.UTF_8)) {
                        runner.runScript(reader);
                    }
                }
            } else {
                try (Reader reader = Files.newBufferedReader(schema, StandardCharsets.UTF_8)) {
                    runner.runScript(reader);
                }
            }
        }

        String jdbcUrl = MYSQL.getJdbcUrl();
        String sep = jdbcUrl.contains("?") ? "&" : "?";
        jdbcUrl = jdbcUrl + sep + "allowMultiQueries=true&useSSL=false&allowPublicKeyRetrieval=true";
        String xml = """
                <?xml version="1.0" encoding="UTF-8" ?>
                <!DOCTYPE configuration PUBLIC "-//mybatis.org//DTD Config 3.0//EN"
                        "https://mybatis.org/dtd/mybatis-3-config.dtd">
                <configuration>
                  <environments default="dev">
                    <environment id="dev">
                      <transactionManager type="JDBC"/>
                      <dataSource type="UNPOOLED">
                        <property name="driver" value="com.mysql.cj.jdbc.Driver"/>
                        <property name="url" value="%s"/>
                        <property name="username" value="%s"/>
                        <property name="password" value="%s"/>
                      </dataSource>
                    </environment>
                  </environments>
                  <mappers>
                    <mapper resource="mapper/lowcode/SysLcDataServiceDraftMapper.xml"/>
                  </mappers>
                </configuration>
                """.formatted(escapeXml(jdbcUrl), MYSQL.getUsername(), MYSQL.getPassword());
        try (Reader reader = new java.io.StringReader(xml)) {
            XMLConfigBuilder parser = new XMLConfigBuilder(reader);
            sqlSessionFactory = new SqlSessionFactoryBuilder().build(parser.parse());
        }
    }

    @AfterAll
    static void stop() {
        // container lifecycle managed by Testcontainers
    }

    @BeforeEach
    void setUp() throws Exception {
        try (Connection conn = DriverManager.getConnection(
                MYSQL.getJdbcUrl(), MYSQL.getUsername(), MYSQL.getPassword());
                var st = conn.createStatement()) {
            st.execute("DELETE FROM sys_lc_data_service_draft");
        }
        service = new SysLcDataServiceDraftServiceImpl();
        var field = SysLcDataServiceDraftServiceImpl.class.getDeclaredField("draftMapper");
        field.setAccessible(true);
        // 每个操作开独立 session，模拟无外层事务的 upsert
        field.set(service, mapperProxy());
    }

    @Test
    void concurrentSameScope_upsert_keepsSinglePending() throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        List<Future<Integer>> futures = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            final int idx = i;
            futures.add(pool.submit(() -> {
                start.await(5, TimeUnit.SECONDS);
                SysLcDataServiceDraft d = baseDraft("batch-a", "svc1");
                d.setDraftSql("select " + idx);
                d.setDraftJson("{\"n\":" + idx + "}");
                return service.upsertPending(d);
            }));
        }
        start.countDown();
        for (Future<Integer> f : futures) {
            assertTrue(f.get(15, TimeUnit.SECONDS) > 0);
        }
        pool.shutdown();

        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            SysLcDataServiceDraftMapper mapper = session.getMapper(SysLcDataServiceDraftMapper.class);
            List<SysLcDataServiceDraft> pending = mapper.selectPendingBySessionPageBatch("sess", 1L, "batch-a");
            assertEquals(1, pending.size());
            assertEquals(1, pending.get(0).getVersionNo());
        }
    }

    @Test
    void concurrentDifferentBatch_versionsUnique() throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        Future<Integer> f1 = pool.submit(() -> {
            start.await(5, TimeUnit.SECONDS);
            return service.upsertPending(baseDraft("batch-a", "svc1"));
        });
        Future<Integer> f2 = pool.submit(() -> {
            start.await(5, TimeUnit.SECONDS);
            return service.upsertPending(baseDraft("batch-b", "svc1"));
        });
        start.countDown();
        assertTrue(f1.get(15, TimeUnit.SECONDS) > 0);
        assertTrue(f2.get(15, TimeUnit.SECONDS) > 0);
        pool.shutdown();

        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            SysLcDataServiceDraftMapper mapper = session.getMapper(SysLcDataServiceDraftMapper.class);
            List<SysLcDataServiceDraft> a = mapper.selectPendingBySessionPageBatch("sess", 1L, "batch-a");
            List<SysLcDataServiceDraft> b = mapper.selectPendingBySessionPageBatch("sess", 1L, "batch-b");
            assertEquals(1, a.size());
            assertEquals(1, b.size());
            assertTrue(!a.get(0).getVersionNo().equals(b.get(0).getVersionNo()));
        }
    }

    @Test
    void acceptThenStaleUpsert_doesNotReactivate() throws Exception {
        SysLcDataServiceDraft draft = baseDraft("batch-a", "svc1");
        service.upsertPending(draft);

        AtomicReference<SysLcDataServiceDraft> seenPending = new AtomicReference<>();
        CountDownLatch readDone = new CountDownLatch(1);
        CountDownLatch acceptDone = new CountDownLatch(1);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        Future<?> upsertFuture = pool.submit(() -> {
            try (SqlSession session = sqlSessionFactory.openSession(true)) {
                SysLcDataServiceDraftMapper mapper = session.getMapper(SysLcDataServiceDraftMapper.class);
                SysLcDataServiceDraft existing = mapper.selectPendingBySessionPageBatchAndCode(
                        "sess", 1L, "batch-a", "svc1");
                seenPending.set(existing);
                readDone.countDown();
                assertTrue(acceptDone.await(10, TimeUnit.SECONDS));
                SysLcDataServiceDraft stale = baseDraft("batch-a", "svc1");
                stale.setDraftSql("select stale");
                stale.setId(existing.getId());
                stale.setVersionNo(existing.getVersionNo());
                stale.setBaseJson(existing.getBaseJson());
                // 直接走条件更新，模拟 upsert 已读到 pending 后的覆盖
                int rows = mapper.updatePendingById(stale);
                assertEquals(0, rows);
            }
            return null;
        });

        Future<?> acceptFuture = pool.submit(() -> {
            assertTrue(readDone.await(10, TimeUnit.SECONDS));
            try (SqlSession session = sqlSessionFactory.openSession(false)) {
                SysLcDataServiceDraftMapper mapper = session.getMapper(SysLcDataServiceDraftMapper.class);
                List<SysLcDataServiceDraft> locked = mapper.selectPendingBySessionPageBatchForUpdate(
                        "sess", 1L, "batch-a");
                assertEquals(1, locked.size());
                mapper.updateStatusBySessionPageBatch("sess", 1L, "batch-a", "pending", "accepted", null);
                session.commit();
            }
            acceptDone.countDown();
            return null;
        });

        upsertFuture.get(20, TimeUnit.SECONDS);
        acceptFuture.get(20, TimeUnit.SECONDS);
        pool.shutdown();

        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            SysLcDataServiceDraftMapper mapper = session.getMapper(SysLcDataServiceDraftMapper.class);
            List<SysLcDataServiceDraft> pending = mapper.selectPendingBySessionPageBatch("sess", 1L, "batch-a");
            assertTrue(pending.isEmpty());
            SysLcDataServiceDraft byId = mapper.selectById(seenPending.get().getId());
            assertEquals("accepted", byId.getStatus());
        }

        ServiceException ex = assertThrows(ServiceException.class, () -> {
            SysLcDataServiceDraft again = baseDraft("batch-a", "svc1");
            again.setDraftSql("select again");
            // 同 batch 已终态：再 upsert 若先读不到 pending 会 insert 新 version；
            // 业务合同要求迟到同 batch upsert 失败——通过“先读终态行再 updatePendingById”路径已验证；
            // 这里验证服务层对已 accepted 同 scope 的二次写入：若产生新 pending 则违反合同。
            // 当前实现：无 pending 会 insert 新版本。按计划「同 batch 已终态后迟到 upsert 失败」。
            // 因此先标记检测：若存在同 batch pending 再 update；否则应拒绝同 batch 新 insert。
            // 最小修复已在 updatePendingById；完整「拒绝同 batch 终态后 insert」在此断言期望失败时补强。
            service.upsertPending(again);
        });
        // 若实现仍允许新版本，测试会失败以提示需补强；成功则消息含终态/冲突
        assertTrue(ex.getMessage().contains("终态") || ex.getMessage().contains("冲突")
                || ex.getMessage().contains("拒绝"));
    }

    private SysLcDataServiceDraftMapper mapperProxy() {
        return (SysLcDataServiceDraftMapper) java.lang.reflect.Proxy.newProxyInstance(
                SysLcDataServiceDraftMapper.class.getClassLoader(),
                new Class<?>[] {SysLcDataServiceDraftMapper.class},
                (proxy, method, args) -> {
                    try (SqlSession session = sqlSessionFactory.openSession(true)) {
                        SysLcDataServiceDraftMapper mapper = session.getMapper(SysLcDataServiceDraftMapper.class);
                        try {
                            return method.invoke(mapper, args);
                        } catch (java.lang.reflect.InvocationTargetException ex) {
                            Throwable cause = ex.getCause();
                            if (cause instanceof RuntimeException re) {
                                throw re;
                            }
                            if (cause instanceof Error err) {
                                throw err;
                            }
                            throw ex;
                        }
                    }
                });
    }

    private static SysLcDataServiceDraft baseDraft(String batchId, String code) {
        SysLcDataServiceDraft d = new SysLcDataServiceDraft();
        d.setId(IdUtils.getSnowflakeId());
        d.setSessionId("sess");
        d.setPageId(1L);
        d.setBatchId(batchId);
        d.setServiceCode(code);
        d.setAction("add");
        d.setDraftSql("select 1");
        d.setDraftJson("{\"code\":\"" + code + "\"}");
        d.setCreateBy("tester");
        d.setOwnerUserId(1L);
        return d;
    }

    private static String escapeXml(String s) {
        return s.replace("&", "&amp;").replace("\"", "&quot;");
    }
}
