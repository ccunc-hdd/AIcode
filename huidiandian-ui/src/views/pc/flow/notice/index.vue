<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryFormRef" size="mini" :inline="true" v-show="showSearch" label-width="100px">
      <el-form-item label="任务名称" prop="nodeName">
        <el-input v-model="queryParams.nodeName" placeholder="请输入任务名称" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="流程状态" prop="flowStatus">
        <el-select v-model="queryParams.nodeType" placeholder="请选择流程状态" clearable>
          <el-option v-for="dict in flow_status" :key="dict.value" :label="dict.label" :value="dict.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="抄送人" prop="flowName">
        <el-input v-model="queryParams.flowName" placeholder="请输入任抄送人" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>
    <el-table v-loading="loading" :data="instanceList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" fixed />
      <el-table-column label="序号" width="55" align="center" key="id" prop="id">
        <template #default="scope">
          {{ scope.$index + 1 }}
        </template>
      </el-table-column>
      <el-table-column label="流程实例id" width="100" align="center" prop="id" :show-overflow-tooltip="true" />
      <el-table-column label="流程名称" align="center" prop="flowName" :show-overflow-tooltip="true" />
      <el-table-column label="任务名称" align="center" prop="nodeName" :show-overflow-tooltip="true" />
      <el-table-column label="抄送人" align="center" prop="approver" :show-overflow-tooltip="true" />
      <el-table-column label="流程状态" align="center" prop="flowStatus" :show-overflow-tooltip="true">
        <template #default="scope">
          <dict-tag :options="flow_status" :value="scope.row.flowStatus" />
        </template>
      </el-table-column>
      <el-table-column label="创建时间" align="center" prop="createTime" width="160" :show-overflow-tooltip="true">
        <template #default="scope">
          <span>{{ proxy.parseTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="240" fixed="right" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button link type="primary" size="small" @click="toFlowImage(scope.row.id)">流程图</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize" @pagination="getList" />

    <component :is="approve" v-model="businessId" :taskId="taskId" @refresh="getList"></component>

    <el-dialog title="流程图" width="70%" v-model="flowChart" append-to-body>
      <WarmChart :insId="insId"></WarmChart>
    </el-dialog>
  </div>
</template>

<script setup name="Notice">
import * as api from "@/api/flow/execute";
import WarmChart from "@/views/pc/flow/definition/warm_chart.vue";
import { ref, reactive, shallowRef, defineAsyncComponent, getCurrentInstance, onMounted } from 'vue'

const { proxy } = getCurrentInstance();
const { flow_status } = proxy.useDict('flow_status');

const loading = ref(true);
const insId = ref(null);
const flowChart = ref(false);
const ids = ref([]);
const single = ref(true);
const multiple = ref(true);
const showSearch = ref(true);
const total = ref(0);
const instanceList = ref([]);
const approve = shallowRef(null);
const taskId = ref("");
const businessId = ref("");
const queryFormRef = ref(null);

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  nodeName: null,
  flowStatus: null,
  nodeType: null,
  approver: null,
  flowName: null,
  createTime: null,
});

// 排除 _local：本地开发挂载源码，不进入 build:prod 产物
const modules = import.meta.glob(['../../../**/*.vue', '!../../../**/dynamic/_local/**/*.vue'])

/** 查询流程实例列表 */
function getList() {
  loading.value = true;
  api.copyPage(queryParams).then(response => {
    instanceList.value = response.rows;
    total.value = response.total;
    loading.value = false;
  });
}

function handleQuery() {
  queryParams.pageNum = 1;
  getList();
}

function resetQuery() {
  proxy.resetForm("queryFormRef");
  handleQuery();
}

function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id)
  single.value = selection.length !== 1
  multiple.value = !selection.length
}

/** 办理按钮操作 */
function handle(row) {
  taskId.value = row.id
  businessId.value = row.businessId
  if (row.formCustom == 'N' && row.formPath) {
    const path = `../../../${row.formPath}`
    if (modules[path]) {
      approve.value = defineAsyncComponent(modules[path])
    }
  }
}

function toFlowImage(instanceId) {
  insId.value = instanceId;
  flowChart.value = true
}

onMounted(() => {
  getList();
})
</script>
