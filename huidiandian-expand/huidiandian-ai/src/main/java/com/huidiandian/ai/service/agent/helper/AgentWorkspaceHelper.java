package com.huidiandian.ai.service.agent.helper;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.PosixFilePermission;
import java.util.EnumSet;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.huidiandian.common.exception.ServiceException;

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
        validateTaskId(taskId);
        Path source = Path.of(sourcePath).toAbsolutePath().normalize();
        Path root = Path.of(workspaceRoot).toAbsolutePath().normalize();
        Path target = taskPath(taskId);
        try {
            cleanup(taskId);
            Files.createDirectories(target);
            Files.walkFileTree(source, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                    // 工作区根目录若位于源码树内（本地调试常见），不跳过会把正在写入的副本再复制进自身，无限递归
                    if (dir.equals(root)) {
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
                    Files.copy(file, targetFile, StandardCopyOption.REPLACE_EXISTING);
                    grantContainerWrite(targetFile);
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException e) {
            try {
                cleanup(taskId);
            } catch (Exception ignored) {
                // 保留原始复制失败原因
            }
            throw new ServiceException("创建任务独立工作区失败: " + e.getMessage());
        }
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

    private void validateTaskId(String taskId) {
        if (taskId == null || !taskId.matches(
                "[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}")) {
            throw new ServiceException("taskId 参数非法");
        }
    }
}
