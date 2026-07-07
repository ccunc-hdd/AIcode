package com.huidiandian.lowcode.controller;

import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.lowcode.service.ISysLcDataService;
import com.huidiandian.common.annotation.Anonymous;
import org.springframework.web.bind.annotation.*;
import org.springframework.beans.factory.annotation.Autowired;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.mapper.SysLcModelTableMapper;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.annotation.RateLimiter;
import com.huidiandian.common.enums.LimitType;
import com.huidiandian.common.core.page.TableDataInfo;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.multipart.MultipartFile;
import java.util.*;
import com.huidiandian.lowcode.service.ISysLcModelRoleService;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.huidiandian.lowcode.domain.vo.SysLcModelColumnSimpleVo;
import com.huidiandian.lowcode.domain.vo.SysLcRelateFieldVo;
import com.huidiandian.lowcode.domain.vo.SysLcRelatedFieldConfigVo;
import com.huidiandian.common.utils.SecurityUtils;


/**
 * 低代码动态数据表通用 API 控制器
 */
@RateLimiter(time = 60, count = 120, limitType = LimitType.IP)
@RestController
@RequestMapping("/lowCode/data")
public class SysLcDataController extends BaseController {

    @Autowired
    private ISysLcDataService sysLcDataService;

    @Autowired
    private SysLcModelTableMapper sysLcModelTableMapper;

    @Autowired
    private ISysLcModelRoleService sysLcModelRoleService;

    @Autowired
    private ISysLcModelService sysLcModelService;

    /**
     * 校验模型是否存在
     */
    private SysLcModelTable checkModel(String tableName) {
        SysLcModelTable table = sysLcModelTableMapper.selectByTableName(tableName);
        if (table == null) {
            throw new RuntimeException("模型不存在");
        }
        return table;
    }

    /**
     * 查询动态数据列表 (分页)
     */
    @Anonymous
    @GetMapping("/{tableName}/list")
    public TableDataInfo list(@PathVariable("tableName") String tableName,
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize,
            @RequestParam Map<String, Object> queryParams) {

        if (tableName.contains(",")) {
            return sysLcDataService.selectMultiList(tableName, queryParams);
        }

        checkModel(tableName);
        return sysLcDataService.selectList(tableName, queryParams);
    }

    /**
     * 专门为相关字段弹窗提供的查询接口，用于拼接查询参数
     */
    @Anonymous
    @GetMapping("/{tableName}/relateList")
    public TableDataInfo relateList(@PathVariable("tableName") String tableName,
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize,
            @RequestParam Map<String, Object> queryParams) {

        String relateSearch = (String) queryParams.get("relate_search");
        if (StringUtils.isNotEmpty(relateSearch)) {
            // 解析 key=value,key2=value2 格式
            String[] conditions = relateSearch.split(",");
            for (String condition : conditions) {
                if (condition.contains("=")) {
                    String[] kv = condition.split("=", 2);
                    queryParams.put(kv[0].trim(), kv[1].trim());
                }
            }
            // 移除 relate_search 防止成为多余的 SQL 字段查询
            queryParams.remove("relate_search");
        }

        if (tableName.contains(",")) {
            return sysLcDataService.selectMultiList(tableName, queryParams);
        }
        checkModel(tableName);

        return sysLcDataService.selectList(tableName, queryParams);
    }

    /**
     * 获取详细信息
     */
    @Anonymous
    @GetMapping(value = "/{tableName}/{id}")
    public AjaxResult getInfo(@PathVariable("tableName") String tableName, @PathVariable("id") Long id) {
        checkModel(tableName);
        return AjaxResult.success(sysLcDataService.selectById(tableName, id));
    }

    /**
     * 根据 params 条件获取详细信息
     */
    @Anonymous
    @GetMapping(value = "/{tableName}/getInfoByParams")
    public AjaxResult getInfoByParams(@PathVariable("tableName") String tableName,
            @RequestParam Map<String, Object> queryParams) {
        checkModel(tableName);
        return AjaxResult.success(sysLcDataService.selectOne(tableName, queryParams));
    }

    /**
     * 保存或修改动态数据 (通用 POST/PUT 接口，不强制使用 PutMapping)
     */
    @Log(title = "动态数据保存", businessType = BusinessType.INSERT)
    @RequestMapping(value = "/{tableName}", method = {RequestMethod.POST, RequestMethod.PUT})
    public AjaxResult saveOrUpdate(@PathVariable("tableName") String tableName,
            @RequestBody Map<String, Object> data) {
        checkModel(tableName);
        
        // 尝试从 RequestBody 中提取主键 ID
        Object idObj = data.get("id");
        if (idObj == null) {
            idObj = data.get("Id"); // 兼容大驼峰
        }
        
        if (idObj == null || StringUtils.isEmpty(String.valueOf(idObj)) || "null".equalsIgnoreCase(String.valueOf(idObj).trim())) {
            return AjaxResult.success(sysLcDataService.insertData(tableName, data));
        }
        
        Long id;
        try {
            id = Long.valueOf(String.valueOf(idObj));
        } catch (Exception e) {
            return AjaxResult.error("主键 id 格式非法");
        }
        
        return AjaxResult.success(sysLcDataService.updateData(tableName, id, data));
    }

    /**
     * 批量新增动态数据
     */
    @Log(title = "动态数据批量录入", businessType = BusinessType.INSERT)
    @PostMapping("/{tableName}/batch")
    public AjaxResult addBatch(@PathVariable("tableName") String tableName,
            @RequestBody List<Map<String, Object>> dataList) {
        checkModel(tableName);
        return AjaxResult.success(sysLcDataService.insertDataBatch(tableName, dataList));
    }

    /**
     * 修改动态数据
     */
    @Log(title = "动态数据修改", businessType = BusinessType.UPDATE)
    @PutMapping("/{tableName}/{id}")
    public AjaxResult edit(@PathVariable("tableName") String tableName, @PathVariable("id") Long id,
            @RequestBody Map<String, Object> data) {
        checkModel(tableName);
        return AjaxResult.success(sysLcDataService.updateData(tableName, id, data));
    }


    /**
     * 批量修改动态数据
     */
    @Log(title = "动态数据批量修改", businessType = BusinessType.UPDATE)
    @PutMapping("/{tableName}/batch")
    public AjaxResult editBatch(@PathVariable("tableName") String tableName,
            @RequestBody List<Map<String, Object>> dataList) {
        checkModel(tableName);
        return AjaxResult.success(sysLcDataService.updateDataBatch(tableName, dataList));
    }

    /**
     * 删除动态数据 (逻辑删除)
     */
    @Log(title = "动态数据删除", businessType = BusinessType.DELETE)
    @DeleteMapping("/{tableName}/{ids}")
    public AjaxResult remove(@PathVariable("tableName") String tableName, @PathVariable List<Long> ids) {
        checkModel(tableName);
        return AjaxResult.success(sysLcDataService.deleteDataByIds(tableName, ids));
    }

    /**
     * 批量删除动态数据
     */
    @Log(title = "动态数据批量删除", businessType = BusinessType.DELETE)
    @PostMapping("/{tableName}/batchDelete")
    public AjaxResult removeBatch(@PathVariable("tableName") String tableName, @RequestBody List<Long> ids) {
        checkModel(tableName);
        return AjaxResult.success(sysLcDataService.deleteDataByIds(tableName, ids));
    }

    /**
     * 导出动态数据
     */
    @Anonymous
    @GetMapping("/{tableName}/export")
    public void export(@PathVariable("tableName") String tableName, @RequestParam Map<String, Object> queryParams,
            HttpServletResponse response) {
        sysLcDataService.exportData(tableName, queryParams, response);
    }

    /**
     * 下载导入模板（仅表头）
     */
    @Anonymous
    @GetMapping("/{tableName}/importTemplate")
    public void importTemplate(@PathVariable("tableName") String tableName, HttpServletResponse response) {
        checkModel(tableName);
        sysLcDataService.importTemplate(tableName, response);
    }

    /**
     * 导入动态数据
     */
    @Log(title = "动态数据导入", businessType = BusinessType.IMPORT)
    @PostMapping("/{tableName}/import")
    public AjaxResult importData(@PathVariable("tableName") String tableName, MultipartFile file) {
        return sysLcDataService.importData(tableName, file);
    }

    /**
     * 获取当前表有权限访问的相关字段列表（专为 LcRelateFormList 组件提供，内含越权校验和子表列定义装配）
     */
    @Anonymous
    @GetMapping("/{tableName}/relate-fields")
    public AjaxResult getRelateFields(@PathVariable("tableName") String tableName) {
        checkModel(tableName);
        
        List<SysLcModelColumnSimpleVo> allColumns = sysLcModelService.selectBusinessColumnSimpleList(tableName);
        if (allColumns == null || allColumns.isEmpty()) {
            return AjaxResult.success(new ArrayList<>());
        }
        
        List<SysLcRelateFieldVo> relateFields = new ArrayList<>();
        boolean isAdmin = SecurityUtils.isDataAdmin();
        
        for (SysLcModelColumnSimpleVo col : allColumns) {
            // 过滤：仅当 componentType 为 input-relate 且 relate 字段不为空，且 isDetail = 1 时处理
            if ("input-relate".equals(col.getComponentType()) 
                    && StringUtils.isNotEmpty(col.getRelate()) 
                    && col.getIsDetail() != null 
                    && col.getIsDetail() == 1) {
                
                String relateTable = col.getRelate();
                SysLcModelTable subTable = sysLcModelTableMapper.selectByTableName(relateTable);
                
                // 子表元数据不存在，则忽略此字段配置
                if (subTable == null) {
                    continue;
                }
                
                // 越权防御：非超级管理员需判定当前用户对关联子表是否有 view (查看) 权限
                if (!isAdmin) {
                    boolean hasPermission = sysLcModelRoleService.hasModelPermission(subTable.getId(), "view");
                    if (!hasPermission) {
                        continue;
                    }
                }
                
                // 构建返回的 Vo 对象
                SysLcRelateFieldVo vo = new SysLcRelateFieldVo(col);
                
                // 动态获取子表的字段列表定义并挂载
                List<SysLcModelColumnSimpleVo> subColumns = sysLcModelService.selectBusinessColumnSimpleList(relateTable);
                vo.setSubColumns(subColumns != null ? subColumns : new ArrayList<>());
                
                // 加载该关联列自身的详细配置（包含 dialogType, selectLimit, searchColumns, listColumns 等）
                SysLcRelatedFieldConfigVo fieldConfig = sysLcModelService.getRelatedFieldConfig(tableName, col.getColumnName());
                vo.setFieldConfig(fieldConfig);
                
                relateFields.add(vo);
            }
        }
        
        return AjaxResult.success(relateFields);
    }

    /**
     * 查询关联主表的相关字段（input-relate）中间表关联关系
     */
    @Anonymous
    @GetMapping("/{tableName}/{id}/relations/{columnName}")
    public AjaxResult getRelations(@PathVariable("tableName") String tableName,
                                   @PathVariable("id") Long id,
                                   @PathVariable("columnName") String columnName) {
        checkModel(tableName);
        return AjaxResult.success(sysLcDataService.selectRelations(tableName, id, columnName));
    }

    /**
     * 批量查询关联主表的相关字段（input-relate）中间表关联关系
     */
    @Anonymous
    @GetMapping("/{tableName}/{id}/relations/batch")
    public AjaxResult getRelationsBatch(@PathVariable("tableName") String tableName,
                                        @PathVariable("id") Long id,
                                        @RequestParam("fieldNames") List<String> fieldNames) {
        checkModel(tableName);
        return AjaxResult.success(sysLcDataService.selectRelationsBatch(tableName, id, fieldNames));
    }

    /**
     * 绑定主表与子表关联关系
     */
    @Log(title = "低代码关联绑定", businessType = BusinessType.INSERT)
    @PostMapping("/relations/bind")
    public AjaxResult bindRelations(@RequestBody RelationBindRequest request) {
        if (request == null) {
            return AjaxResult.error("请求参数不能为空");
        }
        checkModel(request.getMainTable());
        checkModel(request.getRelateTable());
        sysLcDataService.bindRelations(request.getMainTable(), request.getMainId(), 
                request.getFieldName(), request.getRelateTable(), request.getRelateIds());
        return AjaxResult.success("绑定成功");
    }

    /**
     * 解除主表与子表关联关系
     */
    @Log(title = "低代码关联解绑", businessType = BusinessType.DELETE)
    @PostMapping("/relations/unbind")
    public AjaxResult unbindRelations(@RequestBody RelationBindRequest request) {
        if (request == null) {
            return AjaxResult.error("请求参数不能为空");
        }
        checkModel(request.getMainTable());
        checkModel(request.getRelateTable());
        sysLcDataService.unbindRelations(request.getMainTable(), request.getMainId(), 
                request.getFieldName(), request.getRelateTable(), request.getRelateIds());
        return AjaxResult.success("解绑成功");
    }

    /**
     * 关系绑定请求体DTO，符合阿里巴巴 Java 开发规范
     */
    public static class RelationBindRequest {
        private String mainTable;
        private Long mainId;
        private String fieldName;
        private String relateTable;
        private List<Long> relateIds;

        public String getMainTable() {
            return mainTable;
        }

        public void setMainTable(String mainTable) {
            this.mainTable = mainTable;
        }

        public Long getMainId() {
            return mainId;
        }

        public void setMainId(Long mainId) {
            this.mainId = mainId;
        }

        public String getFieldName() {
            return fieldName;
        }

        public void setFieldName(String fieldName) {
            this.fieldName = fieldName;
        }

        public String getRelateTable() {
            return relateTable;
        }

        public void setRelateTable(String relateTable) {
            this.relateTable = relateTable;
        }

        public List<Long> getRelateIds() {
            return relateIds;
        }

        public void setRelateIds(List<Long> relateIds) {
            this.relateIds = relateIds;
        }
    }
}
