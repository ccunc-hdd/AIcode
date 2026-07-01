<template>
  <div class="app-container">
    <!-- 搜索表单 -->
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch">
      <el-form-item label="组件名称" prop="componentName">
        <el-input v-model="queryParams.componentName" placeholder="请输入组件中文名" clearable style="width: 200px" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="组件编码" prop="componentCode">
        <el-input v-model="queryParams.componentCode" placeholder="请输入组件编码" clearable style="width: 200px" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="组件分类" prop="category">
        <el-select v-model="queryParams.category" placeholder="请选择分类" clearable style="width: 200px">
          <el-option label="布局组件" value="layout" />
          <el-option label="基础输入" value="basic" />
          <el-option label="数据展示" value="data" />
          <el-option label="高级/业务组件" value="advanced" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="状态" clearable style="width: 120px">
          <el-option label="正常" value="0" />
          <el-option label="停用" value="1" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <!-- 工具栏 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5" v-if="!isSubApp">
        <el-button type="primary" plain icon="Plus" @click="handleAdd" v-hasPermi="['lowcode:component:add']">新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="info" plain icon="Upload" @click="handleImport" v-hasPermi="['lowcode:component:edit']">导入组件</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete" v-hasPermi="['lowcode:component:remove']">删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="warning" plain icon="Download" @click="handleDownloadDemo">下载示例Demo</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>
 
    <!-- 表格 -->
    <el-table v-loading="loading" :data="componentList" @selection-change="handleSelectionChange">
      <el-table-column v-if="!isSubApp" type="selection" width="55" align="center" />
      <el-table-column label="组件ID" align="center" prop="id" width="180" />
      <el-table-column label="组件名称" align="left" prop="componentName" :show-overflow-tooltip="true" />
      <el-table-column label="组件编码" align="left" prop="componentCode" :show-overflow-tooltip="true" />
      <el-table-column label="分类" align="center" prop="category" width="130">
        <template #default="scope">
          <el-tag :type="getCategoryType(scope.row.category)">{{ getCategoryLabel(scope.row.category) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="图标" align="center" prop="icon" width="80">
        <template #default="scope">
          <el-icon v-if="scope.row.icon"><component :is="scope.row.icon" /></el-icon>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="简介" align="left" prop="description" :show-overflow-tooltip="true" />
      <el-table-column label="排序" align="center" prop="orderNum" width="80" />
      <el-table-column label="状态" align="center" prop="status" width="80">
        <template #default="scope">
          <el-tag :type="scope.row.status === '0' ? 'success' : 'danger'">
            {{ scope.row.status === '0' ? '正常' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" align="center" prop="createTime" width="160">
        <template #default="scope">
          <span>{{ parseTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column v-if="!isSubApp" label="操作" align="center" class-name="small-padding fixed-width" width="150">
        <template #default="scope">
          <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['lowcode:component:edit']">修改</el-button>
          <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['lowcode:component:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />

    <!-- 添加或修改组件对话框 -->
    <el-dialog :title="title" v-model="open" width="700px" append-to-body>
      <el-form ref="componentRef" :model="form" :rules="rules" label-width="100px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="组件名称" prop="componentName">
              <el-input v-model="form.componentName" placeholder="请输入组件中文名" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="组件编码" prop="componentCode">
              <el-input v-model="form.componentCode" placeholder="请输入组件标签编码" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item label="组件分类" prop="category">
              <el-select v-model="form.category" placeholder="请选择分类" style="width: 100%">
                <el-option label="布局组件" value="layout" />
                <el-option label="基础输入" value="basic" />
                <el-option label="数据展示" value="data" />
                <el-option label="高级/业务组件" value="advanced" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="组件图标" prop="icon">
              <el-input v-model="form.icon" placeholder="请输入图标名称 (如Document, Edit)" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item label="组件状态" prop="status">
              <el-radio-group v-model="form.status">
                <el-radio label="0">正常</el-radio>
                <el-radio label="1">停用</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="显示排序" prop="orderNum">
              <el-input-number v-model="form.orderNum" :min="0" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="简要介绍" prop="description">
          <el-input v-model="form.description" type="textarea" placeholder="请输入组件简介" :rows="2" />
        </el-form-item>
        <el-form-item label="详细说明" prop="docContent">
          <el-input v-model="form.docContent" type="textarea" placeholder="请输入组件详细说明 (支持Markdown格式)" :rows="12" />
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" placeholder="请输入备注内容" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 导入组件对话框 -->
    <el-dialog :title="upload.title" v-model="upload.open" width="400px" append-to-body>
      <el-upload ref="uploadRef" :limit="1" accept=".zip" :headers="upload.headers" :action="upload.url"
        :disabled="upload.isUploading" :on-progress="handleFileUploadProgress" :on-success="handleFileSuccess"
        :auto-upload="false" drag>
        <el-icon class="el-icon--upload"><upload-filled /></el-icon>
        <div class="el-upload__text">将组件 Zip 包拖到此处，或<em>点击上传</em></div>
        <template #tip>
          <div class="el-upload__tip text-center">
            <span>仅允许导入 .zip 格式文件。</span>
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
  </div>
</template>

<script setup name="ComponentList">
import { listComponentPage, getComponent, addComponent, updateComponent, delComponent } from "@/api/lowCode/component";
import { getCurrentInstance, reactive, ref, toRefs, computed } from "vue";
import { parseTime } from '@/utils/huidiandian'
import { getToken } from '@/utils/auth'

const { proxy } = getCurrentInstance();

const uploadRef = ref(null);
const upload = reactive({
  open: false,
  title: "",
  isUploading: false,
  headers: {
    Authorization: "Bearer " + getToken(),
    "X-App-Id": sessionStorage.getItem('App-Id') || 'main'
  },
  url: import.meta.env.VITE_APP_BASE_API + "/api/lc/component/import"
});

const componentList = ref([]);
const open = ref(false);
const loading = ref(true);
const showSearch = ref(true);
const ids = ref([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);
const title = ref("");

const data = reactive({
  form: {},
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    componentName: undefined,
    componentCode: undefined,
    category: undefined,
    status: undefined
  },
  rules: {
    componentName: [
      { required: true, message: "组件中文名不能为空", trigger: "blur" }
    ],
    componentCode: [
      { required: true, message: "组件标签编码不能为空", trigger: "blur" }
    ],
    category: [
      { required: true, message: "组件分类不能为空", trigger: "change" }
    ],
    status: [
      { required: true, message: "组件状态不能为空", trigger: "change" }
    ]
  }
});

const { queryParams, form, rules } = toRefs(data);

/** 查询组件列表 */
function getList() {
  loading.value = true;
  const params = {
    page: queryParams.value.pageNum,
    size: queryParams.value.pageSize,
    componentName: queryParams.value.componentName,
    componentCode: queryParams.value.componentCode,
    category: queryParams.value.category,
    status: queryParams.value.status
  };
  listComponentPage(params).then(response => {
    const dataObj = response.data || response;
    componentList.value = Array.isArray(dataObj.records) ? dataObj.records : [];
    const totalRaw = dataObj.total !== undefined ? dataObj.total : 0;
    total.value = Number(totalRaw);
    loading.value = false;
  }).catch(error => {
    console.error("listComponentPage error:", error);
    loading.value = false;
  });
}

/** 分类名称翻译 */
function getCategoryLabel(category) {
  const map = {
    layout: '布局组件',
    basic: '基础输入',
    data: '数据展示',
    advanced: '高级/业务组件'
  };
  return map[category] || category;
}

/** 分类Tag类型获取 */
function getCategoryType(category) {
  const map = {
    layout: 'primary',
    basic: 'success',
    data: 'warning',
    advanced: 'danger'
  };
  return map[category] || '';
}

/** 取消按钮 */
function cancel() {
  open.value = false;
  reset();
}

/** 表单重置 */
function reset() {
  form.value = {
    id: undefined,
    componentName: undefined,
    componentCode: undefined,
    category: undefined,
    icon: undefined,
    description: undefined,
    docContent: undefined,
    status: "0",
    orderNum: 0,
    remark: undefined
  };
  proxy.resetForm("componentRef");
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1;
  getList();
}

/** 重置按钮操作 */
function resetQuery() {
  proxy.resetForm("queryRef");
  handleQuery();
}

/** 多选框选中数据 */
function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id);
  single.value = selection.length != 1;
  multiple.value = !selection.length;
}

/** 新增按钮操作 */
function handleAdd() {
  reset();
  open.value = true;
  title.value = "添加低代码组件";
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset();
  const id = row.id || ids.value[0];
  getComponent(id).then(response => {
    form.value = response.data;
    open.value = true;
    title.value = "修改低代码组件属性";
  });
}

/** 提交按钮 */
function submitForm() {
  proxy.$refs["componentRef"].validate(valid => {
    if (valid) {
      if (form.value.id != null) {
        updateComponent(form.value).then(response => {
          proxy.$modal.msgSuccess("修改成功");
          open.value = false;
          getList();
        });
      } else {
        addComponent(form.value).then(response => {
          proxy.$modal.msgSuccess("新增成功");
          open.value = false;
          getList();
        });
      }
    }
  });
}

/** 删除按钮操作 */
function handleDelete(row) {
  const delIds = row?.id || ids.value;
  proxy.$modal.confirm('是否确认删除组件编号为 "' + delIds + '" 的数据项？').then(function () {
    if (Array.isArray(delIds)) {
      // 批量删除时由于接口是 /id，这里需要一个个删或者调用批量接口，Controller 中是 @DeleteMapping("/{ids}") 接收 Long[] ids
      return delComponent(delIds.join(','));
    } else {
      return delComponent(delIds);
    }
  }).then(() => {
    getList();
    proxy.$modal.msgSuccess("删除成功");
  }).catch(() => { });
}

/** 导入组件按钮操作 */
function handleImport() {
  upload.title = "导入低代码组件";
  upload.open = true;
}

/** 文件上传中处理 */
function handleFileUploadProgress(event, file, fileList) {
  upload.isUploading = true;
}

/** 文件上传成功处理 */
function handleFileSuccess(response, file, fileList) {
  upload.open = false;
  upload.isUploading = false;
  uploadRef.value.clearFiles();
  if (response.code === 200 || response.code === 0) {
    proxy.$modal.msgSuccess(response.msg || "导入成功");
    getList();
  } else {
    proxy.$modal.msgError(response.msg || "导入失败");
  }
}

/** 提交上传文件 */
function submitFileForm() {
  uploadRef.value.submit();
}

/** 下载示例 Demo */
function handleDownloadDemo() {
  const a = document.createElement('a');
  a.href = import.meta.env.BASE_URL + 'demo_custom_component.zip';
  a.download = 'demo_custom_component.zip';
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  proxy.$modal.msgSuccess('开始下载组件示例包');
}

getList();
</script>
