<template>
  <div class="app-container">
    <el-form ref="queryRef" :model="queryParams" :inline="true" class="lc-query-form">
      <el-form-item prop="stepId">
        <el-select v-model="queryParams.stepId" clearable placeholder="请选择步骤">
          <el-option label="全部" value="" />
          <el-option label="W1" value="W1" />
          <el-option label="W2" value="W2" />
          <el-option label="W3" value="W3" />
        </el-select>
      </el-form-item>
      <el-form-item prop="model">
        <el-input v-model="queryParams.model" clearable placeholder="请输入模型名" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item prop="firstPass">
        <el-select v-model="queryParams.firstPass" clearable placeholder="请选择首轮通过">
          <el-option label="全部" value="" />
          <el-option label="是" :value="1" />
          <el-option label="否" :value="0" />
        </el-select>
      </el-form-item>
      <el-form-item prop="finalPass">
        <el-select v-model="queryParams.finalPass" clearable placeholder="请选择最终通过">
          <el-option label="全部" value="" />
          <el-option label="是" :value="1" />
          <el-option label="否" :value="0" />
        </el-select>
      </el-form-item>
    </el-form>

    <div class="lc-operation-toolbar mb8">
      <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
      <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      <el-button icon="Filter" @click="advancedOpen = true">高级查询</el-button>
      <el-button type="success" plain @click="loadAggregate">刷新聚合</el-button>
    </div>

    <el-drawer v-model="advancedOpen" title="高级查询" size="420px">
      <el-form :model="queryParams" label-width="88px">
        <el-form-item label="步骤">
          <el-select v-model="queryParams.stepId" clearable placeholder="请选择步骤">
            <el-option label="全部" value="" />
            <el-option label="W1" value="W1" />
            <el-option label="W2" value="W2" />
            <el-option label="W3" value="W3" />
          </el-select>
        </el-form-item>
        <el-form-item label="模型">
          <el-input v-model="queryParams.model" clearable placeholder="请输入模型名" />
        </el-form-item>
        <el-form-item label="首轮通过">
          <el-select v-model="queryParams.firstPass" clearable placeholder="请选择首轮通过">
            <el-option label="全部" value="" />
            <el-option label="是" :value="1" />
            <el-option label="否" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="最终通过">
          <el-select v-model="queryParams.finalPass" clearable placeholder="请选择最终通过">
            <el-option label="全部" value="" />
            <el-option label="是" :value="1" />
            <el-option label="否" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="时间范围">
          <el-date-picker
            v-model="dateRange"
            type="datetimerange"
            value-format="YYYY-MM-DD HH:mm:ss"
            range-separator="-"
            start-placeholder="开始"
            end-placeholder="结束"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button type="primary" icon="Search" @click="handleAdvancedQuery">查询</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </template>
    </el-drawer>

    <el-alert
      class="mb8"
      title="按模型与提示词版本对比 W1/W2/W3 首轮/最终通过率、Token 与耗时；部署前需执行 ai_lowcode_step_quality_log 建表。"
      type="info"
      :closable="false"
      show-icon
    />

    <el-card shadow="never" class="mb8">
      <template #header>
        <span>聚合看板（step / model / prompt_version）</span>
      </template>
      <el-table v-loading="aggregateLoading" :data="aggregateRows" max-height="360">
        <el-table-column label="步骤" prop="stepId" width="70" align="center" />
        <el-table-column label="模型" prop="model" min-width="120" show-overflow-tooltip />
        <el-table-column label="提示词版本" prop="promptVersion" min-width="140" show-overflow-tooltip />
        <el-table-column label="样本数" prop="totalCount" width="80" align="center" />
        <el-table-column label="首轮通过率" width="110" align="center">
          <template #default="{ row }">{{ formatRate(row.firstPassRate) }}</template>
        </el-table-column>
        <el-table-column label="最终通过率" width="110" align="center">
          <template #default="{ row }">{{ formatRate(row.finalPassRate) }}</template>
        </el-table-column>
        <el-table-column label="均输入Token" width="110" align="center">
          <template #default="{ row }">{{ formatNum(row.avgInputTokens) }}</template>
        </el-table-column>
        <el-table-column label="均总Token" width="100" align="center">
          <template #default="{ row }">{{ formatNum(row.avgTotalTokens) }}</template>
        </el-table-column>
        <el-table-column label="均尝试" width="80" align="center">
          <template #default="{ row }">{{ formatNum(row.avgAttemptCount) }}</template>
        </el-table-column>
        <el-table-column label="P50耗时ms" width="100" align="center">
          <template #default="{ row }">{{ row.p50StepElapsedMs ?? '-' }}</template>
        </el-table-column>
        <el-table-column label="P95耗时ms" width="100" align="center">
          <template #default="{ row }">{{ row.p95StepElapsedMs ?? '-' }}</template>
        </el-table-column>
        <el-table-column label="均Golden数" width="100" align="center">
          <template #default="{ row }">{{ formatNum(row.avgGoldenSampleCount) }}</template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-card shadow="never">
      <template #header>
        <span>明细日志</span>
      </template>
      <el-table ref="rowSelectionTableRef" v-loading="loading" :data="rows" @row-click="handleTableRowClick">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column label="步骤" prop="stepId" width="70" align="center" />
        <el-table-column label="模型" prop="model" min-width="110" show-overflow-tooltip />
        <el-table-column label="提示词版本" prop="promptVersion" min-width="120" show-overflow-tooltip />
        <el-table-column label="首轮" prop="firstPass" width="70" align="center">
          <template #default="{ row }">
            <el-tag :type="row.firstPass === 1 ? 'success' : 'danger'">{{ row.firstPass === 1 ? '是' : '否' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="最终" prop="finalPass" width="70" align="center">
          <template #default="{ row }">
            <el-tag :type="row.finalPass === 1 ? 'success' : 'danger'">{{ row.finalPass === 1 ? '是' : '否' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="尝试" prop="attemptCount" width="70" align="center" />
        <el-table-column label="输入Token" prop="inputTokens" width="100" align="center" />
        <el-table-column label="总Token" prop="totalTokens" width="90" align="center" />
        <el-table-column label="步骤耗时ms" prop="stepElapsedMs" width="110" align="center" />
        <el-table-column label="Golden" prop="goldenSampleCount" width="80" align="center" />
        <el-table-column label="错误类型" prop="errorType" min-width="110" show-overflow-tooltip />
        <el-table-column label="traceId" prop="traceId" min-width="140" show-overflow-tooltip />
        <el-table-column label="时间" prop="createTime" width="180">
          <template #default="{ row }">{{ parseTime(row.createTime) }}</template>
        </el-table-column>
      </el-table>
      <pagination
        v-show="total > 0"
        :total="total"
        v-model:page="queryParams.pageNum"
        v-model:limit="queryParams.pageSize"
        @pagination="getList"
      />
    </el-card>
  </div>
</template>

<script setup name="AiStepQuality">
import { listAiStepQuality, aggregateAiStepQuality } from "@/api/lowCode/aiStepQuality";
import { useTableRowSelection } from "@/utils/tableRowSelection";

const { rowSelectionTableRef, handleTableRowClick } = useTableRowSelection();
const { proxy } = getCurrentInstance();
const loading = ref(false);
const aggregateLoading = ref(false);
const rows = ref([]);
const aggregateRows = ref([]);
const total = ref(0);
const dateRange = ref([]);
const advancedOpen = ref(false);
const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  stepId: undefined,
  model: undefined,
  firstPass: undefined,
  finalPass: undefined,
  beginTime: undefined,
  endTime: undefined
});

function applyDateRange() {
  if (dateRange.value && dateRange.value.length === 2) {
    queryParams.beginTime = dateRange.value[0];
    queryParams.endTime = dateRange.value[1];
  } else {
    queryParams.beginTime = undefined;
    queryParams.endTime = undefined;
  }
}

function defaultRange() {
  const end = new Date();
  const begin = new Date(end.getTime() - 7 * 24 * 3600 * 1000);
  const fmt = (d) => proxy.parseTime(d, "{y}-{m}-{d} {h}:{i}:{s}");
  dateRange.value = [fmt(begin), fmt(end)];
}

function getList() {
  applyDateRange();
  loading.value = true;
  listAiStepQuality(queryParams).then(response => {
    rows.value = response.rows;
    total.value = response.total;
  }).finally(() => {
    loading.value = false;
  });
}

function loadAggregate() {
  applyDateRange();
  if (!queryParams.beginTime || !queryParams.endTime) {
    proxy.$modal.msgWarning("请先选择时间范围");
    return;
  }
  aggregateLoading.value = true;
  aggregateAiStepQuality({
    beginTime: queryParams.beginTime,
    endTime: queryParams.endTime,
    stepId: queryParams.stepId,
    model: queryParams.model
  }).then(response => {
    aggregateRows.value = response.data || [];
  }).finally(() => {
    aggregateLoading.value = false;
  });
}

function handleQuery() {
  queryParams.pageNum = 1;
  getList();
  loadAggregate();
}

function handleAdvancedQuery() {
  handleQuery();
  advancedOpen.value = false;
}

function resetQuery() {
  proxy.resetForm("queryRef");
  defaultRange();
  handleQuery();
}

function formatRate(value) {
  if (value == null || Number.isNaN(Number(value))) {
    return "-";
  }
  return (Number(value) * 100).toFixed(1) + "%";
}

function formatNum(value) {
  if (value == null || Number.isNaN(Number(value))) {
    return "-";
  }
  return Number(value).toFixed(1);
}

defaultRange();
handleQuery();
</script>
