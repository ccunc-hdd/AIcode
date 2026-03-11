<template>
  <div class="dashboard-container">
    <!-- Hero Section -->
    <div class="hero-section">
      <div class="hero-content">
        <h1 class="welcome-text">欢迎使用{{ systemName }}，{{ userStore.nickName }}</h1>
        <p class="hero-subtitle">让管理更简单，让工作更高效</p>
        <div class="hero-stats">
          <div class="stat-pill">
            <span class="label">当前版本</span>
            <span class="value">{{ version }}</span>
          </div>
          <div class="stat-pill">
            <span class="label">系统运行正常</span>
            <span class="status-dot"></span>
          </div>
        </div>
      </div>
      <div class="hero-visual">
        <div class="abstract-shape shape-1"></div>
        <div class="abstract-shape shape-2"></div>
      </div>
    </div>

    <!-- Stats Grid -->
    <el-row :gutter="24" class="stats-grid">
      <el-col :xs="24" :sm="12" :lg="6" v-for="item in stats" :key="item.title">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-icon-wrapper" :style="{ background: item.color + '15', color: item.color }">
            <svg-icon :icon-class="item.icon" />
          </div>
          <div class="stat-info">
            <div class="stat-title">{{ item.title }}</div>
            <div class="stat-value">{{ item.value }}</div>
            <div class="stat-trend" :class="item.up ? 'up' : 'down'">
              <svg-icon :icon-class="item.up ? 'guide' : 'exit'" class="trend-icon" />
              <span>{{ item.trend }}% 环比上月</span>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- Main Content Area -->
    <el-row :gutter="24">
      <!-- Performance Overview Chart -->
      <el-col :span="16" :xs="24">
        <el-card shadow="hover" class="chart-card">
          <template #header>
            <div class="card-header">
              <span class="title">系统性能概览</span>
              <el-radio-group v-model="timeRange" size="small">
                <el-radio-button label="7d">近7天</el-radio-button>
                <el-radio-button label="30d">近30天</el-radio-button>
              </el-radio-group>
            </div>
          </template>
          <div class="chart-placeholder">
            <div class="skeleton-chart">
              <div v-for="i in 12" :key="i" class="bar" :style="{ height: 30 + Math.random() * 60 + '%' }"></div>
            </div>
            <p>图表组件加载中...</p>
          </div>
        </el-card>
      </el-col>

      <!-- Recent Activities -->
      <el-col :span="8" :xs="24">
        <el-card shadow="hover" class="activity-card">
          <template #header>
            <div class="card-header">
              <span class="title">最近动态</span>
              <el-button type="text">查看全部</el-button>
            </div>
          </template>
          <el-timeline>
            <el-timeline-item v-for="(activity, index) in activities" :key="index" :icon="activity.icon"
              :type="activity.type" :color="activity.color" :timestamp="activity.timestamp">
              <div class="activity-content">
                <span class="user">{{ activity.user }}</span> {{ activity.action }}
                <p class="detail">{{ activity.detail }}</p>
              </div>
            </el-timeline-item>
          </el-timeline>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import useUserStore from '@/store/modules/user'
import usePermissionStore from '@/store/modules/permission'
import { getConfigKey } from "@/api/system/config"

const userStore = useUserStore()
const permissionStore = usePermissionStore()
const router = useRouter()
const version = ref('3.9.1')
const timeRange = ref('7d')
const systemName = ref(import.meta.env.VITE_APP_TITLE)

onMounted(() => {
  // 根据当前存储的端类型生成路由，不再硬编码 'admin'
  permissionStore.generateRoutes(permissionStore.terminalType)
  getSystemName()
})

function getSystemName() {
  getConfigKey("sys.index.title").then(res => {
    if (res.msg) {
      systemName.value = res.msg
    }
  })
}

const stats = [
  { title: '总用户数', value: '12,450', trend: '12', up: true, icon: 'user', color: '#3B82F6' },
  { title: '今日访问', value: '1,284', trend: '8', up: true, icon: 'peoples', color: '#10B981' },
  { title: '待办任务', value: '18', trend: '5', up: false, icon: 'message', color: '#F59E0B' },
  { title: '系统警告', value: '2', trend: '0', up: true, icon: 'bug', color: '#EF4444' }
]

const activities = [
  { user: 'Admin', action: '更新了系统配置', detail: '修改了全局接口超时时间', timestamp: '10分钟前', icon: 'edit', type: 'primary' },
  { user: '张三', action: '新增了用户角色', detail: '为财务部门分配了导出权限', timestamp: '1小时前', icon: 'plus', color: '#10B981' },
  { user: '系统', action: '完成数据库备份', detail: '全量备份已保存至 S3', timestamp: '3小时前', icon: 'check', color: '#3B82F6' },
  { user: '李四', action: '登录了系统', detail: '登录 IP: 192.168.1.102', timestamp: '5小时前', icon: 'user', type: 'info' }
]

function goTarget(url) {
  window.open(url, '__blank')
}
</script>

<style lang="scss" scoped>
.dashboard-container {
  padding: 24px;
  background-color: #F8FAFC;
  min-height: calc(100vh - 84px);
}

// Hero Section
.hero-section {
  background: linear-gradient(135deg, #2563EB 0%, #60A5FA 100%);
  border-radius: 16px;
  padding: 40px;
  margin-bottom: 32px;
  position: relative;
  overflow: hidden;
  color: white;
  display: flex;
  justify-content: space-between;
  align-items: center;
  box-shadow: 0 10px 25px rgba(37, 99, 235, 0.2);

  .hero-content {
    position: relative;
    z-index: 2;

    .welcome-text {
      font-size: 32px;
      font-weight: 700;
      margin: 0 0 12px 0;
    }

    .hero-subtitle {
      font-size: 18px;
      opacity: 0.9;
      margin: 0 0 24px 0;
    }

    .hero-stats {
      display: flex;
      gap: 16px;

      .stat-pill {
        background: rgba(255, 255, 255, 0.15);
        backdrop-filter: blur(8px);
        padding: 8px 16px;
        border-radius: 20px;
        display: flex;
        align-items: center;
        gap: 8px;
        font-size: 14px;
        border: 1px solid rgba(255, 255, 255, 0.1);

        .status-dot {
          width: 8px;
          height: 8px;
          background: #4ADE80;
          border-radius: 50%;
          box-shadow: 0 0 8px #4ADE80;
        }

        .value {
          font-weight: 600;
        }
      }
    }
  }

  .hero-visual {
    position: absolute;
    right: 0;
    top: 0;
    bottom: 0;
    width: 40%;
    z-index: 1;

    .abstract-shape {
      position: absolute;
      border-radius: 50%;
      background: white;
      opacity: 0.1;
    }

    .shape-1 {
      width: 300px;
      height: 300px;
      right: -100px;
      top: -100px;
    }

    .shape-2 {
      width: 150px;
      height: 150px;
      right: 150px;
      bottom: -50px;
    }
  }
}

// Stats Cards
.stats-grid {
  margin-bottom: 24px;

  .stat-card {
    border-radius: 12px;
    border: none;
    transition: transform 0.3s;

    ::v-deep .el-card__body {
      display: flex;
      align-items: center;
      padding: 24px;
    }

    &:hover {
      transform: translateY(-5px);
    }

    .stat-icon-wrapper {
      width: 56px;
      height: 56px;
      border-radius: 12px;
      display: flex;
      align-items: center;
      justify-content: center;
      margin-right: 20px;

      .svg-icon {
        font-size: 24px;
      }
    }

    .stat-info {
      .stat-title {
        font-size: 14px;
        color: #64748B;
        margin-bottom: 4px;
      }

      .stat-value {
        font-size: 24px;
        font-weight: 700;
        color: #1E293B;
        margin-bottom: 4px;
      }

      .stat-trend {
        font-size: 12px;
        display: flex;
        align-items: center;
        gap: 4px;

        &.up {
          color: #10B981;
        }

        &.down {
          color: #EF4444;
        }

        .trend-icon {
          font-size: 12px;
        }
      }
    }
  }
}

// Section Cards
.chart-card,
.activity-card {
  border-radius: 12px;
  border: none;
  margin-bottom: 24px;

  .card-header {
    display: flex;
    justify-content: space-between;
    align-items: center;

    .title {
      font-size: 16px;
      font-weight: 600;
      color: #1E293B;
    }
  }
}

.chart-placeholder {
  height: 300px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  color: #94A3B8;

  .skeleton-chart {
    display: flex;
    align-items: flex-end;
    gap: 12px;
    height: 100px;
    margin-bottom: 20px;

    .bar {
      width: 20px;
      background: #E2E8F0;
      border-radius: 4px;
    }
  }
}

.activity-content {
  .user {
    font-weight: 600;
    color: #334155;
  }

  .detail {
    margin: 4px 0 0 0;
    font-size: 13px;
    color: #64748B;
  }
}
</style>
