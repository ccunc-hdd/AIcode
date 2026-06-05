<template>
  <div class="app-container">
    <!-- 搜索栏 -->
    <el-form :model="queryParams" ref="queryFormRef" size="small" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="配置名称" prop="name">
        <el-input v-model="queryParams.name" placeholder="请输入配置名称" clearable style="width: 200px" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <!-- 操作按钮 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="Plus" size="mini" @click="handleAdd" v-hasPermi="['flow:assign:add']">新增</el-button>
        <el-button type="danger" plain icon="Delete" size="mini" :disabled="multiple" @click="handleDelete" v-hasPermi="['flow:assign:remove']">删除</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="configList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="序号" width="55" align="center" type="index" />
      <el-table-column label="配置名称" align="center" prop="name" width="200" :show-overflow-tooltip="true" />
      <el-table-column label="SQL内容" align="center" prop="sqlContent" min-width="300" :show-overflow-tooltip="true" />
      <el-table-column label="备注" align="center" prop="remark" width="200" :show-overflow-tooltip="true" />
      <el-table-column label="创建时间" align="center" prop="createTime" width="160">
        <template #default="scope">
          <span>{{ proxy.parseTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="160" fixed="right" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button link type="primary" size="small" @click="handleUpdate(scope.row)" v-hasPermi="['flow:assign:edit']">修改</el-button>
          <el-button link type="primary" size="small" @click="handleDelete(scope.row)" v-hasPermi="['flow:assign:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />

    <!-- 添加或修改对话框 -->
    <el-dialog :title="dialogTitle" v-model="dialogOpen" width="750px" append-to-body>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="配置名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入配置名称，如：查询部门主管" maxlength="200" show-word-limit />
        </el-form-item>
        <el-form-item label="SQL内容" prop="sqlContent">
          <el-input v-model="form.sqlContent" type="textarea" :rows="6"
            placeholder="请输入自定义SQL，支持占位符：&#10;{startUserId} - 流程发起者编号&#10;{currentApproverId} - 当前审核人编号&#10;{businessId} - 审核数据编号&#10;&#10;示例：&#10;SELECT u.id FROM sys_user u WHERE u.dept_id = {startUserId} AND u.status = '0'"
            maxlength="2000" show-word-limit />
        </el-form-item>
        <el-form-item label="占位符说明">
          <div style="font-size: 12px; color: #909399; line-height: 1.8;">
            <el-tag size="small" type="info">{startUserId}</el-tag> - 流程发起者编号
            <el-tag size="small" type="info">{currentApproverId}</el-tag> - 当前审核人编号
            <el-tag size="small" type="info">{businessId}</el-tag> - 审核数据编号
          </div>
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="备注信息" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="FlowAssign">
import { listSqlConfig, getSqlConfig, addSqlConfig, updateSqlConfig, delSqlConfig } from "@/api/flow/assign";
import { ref, reactive, getCurrentInstance, onMounted } from 'vue'

const { proxy } = getCurrentInstance();

const loading = ref(true);
const showSearch = ref(true);
const total = ref(0);
const multiple = ref(true);
const configList = ref([]);
const dialogOpen = ref(false);
const dialogTitle = ref("");
const formRef = ref(null);

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  name: null
});

const form = reactive({
  id: null,
  name: null,
  sqlContent: null,
  remark: null
});

const rules = reactive({
  name: [
    { required: true, message: "配置名称不能为空", trigger: "blur" }
  ],
  sqlContent: [
    { required: true, message: "SQL内容不能为空", trigger: "blur" }
  ]
});

/** 分页查询配置列表 */
function getList() {
  loading.value = true;
  listSqlConfig(queryParams).then(response => {
    configList.value = response.rows;
    total.value = response.total;
    loading.value = false;
  }).catch(() => {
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

/** 新增按钮操作 */
function handleAdd() {
  resetForm();
  dialogTitle.value = "新增SQL配置";
  dialogOpen.value = true;
}

/** 修改按钮操作 */
function handleUpdate(row) {
  resetForm();
  getSqlConfig(row.id).then(response => {
    Object.assign(form, response.data);
    dialogTitle.value = "修改SQL配置";
    dialogOpen.value = true;
  });
}

/** 提交按钮 */
function submitForm() {
  formRef.value.validate((valid) => {
    if (valid) {
      if (form.id != null) {
        updateSqlConfig(form).then(response => {
          proxy.$modal.msgSuccess("修改成功");
          dialogOpen.value = false;
          getList();
        });
      } else {
        addSqlConfig(form).then(response => {
          proxy.$modal.msgSuccess("新增成功");
          dialogOpen.value = false;
          getList();
        });
      }
    }
  });
}

/** 删除按钮操作 */
function handleDelete(row) {
  const ids = row.id || ids.value;
  proxy.$modal.confirm('是否确认删除该SQL配置？').then(function () {
    return delSqlConfig(ids);
  }).then(() => {
    getList();
    proxy.$modal.msgSuccess("删除成功");
  }).catch(() => { });
}

/** 选择多选 */
function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id);
  multiple.value = !selection.length;
}

const ids = ref([]);

/** 表单重置 */
function resetForm() {
  form.id = null;
  form.name = null;
  form.sqlContent = null;
  form.remark = null;
  if (formRef.value) {
    proxy.resetForm("formRef");
  }
}

/** 取消按钮 */
function cancel() {
  dialogOpen.value = false;
  resetForm();
}

onMounted(() => {
  getList();
});
</script>
