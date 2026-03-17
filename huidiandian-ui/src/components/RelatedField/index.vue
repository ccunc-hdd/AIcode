<template>
  <div class="related-field-component">
    <!-- 回显与操作区 -->
    <div v-if="showType === 'title'" class="display-container-title" :class="{ 'is-empty': !hasValue }">
      <!-- 1. 默认插槽：允许完全自定义显示区域 -->
      <slot :display-list="displayList" :has-value="hasValue">
        <!-- 2. 分项插槽：自定义每个 Tag 的渲染 -->
        <div v-if="hasValue" class="value-tags">
          <transition-group name="el-zoom-in-center">
            <template v-for="item in displayList" :key="item.id">
              <slot name="item" :item="item">
                <el-tag
                  class="value-tag"
                  closable
                  @close.stop="handleRemove(item.id)"
                >
                  {{ item.name }}
                </el-tag>
              </slot>
            </template>
          </transition-group>
        </div>

        <!-- 操作按钮：根据 dialogtype 显示不同内容 -->
        <div class="action-buttons">
          <!-- select / multiple 模式显示选择按钮 -->
          <el-button 
            v-if="dialogType === 'select' || dialogType === 'multiple'" 
            type="primary" 
            link 
            class="action-link-btn"
            @click="handleOpenDialog"
          >
            <el-icon><Search /></el-icon>
            <span>{{ hasValue ? '重选' : '选择' }}{{ label }}</span>
          </el-button>

          <!-- insert 模式显示添加按钮 -->
          <el-button 
            v-if="dialogType === 'insert'" 
            type="success" 
            link 
            class="action-link-btn"
            @click="handleOpenDialog"
          >
            <el-icon><Plus /></el-icon>
            <span>添加{{ label }}</span>
          </el-button>

          <!-- 3. 后置插槽：用于添加额外的操作，如配置图标 -->
          <slot name="append">
            <el-tooltip content="字段拓展配置" placement="top" v-if="showConfigIcon">
              <el-button link class="config-icon-btn" @click="handleSettings">
                <el-icon><Setting /></el-icon>
              </el-button>
            </el-tooltip>
          </slot>
        </div>
      </slot>
    </div>

    <!-- 列表模式展示区 -->
    <div v-else-if="showType === 'table'" class="display-container-table">
      <div class="table-actions">
        <!-- select / multiple -->
        <el-button 
          v-if="dialogType === 'select' || dialogType === 'multiple'" 
          type="primary" 
          size="small" 
          class="gradient-btn" 
          @click="handleOpenDialog"
        >
          <el-icon><Search /></el-icon> 选择{{ label }}
        </el-button>
        <!-- insert -->
        <el-button 
          v-if="dialogType === 'insert'" 
          type="success" 
          size="small" 
          class="gradient-btn-success" 
          @click="handleOpenDialog"
        >
          <el-icon><Plus /></el-icon> 添加{{ label }}
        </el-button>

        <div class="table-actions-right">
          <slot name="table-append"></slot>
          <el-button v-if="showConfigIcon" link @click="handleSettings">
            <el-icon><Setting /></el-icon>
          </el-button>
        </div>
      </div>
      <el-table :data="displayList" border size="small" class="mini-table" header-row-class-name="mini-table-header">
        <el-table-column label="关联内容">
          <template #default="scope">
            <slot name="table-cell" :row="scope.row">
              <span class="row-name">{{ scope.row.name }}</span>
            </slot>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="90" align="center">
          <template #default="scope">
            <el-button link type="danger" @click="handleRemove(scope.row.id)">移除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <div class="empty-box">暂无关联数据</div>
        </template>
      </el-table>
    </div>

    <!-- 弹框逻辑 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="850px"
      append-to-body
      destroy-on-close
      class="related-field-dialog"
    >
      <div v-loading="loading" class="dialog-content-wrapper">
        <!-- 选择/多选模式：显示列表数据 -->
        <template v-if="dialogType === 'select' || dialogType === 'multiple'">
          <div class="search-panel">
            <el-input
              v-model="queryParams.keyword"
              placeholder="搜索名称..."
              clearable
              class="search-input"
              @keyup.enter="handleQuery"
            >
              <template #append>
                <el-button @click="handleQuery">
                  <el-icon><Search /></el-icon>
                </el-button>
              </template>
            </el-input>
          </div>
          
          <el-table
            ref="tableRef"
            :data="dataList"
            row-key="id"
            highlight-current-row
            class="picker-table"
            @selection-change="handleSelectionChange"
            @row-click="handleRowClick"
          >
            <el-table-column v-if="dialogType === 'multiple'" type="selection" width="55" />
            <el-table-column label="名称" prop="name" min-width="150" />
            <el-table-column label="编号" prop="code" width="120" />
            <el-table-column label="状态" width="100">
              <template #default="scope">
                <el-tag :type="scope.row.status === '0' ? 'success' : 'info'" size="small">
                  {{ scope.row.status === '0' ? '启用' : '禁用' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="100" fixed="right" align="center">
              <template #default="scope">
                <el-button v-if="dialogType === 'select'" type="primary" size="small" link @click="handleSelectRow(scope.row)">
                  选择
                </el-button>
              </template>
            </el-table-column>
          </el-table>

          <div class="pagination-container">
            <el-pagination
              v-model:current-page="queryParams.pageNum"
              v-model:page-size="queryParams.pageSize"
              :total="total"
              layout="total, prev, pager, next"
              background
              @current-change="handleQuery"
            />
          </div>
        </template>

        <!-- 添加模式：显示子模块添加页（模拟或 Amis） -->
        <template v-else-if="dialogtype === 'insert'">
          <div class="insert-form-container">
             <!-- 支持通过插槽自定义整个插入表单 -->
             <slot name="insert-form" :form="form">
               <div v-if="amisSchema" class="amis-wrapper">
                  <!-- 这里实际上应该加载子模块的表单配置 -->
                  <!-- <AmisRenderer :schema="amisSchema" @success="handleAmisSuccess" /> -->
                  <p class="mock-tip">正在加载子模块 [{{ columnConfig.relate || '未知' }}] 的添加页面...</p>
               </div>
               <el-form v-else :model="form" label-width="100px" label-position="top" class="custom-form">
                 <el-alert title="检测到该字段关联了子模块，请填写以下信息完成添加" type="info" :closable="false" style="margin-bottom: 20px" />
                 <el-row :gutter="20">
                   <el-col :span="24">
                      <el-form-item label="名称" required>
                        <el-input v-model="form.name" placeholder="请输入名称" />
                      </el-form-item>
                   </el-col>
                   <el-col :span="24">
                    <el-form-item label="详细说明">
                      <el-input v-model="form.remark" type="textarea" :rows="4" placeholder="请输入详细备注说明" />
                    </el-form-item>
                   </el-col>
                 </el-row>
               </el-form>
             </slot>
          </div>
        </template>
      </div>

      <template #footer>
        <slot name="dialog-footer" :confirm="handleConfirm">
          <div class="dialog-footer">
            <el-button @click="dialogVisible = false">取消</el-button>
            <el-button 
              type="primary" 
              :class="dialogType === 'insert' ? 'gradient-btn-success' : 'gradient-btn'" 
              :loading="submitLoading" 
              @click="handleConfirm"
            >
              {{ dialogType === 'insert' ? '提交并关联' : '确 定' }}
            </el-button>
          </div>
        </slot>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="RelatedField">
import { ref, computed, watch, onMounted, getCurrentInstance } from 'vue';
import { Plus, Edit, Search, Setting } from '@element-plus/icons-vue';
import useMetadataStore from '@/store/modules/metadata';
import { listPage } from "@/api/lowCode/page";

const { proxy } = getCurrentInstance();
const metadataStore = useMetadataStore();

const props = defineProps({
  modelValue: {
    type: [String, Number, Array],
    default: null
  },
  tableName: {
    type: String,
    required: true
  },
  columnName: {
    type: String,
    required: true
  },
  dialogType: {
    type: String,
    default: 'select' // select, multiple, insert
  },
  showType: {
    type: String,
    default: 'title' // title, table
  },
  // 拓展配置出口
  extraConfig: {
    type: Object,
    default: () => ({})
  },
  // 是否显示配置图标按钮
  showConfigIcon: {
    type: Boolean,
    default: false
  }
});

const emit = defineEmits(['update:modelValue', 'change', 'settings-click']);

// UI 状态
const dialogVisible = ref(false);
const loading = ref(false);
const submitLoading = ref(false);
const tableRef = ref(null);

// 数据状态
const columnConfig = ref({}); 
const displayList = ref([]); 
const dataList = ref([]); 
const total = ref(0);
const selectedRows = ref([]);
const form = ref({ name: '', remark: '' });
const amisSchema = ref(null);

const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  keyword: '',
  ...props.extraConfig.queryParams // 合并插槽/拓展查询参数
});

// 计算属性
const hasValue = computed(() => {
  if (props.modelValue === null || props.modelValue === undefined || props.modelValue === '') return false;
  if (Array.isArray(props.modelValue)) return props.modelValue.length > 0;
  return true;
});

const label = computed(() => columnConfig.value.columnComment || '数据');

const dialogTitle = computed(() => {
  const titles = {
    select: `选择${label.value}`,
    insert: `添加并关联${label.value}`,
    multiple: `批量选择${label.value}`
  };
  return titles[props.dialogType] || '关联管理';
});

// 监听值同步回显
watch(() => props.modelValue, () => {
  loadDisplayData();
}, { immediate: true });

/** 加载回显详情数据 */
async function loadDisplayData() {
  if (!hasValue.value) {
    displayList.value = [];
    return;
  }
  const ids = Array.isArray(props.modelValue) ? props.modelValue : [props.modelValue];
  // 模拟名称获取逻辑，后续可扩展为基于缓存的对象映射
  displayList.value = ids.map(id => ({
    id,
    name: typeof id === 'object' ? (id.name || '已选数据') : `${label.value}_${id}`
  }));
}

/** 
 * 加载字段配置信息（使用 Pinia 缓存）
 * 更新策略：优先从缓存读取，组件生命周期内仅加载一次
 */
async function fetchColumnConfig() {
  const config = await metadataStore.getFieldConfig(props.tableName, props.columnName);
  if (config) {
    columnConfig.value = config;
  }
}

/** 打开弹窗 */
async function handleOpenDialog() {
  dialogVisible.value = true;
  if (props.dialogType === 'insert') {
    loadAmisForm();
  } else {
    handleQuery();
  }
}

/** 触发配置点击事件 */
function handleSettings() {
  emit('settings-click', { 
    tablename: props.tableName, 
    columnname: props.columnName, 
    config: columnConfig.value 
  });
}

/** 加载子模块表单配置 */
async function loadAmisForm() {
  if (!columnConfig.value.relateId) return;
  try {
     // 优先使用缓存或加载子模块配置
     const res = await listPage({ modelId: columnConfig.value.relateId, pageType: 'form' });
     if (res.data && res.data.records && res.data.records[0]) {
       // amisSchema.value = res.data.records[0];
     }
  } catch (e) {
    console.error('Fetch sub-module form failed', e);
  }
}

/** 列表查询逻辑 */
async function handleQuery() {
  loading.value = true;
  try {
    // 模拟数据接口
    setTimeout(() => {
      dataList.value = [
        { id: 201, name: '软件工程服务', code: 'SRV-001', status: '0' },
        { id: 202, name: '云基础架构咨询', code: 'SRV-002', status: '0' },
        { id: 203, name: '数据安全审计', code: 'SRV-003', status: '0' },
        { id: 204, name: 'AI 模型训练', code: 'SRV-004', status: '1' }
      ];
      total.value = 4;
      loading.value = false;
    }, 400);
  } catch (e) {
    loading.value = false;
  }
}

/** 提交确认 */
function handleConfirm() {
  if (props.dialogType === 'multiple') {
    const ids = selectedRows.value.map(row => row.id);
    emit('update:modelValue', ids);
    emit('change', selectedRows.value);
    dialogVisible.value = false;
  } else if (props.dialogType === 'insert') {
    submitLoading.value = true;
    // 模拟后端保存逻辑
    setTimeout(() => {
      proxy.$modal.msgSuccess(`成功添加并关联了新的${label.value}`);
      const newId = Date.now();
      emit('update:modelValue', newId);
      submitLoading.value = false;
      dialogVisible.value = false;
    }, 1000);
  } else if (props.dialogType === 'select' && selectedRows.value.length > 0) {
    handleSelectRow(selectedRows.value[0]);
  } else {
    dialogVisible.value = false;
  }
}

function handleSelectRow(row) {
  emit('update:modelValue', row.id);
  emit('change', row);
  dialogVisible.value = false;
}

function handleRowClick(row) {
  if (props.dialogType === 'select') {
    handleSelectRow(row);
  } else if (tableRef.value) {
    tableRef.value.toggleRowSelection(row);
  }
}

function handleSelectionChange(selection) {
  selectedRows.value = selection;
}

function handleRemove(id) {
  const newVal = Array.isArray(props.modelValue) 
    ? props.modelValue.filter(v => v !== id) 
    : null;
  emit('update:modelValue', newVal);
}

onMounted(() => {
  fetchColumnConfig();
});
</script>

<style scoped lang="scss">
.related-field-component {
  width: 100%;
}

/* 展示区 */
.display-container-title {
  min-height: 48px;
  padding: 8px 16px;
  background: white;
  border: 1px solid #e4ecfb;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  transition: all 0.3s ease;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.02);

  &:hover {
    border-color: #3182ce;
    box-shadow: 0 4px 12px rgba(49, 130, 206, 0.1);
  }

  &.is-empty {
    border-style: dashed;
    background: #fafbfc;
    justify-content: center;
  }
}

.value-tags {
  flex: 1;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.value-tag {
  background: linear-gradient(90deg, #f0f7ff, #e6f0ff);
  border-color: #d1e2ff;
  color: #3182ce;
  font-weight: 500;
  height: 28px;
}

.action-buttons {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 12px;
}

.config-icon-btn {
  font-size: 18px;
  color: #909399;
  transition: color 0.2s;
  &:hover {
    color: #3182ce;
  }
}

.table-actions-right {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 10px;
}

.action-link-btn {
  display: flex;
  align-items: center;
  gap: 4px;
  font-weight: 600;
  font-size: 14px;
  
  &:hover {
    transform: scale(1.05);
  }
}

/* 列表模式 */
.display-container-table {
  background: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  overflow: hidden;
  box-shadow: 0 4px 15px rgba(0, 0, 0, 0.04);
}

.table-actions {
  padding: 12px 16px;
  border-bottom: 1px solid #edf2f7;
  background: #f8fafc;
  display: flex;
  gap: 10px;
}

.mini-table {
  --el-table-header-bg-color: #f7fafc;
}

.row-name {
  color: #2d3748;
  font-weight: 500;
}

.empty-box {
  padding: 30px 0;
  color: #a0aec0;
  text-align: center;
}

/* 弹框 */
.dialog-content-wrapper {
  padding: 5px 0;
}

.search-panel {
  margin-bottom: 20px;
  .search-input {
    :deep(.el-input-group__append) {
      background-color: #3182ce;
      color: white;
    }
  }
}

.picker-table {
  border-radius: 8px;
  border: 1px solid #edf2f7;
}

.pagination-container {
  margin-top: 25px;
  display: flex;
  justify-content: center;
}

.insert-form-container {
  padding: 10px;
}

.mock-tip {
  color: #718096;
  font-style: italic;
  text-align: center;
  padding: 40px;
}

.gradient-btn {
  background: linear-gradient(135deg, #3182ce 0%, #4299e1 100%) !important;
  border: none !important;
  box-shadow: 0 4px 12px rgba(49, 130, 206, 0.2) !important;
}

.gradient-btn-success {
  background: linear-gradient(135deg, #38a169 0%, #48bb78 100%) !important;
  border: none !important;
  box-shadow: 0 4px 12px rgba(56, 161, 105, 0.2) !important;
  color: white !important;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>


