package com.huidiandian.ai.service.agent.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

    /**
     * 容器内无 yubao 二进制与 hook，工具链协议文件不得进工作区；项目约定入口仍需保留。
     */
    @Test
    void slimWorkspaceKeepsProjectConventionsButDropsYubaoProtocol() throws Exception {
        writeFile(sourcePath.resolve("CLAUDE.md"), "# 项目约定");
        writeFile(sourcePath.resolve("AGENTS.md"), "# 项目约定");
        writeFile(sourcePath.resolve(".claude/CLAUDE.md"), "# yubao 项目级规范入口");
        writeFile(sourcePath.resolve(".claude/rules/yubao.md"), "# yubao 协同协议");
        writeFile(sourcePath.resolve(".claude/rules/base.md"), "# 通用原则");
        writeFile(sourcePath.resolve(".agent/skills/vue-one-click-write-online/SKILL.md"), "# skill");

        helper.prepare(TASK_ID, AgentPromptMetadataHelper.SKILL_ONLINE_WRITE, "123", "demo_0");

        Path target = workspaceRoot.resolve(TASK_ID);
        assertTrue(Files.exists(target.resolve("CLAUDE.md")));
        assertTrue(Files.exists(target.resolve("AGENTS.md")));
        assertFalse(Files.exists(target.resolve(".claude/CLAUDE.md")));
        assertFalse(Files.exists(target.resolve(".claude/rules/yubao.md")));
        assertFalse(Files.exists(target.resolve(".claude/rules/base.md")));
    }

    @Test
    void optimizeCopiesOptimizeSkillAndSkipsApiTree() throws Exception {
        writeFile(sourcePath.resolve(".agent/skills/vue-page-optimize-online/SKILL.md"), "# optimize");
        writeFile(sourcePath.resolve(".agent/skills/vue-one-click-write-online/SKILL-reference.md"), "# ref");
        writeFile(sourcePath.resolve(".agent/skills/vue-one-click-write-online/reference/09-form-components.md"),
                "# form components");
        writeFile(sourcePath.resolve("huidiandian-ui/src/api/foo.js"), "export {}");
        writeFile(sourcePath.resolve("huidiandian-ui/src/views/pc/dynamic/123/demo_0.vue"), "<template></template>");

        helper.prepare(TASK_ID, AgentPromptMetadataHelper.SKILL_PAGE_OPTIMIZE, "123", "demo_0");

        Path target = workspaceRoot.resolve(TASK_ID);
        assertTrue(Files.exists(target.resolve(".agent/skills/vue-page-optimize-online/SKILL.md")));
        assertTrue(Files.exists(target.resolve(".agent/skills/vue-one-click-write-online/SKILL-reference.md")));
        assertTrue(Files.exists(
                target.resolve(".agent/skills/vue-one-click-write-online/reference/09-form-components.md")));
        assertTrue(Files.exists(target.resolve("huidiandian-ui/src/views/pc/dynamic/123/demo_0.vue")));
        assertFalse(Files.exists(target.resolve("huidiandian-ui/src/api/foo.js")));
        assertFalse(Files.exists(target.resolve("pom.xml")));
    }

    @Test
    void staticToDynamicCopiesSkillAndUsesSlimWorkspace() throws Exception {
        writeFile(sourcePath.resolve(".agent/skills/lowcode-static-to-dynamic/SKILL.md"), "# std");
        writeFile(sourcePath.resolve(".agent/skills/lowcode-static-to-dynamic/SKILL-reference.md"), "# ref");
        writeFile(sourcePath.resolve(".agent/skills/lowcode-static-to-dynamic/reference/10-frontend.md"),
                "# frontend");
        writeFile(sourcePath.resolve(".agent/skills/vue-one-click-write-online/SKILL-reference.md"), "# shared-ref");
        writeFile(sourcePath.resolve(".agent/skills/vue-one-click-write-online/reference/02-dataservice-insert.md"),
                "# shared-section");
        writeFile(sourcePath.resolve("huidiandian-ui/src/api/foo.js"), "export {}");
        writeFile(sourcePath.resolve("huidiandian-ui/src/views/pc/dynamic/123/demo_0.vue"), "<template></template>");
        writeFile(sourcePath.resolve("pom.xml"), "<project/>");

        helper.prepare(TASK_ID, AgentPromptMetadataHelper.SKILL_STATIC_TO_DYNAMIC, "123", "demo_0",
                "<template><div class=\"demo\"/></template>");

        Path target = workspaceRoot.resolve(TASK_ID);
        assertTrue(Files.exists(target.resolve(".agent/skills/lowcode-static-to-dynamic/SKILL.md")));
        assertTrue(Files.exists(target.resolve(".agent/skills/lowcode-static-to-dynamic/SKILL-reference.md")));
        assertTrue(Files.exists(target.resolve(".agent/skills/lowcode-static-to-dynamic/reference/10-frontend.md")));
        assertTrue(Files.exists(target.resolve(".agent/skills/vue-one-click-write-online/SKILL-reference.md")));
        assertTrue(Files.exists(
                target.resolve(".agent/skills/vue-one-click-write-online/reference/02-dataservice-insert.md")));
        assertTrue(Files.exists(target.resolve("huidiandian-ui/src/api/foo.js")));
        Path seededVue = target.resolve("huidiandian-ui/src/views/pc/dynamic/123/demo_0.vue");
        assertTrue(Files.exists(seededVue));
        assertEquals("<template><div class=\"demo\"/></template>",
                Files.readString(seededVue, StandardCharsets.UTF_8));
        assertTrue(Files.isDirectory(target.resolve("dataServiceSql")));
        assertFalse(Files.exists(target.resolve("pom.xml")));
    }

    @Test
    void optimizeSeedsVueSourceWhenHostFileMissing() throws Exception {
        writeFile(sourcePath.resolve(".agent/skills/vue-page-optimize-online/SKILL.md"), "# optimize");
        writeFile(sourcePath.resolve(".agent/skills/vue-one-click-write-online/SKILL-reference.md"), "# ref");
        writeFile(sourcePath.resolve("huidiandian-ui/src/utils/sfc-generator/mapping/pc-element.js"), "export {}");

        helper.prepare(TASK_ID, AgentPromptMetadataHelper.SKILL_PAGE_OPTIMIZE, "lc_tzgg",
                "tzgggl_1626_0", "<template><div class=\"tzgggl-page\"/></template>");

        Path vue = workspaceRoot.resolve(TASK_ID)
                .resolve("huidiandian-ui/src/views/pc/dynamic/lc_tzgg/tzgggl_1626_0.vue");
        assertTrue(Files.exists(vue));
        assertEquals("<template><div class=\"tzgggl-page\"/></template>",
                Files.readString(vue, StandardCharsets.UTF_8));
    }

    @Test
    void staticToDynamicPrepareRequiresVueSource() {
        assertThrows(ServiceException.class, () -> helper.prepare(
                TASK_ID, AgentPromptMetadataHelper.SKILL_STATIC_TO_DYNAMIC, "lc_demo", "demo_0", null));
    }

    @Test
    void writeTaskPromptFilesSplitsMetadata() throws Exception {
        helper.prepare(TASK_ID);
        helper.writeTaskPromptFiles(TASK_ID, "门禁与需求", "【元数据已注入】tables:\n- demo");
        Path taskPrompt = workspaceRoot.resolve(TASK_ID).resolve(".agent/task-prompt.md");
        Path metadata = workspaceRoot.resolve(TASK_ID).resolve(".agent/metadata-injected.md");
        assertTrue(Files.exists(taskPrompt));
        assertTrue(Files.exists(metadata));
        String taskText = Files.readString(taskPrompt, StandardCharsets.UTF_8);
        assertTrue(taskText.contains("门禁与需求"));
        assertTrue(taskText.contains("metadata-injected.md"));
        assertFalse(taskText.contains("tables:"));
        assertEquals("【元数据已注入】tables:\n- demo",
                Files.readString(metadata, StandardCharsets.UTF_8));
    }

    @Test
    void writeTaskPromptPersistsShortPrompt() throws Exception {
        helper.prepare(TASK_ID);
        helper.writeTaskPrompt(TASK_ID, "短提示词");
        Path file = workspaceRoot.resolve(TASK_ID).resolve(".agent/task-prompt.md");
        assertTrue(Files.exists(file));
        assertEquals("短提示词", Files.readString(file, StandardCharsets.UTF_8));
    }

    @Test
    void writeTaskPromptPersistsLongPrompt() throws Exception {
        helper.prepare(TASK_ID);
        String longPrompt = "需求".repeat(AgentWorkspaceHelper.MAX_CLI_PROMPT_CHARS / 2 + 1);
        helper.writeTaskPrompt(TASK_ID, longPrompt);
        Path file = workspaceRoot.resolve(TASK_ID).resolve(".agent/task-prompt.md");
        assertTrue(Files.exists(file));
        assertEquals(longPrompt, Files.readString(file, StandardCharsets.UTF_8));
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
