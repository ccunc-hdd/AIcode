<template>
  <div class="app-container">
    <el-table :data="taskList" v-loading="loading">
      <el-table-column label="序号" width="50" align="center" key="id" prop="id">
        <template #default="scope">
          {{ scope.$index + 1 }}
        </template>
      </el-table-column>
      <el-table-column label="开始节点名称" align="center" prop="nodeName" :show-overflow-tooltip="true" />
      <el-table-column label="结束节点名称" align="center" prop="targetNodeName" :show-overflow-tooltip="true" />
      <el-table-column label="审批人" align="center" prop="approver" :show-overflow-tooltip="true" />
      <el-table-column label="协作类型" align="center" prop="cooperateType" :show-overflow-tooltip="true">
        <template #default="scope">
          <dict-tag :options="cooperate_type" :value="scope.row.cooperateType" />
        </template>
      </el-table-column>
      <el-table-column label="协作人" align="center" prop="collaborator" :show-overflow-tooltip="true" />
      <!--       <el-table-column label="流转类型" align="center" prop="skipType" :show-overflow-tooltip="true">
              <template #default="scope">
                <el-tag v-if="scope.row.skipType==='PASS'">通过</el-tag>
                <el-tag v-if="scope.row.skipType==='REJECT'" type="danger">退回</el-tag>
                <el-tag v-if="scope.row.skipType==='NONE'" type="info">无动作</el-tag>
              </template>
            </el-table-column> -->
      <el-table-column label="流程状态" align="center" prop="flowStatus" :show-overflow-tooltip="true">
        <template #default="scope">
          <dict-tag :options="flow_status" :value="scope.row.flowStatus" />
        </template>
      </el-table-column>
      <el-table-column label="审批意见" align="center" prop="message" :show-overflow-tooltip="true" />
      <el-table-column label="创建时间" align="center" prop="createTime" width="160" :show-overflow-tooltip="true">
        <template #default="scope">
          <span>{{ proxy.parseTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
      <!-- <el-table-column label="业务详情" align="center" width="100">
        <template #default="scope">
          <el-button link type="primary" size="small" v-if="scope.row.ext || scope.row.formPath" @click="handle(scope.row)">查看</el-button>
        </template>
      </el-table-column> -->
      <!-- <el-table-column label="操作" align="center" width="110" fixed="right" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button link type="primary" size="small" v-if="scope.row.nodeType === 1 && scope.row.formCustom === 'Y' && !(scope.row.formPath && scope.row.formPath.includes(':'))"
            @click="handleForm(scope.row)">查看</el-button>
        </template>
      </el-table-column> -->
    </el-table>
    <component v-if="approve" :is="approve" v-model="businessId" :taskId="taskId" :infoVo="infoVo"
      @refresh="fetchTaskList"></component>
    <formDialog v-if="showFormDialog" :disabled="true" :formName="'查看'" v-model="showFormDialog" :showApproval="false"
      :taskId="taskId" :type="'1'"></formDialog>
  </div>
</template>

<script setup name="DoneList">
import { doneList } from '@/api/flow/execute';
import formDialog from "@/views/pc/form/definition/formDialog";
import { ref, onMounted, onActivated, shallowRef, defineAsyncComponent, getCurrentInstance } from 'vue'
import { useRoute } from 'vue-router'

const { proxy } = getCurrentInstance();
const route = useRoute();
const { flow_status, cooperate_type } = proxy.useDict('flow_status', 'cooperate_type');

const loading = ref(true);
const instanceId = ref("");
const formPath = ref("");
// 历史任务记录表格数据
const taskList = ref([]);
const taskId = ref("");
const businessId = ref("");
const approve = shallowRef(null);
const infoVo = ref(null);
const showFormDialog = ref(false);

// 排除 _local：本地开发挂载源码，不进入 build:prod 产物
const modules = import.meta.glob(['../../../../**/*.vue', '!../../../../**/dynamic/_local/**/*.vue'])

/** 查询任务列表 */
function fetchTaskList() {
  loading.value = true;
  doneList(instanceId.value).then(response => {
    taskList.value = response.data;
    loading.value = false;
  });
}

/** 业务详情按钮 */
function handle(row) {
  // 设置任务ID和业务ID
  taskId.value = row.id;
  businessId.value = row.businessId;

  // 获取或设置infoVo数据
  // 解析ext字段的JSON数据
  if (row.ext) {
    try {
      const parsedExt = JSON.parse(row.ext);
      infoVo.value = { ...parsedExt };
    } catch (e) {
      console.error('Invalid ext JSON format:', row.ext);
    }
  }
  // 获取或设置formPath路径
  const rowFormPath = row.formPath || formPath.value;
  // 如果存在formPath，则动态加载组件
  if (rowFormPath) {
    if (rowFormPath.includes(':')) {
      // 低代码表单拦截
      approve.value = defineAsyncComponent(() => import('@/views/pc/lowCode/approve/index.vue'))
    } else {
      const path = `../../../../${rowFormPath}`
      if (modules[path]) {
        approve.value = defineAsyncComponent(modules[path])
      }
    }
  } else {
    approve.value = null;
  }
}

/** 查看表单详情 */
function handleForm(id) {
  // console.log(id)
  taskId.value = id;
  showFormDialog.value = true;
}

onActivated(() => {
  instanceId.value = route.params.id;
  formPath.value = route.query.formPath;
  infoVo.value = route.query.infoVo; // 接收传递过来的infoVo
  fetchTaskList();
});
</script>
