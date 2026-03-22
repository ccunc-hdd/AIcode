package com.huidiandian.lowcode;

import com.huidiandian.HDDApplication;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.service.ISysLcModelService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.List;

/**
 * 字段生成测试类
 * 一键为指定的模型表生成低代码平台支持的所有 23+ 种组件类型字段。
 */
@SpringBootTest(classes = HDDApplication.class)
public class GenerateFieldsTest {

    @Autowired
    private ISysLcModelService sysLcModelService;

    @Test
    public void generateAllTypesForTable() {
        // !!! 请在此处输入需要生成字段的 tableId !!!
        Long tableId = 11L; 

        List<SysLcModelColumn> columns = new ArrayList<>();

        // 1. 基础输入类
        columns.add(createColumn(tableId, "test_input", "单行文本", "VARCHAR(255)", "input"));
        columns.add(createColumn(tableId, "test_textarea", "多行文本", "VARCHAR(1000)", "textarea"));
        columns.add(createColumn(tableId, "test_number", "数字框", "DECIMAL(10,2)", "input-number"));
        columns.add(createColumn(tableId, "test_password", "密码框", "VARCHAR(255)", "password"));
        
        // 2. 选择类
        columns.add(createColumn(tableId, "test_select", "下拉选择", "BIGINT", "select"));
        columns.add(createColumn(tableId, "test_radio", "单选框", "BIGINT", "radio"));
        columns.add(createColumn(tableId, "test_checkbox_single", "单个勾选", "INTEGER", "checkbox"));
        columns.add(createColumn(tableId, "test_checkbox_group", "复选框组", "VARCHAR(500)", "checkbox-group"));
        columns.add(createColumn(tableId, "test_switch", "开关", "INTEGER", "switch"));
        
        // 3. 高级选择类
        columns.add(createColumn(tableId, "test_cascader", "级联选择", "VARCHAR(500)", "cascader"));
        columns.add(createColumn(tableId, "test_tree_select", "树选择", "VARCHAR(500)", "tree-select"));
        columns.add(createColumn(tableId, "test_transfer", "穿梭框", "VARCHAR(2000)", "transfer"));
        
        // 4. 时间日期类
        columns.add(createColumn(tableId, "test_date", "日期选择", "DATETIME", "date-picker"));
        columns.add(createColumn(tableId, "test_time_picker", "时间选择", "VARCHAR(50)", "time-picker"));
        columns.add(createColumn(tableId, "test_time_select", "时间点选择", "VARCHAR(50)", "time-select"));
        
        // 5. 辅助配置类
        columns.add(createColumn(tableId, "test_rate", "评分", "INTEGER", "rate"));
        columns.add(createColumn(tableId, "test_slider", "滑块", "INTEGER", "slider"));
        columns.add(createColumn(tableId, "test_color", "颜色选择", "VARCHAR(50)", "color-picker"));
        
        // 6. 媒体与内容类
        columns.add(createColumn(tableId, "test_editor", "富文本编辑器", "TEXT", "editor"));
        columns.add(createColumn(tableId, "test_code", "代码编辑器", "TEXT", "code-editor"));
        columns.add(createColumn(tableId, "test_image", "图片上传", "VARCHAR(2000)", "image-upload"));
        columns.add(createColumn(tableId, "test_file", "文件上传", "VARCHAR(2000)", "upload"));
        
        // 7. 扩展类
        columns.add(createColumn(tableId, "test_city", "城市选择", "VARCHAR(255)", "city-select"));
        columns.add(createColumn(tableId, "test_map", "坐标拾取", "VARCHAR(255)", "map"));
        
        // 8. 关联类 (input-relate)
        SysLcModelColumn relateCol = createColumn(tableId, "test_relate", "相关字段(选人)", "BIGINT", "input-relate");
        relateCol.setRelate("sys_user"); 
        relateCol.setRelateType("select");
        columns.add(relateCol);

        // 顺序生成
        for (int i = 0; i < columns.size(); i++) {
            SysLcModelColumn col = columns.get(i);
            col.setSortOrder(i + 15); // 接在默认字段后面
            try {
                sysLcModelService.insertModelColumn(col);
            } catch (Exception e) {
                System.err.println("生成字段 [" + col.getColumnName() + "] 失败: " + e.getMessage());
            }
        }
        
        System.out.println("===============================================================");
        System.out.println("测试字段生成完成！总计尝试生成: " + columns.size() + " 个字段。");
        System.out.println("请登录后台刷新模型 [" + tableId + "] 的字段管理列表查看。");
        System.out.println("===============================================================");
    }

    private SysLcModelColumn createColumn(Long tableId, String name, String comment, String type, String component) {
        SysLcModelColumn col = new SysLcModelColumn();
        col.setTableId(tableId);
        col.setColumnName(name);
        col.setColumnComment(comment);
        col.setColumnType(type);
        col.setComponentType(component);
        col.setIsRequired(0);
        col.setColumnCategory("business");
        col.setIsList(1);
        col.setIsQuery(1);
        col.setIsInsert(1);
        col.setIsEdit(1);
        col.setIsDetail(1);
        col.setIsExport(1);
        col.setIsImport(1);
        return col;
    }
}
