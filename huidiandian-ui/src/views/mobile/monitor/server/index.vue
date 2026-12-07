<template>
  <div class="server-page">
    <mobile-page-header title="服务监控">
      <template #right>
        <span class="header-action" @click="getList()">
          <van-icon name="replay" size="18" />
        </span>
      </template>
    </mobile-page-header>

    <div class="page-body">
      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="server-content">
          <van-loading v-if="loading" class="page-loading" size="20px">加载中...</van-loading>
          <van-empty v-else-if="!hasData" description="暂无服务监控数据" />

          <template v-else>
            <!-- CPU -->
            <section v-if="server.cpu" class="info-card">
              <div class="card-title">
                <van-icon name="desktop-o" class="card-icon" />
                <span>CPU</span>
              </div>
              <div class="metric-grid">
                <div class="metric-item">
                  <div class="metric-label">核心数</div>
                  <div class="metric-value">{{ server.cpu.cpuNum }}</div>
                </div>
                <div class="metric-item">
                  <div class="metric-label">用户使用率</div>
                  <div class="metric-value">{{ server.cpu.used }}%</div>
                </div>
                <div class="metric-item">
                  <div class="metric-label">系统使用率</div>
                  <div class="metric-value">{{ server.cpu.sys }}%</div>
                </div>
                <div class="metric-item">
                  <div class="metric-label">当前空闲率</div>
                  <div class="metric-value">{{ server.cpu.free }}%</div>
                </div>
              </div>
            </section>

            <!-- 内存 -->
            <section v-if="server.mem || server.jvm" class="info-card">
              <div class="card-title">
                <van-icon name="cluster-o" class="card-icon" />
                <span>内存</span>
              </div>
              <div class="mem-table">
                <div class="mem-row mem-head">
                  <span class="mem-label">属性</span>
                  <span class="mem-col">内存</span>
                  <span class="mem-col">JVM</span>
                </div>
                <div class="mem-row">
                  <span class="mem-label">总内存</span>
                  <span v-if="server.mem" class="mem-col">{{ server.mem.total }}G</span>
                  <span v-if="server.jvm" class="mem-col">{{ server.jvm.total }}M</span>
                </div>
                <div class="mem-row">
                  <span class="mem-label">已用内存</span>
                  <span v-if="server.mem" class="mem-col">{{ server.mem.used }}G</span>
                  <span v-if="server.jvm" class="mem-col">{{ server.jvm.used }}M</span>
                </div>
                <div class="mem-row">
                  <span class="mem-label">剩余内存</span>
                  <span v-if="server.mem" class="mem-col">{{ server.mem.free }}G</span>
                  <span v-if="server.jvm" class="mem-col">{{ server.jvm.free }}M</span>
                </div>
                <div class="mem-row">
                  <span class="mem-label">使用率</span>
                  <span v-if="server.mem" class="mem-col" :class="{ 'text-danger': server.mem.usage > 80 }">{{
                    server.mem.usage }}%</span>
                  <span v-if="server.jvm" class="mem-col" :class="{ 'text-danger': server.jvm.usage > 80 }">{{
                    server.jvm.usage }}%</span>
                </div>
              </div>
            </section>

            <!-- 服务器信息 -->
            <section v-if="server.sys" class="info-card">
              <div class="card-title">
                <van-icon name="info-o" class="card-icon" />
                <span>服务器信息</span>
              </div>
              <div class="metric-grid">
                <div class="metric-item">
                  <div class="metric-label">服务器名称</div>
                  <div class="metric-value small">{{ server.sys.computerName }}</div>
                </div>
                <div class="metric-item">
                  <div class="metric-label">操作系统</div>
                  <div class="metric-value small">{{ server.sys.osName }}</div>
                </div>
                <div class="metric-item">
                  <div class="metric-label">服务器IP</div>
                  <div class="metric-value small">{{ server.sys.computerIp }}</div>
                </div>
                <div class="metric-item">
                  <div class="metric-label">系统架构</div>
                  <div class="metric-value small">{{ server.sys.osArch }}</div>
                </div>
              </div>
            </section>

            <!-- Java虚拟机信息 -->
            <section v-if="server.jvm" class="info-card">
              <div class="card-title">
                <van-icon name="setting-o" class="card-icon" />
                <span>Java虚拟机信息</span>
              </div>
              <div class="metric-grid">
                <div class="metric-item">
                  <div class="metric-label">Java名称</div>
                  <div class="metric-value small">{{ server.jvm.name }}</div>
                </div>
                <div class="metric-item">
                  <div class="metric-label">Java版本</div>
                  <div class="metric-value small">{{ server.jvm.version }}</div>
                </div>
                <div class="metric-item">
                  <div class="metric-label">启动时间</div>
                  <div class="metric-value small">{{ server.jvm.startTime }}</div>
                </div>
                <div class="metric-item">
                  <div class="metric-label">运行时长</div>
                  <div class="metric-value small">{{ server.jvm.runTime }}</div>
                </div>
              </div>

              <div v-if="server.jvm.home || server.jvm.inputArgs || sysUserDir" class="text-list">
                <div v-if="server.jvm.home" class="text-row" @click="openDetail('安装路径', server.jvm.home)">
                  <span class="text-label">安装路径</span>
                  <span class="text-value">{{ server.jvm.home }}</span>
                  <van-icon name="arrow" class="text-arrow" />
                </div>
                <div v-if="sysUserDir" class="text-row" @click="openDetail('项目路径', sysUserDir)">
                  <span class="text-label">项目路径</span>
                  <span class="text-value">{{ sysUserDir }}</span>
                  <van-icon name="arrow" class="text-arrow" />
                </div>
                <div v-if="server.jvm.inputArgs" class="text-row" @click="openDetail('运行参数', server.jvm.inputArgs)">
                  <span class="text-label">运行参数</span>
                  <span class="text-value">{{ server.jvm.inputArgs }}</span>
                  <van-icon name="arrow" class="text-arrow" />
                </div>
              </div>
            </section>

            <!-- 磁盘状态 -->
            <section v-if="server.sysFiles && server.sysFiles.length" class="info-card">
              <div class="card-title">
                <van-icon name="records-o" class="card-icon" />
                <span>磁盘状态</span>
              </div>
              <div class="disk-list">
                <div v-for="(sysFile, index) in server.sysFiles" :key="index" class="disk-card">
                  <div class="disk-head">
                    <span class="disk-name">{{ sysFile.dirName }}</span>
                    <span class="disk-usage" :class="{ 'text-danger': sysFile.usage > 80 }">已用百分比 {{ sysFile.usage }}%</span>
                  </div>
                  <div class="disk-grid">
                    <div class="disk-item">
                      <span class="disk-label">文件系统</span>
                      <span class="disk-value">{{ sysFile.sysTypeName }}</span>
                    </div>
                    <div class="disk-item">
                      <span class="disk-label">盘符类型</span>
                      <span class="disk-value">{{ sysFile.typeName }}</span>
                    </div>
                    <div class="disk-item">
                      <span class="disk-label">总大小</span>
                      <span class="disk-value">{{ sysFile.total }}</span>
                    </div>
                    <div class="disk-item">
                      <span class="disk-label">可用大小</span>
                      <span class="disk-value">{{ sysFile.free }}</span>
                    </div>
                    <div class="disk-item disk-item-full">
                      <span class="disk-label">已用大小</span>
                      <span class="disk-value">{{ sysFile.used }}</span>
                    </div>
                  </div>
                </div>
              </div>
            </section>

            <div class="page-foot" @click="getList()">刷新数据</div>
          </template>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 长文本详情 -->
    <van-popup v-model:show="detailVisible" position="bottom" round :style="popupStyle" @closed="onDetailClosed">
      <div class="detail-panel">
        <div class="panel-header" @touchstart.passive="onDragStart" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">{{ detailLabel }}</h3>
          <span class="panel-action" @click="detailVisible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="detail-body">
          <div class="detail-field">
            <div class="field-label">{{ detailLabel }}</div>
            <div class="field-value">{{ detailValue }}</div>
          </div>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="detailVisible = false">关 闭</van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup name="MobileServer">
import { ref, computed, onMounted } from 'vue'
import { showToast } from 'vant'
import { getServer } from '@/api/monitor/server'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const loading = ref(true)
const refreshing = ref(false)
const server = ref({})

const detailVisible = ref(false)
const detailLabel = ref('')
const detailValue = ref('')

/** 项目路径（来自服务器信息） */
const sysUserDir = computed(() => (server.value.sys && server.value.sys.userDir) || '')

/** 是否已取到监控数据 */
const hasData = computed(() => {
  const data = server.value
  return !!(data.cpu || data.mem || data.jvm || data.sys || (data.sysFiles && data.sysFiles.length))
})

/** 查询服务监控数据 */
function getList(quiet = false) {
  if (!quiet) {
    loading.value = true
  }
  getServer().then(response => {
    server.value = response.data || {}
    loading.value = false
    refreshing.value = false
  }).catch(() => {
    loading.value = false
    refreshing.value = false
    showToast('服务监控数据加载失败')
  })
}

function onRefresh() {
  refreshing.value = true
  getList(true)
}

/** 打开长文本详情 */
function openDetail(label, value) {
  detailLabel.value = label
  detailValue.value = value
  detailVisible.value = true
}

/** 弹层关闭后刷新背后数据 */
function onDetailClosed() {
  getList(true)
}

/** 手势下拉关闭：拖动距离记录 */
const dragOffset = ref(0)
let dragStartY = 0

const popupStyle = computed(() => {
  const style = { height: '60%' }
  if (dragOffset.value > 0) {
    style.transform = `translate3d(0, ${dragOffset.value}px, 0)`
    style.transition = 'none'
  }
  return style
})

function onDragStart(event) {
  dragStartY = event.touches[0].clientY
  dragOffset.value = 0
}

function onDragMove(event) {
  const delta = event.touches[0].clientY - dragStartY
  dragOffset.value = delta > 0 ? delta : 0
}

function onDragEnd() {
  const closedByDrag = dragOffset.value > 80
  dragOffset.value = 0
  if (closedByDrag) {
    detailVisible.value = false
  }
}

onMounted(() => {
  getList()
})
</script>

<style lang="scss" scoped>
.server-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: calc(90px + env(safe-area-inset-bottom));
}

.page-body {
  padding: 12px;
}

/* 头部刷新按钮需要 44px 触控区 */
:deep(.header-inner .header-right) {
  width: auto;
  min-width: 56px;
}

.header-action {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 44px;
  height: 44px;
  color: #fff;
}

.server-content {
  min-width: 0;

  .page-loading {
    display: flex;
    justify-content: center;
    padding: 40px 0;
  }
}

.info-card {
  min-width: 0;
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;
  margin-bottom: 10px;
}

.card-title {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 10px;
  font-size: 14px;
  font-weight: 700;
  color: #0F172A;

  .card-icon {
    color: #3B82F6;
    font-size: 16px;
  }
}

.metric-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.metric-item {
  min-width: 0;
  padding: 10px 12px;
  border-radius: 12px;
  background: #F8FAFC;

  .metric-label {
    font-size: 12px;
    color: #94A3B8;
  }

  .metric-value {
    margin-top: 4px;
    font-size: 15px;
    font-weight: 700;
    color: #0F172A;
    overflow-wrap: anywhere;

    &.small {
      font-size: 13px;
      font-weight: 600;
      color: #334155;
    }
  }
}

.mem-table {
  min-width: 0;
}

.mem-row {
  display: flex;
  align-items: center;
  min-width: 0;
  min-height: 40px;
  border-bottom: 1px solid #F1F5F9;
  font-size: 13px;

  &:last-child {
    border-bottom: none;
  }

  .mem-label {
    flex: 1 1 34%;
    min-width: 0;
    font-size: 12px;
    color: #94A3B8;
  }

  .mem-col {
    flex: 1 1 33%;
    min-width: 0;
    color: #0F172A;
    overflow-wrap: anywhere;

    &.text-danger {
      color: #EF4444;
      font-weight: 700;
    }
  }

  &.mem-head {
    min-height: 34px;

    .mem-label,
    .mem-col {
      font-size: 12px;
      color: #94A3B8;
    }
  }
}

.text-list {
  min-width: 0;
  margin-top: 4px;
}

.text-row {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
  min-height: 44px;
  padding: 6px 0;
  border-top: 1px solid #F1F5F9;

  .text-label {
    flex-shrink: 0;
    font-size: 12px;
    color: #94A3B8;
  }

  .text-value {
    display: -webkit-box;
    flex: 1;
    min-width: 0;
    overflow: hidden;
    font-size: 12px;
    line-height: 1.6;
    color: #334155;
    word-break: break-all;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 2;
  }

  .text-arrow {
    flex-shrink: 0;
    font-size: 14px;
    color: #CBD5E1;
  }
}

.disk-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-width: 0;
}

.disk-card {
  min-width: 0;
  padding: 12px;
  border-radius: 12px;
  background: #F8FAFC;
}

.disk-head {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;

  .disk-name {
    flex: 1;
    min-width: 0;
    overflow: hidden;
    font-size: 14px;
    font-weight: 700;
    color: #0F172A;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .disk-usage {
    flex-shrink: 0;
    font-size: 12px;
    font-weight: 600;
    color: #3B82F6;

    &.text-danger {
      color: #EF4444;
    }
  }
}

.disk-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
  margin-top: 10px;
}

.disk-item {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;

  .disk-label {
    font-size: 12px;
    color: #94A3B8;
  }

  .disk-value {
    font-size: 13px;
    color: #334155;
    overflow-wrap: anywhere;
  }

  &.disk-item-full {
    grid-column: 1 / -1;
  }
}

.page-foot {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 44px;
  margin-top: 4px;
  font-size: 13px;
  color: #3B82F6;
}

/* 弹层公共结构 */
.panel-header {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
  padding: 8px 16px;
  background: #fff;
  border-bottom: 1px solid #F1F5F9;

  .panel-title {
    flex: 1;
    min-width: 0;
    margin: 0;
    overflow: hidden;
    font-size: 16px;
    font-weight: 700;
    color: #0F172A;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .panel-action {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    flex-shrink: 0;
    width: 44px;
    height: 44px;
    color: #64748B;
  }
}

.panel-footer {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-shrink: 0;
  padding: 10px 16px calc(10px + env(safe-area-inset-bottom));
  background: #fff;
  border-top: 1px solid #F1F5F9;

  .footer-btn {
    flex: 1;
    min-width: 0;
    min-height: 44px;
    font-size: 15px;
  }
}

/* 详情弹层 */
.detail-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;

  .detail-body {
    flex: 1;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
    padding: 12px 16px;
  }

  .detail-field {
    min-width: 0;
    padding: 12px;
    border-radius: 12px;
    background: #F1F5F9;

    .field-label {
      font-size: 12px;
      color: #94A3B8;
    }

    .field-value {
      margin-top: 6px;
      font-size: 13px;
      line-height: 1.7;
      color: #334155;
      word-break: break-all;
    }
  }
}
</style>
