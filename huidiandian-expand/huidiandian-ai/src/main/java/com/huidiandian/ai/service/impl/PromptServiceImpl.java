package com.huidiandian.ai.service.impl;

import java.util.List;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import com.huidiandian.ai.mapper.PromptMapper;
import com.huidiandian.ai.domain.Prompt;
import com.huidiandian.ai.domain.vo.PromptReqVo;
import com.huidiandian.ai.service.IPromptService;
import com.huidiandian.ai.util.PromptVarsUtil;
import com.huidiandian.ai.dto.PromptSyncDTO;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.utils.uuid.IdUtils;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;
import com.huidiandian.system.domain.SysApp;
import com.huidiandian.system.service.ISysAppService;
import com.huidiandian.common.utils.StringUtils;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.context.event.EventListener;
import com.huidiandian.common.core.domain.event.AppInitEvent;
import java.util.Map;
import com.huidiandian.common.exception.ServiceException;


/**
 * AI提示词Service业务层处理
 * 
 * @author huidiandian
 */
@Service
public class PromptServiceImpl implements IPromptService {
    private static final Logger log = LoggerFactory.getLogger(PromptServiceImpl.class);

    @Autowired
    private PromptMapper aiPromptMapper;

    @Autowired
    private PromptVarsUtil promptVarsUtil;

    @Value("${rocketmq.enabled:false}")
    private boolean mqEnabled;

    @Value("${huidiandian.mq.promptSyncTopic:ai_prompt_sync}")
    private String promptSyncTopic;

    @Autowired(required = false)
    private RocketMQTemplate rocketMQTemplate;

    @Autowired
    private ISysAppService sysAppService;

    /**
     * 查询AI提示词
     * 
     * @param id AI提示词主键
     * @return AI提示词
     */
    @Override
    public Prompt selectPromptById(Long id) {
        return aiPromptMapper.selectPromptById(id);
    }

    /**
     * 查询AI提示词列表
     * 
     * @param aiPrompt AI提示词
     * @return AI提示词
     */
    @Override
    public List<Prompt> selectPromptList(Prompt aiPrompt) {
        return aiPromptMapper.selectPromptList(aiPrompt);
    }

    /**
     * 新增AI提示词
     * 
     * @param aiPrompt AI提示词
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int insertPrompt(Prompt aiPrompt) {
        if (aiPrompt.getId() == null) {
            aiPrompt.setId(IdUtils.getSnowflakeId());
        }
        int rows = aiPromptMapper.insertPrompt(aiPrompt);
        if (rows > 0) {
            sendSyncMessage("add", aiPrompt, null);
        }
        return rows;
    }

    /**
     * 修改AI提示词
     * 
     * @param aiPrompt AI提示词
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updatePrompt(Prompt aiPrompt) {
        int rows = aiPromptMapper.updatePrompt(aiPrompt);
        if (rows > 0) {
            sendSyncMessage("update", aiPrompt, null);
        }
        return rows;
    }

    /**
     * 批量删除AI提示词
     * 
     * @param ids 需要删除的AI提示词主键
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deletePromptByIds(Long[] ids) {
        int rows = aiPromptMapper.deletePromptByIds(ids);
        if (rows > 0) {
            sendSyncMessage("delete", null, ids);
        }
        return rows;
    }

    /**
     * 删除AI提示词信息
     * 
     * @param id AI提示词主键
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deletePromptById(Long id) {
        int rows = aiPromptMapper.deletePromptById(id);
        if (rows > 0) {
            sendSyncMessage("delete", null, new Long[] { id });
        }
        return rows;
    }

    /**
     * 发送同步消息
     */
    private void sendSyncMessage(String type, Prompt prompt, Long[] ids) {
        // 只有在主应用（master）进行的操作才需要同步到子应用
        String dataSource = DynamicDataSourceContextHolder.getDataSourceType();
        if (dataSource != null && !"master".equals(dataSource)) {
            return;
        }

        PromptSyncDTO dto = new PromptSyncDTO();
        dto.setType(type);
        dto.setPrompt(prompt);
        dto.setIds(ids);
        dto.setDataSource(dataSource == null ? "master" : dataSource);

        if (mqEnabled && rocketMQTemplate != null) {
            try {
                rocketMQTemplate.convertAndSend(promptSyncTopic, dto);
                log.info("已发送提示词同步消息: type={}, topic={}", type, promptSyncTopic);
                return;
            } catch (Exception e) {
                log.error("发送提示词同步消息失败，降级为同步执行", e);
            }
        }
        
        // MQ未启用或发送失败，降级为本地线程异步同步
        final org.springframework.security.core.Authentication authentication = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    new Thread(() -> {
                        if (authentication != null) {
                            org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(authentication);
                        }
                        try {
                            executeSyncLocally(dto);
                        } finally {
                            org.springframework.security.core.context.SecurityContextHolder.clearContext();
                        }
                    }).start();
                }
            });
        } else {
            new Thread(() -> {
                if (authentication != null) {
                    org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(authentication);
                }
                try {
                    executeSyncLocally(dto);
                } finally {
                    org.springframework.security.core.context.SecurityContextHolder.clearContext();
                }
            }).start();
        }
    }

    /**
     * 本地同步执行提示词分发（当MQ不可用时调用）
     */
    private void executeSyncLocally(PromptSyncDTO syncDTO) {
        log.info("开始本地同步提示词: type={}", syncDTO.getType());

        // 1. 获取所有子应用列表
        List<SysApp> apps = sysAppService.selectActiveAppList();
        if (apps == null || apps.isEmpty()) {
            log.info("没有活跃的子应用，跳过同步");
            return;
        }

        // 2. 遍历子应用，切换数据源并同步
        for (SysApp app : apps) {
            String appKey = app.getAppKey();
            if (StringUtils.isEmpty(appKey) || "master".equals(appKey)) {
                continue;
            }

            try {
                DynamicDataSourceContextHolder.push(appKey);
                log.debug("正在同步提示词到子应用: {}", appKey);
                
                String type = syncDTO.getType();
                // 需求：修改提示词时，配置了独立提示词的子应用不做修改；增加提示词时，子应用也要增加
                if ("update".equals(type) && "1".equals(app.getIsIndependentPrompt())) {
                    log.info("子应用 [{}] 已开启独立提示词，跳过修改同步", appKey);
                    continue;
                }

                if ("add".equals(type) || "update".equals(type)) {
                    Prompt prompt = syncDTO.getPrompt();
                    if (prompt != null) {
                        aiPromptMapper.realDeletePromptByIds(new Long[]{prompt.getId()});
                        aiPromptMapper.insertPrompt(prompt);
                    }
                } else if ("delete".equals(type)) {
                    if (syncDTO.getIds() != null && syncDTO.getIds().length > 0) {
                        aiPromptMapper.realDeletePromptByIds(syncDTO.getIds());
                    }
                }
            } catch (Exception e) {
                log.error("同步提示词到子应用 [{}] 失败: {}", appKey, e.getMessage());
            } finally {
                DynamicDataSourceContextHolder.poll();
            }
        }
    }

    @Override
    public String detail(PromptReqVo vo) {
        Prompt prompt = aiPromptMapper.selectPromptById(Long.valueOf(vo.getId()));
        if (prompt == null) {
            return "";
        }
        String result = "";
        // output_type: '1' 链接类型，返回可用于 AI 处理的请求链接
        if ("1".equals(prompt.getOutputType())) {
            HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes())
                    .getRequest();
            String currentPath = request.getScheme() + "://" + request.getServerName()
                    + (request.getServerPort() != 80 && request.getServerPort() != 443
                            ? ":" + request.getServerPort()
                            : "")
                    + request.getContextPath();
            result = "请按以下要求完成指定工作任务。具体要求详见：" + currentPath
                    + "/ai/prompt/link?id=" + vo.getId()
                    + "&nodeId=" + (vo.getNodeId() != null ? vo.getNodeId() : "")
                    + "&moduleId=" + (vo.getModuleId() != null ? vo.getModuleId() : "")
                    + "&templateId=" + (vo.getTemplateId() != null ? vo.getTemplateId() : "")
                    + "&columnId=" + (vo.getColumnId() != null ? vo.getColumnId() : "")
                    + "&dataId=" + (vo.getDataId() != null ? vo.getDataId() : "");
        }
        // output_type: '0' 文本类型，替换变量后返回内容
        if ("0".equals(prompt.getOutputType())) {
            result = prompt(vo);
        }
        return result;
    }

    @Override
    public String prompt(PromptReqVo vo) {
        if (vo.getId() == null || vo.getId().isEmpty()) {
            return "";
        }
        Prompt prompt = aiPromptMapper.selectPromptById(Long.valueOf(vo.getId()));
        if (prompt == null) {
            return "";
        }
        return promptVarsUtil.replaceAll(prompt.getContent(),
                vo.getNodeId(), vo.getModuleId(), vo.getTemplateId(),
                vo.getColumnId(), vo.getDataId(), vo.getDataServiceId(), vo.getSelectedModelIds(),
                vo.getRoleId());
    }
    @Override
    public void syncFromMaster() {
        String currentAppKey = DynamicDataSourceContextHolder.getDataSourceType();
        if (StringUtils.isEmpty(currentAppKey) || "master".equals(currentAppKey)) {
            log.info("当前环境为主库，无需同步");
            return;
        }

        // 需求：如果配置了独立提示词，不允许同步覆盖
        SysApp app = sysAppService.selectSysAppByAppKey(currentAppKey);
        if (app != null && "1".equals(app.getIsIndependentPrompt())) {
            log.info("应用 [{}] 已开启独立提示词，跳过主库全量同步", currentAppKey);
            throw new ServiceException("当前应用已开启独立提示词，禁止同步主库数据");
        }

        syncPromptToApp(currentAppKey);

    }

    @Override
    public void syncPromptToApp(String appKey) {
        if (StringUtils.isEmpty(appKey) || "master".equals(appKey)) {
            return;
        }
        log.info("开始为应用 [{}] 同步主库提示词数据...", appKey);

        // 1. 显式切换到主库获取全量提示词
        List<Prompt> masterPrompts;
        DynamicDataSourceContextHolder.push("master");
        try {
            Prompt query = new Prompt();
            query.setDelFlag("0");
            masterPrompts = aiPromptMapper.selectPromptList(query);
        } finally {
            DynamicDataSourceContextHolder.poll();
        }

        log.info("从主库查询到 {} 条提示词数据", masterPrompts == null ? 0 : masterPrompts.size());
        if (masterPrompts == null || masterPrompts.isEmpty()) {
            return;
        }

        // 2. 切换到目标应用数据源进行更新
        DynamicDataSourceContextHolder.push(appKey);
        try {
            log.info("正在将提示词写入子库 [{}]...", appKey);
            int count = 0;
            for (Prompt p : masterPrompts) {
                aiPromptMapper.realDeletePromptByIds(new Long[]{p.getId()});
                aiPromptMapper.insertPrompt(p);
                count++;
            }
            log.info("子应用 [{}] 提示词同步完成，共同步 {} 条数据", appKey, count);
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }

    /**
     * 监听应用初始化事件 (支持单机/非MQ环境下的初始化同步)
     */
    @EventListener
    public void handleAppInitializedEvent(AppInitEvent event) {
        log.info("收到应用初始化子模块同步事件: {}", event);
        if ("init".equals(event.getType())) {
            String appKey = event.getTargetAppKey();
            log.info("识别到初始化任务，开始同步提示词，目标应用: {}", appKey);
            syncPromptToApp(appKey);
        }
    }
}
