#### 3.3 表单校验规范

* 所有表单使用 `el-form :model="form" :rules="rules" ref="formRef"` 声明，提交前执行 `formRef.value.validate()`。
* **校验规则生成策略**（优先级从高到低）：
  1. 需求描述中**明确提及"必填"、"不能为空"等**的字段，设置 `required: true`。
  2. 需求描述**未详细描述**校验规则时，**默认将 `sys_lc_model_column` 中第一个字段设置为必填**，其余字段不强制。
  3. 字段类型为数字（`int`/`decimal`）时，附加 `type: 'number'` 校验；邮箱字段附加 `type: 'email'`；手机号字段附加对应正则。

#### 3.4 表单字段组件匹配与选择规范（参考 pc-element.js）

编写 `<el-form>` 中的 `<el-form-item>` 时，AI 必须读取 `sys_lc_model_column` 表中字段的 `component_type` (控件类型) 或依据字段物理类型，严格参照 `huidiandian-ui/src/utils/sfc-generator/mapping/pc-element.js` 策略映射表选择对应的 Element Plus 或自定义 UI 组件：

| 控件类型 (`component_type`) | 匹配组件模板 | 说明 / 只读态处理 |
| --- | --- | --- |
| `input` / 默认 `default` | `<el-input v-model="form.colName" placeholder="请输入..." />` | 只读态：`<span>{{ form.colName }}</span>` |
| `textarea` | `<el-input type="textarea" :rows="3" v-model="form.colName" placeholder="请输入..." />` | 只读态：`<div style="white-space: pre-wrap">{{ form.colName }}</div>` |
| `input-number` | `<el-input-number v-model="form.colName" placeholder="请输入..." />` | 只读态：`<span>{{ form.colName }}</span>` |
| `select` | `<el-select v-model="form.colName" placeholder="请选择..." style="width: 100%"><el-option v-for="item in colNameOptions" :key="item.id" :label="item.label" :value="item.id" /></el-select>` | 只读态：`<span>{{ getLabel(colNameOptions, form.colName) }}</span>` |
| `cascader` | `<el-cascader v-model="form.colName" :options="colNameOptions" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择..." style="width: 100%" />` | 级联选择组件 |
| `tree-select` | `<el-tree-select v-model="form.colName" :data="colNameOptions" :props="{ label: 'label', value: 'id', children: 'children' }" placeholder="请选择..." style="width: 100%" />` | 树形下拉选择组件 |
| `radio` | `<el-radio-group v-model="form.colName"><el-radio v-for="item in colNameOptions" :key="item.id" :label="item.id">{{ item.label }}</el-radio></el-radio-group>` | 单选框组 |
| `checkbox` | `<el-checkbox v-model="form.colName" label="说明文本" :disabled="isReadOnly" />` | 单个复选框 |
| `checkbox-group` | `<el-checkbox-group v-model="form.colName"><el-checkbox v-for="item in colNameOptions" :key="item.id" :label="item.id">{{ item.label }}</el-checkbox></el-checkbox-group>` | 复选框组 |
| `switch` | `<el-switch v-model="form.colName" :disabled="isReadOnly" />` | 开关组件 |
| `date-picker` | `<el-date-picker v-model="form.colName" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" />` | 日期选择器 |
| `time-picker` | `<el-time-picker v-model="form.colName" value-format="HH:mm:ss" placeholder="选择时间" style="width: 100%" />` | 时间选择器 |
| `time-select` | `<el-time-select v-model="form.colName" value-format="HH:mm:ss" placeholder="选择时间" style="width: 100%" />` | 时间下拉选择器 |
| `rate` | `<el-rate v-model="form.colName" :disabled="isReadOnly" />` | 评分组件 |
| `slider` | `<el-slider v-model="form.colName" :disabled="isReadOnly" />` | 滑块组件 |
| `color-picker` | `<el-color-picker v-model="form.colName" :disabled="isReadOnly" />` | 颜色选择器 |
| `transfer` | `<el-transfer v-model="form.colName" :data="colNameOptions" :props="{ label: 'label', key: 'id' }" />` | 穿梭框 |
| `editor` | 见下方 **富文本强制模板** | 富文本；查看态必须 `v-html`，禁止文本插值 |
| `code-editor` | `<MonacoEditor v-model="form.colName" language="javascript" height="500px" :read-only="isReadOnly" />` | Monaco代码编辑器 |
| `input-relate` | `<RelatedField v-model="form.colName" table-name="tableName" column-name="colName" dialog-type="select" show-type="title" placeholder="请选择..." :disabled="isReadOnly" />` | 关联字段弹窗选择 |
| `image-upload` | `<image-upload v-model="form.colName" :action="getUploadAction('tableName')" :disabled="isReadOnly" />` | 图片上传组件 |
| `audio` | `<audio-upload v-model="form.colName" :action="getUploadAction('tableName')" :disabled="isReadOnly" />` | 音频上传组件 |
| `video` | `<video-upload v-model="form.colName" :action="getUploadAction('tableName')" :disabled="isReadOnly" />` | 视频上传组件 |
| `upload` | `<file-upload v-model="form.colName" :action="getUploadAction('tableName')" :disabled="isReadOnly" />` | 附件上传组件 |
| `city-select` | `<city-select v-model="form.colName" placeholder="请选择城市" :disabled="isReadOnly" />` | 城市选择组件 |
| `relate-dept` | `<el-cascader v-model="form.colName" :options="colNameOptions" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择部门" style="width: 100%" />` | 部门关联级联 |
| `relate-user` | `<RelatedField v-model="form.colName" table-name="tableName" column-name="colName" dialog-type="select" show-type="title" placeholder="请选择用户" :disabled="isReadOnly" />` | 用户关联选择器 |
| `map` | `<map-select v-model="form.colName" placeholder="请选择位置" :disabled="isReadOnly" />` | 地图选择组件 |
| `remark` | `<div class="remark-field" style="border-left: 3px solid #409eff; padding: 6px 0 6px 12px; margin-bottom: 4px;"><p style="margin: 0; color: #606266; font-size: 14px; line-height: 1.6;">{{ form.colName || '暂无说明' }}</p></div>` | 静态说明展示块 |

> **[CRITICAL — 富文本查看态必须 HTML 解析]**
>
> 识别：`component_type=editor`；或需求/字段注释含「富文本」；或编辑态已写 `<Editor>`；或库中值为带标签的 HTML（如 `<p>`、`<br>`、`<strong>`）。
>
> **正确（对齐 `pc-element.js`）**：
>
> ```vue
> <el-form-item label="正文" prop="content" class="is-vertical">
>   <div v-if="isReadOnly" v-html="form.content" class="editor-content-view"></div>
>   <Editor v-else v-model="form.content" :min-height="500" />
> </el-form-item>
> ```
>
> **错误（禁止）**：查看态 `{{ form.content }}` / `<span>{{ form.content }}</span>` / `<el-input … disabled>` —— 会把 `<p>`、`<br>` 当纯文本显示。
>
> - `<Editor>` 为平台全局组件（`main.js` 已注册），**禁止** `import '@/components/Editor'`。
> - 建议附带样式（可与系统 form 对齐）：
>
> ```css
> .editor-content-view {
>   padding: 10px 15px;
>   min-height: 100px;
>   width: 100%;
>   box-sizing: border-box;
> }
> ```
