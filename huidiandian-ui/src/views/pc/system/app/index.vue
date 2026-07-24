<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="应用名称" prop="appName">
        <el-input v-model="queryParams.appName" placeholder="请输入应用名称" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="应用标识" prop="appKey">
        <el-input v-model="queryParams.appKey" placeholder="请输入应用标识" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="Plus" @click="handleAdd" v-hasPermi="['system:app:add']">新增应用</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="success" plain icon="Edit" :disabled="single" @click="handleUpdate" v-hasPermi="['system:app:edit']">修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete" v-hasPermi="['system:app:remove']">删除</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="appList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="应用名称" align="center" prop="appName" />
      <el-table-column label="应用标识" align="center" prop="appKey" />
      <el-table-column label="状态" align="center" prop="status">
        <template #default="scope">
          <el-tag v-if="scope.row.status === '0'" type="warning">创建中...</el-tag>
          <el-tag v-else-if="scope.row.status === '1'" type="success">正常</el-tag>
          <el-tag v-else-if="scope.row.status === '2'" type="danger">初始化失败</el-tag>
          <el-tag v-else type="info">已停用</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="归属人" align="center" prop="ownerName" />
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button 
            link 
            type="primary" 
            icon="Position" 
            @click="handleEnter(scope.row)" 
            v-hasPermi="['system:app:enter']"
            :disabled="scope.row.status !== '1'"
          >进入应用</el-button>
          <el-button link type="primary" icon="Setting" @click="handleQuota(scope.row)" v-hasPermi="['system:app:edit']">配额</el-button>
          <el-button link type="primary" icon="Connection" @click="handleSlave(scope.row)" v-hasPermi="['system:app:edit']" :disabled="scope.row.status !== '1'">从库配置</el-button>
          <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['system:app:edit']">修改</el-button>
          <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['system:app:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />

    <!-- 添加或修改应用对话框 -->
    <el-dialog :title="title" v-model="open" width="600px" append-to-body>
      <el-form ref="appRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="应用名称" prop="appName">
          <el-input v-model="form.appName" placeholder="请输入应用名称" />
        </el-form-item>
        <!-- <el-form-item label="前端地址" prop="frontendUrl">
          <el-input v-model="form.frontendUrl" placeholder="请输入应用前端访问地址" />
        </el-form-item> -->
        <el-form-item label="独立提示词">
          <el-radio-group v-model="form.isIndependentPrompt">
            <el-radio label="1">启用</el-radio>
            <el-radio label="0">禁用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" placeholder="请输入内容" />
        </el-form-item>
      </el-form>

      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 微应用配额修改对话框 -->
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

    <!-- 微应用从库配置对话框 -->
    <el-dialog title="只读从库配置 (读写分离)" v-model="openSlave" width="550px" append-to-body>
      <el-form ref="slaveRef" :model="slaveForm" label-width="120px">
        <el-alert title="配置只读从库后，低代码模块的纯查询请求将自动切流到从库运行。如果不启用，请清空 URL 后保存。" type="info" :closable="false" style="margin-bottom: 20px;" />
        <el-form-item label="从库 JDBC URL" prop="dbSlaveUrl">
          <el-input v-model="slaveForm.dbSlaveUrl" placeholder="请输入从库 JDBC URL，例如 jdbc:mysql://192.168.1.51:3306/db_xxx?..." clearable />
        </el-form-item>
        <el-form-item label="从库用户名" prop="dbSlaveUsername">
          <el-input v-model="slaveForm.dbSlaveUsername" placeholder="为空则默认复用主库" clearable />
        </el-form-item>
        <el-form-item label="从库密码" prop="dbSlavePassword">
          <el-input v-model="slaveForm.dbSlavePassword" type="password" show-password placeholder="留空默认不修改密码，首次配置为空则复用主库" clearable />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitSlave">确 定</el-button>
          <el-button @click="openSlave = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="App">
import { listApp, getApp, delApp, addApp, updateApp } from "@/api/system/app";
import { getQuota, updateQuota } from "@/api/system/quota";
import request from "@/utils/request";

const { proxy } = getCurrentInstance();

const appList = ref([]);
const open = ref(false);
const openQuota = ref(false);
const openSlave = ref(false);
const loading = ref(true);
const showSearch = ref(true);
const ids = ref([]);
const appNames = ref([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);
const title = ref("");

const data = reactive({
  form: {},
  quotaForm: {},
  slaveForm: {},
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    appName: undefined,
    appKey: undefined
  },
  rules: {
    appName: [{ required: true, message: "应用名称不能为空", trigger: "blur" }]
  }
});

const { queryParams, form, rules, quotaForm, slaveForm } = toRefs(data);
let intervalId = null;

function getList() {
  loading.value = true;
  listApp(queryParams.value).then(response => {
    appList.value = response.rows;
    total.value = response.total;
    loading.value = false;
    
    // Check if there are apps in 'Creating' status
    checkPolling();
  });
}

function checkPolling() {
  const hasCreating = appList.value.some(app => app.status === '0');
  if (hasCreating && !intervalId) {
    intervalId = setInterval(() => {
      listApp(queryParams.value).then(response => {
        appList.value = response.rows;
        if (!appList.value.some(app => app.status === '0')) {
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
    dbUrl: undefined,
    frontendUrl: undefined,
    status: "0",
    isIndependentPrompt: "0"

  };
  proxy.resetForm("appRef");
}

function handleQuery() {
  queryParams.value.pageNum = 1;
  getList();
}

function resetQuery() {
  proxy.resetForm("queryRef");
  handleQuery();
}

function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.appId);
  appNames.value = selection.map(item => item.appName);
  single.value = selection.length != 1;
  multiple.value = !selection.length;
}

/** 修改配额操作 */
function handleQuota(row) {
  const appId = row.appId;
  getQuota(appId).then(response => {
    quotaForm.value = response.data;
    if (!quotaForm.value) {
       // 如果没查到（容错），则初始化一个基本对象
       quotaForm.value = { appId: appId, maxTables: 50, maxRowsPerTable: 10000, maxUsers: 100 };
    }
    openQuota.value = true;
  });
}

/** 提交配额修改 */
function submitQuota() {
    updateQuota(quotaForm.value).then(response => {
        proxy.$modal.msgSuccess("配额修改成功");
        openQuota.value = false;
    });
}

/** 只读从库配置操作 */
function handleSlave(row) {
  const appId = row.appId;
  getApp(appId).then(response => {
    slaveForm.value = {
      appId: response.data.appId,
      dbSlaveUrl: response.data.dbSlaveUrl,
      dbSlaveUsername: response.data.dbSlaveUsername,
      dbSlavePassword: "" // 密码默认隐藏以防泄露，留空表示不修改密码
    };
    openSlave.value = true;
  });
}

/** 提交从库只读配置 */
function submitSlave() {
  const submitData = { ...slaveForm.value };
  if (!submitData.dbSlavePassword) {
    // 密码留空则不传递该字段，避免后端将原密码覆盖
    delete submitData.dbSlavePassword;
  }
  updateApp(submitData).then(response => {
    proxy.$modal.msgSuccess("只读从库配置更新成功，连接池已无缝热重载");
    openSlave.value = false;
    getList();
  });
}

function handleAdd() {
  reset();
  open.value = true;
  title.value = "添加微应用";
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
    if (valid) {
      if (form.value.appId != null) {
        updateApp(form.value).then(response => {
          proxy.$modal.msgSuccess("修改成功");
          open.value = false;
          getList();
        });
      } else {
        addApp(form.value).then(response => {
          proxy.$modal.msgSuccess("创建申请已提交，系统正在初始化，请稍候...");
          open.value = false;
          getList();
        });
      }
    }
  });
}

function handleDelete(row) {
  const appIds = row.appId || ids.value;
  const names = row.appName || appNames.value;
  proxy.$modal.confirm('确认删除应用名称为"' + names + '"的数据项？ (物理库需要管理员手动清理)').then(function() {
    return delApp(appIds);
  }).then(() => {
    getList();
    proxy.$modal.msgSuccess("删除成功");
  }).catch(() => {});
}

function handleEnter(row) {
    // 进入子应用前，获取子系统的配置并存入 sessionStorage（参考 login.vue）
    Promise.all([
      request({ url: '/system/config/configKey/sys.login.jump', method: 'get', headers: { 'X-App-Id': row.appKey } }),
      request({ url: '/system/config/configKey/sys.home.tab', method: 'get', headers: { 'X-App-Id': row.appKey } }),
      request({ url: '/system/config/configKey/sys.login.jump.url', method: 'get', headers: { 'X-App-Id': row.appKey } })
    ]).then(([jumpRes, tabRes, urlRes]) => {
      const loginJump = jumpRes.msg || '启用'
      const homeTab = tabRes.msg || '显示'
      const jumpUrl = urlRes.msg || ''

      // 以作用域键存入 sessionStorage（按 App-Id 隔离主/子系统配置）
      sessionStorage.setItem(`sys_login_jump_${row.appKey}`, loginJump)
      sessionStorage.setItem(`sys_home_tab_${row.appKey}`, homeTab)
      sessionStorage.setItem(`sys_login_jump_url_${row.appKey}`, jumpUrl)

      let url
      // 如果登录跳转配置为"启用"且指定了跳转网址，则跳转到该网址
      if (loginJump === '启用' && jumpUrl) {
        url = jumpUrl.startsWith('/') && !jumpUrl.startsWith('/app/') && !jumpUrl.startsWith('http')
          ? `/app/${row.appKey}${jumpUrl}`
          : jumpUrl
      } else {
        url = `/app/${row.appKey}/index`
      }
      window.open(url, '_blank');
      proxy.$modal.msgSuccess("正在进入子应用：" + row.appName);
    }).catch(() => {
      // 获取配置失败时，走默认首页
      const url = `/app/${row.appKey}/index`
      window.open(url, '_blank');
      proxy.$modal.msgSuccess("正在进入子应用：" + row.appName);
    })
}

getList();
</script>
