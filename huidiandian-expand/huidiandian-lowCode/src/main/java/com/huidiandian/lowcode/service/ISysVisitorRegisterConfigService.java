package com.huidiandian.lowcode.service;

import java.util.List;
import java.util.Map;

import com.huidiandian.lowcode.domain.SysVisitorRegisterConfig;

/**
 * 游客端自定义注册配置
 */
public interface ISysVisitorRegisterConfigService {

    List<SysVisitorRegisterConfig> selectList(SysVisitorRegisterConfig query);

    SysVisitorRegisterConfig selectById(Long id);

    SysVisitorRegisterConfig selectByPageCode(String pageCode);

    /** 匿名端：仅返回对外开放且启用的配置（脱敏） */
    SysVisitorRegisterConfig getPublicConfig(String pageCode);

    /** 匿名端：已开放且已生成的注册入口列表（仅名称与 pageCode） */
    List<Map<String, Object>> listPublicEntries();

    int insert(SysVisitorRegisterConfig config);

    int update(SysVisitorRegisterConfig config);

    int deleteByIds(Long[] ids);

    boolean checkPageCodeUnique(String pageCode, Long excludeId);

    /** 按 pageCode 注册：写用户表 +（可选）业务表；smsCode 为手机验证码 */
    void registerByPageCode(String pageCode, Map<String, Object> form, String code, String uuid, String smsCode);

    /** 匿名端：发送注册手机验证码（须先通过滑块验证） */
    void sendRegisterSmsCode(String pageCode, String phone, String captchaToken);

    /** 供前端生成器：配置 JSON（不含 Vue） */
    Object buildConfigJson(Long id);

    /** 前端提交 vueSource，后端落库发布 */
    Long generate(Long id, String vueSource) throws Exception;
}
