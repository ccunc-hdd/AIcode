package com.huidiandian.lowcode.service.impl;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.constant.CacheConstants;
import com.huidiandian.common.constant.Constants;
import com.huidiandian.common.constant.UserConstants;
import com.huidiandian.common.core.domain.entity.SysUser;
import com.huidiandian.common.core.redis.RedisCache;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.exception.user.CaptchaException;
import com.huidiandian.common.exception.user.CaptchaExpireException;
import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.utils.MessageUtils;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.framework.manager.AsyncManager;
import com.huidiandian.framework.manager.factory.AsyncFactory;
import com.huidiandian.framework.web.service.TianaiCaptchaService;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysVisitorRegisterConfig;
import com.huidiandian.lowcode.helper.VisitorRegisterMappingSupport;
import com.huidiandian.lowcode.helper.VisitorRegisterMappingSupport.SplitResult;
import com.huidiandian.lowcode.mapper.SysVisitorRegisterConfigMapper;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.huidiandian.lowcode.service.ISysVisitorRegisterConfigService;
import com.huidiandian.lowcode.service.impl.helper.VisitorRegisterPageGenerator;
import com.huidiandian.system.service.ISmsSendService;
import com.huidiandian.system.service.ISysUserService;

/**
 * 游客端自定义注册配置 Service
 */
@Service
public class SysVisitorRegisterConfigServiceImpl implements ISysVisitorRegisterConfigService {

    @Autowired
    private SysVisitorRegisterConfigMapper configMapper;

    @Autowired
    private ISysLcModelService modelService;

    @Autowired
    private ISysUserService userService;

    @Autowired
    private NamedParameterJdbcTemplate namedParameterJdbcTemplate;

    @Autowired
    private RedisCache redisCache;

    @Autowired(required = false)
    private ISmsSendService smsSendService;

    @Autowired(required = false)
    private TianaiCaptchaService tianaiCaptchaService;

    @Autowired
    private VisitorRegisterPageGenerator pageGenerator;

    /** 注册短信验证码有效期（分钟） */
    private static final int SMS_CODE_EXPIRE_MINUTES = 5;

    @Override
    public List<SysVisitorRegisterConfig> selectList(SysVisitorRegisterConfig query) {
        return configMapper.selectList(query);
    }

    @Override
    public SysVisitorRegisterConfig selectById(Long id) {
        return configMapper.selectById(id);
    }

    @Override
    public SysVisitorRegisterConfig selectByPageCode(String pageCode) {
        return configMapper.selectByPageCode(pageCode);
    }

    @Override
    public SysVisitorRegisterConfig getPublicConfig(String pageCode) {
        SysVisitorRegisterConfig config = requirePublicConfig(pageCode);
        // 脱敏：不回传内部备注以外的敏感管理字段已足够；角色/部门仍需给前端展示协议等
        return config;
    }

    @Override
    public List<Map<String, Object>> listPublicEntries() {
        List<SysVisitorRegisterConfig> list = configMapper.selectOpenPublicEntries();
        List<Map<String, Object>> result = new java.util.ArrayList<>(list.size());
        for (SysVisitorRegisterConfig config : list) {
            Map<String, Object> item = new LinkedHashMap<>(4);
            item.put("configName", config.getConfigName());
            item.put("pageCode", config.getPageCode());
            result.add(item);
        }
        return result;
    }

    @Override
    public boolean checkPageCodeUnique(String pageCode, Long excludeId) {
        return configMapper.countByPageCode(pageCode, excludeId) == 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int insert(SysVisitorRegisterConfig config) {
        prepareAndValidate(config, null);
        config.setId(IdUtils.getSnowflakeId());
        if (StringUtils.isEmpty(config.getStatus())) {
            config.setStatus("0");
        }
        config.setCreateTime(DateUtils.getNowDate());
        return configMapper.insert(config);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int update(SysVisitorRegisterConfig config) {
        if (config.getId() == null) {
            throw new ServiceException("配置ID不能为空");
        }
        prepareAndValidate(config, config.getId());
        config.setUpdateTime(DateUtils.getNowDate());
        return configMapper.update(config);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteByIds(Long[] ids) {
        return configMapper.deleteByIds(ids);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void registerByPageCode(String pageCode, Map<String, Object> form, String code, String uuid,
            String smsCode) {
        SysVisitorRegisterConfig config = requirePublicConfig(pageCode);
        // 自定义注册页固定校验图形验证码
        validateCaptcha(code, uuid);

        JSONObject mappingRoot = VisitorRegisterMappingSupport.parseMappingRoot(config.getFieldMapping());
        SplitResult split = VisitorRegisterMappingSupport.splitFormValues(mappingRoot, form);
        Map<String, Object> userValues = split.getUserValues();
        Map<String, Object> bizValues = split.getBizValues();

        if ("1".equals(config.getSmsEnabled())) {
            String phone = VisitorRegisterMappingSupport.resolvePhonenumber(mappingRoot, form);
            validateSmsCode(pageCode, phone, smsCode);
            if (StringUtils.isEmpty(asString(userValues.get("phonenumber")))) {
                userValues.put("phonenumber", phone);
            }
        }

        String username = asString(userValues.get("userName"));
        String password = asString(userValues.get("password"));
        if (StringUtils.isEmpty(username)) {
            throw new ServiceException("用户账号不能为空，请在字段映射中配置 userName");
        }
        if (StringUtils.isEmpty(password)) {
            throw new ServiceException("密码不能为空，请在字段映射中配置 password");
        }
        if (username.length() < UserConstants.USERNAME_MIN_LENGTH
                || username.length() > UserConstants.USERNAME_MAX_LENGTH) {
            throw new ServiceException("账户长度必须在2到20个字符之间");
        }
        if (password.length() < UserConstants.PASSWORD_MIN_LENGTH
                || password.length() > UserConstants.PASSWORD_MAX_LENGTH) {
            throw new ServiceException("密码长度必须在5到20个字符之间");
        }

        SysUser check = new SysUser();
        check.setUserName(username);
        if (!userService.checkUserNameUnique(check)) {
            throw new ServiceException("注册账号已存在");
        }

        SysUser user = new SysUser();
        user.setUserName(username);
        user.setPassword(SecurityUtils.encryptPassword(password));
        user.setDeptId(config.getDeptId());
        user.setNickName(firstNonEmpty(asString(userValues.get("nickName")), username));
        user.setEmail(asString(userValues.get("email")));
        user.setPhonenumber(asString(userValues.get("phonenumber")));
        user.setSex(asString(userValues.get("sex")));
        user.setAvatar(asString(userValues.get("avatar")));
        user.setPwdUpdateDate(DateUtils.getNowDate());
        // 需要审核：写入待审核状态（2），通过后管理员启用为正常（0）
        user.setStatus("1".equals(config.getNeedAudit()) ? UserConstants.USER_PENDING : UserConstants.NORMAL);

        Long[] roleIds = parseRoleIds(config.getRoleIds());
        user.setRoleIds(roleIds);
        int rows = userService.insertUser(user);
        if (rows <= 0 || user.getId() == null) {
            throw new ServiceException("注册失败，请联系系统管理人员");
        }

        // 仅当配置了资源模块（物理表）时才写业务表；否则只落 sys_user
        boolean writeBiz = config.getModelId() != null && StringUtils.isNotEmpty(config.getTableName());
        if (writeBiz && !bizValues.isEmpty()) {
            insertBizRow(config, mappingRoot, bizValues, user.getId());
        }

        AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.REGISTER,
                MessageUtils.message("user.register.success")));
    }

    @Override
    public void sendRegisterSmsCode(String pageCode, String phone, String captchaToken) {
        SysVisitorRegisterConfig config = requirePublicConfig(pageCode);
        if (!"1".equals(config.getSmsEnabled())) {
            throw new ServiceException("当前注册页未启用手机验证码");
        }
        if (tianaiCaptchaService == null) {
            throw new ServiceException("滑块验证码服务未就绪");
        }
        tianaiCaptchaService.consumeSecondaryToken(captchaToken);
        if (smsSendService == null) {
            throw new ServiceException("短信发送服务未就绪");
        }
        String normalized = phone != null ? phone.trim() : "";
        if (StringUtils.isEmpty(normalized) || !normalized.matches("^1\\d{10}$")) {
            throw new ServiceException("手机号格式不正确");
        }
        String smsCode = String.format("%06d", ThreadLocalRandom.current().nextInt(0, 1000000));
        Map<String, String> params = new HashMap<>(2);
        params.put("param1", smsCode);
        smsSendService.sendByDefaultTemplate(normalized, params);
        String cacheKey = buildSmsCodeKey(pageCode, normalized);
        redisCache.setCacheObject(cacheKey, smsCode, SMS_CODE_EXPIRE_MINUTES, TimeUnit.MINUTES);
    }

    @Override
    public Object buildConfigJson(Long id) {
        if (id == null) {
            throw new ServiceException("配置ID不能为空");
        }
        SysVisitorRegisterConfig config = configMapper.selectById(id);
        if (config == null) {
            throw new ServiceException("配置不存在");
        }
        return pageGenerator.buildConfigJson(config);
    }

    @Override
    public Long generate(Long id, String vueSource) throws Exception {
        if (id == null) {
            throw new ServiceException("配置ID不能为空");
        }
        SysVisitorRegisterConfig config = configMapper.selectById(id);
        if (config == null) {
            throw new ServiceException("配置不存在");
        }
        return pageGenerator.generate(config, vueSource);
    }

    private void validateSmsCode(String pageCode, String phone, String smsCode) {
        if (StringUtils.isEmpty(phone) || !phone.matches("^1\\d{10}$")) {
            throw new ServiceException("请填写正确的手机号");
        }
        if (StringUtils.isEmpty(smsCode)) {
            throw new ServiceException("请输入手机验证码");
        }
        String cacheKey = buildSmsCodeKey(pageCode, phone);
        String cached = redisCache.getCacheObject(cacheKey);
        redisCache.deleteObject(cacheKey);
        if (cached == null) {
            throw new ServiceException("手机验证码已失效，请重新获取");
        }
        if (!cached.equals(smsCode.trim())) {
            throw new ServiceException("手机验证码错误");
        }
    }

    private static String buildSmsCodeKey(String pageCode, String phone) {
        return CacheConstants.SMS_CODE_KEY + "register:" + pageCode + ":" + phone;
    }

    private void insertBizRow(SysVisitorRegisterConfig config, JSONObject mappingRoot,
            Map<String, Object> bizValues, Long userId) {
        String table = config.getTableName();
        String linkCol = mappingRoot.getString("userLinkColumn");
        if (StringUtils.isEmpty(linkCol)) {
            linkCol = "user_id";
        }
        Long rowId = IdUtils.getSnowflakeId();
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("id", rowId);
        params.put(linkCol, userId);
        params.putAll(bizValues);

        StringJoiner cols = new StringJoiner(", ");
        StringJoiner placeholders = new StringJoiner(", ");
        cols.add("id");
        placeholders.add(":id");
        cols.add(linkCol);
        placeholders.add(":" + linkCol);
        for (String col : bizValues.keySet()) {
            if ("id".equalsIgnoreCase(col) || linkCol.equalsIgnoreCase(col)) {
                continue;
            }
            cols.add(col);
            placeholders.add(":" + col);
        }
        String sql = "INSERT INTO " + table + " (" + cols + ") VALUES (" + placeholders + ")";
        namedParameterJdbcTemplate.update(sql, params);
    }

    private SysVisitorRegisterConfig requirePublicConfig(String pageCode) {
        VisitorRegisterMappingSupport.validatePageCode(pageCode);
        SysVisitorRegisterConfig config = configMapper.selectByPageCode(pageCode);
        if (config == null || !"0".equals(config.getStatus())) {
            throw new ServiceException("注册页面不存在或已停用");
        }
        return config;
    }

    private void prepareAndValidate(SysVisitorRegisterConfig config, Long excludeId) {
        if (StringUtils.isEmpty(config.getConfigName())) {
            throw new ServiceException("名称不能为空");
        }
        VisitorRegisterMappingSupport.validatePageCode(config.getPageCode());
        if (!checkPageCodeUnique(config.getPageCode(), excludeId)) {
            throw new ServiceException("页面英文名已存在");
        }
        if (config.getDeptId() == null) {
            throw new ServiceException("部门不能为空");
        }
        Long[] roleIds = parseRoleIds(config.getRoleIds());
        if (roleIds.length == 0) {
            throw new ServiceException("至少选择一个角色");
        }
        for (Long roleId : roleIds) {
            if (roleId != null && roleId.longValue() == 1L) {
                throw new ServiceException("不允许将超级管理员设为注册默认角色");
            }
        }
        // 规范化 role_ids
        config.setRoleIds(JSON.toJSONString(roleIds));

        if (StringUtils.isEmpty(config.getNeedAudit())) {
            config.setNeedAudit("0");
        }
        if (StringUtils.isEmpty(config.getSmsEnabled())) {
            config.setSmsEnabled("0");
        }
        if (StringUtils.isEmpty(config.getCaptchaEnabled())) {
            config.setCaptchaEnabled("0");
        }
        if (StringUtils.isEmpty(config.getStatus())) {
            config.setStatus("0");
        }

        boolean hasBiz = false;
        if (config.getModelId() != null) {
            SysLcModelTable model = modelService.getModelTableById(config.getModelId());
            if (model == null) {
                throw new ServiceException("资源模块不存在");
            }
            if (StringUtils.isEmpty(model.getTableName())) {
                throw new ServiceException("资源模块未配置物理表名");
            }
            config.setTableName(model.getTableName());
            hasBiz = true;
        } else {
            config.setTableName(null);
        }

        if (StringUtils.isEmpty(config.getFieldMapping())) {
            config.setFieldMapping("{\"userLinkColumn\":\"user_id\",\"formFields\":[],\"mappings\":[]}");
        }
        // 未关联资源模块：清理业务列映射，注册时仅写入用户表
        if (!hasBiz) {
            config.setFieldMapping(VisitorRegisterMappingSupport.normalizeUserOnlyMapping(config.getFieldMapping()));
        }
        VisitorRegisterMappingSupport.validateFieldMapping(config.getFieldMapping(), hasBiz);
        VisitorRegisterMappingSupport.validateSmsRequiresPhone(config.getFieldMapping(),
                "1".equals(config.getSmsEnabled()));
        // 规范化 JSON
        config.setFieldMapping(VisitorRegisterMappingSupport.parseMappingRoot(config.getFieldMapping()).toJSONString());
    }

    private Long[] parseRoleIds(String roleIdsJson) {
        if (StringUtils.isEmpty(roleIdsJson)) {
            return new Long[0];
        }
        try {
            JSONArray arr = JSON.parseArray(roleIdsJson);
            if (arr == null || arr.isEmpty()) {
                return new Long[0];
            }
            Long[] ids = new Long[arr.size()];
            for (int i = 0; i < arr.size(); i++) {
                ids[i] = arr.getLong(i);
            }
            return ids;
        } catch (Exception e) {
            throw new ServiceException("角色配置格式错误");
        }
    }

    private void validateCaptcha(String code, String uuid) {
        if (StringUtils.isEmpty(code) || StringUtils.isEmpty(uuid)) {
            throw new CaptchaException();
        }
        String verifyKey = CacheConstants.CAPTCHA_CODE_KEY + StringUtils.nvl(uuid, "");
        String captcha = redisCache.getCacheObject(verifyKey);
        redisCache.deleteObject(verifyKey);
        if (captcha == null) {
            throw new CaptchaExpireException();
        }
        if (!code.equalsIgnoreCase(captcha)) {
            throw new CaptchaException();
        }
    }

    private static String asString(Object value) {
        if (value == null) {
            return null;
        }
        String s = String.valueOf(value).trim();
        return s.isEmpty() ? null : s;
    }

    private static String firstNonEmpty(String a, String b) {
        return StringUtils.isNotEmpty(a) ? a : b;
    }
}
