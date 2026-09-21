package com.huidiandian.thirdparty.sms;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.system.service.ISmsSendService;
import com.huidiandian.system.service.ISysConfigService;

/**
 * 通用短信发送（创蓝云智模板接口）
 */
@Service
public class SmsSendServiceImpl implements ISmsSendService {

    @Autowired
    private ISysConfigService configService;

    @Autowired
    private ChuanglanSmsClient chuanglanSmsClient;

    @Autowired
    private SmsSendRateLimiter smsSendRateLimiter;

    @Override
    public String sendByDefaultTemplate(String phone, Map<String, String> params) {
        ChuanglanSmsAccount account = loadAccount();
        if (StringUtils.isEmpty(account.getTemplateId())) {
            throw new ServiceException("请先在参数 sys.sms.account 中配置默认 templateId");
        }
        smsSendRateLimiter.checkAndAcquire(phone);
        return chuanglanSmsClient.sendTemplate(account, phone, account.getTemplateId(), params);
    }

    @Override
    public String sendByTemplate(String phone, String templateId, Map<String, String> params) {
        ChuanglanSmsAccount account = loadAccount();
        String tid = StringUtils.isNotEmpty(templateId) ? templateId : account.getTemplateId();
        if (StringUtils.isEmpty(tid)) {
            throw new ServiceException("短信模板 ID 不能为空");
        }
        smsSendRateLimiter.checkAndAcquire(phone);
        return chuanglanSmsClient.sendTemplate(account, phone, tid, params);
    }

    private ChuanglanSmsAccount loadAccount() {
        String json = configService.selectConfigByKey(ChuanglanSmsAccount.CONFIG_KEY);
        return ChuanglanSmsAccount.parse(json);
    }
}
