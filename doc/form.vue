<template>
<template>
  <div class="purchase-order-detail" data-lc-page="standalone_form" data-lc-table="lc_cgd">
    <el-tabs v-model="activeTab" type="border-card" class="detail-tabs">
      <!-- 页签一：采购单基本信息 -->
      <el-tab-pane label="采购单基本信息" name="basic">
        <lc-form
          ref="basicFormRef"
          table-name="lc_cgd"
          :id="recordId"
          :mode="formMode"
          @success="handleFormSuccess"
        />
      </el-tab-pane>

      <!-- 页签二：物品明细 -->
      <el-tab-pane label="物品明细" name="items">
        <div class="tab-content">
          <lc-list
            ref="itemsListRef"
            table-name="lc_wpmx"
            :parent-id="recordId"
            parent-key="wpmx"
            :show-summary="true"
            :summary-fields="['sl', 'je']"
            :enable-add="true"
            :enable-edit="true"
            :enable-delete="true"
            :enable-select="true"
            @data-changed="refreshAllCharts"
          />
        </div>
      </el-tab-pane>

      <!-- 页签三：关联采购申请单 -->
      <el-tab-pane label="关联采购申请单" name="requisition">
        <div class="tab-content">
          <lc-form
            ref="requisitionFormRef"
            table-name="lc_cgsqd"
            :id="requisitionId"
            mode="view"
            :show-actions="false"
            :enable-link="true"
            :link-fields="['title']"
          />
          <div class="tab-actions">
            <el-button type="primary" @click="handleViewRequisition">查看申请单</el-button>
            <el-button type="warning" @click="handleChangeRequisition">更换申请单</el-button>
          </div>
        </div>
      </el-tab-pane>

      <!-- 页签四：关联采购订单 -->
      <el-tab-pane label="关联采购订单" name="orders">
        <div class="tab-content">
          <lc-list
            ref="ordersListRef"
            table-name="lc_cgdd"
            :parent-id="recordId"
            parent-key="cgd"
            :enable-add="true"
            :enable-view="true"
            :link-fields="['title']"
            @data-changed="refreshAllCharts"
          />
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 底部按钮区域 -->
    <div class="footer-actions">
      <el-button type="primary" @click="handleSave">保存</el-button>
      <el-button @click="handleCancel">取消</el-button>
    </div>
  </div>
</template>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import request from '@/utils/request';

/* __LC_CUSTOM_START__ */
/* __LC_CUSTOM_START__ */
/* __LC_CUSTOM_END__ */

// 图表与统计参数联动
const chartParams = ref({
  cgzt: '',
  shzt: '',
  start_date: '',
  end_date: ''
})

// 统计指标卡数据
const statsData = ref({
  total_orders: 0,
  total_amount: 0,
  total_paid: 0,
  total_unpaid: 0
})

// 图表数据
const chartData = ref({
  status_dist: [],
  dept_rank: [],
  item_ratio: [],
  monthly_trend: []
})

// 加载统计指标卡
const loadStatsSummary = async () => {
  try {
    const res = await request.post('/api/lc/data-service/api_stats_cgd_summary', chartParams.value, { headers: { repeatSubmit: false } })
    if (res.code === 200) {
      statsData.value = res.data || {}
    }
  } catch (e) {
    console.error('加载统计指标卡失败:', e)
  }
}

// 加载采购状态分布
const loadStatusDist = async () => {
  try {
    const res = await request.post('/api/lc/data-service/api_chart_cgd_status_dist', chartParams.value, { headers: { repeatSubmit: false } })
    if (res.code === 200) {
      chartData.value.status_dist = Array.isArray(res.data) ? res.data : (res.rows || [])
    }
  } catch (e) {
    console.error('加载状态分布失败:', e)
  }
}

// 加载部门金额排名
const loadDeptRank = async () => {
  try {
    const res = await request.post('/api/lc/data-service/api_chart_cgd_dept_amount_rank', chartParams.value, { headers: { repeatSubmit: false } })
    if (res.code === 200) {
      chartData.value.dept_rank = Array.isArray(res.data) ? res.data : (res.rows || [])
    }
  } catch (e) {
    console.error('加载部门排名失败:', e)
  }
}

// 加载物品金额占比
const loadItemRatio = async () => {
  try {
    const res = await request.post('/api/lc/data-service/api_chart_cgd_item_amount_ratio', chartParams.value, { headers: { repeatSubmit: false } })
    if (res.code === 200) {
      chartData.value.item_ratio = Array.isArray(res.data) ? res.data : (res.rows || [])
    }
  } catch (e) {
    console.error('加载物品占比失败:', e)
  }
}

// 加载月度趋势
const loadMonthlyTrend = async () => {
  try {
    const res = await request.post('/api/lc/data-service/api_chart_cgd_monthly_trend', chartParams.value, { headers: { repeatSubmit: false } })
    if (res.code === 200) {
      chartData.value.monthly_trend = Array.isArray(res.data) ? res.data : (res.rows || [])
    }
  } catch (e) {
    console.error('加载月度趋势失败:', e)
  }
}

// 刷新所有图表与统计
const refreshAllCharts = () => {
  loadStatsSummary()
  loadStatusDist()
  loadDeptRank()
  loadItemRatio()
  loadMonthlyTrend()
}

// 监听联动参数变化
watch(chartParams, () => {
  refreshAllCharts()
}, { deep: true })

// 初始化加载
onMounted(() => {
  nextTick(() => {
    refreshAllCharts()
  })
})
/* __LC_CUSTOM_END__ */
</script>

<style scoped>
.purchase-order-detail {
  padding: 20px;
  background: #fff;
  border-radius: 4px;
}

.detail-tabs {
  margin-bottom: 20px;
}

.tab-content {
  padding: 16px 0;
}

.tab-actions {
  margin-top: 16px;
  display: flex;
  gap: 12px;
}

.footer-actions {
  display: flex;
  justify-content: center;
  gap: 12px;
  padding: 20px 0;
  border-top: 1px solid #ebeef5;
  margin-top: 20px;
}
</style>

<style scoped>
.iframe-container {
  max-height: 70vh;
  overflow-y: auto;
}
</style>