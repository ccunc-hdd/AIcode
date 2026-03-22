package com.huidiandian.lowcode;

import com.huidiandian.HDDApplication;
import com.huidiandian.lowcode.constant.LowCodeConstants;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.service.ISysLcModelService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

/**
 * 修复补偿测试类：用于全量补齐系统中历史缺少挂载配置树的远程数据源/选择类字段
 */
@SpringBootTest(classes = HDDApplication.class)
public class FixMissingCategoryDataTest {

    @Autowired
    private ISysLcModelService sysLcModelService;

    @Test
    public void fixMissingCategoryData() {
        System.out.println("====== 开始全库扫描，尝试为缺失字典数据的远程数据源字段补齐初始数据树节点 ======");
        
        // 1. 获取所有存在的模型表
        List<SysLcModelTable> tableList = sysLcModelService.selectModelTableList();
        int attemptFixedCount = 0;
        
        if (tableList != null) {
            for (SysLcModelTable table : tableList) {
                // 2. 获取该模型下所有的列
                List<SysLcModelColumn> columns = sysLcModelService.selectModelColumnList(table.getId());
                if (columns != null) {
                    for (SysLcModelColumn col : columns) {
                        // 3. 判断是否是应该具有底层选择类数据字典的特定组件
                        if (LowCodeConstants.REMOTE_DATA_COMPONENTS.contains(col.getComponentType())) {
                            try {
                                // 利用刚才加过防重过滤安全锁的初始化方法进行操作
                                // 它内部会查找：如果没有就补全新建；如果早有了直接中断返回
                                sysLcModelService.initModelCategoryTree(table, col);
                                attemptFixedCount++;
                                System.out.println("校验/修复 模型 [" + table.getTableName() + "] 下拉类字段 [" + col.getColumnName() + "] 分类数通过。");
                            } catch (Exception e) {
                                System.err.println("修复模型 [" + table.getTableName() + "] 字段 [" + col.getColumnName() + "] 字典配置异常: " + e.getMessage());
                            }
                        }
                    }
                }
            }
        }

        System.out.println("=======================================================================");
        System.out.println("补偿完成！总计探测并检查需要拥有挂载字典选项树的选择模式字段总计: " + attemptFixedCount + " 个。");
        System.out.println("由于在底层的 initModelCategoryTree 中加入了防重检查，只有完全漏建的数据会被新增，放心服用。");
        System.out.println("=======================================================================");
    }
}
