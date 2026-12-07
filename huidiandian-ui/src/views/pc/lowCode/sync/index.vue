<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="同步名称" prop="syncName">
        <el-input
          v-model="queryParams.syncName"
          placeholder="请输入同步名称"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="源类型" prop="sourceType">
        <el-select v-model="queryParams.sourceType" placeholder="请选择源类型" clearable>
          <el-option label="数据库" value="database" />
          <el-option label="API" value="api" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="状态" clearable>
          <el-option label="正常" value="0" />
          <el-option label="停用" value="1" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          icon="Plus"
          @click="handleAdd"
          v-hasPermi="['lowCode:sync:add']"
        >新增</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="configList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="ID" align="center" prop="id" />
      <el-table-column label="同步名称" align="center" prop="syncName" />
      <el-table-column label="源类型" align="center" prop="sourceType">
        <template #default="scope">
          <el-tag :type="scope.row.sourceType === 'database' ? 'primary' : 'success'">
            {{ scope.row.sourceType === 'database' ? '数据库' : 'API' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="目标表" align="center" prop="targetTable" />
      <el-table-column label="Cron表达式" align="center" prop="cronExpression" />
      <el-table-column label="状态" align="center" prop="status">
        <template #default="scope">
          <el-tag :type="scope.row.status === '0' ? 'success' : 'danger'">
            {{ scope.row.status === '0' ? '正常' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" align="center" prop="createTime" width="180" />
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-tooltip content="修改" placement="top">
            <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['lowCode:sync:edit']"></el-button>
          </el-tooltip>
          <el-tooltip content="执行" placement="top">
            <el-button link type="primary" icon="VideoPlay" @click="handleExecute(scope.row)" v-hasPermi="['lowCode:sync:execute']"></el-button>
          </el-tooltip>
          <el-tooltip content="日志" placement="top">
            <el-button link type="primary" icon="Tickets" @click="handleLog(scope.row)" v-hasPermi="['lowCode:sync:log:list']"></el-button>
          </el-tooltip>
          <el-tooltip content="删除" placement="top">
            <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['lowCode:sync:remove']"></el-button>
          </el-tooltip>
        </template>
      </el-table-column>
    </el-table>
    
    <pagination
      v-show="total > 0"
      :total="total"
      v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize"
      @pagination="getList"
    />

    <!-- 添加或修改数据同步配置对话框 -->
    <el-dialog :title="title" v-model="open" width="800px" append-to-body>
      <el-form ref="syncRef" :model="form" :rules="rules" label-width="100px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="同步名称" prop="syncName">
              <el-input v-model="form.syncName" placeholder="请输入同步名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="源类型" prop="sourceType">
              <el-select v-model="form.sourceType" placeholder="请选择源类型" style="width: 100%">
                <el-option label="数据库" value="database" />
                <el-option label="API" value="api" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <!-- API 配置项 -->
        <template v-if="form.sourceType === 'api'">
          <el-divider content-position="left">API 源配置</el-divider>
          <el-row>
            <el-col :span="18">
              <el-form-item label="请求地址" prop="apiConfig.url">
                <el-input v-model="apiConfig.url" placeholder="http://api.example.com/data" />
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item label="请求方式" prop="apiConfig.method">
                <el-select v-model="apiConfig.method" style="width: 100%">
                  <el-option label="GET" value="GET" />
                  <el-option label="POST" value="POST" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row>
            <el-col :span="12">
              <el-form-item label="数据路径" prop="apiConfig.dataPath">
                <el-input v-model="apiConfig.dataPath" placeholder="响应中数据的路径，如: data.list" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-form-item label="请求头 (JSON)">
            <el-input v-model="apiConfig.headers" type="textarea" placeholder='{"Authorization": "Bearer token"}' :rows="2" />
          </el-form-item>
          <el-form-item>
            <el-button type="success" icon="Connection" @click="handleFetchSourceFields">抓取 API 字段</el-button>
          </el-form-item>
        </template>

        <!-- 数据库配置项 -->
        <template v-if="form.sourceType === 'database'">
          <el-divider content-position="left">数据库源配置</el-divider>
          <el-row>
            <el-col :span="12">
              <el-form-item label="数据库类型">
                <el-select v-model="dbConfig.dbType" style="width: 100%">
                  <el-option label="MySQL" value="mysql" />
                  <el-option label="PostgreSQL" value="postgresql" />
                  <el-option label="Oracle" value="oracle" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="源表名">
                <el-input v-model="dbConfig.sourceTable" placeholder="请输入源数据库表名" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-form-item label="连接串">
            <el-input v-model="dbConfig.url" placeholder="jdbc:mysql://localhost:3306/db_name" />
          </el-form-item>
          <el-row>
            <el-col :span="12">
              <el-form-item label="用户名">
                <el-input v-model="dbConfig.username" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="密码">
                <el-input v-model="dbConfig.password" type="password" show-password />
              </el-form-item>
            </el-col>
          </el-row>
          <el-form-item>
            <el-button type="success" icon="Connection" @click="handleFetchSourceFields">抓取数据库字段</el-button>
          </el-form-item>
        </template>

        <el-divider content-position="left">目标配置 & 映射</el-divider>
        <el-row>
          <el-col :span="12">
            <el-form-item label="目标表" prop="targetTable">
              <el-input v-model="form.targetTable" placeholder="请选择或输入模型表" @blur="fetchTargetColumns">
                <template #append>
                  <el-button icon="Search" @click="handleTableSelectOpen" />
                </template>
              </el-input>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="同步策略" prop="syncStrategy">
              <el-select v-model="form.syncStrategy" placeholder="请选择策略" style="width: 100%">
                <el-option label="追加写入 (Insert)" value="insert" />
                <el-option label="覆盖/更新 (Upsert)" value="upsert" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="字段映射" prop="fieldMapping">
          <div class="field-mapping-container" style="width: 100%">
            <el-table :data="fieldMappings" border size="small" style="width: 100%">
              <el-table-column label="源字段 (Key)" prop="source">
                <template #default="scope">
                  <el-input v-model="scope.row.source" placeholder="API键名或DB列名" />
                </template>
              </el-table-column>
              <el-table-column width="40" align="center">
                <template #default>
                  <el-icon><Right /></el-icon>
                </template>
              </el-table-column>
              <el-table-column label="目标表字段" prop="target">
                <template #default="scope">
                  <el-select v-model="scope.row.target" filterable allow-create placeholder="选择或输入">
                    <el-option
                      v-for="col in targetColumns"
                      :key="col.columnName"
                      :label="col.columnName"
                      :value="col.columnName"
                    >
                      <span>{{ col.columnName }}</span>
                      <small style="color: #999; margin-left: 8px">{{ col.dataType }}</small>
                    </el-option>
                  </el-select>
                </template>
              </el-table-column>
              <el-table-column fixed="right" width="50" align="center">
                <template #header>
                  <el-button link type="primary" icon="Plus" @click="addMapping" />
                </template>
                <template #default="scope">
                  <el-button link type="danger" icon="Delete" @click="removeMapping(scope.$index)" />
                </template>
              </el-table-column>
            </el-table>
          </div>
        </el-form-item>

        <el-row>
          <el-col :span="12">
            <el-form-item label="Cron表达式" prop="cronExpression">
              <el-input v-model="form.cronExpression" placeholder="0 0/5 * * * ? (每5分钟一次)" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="status">
              <el-radio-group v-model="form.status">
                <el-radio label="0">正常</el-radio>
                <el-radio label="1">停用</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" placeholder="请输入备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 同步日志对话框 -->
    <el-dialog title="同步日志" v-model="logOpen" width="1000px" append-to-body>
      <el-table v-loading="logLoading" :data="logList">
        <el-table-column label="同步时间" align="center" prop="createTime" width="180" />
        <el-table-column label="状态" align="center" prop="status">
          <template #default="scope">
            <el-tag :type="scope.row.status === '0' ? 'success' : 'danger'">
              {{ scope.row.status === '0' ? '成功' : '失败' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="数量" align="center" prop="syncCount" width="80" />
        <el-table-column label="耗时(ms)" align="center" prop="costTime" width="100" />
        <el-table-column label="错误信息" align="center" prop="errorMessage" :show-overflow-tooltip="true" />
      </el-table>
      <pagination
        v-show="logTotal > 0"
        :total="logTotal"
        v-model:page="logQueryParams.pageNum"
        v-model:limit="logQueryParams.pageSize"
        @pagination="getLogList"
      />
    </el-dialog>

    <!-- 模型表选择对话框 -->
    <el-dialog title="选择模型表" v-model="tableSelectOpen" width="800px" append-to-body>
      <el-form :model="tableQueryParams" ref="tableQueryRef" :inline="true" label-width="68px">
        <el-form-item label="名称" prop="tableName">
          <el-input v-model="tableQueryParams.tableName" placeholder="表名" clearable @keyup.enter="handleTableQuery" />
        </el-form-item>
        <el-form-item label="描述" prop="tableComment">
          <el-input v-model="tableQueryParams.tableComment" placeholder="描述" clearable @keyup.enter="handleTableQuery" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="handleTableQuery">搜索</el-button>
        </el-form-item>
      </el-form>
      <el-table v-loading="tableLoading" :data="tableList" @row-click="handleTableSelect">
        <el-table-column label="表名称" align="center" prop="tableName" />
        <el-table-column label="表描述" align="center" prop="tableComment" />
        <el-table-column label="模块" align="center" prop="moduleName" />
        <el-table-column label="实体类" align="center" prop="className" />
        <el-table-column label="操作" align="center">
          <template #default="scope">
            <el-button link type="primary" @click="handleTableSelect(scope.row)">选择</el-button>
          </template>
        </el-table-column>
      </el-table>
      <pagination
        v-show="tableTotal > 0"
        :total="tableTotal"
        v-model:page="tableQueryParams.page"
        v-model:limit="tableQueryParams.size"
        @pagination="getTableList"
      />
    </el-dialog>
  </div>
</template>

<script setup name="Sync">
import { listConfig, getConfig, delConfig, addConfig, updateConfig, executeSync, listLog, getColumns, fetchSourceFields } from "@/api/lowCode/sync";
import { listModelTable } from "@/api/lowCode/model";
import { ref, reactive, toRefs, getCurrentInstance, onMounted, watch } from 'vue';

const { proxy } = getCurrentInstance();

const configList = ref([]);
const open = ref(false);
const loading = ref(true);
const showSearch = ref(true);
const ids = ref([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);
const title = ref("");

const logOpen = ref(false);
const logLoading = ref(true);
const logList = ref([]);
const logTotal = ref(0);

// 模型表选择
const tableSelectOpen = ref(false);
const tableLoading = ref(false);
const tableList = ref([]);
const tableTotal = ref(0);
const tableQueryParams = reactive({
  page: 1,
  size: 10,
  tableName: undefined,
  tableComment: undefined
});

// API/DB 配置子表单及映射
const apiConfig = ref({
  url: '',
  method: 'GET',
  headers: '',
  dataPath: 'data'
});
const dbConfig = ref({
  dbType: 'mysql',
  url: '',
  username: '',
  password: '',
  sourceTable: ''
});
const fieldMappings = ref([]);
const targetColumns = ref([]);

const data = reactive({
  form: {},
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    syncName: undefined,
    sourceType: undefined,
    status: undefined
  },
  rules: {
    syncName: [{ required: true, message: "同步名称不能为空", trigger: "blur" }],
    sourceType: [{ required: true, message: "源类型不能为空", trigger: "change" }],
    targetTable: [{ required: true, message: "目标表不能为空", trigger: "blur" }]
  },
  logQueryParams: {
    pageNum: 1,
    pageSize: 10,
    configId: undefined
  }
});

const { queryParams, form, rules, logQueryParams } = toRefs(data);

/** 抓取源字段并自动填充映射 */
function handleFetchSourceFields() {
  const payload = {
    sourceType: form.value.sourceType,
    sourceConfig: form.value.sourceType === 'api' ? JSON.stringify(apiConfig.value) : JSON.stringify(dbConfig.value)
  };
  
  if (form.value.sourceType === 'api' && !apiConfig.value.url) {
    proxy.$modal.msgError("请先输入 API 请求地址");
    return;
  }

  tableLoading.value = true;
  fetchSourceFields(payload).then(res => {
    const keys = res.data;
    if (keys && keys.length > 0) {
      keys.forEach(key => {
        // 检查是否已存在
        const exists = fieldMappings.value.some(m => m.source === key);
        if (!exists) {
          fieldMappings.value.push({
            source: key,
            target: '',
            title: key
          });
        }
      });
      proxy.$modal.msgSuccess("抓取成功，已追加至映射列表");
    } else {
      proxy.$modal.msgWarning("未能从源响应中识别到字段");
    }
  }).finally(() => {
    tableLoading.value = false;
  });
}

/** 查询模型表列表 */
function getTableList() {
  tableLoading.value = true;
  listModelTable(tableQueryParams).then(response => {
    tableList.value = response.data.records;
    tableTotal.value = response.data.total;
    tableLoading.value = false;
  });
}

/** 搜索模型表 */
function handleTableQuery() {
  tableQueryParams.page = 1;
  getTableList();
}

/** 开启模型表选择弹窗 */
function handleTableSelectOpen() {
  tableQueryParams.page = 1;
  tableSelectOpen.value = true;
  getTableList();
}

/** 选中模型表 */
function handleTableSelect(row) {
  form.value.targetTable = row.tableName;
  tableSelectOpen.value = false;
  // 选择新表时清空旧映射，并触发自动填充
  fieldMappings.value = [];
  fetchTargetColumns(true);
}

/** 查询数据同步配置列表 */
function getList() {
  loading.value = true;
  listConfig(queryParams.value).then(response => {
    configList.value = response.data.list;
    total.value = response.data.total;
    loading.value = false;
  });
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
    syncName: undefined,
    sourceType: 'api',
    sourceConfig: undefined,
    targetTable: undefined,
    fieldMapping: undefined,
    syncStrategy: 'upsert',
    cronExpression: undefined,
    status: "0",
    remark: undefined
  };
  apiConfig.value = { url: '', method: 'GET', headers: '', dataPath: 'data' };
  dbConfig.value = { dbType: 'mysql', url: '', username: '', password: '', sourceTable: '' };
  fieldMappings.value = [];
  targetColumns.value = [];
  proxy.resetForm("syncRef");
}

/** 增加字段映射 */
function addMapping() {
  fieldMappings.value.push({
    source: '',
    target: '',
    title: ''
  });
}

/** 移除字段映射 */
function removeMapping(index) {
  fieldMappings.value.splice(index, 1);
}

/** 获取目标表列信息 */
function fetchTargetColumns(autoFill = false) {
  if (!form.value.targetTable) return;
  getColumns(form.value.targetTable).then(res => {
    targetColumns.value = res.data;
    // 自动填充映射表格：根据目标表的列生成初始行
    if (autoFill && fieldMappings.value.length === 0) {
      fieldMappings.value = res.data.map(col => ({
        source: col.columnName || '', // 默认为空，或根据需要默认为列名
        target: col.columnName,
        title: col.columnName
      }));
    }
  }).catch(() => {
    targetColumns.value = [];
  });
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
  title.value = "添加数据同步配置";
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset();
  const id = row.id || ids.value;
  getConfig(id).then(response => {
    form.value = response.data;
    
    // 解析源配置
    if (form.value.sourceConfig) {
      try {
        const config = JSON.parse(form.value.sourceConfig);
        if (form.value.sourceType === 'api') {
          apiConfig.value = { ...apiConfig.value, ...config };
        } else {
          dbConfig.value = { ...dbConfig.value, ...config };
        }
      } catch (e) {
        console.error("解析源配置失败", e);
      }
    }

    // 解析字段映射
    if (form.value.fieldMapping) {
      try {
        fieldMappings.value = JSON.parse(form.value.fieldMapping);
      } catch (e) {
        fieldMappings.value = [];
      }
    }

    open.value = true;
    title.value = "修改数据同步配置";
    fetchTargetColumns();
  });
}

/** 提交按钮 */
function submitForm() {
  proxy.$refs["syncRef"].validate(valid => {
    if (valid) {
      // 序列化配置
      if (form.value.sourceType === 'api') {
        form.value.sourceConfig = JSON.stringify(apiConfig.value);
      } else {
        form.value.sourceConfig = JSON.stringify(dbConfig.value);
      }
      form.value.fieldMapping = JSON.stringify(fieldMappings.value);

      if (form.value.id != undefined) {
        updateConfig(form.value).then(response => {
          proxy.$modal.msgSuccess("修改成功");
          open.value = false;
          getList();
        });
      } else {
        addConfig(form.value).then(response => {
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
  const configIds = row.id || ids.value;
  proxy.$modal.confirm('是否确认删除数据同步配置编号为"' + configIds + '"的数据项？').then(function() {
    return delConfig(configIds);
  }).then(() => {
    getList();
    proxy.$modal.msgSuccess("删除成功");
  }).catch(() => {});
}

/** 执行同步按钮操作 */
function handleExecute(row) {
  proxy.$modal.confirm('是否确认立刻执行同步任务"' + row.syncName + '"？').then(function() {
    return executeSync(row.id);
  }).then(() => {
    proxy.$modal.msgSuccess("指令已发送，请查看日志");
  }).catch(() => {});
}

/** 日志按钮操作 */
function handleLog(row) {
  logOpen.value = true;
  logQueryParams.value.configId = row.id;
  getLogList();
}

/** 查询日志列表 */
function getLogList() {
  logLoading.value = true;
  listLog(logQueryParams.value).then(response => {
    logList.value = response.data.list;
    logTotal.value = response.data.total;
    logLoading.value = false;
  });
}

onMounted(() => {
  getList();
});
</script>

<style scoped>
.mb8 {
  margin-bottom: 8px;
}
.field-mapping-container {
  border: 1px solid #ebeef5;
  border-radius: 4px;
  padding: 5px;
  background: #f9f9f9;
}
</style>
