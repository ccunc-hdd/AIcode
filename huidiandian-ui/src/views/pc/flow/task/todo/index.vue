<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryFormRef" size="mini" :inline="true" v-show="showSearch" label-width="100px">
      <el-form-item label="任务名称" prop="nodeName">
        <el-input v-model="queryParams.nodeName" placeholder="请输入任务名称" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="流程状态" prop="flowStatus">
        <el-select v-model="queryParams.flowStatus" placeholder="请选择流程状态" clearable>
          <el-option v-for="dict in flow_status" :key="dict.value" :label="dict.label" :value="dict.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="创建时间" prop="createTime">
        <el-date-picker clearable size="small" v-model="queryParams.createTime" type="datetime"
          value-format="YYYY-MM-DD HH:mm:ss" placeholder="选择创建时间">
        </el-date-picker>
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
      <el-table-column label="id" width="100" align="center" prop="id" :show-overflow-tooltip="true" />
      <el-table-column label="流程名称" align="center" prop="flowName" :show-overflow-tooltip="true" />
      <el-table-column label="任务名称" width="200" align="center" prop="nodeName" :show-overflow-tooltip="true" />
      <el-table-column label="审批人" align="center" prop="approver" :show-overflow-tooltip="true" />
      <el-table-column label="转办人" align="center" prop="transferredBy" :show-overflow-tooltip="true" />
      <el-table-column label="委派人" align="center" prop="delegate" :show-overflow-tooltip="true" />
      <el-table-column label="流程状态" align="center" prop="flowStatus" :show-overflow-tooltip="true">
        <template #default="scope">
          <dict-tag :options="flow_status" :value="scope.row.flowStatus" />
        </template>
      </el-table-column>
      <el-table-column label="激活状态" align="center" prop="activityStatus" width="140" sortable="custom"
        :show-overflow-tooltip="true">
        <template #default="scope">
          <dict-tag :options="activity_status" :value="scope.row.activityStatus" />
        </template>
      </el-table-column>
      <el-table-column label="创建时间" align="center" prop="createTime" width="160" :show-overflow-tooltip="true">
        <template #default="scope">
          <span>{{ proxy.parseTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="240" fixed="right" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button link type="primary" size="small" @click="handle(scope.row, false)"
            v-hasPermi="['flow:execute:handle']">办理</el-button>
          <el-button link type="primary" size="small" @click="handle(scope.row, true)"
            v-hasPermi="['flow:execute:handle']">任意跳转</el-button>
          <el-button link type="primary" size="small" @click="transferShow(scope.row, '转办')"
            v-hasPermi="['flow:execute:handle']">转办</el-button>
          <el-button link type="primary" size="small" @click="transferShow(scope.row, '加签')"
            v-hasPermi="['flow:execute:handle']">加签</el-button>
          <el-button link type="primary" size="small" @click="transferShow(scope.row, '委派')"
            v-hasPermi="['flow:execute:handle']">委派</el-button>
          <el-button link type="primary" size="small" @click="transferShow(scope.row, '减签')"
            v-hasPermi="['flow:execute:handle']">减签</el-button>
          <el-button link type="primary" size="small" v-if="scope.row.activityStatus === 0"
            @click="toActive(scope.row.instanceId)">激活</el-button>
          <el-button link type="primary" size="small" v-if="scope.row.activityStatus === 1"
            @click="toUnActive(scope.row.instanceId)">挂起</el-button>
          <el-button link type="primary" size="small" @click="toFlowImage(scope.row.instanceId)">流程图</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize" @pagination="getList" />

    <component :is="approve" v-model="businessId" :type="'0'" :taskId="taskId" :showAnyNode="showAnyNode"
      :formId="formPath" @refresh="getList"></component>

    <el-dialog title="流程图" width="70%" v-model="flowChart" append-to-body>
      <WarmChart :insId="insId"></WarmChart>
    </el-dialog>

    <!-- 权限标识：选择用户 -->
    <el-dialog :title="`${dialogTitle}用户选择`" v-if="userVisible" v-model="userVisible" width="80%" append-to-body>
      <selectUser :postParams="postParams" :type="dialogTitle" v-model:selectUser="form.assigneePermission"
        v-model:userVisible="userVisible" @handleUserSelect="handleUserSelect"></selectUser>
    </el-dialog>
  </div>
</template>

<script setup name="Todo">
import * as api from "@/api/flow/execute";
import { active, unActive } from "@/api/flow/execute";
import selectUser from "@/views/pc/components/selectUser";
import WarmChart from "@/views/pc/flow/definition/warm_chart.vue";
import { ref, reactive, shallowRef, defineAsyncComponent, getCurrentInstance, onMounted } from 'vue'

const { proxy } = getCurrentInstance();
const { flow_status, activity_status } = proxy.useDict('flow_status', 'activity_status');

const loading = ref(true);
const flowChart = ref(false);
const insId = ref(null);
const ids = ref([]);
const single = ref(true);
const multiple = ref(true);
const showSearch = ref(true);
const total = ref(0);
const instanceList = ref([]);
const approve = shallowRef(null);
const taskId = ref("");
const businessId = ref("");
const formPath = ref("");
const showAnyNode = ref(false);
const queryFormRef = ref(null);

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  nodeName: null,
  flowStatus: null,
  approver: null,
  createTime: null,
});

const form = reactive({
  assigneePermission: []
});

const rules = reactive({
  assigneePermission: [
    { required: true, message: "请选择", trigger: "change" }
  ],
});

const dialogTitle = ref("");
const postParams = ref({});
const userVisible = ref(false);

/** 查询流程实例列表 */
function getList() {
  loading.value = true;
  api.toDoPage(queryParams).then(response => {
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

// 排除 _local：本地开发挂载源码，不进入 build:prod 产物
const modules = import.meta.glob(['../../../**/*.vue', '!../../../**/dynamic/_local/**/*.vue'])

/** 办理按钮操作 */
function handle(row, showAnyNodeVal) {
  taskId.value = row.id
  businessId.value = row.businessId
  showAnyNode.value = showAnyNodeVal
  if (!row.formPath) {
    row.formPath = 'system/leave/approve.vue'
  }
  if (row.businessId && row.businessId.includes(':')) {
    formPath.value = row.formPath;
    approve.value = defineAsyncComponent(() => import(`@/views/pc/lowCode/approve/index.vue`))
  } else if (row.formCustom == 'N') {
    const path = `../../../${row.formPath}`
    if (modules[path]) {
      approve.value = defineAsyncComponent(modules[path])
    }
  } else if (row.formCustom === "Y") {
    formPath.value = row.formPath;
    approve.value = defineAsyncComponent(() => import(`@/views/pc/form/definition/formDialog.vue`))
  }
}

function toFlowImage(instanceId) {
  insId.value = instanceId;
  flowChart.value = true;
}

function transferShow(row, title) {
  form.assigneePermission = null;
  taskId.value = row.id;
  dialogTitle.value = title;
  api.getTaskById(taskId.value).then(res => {
    form.assigneePermission = res.data.assigneePermission ? res.data.assigneePermission.split(",") : [];
  });
  userVisible.value = true;
  let operatorTypeObj = {
    "转办": "1",
    "加签": "6",
    "委派": "3",
    "减签": "7"
  };
  postParams.value = {
    taskId: row.id,
    operatorType: operatorTypeObj[title]
  };
}

function handleUserSelect(checkedItemList) {
  form.assigneePermission = checkedItemList.map(e => e.userId);
  let assigneePermission = JSON.parse(JSON.stringify(form.assigneePermission));
  let operatorTypeObj = {
    "转办": "2",
    "加签": "6",
    "委派": "3",
    "减签": "7"
  };
  api.interactiveType(taskId.value, Array.isArray(assigneePermission) ? assigneePermission.join(',') : assigneePermission, operatorTypeObj[dialogTitle.value])
    .then(() => {
      proxy.$modal.msgSuccess(`${dialogTitle.value}成功`);
      getList();
    });
}

function toActive(instanceId) {
  proxy.$modal.confirm('是否确认激活流程编号为"' + instanceId + '"的数据项？').then(function () {
    return active(instanceId);
  }).then(() => {
    getList();
    proxy.$modal.msgSuccess("激活成功");
  }).catch(() => { });
}

function toUnActive(instanceId) {
  proxy.$modal.confirm('是否确认挂起流程编号为"' + instanceId + '"的数据项？').then(function () {
    return unActive(instanceId);
  }).then(() => {
    getList();
    proxy.$modal.msgSuccess("挂起成功");
  }).catch(() => { });
}

onMounted(() => {
  getList();
})
</script>
