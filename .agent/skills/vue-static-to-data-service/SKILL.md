---
name: vue-static-to-data-service
description: 专门用于将 Vue 页面中的静态 Mock 数据自动识别并替换为异步数据服务 API 调用（SysLcDataService & SysLcDataApiController）。当用户提供 Vue 页面文件和相对文件路径（例如 lc_test/page.vue 或 1223131/page.vue）时触发。能比对替换静态数据为实际表结构，并自动为用户生成 SysLcDataService 的新接口初始化 SQL INSERT 语句（使用雪花 ID）以及针对 sys_lc_page_source 的页面更新 SQL UPDATE 语句。
---

# Vue 静态数据转换为低代码数据服务指引

本 Skill 旨在指导 AI 如何将包含静态数据（Mock 数据）的 Vue 页面源码，快速重构为调用通用低代码数据服务接口的动态页面，并生成所需要的后台数据服务初始化 SQL（含雪花 ID）与页面持久化更新 SQL。

---

## 核心工作流步骤

### 第一步：提取与分析上下文
1. **解析文件路径**：
   * **识别终端类型 (terminal_type)**：
     * 如果路径中包含 `/pc/`，则 `terminal_type` 为 `'pc'`。
     * 如果路径中包含 `/mobile/`，则 `terminal_type` 为 `'mobile'`。
   * **提取模型编码与页面编码**：
     * 如果相对路径格式为 `.../dynamic/<model_code_or_table_name>/<page_code>.vue`（例如 `huidiandian-ui/src/views/pc/dynamic/lc_test/workbench.vue`）：
       * 模型编码 / 表名提取为：`lc_test`。
       * 页面编码（page_code）提取为：`workbench`。
       * 终端类型为：`pc`。
     * 如果相对路径格式为 `.../dynamic/<subsystem_id>/<page_code>.vue`（例如 `huidiandian-ui/src/views/mobile/dynamic/1223131/workbench.vue`）：
       * 子系统 ID / 子应用 ID（即 `page_category`）提取为：`1223131`。
       * 页面编码（page_code）提取为：`workbench`。
       * 终端类型为：`mobile`。
2. **定位表结构与模型字段**：
   * 根据提取的物理表名/模型编码（如 `lc_test`），在当前工作区中搜寻对应的 `.sql`、实体类或 XML 映射文件，获取该表的完整结构。
   * 对比 Vue 页面中定义的静态数组或 Mock 数据结构（例如 `ref([ { title: 'xx', value: '12' } ])`），找出页面字段与实际数据库表字段的一一映射关系（必要时由驼峰转换为下划线，或者根据物理表物理字段重命名字段名）。
   * **业务需求与语境理解**：如果在转换和比对时，**不理解某些静态 Mock 区域数据或字段代表的业务含义，必须去读取或根据项目上下文关联查找 `sys_lc_page_source` 表中该页面的 `page_description`（页面需求描述）字段内容**。以此页面功能描述作为理解输入依据，确保设计出符合真实业务逻辑的字段及服务名称。

### 第二步：重构 Vue 源码中的数据获取逻辑
1. **替换静态数据定义**：
   * 将组件中写死的静态 Mock 数据数组重构为空数组，例如 `const list = ref([])` 或 `const stats = reactive({ ... })`。
2. **引入请求依赖与配置**：
   * 确认或引入项目中通用的 `request` 工具，例如：
     ```javascript
     import request from '@/utils/request'
     ```
3. **编写异步获取逻辑**：
   * 在页面挂载阶段（如 `onMounted`）或自定义查询方法中，调用低代码通用的数据服务接口执行端地址 `/api/lc/data-service/{serviceCode}`。
   * **服务编码动态命名规范**：服务编码（即接口唯一标识 `{serviceCode}`）**绝非固定格式**，应当根据数据结构或 Mock 数据代表的实际业务语义（结合第一步读取的页面需求）进行**动态化、语义化命名**（例如：`api_lc_test_stats_summary`、`api_lc_test_get_recent_logs` 等），核心原则是**体现业务含义，且必须全局唯一、不重复**。
   * 采用统一的 `POST` 方式执行数据服务，格式规范如下：
     ```javascript
     const fetchList = async () => {
       try {
         const res = await request({
           url: '/api/lc/data-service/' + serviceCode, // 此处 serviceCode 应动态命名并保持唯一
           method: 'post',
           data: {
             // 必要的入参分页或筛选条件
           }
         })
         if (res.code === 200 && res.data) {
           list.value = res.data;
         }
       } catch (error) {
         console.error('获取数据失败:', error)
       }
     }
     ```

### 第三步：生成低代码数据服务 (SysLcDataService) 初始化 SQL
若页面重构时引入了新构建的数据服务，必须自动生成向数据库 `sys_lc_data_service` 插入配置的 `INSERT` 语句：
1. **唯一性与关联性要求**：
   * **`code` 的唯一性**：由于表中的 `code` 是唯一的，生成的服务编码（如 `api_lc_test_list_summary`）必须具备全局唯一性，避免与现有服务冲突。
   * **`page_id` 页面绑定**：必须绑定 `page_id` 字段，该字段的值**必须对应为目标页面在 `sys_lc_page_source` 表中的主键 `id`**（如果在数据库查找到了现有记录的 `id` 直接填入；如果尚未持久化，可使用对应页面的 `id` 占位符 `<page_id>`，并备注说明）。
2. **雪花 ID 规范**：
   * 必须随机生成或占位一个 18 位数字的长整型主键 ID（例如：`303100000000000001`）。
3. **关键字段要求**：
   * `id`: 随机生成的长整型雪花 ID。
   * `name`: 接口服务名称（如 `查询测试模型列表接口`）。
   * `code`: 服务编码（如 `api_lc_test_list_summary`，唯一，且需与 Vue 中调用的 `serviceCode` 完全一致）。
   * `type`: 服务类型（固定为 `'1'`，表示基于模型配置）。
   * `model_id`: 关联的低代码模型表 ID（如通过模型编码查出来的模型主键，或用占位符 `<model_id>` 标出）。
   * `page_id`: 对应关联页面 `sys_lc_page_source` 的 `id`。
   * `create_by`: `'admin'` 或当前登录人。
   * `create_time`: 使用数据库当前时间函数如 `NOW()`。
4. **SQL 示例**：
   ```sql
   INSERT INTO sys_lc_data_service (id, name, code, type, model_id, page_id, status, is_cache, is_limit, del_flag, create_by, create_time)
   VALUES (303112345678901234, '查询测试列表', 'api_lc_test_list_summary', '1', 301760433042362368, <page_id>, '0', '1', '0', '0', 'admin', NOW());
   ```

### 第四步：生成页面源码 (sys_lc_page_source) 更新 SQL
为了将重构好的 Vue 页面源码持久化回低代码系统，必须为用户生成匹配精确的数据库 `UPDATE` 语句：
1. **精确更新逻辑**：
   * 将重构后的 Vue 页面代码作为 `vue_source` 的值。
2. **WHERE 定位条件**：
   * 必须通过提取出的 `page_code` 作为页面检索条件。
   * 必须包含 `terminal_type` 条件（根据第一步路径解析出来的值，为 `'pc'` 或 `'mobile'`）。
   * 并且**根据第一步解析的结果**：
     * 如果有模型编码/表名，应搭配 `model_id = <model_id>` 进行定位更新。
     * 如果是子应用路径，应搭配 `page_category = '<subsystem_id>'` 进行定位更新。
3. **SQL 示例**：
   ```sql
   -- 模型定位更新示例（PC 端）
   UPDATE sys_lc_page_source
   SET vue_source = '<重构后的完整Vue源代码>'
   WHERE page_code = 'workbench' AND terminal_type = 'pc' AND model_id = 301760433042362368;

   -- 子应用定位更新示例（移动端）
   UPDATE sys_lc_page_source
   SET vue_source = '<重构后的完整Vue源代码>'
   WHERE page_code = 'workbench' AND terminal_type = 'mobile' AND page_category = '1223131';
   ```

### 第五步：通知与完成
重构和 SQL 生成全部结束后，必须以精炼专业的语气通知用户：
1. 告知静态页面重构完成。
2. 完整输出重构后的 Vue 页面代码（格式工整且高亮）。
3. 给出向 `sys_lc_data_service` 插入数据服务的 `INSERT` 语句。
4. 给出向 `sys_lc_page_source` 更新源码的 `UPDATE` 语句。

---

## 具体重构与转换示例

### 场景：输入文件路径 `huidiandian-ui/src/views/pc/dynamic/lc_demo/demo.vue` 

#### 重构前的 Vue 静态代码
```vue
<template>
  <div class="demo-container">
    <el-card v-for="item in demoList" :key="item.id">
      <h3>{{ item.title }}</h3>
      <p>{{ item.summary }}</p>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'

const demoList = ref([
  { id: 1, title: '静态标题1', summary: '这是静态内容摘要1' },
  { id: 2, title: '静态标题2', summary: '这是静态内容摘要2' }
])
</script>
```

#### 转换后的 Vue 动态代码
```vue
<template>
  <div class="demo-container">
    <el-card v-for="item in demoList" :key="item.id">
      <h3>{{ item.title }}</h3>
      <p>{{ item.summary }}</p>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import request from '@/utils/request'

const demoList = ref([])

const fetchDemoList = async () => {
  try {
    const res = await request({
      url: '/api/lc/data-service/api_lc_demo_list_summary',
      method: 'post',
      data: {}
    })
    if (res.code === 200 && res.data) {
      demoList.value = res.data.map(item => ({
        id: item.id,
        title: item.title,
        summary: item.summary
      }))
    }
  } catch (error) {
    console.error('获取Demo列表失败:', error)
  }
}

onMounted(() => {
  fetchDemoList()
})
</script>
```

#### 生成的 SQL 成果物
```sql
-- 1. 新建低代码数据服务记录（注意需全局唯一 code 且 page_id 绑定为当前页面的主键 id）
INSERT INTO sys_lc_data_service (id, name, code, type, model_id, page_id, status, is_cache, is_limit, del_flag, create_by, create_time)
VALUES (303100000000000099, '查询Demo列表数据服务', 'api_lc_demo_list_summary', '1', 301760433042362368, 3, '0', '1', '0', '0', 'admin', NOW());

-- 2. 更新页面源码到 sys_lc_page_source 表（使用 terminal_type = 'pc' 确保精确定位）
UPDATE sys_lc_page_source
SET vue_source = '<重构后的完整Vue源代码>'
WHERE page_code = 'demo' AND terminal_type = 'pc' AND model_id = 301760433042362368;
```
