package com.huidiandian.ai.service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.domain.vo.PromptReqVo;
import com.huidiandian.ai.service.lowcode.LowcodeAgentLlmClient;
import com.huidiandian.common.core.domain.entity.SysRole;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.system.service.ISysRoleService;

/**
 * 角色智配权限：执行提示词模板，解析 menuIds 后覆盖写入 sys_role_menu。
 */
@Service
public class RoleSmartAuthService {

    private static final Logger log = LoggerFactory.getLogger(RoleSmartAuthService.class);

    /** 主应用「角色智配权限」提示词 ID */
    public static final Long SMART_AUTH_PROMPT_ID = 350819779176697856L;

    private static final String SYSTEM_PROMPT = "你是权限分配助手。请严格按用户提示词要求输出结果。"
            + "必须根据当前角色的名称、权限字符与职责，差异化分配菜单，禁止给不同业务角色分配完全相同的全量菜单。"
            + "系统角色（如系统管理员、安全保密员、审计员等）侧重管理/审计类菜单；业务角色仅分配与其职责相关的业务菜单及所属目录。"
            + "id 必须来自菜单列表中的真实 id，禁止编造。"
            + "最终只输出 JSON 数组：[{\"id\":数字,\"name\":\"名称\",\"type\":\"目录|菜单\"}]，不要输出无关解释。";

    @Autowired
    private IPromptService promptService;

    @Autowired
    private LowcodeAgentLlmClient agentLlmClient;

    @Autowired
    private ISysRoleService roleService;

    /**
     * 对指定角色执行智配权限。
     *
     * @param roleId 角色ID
     * @return 写入的菜单数量
     */
    @Transactional(rollbackFor = Exception.class)
    public int smartAuth(Long roleId) {
        if (roleId == null) {
            throw new ServiceException("角色ID不能为空");
        }
        if (SysRole.isAdmin(roleId)) {
            throw new ServiceException("不允许对超级管理员执行智配权限");
        }
        SysRole role = roleService.selectRoleById(roleId);
        if (role == null) {
            throw new ServiceException("角色不存在");
        }

        PromptReqVo vo = new PromptReqVo();
        vo.setId(String.valueOf(SMART_AUTH_PROMPT_ID));
        vo.setRoleId(String.valueOf(roleId));
        String userPrompt = promptService.prompt(vo);
        if (StringUtils.isEmpty(userPrompt)) {
            throw new ServiceException("智配权限提示词不存在或内容为空，请确认模板已同步");
        }

        String llmResult = agentLlmClient.generate("role-smart-auth", SYSTEM_PROMPT, userPrompt);
        if (StringUtils.isEmpty(llmResult)) {
            throw new ServiceException("智配权限模型返回为空");
        }
        log.info("角色智配权限 LLM 返回预览 roleId={}, preview={}", roleId,
                llmResult.length() > 300 ? llmResult.substring(0, 300) : llmResult);

        Long[] menuIds = parseMenuIds(llmResult);
        if (menuIds.length == 0) {
            throw new ServiceException("未能从模型返回中解析出 menuIds，请检查提示词输出格式");
        }

        roleService.authRoleMenus(roleId, menuIds);
        return menuIds.length;
    }

    /**
     * 从 LLM 文本解析 menuIds，兼容：
     * {"menuIds":[1,2]} / {"menu_ids":[...]} / [1,2] / 代码块包裹。
     */
    Long[] parseMenuIds(String raw) {
        String text = stripCodeFence(raw);
        Set<Long> ids = new LinkedHashSet<>();

        // 优先整段 JSON
        tryExtractJsonMenuIds(text, ids);

        if (ids.isEmpty()) {
            // 回退：提取文中第一个 JSON 对象或数组
            String jsonSnippet = extractFirstJson(text);
            if (jsonSnippet != null) {
                tryExtractJsonMenuIds(jsonSnippet, ids);
            }
        }

        if (ids.isEmpty()) {
            // 再回退：menuIds: 1,2,3
            Matcher m = Pattern.compile("menu[_]?[Ii]ds\\s*[:=]\\s*\\[?([0-9,\\s]+)").matcher(text);
            if (m.find()) {
                for (String part : m.group(1).split(",")) {
                    String s = part.trim();
                    if (StringUtils.isNumeric(s)) {
                        ids.add(Long.valueOf(s));
                    }
                }
            }
        }

        return ids.toArray(new Long[0]);
    }

    private void tryExtractJsonMenuIds(String text, Set<Long> ids) {
        if (StringUtils.isEmpty(text)) {
            return;
        }
        String trimmed = text.trim();
        try {
            if (trimmed.startsWith("[")) {
                JSONArray arr = JSON.parseArray(trimmed);
                addIdsFromArray(arr, ids);
                return;
            }
            if (trimmed.startsWith("{")) {
                JSONObject obj = JSON.parseObject(trimmed);
                Object menuIds = obj.get("menuIds");
                if (menuIds == null) {
                    menuIds = obj.get("menu_ids");
                }
                if (menuIds == null) {
                    menuIds = obj.get("menus");
                }
                if (menuIds instanceof JSONArray) {
                    addIdsFromArray((JSONArray) menuIds, ids);
                } else if (menuIds instanceof String) {
                    for (String part : ((String) menuIds).split(",")) {
                        String s = part.trim();
                        if (StringUtils.isNumeric(s)) {
                            ids.add(Long.valueOf(s));
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.debug("解析 menuIds JSON 失败: {}", e.getMessage());
        }
    }

    private void addIdsFromArray(JSONArray arr, Set<Long> ids) {
        if (arr == null) {
            return;
        }
        for (int i = 0; i < arr.size(); i++) {
            Object item = arr.get(i);
            if (item == null) {
                continue;
            }
            if (item instanceof Number) {
                ids.add(((Number) item).longValue());
            } else if (item instanceof JSONObject) {
                JSONObject o = (JSONObject) item;
                Object id = o.get("id");
                if (id == null) {
                    id = o.get("menuId");
                }
                if (id instanceof Number) {
                    ids.add(((Number) id).longValue());
                } else if (id != null && StringUtils.isNumeric(String.valueOf(id))) {
                    ids.add(Long.valueOf(String.valueOf(id)));
                }
            } else if (StringUtils.isNumeric(String.valueOf(item))) {
                ids.add(Long.valueOf(String.valueOf(item)));
            }
        }
    }

    private String stripCodeFence(String raw) {
        if (raw == null) {
            return "";
        }
        String text = raw.trim();
        if (text.startsWith("```")) {
            int firstNl = text.indexOf('\n');
            int lastFence = text.lastIndexOf("```");
            if (firstNl > 0 && lastFence > firstNl) {
                text = text.substring(firstNl + 1, lastFence).trim();
            }
        }
        return text;
    }

    private String extractFirstJson(String text) {
        if (text == null) {
            return null;
        }
        int objStart = text.indexOf('{');
        int arrStart = text.indexOf('[');
        int start;
        char open;
        char close;
        if (objStart < 0 && arrStart < 0) {
            return null;
        }
        if (objStart < 0 || (arrStart >= 0 && arrStart < objStart)) {
            start = arrStart;
            open = '[';
            close = ']';
        } else {
            start = objStart;
            open = '{';
            close = '}';
        }
        int depth = 0;
        for (int i = start; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == open) {
                depth++;
            } else if (c == close) {
                depth--;
                if (depth == 0) {
                    return text.substring(start, i + 1);
                }
            }
        }
        return null;
    }
}
