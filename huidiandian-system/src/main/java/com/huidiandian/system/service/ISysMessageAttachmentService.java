package com.huidiandian.system.service;

import java.util.List;
import com.huidiandian.system.domain.SysMessageAttachment;

/**
 * 消息附件 服务层
 *
 * @author huidiandian
 */
public interface ISysMessageAttachmentService {
    /**
     * 查询附件信息
     *
     * @param id 附件ID
     * @return 附件信息
     */
    public SysMessageAttachment selectAttachmentById(Long id);

    /**
     * 查询消息的附件列表
     *
     * @param messageId 消息ID
     * @return 附件列表
     */
    public List<SysMessageAttachment> selectAttachmentsByMessageId(Long messageId);

    /**
     * 新增附件
     *
     * @param attachment 附件信息
     * @return 结果
     */
    public int insertAttachment(SysMessageAttachment attachment);

    /**
     * 批量新增附件
     *
     * @param attachments 附件列表
     * @return 结果
     */
    public int batchInsertAttachment(List<SysMessageAttachment> attachments);

    /**
     * 删除附件
     *
     * @param id 附件ID
     * @return 结果
     */
    public int deleteAttachmentById(Long id);

    /**
     * 批量删除附件
     *
     * @param messageId 消息ID
     * @return 结果
     */
    public int deleteAttachmentsByMessageId(Long messageId);
}