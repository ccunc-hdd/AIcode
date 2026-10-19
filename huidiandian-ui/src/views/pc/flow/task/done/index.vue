<template>
  <div class="app-container">
    <!-- 搜索表单 -->
    <el-form :model="queryParams" ref="queryFormRef" size="mini" :inline="true" v-show="showSearch" label-width="100px">
      <!-- 任务名称输入框 -->
      <el-form-item label="任务名称" prop="nodeName">
        <el-input v-model="queryParams.nodeName" placeholder="请输入任务名称" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <!-- 流程状态选择框 -->
      <el-form-item label="流程状态" prop="flowStatus">
        <el-select v-model="queryParams.flowStatus" placeholder="请选择流程状态" clearable>
          <el-option v-for="dict in flow_status" :key="dict.value" :label="dict.label" :value="dict.value" />
        </el-select>
      </el-form-item>
      <!-- 审批时间选择器 -->
      <el-form-item label="审批时间" prop="createTime">
        <el-date-picker clearable size="small" v-model="queryParams.createTime" type="datetime"
          value-format="YYYY-MM-DD HH:mm:ss" placeholder="选择创建时间">
        </el-date-picker>
      </el-form-item>
      <!-- 搜索和重置按钮 -->
      <el-form-item>
        <el-button type="primary" icon="Search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>
    <!-- 流程实例表格 -->
    <el-table :data="instanceList" v-loading="loading">
      <!-- 表格列定义 -->
      <el-table-column type="selection" width="55" align="center" fixed />
      <el-table-column label="序号" width="55" align="center" key="id" prop="id">
        <template #default="scope">
          {{ scope.$index + 1 }}
        </template>
      </el-table-column>
      <el-table-column label="流程实例id" align="center" prop="instanceId" :show-overflow-tooltip="true" />
      <el-table-column label="流程名称" align="center" prop="flowName" :show-overflow-tooltip="true" />
      <el-table-column label="任务名称" align="center" prop="nodeName" :show-overflow-tooltip="true" />
      <el-table-column label="审批人" align="center" prop="approver" :show-overflow-tooltip="true" />
      <el-table-column label="协作类型" align="center" prop="cooperateType" :show-overflow-tooltip="true">
        <template #default="scope">
          <dict-tag :options="cooperate_type" :value="scope.row.cooperateType" />
        </template>
      </el-table-column>
      <el-table-column label="协作人" align="center" prop="collaborator" :show-overflow-tooltip="true" />
      <el-table-column label="流程状态" align="center" prop="flowStatus" :show-overflow-tooltip="true">
        <template #default="scope">
          <dict-tag :options="flow_status" :value="scope.row.flowStatus" />
        </template>
      </el-table-column>
      <el-table-column label="审批时间" align="center" prop="createTime" width="160" :show-overflow-tooltip="true">
        <template #default="scope">
          <span>{{ proxy.parseTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="110" fixed="right" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button link type="primary" size="small"
            @click="showDoneList(scope.row.instanceId, scope.row.formPath, scope.row.infoVo)"
            v-hasPermi="['flow:execute:doneList']">审批记录</el-button>
          <el-button link type="primary" size="small" @click="toFlowImage(scope.row.instanceId)">流程图</el-button>
          <el-button link type="primary" size="small" v-if="scope.row.ext" @click="handle(scope.row)">查看</el-button>
          <!-- <el-button link type="primary" size="small" @click="handleComponent">多组件加载</el-button> -->
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize" @pagination="getList" />

    <el-dialog title="流程图" width="70%" v-model="flowChart" append-to-body>
      <WarmChart :insId="insId"></WarmChart>
    </el-dialog>

    <component v-if="approve" :is="approve" :businessId="businessId" :taskId="taskId" :infoVo="infoVo"
      @refresh="getList">
    </component>
    <!-- 动态加载的组件 -->
    <el-dialog title="审批详情" v-model="approveDialogVisible" width="80%">
      <component :is="dynamicComponent" v-if="dynamicComponent" :infoVo="infoVo" :taskId="taskId" :disabled="false" />
    </el-dialog>
    <!-- 多组件加载 -->
    <el-dialog title="多组件加载" v-model="componentVisible" width="80%">
      <component v-for="(item, index) in componentList" :key="index" :is="item.approve"></component>
    </el-dialog>
  </div>
</template>

<script setup name="Done">
import { donePage } from "@/api/flow/execute";
import WarmChart from "@/views/pc/flow/definition/warm_chart.vue";
import { ref, reactive, shallowRef, defineAsyncComponent, getCurrentInstance, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getAppPath } from "@/utils/huidiandian";

const { proxy } = getCurrentInstance();
const router = useRouter();
const { flow_status, cooperate_type } = proxy.useDict('flow_status', 'cooperate_type');

const loading = ref(true);
const showSearch = ref(true);
const flowChart = ref(false);
const insId = ref(null);
const total = ref(0);
const instanceList = ref([]);
const queryFormRef = ref(null);

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  nodeName: null,
  flowStatus: null,
  createBy: null,
  createTime: null,
});

const approve = shallowRef(null);
const dynamicComponent = shallowRef(null);
const approveDialogVisible = ref(false);
const infoVo = ref(null);
const taskId = ref(null);
const businessId = ref(null);
const componentVisible = ref(false);
const componentList = ref([]);

// 排除 _local：本地开发挂载源码，不进入 build:prod 产物
const modules = import.meta.glob(['../../../../**/*.vue', '!../../../../**/dynamic/_local/**/*.vue'])
const views = import.meta.glob(['../../../**/*.vue', '!../../../**/dynamic/_local/**/*.vue'])

/** 查询流程实例列表 */
function getList() {
  loading.value = true;
  donePage(queryParams).then(response => {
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

function showDoneList(instanceId, formPath, infoVoVal) {
  const params = { disabled: false, pageNum: queryParams.pageNum, formPath, infoVo: infoVoVal };
  router.push({ path: getAppPath(`/done/done-list/index/${instanceId}`), query: params });
}

function toFlowImage(instanceId) {
  insId.value = instanceId;
  flowChart.value = true
}

function handle(row) {
  taskId.value = row.id;
  businessId.value = row.businessId;

  if (row.ext) {
    try {
      const parsedExt = JSON.parse(row.ext);
      infoVo.value = { ...parsedExt };
    } catch (e) {
      console.error('Invalid ext JSON format:', row.ext);
    }
  }
  const formPath = row.formPath;

  if (formPath) {
    const path = `../../../../${formPath}`
    if (modules[path]) {
      approve.value = defineAsyncComponent(modules[path])
    }
  } else {
    approve.value = null;
  }
}

function handleComponent() {
  const rolePath = `../../../system/role/index.vue`
  const userPath = `../../../system/user/index.vue`

  if (views[rolePath]) {
    componentList.value.push({ approve: defineAsyncComponent(views[rolePath]) });
  }
  if (views[userPath]) {
    componentList.value.push({ approve: defineAsyncComponent(views[userPath]) });
  }
  componentVisible.value = true;
}

onMounted(() => {
  getList();
})
</script>
