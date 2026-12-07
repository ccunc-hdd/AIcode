# 基于本项目低代码架构的网格人员一张图动态页面设计

## 1. 概述与设计目标
- **业务来源**：参考 `base-pro` 项目的 `/custom/map/staff.html`，实现网格监管人员态势分析与 GIS 一张图。
- **架构约束**：
  1. 不使用后端 Java 代码开发，所有数据流均通过系统的 SQL 数据服务（`sys_lc_data_service`）实现；
  2. 数据库实体及字段通过低代码自定义模块功能（`sys_lc_model_table`、`sys_lc_model_column`）进行管理与注册；
  3. 不在前端代码库中创建固定的 `.vue` 页面文件，采用低代码动态编译页面机制（`sys_lc_page_source` + `sys_lc_page_registry`）。

---

## 2. 数据模型与自定义模块设计

### 2.1 物理表结构 (`test_staff_geo`)
创建测试用例物理表 `test_staff_geo`，包含字段：
- `id`: BIGINT AUTO_INCREMENT 主键
- `name`: VARCHAR(64) 姓名
- `phone`: VARCHAR(20) 联系方式
- `id_card`: VARCHAR(32) 身份证号
- `district`: VARCHAR(64) 所属区县（川汇区、淮阳区、扶沟县等）
- `street`: VARCHAR(64) 所属镇街
- `community`: VARCHAR(64) 所属社区/村
- `grid_code`: VARCHAR(64) 网格编码
- `category`: VARCHAR(32) 人员类别（户籍人员/流动人员/社区矫正/重点青少年等）
- `status`: VARCHAR(20) 在线状态（online 在线/offline 离线/patrol 巡查中）
- `avatar`: VARCHAR(255) 人员照片/现场头像
- `longitude`: DECIMAL(10, 6) 经度
- `latitude`: DECIMAL(10, 6) 纬度
- `last_report_address`: VARCHAR(255) 最新上报地址
- `last_report_time`: DATETIME 最新上报时间
- `remark`: VARCHAR(500) 备注说明

### 2.2 自定义模块元数据
将 `test_staff_geo` 登记至：
- `sys_lc_model_table`：登记模型表基本信息与分类。
- `sys_lc_model_column`：登记各列的组件映射（如文本框、数字、单选字典、地理坐标等）。
- 插入周口市各行政区的真实坐标示例数据。

---

## 3. 数据服务接口设计（0 后端开发）

配置两项 SQL 数据服务：

### 3.1 统计服务 `staff_geo_stat`
- **请求方式**：`POST` / `GET`
- **功能**：
  - 汇总计算总人数、在线人数、离线人数、巡查中人数。
  - 按区县分组统计工作量分布，供 ECharts 柱状图消费。
  - 按人员类型分组统计数量分布，供 ECharts 漏斗图消费。
- **返回结构**：
  ```json
  {
    "total": 120,
    "online": 45,
    "offline": 60,
    "patrol": 15,
    "districtStats": [
      { "district": "川汇区", "count": 35 },
      { "district": "淮阳区", "count": 28 },
      ...
    ],
    "categoryStats": [
      { "category": "户籍人员", "count": 50 },
      { "category": "流动人员", "count": 30 },
      ...
    ]
  }
  ```

### 3.2 列表与点位查询服务 `staff_geo_list`
- **请求方式**：`POST`
- **入参**：
  - `keyword`: 姓名、电话或身份证模糊搜索关键词
  - `district`: 所属区县筛选
  - `category`: 人员类别筛选
  - `status`: 在线状态筛选
- **SQL 逻辑**：带动态条件的 SQL 语句，返回人员全量点位字段与地理信息。

---

## 4. 前端交互与高德地图集成设计

### 4.1 页面组件划分
1. **左上方全局搜索**：输入姓名/身份证/手机号快速回车查询。
2. **左侧信息卡片面板**：
   - 地区级联选择（区县/镇街）与分类快捷过滤标签。
   - 总体概况数据看板（总人数/在线/离线/巡查）。
   - 双 ECharts 图表（工作量排名柱状图、类型漏斗图）。
   - 符合条件的人员卡片列表，点击卡片后地图定位居中。
3. **高德地图主容器**：
   - 动态载入 AMap 2.0。
   - 根据经纬度在地图上渲染标记（Marker），不同在线状态对应不同颜色徽标。
   - 点击 Marker 弹出信息浮窗并联动唤出详情。
4. **右下工具栏**：支持地图缩放、复位以及 2D矢量/卫星影像底图切换。
5. **右侧详情抽屉**：展示人员头像、详细资料、网格归属、最新上报时间与地理位置。

---

## 5. 动态编译页面落地机制
- 编写完整的 Vue 3 SFC 单文件组件代码，不落盘至前端固化的 `src/views/pc/dynamic/...` 源码目录。
- 将页面源码插入到 `sys_lc_page_source` 表，页面编码设定为 `test_staff_map`，路由路径设定为 `/dynamic/test/staff_map`。
- 将编译注册记录写入 `sys_lc_page_registry` 并触发微前端模块打包发布，确保通过系统的路由守卫（`dynamicPageGuard`）能够直接在线动态加载并流畅运行。
