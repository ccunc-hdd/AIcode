package com.huidiandian.visualization.engine.parser;

import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.visualization.domain.vo.ModelFieldVO;

import java.util.List;

/**
 * 组件解析与渲染策略接口
 *
 * @author huidiandian
 * @date 2026-11-20
 */
public interface IComponentParser {

    /**
     * 判断当前策略是否支持解析该组件
     *
     * @param displayType 组件 displayType
     * @return true 如果支持
     */
    boolean supports(String displayType);

    /**
     * 解析组件并生成对应的 Vue/HTML 模板片段
     *
     * @param item    组件配置 JSON 对象
     * @param jsCode  附加收集的 JS 脚本缓冲
     * @param config  页面全局配置
     * @param columns 收集的模型列引用
     * @return 生成的 HTML / Vue Template 片段
     */
    String parseToHtml(JSONObject item, StringBuilder jsCode, JSONObject config, List<ModelFieldVO> columns);
}
