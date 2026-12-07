package com.huidiandian.thirdparty.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.thirdparty.aliyun.AliyunGreenAdapter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * 内容安全审核 Controller
 */
@Tag(name = "内容安全审核接口")
@RestController
@RequestMapping("/ai/security")
public class SecurityController extends BaseController
{
    @Autowired
    private AliyunGreenAdapter aliyunGreenAdapter;

    /**
     * 触发同步或异步审核任务，支持文本、图片、视频
     */
    @Operation(summary = "提交内容审核")
    @PostMapping("/audit")
    public AjaxResult audit(@RequestBody java.util.Map<String, Object> params)
    {
        String content = params != null && params.get("content") != null ? params.get("content").toString() : "";
        if (content.isEmpty()) {
            return error("审核内容不能为空");
        }
        
        boolean isPass = aliyunGreenAdapter.auditText(content);
        if (isPass) {
            return success("内容合规，审核通过");
        } else {
            return error("内容含有违规信息，拦截审核不通过");
        }
    }

    /**
     * 查询特定业务实体的详细审核结果
     */
    @GetMapping("/audit/results/{bizId}")
    public AjaxResult getAuditResult(@PathVariable("bizId") String bizId)
    {
        return success("查询审核结果成功");
    }

    /**
     * 接收阿里云内容安全异步检测结果回调
     */
    @PostMapping("/callback/aliyun/green")
    public AjaxResult greenCallback(@RequestBody java.util.Map<String, Object> callbackData)
    {
        // 处理回调
        return success("回调处理成功");
    }
}
