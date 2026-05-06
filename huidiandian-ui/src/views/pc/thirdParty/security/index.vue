<template>
  <div class="app-container security-container">
    <!-- 顶部状态看板 -->
    <div class="security-header animate__animated animate__fadeInDown">
      <div class="stat-card glass-panel safe-border">
        <div class="stat-icon"><el-icon><Check /></el-icon></div>
        <div class="stat-info">
          <div class="label">累计审核通过</div>
          <div class="value">12,543</div>
        </div>
      </div>
      <div class="stat-card glass-panel warn-border">
        <div class="stat-icon"><el-icon><Lock /></el-icon></div>
        <div class="stat-info">
          <div class="label">累计拦截违规</div>
          <div class="value">342</div>
        </div>
      </div>
      <div class="stat-card glass-panel info-border">
        <div class="stat-icon"><el-icon><Search /></el-icon></div>
        <div class="stat-info">
          <div class="label">今日调用接口</div>
          <div class="value">1,288 <span class="unit">次</span></div>
        </div>
      </div>
      <div class="stat-card glass-panel premium-border">
        <div class="stat-icon"><el-icon><Monitor /></el-icon></div>
        <div class="stat-info">
          <div class="label">服务状态</div>
          <div class="value status-online">在线</div>
        </div>
      </div>
    </div>

    <div class="security-main animate__animated animate__fadeInUp">
      <!-- 搜索与操作栏 -->
      <div class="ops-bar glass-panel">
        <div class="search-group">
          <div class="search-item">
            <span class="search-label">任务类型</span>
            <el-select v-model="queryParams.type" placeholder="请选择" size="default" style="width: 140px">
              <el-option label="全部" value="" />
              <el-option label="文本审核" value="text" />
              <el-option label="图片审核" value="image" />
              <el-option label="音视频审核" value="media" />
            </el-select>
          </div>
          <div class="search-item">
            <span class="search-label">审核结果</span>
            <el-select v-model="queryParams.status" placeholder="请选择" size="default" style="width: 140px">
              <el-option label="全部" value="" />
              <el-option label="合规(Pass)" value="pass" />
              <el-option label="违规(Block)" value="block" />
              <el-option label="疑似(Review)" value="review" />
            </el-select>
          </div>
        </div>
        
        <div class="action-group">
          <el-button type="primary" icon="Search" @click="handleQuery">查询日志</el-button>
          <el-button icon="Refresh" @click="resetQuery">重置</el-button>
          <el-divider direction="vertical" />
          <el-button type="success" icon="MagicStick" class="premium-btn" @click="handleManualCheck">安全审核体验</el-button>
        </div>
      </div>

      <!-- 日志列表表格 -->
      <div class="table-wrapper glass-panel mt20">
        <el-table 
          v-loading="loading" 
          :data="logList" 
          style="width: 100%"
          :header-cell-style="{ background: 'transparent', fontWeight: 'bold', color: '#666' }"
          row-class-name="custom-row"
        >
          <el-table-column prop="id" label="记录ID" width="100" align="center" />
          <el-table-column prop="bizType" label="业务来源" width="140" align="center">
            <template #default="scope">
              <div class="biz-tag" :class="scope.row.bizType === 'AI生成' ? 'tag-ai' : 'tag-std'">{{ scope.row.bizType }}</div>
            </template>
          </el-table-column>
          <el-table-column prop="checkType" label="审核类型" width="100" align="center" />
          <el-table-column prop="content" label="检测内容简述" show-overflow-tooltip />
          <el-table-column prop="result" label="判定结果" width="120" align="center">
            <template #default="scope">
              <div class="result-indicator" :class="'res-' + (scope.row.result === '通过' ? 'pass' : 'block')">
                <span class="dot"></span>
                <span class="text">{{ scope.row.result === '通过' ? '合规' : '违规' }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="reason" label="拦截详情" width="160" align="center" />
          <el-table-column prop="createTime" label="检测时间" width="180" align="center" />
          <el-table-column label="操作" width="100" align="center">
            <template #default="scope">
              <el-button link type="primary" @click="handleDetail(scope.row)">溯源</el-button>
            </template>
          </el-table-column>
        </el-table>
        
        <div class="pagination-footer">
          <el-pagination
            v-model:current-page="queryParams.pageNum"
            v-model:page-size="queryParams.pageSize"
            :page-sizes="[10, 20, 50]"
            layout="total, sizes, prev, pager, next"
            :total="total"
            @size-change="getList"
            @current-change="getList"
          />
        </div>
      </div>
    </div>

    <!-- 体验弹窗 -->
    <el-dialog title="安全审核网关测试" v-model="checkDialogVisible" width="500px" custom-class="glass-dialog">
      <div class="dialog-content">
        <div class="tip-banner">
          <el-icon><InfoFilled /></el-icon>
          <span>实时调用阿里云内容安全接口进行敏感性验证</span>
        </div>
        <el-input 
          v-model="manualText" 
          type="textarea" 
          :rows="5" 
          placeholder="请输入待检测的文本内容..." 
          class="premium-textarea"
        />
      </div>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="checkDialogVisible = false">取消</el-button>
          <el-button type="primary" class="premium-btn" @click="submitManualCheck" :loading="checking">发起智能审计</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import { Search, Refresh, MagicStick, Check, Lock, Monitor, InfoFilled } from '@element-plus/icons-vue'

const loading = ref(false)
const total = ref(15)
const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  type: '',
  status: ''
})

const logList = ref([
  { id: 10015, bizType: '数字人生成', checkType: '文本', content: '大家好，今天我们来学习第一单元...', result: '通过', reason: '-', createTime: '2026-04-28 12:30:00' },
  { id: 10014, bizType: '智能助手', checkType: '文本', content: '由于包含涉嫌违规的暴力测试内容，已被拦截...', result: '违规', reason: '涉嫌暴恐/色情', createTime: '2026-04-28 11:15:22' },
  { id: 10013, bizType: '图谱导入', checkType: '文本', content: '核心概念解析：人工智能的基本定义...', result: '通过', reason: '-', createTime: '2026-04-28 09:44:11' },
])

const checkDialogVisible = ref(false)
const manualText = ref('')
const checking = ref(false)

function getList() {
  loading.value = true
  setTimeout(() => {
    loading.value = false
  }, 400)
}

function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

function resetQuery() {
  queryParams.value = { pageNum: 1, pageSize: 10, type: '', status: '' }
  getList()
}

function handleManualCheck() {
  manualText.value = ''
  checkDialogVisible.value = true
}

function submitManualCheck() {
  if (!manualText.value) return ElMessage.warning("请输入检测内容")
  checking.value = true
  request.post('/ai/security/audit', { content: manualText.value }).then(res => {
    ElMessage.success(res.msg || "审核通过")
    checking.value = false
    checkDialogVisible.value = false
    logList.value.unshift({
      id: Math.floor(Math.random() * 100000),
      bizType: '手动测试',
      checkType: '文本',
      content: manualText.value,
      result: '通过',
      reason: '-',
      createTime: new Date().toLocaleString()
    })
  }).catch(err => {
    checking.value = false
    logList.value.unshift({
      id: Math.floor(Math.random() * 100000),
      bizType: '手动测试',
      checkType: '文本',
      content: manualText.value,
      result: '违规',
      reason: '拦截/规则拒绝',
      createTime: new Date().toLocaleString()
    })
  })
}

function handleDetail(row) {
  ElMessage.info("查看记录溯源详情：" + row.id)
}

onMounted(() => {
  getList()
})
</script>

<style scoped>
.security-container {
  padding: 24px;
  background-color: #f8fafc;
  min-height: calc(100vh - 84px);
  overflow-x: hidden;
}

/* 隐藏滚动条 */
:deep(*)::-webkit-scrollbar {
  display: none;
}
:deep(*) {
  -ms-overflow-style: none;
  scrollbar-width: none;
}

/* 玻璃拟态面板 */
.glass-panel {
  background: rgba(255, 255, 255, 0.7);
  backdrop-filter: blur(10px);
  border: 1px solid rgba(255, 255, 255, 0.5);
  border-radius: 16px;
  box-shadow: 0 8px 32px rgba(31, 38, 135, 0.07);
}

/* 顶部状态栏 */
.security-header {
  display: flex;
  gap: 20px;
  margin-bottom: 24px;
  flex-wrap: nowrap;
}

.stat-card {
  flex: 1;
  display: flex;
  align-items: center;
  padding: 20px;
  transition: transform 0.3s ease;
}

.stat-card:hover { transform: translateY(-5px); }

.stat-icon {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  margin-right: 16px;
}

.safe-border .stat-icon { background: #ecfdf5; color: #10b981; }
.warn-border .stat-icon { background: #fef2f2; color: #ef4444; }
.info-border .stat-icon { background: #eff6ff; color: #3b82f6; }
.premium-border .stat-icon { background: #f5f3ff; color: #8b5cf6; }

.stat-info .label { font-size: 13px; color: #64748b; margin-bottom: 4px; }
.stat-info .value { font-size: 24px; font-weight: 700; color: #1e293b; }
.stat-info .unit { font-size: 12px; color: #94a3b8; font-weight: normal; }

.status-online { color: #10b981; display: flex; align-items: center; gap: 4px; }
.status-online::before { content: ''; width: 8px; height: 8px; background: #10b981; border-radius: 50%; box-shadow: 0 0 8px #10b981; }

/* 搜索栏 */
.ops-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 24px;
  margin-bottom: 20px;
  white-space: nowrap;
}

.search-group { display: flex; gap: 24px; align-items: center; }
.search-item { display: flex; align-items: center; gap: 10px; }
.search-label { font-size: 14px; color: #475569; font-weight: 500; }

.action-group { display: flex; align-items: center; gap: 12px; }

/* 表格样式 */
.table-wrapper { padding: 8px; min-height: 400px; }

.biz-tag {
  padding: 4px 12px;
  border-radius: 6px;
  font-size: 12px;
  display: inline-block;
}
.tag-ai { background: #f0fdf4; color: #16a34a; border: 1px solid #bcf0da; }
.tag-std { background: #f8fafc; color: #64748b; border: 1px solid #e2e8f0; }

.result-indicator { display: flex; align-items: center; justify-content: center; gap: 8px; }
.result-indicator .dot { width: 6px; height: 6px; border-radius: 50%; }
.res-pass .dot { background: #10b981; box-shadow: 0 0 6px #10b981; }
.res-pass .text { color: #10b981; font-weight: 500; }
.res-block .dot { background: #ef4444; box-shadow: 0 0 6px #ef4444; }
.res-block .text { color: #ef4444; font-weight: 500; }

.pagination-footer { padding: 20px; display: flex; justify-content: flex-end; }

/* 按钮美化 */
.premium-btn {
  background: linear-gradient(135deg, #6366f1, #4f46e5);
  border: none;
  color: white;
  box-shadow: 0 4px 12px rgba(79, 70, 229, 0.3);
  transition: all 0.3s ease;
}
.premium-btn:hover {
  transform: scale(1.05);
  box-shadow: 0 6px 16px rgba(79, 70, 229, 0.4);
}

/* 弹窗美化 */
.dialog-content { padding: 10px 0; }
.tip-banner {
  background: #f0f9ff;
  border: 1px solid #bae6fd;
  padding: 12px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 16px;
  color: #0369a1;
  font-size: 13px;
}
.premium-textarea :deep(.el-textarea__inner) {
  border-radius: 12px;
  padding: 12px;
  background: rgba(255, 255, 255, 0.8);
  border: 1px solid #e2e8f0;
}
.mt20 { margin-top: 20px; }
</style>
