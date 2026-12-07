<template>
  <div class="app-container">
    <el-form ref="queryRef" :model="queryParams" :inline="true" label-width="80px">
      <el-form-item label="服务编码" prop="serviceCode">
        <el-input v-model="queryParams.serviceCode" clearable placeholder="请输入服务编码" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="主表" prop="tableName">
        <el-input v-model="queryParams.tableName" clearable placeholder="请输入主表名" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="审核状态" prop="reviewStatus">
        <el-select v-model="queryParams.reviewStatus" clearable placeholder="请选择">
          <el-option label="待审核" value="pending" />
          <el-option label="已采纳" value="accepted" />
          <el-option label="已拒绝" value="rejected" />
        </el-select>
      </el-form-item>
      <el-form-item label="最终通过" prop="finalPass">
        <el-select v-model="queryParams.finalPass" clearable placeholder="请选择">
          <el-option label="是" :value="1" />
          <el-option label="否" :value="0" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-alert
      class="mb8"
      title="本页仅查看生成日志。Golden 采纳/拒绝请通过 Service updateReviewStatus 或直接更新 DB；仅 final_pass=1、retry_count≤1 且 schema_fingerprint 非空的记录可被采纳。"
      type="info"
      :closable="false"
      show-icon
    />

    <el-table v-loading="loading" :data="rows">
      <el-table-column label="服务编码" prop="serviceCode" min-width="140" show-overflow-tooltip />
      <el-table-column label="主表" prop="tableName" min-width="120" show-overflow-tooltip />
      <el-table-column label="SQL" min-width="260" show-overflow-tooltip>
        <template #default="{ row }">
          <el-button link type="primary" @click="showDetail(row)">{{ effectiveSql(row) || '-' }}</el-button>
        </template>
      </el-table-column>
      <el-table-column label="重试" prop="retryCount" width="70" align="center" />
      <el-table-column label="通过" prop="finalPass" width="70" align="center">
        <template #default="{ row }">
          <el-tag :type="row.finalPass === 1 ? 'success' : 'danger'">{{ row.finalPass === 1 ? '是' : '否' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="审核状态" prop="reviewStatus" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="statusType(row.reviewStatus)">{{ statusText(row.reviewStatus) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="审核人" prop="reviewBy" width="110" show-overflow-tooltip />
      <el-table-column label="生成时间" prop="createTime" width="180">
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

    <el-dialog v-model="detailOpen" title="SQL 样本详情" width="760px" append-to-body>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="服务编码">{{ detail.serviceCode }}</el-descriptions-item>
        <el-descriptions-item label="主表">{{ detail.tableName }}</el-descriptions-item>
        <el-descriptions-item label="数据库方言">{{ detail.dbDialect }}</el-descriptions-item>
        <el-descriptions-item label="Schema 指纹">{{ detail.schemaFingerprint }}</el-descriptions-item>
      </el-descriptions>
      <el-input class="mt12" :model-value="effectiveSql(detail)" type="textarea" :rows="12" readonly />
      <el-alert v-if="detail.errorMsg" class="mt12" :title="detail.errorMsg" type="warning" :closable="false" />
    </el-dialog>
  </div>
</template>

<script setup name="AiSqlGenLog">
import { listAiSqlGenLog } from "@/api/lowCode/aiSqlGenLog";

const { proxy } = getCurrentInstance();
const loading = ref(false);
const rows = ref([]);
const total = ref(0);
const detailOpen = ref(false);
const detail = ref({});
const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  serviceCode: undefined,
  tableName: undefined,
  reviewStatus: "pending",
  finalPass: 1
});

function getList() {
  loading.value = true;
  listAiSqlGenLog(queryParams).then(response => {
    rows.value = response.rows;
    total.value = response.total;
  }).finally(() => {
    loading.value = false;
  });
}

function handleQuery() {
  queryParams.pageNum = 1;
  getList();
}

function resetQuery() {
  proxy.resetForm("queryRef");
  queryParams.reviewStatus = "pending";
  queryParams.finalPass = 1;
  handleQuery();
}

function effectiveSql(row) {
  return row.fixedSql || row.sqlText;
}

function statusText(status) {
  return { pending: "待审核", accepted: "已采纳", rejected: "已拒绝" }[status] || status;
}

function statusType(status) {
  return { pending: "warning", accepted: "success", rejected: "danger" }[status] || "info";
}

function showDetail(row) {
  detail.value = row;
  detailOpen.value = true;
}

getList();
</script>

<style scoped>
.mt12 {
  margin-top: 12px;
}
</style>
