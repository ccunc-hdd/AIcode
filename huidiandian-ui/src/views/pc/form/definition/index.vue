<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryFormRef" size="mini" :inline="true" v-show="showSearch" label-width="100px">
      <el-form-item label="表单编码" prop="formCode">
        <el-input v-model="queryParams.formCode" placeholder="请输入表单编码" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="表单名称" prop="formName">
        <el-input v-model="queryParams.formName" placeholder="请输入表单名称" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="表单版本" prop="version">
        <el-input v-model="queryParams.version" placeholder="请输入表单版本" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="Plus" size="mini" @click="handleAdd"
          v-hasPermi="['form:definition:add']">新增</el-button>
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
      <el-table-column label="表单编码" align="center" prop="formCode" sortable="custom" :show-overflow-tooltip="true" />
      <el-table-column label="表单名称" align="center" prop="formName" sortable="custom" :show-overflow-tooltip="true" />
      <el-table-column label="表单版本" align="center" prop="version" sortable="custom" :show-overflow-tooltip="true">
        <template #default="scope">
          <el-tag>{{ scope.row.version }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="是否发布" align="center" prop="isPublish" sortable="custom" :show-overflow-tooltip="true">
        <template #default="scope">
          <dict-tag :options="is_publish" :value="scope.row.isPublish" />
        </template>
      </el-table-column>
      <el-table-column label="创建时间" align="center" prop="createTime" sortable="custom"
        :sort-orders="['descending', 'ascending']" :show-overflow-tooltip="true">
        <template #default="scope">
          <span>{{ proxy.parseTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" fixed="right" width="230" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button v-if="scope.row.formType === 0" link type="primary" size="small" @click="handleDesign(scope.row)"
            v-hasPermi="['form:design:queryDesign']">表单设计</el-button>
          <el-button link type="primary" size="small" v-if="scope.row.isPublish === 0"
            @click="handlePublish(scope.row.id)" v-hasPermi="['form:definition:publish']">发布</el-button>
          <el-button link type="primary" size="small" v-if="scope.row.isPublish === 1"
            @click="handleUpPublish(scope.row.id)" v-hasPermi="['form:definition:upPublish']">取消发布</el-button>
          <el-button link type="primary" size="small" @click="handleCopyDef(scope.row.id)"
            v-hasPermi="['form:definition:upPublish']">复制表单</el-button>
          <el-button link type="primary" size="small" v-if="scope.row.isPublish === 0"
            @click="handleUpdate(scope.row.id)" v-hasPermi="['form:definition:edit']">修改</el-button>
          <el-button link type="primary" size="small" v-if="scope.row.isPublish === 0" @click="handleDelete(scope.row)"
            v-hasPermi="['form:definition:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize" @pagination="getList" />
    <Dialog ref="dialogRef" @refresh="getList"></Dialog>
    <formDialog v-if="showFormDialog" v-model:visible="showFormDialog" :type="'2'" :formName="formName"
      :formId="formId">
    </formDialog>
  </div>
</template>

<script setup name="formDefinition">
import {
  listDefinition,
  delDefinition,
  publish,
  unPublish,
  copyDef
} from "@/api/form/definition";
import Dialog from "./dialog";
import formDialog from "./formDialog";
import { ref, reactive, onMounted, onActivated, getCurrentInstance } from 'vue'
import { useRoute } from 'vue-router'

const { proxy } = getCurrentInstance();
const route = useRoute();
const { is_publish } = proxy.useDict('is_publish');

const loading = ref(true);
const showSearch = ref(true);
const total = ref(0);
const definitionList = ref([]);
const uniqueId = ref("");
const ids = ref([]);
const single = ref(true);
const multiple = ref(true);

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  formCode: null,
  formName: null,
  version: null,
});

const formName = ref("");
const formId = ref("");
const showFormDialog = ref(false);

const dialogRef = ref(null);
const queryFormRef = ref(null);

/** 查询表单定义列表 */
function getList() {
  loading.value = true;
  listDefinition(queryParams).then(response => {
    definitionList.value = response.rows;
    total.value = response.total;
    loading.value = false;
  });
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.pageNum = 1;
  getList();
}

/** 重置按钮操作 */
function resetQuery() {
  proxy.resetForm("queryFormRef");
  handleQuery();
}

// 多选框选中数据
function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id)
  single.value = selection.length !== 1
  multiple.value = !selection.length
}

/** 新增按钮操作 */
function handleAdd() {
  dialogRef.value.show();
}

/** 表单设计按钮操作 */
function handleDesign(row) {
  if (row.isPublish === 1) {
    formName.value = row.formName;
    formId.value = row.id;
    showFormDialog.value = true;
  } else {
    const params = { pageNum: queryParams.pageNum };
    proxy.$tab.openPage("表单设计", '/form/form-design/index/' + row.id, params);
  }
}

/** 发布按钮操作 */
function handlePublish(id) {
  proxy.$modal.confirm('是否确认发布表单定义编号为"' + id + '"的数据项？').then(function () {
    return publish(id);
  }).then(() => {
    getList();
    proxy.$modal.msgSuccess("发布成功");
  }).catch(() => { });
}

/** 取消发布按钮操作 */
function handleUpPublish(id) {
  proxy.$modal.confirm('是否确认取消发布表单定义编号为"' + id + '"的数据项？').then(function () {
    return unPublish(id);
  }).then(() => {
    getList();
    proxy.$modal.msgSuccess("取消成功");
  }).catch(() => { });
}

/** 修改按钮操作 */
function handleUpdate(id) {
  dialogRef.value.show(id);
}

/** 删除按钮操作 */
function handleDelete(row) {
  const deleteIds = row.id || ids.value;
  proxy.$modal.confirm('是否确认删除表单定义编号为"' + deleteIds + '"的数据项？').then(function () {
    return delDefinition(deleteIds);
  }).then(() => {
    getList();
    proxy.$modal.msgSuccess("删除成功");
  }).catch(() => { });
}

/** 复制表单按钮操作 */
function handleCopyDef(id) {
  proxy.$modal.confirm('是否确认复制表单定义编号为"' + id + '"的数据项？').then(function () {
    return copyDef(id);
  }).then(() => {
    getList();
    proxy.$modal.msgSuccess("复制成功");
  }).catch(() => { });
}

/** 排序触发事件 */
function handleSortChange(column, prop, order) {
  queryParams.orderByColumn = column.prop;
  queryParams.isAsc = column.order;
  getList();
}

onMounted(() => {
  getList();
});

onActivated(() => {
  const time = route.query.t;
  if (time != null && time != uniqueId.value) {
    uniqueId.value = time;
    queryParams.pageNum = Number(route.query.pageNum);
    getList();
  }
});
</script>
