<template>
  <div class="lc-todo-list" :class="customClass" :style="customStyle">
    <!-- 简易版本 -->
    <div v-if="simple" class="simple-version">
      <div v-loading="loading" class="simple-list">
        <div
          v-for="(item, index) in instanceList"
          :key="item.id"
          class="simple-item"
          :class="{ 'is-active': taskId === item.id }"
          @click="handle(item, false)"
        >
          <div class="simple-item-title">{{ item.nodeName }}</div>
          <div class="simple-item-time">{{ parseTime(item.createTime) }}</div>
        </div>
        <el-empty v-if="instanceList.length === 0 && !loading" description="暂无待办任务" />
      </div>
    </div>

    <!-- 完整版本 -->
    <template v-else>
      <el-form :model="queryParams" ref="queryFormRef" size="small" :inline="true" class="query-form">
        <el-form-item label="任务名称" prop="nodeName">
          <el-input v-model="queryParams.nodeName" placeholder="请输入任务名称" clearable style="width: 200px" />
        </el-form-item>
        <el-form-item label="流程状态" prop="flowStatus">
          <el-select v-model="queryParams.flowStatus" placeholder="请选择流程状态" clearable style="width: 200px">
            <el-option v-for="dict in flow_status" :key="dict.value" :label="dict.label" :value="dict.value" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
          <el-button icon="Refresh" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>

      <el-table v-loading="loading" :data="instanceList" border style="width: 100%">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column label="序号" width="60" align="center">
          <template #default="{ $index }">{{ $index + 1 }}</template>
        </el-table-column>
        <el-table-column label="流程名称" prop="flowName" align="center" :show-overflow-tooltip="true" min-width="150" />
        <el-table-column label="任务名称" prop="nodeName" align="center" :show-overflow-tooltip="true" min-width="150" />
        <el-table-column label="审批人" prop="approver" align="center" width="100" />
        <el-table-column label="流程状态" prop="flowStatus" align="center" width="100">
          <template #default="{ row }">
            <dict-tag :options="flow_status" :value="row.flowStatus" />
          </template>
        </el-table-column>
        <el-table-column label="激活状态" prop="activityStatus" align="center" width="100">
          <template #default="{ row }">
            <dict-tag :options="activity_status" :value="row.activityStatus" />
          </template>
        </el-table-column>
        <el-table-column label="创建时间" prop="createTime" align="center" width="180">
          <template #default="{ row }">
            <span>{{ parseTime(row.createTime) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" width="280" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="handle(row, false)">办理</el-button>
            <el-button link type="primary" size="small" @click="handle(row, true)">任意跳转</el-button>
            <el-button link type="primary" size="small" @click="transferShow(row, '转办')">转办</el-button>
            <el-button link type="primary" size="small" @click="toFlowImage(row.instanceId)">流程图</el-button>
          </template>
        </el-table-column>
      </el-table>

      <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
        v-model:limit="queryParams.pageSize" @pagination="getList" />
    </template>

    <component :is="approve" v-model="businessId" :type="'0'" :taskId="taskId" :showAnyNode="showAnyNode"
      :formId="formPath" @refresh="getList" />

    <el-dialog title="流程图" width="70%" v-model="flowChart" append-to-body>
      <WarmChart :insId="insId" />
    </el-dialog>

    <el-dialog :title="`${dialogTitle}用户选择`" v-if="userVisible" v-model="userVisible" width="80%" append-to-body>
      <selectUser :postParams="postParams" :type="dialogTitle" v-model:selectUser="form.assigneePermission"
        v-model:userVisible="userVisible" @handleUserSelect="handleUserSelect" />
    </el-dialog>
  </div>
</template>

<script setup name="LcTodoList">
import * as flowApi from '@/api/flow/execute'
import { active, unActive } from '@/api/flow/execute'
import selectUser from '@/views/pc/components/selectUser'
import WarmChart from '@/views/pc/flow/definition/warm_chart.vue'
import { ref, reactive, shallowRef, getCurrentInstance, onMounted, defineAsyncComponent } from 'vue'

const props = defineProps({
  customClass: { type: String, default: '' },
  customStyle: { type: [String, Object], default: '' },
  simple: {
    type: Boolean,
    default: false
  },
  tableName: {
    type: String,
    default: ''
  }
})

const { proxy } = getCurrentInstance()
const { flow_status, activity_status } = proxy.useDict('flow_status', 'activity_status')

const loading = ref(false)
const flowChart = ref(false)
const insId = ref(null)
const total = ref(0)
const instanceList = ref([])
const approve = shallowRef(null)
const taskId = ref('')
const businessId = ref('')
const formPath = ref('')
const showAnyNode = ref(false)
const queryFormRef = ref(null)

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  nodeName: null,
  flowStatus: null,
  approver: null,
  createTime: null
})

const form = reactive({
  assigneePermission: []
})

const dialogTitle = ref('')
const postParams = ref({})
const userVisible = ref(false)

const parseTime = (time) => {
  if (!time) return ''
  return proxy.parseTime ? proxy.parseTime(time) : time
}

const getList = () => {
  loading.value = true
  queryParams.bizData = props.tableName || undefined
  flowApi.toDoPage(queryParams).then(response => {
    instanceList.value = response.rows || []
    total.value = response.total || 0
    loading.value = false
    // 解包后/首屏：当前无选中时默认办理第一条，避免右侧审批区空白
    const first = instanceList.value[0]
    const stillSelected = taskId.value && instanceList.value.some(item => item.id === taskId.value)
    if (first && !stillSelected) {
      handle(first, false)
    }
  }).catch(() => {
    loading.value = false
  })
}

const handleQuery = () => {
  queryParams.pageNum = 1
  getList()
}

const resetQuery = () => {
  proxy.resetForm('queryFormRef')
  handleQuery()
}

// 排除 _local：本地开发挂载源码，不进入 build:prod 产物
const modules = import.meta.glob(['../../../**/*.vue', '!../../../**/dynamic/_local/**/*.vue'])

const handle = (row, showAnyNodeVal) => {
  taskId.value = row.id
  businessId.value = row.businessId
  showAnyNode.value = showAnyNodeVal
  if (!row.formPath) {
    row.formPath = 'system/leave/approve.vue'
  }
  if (row.businessId && row.businessId.includes(':')) {
    formPath.value = row.formPath
    approve.value = defineAsyncComponent(() => import('@/views/pc/lowCode/approve/index.vue'))
  } else if (row.formCustom === 'N') {
    const path = `../../../${row.formPath}`
    if (modules[path]) {
      approve.value = defineAsyncComponent(modules[path])
    }
  } else if (row.formCustom === 'Y') {
    formPath.value = row.formPath
    approve.value = defineAsyncComponent(() => import('@/views/pc/form/definition/formDialog.vue'))
  }
}

const toFlowImage = (instanceId) => {
  insId.value = instanceId
  flowChart.value = true
}

const transferShow = (row, title) => {
  form.assigneePermission = null
  taskId.value = row.id
  dialogTitle.value = title
  flowApi.getTaskById(taskId.value).then(res => {
    form.assigneePermission = res.data.assigneePermission ? res.data.assigneePermission.split(',') : []
  })
  userVisible.value = true
  let operatorTypeObj = {
    '转办': '1',
    '加签': '6',
    '委派': '3',
    '减签': '7'
  }
  postParams.value = {
    taskId: row.id,
    operatorType: operatorTypeObj[title]
  }
}

const handleUserSelect = (checkedItemList) => {
  form.assigneePermission = checkedItemList.map(e => e.userId)
  let assigneePermission = JSON.parse(JSON.stringify(form.assigneePermission))
  let operatorTypeObj = {
    '转办': '2',
    '加签': '6',
    '委派': '3',
    '减签': '7'
  }
  flowApi.interactiveType(taskId.value, Array.isArray(assigneePermission) ? assigneePermission.join(',') : assigneePermission, operatorTypeObj[dialogTitle.value])
    .then(() => {
      proxy.$modal.msgSuccess(`${dialogTitle.value}成功`)
      getList()
    })
}

const toActive = (instanceId) => {
  proxy.$modal.confirm('是否确认激活流程编号为"' + instanceId + '"的数据项？').then(() => {
    return active(instanceId)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess('激活成功')
  }).catch(() => {})
}

const toUnActive = (instanceId) => {
  proxy.$modal.confirm('是否确认挂起流程编号为"' + instanceId + '"的数据项？').then(() => {
    return unActive(instanceId)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess('挂起成功')
  }).catch(() => {})
}

onMounted(() => {
  getList()
})
</script>

<style scoped>
.lc-todo-list {
  width: 100%;
}

.query-form {
  margin-bottom: 16px;
}

/* 简易版本样式 */
.simple-version {
  width: 100%;
}

.simple-list {
  width: 100%;
}

.simple-item {
  padding: 16px;
  border-bottom: 1px solid var(--el-border-color-lighter);
  cursor: pointer;
  transition: background-color 0.2s;
}

.simple-item:hover {
  background-color: var(--el-fill-color-light);
}

.simple-item.is-active {
  background-color: var(--el-color-primary-light-9);
}

.simple-item-title {
  font-size: 14px;
  color: var(--el-text-color-primary);
  margin-bottom: 8px;
  font-weight: 500;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.simple-item-time {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}
</style>
