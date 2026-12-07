package com.huidiandian.ai.service.agent.helper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.PosixFilePermission;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;

/**
 * 一次性任务工作区管理器。
 * <p>
 * 源码目录只作为只读模板，每轮任务先复制到 {@code ${agent.claude.workspace-root}/{taskId}}，
 * 容器仅挂载该副本；任务结束后副本统一删除，避免并发任务互相改写同一份源码。
 *
 * @author huidiandian
 */
@Component
public class AgentWorkspaceHelper {

    /** 排除与 Agent 编码生成无关的重型构建/缓存目录，大幅降低工作区复制耗时与磁盘 I/O */
    private static final Set<String> EXCLUDED_DIRS = Set.of(
            ".git",
            ".agent-snapshot",
            "node_modules",
            "target",
            "dist",
            ".idea",
            ".vscode",
            ".settings",
            ".scratch",
            "logs");

    /**
     * docker/Windows 命令行长度有限，超长提示词改走工作区文件。
     */
    public static final int MAX_CLI_PROMPT_CHARS = 8000;

    public static final String TASK_PROMPT_RELATIVE = ".agent/task-prompt.md";

    public static final String METADATA_INJECTED_RELATIVE = ".agent/metadata-injected.md";

    /**
     * 在线页面类任务共用的精简路径。
     * <p>
     * 不含 {@code .claude/CLAUDE.md} 与 {@code .claude/rules}：两者是 yubao / superpowers
     * 工具链协议（worktree、task claim、skill 触发 JSON、6 步 TDD 工作流），而任务容器内
     * 既无 yubao 二进制也无对应 hook——复制进去只会让 Agent 去调不存在的命令，
     * 且 {@code .claude/CLAUDE.md} 属自动加载位置，会白占每轮上下文。
     */
    private static final List<String> SLIM_COMMON = List.of(
            "CLAUDE.md",
            "AGENTS.md",
            "huidiandian-ui/src/utils/sfc-generator/mapping/pc-element.js");

    private static final List<String> SLIM_WRITE_EXTRA = List.of(
            ".agent/skills/vue-one-click-write-online",
            "huidiandian-ui/src/api");

    private static final List<String> SLIM_OPTIMIZE_EXTRA = List.of(
            ".agent/skills/vue-page-optimize-online",
            ".agent/skills/vue-one-click-write-online/SKILL-reference.md",
            ".agent/skills/vue-one-click-write-online/reference");

    private static final List<String> SLIM_STATIC_TO_DYNAMIC_EXTRA = List.of(
            ".agent/skills/lowcode-static-to-dynamic",
            ".agent/skills/vue-one-click-write-online/SKILL-reference.md",
            ".agent/skills/vue-one-click-write-online/reference",
            "huidiandian-ui/src/api");

    private static final List<String> SLIM_DATA_SERVICE_SQL_EXTRA = List.of(
            ".agent/skills/data-service-sql-write");

    @Value("${agent.claude.host-source-path:/data/projects/base-ry}")
    private String sourcePath;

    @Value("${agent.claude.workspace-root:/data/ai-agent/workspaces}")
    private String workspaceRoot;

    /**
     * 为指定任务创建独立工作区副本
     *
     * @param taskId 任务 ID
     */
    public void prepare(String taskId) {
        prepare(taskId, null, null, null);
    }

    /**
     * @param skillCode    在线一键编写走精简复制，其它 skill 仍整仓复制（排除重型目录）
     * @param pageCategory 动态页目录名
     * @param pageCode     页面编码，用于复制已有 Vue（若存在）并预创建落盘目录
     */
    public void prepare(String taskId, String skillCode, String pageCategory, String pageCode) {
        prepare(taskId, skillCode, pageCategory, pageCode, null);
    }

    /**
     * @param vueSource 库中当前页面源码；非空时写入工作区 .vue（覆盖仓库里可能不存在的落盘文件）
     */
    public void prepare(String taskId, String skillCode, String pageCategory, String pageCode, String vueSource) {
        validateTaskId(taskId);
        if (AgentPromptMetadataHelper.SKILL_STATIC_TO_DYNAMIC.equals(skillCode)) {
            AgentPromptMetadataHelper.validateVueSourceForStaticToDynamic(skillCode, vueSource);
        }
        Path source = Path.of(sourcePath).toAbsolutePath().normalize();
        Path root = Path.of(workspaceRoot).toAbsolutePath().normalize();
        Path target = taskPath(taskId);
        try {
            cleanup(taskId);
            Files.createDirectories(target);
            grantContainerWrite(target);
            if (AgentPromptMetadataHelper.isOnlinePageSkill(skillCode)) {
                copySlim(source, root, target, skillCode, pageCategory, pageCode);
                writeSeededVue(target, pageCategory, pageCode, vueSource);
                if (AgentPromptMetadataHelper.SKILL_STATIC_TO_DYNAMIC.equals(skillCode)) {
                    assertSeededVueExists(target, pageCategory, pageCode);
                }
            } else if (AgentPromptMetadataHelper.isDataServiceSqlWriteSkill(skillCode)) {
                copyDataServiceSqlSlim(source, root, target, pageCode);
            } else {
                copyFull(source, root, target);
            }
        } catch (IOException e) {
            try {
                cleanup(taskId);
            } catch (Exception ignored) {
                // 保留原始复制失败原因
            }
            throw new ServiceException("创建任务独立工作区失败: " + e.getMessage());
        }
    }

    private void copyDataServiceSqlSlim(Path source, Path workspaceRootDir, Path target, String serviceCode)
            throws IOException {
        List<String> paths = new ArrayList<>(SLIM_COMMON);
        paths.addAll(SLIM_DATA_SERVICE_SQL_EXTRA);
        for (String relative : paths) {
            copyRelative(source, workspaceRootDir, target, Path.of(relative));
        }
        Path dataSql = target.resolve("dataServiceSql");
        Files.createDirectories(dataSql);
        grantContainerWrite(dataSql);
    }

    private void copySlim(Path source, Path workspaceRootDir, Path target, String skillCode,
                          String pageCategory, String pageCode) throws IOException {
        for (String relative : slimPaths(skillCode)) {
            copyRelative(source, workspaceRootDir, target, Path.of(relative));
        }
        Path dataSql = target.resolve("dataServiceSql");
        Files.createDirectories(dataSql);
        grantContainerWrite(dataSql);
        String folder = StringUtils.isEmpty(pageCategory) ? nvl(pageCode, "unknown") : pageCategory;
        Path pageDir = target.resolve("huidiandian-ui").resolve("src").resolve("views")
                .resolve("pc").resolve("dynamic").resolve(folder);
        Files.createDirectories(pageDir);
        grantContainerWrite(pageDir);
        if (StringUtils.isNotEmpty(pageCode)
                && !AgentPromptMetadataHelper.SKILL_STATIC_TO_DYNAMIC.equals(skillCode)) {
            copyRelative(source, workspaceRootDir, target,
                    Path.of("huidiandian-ui", "src", "views", "pc", "dynamic", folder, pageCode + ".vue"));
        }
    }

    private void writeSeededVue(Path target, String pageCategory, String pageCode, String vueSource)
            throws IOException {
        if (StringUtils.isEmpty(pageCode) || StringUtils.isEmpty(vueSource)) {
            return;
        }
        String folder = StringUtils.isEmpty(pageCategory) ? pageCode : pageCategory;
        Path vueFile = target.resolve("huidiandian-ui").resolve("src").resolve("views")
                .resolve("pc").resolve("dynamic").resolve(folder).resolve(pageCode + ".vue");
        Files.createDirectories(vueFile.getParent());
        Files.writeString(vueFile, vueSource, StandardCharsets.UTF_8);
        grantContainerWrite(vueFile);
    }

    /** 静态转动态：源码仅来自库 vue_source 种子，工作区须已生成对应 .vue */
    private void assertSeededVueExists(Path target, String pageCategory, String pageCode) {
        String folder = StringUtils.isEmpty(pageCategory) ? pageCode : pageCategory;
        Path vueFile = target.resolve("huidiandian-ui").resolve("src").resolve("views")
                .resolve("pc").resolve("dynamic").resolve(folder).resolve(pageCode + ".vue");
        if (!Files.exists(vueFile)) {
            throw new ServiceException(
                    "静态转动态未能将 vue_source 写入工作区，请确认库中页面源码完整后重试");
        }
    }

    /**
     * 完整提示词一律写入工作区文件；CLI -p 只传短指令，避免 Windows 命令行把后续参数吞进 -p。
     */
    public void writeTaskPrompt(String taskId, String prompt) {
        writeTaskPromptFiles(taskId, prompt, null);
    }

    /**
     * 门禁/需求与【元数据已注入】分文件写入，避免单文件过长被 Agent 误读为截断。
     */
    public void writeTaskPromptFiles(String taskId, String basePrompt, String metadataBlock) {
        if (StringUtils.isEmpty(basePrompt) && StringUtils.isEmpty(metadataBlock)) {
            return;
        }
        validateTaskId(taskId);
        Path agentDir = taskPath(taskId).resolve(".agent");
        try {
            Files.createDirectories(agentDir);
            grantContainerWrite(agentDir);
            if (StringUtils.isNotEmpty(metadataBlock)) {
                Path metadataFile = agentDir.resolve("metadata-injected.md");
                Files.writeString(metadataFile, metadataBlock, StandardCharsets.UTF_8);
                grantContainerWrite(metadataFile);
            }
            String taskPrompt = StringUtils.isEmpty(basePrompt) ? "" : basePrompt;
            if (StringUtils.isNotEmpty(metadataBlock)) {
                taskPrompt = appendMetadataFileHint(taskPrompt);
            }
            Path file = agentDir.resolve("task-prompt.md");
            Files.writeString(file, taskPrompt, StandardCharsets.UTF_8);
            grantContainerWrite(file);
        } catch (IOException e) {
            throw new ServiceException("写入任务提示词文件失败: " + e.getMessage());
        }
    }

    static String appendMetadataFileHint(String basePrompt) {
        String marker = METADATA_INJECTED_RELATIVE;
        if (basePrompt != null && basePrompt.contains(marker)) {
            return basePrompt;
        }
        String hint = "\n\n【元数据文件】完整【元数据已注入】清单见 `" + marker
                + "`，必须与本文一并 Read；禁止因 task-prompt 未含白名单而 mysql 查库。\n";
        return StringUtils.isEmpty(basePrompt) ? hint.trim() : basePrompt + hint;
    }

    private static List<String> slimPaths(String skillCode) {
        if (AgentPromptMetadataHelper.SKILL_PAGE_OPTIMIZE.equals(skillCode)) {
            List<String> paths = new ArrayList<>(SLIM_COMMON);
            paths.addAll(SLIM_OPTIMIZE_EXTRA);
            return paths;
        }
        if (AgentPromptMetadataHelper.SKILL_STATIC_TO_DYNAMIC.equals(skillCode)) {
            List<String> paths = new ArrayList<>(SLIM_COMMON);
            paths.addAll(SLIM_STATIC_TO_DYNAMIC_EXTRA);
            return paths;
        }
        if (AgentPromptMetadataHelper.SKILL_DATA_SERVICE_SQL_WRITE.equals(skillCode)) {
            List<String> paths = new ArrayList<>(SLIM_COMMON);
            paths.addAll(SLIM_DATA_SERVICE_SQL_EXTRA);
            return paths;
        }
        List<String> paths = new ArrayList<>(SLIM_COMMON);
        paths.addAll(SLIM_WRITE_EXTRA);
        return paths;
    }

    private void copyRelative(Path source, Path workspaceRootDir, Path target, Path relative)
            throws IOException {
        Path from = source.resolve(relative).normalize();
        if (!from.startsWith(source) || !Files.exists(from)) {
            return;
        }
        Path to = target.resolve(relative).normalize();
        if (!to.startsWith(target)) {
            throw new ServiceException("任务工作区路径越界");
        }
        if (Files.isDirectory(from)) {
            Files.walkFileTree(from, new CopyVisitor(source, workspaceRootDir, target));
        } else {
            Files.createDirectories(to.getParent());
            Files.copy(from, to, StandardCopyOption.REPLACE_EXISTING);
            grantContainerWrite(to);
        }
    }

    private void copyFull(Path source, Path workspaceRootDir, Path target) throws IOException {
        Files.walkFileTree(source, new CopyVisitor(source, workspaceRootDir, target));
    }

    /**
     * 删除指定任务的工作区副本
     *
     * @param taskId 任务 ID
     */
    public void cleanup(String taskId) {
        validateTaskId(taskId);
        Path target = taskPath(taskId);
        if (!Files.exists(target)) {
            return;
        }
        try {
            Files.walkFileTree(target, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    Files.deleteIfExists(file);
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                    Files.deleteIfExists(dir);
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException e) {
            throw new ServiceException("清理任务工作区失败: " + e.getMessage());
        }
    }

    /**
     * 解析任务工作区绝对路径（供落库/读产物使用）。
     */
    public Path resolveTaskWorkspace(String taskId) {
        validateTaskId(taskId);
        return taskPath(taskId);
    }

    /**
     * 解析任务工作区绝对路径，并校验其未越出工作区根目录（防路径逃逸）
     */
    private Path taskPath(String taskId) {
        Path root = Path.of(workspaceRoot).toAbsolutePath().normalize();
        Path target = root.resolve(taskId).normalize();
        if (!target.startsWith(root)) {
            throw new ServiceException("任务工作区路径越界");
        }
        return target;
    }

    /**
     * 镜像默认以 node(1000) 运行，而 Java 服务 UID 未必相同。
     * 工作区是任务私有且结束即删，因此仅对该副本开放容器写权限，源码模板权限不变。
     */
    private void grantContainerWrite(Path path) throws IOException {
        try {
            Set<PosixFilePermission> permissions = EnumSet.copyOf(Files.getPosixFilePermissions(path));
            permissions.add(PosixFilePermission.OTHERS_WRITE);
            if (Files.isDirectory(path)) {
                permissions.add(PosixFilePermission.OTHERS_EXECUTE);
            }
            Files.setPosixFilePermissions(path, permissions);
        } catch (UnsupportedOperationException ignored) {
            // Linux 部署环境支持 POSIX 权限；非 POSIX 文件系统仅用于本地调试
        }
    }

    private static String nvl(String value, String fallback) {
        return StringUtils.isEmpty(value) ? fallback : value;
    }

    private final class CopyVisitor extends SimpleFileVisitor<Path> {

        private final Path source;

        private final Path workspaceRootDir;

        private final Path target;

        private CopyVisitor(Path source, Path workspaceRootDir, Path target) {
            this.source = source;
            this.workspaceRootDir = workspaceRootDir;
            this.target = target;
        }

        @Override
        public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
            if (dir.equals(workspaceRootDir)) {
                return FileVisitResult.SKIP_SUBTREE;
            }
            Path relative = source.relativize(dir);
            if (!relative.toString().isEmpty()
                    && EXCLUDED_DIRS.contains(relative.getFileName().toString())) {
                return FileVisitResult.SKIP_SUBTREE;
            }
            Path targetDir = target.resolve(relative);
            Files.createDirectories(targetDir);
            grantContainerWrite(targetDir);
            return FileVisitResult.CONTINUE;
        }

        @Override
        public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
            Path targetFile = target.resolve(source.relativize(file));
            Files.createDirectories(targetFile.getParent());
            Files.copy(file, targetFile, StandardCopyOption.REPLACE_EXISTING);
            grantContainerWrite(targetFile);
            return FileVisitResult.CONTINUE;
        }
    }

    private void validateTaskId(String taskId) {
        if (taskId == null || !taskId.matches(
                "[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}")) {
            throw new ServiceException("taskId 参数非法");
        }
    }
}
