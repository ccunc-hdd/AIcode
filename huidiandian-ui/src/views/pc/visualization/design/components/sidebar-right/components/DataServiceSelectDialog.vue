<template>
  <el-dialog
    v-model="visible"
    title="选择数据服务接口"
    width="880px"
    top="7vh"
    destroy-on-close
    append-to-body
    class="ds-select-dialog"
  >
    <!-- 顶部检索与操作区 -->
    <div class="ds-filter-bar">
      <el-form :inline="true" :model="queryParams" size="small" class="filter-form">
        <el-form-item label="服务名称">
          <el-input
            v-model="queryParams.name"
            placeholder="模糊搜索名称"
            clearable
            style="width: 160px;"
            @keyup.enter="handleQuery"
          />
        </el-form-item>
        <el-form-item label="服务编码">
          <el-input
            v-model="queryParams.code"
            placeholder="检索服务编码"
            clearable
            style="width: 160px;"
            @keyup.enter="handleQuery"
          />
        </el-form-item>
        <el-form-item label="服务类型">
          <el-select v-model="queryParams.type" placeholder="全部类型" clearable style="width: 130px;">
            <el-option label="模型配置" value="1" />
            <el-option label="自定义SQL" value="2" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
          <el-button icon="Refresh" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>

      <!-- 快速复用系统已有 DataServiceDialog 组件进行新增 -->
      <el-button type="success" size="small" icon="Plus" @click="handleOpenAddDialog">
        新建数据服务
      </el-button>
    </div>

    <!-- 数据服务列表表格 -->
    <el-table
      v-loading="loading"
      :data="tableList"
      border
      stripe
      highlight-current-row
      height="380px"
      size="small"
      style="width: 100%; margin-top: 6px;"
      @current-change="handleCurrentChange"
      @row-dblclick="handleRowDblClick"
    >
      <el-table-column width="45" align="center">
        <template #default="{ row }">
          <el-radio :model-value="selectedRow?.code" :label="row.code">
            <span />
          </el-radio>
        </template>
      </el-table-column>
      <el-table-column prop="name" label="服务名称" min-width="160" show-overflow-tooltip>
        <template #default="{ row }">
          <span style="font-weight: 600; color: #1e293b;">{{ row.name }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="code" label="服务编码 (API Code)" min-width="180" show-overflow-tooltip>
        <template #default="{ row }">
          <el-tag size="small" effect="plain" type="info">{{ row.code }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="type" label="类型" width="95" align="center">
        <template #default="{ row }">
          <el-tag :type="row.type === '2' ? 'warning' : 'primary'" size="small">
            {{ row.type === '2' ? '自定义SQL' : '模型配置' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="75" align="center">
        <template #default="{ row }">
          <el-tag :type="row.status === '0' ? 'success' : 'danger'" size="small">
            {{ row.status === '0' ? '正常' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="remark" label="说明备注" min-width="160" show-overflow-tooltip />
    </el-table>

    <!-- 分页控件 -->
    <div class="pagination-footer">
      <div class="selected-tip">
        <span v-if="selectedRow">当前选中: <strong>{{ selectedRow.name }}</strong> ({{ selectedRow.code }})</span>
        <span v-else style="color: #94a3b8;">请在表格中点击单选或双击一行完成选择</span>
      </div>
      <el-pagination
        v-model:current-page="queryParams.pageNum"
        v-model:page-size="queryParams.pageSize"
        :page-sizes="[10, 20, 50, 100]"
        :total="total"
        layout="total, sizes, prev, pager, next"
        size="small"
        @size-change="fetchData"
        @current-change="fetchData"
      />
    </div>

    <!-- 底部操作按钮 -->
    <template #footer>
      <div class="dialog-footer">
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :disabled="!selectedRow" @click="handleConfirm">
          确定选择
        </el-button>
      </div>
    </template>

    <!-- 弹窗内部复用现成 DataServiceDialog 组件进行数据服务新增 -->
    <DataServiceDialog
      v-if="addDialogOpen"
      v-model="addDialogOpen"
      title="新建数据服务接口"
      :data="{}"
      @success="handleDataServiceCreated"
    />
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, reactive, defineAsyncComponent } from 'vue'
import { Search, Refresh, Plus } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { listDataService } from '@/api/lowCode/dataService'

// 动态复用系统已有组件 DataServiceDialog
const DataServiceDialog = defineAsyncComponent(
  () => import('@/components/lowCode/DataServiceDialog.vue')
)

const emit = defineEmits<{
  (e: 'select', service: { code: string; name: string; type?: string; remark?: string }): void
}>()

const visible = ref(false)
const loading = ref(false)
const tableList = ref<any[]>([])
const total = ref(0)
const selectedRow = ref<any>(null)
const initialCode = ref('')

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  name: '',
  code: '',
  type: '',
  status: '0'
})

// 复用组件弹窗状态
const addDialogOpen = ref(false)

async function fetchData() {
  loading.value = true
  try {
    const res: any = await listDataService(queryParams)
    tableList.value = res.rows || res.data?.rows || (Array.isArray(res.data) ? res.data : []) || []
    total.value = res.total || res.data?.total || tableList.value.length

    // 若有初始编码且未选中，高亮匹配行
    if (initialCode.value && !selectedRow.value) {
      const match = tableList.value.find(item => item.code === initialCode.value)
      if (match) {
        selectedRow.value = match
      }
    }
  } catch (e: any) {
    ElMessage.error('获取数据服务列表异常: ' + (e?.message || '网络错误'))
  } finally {
    loading.value = false
  }
}

function handleQuery() {
  queryParams.pageNum = 1
  fetchData()
}

function resetQuery() {
  queryParams.pageNum = 1
  queryParams.name = ''
  queryParams.code = ''
  queryParams.type = ''
  queryParams.status = '0'
  fetchData()
}

function handleCurrentChange(row: any) {
  if (row) {
    selectedRow.value = row
  }
}

function handleRowDblClick(row: any) {
  if (row) {
    selectedRow.value = row
    handleConfirm()
  }
}

function handleConfirm() {
  if (!selectedRow.value) {
    ElMessage.warning('请选择一项数据服务')
    return
  }
  emit('select', {
    code: selectedRow.value.code,
    name: selectedRow.value.name,
    type: selectedRow.value.type,
    remark: selectedRow.value.remark
  })
  visible.value = false
}

function handleOpenAddDialog() {
  addDialogOpen.value = true
}

function handleDataServiceCreated(newService?: any) {
  addDialogOpen.value = false
  ElMessage.success('数据服务添加成功！')
  // 刷新当前列表
  fetchData().then(() => {
    if (newService?.code) {
      const found = tableList.value.find(item => item.code === newService.code)
      if (found) {
        selectedRow.value = found
      }
    }
  })
}

// 暴露打开弹窗的 API
function open(currentCode?: string) {
  initialCode.value = currentCode || ''
  selectedRow.value = null
  visible.value = true
  queryParams.pageNum = 1
  fetchData()
}

defineExpose({
  open
})
</script>

<style scoped>
.ds-select-dialog :deep(.el-dialog__body) {
  padding: 12px 20px 8px 20px;
}
.ds-filter-bar {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 8px;
}
.filter-form :deep(.el-form-item) {
  margin-bottom: 8px;
  margin-right: 12px;
}
.pagination-footer {
  margin-top: 12px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.selected-tip {
  font-size: 12px;
  color: #334155;
}
.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
</style>
