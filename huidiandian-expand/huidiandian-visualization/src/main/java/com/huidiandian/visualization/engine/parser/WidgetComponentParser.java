package com.huidiandian.visualization.engine.parser;

import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.visualization.domain.vo.ModelFieldVO;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

/**
 * 静态辅助与展示类控件解析器（按钮、分割线、警告框、步骤条、指标卡等）
 *
 * @author huidiandian
 * @date 2026-11-20
 */
@Component
public class WidgetComponentParser implements IComponentParser {

    private static final List<String> WIDGET_TYPES = Arrays.asList(
            "button", "buttons", "divider", "alert", "steps", "timeline",
            "matrix", "badge", "breadcrumb", "image", "carousel", "explain",
            "audit", "task", "rule", "spaceresource", "timeresource"
    );

    @Override
    public boolean supports(String displayType) {
        return displayType != null && WIDGET_TYPES.contains(displayType.toLowerCase());
    }

    @Override
    public String parseToHtml(JSONObject item, StringBuilder jsCode, JSONObject config, List<ModelFieldVO> columns) {
        String displayType = item.getString("displayType");
        if (StringUtils.isEmpty(displayType)) {
            return "";
        }
        int span = item.getIntValue("span", 0);
        int w = item.getIntValue("w", 12);
        if (span <= 0) {
            span = (w > 0 && w <= 24) ? w : 12;
        }
        JSONObject props = item.getJSONObject("props");
        String nameDisplay = item.getString("nameDisplay");

        StringBuilder sb = new StringBuilder();
        int h = item.getIntValue("h", 0);
        boolean isCustomHeight = item.getBooleanValue("isCustomHeight", false);
        String extraHeightStyle = (isCustomHeight && h > 0) ? (" min-height: " + (h * 40) + "px;") : "";
        sb.append("<el-col :span=\"").append(span).append("\" class=\"col-").append(w)
          .append("\" style=\"margin-bottom: 12px;").append(extraHeightStyle).append("\">\n");

        switch (displayType.toLowerCase()) {
            case "button", "buttons" -> {
                String align = props != null && props.getString("align") != null ? props.getString("align") : "flex-start";
                String gap = props != null && props.getString("gap") != null ? props.getString("gap") : "10px";
                com.alibaba.fastjson2.JSONArray btnList = props != null ? props.getJSONArray("btnList") : null;

                String defaultTable = "lc_annual_plan_pl";
                if (config != null) {
                    if (StringUtils.isNotEmpty(config.getString("tableName"))) {
                        defaultTable = config.getString("tableName");
                    } else {
                        JSONObject formConf = config.getJSONObject("formConf");
                        if (formConf != null && StringUtils.isNotEmpty(formConf.getString("targetTable"))) {
                            defaultTable = formConf.getString("targetTable");
                        }
                    }
                }

                sb.append("  <div class=\"widget-buttons\" style=\"display: flex; gap: ").append(gap)
                  .append("; justify-content: ").append(align).append("; flex-wrap: wrap; align-items: center;\">\n");

                if (btnList != null && !btnList.isEmpty()) {
                    for (int bi = 0; bi < btnList.size(); bi++) {
                        JSONObject btn = btnList.getJSONObject(bi);
                        if (btn == null) {
                            continue;
                        }
                        String text = btn.getString("text");
                        if (StringUtils.isEmpty(text)) {
                            text = "按钮" + (bi + 1);
                        }
                        String type = btn.getString("type");
                        String icon = btn.getString("icon");
                        String action = btn.getString("action");
                        boolean plain = btn.getBooleanValue("plain", false);
                        boolean round = btn.getBooleanValue("round", false);

                        sb.append("    <el-button");
                        if (StringUtils.isNotEmpty(type) && !"default".equalsIgnoreCase(type)) {
                            sb.append(" type=\"").append(type).append("\"");
                        }
                        if (plain) {
                            sb.append(" plain");
                        }
                        if (round) {
                            sb.append(" round");
                        }
                        if (StringUtils.isNotEmpty(icon)) {
                            sb.append(" icon=\"").append(icon).append("\"");
                        }

                        if ("submit".equalsIgnoreCase(action)) {
                            sb.append(" @click=\"handleSubmitForm\"");
                            // 生成真实提交/保存逻辑
                            if (jsCode != null && !jsCode.toString().contains("function handleSubmitForm")) {
                                String targetTable = btn.getString("submitTargetTable");
                                if (StringUtils.isEmpty(targetTable)) {
                                    targetTable = defaultTable;
                                }
                                String successAction = btn.getString("submitSuccessAction");
                                boolean validate = btn.getBooleanValue("validateBeforeSubmit", true);

                                String customSubmitUrl = btn.getString("submitUrl");
                                String resolvedUrl;
                                if (StringUtils.isNotEmpty(customSubmitUrl)) {
                                    resolvedUrl = customSubmitUrl.trim();
                                } else if (targetTable.startsWith("/")) {
                                    resolvedUrl = targetTable;
                                } else {
                                    resolvedUrl = "/lowCode/data/" + targetTable;
                                }

                                jsCode.append("// 【提交/保存】表单业务处理逻辑\n")
                                      .append("const submitting = ref(false);\n")
                                      .append("async function handleSubmitForm() {\n")
                                      .append("  if (!elFormRef.value) return;\n");
                                if (validate) {
                                    jsCode.append("  await elFormRef.value.validate(async (valid) => {\n")
                                          .append("    if (!valid) return;\n")
                                          .append("    submitting.value = true;\n")
                                          .append("    try {\n")
                                          .append("      const targetUrl = '").append(resolvedUrl).append("';\n")
                                          .append("      const res = await request({\n")
                                          .append("        url: targetUrl,\n")
                                          .append("        method: 'post',\n")
                                          .append("        data: formData\n")
                                          .append("      });\n")
                                          .append("      if (res.code === 200 || res.code === 0) {\n")
                                          .append("        ElMessage.success('数据保存成功');\n");
                                    if ("reset".equalsIgnoreCase(successAction)) {
                                        jsCode.append("        elFormRef.value.resetFields();\n");
                                    } else if ("back".equalsIgnoreCase(successAction)) {
                                        jsCode.append("        router.back();\n");
                                    }
                                    jsCode.append("      } else {\n")
                                          .append("        ElMessage.error(res.msg || '保存失败');\n")
                                          .append("      }\n")
                                          .append("    } catch (e) {\n")
                                          .append("      console.error('提交失败:', e);\n")
                                          .append("      ElMessage.error('提交处理异常，请检查网络或配置');\n")
                                          .append("    } finally {\n")
                                          .append("      submitting.value = false;\n")
                                          .append("    }\n")
                                          .append("  });\n")
                                          .append("}\n\n");
                                } else {
                                    jsCode.append("  submitting.value = true;\n")
                                          .append("  try {\n")
                                          .append("    const targetUrl = '").append(resolvedUrl).append("';\n")
                                          .append("    const res = await request({ url: targetUrl, method: 'post', data: formData });\n")
                                          .append("    if (res.code === 200 || res.code === 0) {\n")
                                          .append("      ElMessage.success('数据保存成功');\n");
                                    if ("reset".equalsIgnoreCase(successAction)) {
                                        jsCode.append("      elFormRef.value.resetFields();\n");
                                    } else if ("back".equalsIgnoreCase(successAction)) {
                                        jsCode.append("      router.back();\n");
                                    }
                                    jsCode.append("    } else { ElMessage.error(res.msg || '保存失败'); }\n")
                                          .append("  } catch (e) { ElMessage.error('提交处理异常'); } finally { submitting.value = false; }\n")
                                          .append("}\n\n");
                                }
                            }
                        } else if ("reset".equalsIgnoreCase(action)) {
                            sb.append(" @click=\"handleResetForm\"");
                            if (jsCode != null && !jsCode.toString().contains("function handleResetForm")) {
                                boolean needConfirm = btn.getBooleanValue("needConfirm", false);
                                jsCode.append("// 【重置表单】操作逻辑\n")
                                      .append("function handleResetForm() {\n");
                                if (needConfirm) {
                                    jsCode.append("  ElMessageBox.confirm('确定要清空并重置当前表单所有填写内容吗？', '重置确认', {\n")
                                          .append("    confirmButtonText: '确定重置',\n")
                                          .append("    cancelButtonText: '取消',\n")
                                          .append("    type: 'warning'\n")
                                          .append("  }).then(() => {\n")
                                          .append("    if (elFormRef.value) { elFormRef.value.resetFields(); }\n")
                                          .append("    ElMessage.info('表单已重置');\n")
                                          .append("  }).catch(() => {});\n");
                                } else {
                                    jsCode.append("  if (elFormRef.value) {\n")
                                          .append("    elFormRef.value.resetFields();\n")
                                          .append("    ElMessage.info('表单已重置');\n")
                                          .append("  }\n");
                                }
                                jsCode.append("}\n\n");
                            }
                        } else if ("search".equalsIgnoreCase(action) || "query".equalsIgnoreCase(action)) {
                            String methodSearch = "handleSearchQuery_" + bi;
                            sb.append(" @click=\"").append(methodSearch).append("\"");
                            if (jsCode != null && !jsCode.toString().contains("function " + methodSearch)) {
                                String targetListId = btn.getString("targetListId");
                                String rVar = StringUtils.isNotEmpty(targetListId)
                                        ? "dataListRef_" + targetListId.replaceAll("[^a-zA-Z0-9_]", "_")
                                        : "dataListRef_c_datalist_table";
                                jsCode.append("// 按钮 [").append(text).append("] 【查询】操作逻辑\n")
                                      .append("async function ").append(methodSearch).append("() {\n")
                                      .append("  const query = {};\n")
                                      .append("  Object.keys(formData).forEach(k => {\n")
                                      .append("    if (formData[k] !== undefined && formData[k] !== null && formData[k] !== '') {\n")
                                      .append("      query[k] = formData[k];\n")
                                      .append("    }\n")
                                      .append("  });\n");
                                if (StringUtils.isNotEmpty(targetListId)) {
                                    String pVar = "dataListParams_" + targetListId.replaceAll("[^a-zA-Z0-9_]", "_");
                                    jsCode.append("  ").append(pVar).append(".value = { ...query };\n");
                                } else {
                                    jsCode.append("  if (typeof dataListParams_c_datalist_table !== 'undefined') {\n")
                                          .append("    dataListParams_c_datalist_table.value = { ...query };\n")
                                          .append("  }\n");
                                }
                                jsCode.append("  await nextTick();\n")
                                      .append("  if (typeof ").append(rVar).append(" !== 'undefined' && ").append(rVar).append(".value) {\n")
                                      .append("    ").append(rVar).append(".value.refresh();\n")
                                      .append("  }\n")
                                      .append("  ElMessage.success('已执行查询筛选');\n")
                                      .append("}\n\n");
                            }
                        } else if ("resetquery".equalsIgnoreCase(action) || "resetsearch".equalsIgnoreCase(action)) {
                            String methodResetQuery = "handleResetQuery_" + bi;
                            sb.append(" @click=\"").append(methodResetQuery).append("\"");
                            if (jsCode != null && !jsCode.toString().contains("function " + methodResetQuery)) {
                                String targetListId = btn.getString("targetListId");
                                String rVar = StringUtils.isNotEmpty(targetListId)
                                        ? "dataListRef_" + targetListId.replaceAll("[^a-zA-Z0-9_]", "_")
                                        : "dataListRef_c_datalist_table";
                                jsCode.append("// 按钮 [").append(text).append("] 【重置查询】操作逻辑\n")
                                      .append("async function ").append(methodResetQuery).append("() {\n")
                                      .append("  Object.keys(formData).forEach(k => { formData[k] = ''; });\n");
                                if (StringUtils.isNotEmpty(targetListId)) {
                                    String pVar = "dataListParams_" + targetListId.replaceAll("[^a-zA-Z0-9_]", "_");
                                    jsCode.append("  ").append(pVar).append(".value = {};\n");
                                } else {
                                    jsCode.append("  if (typeof dataListParams_c_datalist_table !== 'undefined') {\n")
                                          .append("    dataListParams_c_datalist_table.value = {};\n")
                                          .append("  }\n");
                                }
                                jsCode.append("  await nextTick();\n")
                                      .append("  if (typeof ").append(rVar).append(" !== 'undefined' && ").append(rVar).append(".value) {\n")
                                      .append("    ").append(rVar).append(".value.refresh();\n")
                                      .append("  }\n")
                                      .append("  ElMessage.info('查询条件已重置');\n")
                                      .append("}\n\n");
                            }
                        } else if ("custom".equalsIgnoreCase(action)) {
                            String methodCustom = "handleCustomAction_" + bi;
                            sb.append(" @click=\"").append(methodCustom).append("\"");
                            String customScript = btn.getString("customScript");
                            if (StringUtils.isEmpty(customScript)) {
                                customScript = "console.log('执行按钮 [" + text + "] 自定义动作', formData);\nElMessage.success('操作已执行');";
                            }
                            if (jsCode != null && !jsCode.toString().contains("function " + methodCustom)) {
                                jsCode.append("// 按钮 [").append(text).append("] 自定义脚本动作\n")
                                      .append("function ").append(methodCustom).append("() {\n")
                                      .append("  ").append(customScript.replace("\n", "\n  ")).append("\n")
                                      .append("}\n\n");
                            }
                        } else if ("link".equalsIgnoreCase(action)) {
                            String methodLink = "handleLinkAction_" + bi;
                            sb.append(" @click=\"").append(methodLink).append("\"");
                            String linkUrl = btn.getString("linkUrl");
                            if (StringUtils.isEmpty(linkUrl)) {
                                linkUrl = "/";
                            }
                            String linkTarget = btn.getString("linkTarget");
                            boolean withParams = btn.getBooleanValue("linkWithParams", false);
                            if (jsCode != null && !jsCode.toString().contains("function " + methodLink)) {
                                jsCode.append("// 按钮 [").append(text).append("] 链接跳转动作\n")
                                      .append("function ").append(methodLink).append("() {\n");
                                if (withParams) {
                                    jsCode.append("  const query = new URLSearchParams(Object.entries(formData).filter(([_, v]) => v != null && v !== '')).toString();\n")
                                          .append("  const finalUrl = '").append(linkUrl).append("'.includes('?') ? '").append(linkUrl).append("&' + query : '").append(linkUrl).append("?' + query;\n");
                                    if ("_blank".equalsIgnoreCase(linkTarget)) {
                                        jsCode.append("  window.open(finalUrl, '_blank');\n");
                                    } else {
                                        jsCode.append("  router.push(finalUrl);\n");
                                    }
                                } else {
                                    if ("_blank".equalsIgnoreCase(linkTarget)) {
                                        jsCode.append("  window.open('").append(linkUrl).append("', '_blank');\n");
                                    } else {
                                        jsCode.append("  router.push('").append(linkUrl).append("');\n");
                                    }
                                }
                                jsCode.append("}\n\n");
                            }
                        }
                        sb.append(">").append(text).append("</el-button>\n");
                    }
                } else {
                    String btnText = props != null && props.getString("text") != null ? props.getString("text") : (StringUtils.isNotEmpty(nameDisplay) ? nameDisplay : "提交申报计划");
                    sb.append("    <el-button type=\"primary\" icon=\"Check\" @click=\"handleSubmitForm\">").append(btnText).append("</el-button>\n");
                    sb.append("    <el-button icon=\"Refresh\" @click=\"handleResetForm\">重置</el-button>\n");
                }
                sb.append("  </div>\n");
            }
            case "divider" -> {
                String divTitle = props != null && props.getString("title") != null ? props.getString("title") : nameDisplay;
                sb.append("  <el-divider content-position=\"left\"><span style=\"font-weight:600;color:#334155;\">").append(divTitle != null ? divTitle : "").append("</span></el-divider>\n");
            }
            case "alert" -> {
                String alertTitle = props != null && StringUtils.isNotEmpty(props.getString("title")) ? props.getString("title") : (StringUtils.isNotEmpty(nameDisplay) ? nameDisplay : "操作提示");
                String alertType = props != null && props.getString("type") != null ? props.getString("type") : "info";
                String alertDesc = props != null && props.getString("description") != null ? props.getString("description") : "";
                sb.append("  <el-alert title=\"").append(alertTitle).append("\" type=\"").append(alertType).append("\"");
                if (StringUtils.isNotEmpty(alertDesc)) {
                    sb.append(" description=\"").append(alertDesc).append("\"");
                }
                sb.append(" show-icon />\n");
            }
            case "image" -> sb.append("  <div class=\"widget-image\"><el-image src=\"").append(item.getString("defaultValue")).append("\" fit=\"cover\" style=\"width:100%;height:100%;border-radius:6px;\" /></div>\n");
            case "matrix" -> {
                String title = props != null && props.getString("title") != null ? props.getString("title") : (StringUtils.isNotEmpty(nameDisplay) ? nameDisplay : "核心指标");
                Object val = props != null && props.get("value") != null ? props.get("value") : (item.get("defaultValue") != null ? item.get("defaultValue") : 128);
                String unit = props != null && props.getString("unit") != null ? props.getString("unit") : (props != null && props.getString("suffix") != null ? props.getString("suffix") : "");
                String color = props != null && props.getString("color") != null ? props.getString("color") : "#1d4ed8";
                String serviceCode = props != null ? props.getString("serviceCode") : null;
                String valueField = props != null ? props.getString("valueField") : null;
                
                com.alibaba.fastjson2.JSONObject styleObj = item.getJSONObject("style");
                String bg = "#eff6ff";
                if (props != null && StringUtils.isNotEmpty(props.getString("bgColor"))) {
                    bg = props.getString("bgColor");
                } else if (styleObj != null && StringUtils.isNotEmpty(styleObj.getString("background-color"))) {
                    bg = styleObj.getString("background-color");
                }
                String borderRadius = styleObj != null && StringUtils.isNotEmpty(styleObj.getString("border-radius")) ? styleObj.getString("border-radius") : "8px";
                String boxShadow = styleObj != null && StringUtils.isNotEmpty(styleObj.getString("box-shadow")) ? styleObj.getString("box-shadow") : "0 1px 4px rgba(0,0,0,0.05)";

                String matrixId = item.getString("i");
                if (StringUtils.isEmpty(matrixId)) {
                    matrixId = item.getString("id");
                }
                if (StringUtils.isEmpty(matrixId)) {
                    matrixId = "m_" + Math.abs(item.hashCode());
                }
                String cleanId = matrixId.replaceAll("[^a-zA-Z0-9_]", "_");

                sb.append("  <div class=\"widget-matrix-box\" style=\"background: ").append(bg)
                  .append("; border: 1px solid #e2e8f0; border-radius: ").append(borderRadius)
                  .append("; padding: 14px 18px; box-shadow: ").append(boxShadow).append(";\">\n");

                if (StringUtils.isNotEmpty(serviceCode) && jsCode != null) {
                    String statVar = "statVal_" + cleanId;
                    String fetchFunc = "fetchStat_" + cleanId;
                    String targetField = StringUtils.isNotEmpty(valueField) ? valueField.trim() : "";

                    sb.append("    <el-statistic title=\"").append(title).append("\" :value=\"").append(statVar).append("\" :value-style=\"{ color: '").append(color).append("', fontWeight: 'bold' }\">\n");

                    jsCode.append("const ").append(statVar).append(" = ref(").append(val).append(");\n");
                    jsCode.append("const ").append(fetchFunc).append(" = async () => {\n")
                          .append("  try {\n")
                          .append("    const res = await request({ url: '/api/lc/data-service/").append(serviceCode.trim()).append("', method: 'get' });\n")
                          .append("    const list = res.data || res.rows || (Array.isArray(res) ? res : []);\n")
                          .append("    if (list && list.length > 0) {\n")
                          .append("      const row = list[0];\n");
                    if (StringUtils.isNotEmpty(targetField)) {
                        jsCode.append("      if (row['").append(targetField).append("'] !== undefined) {\n")
                              .append("        ").append(statVar).append(".value = row['").append(targetField).append("'];\n")
                              .append("      } else {\n")
                              .append("        ").append(statVar).append(".value = Object.values(row)[0];\n")
                              .append("      }\n");
                    } else {
                        jsCode.append("      ").append(statVar).append(".value = Object.values(row)[0];\n");
                    }
                    jsCode.append("    }\n")
                          .append("  } catch (e) {\n")
                          .append("    console.error('加载指标统计数据异常:', e);\n")
                          .append("  }\n")
                          .append("};\n");
                    jsCode.append(fetchFunc).append("();\n\n");
                } else {
                    sb.append("    <el-statistic title=\"").append(title).append("\" :value=\"").append(val).append("\" :value-style=\"{ color: '").append(color).append("', fontWeight: 'bold' }\">\n");
                }

                if (StringUtils.isNotEmpty(unit)) {
                    sb.append("      <template #suffix><span style=\"font-size: 13px; color: #64748b; margin-left: 4px;\">").append(unit).append("</span></template>\n");
                }
                sb.append("    </el-statistic>\n");
                sb.append("  </div>\n");
            }
            case "audit", "task", "rule", "spaceresource", "timeresource" -> {
                String serviceCode = props != null ? props.getString("serviceCode") : "";
                String title = props != null && props.getString("title") != null ? props.getString("title") : (nameDisplay != null ? nameDisplay : "流程与规则视图");
                sb.append("  <div class=\"flow-widget-box\" style=\"background:#fff;border-radius:8px;padding:12px;border:1px solid #e2e8f0;box-sizing:border-box;\">\n");
                sb.append("    <designer-flow-renderer :item=\"").append(escapeAttr(item.toJSONString())).append("\" />\n");
                sb.append("  </div>\n");
            }
            default -> sb.append("  <div class=\"widget-generic\">").append(nameDisplay != null ? nameDisplay : "").append("</div>\n");
        }

        sb.append("</el-col>\n");
        return sb.toString();
    }

    private String escapeAttr(String val) {
        if (val == null) {
            return "";
        }
        return val.replace("\"", "&quot;");
    }
}
