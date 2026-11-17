package com.huidiandian.lowcode.controller;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.lowcode.service.ISysLcImpactService;

/**
 * 低代码引用查询 Controller。
 */
@RestController
@RequestMapping("/lowcode/impact")
public class SysLcImpactController extends BaseController {
    @Autowired
    private ISysLcImpactService impactService;

    /**
     * 查询单个对象的直接与间接引用。
     */
    @PreAuthorize("@ss.hasPermi('lowcode:dataService:query')")
    @GetMapping
    public AjaxResult query(@RequestParam("type") String type, @RequestParam("key") String key,
            @RequestParam(value = "depth", defaultValue = "2") Integer depth) {
        return AjaxResult.success(impactService.query(type, key, depth));
    }

    /**
     * 批量查询，或兼容单个根对象的 JSON 查询。
     */
    @PreAuthorize("@ss.hasPermi('lowcode:dataService:query')")
    @PostMapping
    public AjaxResult queryBatch(@RequestBody Map<String, Object> body) {
        Integer depth = body.get("depth") == null ? 2 : Integer.valueOf(String.valueOf(body.get("depth")));
        Object roots = body.get("roots");
        if (roots instanceof List<?> rootList && !rootList.isEmpty()) {
            List<Map<String, String>> queries = new ArrayList<>();
            for (Object item : rootList) {
                if (item instanceof Map<?, ?> root) {
                    Map<String, String> query = new LinkedHashMap<>();
                    query.put("type", root.get("type") == null ? null : String.valueOf(root.get("type")));
                    query.put("key", root.get("key") == null ? null : String.valueOf(root.get("key")));
                    queries.add(query);
                }
            }
            return AjaxResult.success(impactService.queryBatch(queries, depth));
        }
        String type = body.get("type") == null ? null : String.valueOf(body.get("type"));
        String key = body.get("key") == null ? null : String.valueOf(body.get("key"));
        return AjaxResult.success(impactService.query(type, key, depth));
    }

    /**
     * 全量重建当前应用库的引用索引。
     */
    @PreAuthorize("@ss.hasPermi('lowcode:dataService:edit')")
    @Log(title = "低代码引用索引", businessType = BusinessType.UPDATE)
    @PostMapping("/rebuild")
    public AjaxResult rebuild() {
        return AjaxResult.success(impactService.rebuildAll());
    }
}
