<template>
  <el-dialog :title="title" :model-value="modelValue" width="1100px" append-to-body destroy-on-close
    @update:model-value="$emit('update:modelValue', $event)" @open="handleOpen">
    <el-row :gutter="12">
      <el-col :span="5">
        <el-input v-model="deptName" placeholder="请输入部门名称" clearable prefix-icon="Search" class="mb8" />
        <el-tree
          ref="deptTreeRef"
          :data="deptOptions"
          :props="{ label: 'label', children: 'children' }"
          :expand-on-click-node="false"
          :filter-node-method="filterNode"
          node-key="id"
          highlight-current
          default-expand-all
          style="max-height: 460px; overflow: auto;"
          @node-click="handleNodeClick"
        />
      </el-col>
      <el-col :span="13">
        <el-form :model="queryParams" :inline="true" class="mb8">
          <el-form-item>
            <el-input v-model="queryParams.nickName" placeholder="用户姓名" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item>
            <el-input v-model="queryParams.userName" placeholder="用户账号" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
            <el-button icon="Refresh" @click="resetQuery">重置</el-button>
          </el-form-item>
        </el-form>
        <el-table v-loading="loading" :data="userList" height="400" @row-click="handleRowClick">
          <el-table-column width="50" align="center">
            <template #default="scope">
              <el-checkbox :model-value="isSelected(scope.row.id)" @click.stop @change="toggleUser(scope.row)" />
            </template>
          </el-table-column>
          <el-table-column label="用户账号" prop="userName" :show-overflow-tooltip="true" />
          <el-table-column label="用户姓名" prop="nickName" :show-overflow-tooltip="true" />
          <el-table-column label="部门" prop="dept.deptName" :show-overflow-tooltip="true" />
        </el-table>
        <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
          v-model:limit="queryParams.pageSize" @pagination="getList" />
      </el-col>
      <el-col :span="6">
        <div class="selected-panel">
          <div class="selected-panel__title">已选择（{{ selectedUsers.length }}）</div>
          <div class="selected-panel__body">
            <el-empty v-if="selectedUsers.length === 0" description="暂无选择" :image-size="60" />
            <div v-for="user in selectedUsers" :key="user.id" class="selected-item">
              <div class="selected-item__text">
                <div>{{ user.nickName || user.userName }}</div>
                <div class="selected-item__sub">{{ user.userName }}</div>
              </div>
              <el-button link type="danger" @click="removeUser(user.id)">移除</el-button>
            </div>
          </div>
        </div>
      </el-col>
    </el-row>
    <template #footer>
      <el-button type="primary" @click="submitSelect">确 定</el-button>
      <el-button @click="$emit('update:modelValue', false)">取 消</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { listUser, deptTreeSelect } from "@/api/system/user";

const props = defineProps({
  modelValue: Boolean,
  title: {
    type: String,
    default: "选择用户"
  },
  multiple: {
    type: Boolean,
    default: false
  },
  /** 初始已选用户 [{ id, userName, nickName }] */
  modelUsers: {
    type: Array,
    default: () => []
  }
});

const emit = defineEmits(["update:modelValue", "confirm"]);

const { proxy } = getCurrentInstance();
const loading = ref(false);
const total = ref(0);
const userList = ref([]);
const deptOptions = ref([]);
const deptName = ref("");
const selectedUsers = ref([]);
const deptTreeRef = ref();

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  userName: undefined,
  nickName: undefined,
  status: "0",
  deptId: undefined
});

watch(deptName, val => {
  deptTreeRef.value?.filter(val);
});

function filterNode(value, data) {
  if (!value) return true;
  return data.label.indexOf(value) !== -1;
}

function isSelected(id) {
  return selectedUsers.value.some(u => String(u.id) === String(id));
}

function handleOpen() {
  selectedUsers.value = (props.modelUsers || []).map(u => ({ ...u }));
  deptName.value = "";
  queryParams.pageNum = 1;
  queryParams.userName = undefined;
  queryParams.nickName = undefined;
  queryParams.deptId = undefined;
  getDeptTree();
  getList();
}

function getDeptTree() {
  deptTreeSelect().then(res => {
    deptOptions.value = res.data || [];
  });
}

function getList() {
  loading.value = true;
  listUser(queryParams).then(res => {
    userList.value = res.rows || [];
    total.value = res.total || 0;
  }).finally(() => {
    loading.value = false;
  });
}

function handleNodeClick(data) {
  queryParams.deptId = data.id;
  handleQuery();
}

function handleQuery() {
  queryParams.pageNum = 1;
  getList();
}

function resetQuery() {
  queryParams.userName = undefined;
  queryParams.nickName = undefined;
  queryParams.deptId = undefined;
  deptTreeRef.value?.setCurrentKey(null);
  handleQuery();
}

function toggleUser(row) {
  const exists = isSelected(row.id);
  if (props.multiple) {
    if (exists) {
      selectedUsers.value = selectedUsers.value.filter(u => String(u.id) !== String(row.id));
    } else {
      selectedUsers.value.push({
        id: row.id,
        userName: row.userName,
        nickName: row.nickName
      });
    }
  } else {
    selectedUsers.value = exists ? [] : [{
      id: row.id,
      userName: row.userName,
      nickName: row.nickName
    }];
  }
}

function handleRowClick(row) {
  toggleUser(row);
}

function removeUser(id) {
  selectedUsers.value = selectedUsers.value.filter(u => String(u.id) !== String(id));
}

function submitSelect() {
  if (!props.multiple && selectedUsers.value.length === 0) {
    proxy.$modal.msgWarning("请选择用户");
    return;
  }
  if (!props.multiple && selectedUsers.value.length > 1) {
    proxy.$modal.msgWarning("只能选择一个用户");
    return;
  }
  emit("confirm", selectedUsers.value.map(u => ({ ...u })));
  emit("update:modelValue", false);
}
</script>

<style scoped>
.mb8 {
  margin-bottom: 8px;
}

.selected-panel {
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  height: 480px;
  display: flex;
  flex-direction: column;
}

.selected-panel__title {
  padding: 10px 12px;
  font-weight: 600;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.selected-panel__body {
  padding: 8px;
  overflow: auto;
  flex: 1;
}

.selected-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px;
  margin-bottom: 6px;
  border-radius: 4px;
  background: var(--el-fill-color-light);
}

.selected-item__text {
  min-width: 0;
}

.selected-item__sub {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}
</style>
