<template>
  <div class="app-container">
    <el-row :gutter="20">
      <el-col :span="4" :xs="24">
        <div class="industry-panel">
          <div class="industry-panel__title">行业领域</div>
          <div class="industry-panel__body">
            <el-tree
              ref="industryTreeRef"
              :data="industryTreeOptions"
              :props="{ label: 'label' }"
              node-key="key"
              current-node-key="__all__"
              highlight-current
              default-expand-all
              :expand-on-click-node="false"
              @node-click="handleIndustryClick"
            />
          </div>
        </div>
      </el-col>

      <el-col :span="20" :xs="24">
        <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" class="lc-query-form">
          <el-form-item prop="appName">
            <el-input v-model="queryParams.appName" placeholder="请输入应用名称" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item prop="appKey">
            <el-input v-model="queryParams.appKey" placeholder="请输入应用标识" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item prop="ownerName">
            <el-input v-model="queryParams.ownerName" placeholder="用户姓名" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item prop="deptIdList">
            <el-tree-select
              v-model="queryParams.deptIdList"
              :data="deptOptions"
              :props="{ value: 'id', label: 'label', children: 'children' }"
              value-key="id"
              placeholder="用户部门"
              multiple
              filterable
              clearable
              check-strictly
              show-checkbox
              collapse-tags
              collapse-tags-tooltip
              style="min-width: 220px"
            />
          </el-form-item>
        </el-form>

        <div class="lc-operation-toolbar mb8">
          <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
          <el-button icon="Refresh" @click="resetQuery">重置</el-button>
          <el-button type="primary" plain icon="Plus" @click="handleAdd" v-hasPermi="['system:app:add']">添加</el-button>
          <el-button type="success" plain icon="Edit" :disabled="single" @click="handleUpdate" v-hasPermi="['system:app:edit']">修改</el-button>
          <el-button type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete" v-hasPermi="['system:app:remove']">删除</el-button>
          <!-- <el-button type="primary" plain icon="Position" :disabled="single || selectedRows[0]?.status !== '1'"
            @click="handleEnter(selectedRows[0])" v-hasPermi="['system:app:enter']">进入应用</el-button> -->
          <el-button type="primary" plain icon="Platform" :disabled="single"
            @click="handleDevelop(selectedRows[0])" v-hasPermi="['system:app:enter']">应用开发</el-button>
          <el-button type="primary" plain icon="CopyDocument" :disabled="single || selectedRows[0]?.status !== '1'"
            @click="handleCopy(selectedRows[0])" v-hasPermi="['system:app:add']">复制应用</el-button>
          <el-button type="warning" plain icon="Download" :disabled="single || selectedRows[0]?.status !== '1'"
            @click="handleExportApp(selectedRows[0])" v-hasPermi="['system:app:export', 'system:app:list', 'system:app:all']">应用导出</el-button>
          <el-button type="info" plain icon="Upload"
            @click="handleImportApp" v-hasPermi="['system:app:import', 'system:app:add']">应用导入</el-button>
          <el-dropdown trigger="click" @command="handleMoreCommand">
            <el-button type="primary" plain :disabled="single">
              更多操作<el-icon class="el-icon--right"><arrow-down /></el-icon>
            </el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="quota" :disabled="single" v-hasPermi="['system:app:edit']">配额配置</el-dropdown-item>
                <el-dropdown-item command="slave" :disabled="single || selectedRows[0]?.status !== '1'" v-hasPermi="['system:app:edit']">从库配置</el-dropdown-item>
                <el-dropdown-item command="owner" :disabled="single" v-hasPermi="['system:app:changeOwner']">修改所有者</el-dropdown-item>
                <el-dropdown-item command="manager" :disabled="single" v-hasPermi="['system:app:changeManager']">修改负责人</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
          <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
        </div>

        <el-table ref="rowSelectionTableRef" v-loading="loading" :data="appList" style="width: 100%"
          @selection-change="handleSelectionChange" @row-click="handleTableRowClick">
          <el-table-column type="selection" width="55" align="center" />
          <el-table-column type="index" label="序号" width="70" align="center" />
          <el-table-column label="应用名称" align="left" prop="appName" :show-overflow-tooltip="true">
            <template #default="scope">
              <el-button link type="primary" :disabled="scope.row.status !== '1'" @click.stop="handleEnter(scope.row)">{{ scope.row.appName }}</el-button>
            </template>
          </el-table-column>
          <el-table-column label="应用标识" align="center" prop="appKey" width="180" :show-overflow-tooltip="true" />
          <el-table-column label="行业领域" align="center" prop="industryField" width="140">
            <template #default="scope">
              <dict-tag :options="sys_app_industry" :value="scope.row.industryField" />
            </template>
          </el-table-column>
          <el-table-column label="状态" align="center" prop="status" width="120">
            <template #default="scope">
              <el-tag v-if="scope.row.status === '0'" type="warning">创建中...</el-tag>
              <el-tag v-else-if="scope.row.status === '1'" type="success">正常</el-tag>
              <el-tag v-else-if="scope.row.status === '2'" type="danger">初始化失败</el-tag>
              <el-tag v-else type="info">已停用</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="所有者" align="center" prop="ownerName" width="140" :show-overflow-tooltip="true" />
          <el-table-column label="负责人" align="center" prop="managerNames" width="140" :show-overflow-tooltip="true" />
        </el-table>

        <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
          v-model:limit="queryParams.pageSize" @pagination="getList" />
      </el-col>
    </el-row>

    <!-- 添加或修改应用对话框 -->
    <el-dialog :title="title" v-model="open" width="600px" append-to-body>
      <el-form ref="appRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="应用名称" prop="appName">
          <el-input v-model="form.appName" placeholder="请输入应用名称" />
        </el-form-item>
        <el-form-item label="行业领域" prop="industryField">
          <el-select v-model="form.industryField" placeholder="请选择行业领域" style="width: 100%">
            <el-option v-for="dict in sys_app_industry" :key="dict.value" :label="dict.label" :value="dict.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="独立提示词">
          <el-radio-group v-model="form.isIndependentPrompt">
            <el-radio label="1">启用</el-radio>
            <el-radio label="0">禁用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" placeholder="DSH 业务系统标识，如 huidiandian" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 复制应用对话框 -->
    <el-dialog title="复制应用" v-model="openCopy" width="500px" append-to-body @closed="resetCopy">
      <el-alert
        title="将复制源应用的数据库、配额和已发布前端页面。数据量较大时需要较长时间。"
        type="warning"
        :closable="false"
        style="margin-bottom: 20px;"
      />
      <el-form ref="copyRef" :model="copyForm" :rules="copyRules" label-width="100px">
        <el-form-item label="源应用">
          <el-input v-model="copyForm.sourceAppName" disabled />
        </el-form-item>
        <el-form-item label="新应用名称" prop="appName">
          <el-input v-model="copyForm.appName" placeholder="请输入新应用名称" maxlength="100" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" :loading="copySubmitting" @click="submitCopy">确 定</el-button>
          <el-button :disabled="copySubmitting" @click="openCopy = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 配额 -->
    <el-dialog title="管理应用配额" v-model="openQuota" width="500px" append-to-body>
      <el-form ref="quotaRef" :model="quotaForm" label-width="120px">
        <el-alert title="注意：配额修改将即时影响该租户的资源限制。" type="warning" :closable="false" style="margin-bottom: 20px;" />
        <el-form-item label="最大数据表数" prop="maxTables">
          <el-input-number v-model="quotaForm.maxTables" :min="1" :max="500" />
        </el-form-item>
        <el-form-item label="每表最大行数" prop="maxRowsPerTable">
          <el-input-number v-model="quotaForm.maxRowsPerTable" :min="100" :step="1000" />
        </el-form-item>
        <el-form-item label="最大用户数" prop="maxUsers">
          <el-input-number v-model="quotaForm.maxUsers" :min="1" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitQuota">保 存</el-button>
          <el-button @click="openQuota = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 从库配置 -->
    <el-dialog title="只读从库配置 (读写分离)" v-model="openSlave" width="550px" append-to-body>
      <el-form ref="slaveRef" :model="slaveForm" label-width="120px">
        <el-alert title="配置只读从库后，低代码模块的纯查询请求将自动切流到从库运行。如果不启用，请清空 URL 后保存。" type="info" :closable="false" style="margin-bottom: 20px;" />
        <el-form-item label="从库 JDBC URL" prop="dbSlaveUrl">
          <el-input v-model="slaveForm.dbSlaveUrl" placeholder="请输入从库 JDBC URL" clearable />
        </el-form-item>
        <el-form-item label="从库用户名" prop="dbSlaveUsername">
          <el-input v-model="slaveForm.dbSlaveUsername" placeholder="为空则默认复用主库" clearable />
        </el-form-item>
        <el-form-item label="从库密码" prop="dbSlavePassword">
          <el-input v-model="slaveForm.dbSlavePassword" type="password" show-password placeholder="留空默认不修改密码" clearable />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitSlave">确 定</el-button>
          <el-button @click="openSlave = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <AppUserPicker
      v-model="ownerPickerOpen"
      title="修改所有者"
      :multiple="false"
      :model-users="ownerPickerUsers"
      @confirm="submitChangeOwner"
    />
    <AppUserPicker
      v-model="managerPickerOpen"
      title="修改负责人"
      :multiple="true"
      :model-users="managerPickerUsers"
      @confirm="submitChangeManager"
    />

    <!-- 应用导入对话框 -->
    <el-dialog title="应用导入" v-model="openImport" width="500px" append-to-body @closed="resetImport">
      <el-alert
        title="上传应用压缩包（.zip）。系统将根据压缩包名称创建新应用系统，导入数据库，并用压缩包内的前端文件夹覆盖对应系统的前端文件夹。"
        type="info"
        :closable="false"
        style="margin-bottom: 20px;"
      />
      <el-upload
        ref="uploadRef"
        :limit="1"
        accept=".zip"
        :disabled="importSubmitting"
        :auto-upload="false"
        :on-change="handleFileChange"
        :on-remove="handleFileRemove"
        drag
      >
        <el-icon class="el-icon--upload"><upload-filled /></el-icon>
        <div class="el-upload__text">将应用压缩包拖到此处，或<em>点击上传</em></div>
        <template #tip>
          <div class="el-upload__tip text-center">
            <span>仅允许导入 .zip 格式的应用压缩包</span>
          </div>
        </template>
      </el-upload>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" :loading="importSubmitting" @click="submitImport">开始导入</el-button>
          <el-button :disabled="importSubmitting" @click="openImport = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="AppAll">
import { ArrowDown, UploadFilled } from "@element-plus/icons-vue";
import { listAllApp, getApp, delApp, addApp, copyApp, updateApp, changeAppOwner, changeAppManager, getAppDevUrl, importApp } from "@/api/system/app";
import { getQuota, updateQuota } from "@/api/system/quota";
import { deptTreeSelect } from "@/api/system/user";
import request from "@/utils/request";
import { useTableRowSelection } from "@/utils/tableRowSelection";
import { applyDshBaseUrl, readDshLaunchBase } from "@/utils/dshLaunch";
import AppUserPicker from "./AppUserPicker.vue";

const { rowSelectionTableRef, handleTableRowClick } = useTableRowSelection();
const { proxy } = getCurrentInstance();
const { sys_app_industry } = proxy.useDict("sys_app_industry");

const appList = ref([]);
const open = ref(false);
const openCopy = ref(false);
const openQuota = ref(false);
const openSlave = ref(false);
const openImport = ref(false);
const importSubmitting = ref(false);
const uploadRef = ref(null);
const importFile = ref(null);
const ownerPickerOpen = ref(false);
const managerPickerOpen = ref(false);
const ownerPickerUsers = ref([]);
const managerPickerUsers = ref([]);
const copySubmitting = ref(false);
const loading = ref(true);
const showSearch = ref(true);
const ids = ref([]);
const selectedRows = ref([]);
const appNames = ref([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);
const title = ref("");
const deptOptions = ref([]);
const currentAppId = ref(null);

const industryTreeOptions = computed(() => [
  { key: "__all__", label: "全部" },
  ...sys_app_industry.value.map(item => ({
    key: item.value,
    label: item.label,
    value: item.value
  }))
]);

const data = reactive({
  form: {},
  copyForm: {},
  quotaForm: {},
  slaveForm: {},
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    appName: undefined,
    appKey: undefined,
    industryField: undefined,
    ownerName: undefined,
    deptIdList: []
  },
  rules: {
    appName: [{ required: true, message: "应用名称不能为空", trigger: "blur" }],
    industryField: [{ required: true, message: "行业领域不能为空", trigger: "change" }]
  },
  copyRules: {
    appName: [{ required: true, message: "新应用名称不能为空", trigger: "blur" }]
  }
});

const { queryParams, form, copyForm, rules, copyRules, quotaForm, slaveForm } = toRefs(data);
let intervalId = null;

function buildQueryParams() {
  const params = { ...queryParams.value };
  params.ownerDeptIds = (params.deptIdList || []).length ? params.deptIdList.join(",") : undefined;
  delete params.deptIdList;
  return params;
}

function getList() {
  loading.value = true;
  listAllApp(buildQueryParams()).then(response => {
    appList.value = response.rows;
    total.value = response.total;
    loading.value = false;
    checkPolling();
  });
}

function handleIndustryClick(node) {
  queryParams.value.industryField = node.key === "__all__" ? undefined : node.value;
  handleQuery();
}

function checkPolling() {
  const hasCreating = appList.value.some(app => app.status === "0");
  if (hasCreating && !intervalId) {
    intervalId = setInterval(() => {
      listAllApp(buildQueryParams()).then(response => {
        appList.value = response.rows;
        if (!appList.value.some(app => app.status === "0")) {
          clearInterval(intervalId);
          intervalId = null;
        }
      });
    }, 3000);
  } else if (!hasCreating && intervalId) {
    clearInterval(intervalId);
    intervalId = null;
  }
}

onUnmounted(() => {
  if (intervalId) {
    clearInterval(intervalId);
  }
});

function cancel() {
  open.value = false;
  reset();
}

function reset() {
  form.value = {
    appId: undefined,
    appKey: undefined,
    appName: undefined,
    industryField: undefined,
    dbUrl: undefined,
    frontendUrl: undefined,
    status: "0",
    isIndependentPrompt: "0",
    remark: "按照行业最佳实践进行设计和开发"
  };
  proxy.resetForm("appRef");
}

function handleQuery() {
  queryParams.value.pageNum = 1;
  getList();
}

function resetQuery() {
  proxy.resetForm("queryRef");
  queryParams.value.industryField = undefined;
  queryParams.value.ownerName = undefined;
  queryParams.value.deptIdList = [];
  proxy.$refs["industryTreeRef"].setCurrentKey("__all__");
  handleQuery();
}

function handleSelectionChange(selection) {
  selectedRows.value = selection;
  ids.value = selection.map(item => item.appId);
  appNames.value = selection.map(item => item.appName);
  single.value = selection.length != 1;
  multiple.value = !selection.length;
}

function handleMoreCommand(command) {
  const row = selectedRows.value[0];
  if (!row) {
    proxy.$modal.msgWarning("请先选择一条应用");
    return;
  }
  if (command === "quota") {
    handleQuota(row);
  } else if (command === "slave") {
    handleSlave(row);
  } else if (command === "owner") {
    handleChangeOwner(row);
  } else if (command === "manager") {
    handleChangeManager(row);
  }
}

function handleQuota(row) {
  getQuota(row.appId).then(response => {
    quotaForm.value = response.data || { appId: row.appId, maxTables: 50, maxRowsPerTable: 10000, maxUsers: 100 };
    openQuota.value = true;
  });
}

function submitQuota() {
  updateQuota(quotaForm.value).then(() => {
    proxy.$modal.msgSuccess("配额修改成功");
    openQuota.value = false;
  });
}

function handleSlave(row) {
  getApp(row.appId).then(response => {
    slaveForm.value = {
      appId: response.data.appId,
      dbSlaveUrl: response.data.dbSlaveUrl,
      dbSlaveUsername: response.data.dbSlaveUsername,
      dbSlavePassword: ""
    };
    openSlave.value = true;
  });
}

function submitSlave() {
  const submitData = { ...slaveForm.value };
  if (!submitData.dbSlavePassword) {
    delete submitData.dbSlavePassword;
  }
  updateApp(submitData).then(() => {
    proxy.$modal.msgSuccess("只读从库配置更新成功");
    openSlave.value = false;
    getList();
  });
}

function handleChangeOwner(row) {
  currentAppId.value = row.appId;
    ownerPickerUsers.value = row.ownerId
    ? [{ id: row.ownerId, nickName: row.ownerName, userName: row.ownerName }]
    : [];
  ownerPickerOpen.value = true;
}

function submitChangeOwner(users) {
  const user = users[0];
  if (!user) return;
  changeAppOwner({ appId: currentAppId.value, ownerId: user.id }).then(() => {
    proxy.$modal.msgSuccess("所有者修改成功");
    getList();
  });
}

function handleChangeManager(row) {
  currentAppId.value = row.appId;
  const ids = (row.managerIds || "").split(",").filter(Boolean);
  const names = (row.managerNames || "").split(",").filter(Boolean);
  managerPickerUsers.value = ids.map((id, index) => ({
    id,
    nickName: names[index] || String(id),
    userName: names[index] || String(id)
  }));
  managerPickerOpen.value = true;
}

function submitChangeManager(users) {
  changeAppManager({
    appId: currentAppId.value,
    managerIds: users.map(u => u.id).join(",")
  }).then(() => {
    proxy.$modal.msgSuccess("负责人修改成功");
    getList();
  });
}

function handleAdd() {
  reset();
  open.value = true;
  title.value = "添加微应用";
}

function handleCopy(row) {
  copyForm.value = {
    sourceAppId: row.appId,
    sourceAppName: row.appName,
    appName: row.appName + "_副本"
  };
  openCopy.value = true;
}

function resetCopy() {
  copySubmitting.value = false;
  copyForm.value = {};
  proxy.resetForm("copyRef");
}

function submitCopy() {
  proxy.$refs["copyRef"].validate(valid => {
    if (!valid) return;
    copySubmitting.value = true;
    copyApp(copyForm.value.sourceAppId, { appName: copyForm.value.appName }).then(() => {
      proxy.$modal.msgSuccess("复制申请已提交，系统正在复制数据库和前端页面...");
      openCopy.value = false;
      getList();
    }).finally(() => {
      copySubmitting.value = false;
    });
  });
}

/** 应用导出操作 */
function handleExportApp(row) {
  const app = row || selectedRows.value[0];
  if (!app) return;
  proxy.$modal.confirm('是否确认导出应用 "' + app.appName + '" 的数据库和前端文件夹？').then(() => {
    proxy.download('/system/app/export/' + app.appId, {}, (app.appName || app.appKey) + '.zip');
  }).catch(() => {});
}

/** 应用导入操作 */
function handleImportApp() {
  openImport.value = true;
  importFile.value = null;
  if (uploadRef.value) {
    uploadRef.value.clearFiles();
  }
}

function handleFileChange(file) {
  importFile.value = file.raw;
}

function handleFileRemove() {
  importFile.value = null;
}

function resetImport() {
  importFile.value = null;
  importSubmitting.value = false;
  if (uploadRef.value) {
    uploadRef.value.clearFiles();
  }
}

function submitImport() {
  if (!importFile.value) {
    proxy.$modal.msgError("请先选择要导入的 .zip 应用压缩包");
    return;
  }
  const formData = new FormData();
  formData.append("file", importFile.value);
  importSubmitting.value = true;
  proxy.$modal.loading("正在导入应用（创建系统、恢复数据库及部署前端资源），请稍候...");
  importApp(formData).then(res => {
    proxy.$modal.closeLoading();
    importSubmitting.value = false;
    openImport.value = false;
    proxy.$modal.msgSuccess(res.msg || "应用导入成功");
    getList();
  }).catch(() => {
    proxy.$modal.closeLoading();
    importSubmitting.value = false;
  });
}

function handleUpdate(row) {
  reset();
  const appId = row.appId || ids.value;
  getApp(appId).then(response => {
    form.value = response.data;
    open.value = true;
    title.value = "修改微应用";
  });
}

function submitForm() {
  proxy.$refs["appRef"].validate(valid => {
    if (!valid) return;
    if (form.value.appId != null) {
      updateApp(form.value).then(() => {
        proxy.$modal.msgSuccess("修改成功");
        open.value = false;
        getList();
      });
    } else {
      addApp(form.value).then(() => {
        proxy.$modal.msgSuccess("创建申请已提交，系统正在初始化，请稍候...");
        open.value = false;
        getList();
      });
    }
  });
}

function handleDelete(row) {
  const appIds = row.appId || ids.value;
  const names = row.appName || appNames.value;
  proxy.$modal.confirm('确认删除应用名称为"' + names + '"的数据项？ (物理库需要管理员手动清理)').then(() => {
    return delApp(appIds);
  }).then(() => {
    getList();
    proxy.$modal.msgSuccess("删除成功");
  }).catch(() => {});
}

function handleEnter(row) {
  Promise.all([
    request({ url: "/system/config/configKey/sys.login.jump", method: "get", headers: { "X-App-Id": row.appKey } }),
    request({ url: "/system/config/configKey/sys.home.tab", method: "get", headers: { "X-App-Id": row.appKey } }),
    request({ url: "/system/config/configKey/sys.login.jump.url", method: "get", headers: { "X-App-Id": row.appKey } })
  ]).then(([jumpRes, tabRes, urlRes]) => {
    const loginJump = jumpRes.msg || "启用";
    const homeTab = tabRes.msg || "显示";
    const jumpUrl = urlRes.msg || "";
    sessionStorage.setItem('App-Name', row.appName);
    sessionStorage.setItem(`app_name_${row.appKey}`, row.appName);
    sessionStorage.setItem(`sys_login_jump_${row.appKey}`, loginJump);
    sessionStorage.setItem(`sys_home_tab_${row.appKey}`, homeTab);
    sessionStorage.setItem(`sys_login_jump_url_${row.appKey}`, jumpUrl);
    let url;
    if (loginJump === "启用" && jumpUrl) {
      url = jumpUrl.startsWith("/") && !jumpUrl.startsWith("/app/") && !jumpUrl.startsWith("http")
        ? `/app/${row.appKey}${jumpUrl}`
        : jumpUrl;
    } else {
      url = `/app/${row.appKey}/index`;
    }
    window.open(url, "_blank");
    proxy.$modal.msgSuccess("正在进入子应用：" + row.appName);
  }).catch(() => {
    window.open(`/app/${row.appKey}/index`, "_blank");
    proxy.$modal.msgSuccess("正在进入子应用：" + row.appName);
  });
}

// 应用开发：先同步打开空白窗口，避免异步请求返回后被浏览器拦截
function handleDevelop(row) {
  const devWindow = window.open("", "_blank");
  if (!devWindow) {
    proxy.$modal.msgError("浏览器拦截了新窗口，请允许本站弹出窗口后重试");
    return;
  }
  Promise.all([getAppDevUrl(row.appId), readDshLaunchBase()]).then(([res, base]) => {
    if (!res.url) {
      throw new Error("未获取到应用开发工作台地址");
    }
    devWindow.location.href = applyDshBaseUrl(res.url, base);
  }).catch(err => {
    devWindow.close();
    proxy.$modal.msgError(err?.message || "打开应用开发工作台失败");
  });
}

deptTreeSelect().then(res => {
  deptOptions.value = res.data || [];
});
getList();
</script>

<style scoped lang="scss">
.industry-panel {
  padding: 12px;
  border: 1px solid var(--el-border-color-light);
  border-radius: 6px;
  background: var(--el-bg-color);
}

.industry-panel__title {
  padding: 0 8px 12px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.industry-panel__body {
  max-height: calc(100vh - 220px);
  overflow-y: auto;
}

.industry-panel :deep(.el-tree-node__content) {
  height: 42px;
  margin-bottom: 8px;
  padding: 0 12px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
}

.industry-panel :deep(.el-tree-node__content:hover),
.industry-panel :deep(.el-tree-node.is-current > .el-tree-node__content) {
  border-color: var(--el-color-primary);
  background-color: var(--el-color-primary-light-9);
  color: var(--el-color-primary);
}
</style>
