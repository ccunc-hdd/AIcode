package com.huidiandian.lowcode.service;

import org.springframework.web.multipart.MultipartFile;
import com.huidiandian.lowcode.domain.SysLcComponent;

/**
 * 自定义组件上传导入解析与子应用库激活 DDL 服务接口
 * 
 * @author Antigravity
 */
public interface ISysLcComponentImportService {

    /**
     * 导入并解析自定义组件的 .zip 压缩包
     * 
     * @param file 压缩包文件
     * @param ownerAppId 所属的子应用/开发沙箱ID
     * @return 导入成功后的组件信息
     */
    SysLcComponent importComponentZip(MultipartFile file, String ownerAppId);

    /**
     * 在指定的子应用中激活启用该组件，并在子库中自动执行专属 DDL
     * 
     * @param componentCode 组件编码
     * @param subAppId 子应用ID
     */
    void enableComponent(String componentCode, String subAppId);

    /**
     * 在指定的子应用中禁用该组件
     * 
     * @param componentCode 组件编码
     * @param subAppId 子应用ID
     */
    void disableComponent(String componentCode, String subAppId);
}
