<template>
  <div class="allocation-workbench">
    <title>培训班分配工作台 - 在线学习考试系统</title>
    <meta name="keywords" content="培训班,分配,在线学习,考试系统">
    <meta name="description" content="培训班分配工作台，用于将培训班资源分配给学员用户，支持加入分配、取消分配、状态筛选与组合查询。">

    <div class="workbench-container">
      <!-- 顶部通栏区域 -->
      <div class="top-banner">
        <!-- LC_DYNAMIC_START: metrics_train_info -->
        <div class="train-info" data-lc-type="metrics" data-lc-desc="培训班信息统计">
          <div class="train-name">{{ trainInfo.title }}</div>
          <div class="train-stats">
            <span class="stat-item"><i class="fa fa-user-check"></i> 已分配：{{ allocatedCount }}</span>
            <span class="stat-item"><i class="fa fa-user-times"></i> 已取消：{{ cancelledCount }}</span>
          </div>
        </div>
        <!-- LC_DYNAMIC_END -->
      </div>

      <div class="main-body">
        <!-- 左侧操作功能区 -->
        <div class="left-panel">
          <div class="operation-cards">
            <div class="op-card" :class="{ active: activeStatus === 'allocated' }" @click="setStatus('allocated')">
              <i class="fa fa-user-check"></i>
              <span>已分配</span>
            </div>
            <div class="op-card" :class="{ active: activeStatus === 'unallocated' }" @click="setStatus('unallocated')">
              <i class="fa fa-user-slash"></i>
              <span>未分配</span>
            </div>
            <div class="op-card action-card" @click="handleJoin">
              <i class="fa fa-plus-circle"></i>
              <span>加入分配</span>
            </div>
            <div class="op-card action-card" @click="handleCancel">
              <i class="fa fa-minus-circle"></i>
              <span>取消分配</span>
            </div>
          </div>
        </div>

        <!-- 右侧分配数据区 -->
        <div class="right-panel">
          <!-- LC_DYNAMIC_START: query_allocation -->
          <div class="query-section" data-lc-type="query" data-lc-desc="培训班分配用户查询">
            <el-form :inline="true" :model="queryParams" class="query-form">
              <el-form-item>
                <el-input v-model="queryParams.nick_name" placeholder="请输入用户姓名" clearable />
              </el-form-item>
              <el-form-item>
                <el-input v-model="queryParams.user_name" placeholder="请输入用户名" clearable />
              </el-form-item>
              <el-form-item>
                <el-input v-model="queryParams.phonenumber" placeholder="请输入联系电话" clearable />
              </el-form-item>
              <el-form-item>
                <el-input v-model="queryParams.dept_name" placeholder="请输入部门名称" clearable />
              </el-form-item>
              <el-form-item>
                <el-input v-model="queryParams.role_name" placeholder="请输入角色名称" clearable />
              </el-form-item>
              <el-form-item>
                <el-select v-model="activeStatus" placeholder="请选择分配状态" class="status-select">
                  <el-option label="全部" value="all" />
                  <el-option label="已分配" value="allocated" />
                  <el-option label="未分配" value="unallocated" />
                  <el-option label="已取消分配" value="cancelled" />
                </el-select>
              </el-form-item>
              <el-form-item>
                <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
                <el-button icon="Refresh" @click="handleReset">重置</el-button>
              </el-form-item>
            </el-form>
          </div>
          <!-- LC_DYNAMIC_END -->

          <!-- LC_DYNAMIC_START: table_user_allocation -->
          <div class="table-section" data-lc-type="table" data-lc-table="sys_user" data-lc-desc="培训班分配用户列表">
            <el-table
              ref="userTableRef"
              :data="filteredUsers"
              :height="tableHeight"
              @selection-change="handleSelectionChange"
              border
              stripe
            >
              <el-table-column type="selection" width="55" align="center" />
              <el-table-column type="index" label="序号" width="60" align="center" />
              <el-table-column prop="nick_name" label="用户姓名" min-width="120">
                <template #default="scope">
                  <el-link type="primary" @click="goUserDetail(scope.row)">{{ scope.row.nick_name }}</el-link>
                </template>
              </el-table-column>
              <el-table-column prop="user_name" label="用户名" min-width="120" />
              <el-table-column prop="phonenumber" label="联系电话" min-width="120" />
              <el-table-column prop="dept_name" label="部门名称" min-width="120" />
              <el-table-column prop="role_name" label="角色名称" min-width="120" />
              <el-table-column label="分配状态" width="120" align="center">
                <template #default="scope">
                  <el-tag :type="getStatusTagType(scope.row.allocationStatus)" effect="light">
                    {{ scope.row.allocationStatus }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="120" align="center">
                <template #default="scope">
                  <el-button
                    v-if="scope.row.allocationStatus === '未分配' || scope.row.allocationStatus === '已取消分配'"
                    type="primary"
                    size="small"
                    @click="handleJoinSingle(scope.row)"
                  >加入分配</el-button>
                  <el-button
                    v-else-if="scope.row.allocationStatus === '已分配'"
                    type="danger"
                    size="small"
                    @click="handleCancelSingle(scope.row)"
                  >取消分配</el-button>
                </template>
              </el-table-column>
            </el-table>
          </div>
          <!-- LC_DYNAMIC_END -->
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Search, Refresh } from '@element-plus/icons-vue';

const route = useRoute();
const router = useRouter();

// 培训班ID，从路由参数获取，默认为1
const trainId = ref(route.query.trainId || 1);

// 培训班信息（模拟）
const trainInfo = ref({
  title: '2026年新员工入职培训班',
  pxb_max_students: 20,
});

// 用户列表 mock 数据
const allUsers = ref([
  { id: 1, nick_name: '张三', user_name: 'zhangsan', phonenumber: '13800138001', dept_id: 1, dept_name: '技术部', role_id: 1, role_name: '普通学员', allocationStatus: '未分配' },
  { id: 2, nick_name: '李四', user_name: 'lisi', phonenumber: '13800138002', dept_id: 2, dept_name: '市场部', role_id: 1, role_name: '普通学员', allocationStatus: '已分配' },
  { id: 3, nick_name: '王五', user_name: 'wangwu', phonenumber: '13800138003', dept_id: 1, dept_name: '技术部', role_id: 2, role_name: '管理员', allocationStatus: '已取消分配' },
  { id: 4, nick_name: '赵六', user_name: 'zhaoliu', phonenumber: '13800138004', dept_id: 3, dept_name: '人事部', role_id: 1, role_name: '普通学员', allocationStatus: '未分配' },
  { id: 5, nick_name: '钱七', user_name: 'qianqi', phonenumber: '13800138005', dept_id: 2, dept_name: '市场部', role_id: 2, role_name: '管理员', allocationStatus: '已分配' },
  { id: 6, nick_name: '孙八', user_name: 'sunba', phonenumber: '13800138006', dept_id: 4, dept_name: '财务部', role_id: 1, role_name: '普通学员', allocationStatus: '已取消分配' },
]);

// 当前激活的分配状态页签：all / allocated / unallocated / cancelled
const activeStatus = ref('unallocated');

// 查询参数（字段名全部来自白名单）
const queryParams = reactive({
  nick_name: '',
  user_name: '',
  phonenumber: '',
  dept_name: '',
  role_name: '',
});

// 多选选中行
const selectedRows = ref([]);

// 表格高度
const tableHeight = ref(500);

// 计算属性：当前筛选后的用户
const filteredUsers = computed(() => {
  return allUsers.value.filter(user => {
    const matchNick = !queryParams.nick_name || user.nick_name.includes(queryParams.nick_name);
    const matchUserName = !queryParams.user_name || user.user_name.includes(queryParams.user_name);
    const matchPhone = !queryParams.phonenumber || user.phonenumber.includes(queryParams.phonenumber);
    const matchDept = !queryParams.dept_name || user.dept_name.includes(queryParams.dept_name);
    const matchRole = !queryParams.role_name || user.role_name.includes(queryParams.role_name);

    let matchStatus = true;
    if (activeStatus.value === 'allocated') {
      matchStatus = user.allocationStatus === '已分配';
    } else if (activeStatus.value === 'unallocated') {
      matchStatus = user.allocationStatus === '未分配' || user.allocationStatus === '已取消分配';
    } else if (activeStatus.value === 'cancelled') {
      matchStatus = user.allocationStatus === '已取消分配';
    }

    return matchNick && matchUserName && matchPhone && matchDept && matchRole && matchStatus;
  });
});

// 统计已分配人数
const allocatedCount = computed(() => {
  return allUsers.value.filter(u => u.allocationStatus === '已分配').length;
});

// 统计已取消分配人数
const cancelledCount = computed(() => {
  return allUsers.value.filter(u => u.allocationStatus === '已取消分配').length;
});

// 表格选择变化
const handleSelectionChange = (selection) => {
  selectedRows.value = selection;
};

// 切换左侧状态页签
const setStatus = (status) => {
  activeStatus.value = status;
};

// 查询按钮
const handleQuery = () => {
  ElMessage.success('查询成功');
};

// 重置按钮
const handleReset = () => {
  queryParams.nick_name = '';
  queryParams.user_name = '';
  queryParams.phonenumber = '';
  queryParams.dept_name = '';
  queryParams.role_name = '';
  activeStatus.value = 'unallocated';
};

// 加入分配（批量）
const handleJoin = async () => {
  if (selectedRows.value.length === 0) {
    ElMessage.warning('请先勾选要加入分配的用户');
    return;
  }
  const validUsers = selectedRows.value.filter(u => u.allocationStatus === '未分配' || u.allocationStatus === '已取消分配');
  if (validUsers.length === 0) {
    ElMessage.warning('只能对未分配或已取消分配的用户执行加入操作');
    return;
  }
  const currentAllocated = allocatedCount.value;
  const maxStudents = trainInfo.value.pxb_max_students;
  if (currentAllocated + validUsers.length > maxStudents) {
    ElMessage.warning('当前批次人数已达上限，不可加入');
    return;
  }
  // 模拟异步操作
  await new Promise(resolve => setTimeout(resolve, 500));
  validUsers.forEach(user => {
    user.allocationStatus = '已分配';
  });
  selectedRows.value = [];
  ElMessage.success(`成功加入 ${validUsers.length} 名用户`);
  refreshData();
};

// 单个加入
const handleJoinSingle = async (row) => {
  selectedRows.value = [row];
  await handleJoin();
};

// 取消分配（批量）
const handleCancel = async () => {
  if (selectedRows.value.length === 0) {
    ElMessage.warning('请先勾选要取消分配的用户');
    return;
  }
  const validUsers = selectedRows.value.filter(u => u.allocationStatus === '已分配');
  if (validUsers.length === 0) {
    ElMessage.warning('只能对已分配的用户执行取消操作');
    return;
  }
  try {
    await ElMessageBox.confirm(`确认取消 ${validUsers.length} 名用户的分配吗？`, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    });
  } catch {
    return;
  }
  await new Promise(resolve => setTimeout(resolve, 500));
  validUsers.forEach(user => {
    user.allocationStatus = '已取消分配';
  });
  selectedRows.value = [];
  ElMessage.success(`成功取消 ${validUsers.length} 名用户分配`);
  refreshData();
};

// 单个取消
const handleCancelSingle = async (row) => {
  selectedRows.value = [row];
  await handleCancel();
};

// 跳转用户详情
const goUserDetail = (row) => {
  router.push({ path: '/system/user/profile', query: { id: row.id } });
};

// 刷新数据（此处使用 computed 自动更新，无需额外操作，但保留方法模拟接口刷新）
const refreshData = () => {
  // 模拟重新加载数据
  console.log('数据已刷新');
};

// 获取分配状态标签类型
const getStatusTagType = (status) => {
  switch (status) {
    case '已分配': return 'success';
    case '未分配': return 'info';
    case '已取消分配': return 'danger';
    default: return 'info';
  }
};

// 计算表格高度
const calcTableHeight = () => {
  const windowHeight = window.innerHeight;
  tableHeight.value = windowHeight - 240;
};

onMounted(() => {
  calcTableHeight();
  window.addEventListener('resize', calcTableHeight);
});

onBeforeUnmount(() => {
  window.removeEventListener('resize', calcTableHeight);
});
</script>

<style scoped>
.allocation-workbench {
  width: 100%;
  height: 100vh;
  overflow: hidden;
  background-color: #f0f2f5;
}

.workbench-container {
  display: flex;
  flex-direction: column;
  height: 100%;
}

/* 顶部通栏 */
.top-banner {
  background: linear-gradient(90deg, #1e3a8a, #3b82f6);
  color: #fff;
  padding: 12px 20px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.1);
}

.train-info {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.train-name {
  font-size: 18px;
  font-weight: bold;
}

.train-stats {
  display: flex;
  gap: 20px;
}

.stat-item {
  font-size: 14px;
  display: flex;
  align-items: center;
  gap: 6px;
}

/* 主体区域 */
.main-body {
  flex: 1;
  display: flex;
  overflow: hidden;
}

/* 左侧操作面板 */
.left-panel {
  width: 160px;
  background: #fff;
  border-right: 1px solid #e4e7ed;
  padding: 16px;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
}

.operation-cards {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.op-card {
  background: #f8f9fa;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  padding: 12px 14px;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 8px;
  transition: all 0.3s;
  box-shadow: 0 1px 4px rgba(0,0,0,0.05);
  font-size: 14px;
  color: #333;
}

.op-card:hover {
  border-color: #409eff;
  background: #ecf5ff;
}

.op-card.active {
  background: #409eff;
  border-color: #409eff;
  color: #fff;
  box-shadow: 0 4px 10px rgba(64,158,255,0.3);
}

.op-card.action-card {
  background: #e8f4fd;
  border-color: #b3d8ff;
}

.op-card.action-card:hover {
  background: #d9ecff;
  border-color: #409eff;
}

/* 右侧面板 */
.right-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: #fff;
  padding: 16px;
  box-sizing: border-box;
  gap: 12px;
}

.query-section {
  background: #f8f9fa;
  padding: 12px;
  border-radius: 6px;
}

.query-form {
  display: flex;
  flex-wrap: wrap;
  gap: 0;
}

.query-form .el-form-item {
  margin-right: 12px;
  margin-bottom: 0;
}

.status-select {
  width: 150px;
}

/* 表格区 */
.table-section {
  flex: 1;
  overflow: hidden;
}

/* 滚动条美化 */
.table-section ::v-deep .el-table__body-wrapper {
  scrollbar-width: thin;
}

/* 响应式微调 */
@media (max-width: 1200px) {
  .left-panel {
    width: 140px;
  }
}
</style>