<template>
  <el-drawer v-model="visible" :title="drawerTitle" size="1000px" append-to-body destroy-on-close>
    <div class="version-toolbar">
      <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" range-separator="至"
        start-placeholder="开始日期" end-placeholder="结束日期" style="width: 260px;" clearable />
      <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
      <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      <el-button type="primary" plain icon="DocumentCopy" :disabled="selectedVersions.length !== 2"
        @click="handleCompareSelected">对比选中</el-button>
      <el-button plain icon="Download" @click="handleExport">导出</el-button>
    </div>

    <el-table v-loading="loading" :data="versionList" style="width: 100%" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="50" align="center" />
      <el-table-column label="版本号" align="center" width="130">
        <template #default="{ row }">
          <span>{{ row.versionNum }}</span>
          <el-tag v-if="row.versionNum === currentVersion" size="small" type="success" effect="plain"
            style="margin-left: 4px;">当前</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" align="center" width="160">
        <template #default="{ row }">
          <span>{{ parseTime(row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作人" align="center" prop="createBy" width="110" show-overflow-tooltip />
      <el-table-column label="变更摘要" align="center" prop="changeSummary" min-width="200" show-overflow-tooltip>
        <template #default="{ row }">
          <span>{{ row.changeSummary || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="来源版本" align="center" prop="sourceVersion" width="110">
        <template #default="{ row }">
          <span>{{ row.sourceVersion || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="220" class-name="small-padding fixed-width">
        <template #default="{ row }">
          <el-button link type="primary" icon="View" @click="handleDetail(row)">查看</el-button>
          <el-button link type="primary" icon="DocumentCopy" :disabled="!currentVersion || row.versionNum === currentVersion"
            @click="handleCompareWithCurrent(row)">对比当前</el-button>
          <el-button link type="warning" icon="RefreshLeft" :disabled="row.versionNum === currentVersion"
            @click="handleRollback(row)">回滚</el-button>
        </template>
      </el-table-column>
    </el-table>
    <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize" @pagination="getList" />

    <!-- 版本详情 -->
    <el-dialog v-model="detailOpen" :title="'版本详情 - ' + (detail.versionNum || '')" width="880px" append-to-body>
      <el-descriptions :column="2" border size="small" class="mb12">
        <el-descriptions-item label="版本号">{{ detail.versionNum }}</el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ parseTime(detail.createTime) }}</el-descriptions-item>
        <el-descriptions-item label="操作人">{{ detail.createBy || '-' }}</el-descriptions-item>
        <el-descriptions-item label="来源版本">{{ detail.sourceVersion || '-' }}</el-descriptions-item>
        <el-descriptions-item label="变更摘要" :span="2">{{ detail.changeSummary || '-' }}</el-descriptions-item>
      </el-descriptions>
      <el-tabs v-model="detailTab">
        <el-tab-pane label="SQL" name="sql">
          <pre class="code-block">{{ detail.customSql || '（该版本未使用自定义 SQL）' }}</pre>
        </el-tab-pane>
        <el-tab-pane label="入参定义" name="req">
          <pre class="code-block">{{ prettyJson(detail.reqParamsJson) }}</pre>
        </el-tab-pane>
        <el-tab-pane label="返回字段" name="res">
          <pre class="code-block">{{ prettyJson(detail.resParamsJson) }}</pre>
        </el-tab-pane>
        <el-tab-pane label="配置" name="config">
          <pre class="code-block">{{ prettyJson(detail.configJson) }}</pre>
        </el-tab-pane>
      </el-tabs>
    </el-dialog>

    <!-- 版本对比 -->
    <el-dialog v-model="diffOpen" :title="'版本对比 ' + diffFrom + ' → ' + diffTo" width="900px" append-to-body>
      <el-table :data="diffFields" border size="small" max-height="360">
        <el-table-column label="字段" align="center" width="140">
          <template #default="{ row }">
            <span>{{ fieldLabels[row.field] || row.field }}</span>
          </template>
        </el-table-column>
        <el-table-column label="原值" align="left" prop="from" show-overflow-tooltip>
          <template #default="{ row }">
            <span>{{ row.from == null ? '（空）' : row.from }}</span>
          </template>
        </el-table-column>
        <el-table-column label="新值" align="left" prop="to" show-overflow-tooltip>
          <template #default="{ row }">
            <span>{{ row.to == null ? '（空）' : row.to }}</span>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!diffFields.length" description="两个版本字段定义一致" :image-size="80" />
      <div v-if="sqlDiffChange" style="margin-top: 12px;">
        <el-button type="primary" plain icon="DocumentCopy" @click="sqlDiffOpen = true">查看 SQL 行级差异</el-button>
      </div>
    </el-dialog>

    <DataServiceSqlDiffDialog v-model="sqlDiffOpen" :change="sqlDiffChange" />
  </el-drawer>
</template>

<script setup name="DataServiceVersionDialog">
import { ref, reactive, computed, watch, getCurrentInstance } from 'vue';
import { ElMessageBox } from 'element-plus';
import { parseTime } from '@/utils/huidiandian';
import { listServiceVersions, getNextServiceVersion, diffServiceVersions, rollbackServiceVersion } from '@/api/lowCode/dataService';
import DataServiceSqlDiffDialog from '@/components/lowCode/DataServiceSqlDiffDialog';

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  serviceCode: {
    type: String,
    default: ''
  },
  serviceName: {
    type: String,
    default: ''
  },
  currentVersion: {
    type: String,
    default: ''
  },
  currentSql: {
    type: String,
    default: ''
  }
});

const emit = defineEmits(['update:modelValue', 'success']);
const { proxy } = getCurrentInstance();

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
});

const drawerTitle = computed(() => {
  const name = props.serviceName || props.serviceCode;
  return '历史版本 - ' + name;
});

const loading = ref(false);
const versionList = ref([]);
const total = ref(0);
const dateRange = ref([]);
const selectedVersions = ref([]);

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10
});

const detailOpen = ref(false);
const detailTab = ref('sql');
const detail = ref({});

const diffOpen = ref(false);
const diffFrom = ref('');
const diffTo = ref('');
const diffFields = ref([]);
const sqlDiffOpen = ref(false);
const sqlDiffChange = ref(null);

const fieldLabels = {
  serviceType: '服务类型',
  pageId: '绑定页面',
  modelId: '关联模型',
  configJson: '配置定义',
  customSql: '自定义SQL',
  reqParamsJson: '入参定义',
  resParamsJson: '返回字段'
};

watch(() => props.modelValue, (val) => {
  if (val) {
    queryParams.pageNum = 1;
    dateRange.value = [];
    selectedVersions.value = [];
    getList();
  }
});

function getList() {
  if (!props.serviceCode) {
    return;
  }
  loading.value = true;
  const params = {
    pageNum: queryParams.pageNum,
    pageSize: queryParams.pageSize,
    serviceCode: props.serviceCode
  };
  if (dateRange.value && dateRange.value.length === 2) {
    params.beginTime = dateRange.value[0] + ' 00:00:00';
    params.endTime = dateRange.value[1] + ' 23:59:59';
  }
  listServiceVersions(params).then(response => {
    versionList.value = response.rows || response.data?.records || [];
    total.value = Number(response.total || response.data?.total) || 0;
    loading.value = false;
  }).catch(() => {
    loading.value = false;
  });
}

function handleQuery() {
  queryParams.pageNum = 1;
  getList();
}

function resetQuery() {
  dateRange.value = [];
  handleQuery();
}

function handleSelectionChange(selection) {
  selectedVersions.value = selection;
}

function handleDetail(row) {
  detail.value = { ...row };
  detailTab.value = 'sql';
  detailOpen.value = true;
}

function handleCompareSelected() {
  const sorted = [...selectedVersions.value].sort((a, b) => versionIndex(a.versionNum) - versionIndex(b.versionNum));
  openDiff(sorted[0], sorted[1]);
}

function handleCompareWithCurrent(row) {
  const currentRow = { versionNum: props.currentVersion, customSql: props.currentSql };
  if (versionIndex(row.versionNum) <= versionIndex(props.currentVersion)) {
    openDiff(row, currentRow);
  } else {
    openDiff(currentRow, row);
  }
}

function openDiff(fromRow, toRow) {
  diffFrom.value = fromRow.versionNum;
  diffTo.value = toRow.versionNum;
  diffFields.value = [];
  sqlDiffChange.value = (fromRow.customSql || toRow.customSql) ? {
    action: 'modify',
    code: props.serviceCode,
    oldSql: fromRow.customSql || '',
    newSql: toRow.customSql || ''
  } : null;
  diffOpen.value = true;
  diffServiceVersions({
    serviceCode: props.serviceCode,
    from: fromRow.versionNum,
    to: toRow.versionNum
  }).then(response => {
    diffFields.value = response.data?.fields || [];
  });
}

function handleRollback(row) {
  getNextServiceVersion(props.serviceCode).then(response => {
    const nextVersion = response.data || 'v1.0.N';
    return ElMessageBox.prompt(
      '将用 ' + row.versionNum + ' 覆盖当前 ' + (props.currentVersion || '-') + '，并生成 ' + nextVersion
        + '。请输入服务编码「' + props.serviceCode + '」以确认：',
      '确认回滚',
      {
        confirmButtonText: '确认回滚',
        cancelButtonText: '取消',
        type: 'warning',
        inputPlaceholder: '请输入服务编码',
        inputValidator: (val) => (val || '').trim() === props.serviceCode || '输入的服务编码不一致'
      }
    ).then(() => {
      return rollbackServiceVersion({ serviceCode: props.serviceCode, versionNum: row.versionNum });
    }).then((res) => {
      proxy.$modal.msgSuccess(res.msg || '回滚成功');
      getList();
      emit('success');
    });
  }).catch(() => { });
}

function handleExport() {
  if (!versionList.value.length) {
    proxy.$modal.msgWarning('暂无可导出的版本记录');
    return;
  }
  const header = ['版本号', '创建时间', '操作人', '变更摘要', '来源版本'];
  const rows = versionList.value.map(item => [
    item.versionNum,
    parseTime(item.createTime),
    item.createBy,
    item.changeSummary,
    item.sourceVersion
  ].map(csvCell).join(','));
  const content = '\ufeff' + [header.map(csvCell).join(','), ...rows].join('\r\n');
  const blob = new Blob([content], { type: 'text/csv;charset=utf-8;' });
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = props.serviceCode + '-versions.csv';
  link.click();
  URL.revokeObjectURL(url);
}

function csvCell(value) {
  const text = value == null ? '' : String(value);
  return '"' + text.replace(/"/g, '""') + '"';
}

function versionIndex(versionNum) {
  const match = /^v?(\d+)\.(\d+)\.(\d+)$/.exec(versionNum || '');
  if (!match) {
    return 0;
  }
  return Number(match[1]) * 1000000 + Number(match[2]) * 1000 + Number(match[3]);
}

function prettyJson(text) {
  if (!text) {
    return '（无）';
  }
  try {
    return JSON.stringify(JSON.parse(text), null, 2);
  } catch (e) {
    return text;
  }
}
</script>

<style scoped>
.version-toolbar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}

.code-block {
  margin: 0;
  padding: 12px;
  background: #f7f8fa;
  border: 1px solid #e6e9f0;
  border-radius: 6px;
  max-height: 420px;
  overflow: auto;
  font-family: Consolas, Monaco, monospace;
  font-size: 13px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-all;
}

.mb12 {
  margin-bottom: 12px;
}
</style>
