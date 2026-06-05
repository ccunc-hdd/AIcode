package com.huidiandian.ai.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.domain.vo.AgentConvertReqVo;
import com.huidiandian.ai.domain.vo.PromptReqVo;
import com.huidiandian.ai.service.ILowcodeAgentService;
import com.huidiandian.ai.service.IPromptService;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.SysLcPageRegistry;
import com.huidiandian.lowcode.mapper.SysLcPageRegistryMapper;
import com.huidiandian.lowcode.dto.PagePublishDTO;
import com.huidiandian.lowcode.service.ISysLcDataServiceService;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;
import com.huidiandian.thirdparty.aliyun.DashScopeAdapter;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;

/**
 * 低代码静态转动态 Agent 业务实现层
 * 
 * @author huidiandian
 */
@Service
public class LowcodeAgentServiceImpl implements ILowcodeAgentService {
    private static final Logger log = LoggerFactory.getLogger(LowcodeAgentServiceImpl.class);

    @Autowired
    private IPromptService promptService;

    @Autowired
    private DashScopeAdapter dashScopeAdapter;

    @Autowired
    private SysLcDynamicPageService sysLcDynamicPageService;

    @Autowired
    private ISysLcDataServiceService sysLcDataServiceService;

    @Autowired
    private SysLcPageRegistryMapper registryMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static final ExecutorService executor = Executors.newCachedThreadPool();

    @org.springframework.beans.factory.annotation.Value("${huidiandian.ai.modelName:deepseek-v3}")
    private String modelName;

    @Override
    public SseEmitter runConversionAgent(AgentConvertReqVo vo, SseEmitter emitter) {
        final RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
        final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        final String dataSourceType = DynamicDataSourceContextHolder.getDataSourceType();
        final java.util.concurrent.atomic.AtomicBoolean finished = new java.util.concurrent.atomic.AtomicBoolean(false);

        // 启动心跳守护线程，每 15 秒向客户端发送一次 ping 保持连接，以防 Nginx/网关 Read Timeout 断开
        executor.execute(() -> {
            if (dataSourceType != null) {
                DynamicDataSourceContextHolder.setDataSourceType(dataSourceType);
            }
            try {
                while (!finished.get()) {
                    try {
                        Thread.sleep(15000);
                        if (!finished.get()) {
                            sendProgress(emitter, "ping", "heartbeat");
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    } catch (Exception e) {
                        break;
                    }
                }
            } finally {
                DynamicDataSourceContextHolder.clearDataSourceType();
            }
        });

        executor.execute(() -> {
            if (dataSourceType != null) {
                DynamicDataSourceContextHolder.setDataSourceType(dataSourceType);
            }
            if (requestAttributes != null) {
                RequestContextHolder.setRequestAttributes(requestAttributes);
            }
            if (authentication != null) {
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
            try {
                // 1. 获取页面上下文及源码
                sendProgress(emitter, "progress", "正在加载页面模板上下文...");
                SysLcPageSource source = sysLcDynamicPageService.selectSourceById(Long.valueOf(vo.getTemplateId()));
                if (source == null) {
                    sendProgress(emitter, "error", "未找到待转换的页面源码 (TemplateId: " + vo.getTemplateId() + ")");
                    emitter.complete();
                    return;
                }

                // 2. 步骤 1.1: 扫描 Mock 数据与物理列名映射
                sendProgress(emitter, "progress", "[1/6] 扫描页面，分析数据字段映射中...");
                PromptReqVo step11Req = new PromptReqVo();
                step11Req.setId("320000000000000001");
                step11Req.setNodeId(vo.getPageCategory());
                step11Req.setModuleId(vo.getModelId());
                step11Req.setTemplateId(vo.getTemplateId());
                String step11Prompt = promptService.prompt(step11Req);
                
                String step11Result = dashScopeAdapter.generateText(
                        "你是一个高级系统设计专家 + 业务架构师 + 数据库 DBA，请根据规范生成字段映射分析报告。", 
                        step11Prompt, 
                        modelName
                );
                sendProgress(emitter, "analysis", step11Result);
                sendProgress(emitter, "info", "字段映射分析完成！");

                // 3. 步骤 1.2: 编写业务 SQL 并开启自纠错机制
                sendProgress(emitter, "progress", "[2/6] 正在设计 SQL，并执行数据库 Dry-run 自纠错验证...");
                PromptReqVo step12Req = new PromptReqVo();
                step12Req.setId("320000000000000002");
                step12Req.setNodeId(vo.getPageCategory());
                step12Req.setModuleId(vo.getModelId());
                step12Req.setTemplateId(vo.getTemplateId());
                String step12Prompt = promptService.prompt(step12Req);
                
                step12Prompt = step12Prompt.replace("[此处粘贴阶段1.1生成的分析与映射结果]", step11Result)
                                           .replace("[请在此处粘贴阶段1.1生成的分析与映射结果]", step11Result);

                int sqlRetry = 0;
                String sqlErrorContext = "";
                String step12Result = "";
                boolean sqlPass = false;

                while (sqlRetry < 3) {
                    String finalUserPrompt = step12Prompt;
                    if (sqlRetry > 0) {
                        finalUserPrompt += "\n\n【系统提醒：上一次生成的 SQL 验证失败，请根据以下数据库报错进行修正】\n" + sqlErrorContext;
                    }
                    
                    step12Result = dashScopeAdapter.generateText(
                            "你是一个高级 MySQL DBA，请严格遵守 SQL 敏感词屏蔽（禁止包含 delete 等11个词）及 Ambiguous 表别名规范。", 
                            finalUserPrompt, 
                            modelName
                    );
                    
                    List<String> sqlList = extractSqls(step12Result);
                    if (sqlList.isEmpty()) {
                        String lowerRes = step12Result.toLowerCase();
                        if (lowerRes.contains("无需") || lowerRes.contains("no sql") || lowerRes.contains("无sql") || lowerRes.contains("none") || lowerRes.contains("不需")) {
                            sqlPass = true;
                            sendProgress(emitter, "sql", step12Result);
                            sendProgress(emitter, "info", "系统判定该页面无需自定义 SQL 服务。");
                            break;
                        }
                        sqlErrorContext = "未检测到有效的 SQL 语句，请以 <sqls> 围栏输出，并在其中包含 SQL 语句。";
                        sqlRetry++;
                        sendProgress(emitter, "warning", "未检测到 SQL 语句，正在重新尝试生成 (第 " + sqlRetry + " 次)...");
                        continue;
                    }
                    
                    boolean allPass = true;
                    for (String sql : sqlList) {
                        String validationResult = validateSql(sql);
                        if (!"SUCCESS".equals(validationResult)) {
                            sqlErrorContext = "SQL 校验失败！原因: " + validationResult + "\nSQL 语句: " + sql;
                            allPass = false;
                            break;
                        }
                    }
                    
                    if (allPass) {
                        sqlPass = true;
                        sendProgress(emitter, "sql", step12Result);
                        sendProgress(emitter, "info", "SQL 语句自校验全部通过！");
                        break;
                    } else {
                        sqlRetry++;
                        log.warn("SQL 自纠错失败，重试次数: {}, 错误: {}", sqlRetry, sqlErrorContext);
                        sendProgress(emitter, "warning", "SQL 编译校验失败，正在进行第 " + sqlRetry + " 次自动修复...");
                    }
                }

                if (!sqlPass) {
                    sendProgress(emitter, "error", "SQL 自纠错尝试达到上限 (3次)，最后一次报错: " + sqlErrorContext);
                    emitter.complete();
                    return;
                }

                // 4. 步骤 1.3: 生成低代码数据服务 JSON 数组配置
                sendProgress(emitter, "progress", "[3/6] 正在生成数据服务 JSON 配置...");
                PromptReqVo step13Req = new PromptReqVo();
                step13Req.setId("114");
                step13Req.setNodeId(vo.getPageCategory());
                step13Req.setModuleId(vo.getModelId());
                step13Req.setTemplateId(vo.getTemplateId());
                String step13Prompt = promptService.prompt(step13Req);
                
                step13Prompt = step13Prompt.replace("[此处粘贴阶段1.2生成的SQL设计结果]", step12Result)
                                           .replace("[请在此处粘贴阶段1.2生成的SQL设计结果]", step12Result);

                String step13Result = dashScopeAdapter.generateText(
                        "你是一个 JSON 数据解析器。请只输出可被 JSON.parse 解析的纯 JSON 数组，禁止包含 markdown 围栏或其它说明文字。若无需数据服务请输出 []。", 
                        step13Prompt, 
                        modelName
                );
                
                String jsonText = step13Result.replaceAll("(?i)```(json)?", "").replace("```", "").trim();
                List<SysLcDataService> services = new ArrayList<>();
                if (jsonText.isEmpty() || jsonText.contains("[]") || jsonText.contains("无需") || jsonText.contains("none") || jsonText.toLowerCase().contains("no service")) {
                    sendProgress(emitter, "json", "[]");
                    sendProgress(emitter, "info", "该页面无需注册自定义数据服务。");
                } else {
                    try {
                        services = JSON.parseArray(jsonText, SysLcDataService.class);
                        sendProgress(emitter, "json", jsonText);
                        sendProgress(emitter, "info", "数据服务 JSON 配置生成成功，共解析出 " + services.size() + " 个数据服务。");
                    } catch (Exception e) {
                        sendProgress(emitter, "error", "JSON 数据服务配置格式解析失败: " + e.getMessage() + "\nRaw Content: " + step13Result);
                        emitter.complete();
                        return;
                    }
                }

                // 5. 步骤 2.1: 生成 Vue 3 Script Setup 基础逻辑
                sendProgress(emitter, "progress", "[4/6] 正在编写 Vue 3 Script Setup 基础逻辑与 CRUD 代码...");
                PromptReqVo step21Req = new PromptReqVo();
                step21Req.setId("320000000000000003");
                step21Req.setNodeId(vo.getPageCategory());
                step21Req.setModuleId(vo.getModelId());
                step21Req.setTemplateId(vo.getTemplateId());
                String step21Prompt = promptService.prompt(step21Req);
                
                step21Prompt = step21Prompt.replace("{generated_json_config}", jsonText)
                                           .replace("[请在此处粘贴阶段一生成的 JSON 配置数组]", jsonText)
                                           .replace("[此处粘贴阶段一生成的 JSON 配置数组]", jsonText);

                String step21Result = dashScopeAdapter.generateText(
                        "你是一个前端全栈逻辑架构师。请只输出包含在 <script setup> 围栏内的 Vue 3 基础 CRUD 逻辑代码，不要说明文字。", 
                        step21Prompt, 
                        modelName
                );
                sendProgress(emitter, "baseScript", step21Result);

                // 6. 步骤 2.2: 补全高级逻辑与 ECharts 渲染
                sendProgress(emitter, "progress", "[5/6] 正在合并补全高级逻辑与 ECharts 渲染脚本...");
                PromptReqVo step22Req = new PromptReqVo();
                step22Req.setId("318622790901174272");
                step22Req.setNodeId(vo.getPageCategory());
                step22Req.setModuleId(vo.getModelId());
                step22Req.setTemplateId(vo.getTemplateId());
                String step22Prompt = promptService.prompt(step22Req);
                
                step22Prompt = step22Prompt.replace("{generated_base_script}", step21Result)
                                           .replace("{generated_json_config}", jsonText);

                String step22Result = dashScopeAdapter.generateText(
                        "你是一个前端全栈开发与图表可视化专家。请将上游生成的 Base Script 与 ECharts、字典树数据加载逻辑合并，只输出合并后的 <script setup> 完整代码。", 
                        step22Prompt, 
                        modelName
                );
                sendProgress(emitter, "script", step22Result);

                // 7. 步骤 3: 重写 Vue 页面 HTML 模板
                sendProgress(emitter, "progress", "[6/6] 正在重写 HTML 模板，实现动态数据绑定...");
                PromptReqVo step3Req = new PromptReqVo();
                step3Req.setId("154");
                step3Req.setNodeId(vo.getPageCategory());
                step3Req.setModuleId(vo.getModelId());
                step3Req.setTemplateId(vo.getTemplateId());
                String step3Prompt = promptService.prompt(step3Req);
                
                step3Prompt = step3Prompt.replace("{generated_script_setup}", step22Result)
                                         .replace("[请在此处粘贴第二步生成的 script setup 代码]", step22Result)
                                         .replace("[此处粘贴第二步生成的 script setup 代码]", step22Result);

                String step3Result = dashScopeAdapter.generateText(
                        "你是一个前端开发专家。请只输出重构后的 <template> 代码块，必须 100% 完整保留 LC_DYNAMIC_START 等注释及 data-lc-* 属性。", 
                        step3Prompt, 
                        modelName
                );
                sendProgress(emitter, "template", step3Result);

                // 8. 代码合成与编译服务校验
                sendProgress(emitter, "progress", "正在合并代码，调用前端编译构建引擎...");
                String template = cleanCodeBlock(step3Result);
                String script = cleanCodeBlock(step22Result);
                String style = extractStyleBlock(source.getVueSource());

                String finalVueCode = template + "\n\n" + script + "\n\n" + style;

                // 备份并更新页面源码，触发 Vite 构建测试
                String originalVueSource = source.getVueSource();
                source.setVueSource(finalVueCode);
                sysLcDynamicPageService.saveSource(source);

                String pageCategoryStr = source.getPageCategory() != null ? String.valueOf(source.getPageCategory()) : null;
                SysLcPageRegistry registry = registryMapper.selectByPageCode(source.getPageCode(), source.getTerminalType(), source.getModelId(), pageCategoryStr);

                PagePublishDTO publishDTO = new PagePublishDTO();
                publishDTO.setPageCode(source.getPageCode());
                publishDTO.setVersionNum("test");
                publishDTO.setTerminalType(source.getTerminalType());
                publishDTO.setModelId(source.getModelId());
                publishDTO.setPageCategory(pageCategoryStr);
                publishDTO.setRoutePath(registry != null ? registry.getRoutePath() : null);
                publishDTO.setIsTest(true);

                try {
                    sysLcDynamicPageService.publishVersion(publishDTO);
                    sendProgress(emitter, "info", "Vite 编译构建通过！前端热重载已生效。");
                } catch (ServiceException se) {
                    // 还原旧源码，防止破坏数据库中的有效源码
                    source.setVueSource(originalVueSource);
                    sysLcDynamicPageService.saveSource(source);
                    
                    sendProgress(emitter, "error", "Vite 编译构建失败，已自动还原源码。错误信息: " + se.getMessage());
                    emitter.complete();
                    return;
                }

                // 9. 自定义数据服务入库集成
                if (!services.isEmpty()) {
                    sendProgress(emitter, "progress", "正在清理并批量注册自定义数据服务...");
                    
                    // 清理旧服务，防止接口 code 重复冲突
                    SysLcDataService queryDs = new SysLcDataService();
                    queryDs.setPageId(source.getId());
                    queryDs.setType("2"); // 自定义 SQL 类型
                    List<SysLcDataService> existingDs = sysLcDataServiceService.selectSysLcDataServiceList(queryDs);
                    if (existingDs != null && !existingDs.isEmpty()) {
                        Long[] idsToDelete = existingDs.stream().map(SysLcDataService::getId).toArray(Long[]::new);
                        sysLcDataServiceService.deleteSysLcDataServiceByIds(idsToDelete);
                    }

                    // 批量插入新数据服务接口
                    for (SysLcDataService s : services) {
                        s.setId(IdUtils.getSnowflakeId());
                        s.setPageId(source.getId());
                        s.setType("2");
                        s.setStatus("0");
                        s.setDelFlag("0");
                        s.setCreateBy(source.getCreateBy() != null ? source.getCreateBy() : "admin");
                        s.setUpdateBy(source.getUpdateBy() != null ? source.getUpdateBy() : "admin");
                        
                        // 组装 configJson 满足平台底层低代码引擎的要求
                        JSONObject aiConfig = new JSONObject();
                        aiConfig.put("selectedModules", new JSONArray());
                        aiConfig.put("functionType", "select");
                        aiConfig.put("queryOutput", "list");
                        aiConfig.put("pageSize", 10);
                        aiConfig.put("listSize", 10);
                        aiConfig.put("promptText", "");
                        aiConfig.put("aiSql", s.getCustomSql());
                        
                        JSONObject configObj = new JSONObject();
                        configObj.put("aiConfig", aiConfig);
                        s.setConfigJson(configObj.toJSONString());
                    }
                    sysLcDataServiceService.batchInsertSysLcDataService(services);
                    sendProgress(emitter, "info", "数据服务接口批量注册成功！");
                }

                sendProgress(emitter, "success", "智能一键转换全部成功！");
                try {
                    emitter.complete();
                } catch (Exception ex) {
                    log.warn("Failed to complete SSE emitter (client might have disconnected): {}", ex.getMessage());
                }
            } catch (Exception e) {
                log.error("Conversion Agent error: ", e);
                sendProgress(emitter, "error", "Agent 执行发生未知系统异常: " + e.getMessage());
                try {
                    emitter.completeWithError(e);
                } catch (Exception ex) {
                    log.warn("Failed to complete SSE emitter with error: {}", ex.getMessage());
                }
            } finally {
                finished.set(true);
                DynamicDataSourceContextHolder.clearDataSourceType();
                RequestContextHolder.resetRequestAttributes();
                SecurityContextHolder.clearContext();
            }
        });
        return emitter;
    }

    private void sendProgress(SseEmitter emitter, String type, String message) {
        try {
            Map<String, String> data = new HashMap<>();
            data.put("type", type);
            data.put("message", message);
            emitter.send(SseEmitter.event().data(JSON.toJSONString(data)));
        } catch (Exception e) {
            log.warn("Failed to send SSE event: {}", e.getMessage());
        }
    }

    private List<String> extractSqls(String content) {
        List<String> sqls = new ArrayList<>();
        int startIdx = content.indexOf("<sqls>");
        int endIdx = content.indexOf("</sqls>");
        String target = content;
        if (startIdx != -1 && endIdx != -1 && endIdx > startIdx) {
            target = content.substring(startIdx + 6, endIdx);
        }
        
        Pattern pattern = Pattern.compile("```(?:sql)?\\s*([\\s\\S]+?)\\s*```");
        Matcher matcher = pattern.matcher(target);
        while (matcher.find()) {
            sqls.add(matcher.group(1).trim());
        }
        
        if (sqls.isEmpty()) {
            String[] lines = target.split("\n");
            StringBuilder sb = new StringBuilder();
            boolean recording = false;
            for (String line : lines) {
                String trimmed = line.trim();
                if (trimmed.toUpperCase().startsWith("SELECT") || trimmed.toUpperCase().startsWith("UPDATE")) {
                    recording = true;
                }
                if (recording) {
                    if (trimmed.startsWith("-") || trimmed.startsWith("#") || trimmed.isEmpty()) {
                        if (sb.length() > 0) {
                            sqls.add(sb.toString().trim());
                            sb = new StringBuilder();
                            recording = false;
                        }
                    } else {
                        sb.append(line).append("\n");
                    }
                }
            }
            if (sb.length() > 0) {
                sqls.add(sb.toString().trim());
            }
        }
        return sqls;
    }

    private String validateSql(String sql) {
        if (StringUtils.isEmpty(sql)) {
            return "SQL语句为空";
        }
        
        String lowerSql = sql.toLowerCase();
        String[] bannedKeywords = {
            "delete", "drop", "alter", "truncate", "create", 
            "rollback", "rename", "comment", "grant", "revoke", "commit"
        };
        for (String keyword : bannedKeywords) {
            if (lowerSql.matches(".*\\b" + keyword + "\\b.*")) {
                return "安全规则拦截：包含禁止使用的敏感词 [" + keyword + "]";
            }
        }
        
        try {
            // EXPLAIN 时替换冒号变量为 NULL
            String explainSql = sql.replaceAll(":[a-zA-Z0-9_]+", "NULL");
            // 移除可能导致 EXPLAIN 编译报错的 LIMIT 限制
            explainSql = explainSql.replaceAll("(?i)\\bLIMIT\\b\\s+\\d+(\\s*,\\s*\\d+)?", "");
            explainSql = explainSql.replaceAll("(?i)\\bLIMIT\\b\\s+NULL", "");
            
            jdbcTemplate.execute("EXPLAIN " + explainSql);
            return "SUCCESS";
        } catch (Exception e) {
            return e.getMessage();
        }
    }

    private String cleanCodeBlock(String code) {
        if (code == null) return "";
        String cleaned = code.replaceAll("(?i)```(vue|html|javascript|js)?", "").replace("```", "").trim();
        // 自动还原可能被大模型或传输过程中误转义的双引号，防止 Vite 编译抛出属性未加引号/非法字符语法错误
        return cleaned.replace("\\\"", "\"");
    }

    private String extractStyleBlock(String sourceCode) {
        if (StringUtils.isEmpty(sourceCode)) {
            return "<style scoped>\n.iframe-container {\n  max-height: 70vh;\n  overflow-y: auto;\n}\n</style>";
        }
        Pattern pattern = Pattern.compile("<style[^>]*>[\\s\\S]*?</style>", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(sourceCode);
        if (matcher.find()) {
            String style = matcher.group(0);
            if (!style.contains(".iframe-container")) {
                style = style.replace("</style>", "\n.iframe-container {\n  max-height: 70vh;\n  overflow-y: auto;\n}\n</style>");
            }
            return style;
        }
        return "<style scoped>\n.iframe-container {\n  max-height: 70vh;\n  overflow-y: auto;\n}\n</style>";
    }
}
