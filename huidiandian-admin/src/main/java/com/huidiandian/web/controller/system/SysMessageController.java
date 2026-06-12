package com.huidiandian.web.controller.system;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.huidiandian.system.domain.SysMessageRecipient;
import com.huidiandian.common.utils.file.FileUtils;
import com.huidiandian.common.config.Config;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.annotation.RateLimiter;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.common.enums.LimitType;
import com.huidiandian.system.domain.SysMessage;
import com.huidiandian.system.domain.SysMessageAttachment;
import com.huidiandian.system.domain.SysMessageConfig;
import com.huidiandian.system.domain.SysMessageTimeline;
import com.huidiandian.system.service.ISysMessageAttachmentService;
import com.huidiandian.system.service.ISysMessageConfigService;
import com.huidiandian.system.service.ISysMessageService;
import com.huidiandian.system.service.ISysMessageTimelineService;
import cn.hutool.core.convert.Convert;

/**
 * 消息管理 信息操作处理
 *
 * @author huidiandian
 */
@RateLimiter(time = 60, count = 120, limitType = LimitType.IP)
@RestController
@RequestMapping("/system/message")
public class SysMessageController extends BaseController {
    @Autowired
    private ISysMessageService messageService;

    @Autowired
    private ISysMessageConfigService messageConfigService;

    @Autowired
    private ISysMessageAttachmentService attachmentService;

    @Autowired
    private ISysMessageTimelineService timelineService;

    @Autowired
    private com.huidiandian.system.mapper.SysMessageRecipientMapper recipientMapper;

    @Autowired
    private HttpServletRequest request;

    /**
     * 获取收件箱消息列表
     */
    @GetMapping("/inbox")
    @ResponseBody
    public TableDataInfo inbox(SysMessage message,
                               @RequestParam(defaultValue = "1") int pageNum,
                               @RequestParam(defaultValue = "20") int pageSize) {
        startPage();
        Map<String, Object> params = new HashMap<>();
        params.put("userId", getUserId());
        params.put("deptId", getDeptId());
        params.put("searchKeyword", message.getSubject());
        params.put("messageType", message.getMessageType());
        params.put("priority", message.getPriority());
        params.put("filter", request.getParameter("filter"));
        List<SysMessage> list = messageService.selectInboxList(params);
        return getDataTable(list);
    }

    /**
     * 获取已发送消息列表
     */
    @GetMapping("/sent")
    @ResponseBody
    public TableDataInfo sent(SysMessage message,
                              @RequestParam(defaultValue = "1") int pageNum,
                              @RequestParam(defaultValue = "20") int pageSize) {
        startPage();
        Map<String, Object> params = new HashMap<>();
        params.put("userId", getUserId());
        // 从 request 中获取所有可能的查询参数
        params.put("searchKeyword", request.getParameter("keyword"));
        params.put("messageType", request.getParameter("type"));
        params.put("priority", request.getParameter("priority"));
        params.put("status", request.getParameter("status"));
        
        // 处理日期范围（从 params 对象中获取）
        String beginTime = request.getParameter("params[beginTime]");
        String endTime = request.getParameter("params[endTime]");
        if (beginTime != null || endTime != null) {
            Map<String, Object> dateParams = new HashMap<>();
            if (beginTime != null && !beginTime.isEmpty()) {
                dateParams.put("beginTime", beginTime);
            }
            if (endTime != null && !endTime.isEmpty()) {
                dateParams.put("endTime", endTime);
            }
            params.put("params", dateParams);
        }
        
        List<SysMessage> list = messageService.selectSentList(params);
        
        // 调试：检查返回的数据
        if (list != null && !list.isEmpty()) {
            SysMessage firstMsg = list.get(0);
            System.out.println("[DEBUG Controller] First message in response:");
            System.out.println("  - ID: " + firstMsg.getId());
            System.out.println("  - Subject: " + firstMsg.getSubject());
            System.out.println("  - Recipients: " + (firstMsg.getRecipients() != null ? firstMsg.getRecipients().size() : "null"));
            if (firstMsg.getRecipients() != null && !firstMsg.getRecipients().isEmpty()) {
                System.out.println("  - First recipient name: " + firstMsg.getRecipients().get(0).getRecipientName());
            }
        }
        
        return getDataTable(list);
    }

    /**
     * 获取草稿箱消息列表
     */
    @GetMapping("/drafts")
    @ResponseBody
    public TableDataInfo drafts(@RequestParam(defaultValue = "1") int pageNum,
                                @RequestParam(defaultValue = "20") int pageSize) {
        startPage();
        Map<String, Object> params = new HashMap<>();
        params.put("userId", getUserId());
        List<SysMessage> list = messageService.selectDraftsList(params);
        return getDataTable(list);
    }

    /**
     * 获取垃圾箱消息列表
     */
    @GetMapping("/trashList")
    @ResponseBody
    public TableDataInfo trashList(@RequestParam(defaultValue = "1") int pageNum,
                                   @RequestParam(defaultValue = "20") int pageSize,
                                   @RequestParam(required = false) String keyword) {
        startPage();
        Map<String, Object> params = new HashMap<>();
        params.put("userId", getUserId());
        if (keyword != null && !keyword.isEmpty()) {
            params.put("searchKeyword", keyword);
        }
        List<SysMessage> list = messageService.selectTrashList(params);
        return getDataTable(list);
    }

    /**
     * 获取消息详情
     */
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        SysMessage message = messageService.selectMessageById(id);
        if (message != null) {
            // 获取收件人列表
            List<SysMessageRecipient> recipients = recipientMapper.selectRecipientsByMessageId(id);
            message.setRecipients(recipients);
            
            // 获取附件列表
            List<SysMessageAttachment> attachments = attachmentService.selectAttachmentsByMessageId(id);
            message.setAttachments(attachments);
            message.getParams().put("attachments", attachments);
            
            // 获取轨迹列表
            List<SysMessageTimeline> timelines = timelineService.selectTimelinesByMessageId(id);
            message.getParams().put("timelines", timelines);
            
            System.out.println("[DEBUG getInfo] Message ID: " + id + ", Recipients count: " + (recipients != null ? recipients.size() : 0));
        }
        return success(message);
    }

    /**
     * 下载附件
     */
    @GetMapping("/attachment/download/{attachmentId}")
    public void downloadAttachment(@PathVariable Long attachmentId, HttpServletResponse response) {
        try {
            SysMessageAttachment attachment = attachmentService.selectAttachmentById(attachmentId);
            if (attachment == null) {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            String resource = attachment.getFilePath();
            if (resource == null || resource.isEmpty()) {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            if (!FileUtils.checkAllowDownload(resource)) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
            // 解析文件路径（fileName 为 /profile/xxx/xxx 格式，需转为完整磁盘路径）
            String localPath = Config.getProfilePath();
            String downloadPath = localPath + FileUtils.stripPrefix(resource);
            // 设置下载响应头
            String fileName = attachment.getFileName();
            if (fileName == null || fileName.isEmpty()) {
                fileName = FileUtils.getName(resource);
            }
            FileUtils.setAttachmentResponseHeader(response, fileName);
            FileUtils.writeBytes(downloadPath, response.getOutputStream());
        } catch (Exception e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * 发送消息
     */
    @Log(title = "消息管理", businessType = BusinessType.INSERT)
    @PostMapping("/send")
    public AjaxResult send(@Validated @RequestBody SysMessage message) {
        message.setSenderId(getUserId());
        message.setSenderName(getUsername());
        // 判断是否为定时发送
        if (message.getScheduledSendTime() != null) {
            // 定时发送：保存到草稿箱，状态为 scheduled
            message.setFolder("drafts");
            message.setStatus("scheduled");
        } else {
            // 立即发送：正常流程
            message.setFolder("sent");
            message.setStatus("sent");
        }
        return toAjax(messageService.insertMessage(message));
    }

    /**
     * 保存草稿（新建或更新）
     */
    @Log(title = "消息管理", businessType = BusinessType.INSERT)
    @PostMapping("/draft")
    public AjaxResult saveDraft(@RequestBody SysMessage message) {
        message.setSenderId(getUserId());
        message.setSenderName(getUsername());
        message.setFolder("drafts");
        message.setStatus("draft");
        if (message.getId() != null && message.getId() > 0) {
            // 更新已有草稿
            return toAjax(messageService.updateDraft(message));
        } else {
            // 新建草稿
            return toAjax(messageService.insertMessage(message));
        }
    }

    /**
     * 回复消息
     */
    @Log(title = "消息管理", businessType = BusinessType.INSERT)
    @PostMapping("/reply")
    public AjaxResult reply(@RequestBody SysMessage message) {
        message.setId(null);
        message.setSenderId(getUserId());
        message.setSenderName(getUsername());
        message.setFolder("sent");
        message.setStatus("sent");
        return toAjax(messageService.insertMessage(message));
    }

    /**
     * 转发消息
     */
    @Log(title = "消息管理", businessType = BusinessType.INSERT)
    @PostMapping("/forward")
    public AjaxResult forward(@RequestBody SysMessage message) {
        message.setId(null);
        message.setSenderId(getUserId());
        message.setSenderName(getUsername());
        message.setFolder("sent");
        message.setStatus("sent");
        return toAjax(messageService.insertMessage(message));
    }

    /**
     * 标记消息已读
     */
    @PostMapping("/markRead")
    @ResponseBody
    public AjaxResult markRead(@RequestParam String ids) {
        // 确保转换为数组，即使只有一个 ID
        Long[] idArray;
        if (ids.contains(",")) {
            idArray = Convert.toLongArray(ids);
        } else {
            // 单个 ID 的情况，手动创建数组
            idArray = new Long[]{Convert.toLong(ids)};
        }
        return toAjax(messageService.markAsRead(idArray, getUserId()));
    }

    /**
     * 标记全部已读
     */
    @PostMapping("/markAllRead")
    @ResponseBody
    public AjaxResult markAllRead() {
        return toAjax(messageService.markAllRead(getUserId()));
    }

    /**
     * 星标消息
     */
    @PutMapping("/star")
    public AjaxResult star(@RequestParam Long id, @RequestParam boolean starred) {
        return toAjax(messageService.markStarred(id, starred, getUserId()));
    }

    /**
     * 删除消息（移到垃圾箱）
     */
    @Log(title = "消息管理", businessType = BusinessType.DELETE)
    @PostMapping("/trash")
    @ResponseBody
    public AjaxResult trash(@RequestParam String ids) {
        Long[] idArray = Convert.toLongArray(ids);
        return toAjax(messageService.moveToTrash(idArray, getUserId(), getUsername()));
    }

    /**
     * 彻底删除消息
     */
    @Log(title = "消息管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/delete")
    public AjaxResult deleteForever(@RequestParam String ids) {
        Long[] idArray = Convert.toLongArray(ids);
        return toAjax(messageService.deleteForever(idArray));
    }

    /**
     * 恢复消息
     */
    @Log(title = "消息管理", businessType = BusinessType.UPDATE)
    @PostMapping("/restore")
    @ResponseBody
    public AjaxResult restore(@RequestParam String ids) {
        Long[] idArray = Convert.toLongArray(ids);
        return toAjax(messageService.restoreMessage(idArray));
    }

    /**
     * 清空垃圾箱
     */
    @Log(title = "消息管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/emptyTrash")
    public AjaxResult emptyTrash() {
        return toAjax(messageService.emptyTrash(getUserId()));
    }

    /**
     * 获取消息统计
     */
    @GetMapping("/stats")
    @ResponseBody
    public AjaxResult getStats() {
        return success(messageService.getStats(getUserId(), getDeptId()));
    }

    /**
     * 获取消息来源列表
     */
    @GetMapping("/sources/list")
    @ResponseBody
    public AjaxResult listSources() {
        return success();
    }

    /**
     * 获取待办任务列表
     */
    @GetMapping("/tasks")
    @ResponseBody
    public AjaxResult listTasks() {
        return success();
    }

    /**
     * 完成任务
     */
    @PutMapping("/task/{id}/complete")
    @ResponseBody
    public AjaxResult completeTask(@PathVariable Long id) {
        return success();
    }

    /**
     * 获取消息模板列表（仅返回当前用户创建的模板）
     */
    @GetMapping("/templates")
    @ResponseBody
    public AjaxResult listTemplates() {
        return success(messageConfigService.selectTemplateList(getUsername()));
    }

    /**
     * AI智能回复
     */
    @PostMapping("/smartReply")
    @ResponseBody
    public AjaxResult smartReply(@RequestParam Long messageId) {
        return success();
    }

    /**
     * AI消息整理
     */
    @PostMapping("/organize")
    @ResponseBody
    public AjaxResult organizeMessages() {
        return success();
    }

    /**
     * 删除草稿
     */
    @Log(title = "消息管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/draft/{id}")
    public AjaxResult deleteDraft(@PathVariable Long id) {
        return toAjax(messageService.deleteMessageById(id));
    }

    // ==================== 模板管理接口 ====================

    /**
     * 查询消息模板列表（仅当前用户创建的模板）
     */
    @PreAuthorize("@ss.hasPermi('system:message:template:list')")
    @GetMapping("/template/list")
    @ResponseBody
    public TableDataInfo templateList(SysMessageConfig config) {
        startPage();
        config.setCreateBy(getUsername());
        List<SysMessageConfig> list = messageConfigService.selectMessageConfigList(config);
        return getDataTable(list);
    }

    /**
     * 获取消息模板详细信息
     */
    @PreAuthorize("@ss.hasPermi('system:message:template:query')")
    @GetMapping(value = "/template/{id}")
    public AjaxResult getTemplateInfo(@PathVariable("id") Long id) {
        return success(messageConfigService.selectMessageConfigById(id));
    }

    /**
     * 新增消息模板
     */
    @PreAuthorize("@ss.hasPermi('system:message:template:add')")
    @Log(title = "消息模板", businessType = BusinessType.INSERT)
    @PostMapping("/template")
    public AjaxResult addTemplate(@Validated @RequestBody SysMessageConfig config) {
        config.setCreateBy(getUsername());
        if (!messageConfigService.checkConfigNameUnique(config)) {
            return error("新增模板'" + config.getConfigName() + "'失败，模板名称已存在");
        }
        return toAjax(messageConfigService.insertMessageConfig(config));
    }

    /**
     * 修改消息模板
     */
    @PreAuthorize("@ss.hasPermi('system:message:template:edit')")
    @Log(title = "消息模板", businessType = BusinessType.UPDATE)
    @PutMapping("/template")
    public AjaxResult editTemplate(@Validated @RequestBody SysMessageConfig config) {
        config.setUpdateBy(getUsername());
        // 保留原始 createBy 用于唯一性校验
        if (config.getCreateBy() == null || config.getCreateBy().isEmpty()) {
            SysMessageConfig old = messageConfigService.selectMessageConfigById(config.getId());
            if (old != null) {
                config.setCreateBy(old.getCreateBy());
            }
        }
        if (!messageConfigService.checkConfigNameUnique(config)) {
            return error("修改模板'" + config.getConfigName() + "'失败，模板名称已存在");
        }
        return toAjax(messageConfigService.updateMessageConfig(config));
    }

    /**
     * 删除消息模板
     */
    @PreAuthorize("@ss.hasPermi('system:message:template:remove')")
    @Log(title = "消息模板", businessType = BusinessType.DELETE)
    @DeleteMapping("/template/{ids}")
    public AjaxResult removeTemplate(@PathVariable Long[] ids) {
        return toAjax(messageConfigService.deleteMessageConfigByIds(ids));
    }

    /**
     * 复制消息模板
     */
    @PreAuthorize("@ss.hasPermi('system:message:template:add')")
    @Log(title = "消息模板", businessType = BusinessType.INSERT)
    @PostMapping("/template/copy/{id}")
    public AjaxResult copyTemplate(@PathVariable Long id) {
        SysMessageConfig original = messageConfigService.selectMessageConfigById(id);
        if (original == null) {
            return error("模板不存在");
        }
        
        // 创建副本
        SysMessageConfig copy = new SysMessageConfig();
        copy.setConfigType(original.getConfigType());
        copy.setConfigName(original.getConfigName() + "_副本");
        copy.setConfigKey(original.getConfigKey() + "_copy_" + System.currentTimeMillis());
        copy.setConfigValue(original.getConfigValue());
        copy.setTemplateContent(original.getTemplateContent());
        copy.setPriority(original.getPriority());
        copy.setStatus("1"); // 默认禁用
        copy.setSort(original.getSort());
        copy.setRemark("复制自模板：" + original.getConfigName());
        copy.setCreateBy(getUsername());
        
        return toAjax(messageConfigService.insertMessageConfig(copy));
    }

    /**
     * 修改消息模板状态
     */
    @PreAuthorize("@ss.hasPermi('system:message:template:edit')")
    @Log(title = "消息模板", businessType = BusinessType.UPDATE)
    @PutMapping("/template/status")
    public AjaxResult changeTemplateStatus(@RequestParam Long id, @RequestParam String status) {
        SysMessageConfig config = new SysMessageConfig();
        config.setId(id);
        config.setStatus(status);
        return toAjax(messageConfigService.updateMessageConfig(config));
    }
}