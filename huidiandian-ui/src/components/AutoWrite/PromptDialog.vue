<template>
  <el-dialog
    :model-value="modelValue"
    @update:model-value="$emit('update:modelValue', $event)"
    title="一键生成提示词模板"
    width="760px"
    append-to-body
    :close-on-click-modal="false"
  >
    <el-alert
      title="提示词将保存到系统 AI 提示词管理中，可在【AI 提示词】页面统一维护；{}包裹的占位符会在自动编写时替换为当前上下文。"
      type="info"
      :closable="false"
      show-icon
      style="margin-bottom: 12px"
    />
    <el-form label-width="70px">
      <el-form-item label="标题" required>
        <el-input v-model="form.title" placeholder="请输入提示词标题" maxlength="100" show-word-limit />
      </el-form-item>
      <el-form-item label="提示词" required>
        <el-input v-model="form.content" type="textarea" :rows="16" placeholder="正在生成提示词模板..." />
      </el-form-item>
    </el-form>
    <template #footer>
      <div class="pd-footer">
        <el-button @click="applyDefaultTemplate">恢复默认模板</el-button>
        <div>
          <el-button @click="$emit('update:modelValue', false)">取 消</el-button>
          <el-button type="primary" :loading="saving" @click="handleSave">保存提示词</el-button>
        </div>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, watch, getCurrentInstance } from 'vue';
import { getPrompt, listPrompt, addPrompt, updatePrompt } from '@/api/ai/prompt';

const { proxy } = getCurrentInstance();

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  /** 字段中文名 */
  fieldComment: {
    type: String,
    default: ''
  },
  /** 当前模块名称 */
  moduleName: {
    type: String,
    default: ''
  },
  /** 模式：editor-富文本自动编写；relate-相关字段编写概要 */
  mode: {
    type: String,
    default: 'editor'
  },
  /** 子模块名称（relate 模式） */
  subModuleName: {
    type: String,
    default: ''
  },
  /** 子模块字段列表（relate 模式，用于生成字段清单） */
  subColumns: {
    type: Array,
    default: () => []
  },
  /** 已关联的提示词ID（存在时加载现有内容供编辑） */
  promptId: {
    type: [String, Number],
    default: null
  }
});

const emit = defineEmits(['update:modelValue', 'success']);

const form = reactive({ title: '', content: '' });
const saving = ref(false);

watch(() => props.modelValue, (val) => {
  if (val) {
    initForm();
  }
});

/** 初始化表单：已有提示词加载现有内容，否则生成默认模板 */
async function initForm() {
  form.title = '';
  form.content = '';
  if (props.promptId) {
    try {
      const res = await getPrompt(props.promptId);
      if (res.code === 200 && res.data) {
        form.title = res.data.title || '';
        form.content = res.data.content || '';
        return;
      }
    } catch (e) {
      // 加载失败时回退默认模板
    }
  }
  applyDefaultTemplate();
}

/** 生成编辑器自动编写默认模板 */
function buildEditorTemplate() {
  return `你是专业的内容编写助手，请根据以下背景信息，为【${props.fieldComment || '当前字段'}】编写完整、专业的内容。

【背景信息】
1. 当前子系统名称：{target_node}
2. 当前模块名称：{target_module}
3. 子系统模块列表：
{target_node_modules}
4. 当前表单字段内容：
{target_data_clean_info}

【编写要求】
1. 内容必须紧扣上述表单信息的业务主题，与字段含义保持一致，不得编造背景信息中不存在的关键事实。
2. 内容应结构清晰、语言流畅，尽量分段落或分点表述，适合直接展示在富文本编辑器中。
3. 仅输出内容本身，不要输出任何解释说明、标题前缀或 Markdown 代码块标记。`;
}

/** 生成相关字段编写概要默认模板 */
function buildRelateTemplate() {
  const sub = props.subModuleName || '子模块';
  const fieldLines = (props.subColumns || [])
    .filter(col => col.columnName && col.componentType !== 'editor')
    .map(col => `- ${col.columnComment || col.columnName}（${col.columnName}）`)
    .join('\n');
  return `你是专业的数据编写助手，请根据以下背景信息，为【${sub}】编写 10 条数据。

【背景信息】
1. 当前子系统名称：{target_node}
2. 当前模块名称：{target_module}
3. 子系统模块列表：
{target_node_modules}
4. 当前主模块表单字段内容：
{target_data_clean_info}

【可编写字段清单】（JSON 对象的键必须使用括号中的字段物理名）
${fieldLines || '- （子模块未配置业务字段）'}

【编写要求】
1. 每条数据必须与主模块的背景信息高度相关，各条数据角度各有侧重、避免雷同。
2. 仅允许编写字段清单中的字段，禁止输出 id、创建时间等系统字段。
3. 严格输出 JSON 数组（10 个对象），不要输出任何说明文字或 Markdown 代码块。
示例格式：
[{"字段物理名1":"值1","字段物理名2":"值2"}]`;
}

/** 应用默认模板 */
function applyDefaultTemplate() {
  const moduleName = props.moduleName || '';
  const field = props.fieldComment || '字段';
  if (props.mode === 'relate') {
    const sub = props.subModuleName || '子模块';
    form.title = `${moduleName ? moduleName + '-' : ''}${field}-编写${sub}概要`;
    form.content = buildRelateTemplate();
  } else {
    form.title = `${moduleName ? moduleName + '-' : ''}${field}-自动编写`;
    form.content = buildEditorTemplate();
  }
}

/** 按标题精确查询提示词 */
async function findPromptByTitle(title) {
  const res = await listPrompt({ title, pageNum: 1, pageSize: 50 });
  const rows = res.rows || [];
  return rows.find(item => item.title === title) || null;
}

/** 保存提示词并回传ID */
async function handleSave() {
  const title = form.title.trim();
  const content = form.content.trim();
  if (!title) {
    proxy.$modal.msgWarning('请输入提示词标题');
    return;
  }
  if (!content) {
    proxy.$modal.msgWarning('提示词内容不能为空');
    return;
  }
  saving.value = true;
  try {
    let targetId = props.promptId || null;
    if (targetId) {
      const res = await updatePrompt({ id: targetId, title, content });
      if (res.code !== 200) {
        throw new Error(res.msg || '更新提示词失败');
      }
    } else {
      const existing = await findPromptByTitle(title);
      if (existing) {
        targetId = existing.id;
        const res = await updatePrompt({ id: targetId, title, content });
        if (res.code !== 200) {
          throw new Error(res.msg || '更新提示词失败');
        }
      } else {
        const res = await addPrompt({
          title,
          category: 'general',
          outputType: '0',
          description: `低代码字段「${props.fieldComment || ''}」自动编写使用`,
          content,
          status: '0',
          promptMode: '0'
        });
        if (res.code !== 200) {
          throw new Error(res.msg || '新增提示词失败');
        }
        const saved = await findPromptByTitle(title);
        targetId = saved ? saved.id : null;
      }
    }
    if (!targetId) {
      throw new Error('提示词已保存，但未能获取提示词ID，请到【AI 提示词】页面确认');
    }
    proxy.$modal.msgSuccess('提示词模板已保存，可在【AI 提示词】页面统一维护');
    emit('success', targetId);
    emit('update:modelValue', false);
  } catch (e) {
    proxy.$modal.msgError(e.message || '保存提示词失败');
  } finally {
    saving.value = false;
  }
}
</script>

<style scoped>
.pd-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>
