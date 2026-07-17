<template>
  <el-dialog
    :title="dialogTitle"
    v-model="visible"
    width="900px"
    append-to-body
    destroy-on-close
    @opened="mountDiffEditor"
    @closed="disposeDiffEditor"
  >
    <div ref="diffContainerRef" class="sql-diff-container"></div>
    <template #footer>
      <el-button @click="visible = false">关 闭</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import * as monaco from 'monaco-editor';
import { ref, computed, watch } from 'vue';

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  change: {
    type: Object,
    default: null
  }
});

const emit = defineEmits(['update:modelValue']);

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
});

const diffContainerRef = ref(null);
let diffEditor = null;

const dialogTitle = computed(() => {
  if (!props.change) {
    return 'SQL 对比';
  }
  const tag = props.change.action === 'add' ? '新增' : '修改';
  return `${tag}数据服务 SQL — ${props.change.code}`;
});

function mountDiffEditor() {
  disposeDiffEditor();
  const container = diffContainerRef.value;
  if (!container || !props.change) {
    return;
  }
  const originalSql = props.change.oldSql || '';
  const modifiedSql = props.change.newSql || '';
  diffEditor = monaco.editor.createDiffEditor(container, {
    automaticLayout: true,
    readOnly: true,
    renderSideBySide: true,
    originalEditable: false,
    fontSize: 13,
    minimap: { enabled: false },
    scrollBeyondLastLine: false
  });
  diffEditor.setModel({
    original: monaco.editor.createModel(originalSql, 'sql'),
    modified: monaco.editor.createModel(modifiedSql, 'sql')
  });
}

function disposeDiffEditor() {
  if (!diffEditor) {
    return;
  }
  try {
    const model = diffEditor.getModel();
    model?.original?.dispose();
    model?.modified?.dispose();
  } catch (e) {
    console.warn('SQL Diff model dispose 异常（已忽略）:', e);
  }
  try {
    diffEditor.dispose();
  } catch (e) {
    console.warn('SQL Diff editor dispose 异常（已忽略）:', e);
  }
  diffEditor = null;
}

watch(() => props.change, () => {
  if (visible.value) {
    mountDiffEditor();
  }
});
</script>

<style scoped>
.sql-diff-container {
  height: 480px;
  width: 100%;
  border: 1px solid #e6e9f0;
  border-radius: 6px;
  overflow: hidden;
}
</style>
