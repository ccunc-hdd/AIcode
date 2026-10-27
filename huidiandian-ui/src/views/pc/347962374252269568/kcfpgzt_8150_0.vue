<template>
  <!-- SEO -->
  <title>课程分配工作台 - 在线学习考试系统</title>
  <meta name="keywords" content="课程分配,批量分配,取消分配,工作台">
  <meta name="description" content="课程分配工作台提供课程资源批量分配给用户的功能，支持已分配、未分配、已取消分配状态筛选，实时统计分配数据。">

  <div class="course-assign-workbench">
    <!-- ==================== 顶部通栏 ==================== -->
    <!-- LC_DYNAMIC_START: stats_header -->
    <div class="header-bar" data-lc-type="metrics" data-lc-desc="顶部通栏统计">
      <div class="header-left">
        <div class="course-info">
          <span class="course-title">
            <el-link type="primary" @click="goCourseDetail">{{ courseInfo.title || '未加载' }}</el-link>
          </span>
          <span class="course-meta">
            <span>编号：{{ courseInfo.course_no || '-' }}</span>
            <span>分类：{{ courseInfo.category_idName || '-' }}</span>
            <span>学时：{{ courseInfo.duration || '-' }}</span>
          </span>
        </div>
      </div>
      <div class="header-right">
        <div class="stat-item">
          <span class="stat-label">已分配学员</span>
          <span class="stat-number assigned">{{ stats.assigned }}</span>
        </div>
        <div class="stat-item">
          <span class="stat-label">已取消分配学员</span>
          <span class="stat-number cancelled">{{ stats.cancelled }}</span>
        </div>
      </div>
    </div>
    <!-- LC_DYNAMIC_END -->

    <!-- ==================== 主体左右两栏 ==================== -->
    <div class="main-body">
      <!-- 左侧操作区 -->
      <!-- LC_DYNAMIC_START: left_panel -->
      <div class="left-panel" data-lc-type="form" data-lc-table="lc_kcfp" data-lc-desc="左侧操作区">
        <el-card shadow="hover" body-style="padding: 16px;">
          <div class="action-buttons">
            <el-button type="primary" :disabled="!canAssign" @click="handleBatchAssign">加入分配</el-button>
            <el-button type="warning" :disabled="!canCancel" @click="handleBatchCancel">取消分配</el-button>
          </div>
          <div class="status-tabs">
            <div
              v-for="tab in statusTabs"
              :key="tab.value"
              class="status-tab"
              :class="{ active: activeStatus === tab.value }"
              @click="selectStatus(tab.value)"
            >
              {{ tab.label }} <span class="badge">{{ tab.count }}</span>
            </div>
          </div>
        </el-card>
      </div>
      <!-- LC_DYNAMIC_END -->

      <!-- 右侧用户列表 -->
      <!-- LC_DYNAMIC_START: table_lc_user -->
      <div class="right-panel" data-lc-type="table" data-lc-table="sys_user" data-lc-desc="用户列表">
        <!-- 查询区 -->
        <!-- LC_DYNAMIC_START: query_user -->
        <div class="query-bar" data-lc-type="query" data-lc-desc="用户查询区">
          <el-form :inline="true" :model="queryParams" size="default" class="query-form">
            <el-form-item prop="nick_name">
              <el-input v-model="queryParams.nick_name" placeholder="请输入用户姓名" clearable />
            </el-form-item>
            <el-form-item prop="user_name">
              <el-input v-model="queryParams.user_name" placeholder="请输入用户名" clearable />
            </el-form-item>
            <el-form-item prop="phonenumber">
              <el-input v-model="queryParams.phonenumber" placeholder="请输入联系电话" clearable />
            </el-form-item>
            <el-form-item prop="dept_id">
              <el-select v-model="queryParams.dept_id" placeholder="请选择部门名称" clearable filterable>
                <el-option
                  v-for="dept in deptOptions"
                  :key="dept.id"
                  :label="dept.dept_name"
                  :value="dept.id"
                />
              </el-select>
            </el-form-item>
            <el-form-item prop="fpStatus">
              <el-select v-model="queryParams.fpStatus" placeholder="请选择分配状态" clearable>
                <el-option label="全部" value="" />
                <el-option label="已分配" value="已分配" />
                <el-option label="未分配" value="未分配" />
                <el-option label="已取消分配" value="已取消分配" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="handleQuery">查询</el-button>
              <el-button @click="resetQuery">重置</el-button>
            </el-form-item>
          </el-form>
        </div>
        <!-- LC_DYNAMIC_END -->

        <!-- 表格 -->
        <!-- LC_DYNAMIC_START: table_user_list -->
        <div class="table-wrapper" data-lc-type="table" data-lc-table="sys_user" data-lc-desc="用户列表表格">
          <el-table
            ref="tableRef"
            v-loading="loading"
            :data="tableData"
            border
            style="width: 100%"
            @selection-change="handleSelectionChange"
            max-height="calc(100vh - 340px)"
          >
            <el-table-column type="selection" width="50" align="center" />
            <el-table-column label="用户姓名" min-width="100" align="center">
              <template #default="{ row }">
                <el-link type="primary" @click="goUserDetail(row.id)">{{ row.nick_name }}</el-link>
              </template>
            </el-table-column>
            <el-table-column prop="user_name" label="用户名" min-width="100" align="center" />
            <el-table-column prop="phonenumber" label="联系电话" min-width="120" align="center" />
            <el-table-column prop="dept_name" label="所属部门" min-width="120" align="center" />
            <el-table-column label="分配状态" min-width="120" align="center">
              <template #default="{ row }">
                <el-tag :type="getStatusTagType(row.assign_status)" size="small">
                  {{ row.assign_status || '未分配' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" min-width="140" align="center" fixed="right">
              <template #default="{ row }">
                <el-link
                  v-if="row.assign_status !== '已分配'"
                  type="primary"
                  @click="handleSingleAssign(row)"
                >
                  加入分配
                </el-link>
                <el-link
                  v-else
                  type="warning"
                  @click="handleSingleCancel(row)"
                >
                  取消分配
                </el-link>
              </template>
            </el-table-column>
          </el-table>
          <div class="pagination-container">
            <el-pagination
              :total="total"
              v-model:current-page="queryParams.pageNum"
              v-model:page-size="queryParams.pageSize"
              :page-sizes="[10, 20, 50, 100]"
              layout="total, sizes, prev, pager, next, jumper"
              @size-change="handleSizeChange"
              @current-change="getList"
            />
          </div>
        </div>
        <!-- LC_DYNAMIC_END -->
      </div>
      <!-- LC_DYNAMIC_END -->
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import request from '@/utils/request';

// ============================================================
// 路由与参数
// ============================================================
const route = useRoute();
const router = useRouter();
const courseId = ref(route.query.courseId || route.query.id || '');

// ============================================================
// 当前登录用户（用于记录分配操作人）
// ============================================================
const currentUser = reactive({ userId: '', deptId: '', unitId: '' });

// ============================================================
// 响应式数据
// ============================================================
const courseInfo = reactive({
  id: '',
  title: '',
  course_no: '',
  category_id: '',
  category_idName: '',
  duration: '',
  teacher: '',
  principal: '',
});

const stats = reactive({ assigned: 0, cancelled: 0, unassigned: 0 });

const deptOptions = ref([]);

const loading = ref(false);
const tableRef = ref(null);
const selectedRows = ref([]);
const tableData = ref([]);
const total = ref(0);

const queryParams = reactive({
  nick_name: '',
  user_name: '',
  phonenumber: '',
  dept_id: undefined,
  fpStatus: '',
  pageNum: 1,
  pageSize: 10,
});

const activeStatus = ref('未分配');
const statusTabs = ref([
  { label: '已分配', value: '已分配', count: 0 },
  { label: '未分配', value: '未分配', count: 0 },
  { label: '已取消分配', value: '已取消分配', count: 0 },
]);

// ============================================================
// 计算属性 - 按钮状态
// ============================================================
const canAssign = computed(() => {
  if (!selectedRows.value.length) return false;
  return selectedRows.value.some(row => row.assign_status !== '已分配');
});

const canCancel = computed(() => {
  if (!selectedRows.value.length) return false;
  return selectedRows.value.some(row => row.assign_status === '已分配');
});

// ============================================================
// 辅助方法
// ============================================================
const getStatusTagType = (status) => {
  if (status === '已分配') return 'success';
  if (status === '未分配') return 'info';
  if (status === '已取消分配') return 'warning';
  return 'info';
};

// 从数据服务返回值中取单行（兼容数组 / {rows} 两种结构）
const pickRow = (data) => {
  if (!data) return null;
  if (Array.isArray(data)) return data[0] || null;
  if (Array.isArray(data.rows)) return data.rows[0] || null;
  return data;
};

// ============================================================
// 数据服务调用
// ============================================================
// 课程信息
const loadCourseInfo = async () => {
  if (!courseId.value) return;
  const res = await request({
    url: '/api/lc/data-service/kcfpgzt_course_info',
    method: 'post',
    data: { courseId: courseId.value },
  });
  if (res.code === 200) {
    const row = pickRow(res.data);
    if (row) Object.assign(courseInfo, row);
  }
};

// 分配统计（含左侧标签计数）
const loadStats = async () => {
  if (!courseId.value) return;
  const res = await request({
    url: '/api/lc/data-service/kcfpgzt_stats',
    method: 'post',
    data: { courseId: courseId.value },
  });
  if (res.code === 200) {
    const row = pickRow(res.data);
    if (row) {
      stats.assigned = Number(row.assigned) || 0;
      stats.cancelled = Number(row.cancelled) || 0;
      stats.unassigned = Number(row.unassigned) || 0;
      statusTabs.value[0].count = stats.assigned;
      statusTabs.value[1].count = stats.unassigned;
      statusTabs.value[2].count = stats.cancelled;
    }
  }
};

// 部门下拉
const loadDeptOptions = async () => {
  const res = await request({
    url: '/api/lc/data-service/kcfpgzt_dept_options',
    method: 'post',
    data: {},
  });
  if (res.code === 200) {
    deptOptions.value = Array.isArray(res.data) ? res.data : (res.data?.rows || []);
  }
};

// 用户列表（分页 + 过滤）
const getList = async () => {
  loading.value = true;
  try {
    const res = await request({
      url: '/api/lc/data-service/kcfpgzt_user_list',
      method: 'post',
      data: {
        courseId: courseId.value,
        nick_name: queryParams.nick_name,
        user_name: queryParams.user_name,
        phonenumber: queryParams.phonenumber,
        dept_id: queryParams.dept_id,
        fpStatus: queryParams.fpStatus,
        page: queryParams.pageNum,
        perPage: queryParams.pageSize,
      },
    });
    if (res.code === 200 && res.data) {
      tableData.value = res.data.rows || [];
      total.value = Number(res.data.total) || 0;
    } else {
      tableData.value = [];
      total.value = 0;
    }
  } finally {
    loading.value = false;
  }
};

// 获取当前登录用户
const loadCurrentUser = async () => {
  try {
    const res = await request({ url: '/getInfo', method: 'get' });
    if (res && res.code === 200 && res.user) {
      const u = res.user;
      currentUser.userId = u.userId || u.user_id || '';
      currentUser.deptId = u.deptId || u.dept_id || '';
      currentUser.unitId = u.unitId || u.unit_id || '';
    }
  } catch (e) {
    // 获取当前用户失败不阻断页面主流程
  }
};

// ============================================================
// 查询 / 重置
// ============================================================
const handleQuery = () => {
  queryParams.pageNum = 1;
  getList();
};

const resetQuery = () => {
  queryParams.nick_name = '';
  queryParams.user_name = '';
  queryParams.phonenumber = '';
  queryParams.dept_id = undefined;
  queryParams.fpStatus = '';
  queryParams.pageNum = 1;
  getList();
};

const handleSizeChange = () => {
  queryParams.pageNum = 1;
  getList();
};

// ============================================================
// 左侧状态筛选
// ============================================================
const selectStatus = (status) => {
  activeStatus.value = status;
  queryParams.fpStatus = status;
  queryParams.pageNum = 1;
  getList();
};

// ============================================================
// 表格选中
// ============================================================
const handleSelectionChange = (selection) => {
  selectedRows.value = selection;
};

// ============================================================
// 分配 / 取消分配 核心操作
// ============================================================
// 批量加入分配
const handleBatchAssign = async () => {
  if (!canAssign.value) {
    ElMessage.warning('请勾选未分配或已取消分配的用户');
    return;
  }
  await ElMessageBox.confirm('确认将选中用户加入分配？', '提示', { type: 'info' });
  const toAssign = selectedRows.value.filter(row => row.assign_status !== '已分配');
  const ids = toAssign.map(row => row.id).join(',');
  const res = await request({
    url: '/api/lc/data-service/kcfpgzt_assign',
    method: 'post',
    data: {
      courseId: courseId.value,
      userIds: ids,
      creatorId: currentUser.userId,
      creatorDeptId: currentUser.deptId,
      creatorUnitId: currentUser.unitId,
    },
  });
  if (res.code === 200) {
    ElMessage.success(`成功分配 ${toAssign.length} 人`);
    tableRef.value && tableRef.value.clearSelection();
    await refreshAfterChange();
  } else {
    ElMessage.error(res.msg || '分配失败');
  }
};

// 批量取消分配
const handleBatchCancel = async () => {
  if (!canCancel.value) {
    ElMessage.warning('请勾选已分配的用户');
    return;
  }
  await ElMessageBox.confirm('确认将选中用户取消分配？', '提示', { type: 'info' });
  const toCancel = selectedRows.value.filter(row => row.assign_status === '已分配');
  const ids = toCancel.map(row => row.kcfp_id).filter(Boolean).join(',');
  if (!ids) {
    ElMessage.warning('未找到可取消的分配记录');
    return;
  }
  const res = await request({
    url: `/lowCode/data/lc_kcfp/${ids}`,
    method: 'delete',
  });
  if (res.code === 200) {
    ElMessage.success(`成功取消分配 ${toCancel.length} 人`);
    tableRef.value && tableRef.value.clearSelection();
    await refreshAfterChange();
  } else {
    ElMessage.error(res.msg || '取消分配失败');
  }
};

// 单条加入分配
const handleSingleAssign = async (row) => {
  if (row.assign_status === '已分配') return;
  await ElMessageBox.confirm(`确认将用户 ${row.nick_name} 加入分配？`, '提示', { type: 'info' });
  const res = await request({
    url: '/api/lc/data-service/kcfpgzt_assign',
    method: 'post',
    data: {
      courseId: courseId.value,
      userIds: String(row.id),
      creatorId: currentUser.userId,
      creatorDeptId: currentUser.deptId,
      creatorUnitId: currentUser.unitId,
    },
  });
  if (res.code === 200) {
    ElMessage.success('分配成功');
    await refreshAfterChange();
  } else {
    ElMessage.error(res.msg || '分配失败');
  }
};

// 单条取消分配
const handleSingleCancel = async (row) => {
  if (row.assign_status !== '已分配') return;
  if (!row.kcfp_id) {
    ElMessage.warning('未找到可取消的分配记录');
    return;
  }
  await ElMessageBox.confirm(`确认将用户 ${row.nick_name} 取消分配？`, '提示', { type: 'info' });
  const res = await request({
    url: `/lowCode/data/lc_kcfp/${row.kcfp_id}`,
    method: 'delete',
  });
  if (res.code === 200) {
    ElMessage.success('取消分配成功');
    await refreshAfterChange();
  } else {
    ElMessage.error(res.msg || '取消分配失败');
  }
};

// 操作后刷新统计 + 列表
const refreshAfterChange = async () => {
  await Promise.all([loadStats(), getList()]);
};

// ============================================================
// 跳转链接
// ============================================================
const goCourseDetail = () => {
  router.push(`/course/detail?id=${courseInfo.id}`);
};

const goUserDetail = (userId) => {
  router.push(`/user/detail?id=${userId}`);
};

// ============================================================
// 初始化加载
// ============================================================
onMounted(async () => {
  // 默认选中未分配页签
  queryParams.fpStatus = '未分配';
  await Promise.all([
    loadCourseInfo(),
    loadStats(),
    loadDeptOptions(),
    loadCurrentUser(),
    getList(),
  ]);
});
</script>

<style scoped lang="scss">
.course-assign-workbench {
  height: 100%;
  display: flex;
  flex-direction: column;
  background: #f5f7fa;
  padding: 12px;
  box-sizing: border-box;
  overflow: hidden;
}

/* 顶部通栏 */
.header-bar {
  flex-shrink: 0;
  height: 90px;
  background: linear-gradient(135deg, #ffffff 0%, #f0f4ff 100%);
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.06);
  padding: 0 24px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}
.header-left .course-info {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
}
.course-title .el-link {
  font-size: 20px;
  font-weight: 600;
  color: #303133;
}
.course-meta {
  font-size: 14px;
  color: #606266;
  display: flex;
  gap: 16px;
}
.course-meta span {
  background: #f0f2f5;
  padding: 2px 12px;
  border-radius: 12px;
}
.header-right {
  display: flex;
  gap: 32px;
}
.stat-item {
  display: flex;
  flex-direction: column;
  align-items: center;
}
.stat-label {
  font-size: 13px;
  color: #909399;
}
.stat-number {
  font-size: 28px;
  font-weight: 700;
  line-height: 1.4;
}
.stat-number.assigned { color: #67c23a; }
.stat-number.cancelled { color: #e6a23c; }

/* 主体 */
.main-body {
  flex: 1;
  display: flex;
  gap: 12px;
  min-height: 0;
}

/* 左侧面板 */
.left-panel {
  flex: 0 0 220px;
  display: flex;
  flex-direction: column;
}
.left-panel .el-card {
  height: 100%;
  border-radius: 8px;
}
.action-buttons {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-bottom: 20px;
}
.action-buttons .el-button {
  width: 100%;
}
.status-tabs {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.status-tab {
  padding: 10px 14px;
  border-radius: 6px;
  background: #f5f7fa;
  cursor: pointer;
  font-size: 14px;
  color: #606266;
  transition: all 0.2s;
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.status-tab:hover {
  background: #e8ecf1;
}
.status-tab.active {
  background: #409eff;
  color: #fff;
}
.status-tab .badge {
  background: rgba(0,0,0,0.1);
  padding: 0 8px;
  border-radius: 10px;
  font-size: 12px;
}
.status-tab.active .badge {
  background: rgba(255,255,255,0.25);
}

/* 右侧面板 */
.right-panel {
  flex: 1;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.06);
  padding: 16px;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.query-bar {
  flex-shrink: 0;
  margin-bottom: 12px;
}
.query-form {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px 0;
}
.query-form .el-form-item {
  margin-bottom: 0;
  margin-right: 10px;
}
.query-form .el-form-item--default {
  margin-bottom: 0;
}

.table-wrapper {
  flex: 1;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}
.table-wrapper .el-table {
  flex: 1;
}
.pagination-container {
  padding: 12px 0 0;
}
</style>
