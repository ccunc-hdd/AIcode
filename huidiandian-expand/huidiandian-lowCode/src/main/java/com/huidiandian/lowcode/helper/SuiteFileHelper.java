package com.huidiandian.lowcode.helper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * 低代码套件物理文件与 ZIP 操作辅助工具类
 * 遵循《阿里巴巴 Java 开发手册》规范
 *
 * @author antigravity
 */
public class SuiteFileHelper {

    private static final Logger log = LoggerFactory.getLogger(SuiteFileHelper.class);

    private static final String DEFAULT_FRONTEND_PATH = "c:/projects/base-ry/huidiandian-ui/src/views/pc";

    /**
     * 递归压缩目录到 Zip 输出流中
     *
     * @param rootFolder    根目录
     * @param currentFolder 当前处理的子目录
     * @param zos           ZIP输出流
     * @throws IOException IO异常
     */
    public static void zipDirectory(File rootFolder, File currentFolder, ZipOutputStream zos) throws IOException {
        File[] files = currentFolder.listFiles();
        if (files == null) {
            return;
        }
        byte[] buffer = new byte[4096];
        for (File file : files) {
            if (file.isDirectory()) {
                zipDirectory(rootFolder, file, zos);
            } else {
                String relPath = rootFolder.toPath().relativize(file.toPath()).toString().replace("\\", "/");
                ZipEntry ze = new ZipEntry(relPath);
                zos.putNextEntry(ze);
                try (FileInputStream fis = new FileInputStream(file)) {
                    int len;
                    while ((len = fis.read(buffer)) > 0) {
                        zos.write(buffer, 0, len);
                    }
                }
                zos.closeEntry();
            }
        }
    }

    /**
     * 解压 ZIP 流到目标文件夹中
     *
     * @param zis        ZIP输入流
     * @param destFolder 目标输出目录
     * @throws IOException IO异常
     */
    public static void unzip(ZipInputStream zis, File destFolder) throws IOException {
        ZipEntry entry;
        byte[] buffer = new byte[4096];
        while ((entry = zis.getNextEntry()) != null) {
            File newFile = new File(destFolder, entry.getName());
            if (entry.isDirectory()) {
                newFile.mkdirs();
            } else {
                new File(newFile.getParent()).mkdirs();
                try (FileOutputStream fos = new FileOutputStream(newFile)) {
                    int len;
                    while ((len = zis.read(buffer)) > 0) {
                        fos.write(buffer, 0, len);
                    }
                }
            }
            zis.closeEntry();
        }
    }

    /**
     * 递归删除目录及其内容
     *
     * @param folder 要删除的目录
     */
    public static void deleteDirectory(File folder) {
        if (folder == null || !folder.exists()) {
            return;
        }
        File[] files = folder.listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.isDirectory()) {
                    deleteDirectory(f);
                } else {
                    f.delete();
                }
            }
        }
        folder.delete();
    }

    /**
     * 从系统配置参数中查询前端根物理路径，提供默认兜底
     *
     * @param jdbcTemplate 租户数据库连接模板
     * @return 前端根物理路径
     */
    public static String getFrontendRootPath(JdbcTemplate jdbcTemplate) {
        try {
            String path = jdbcTemplate.queryForObject(
                    "SELECT config_value FROM sys_config WHERE config_key = 'suite.frontend.root.path'",
                    String.class);
            if (path != null && !path.trim().isEmpty()) {
                return path.trim();
            }
        } catch (Exception e) {
            log.warn("无法从配置表读取 suite.frontend.root.path: {}, 使用系统默认兜底路径", e.getMessage());
        }
        return DEFAULT_FRONTEND_PATH;
    }
}
