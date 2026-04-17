<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryFormRef" size="small" :inline="true" v-show="showSearch"
      label-width="100px">
      <el-form-item label="流程编码" prop="flowCode">
        <el-input v-model="queryParams.flowCode" placeholder="请输入流程编码" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="流程名称" prop="flowName">
        <el-input v-model="queryParams.flowName" placeholder="请输入流程名称" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="流程类别" prop="category">
        <el-input v-model="queryParams.category" placeholder="请输入流程类别" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="流程版本" prop="version">
        <el-input v-model="queryParams.version" placeholder="请输入流程版本" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="Plus" size="mini" @click="handleAdd"
          v-hasPermi="['flow:definition:add']">新增</el-button>
        <el-button type="primary" plain icon="Plus" size="mini" @click="handleImport"
          v-hasPermi="['flow:definition:importDefinition']">导入流程定义</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="definitionList" @selection-change="handleSelectionChange"
      @sort-change="handleSortChange">
      <el-table-column type="selection" width="55" align="center" fixed />
      <el-table-column label="序号" width="50" align="center" key="id" prop="id">
        <template #default="scope">
          {{ scope.$index + 1 }}
        </template>
      </el-table-column>
      <el-table-column label="流程编码" align="center" prop="flowCode" width="150" sortable="custom"
        :show-overflow-tooltip="true" />
      <el-table-column label="流程名称" align="center" prop="flowName" sortable="custom" :show-overflow-tooltip="true" />
      <el-table-column label="流程版本" align="center" prop="version" width="100" sortable="custom"
        :show-overflow-tooltip="true">
        <template #default="scope">
          <el-tag>{{ scope.row.version }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="流程类别" align="center" prop="modelValue" sortable="custom" :show-overflow-tooltip="true">
        <template #default="scope">
          <el-tag v-if="scope.row.modelValue === 'CLASSICS'">经典模型</el-tag>
          <el-tag v-else-if="scope.row.modelValue === 'MIMIC'">仿钉钉模型</el-tag>
          <span v-else>{{ scope.row.modelValue }}</span>
        </template>
      </el-table-column>
      <el-table-column label="流程类别" align="center" prop="category" sortable="custom" :show-overflow-tooltip="true" />
      <el-table-column label="是否发布" align="center" prop="isPublish" width="140" sortable="custom"
        :show-overflow-tooltip="true">
        <template #default="scope">
          <dict-tag :options="is_publish" :value="scope.row.isPublish" />
        </template>
      </el-table-column>
      <el-table-column label="激活状态" align="center" prop="activityStatus" width="140" sortable="custom"
        :show-overflow-tooltip="true">
        <template #default="scope">
          <dict-tag :options="activity_status" :value="scope.row.activityStatus" />
        </template>
      </el-table-column>
      <el-table-column label="创建时间" align="center" prop="createTime" width="160" sortable="custom"
        :sort-orders="['descending', 'ascending']" :show-overflow-tooltip="true">
        <template #default="scope">
          <span>{{ proxy.parseTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="200" fixed="right" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button link type="primary" size="small" v-if="scope.row.isPublish === 0"
            @click="handleUpdate(scope.row.id)" v-hasPermi="['flow:definition:edit']">修改</el-button>
          <el-button link type="primary" size="small" @click="handleDesign(scope.row.id, true)"
            v-hasPermi="['flow:definition:queryDesign']">流程设计</el-button>
          <el-button link type="primary" size="small" @click="handleDesign(scope.row.id, true, true)"
            v-hasPermi="['flow:definition:queryDesign']">查看流程图</el-button>
          <el-button link type="primary" size="small" v-if="scope.row.isPublish === 0"
            @click="handlePublish(scope.row.id)" v-hasPermi="['flow:definition:publish']">发布</el-button>
          <el-button link type="primary" size="small" v-if="scope.row.isPublish === 1"
            @click="handleUpPublish(scope.row.id)" v-hasPermi="['flow:definition:upPublish']">取消发布</el-button>
          <el-button link type="primary" size="small" v-if="scope.row.activityStatus === 0"
            @click="toActive(scope.row.id)">激活</el-button>
          <el-button link type="primary" size="small" v-if="scope.row.activityStatus === 1"
            @click="toUnActive(scope.row.id)">挂起</el-button>
          <el-button link type="primary" size="small" @click="handleCopyDef(scope.row.id)"
            v-hasPermi="['flow:definition:upPublish']">复制流程</el-button>
          <el-button link type="primary" size="small" @click="handleExport(scope.row)"
            v-hasPermi="['flow:definition:exportDefinition']">导出流程</el-button>
          <el-button link type="primary" size="small" v-if="scope.row.isPublish === 0" @click="handleDelete(scope.row)"
            v-hasPermi="['flow:definition:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize" @pagination="getList" />

    <Dialog ref="dialogRef" @refresh="getList"></Dialog>

    <!-- 用户导入对话框 -->
    <el-dialog :title="upload.title" v-model="upload.open" width="400px" append-to-body>
      <el-upload ref="uploadRef" multiple :limit="20" accept=".json" :headers="upload.headers" :action="upload.url"
        :disabled="upload.isUploading" :on-progress="handleFileUploadProgress" :on-success="handleFileSuccess"
        :auto-upload="false" drag>
        <el-icon class="el-icon--upload"><upload-filled /></el-icon>
        <div class="el-upload__text">将文件拖到此处，或<em>点击上传</em></div>
        <template #tip>
          <div class="el-upload__tip text-center">
            <span>仅允许导入json格式文件。</span>
          </div>
        </template>
      </el-upload>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitFileForm">确 定</el-button>
          <el-button @click="upload.open = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <el-dialog title="流程图" v-model="flowChart" width="80%">
      <img :src="imgUrl" width="100%" style="margin:0 auto" />
    </el-dialog>
  </div>
</template>

<script setup name="Definition">
import {
  listDefinition,
  delDefinition,
  publish,
  unPublish,
  copyDef,
  active, unActive
} from '@/api/flow/definition'
import Dialog from "@/views/pc/flow/definition/dialog";
import { getToken } from '@/utils/auth'
import { ref, reactive, onMounted, onActivated, getCurrentInstance } from 'vue'
import { useRoute } from 'vue-router'

const { proxy } = getCurrentInstance();
const route = useRoute();
const { is_publish, activity_status } = proxy.useDict('is_publish', 'activity_status');

const loading = ref(true);
const imgUrl = ref("");
const flowChart = ref(false);
const uniqueId = ref("");
const ids = ref([]);
const single = ref(true);
const multiple = ref(true);
const showSearch = ref(true);
const total = ref(0);
const definitionList = ref([]);

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  flowCode: null,
  flowName: null,
  category: null,
  version: null,
});

const upload = reactive({
  open: false,
  title: "",
  isUploading: false,
  headers: { Authorization: "Bearer " + getToken() },
  url: import.meta.env.VITE_APP_BASE_API + "/flow/definition/importDefinition"
});

const dialogRef = ref(null);
const queryFormRef = ref(null);
const uploadRef = ref(null);

function getList() {
  loading.value = true;
  listDefinition(queryParams).then(response => {
    definitionList.value = response.rows;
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


function handleAdd() {
  dialogRef.value.show();
}

function handleUpdate(id) {
  dialogRef.value.show(id);
}

function handleDesign(id, onlyDesignShow, disabled) {
  const params = { pageNum: queryParams.pageNum, onlyDesignShow: onlyDesignShow, disabled: disabled };
  proxy.$tab.openPage("流程设计", '/flow/flow-design/index/' + id, params);
}

function handlePublish(id) {
  proxy.$modal.confirm('是否确认发布流程定义编号为"' + id + '"的数据项？').then(function () {
    return publish(id);
  }).then(() => {
    getList();
    proxy.$modal.msgSuccess("发布成功");
  }).catch(() => { });
}

function handleUpPublish(id) {
  proxy.$modal.confirm('是否确认取消发布流程定义编号为"' + id + '"的数据项？').then(function () {
    return unPublish(id);
  }).then(() => {
    getList();
    proxy.$modal.msgSuccess("取消成功");
  }).catch(() => { });
}

function handleDelete(row) {
  const deleteIds = row.id || ids.value;
  proxy.$modal.confirm('是否确认删除流程定义编号为"' + deleteIds + '"的数据项？').then(function () {
    return delDefinition(deleteIds);
  }).then(() => {
    getList();
    proxy.$modal.msgSuccess("删除成功");
  }).catch(() => { });
}

function handleCopyDef(id) {
  proxy.$modal.confirm('是否确认复制流程定义编号为"' + id + '"的数据项？').then(function () {
    return copyDef(id);
  }).then(() => {
    getList();
    proxy.$modal.msgSuccess("复制成功");
  }).catch(() => { });
}

function handleImport() {
  upload.title = "用户导入";
  upload.open = true;
}

function handleExport(row) {
  proxy.download('/flow/definition/exportDefinition/' + row.id, {
    ...queryParams
  }, row.flowCode + '_' + row.version + '.json')
}

function handleFileUploadProgress(event, file, fileList) {
  upload.isUploading = true;
}

function handleFileSuccess(response, file, fileList) {
  upload.open = false;
  upload.isUploading = false;
  uploadRef.value.clearFiles();
  proxy.$alert("<div style='overflow: auto;overflow-x: hidden;max-height: 70vh;padding: 10px 20px 0;'>" + response.msg + "</div>", "导入结果", { dangerouslyUseHTMLString: true });
  getList();
}

function submitFileForm() {
  uploadRef.value.submit();
}

function handleSortChange(column, prop, order) {
  queryParams.orderByColumn = column.prop;
  queryParams.isAsc = column.order;
  getList();
}

function toActive(id) {
  proxy.$modal.confirm('是否确认激活流程定义编号为"' + id + '"的数据项？').then(function () {
    return active(id);
  }).then(() => {
    getList();
    proxy.$modal.msgSuccess("激活成功");
  }).catch(() => { });
}

function toUnActive(id) {
  proxy.$modal.confirm('是否确认挂起流程定义编号为"' + id + '"的数据项？').then(function () {
    return unActive(id);
  }).then(() => {
    getList();
    proxy.$modal.msgSuccess("挂起成功");
  }).catch(() => { });
}

onMounted(() => {
  getList();
})

onActivated(() => {
  const time = route.query.t;
  if (time != null && time != uniqueId.value) {
    uniqueId.value = time;
    queryParams.pageNum = Number(route.query.pageNum);
    getList();
  }
});
</script>
