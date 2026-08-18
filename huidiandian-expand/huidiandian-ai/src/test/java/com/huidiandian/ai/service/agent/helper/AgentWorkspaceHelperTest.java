package com.huidiandian.ai.service.agent.helper;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.huidiandian.common.exception.ServiceException;

/**
 * 一次性工作区的复制排除、路径逃逸与清理语义验证。
 *
 * @author huidiandian
 */
class AgentWorkspaceHelperTest {

    private static final String TASK_ID = "0a1b2c3d-4e5f-4678-8abc-0123456789ab";

    @TempDir
    private Path tempDir;

    private Path sourcePath;

    private Path workspaceRoot;

    private AgentWorkspaceHelper helper;

    @BeforeEach
    void setUp() throws Exception {
        sourcePath = tempDir.resolve("source");
        workspaceRoot = tempDir.resolve("workspaces");
        Files.createDirectories(sourcePath);
        Files.createDirectories(workspaceRoot);

        writeFile(sourcePath.resolve("pom.xml"), "<project/>");
        writeFile(sourcePath.resolve("src/main/java/App.java"), "class App {}");
        writeFile(sourcePath.resolve(".git/HEAD"), "ref: refs/heads/main");
        writeFile(sourcePath.resolve(".agent-snapshot/" + TASK_ID + "/snapshot.json"), "{}");
        writeFile(sourcePath.resolve("node_modules/vue/index.js"), "module.exports = {};");
        writeFile(sourcePath.resolve("target/classes/App.class"), "binary");

        helper = new AgentWorkspaceHelper();
        setField(helper, "sourcePath", sourcePath.toString());
        setField(helper, "workspaceRoot", workspaceRoot.toString());
    }

    @Test
    void prepareCopiesSourceAndSkipsExcludedDirs() {
        helper.prepare(TASK_ID);

        Path target = workspaceRoot.resolve(TASK_ID);
        assertTrue(Files.exists(target.resolve("pom.xml")));
        assertTrue(Files.exists(target.resolve("src/main/java/App.java")));
        assertFalse(Files.exists(target.resolve(".git")));
        assertFalse(Files.exists(target.resolve(".agent-snapshot")));
        assertFalse(Files.exists(target.resolve("node_modules")));
        assertFalse(Files.exists(target.resolve("target")));
    }

    @Test
    void onlineWriteCopiesOnlySlimPaths() throws Exception {
        writeFile(sourcePath.resolve(".agent/skills/vue-one-click-write-online/SKILL.md"), "# skill");
        writeFile(sourcePath.resolve("huidiandian-ui/src/utils/sfc-generator/mapping/pc-element.js"), "export {}");
        writeFile(sourcePath.resolve("huidiandian-ui/src/views/pc/dynamic/123/demo_0.vue"), "<template></template>");

        helper.prepare(TASK_ID, AgentPromptMetadataHelper.SKILL_ONLINE_WRITE, "123", "demo_0");

        Path target = workspaceRoot.resolve(TASK_ID);
        assertTrue(Files.exists(target.resolve(".agent/skills/vue-one-click-write-online/SKILL.md")));
        assertTrue(Files.exists(target.resolve("huidiandian-ui/src/utils/sfc-generator/mapping/pc-element.js")));
        assertTrue(Files.exists(target.resolve("huidiandian-ui/src/views/pc/dynamic/123/demo_0.vue")));
        assertTrue(Files.isDirectory(target.resolve("dataServiceSql")));
        assertFalse(Files.exists(target.resolve("pom.xml")));
        assertFalse(Files.exists(target.resolve("src/main/java/App.java")));
    }

    @Test
    void prepareOverwritesResidualWorkspace() throws Exception {
        Path target = workspaceRoot.resolve(TASK_ID);
        writeFile(target.resolve("stale/leftover.txt"), "上一轮任务残留");

        helper.prepare(TASK_ID);

        assertFalse(Files.exists(target.resolve("stale")));
        assertTrue(Files.exists(target.resolve("pom.xml")));
    }

    @Test
    void cleanupRemovesWorkspaceRecursivelyAndIsIdempotent() {
        helper.prepare(TASK_ID);
        Path target = workspaceRoot.resolve(TASK_ID);
        assertTrue(Files.exists(target));

        helper.cleanup(TASK_ID);
        assertFalse(Files.exists(target));
        // 目录已不存在时再次清理不应抛异常
        helper.cleanup(TASK_ID);
        assertTrue(Files.exists(workspaceRoot));
    }

    @Test
    void illegalTaskIdIsRejected() {
        assertThrows(ServiceException.class, () -> helper.prepare(null));
        assertThrows(ServiceException.class, () -> helper.prepare("../etc"));
        assertThrows(ServiceException.class, () -> helper.prepare("0A1B2C3D"));
        assertThrows(ServiceException.class, () -> helper.prepare("0a1b2c3d"));
        assertThrows(ServiceException.class, () -> helper.cleanup("../../tmp"));
    }

    /**
     * taskId 校验之外的第二道防线：即使拿到越界相对路径，也不允许解析出根目录之外的工作区。
     */
    @Test
    void taskPathRejectsEscapeOutsideWorkspaceRoot() throws Exception {
        Method taskPath = AgentWorkspaceHelper.class.getDeclaredMethod("taskPath", String.class);
        taskPath.setAccessible(true);

        InvocationTargetException error = assertThrows(InvocationTargetException.class,
                () -> taskPath.invoke(helper, "../evil"));
        assertTrue(error.getCause() instanceof ServiceException);

        Path resolved = (Path) taskPath.invoke(helper, TASK_ID);
        assertTrue(resolved.startsWith(workspaceRoot.toAbsolutePath().normalize()));
    }

    private static void writeFile(Path file, String content) throws Exception {
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
