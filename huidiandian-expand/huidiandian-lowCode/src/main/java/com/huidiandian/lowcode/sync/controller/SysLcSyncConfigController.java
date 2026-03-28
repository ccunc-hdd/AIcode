package com.huidiandian.lowcode.sync.controller;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.lowcode.sync.domain.SysLcSyncConfig;
import com.huidiandian.lowcode.sync.service.ISysLcSyncConfigService;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.alibaba.fastjson2.JSONArray;
import com.huidiandian.common.utils.http.HttpUtils;
import com.huidiandian.common.utils.StringUtils;
import java.util.concurrent.CompletableFuture;

/**
 * 数据同步配置控制器
 * 
 * @author huidiandian
 */
@RestController
@RequestMapping("/lowCode/sync/config")
public class SysLcSyncConfigController extends BaseController
{
    @Autowired
    private ISysLcSyncConfigService sysLcSyncConfigService;

    @Autowired
    private com.huidiandian.lowcode.service.ITableManagerService tableManagerService;

    /**
     * 获取数据库表列信息
     */
    @GetMapping("/columns/{tableName}")
    public AjaxResult getColumns(@PathVariable("tableName") String tableName)
    {
        return AjaxResult.success(tableManagerService.getTableColumns(tableName));
    }

    /**
     * 查询列表
     */
    @PreAuthorize("@ss.hasPermi('lowCode:sync:list')")
    @GetMapping("/list")
    public AjaxResult list(SysLcSyncConfig config, @RequestParam(defaultValue = "1") int pageNum, @RequestParam(defaultValue = "10") int pageSize)
    {
        PageHelper.startPage(pageNum, pageSize);
        List<SysLcSyncConfig> list = sysLcSyncConfigService.selectSysLcSyncConfigList(config);
        return AjaxResult.success(new PageInfo<>(list));
    }

    /**
     * 获取详细信息
     */
    @PreAuthorize("@ss.hasPermi('lowCode:sync:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return AjaxResult.success(sysLcSyncConfigService.selectSysLcSyncConfigById(id));
    }

    /**
     * 新增
     */
    @PreAuthorize("@ss.hasPermi('lowCode:sync:add')")
    @Log(title = "数据同步配置", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody SysLcSyncConfig config)
    {
        config.setCreateBy(getUsername());
        return toAjax(sysLcSyncConfigService.insertSysLcSyncConfig(config));
    }

    /**
     * 修改
     */
    @PreAuthorize("@ss.hasPermi('lowCode:sync:edit')")
    @Log(title = "数据同步配置", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody SysLcSyncConfig config)
    {
        config.setUpdateBy(getUsername());
        return toAjax(sysLcSyncConfigService.updateSysLcSyncConfig(config));
    }

    /**
     * 删除
     */
    @PreAuthorize("@ss.hasPermi('lowCode:sync:remove')")
    @Log(title = "数据同步配置", businessType = BusinessType.DELETE)
	@DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(sysLcSyncConfigService.deleteSysLcSyncConfigByIds(ids));
    }

    /**
     * 执行同步
     */
    @PreAuthorize("@ss.hasPermi('lowCode:sync:execute')")
    @Log(title = "执行同步任务", businessType = BusinessType.OTHER)
    @PostMapping("/execute/{id}")
    public AjaxResult execute(@PathVariable Long id)
    {
        // 移交异步处理，防止大数据量同步时前端接口超时
        CompletableFuture.runAsync(() -> {
            try {
                sysLcSyncConfigService.executeSync(id);
            } catch (Exception e) {
                logger.error("异步执行同步任务失败, id: {}", id, e);
            }
        });
        return success("同步任务已在后台启动");
    }

    /**
     * 获取源数据字段
     */
    @PostMapping("/fetchSourceFields")
    public AjaxResult fetchSourceFields(@RequestBody SysLcSyncConfig config) {
        if ("api".equalsIgnoreCase(config.getSourceType())) {
            return fetchApiFields(config.getSourceConfig());
        } else if ("database".equalsIgnoreCase(config.getSourceType())) {
            return fetchDbFields(config.getSourceConfig());
        }
        return AjaxResult.error("不支持的源类型");
    }

    private AjaxResult fetchApiFields(String sourceConfigJson) {
        try {
            JSONObject sourceConfig = JSON.parseObject(sourceConfigJson);
            String url = sourceConfig.getString("url");
            String method = sourceConfig.getString("method");
            String params = sourceConfig.getString("params");
            String dataPath = sourceConfig.getString("dataPath");

            String response;
            if ("POST".equalsIgnoreCase(method)) {
                response = HttpUtils.sendPost(url, params);
            } else {
                response = HttpUtils.sendGet(url, params);
            }

            if (StringUtils.isEmpty(response)) {
                return AjaxResult.error("API 响应为空");
            }

            JSONObject jsonObject = JSON.parseObject(response);
            Object data = jsonObject;
            
            if (StringUtils.isNotEmpty(dataPath)) {
                String[] paths = dataPath.split("\\.");
                for (String path : paths) {
                    if (data instanceof JSONObject) {
                        data = ((JSONObject) data).get(path);
                    }
                }
            }

            if (data instanceof JSONArray) {
                JSONArray array = (JSONArray) data;
                if (!array.isEmpty() && array.get(0) instanceof JSONObject) {
                    return AjaxResult.success(((JSONObject) array.get(0)).keySet());
                }
            } else if (data instanceof JSONObject) {
                return AjaxResult.success(((JSONObject) data).keySet());
            }

            return AjaxResult.error("无法解析 API 响应中的字段列表");
        } catch (Exception e) {
            return AjaxResult.error("抓取 API 字段失败: " + e.getMessage());
        }
    }

    private AjaxResult fetchDbFields(String sourceConfigJson) {
        // 先提供简单的占位，待后续完善数据库连接池工具类后补充
        return AjaxResult.error("数据库源分析暂未开启");
    }

}
