package com.huidiandian.common.core.domain.dto;

import java.io.Serializable;

public class FileProcessDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * 数据源上下文
     */
    private String dataSource;

    /**
     * 文件绝对路径 (在服务器上的完整路径)
     */
    private String absolutePath;

    /**
     * 相对URL地址
     */
    private String url;

    /**
     * 文件名
     */
    private String fileName;

    /**
     * 新文件名（带 UUID 或规则后缀的）
     */
    private String newFileName;

    /**
     * 原始文件名
     */
    private String originalFilename;

    public String getDataSource() {
        return dataSource;
    }

    public void setDataSource(String dataSource) {
        this.dataSource = dataSource;
    }

    public String getAbsolutePath() {
        return absolutePath;
    }

    public void setAbsolutePath(String absolutePath) {
        this.absolutePath = absolutePath;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getNewFileName() {
        return newFileName;
    }

    public void setNewFileName(String newFileName) {
        this.newFileName = newFileName;
    }

    public String getOriginalFilename() {
        return originalFilename;
    }

    public void setOriginalFilename(String originalFilename) {
        this.originalFilename = originalFilename;
    }
}
