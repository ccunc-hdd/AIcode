<template>
   <div class="app-container">
      <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" class="lc-query-form">
         <el-form-item prop="deptName">
            <el-input v-model="queryParams.deptName" placeholder="请输入部门名称" clearable @keyup.enter="handleQuery" />
         </el-form-item>
         <el-form-item prop="status">
            <el-select v-model="queryParams.status" placeholder="请选择部门状态" clearable>
               <el-option label="全部" value="" />
               <el-option v-for="dict in sys_normal_disable" :key="dict.value" :label="dict.label"
                  :value="dict.value" />
            </el-select>
         </el-form-item>
      </el-form>

      <div class="lc-operation-toolbar mb8">
         <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
         <el-button icon="Refresh" @click="resetQuery">重置</el-button>
         <el-button type="primary" plain icon="Plus" @click="handleAdd"
            v-hasPermi="['system:dept:add']">添加</el-button>
         <el-button type="success" plain icon="Edit" :disabled="single" @click="handleUpdate(selectedRows[0])"
            v-hasPermi="['system:dept:edit']">修改</el-button>
         <el-button type="danger" plain icon="Delete" :disabled="single || selectedRows[0]?.parentId == 0"
            @click="handleDelete(selectedRows[0])" v-hasPermi="['system:dept:remove']">删除</el-button>
         <el-button type="info" plain icon="Sort" @click="toggleExpandAll">展开/折叠</el-button>
         <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
      </div>

      <el-table ref="rowSelectionTableRef" v-if="refreshTable" v-loading="loading" :data="deptList" row-key="id" style="width: 100%"
         @selection-change="handleSelectionChange" @row-click="handleTableRowClick"
         :default-expand-all="isExpandAll" :tree-props="{ children: 'children', hasChildren: 'hasChildren' }">
         <el-table-column type="selection" width="55" align="left" />
         <el-table-column type="index" label="序号" width="70" align="left" />
         <el-table-column prop="deptName" label="部门名称" width="260"></el-table-column>
         <el-table-column prop="orderNum" label="排序" width="200"></el-table-column>
         <el-table-column prop="status" label="状态" width="100">
            <template #default="scope">
               <dict-tag :options="sys_normal_disable" :value="scope.row.status" />
            </template>
         </el-table-column>
         <el-table-column label="创建时间" align="left" prop="createTime" width="200">
            <template #default="scope">
               <span>{{ parseTime(scope.row.createTime) }}</span>
            </template>
         </el-table-column>
         <el-table-column label="操作" align="left" class-name="small-padding fixed-width">
            <template #default="scope">
               <el-button link type="primary" icon="Plus" @click="handleAdd(scope.row)"
                  v-hasPermi="['system:dept:add']">增加</el-button>
            </template>
         </el-table-column>
      </el-table>

      <!-- 添加或修改部门对话框 -->
      <el-dialog :title="title" v-model="open" width="600px" append-to-body>
         <el-form ref="deptRef" :model="form" :rules="rules" label-width="80px">
            <el-row>
               <el-col :span="24" v-if="form.parentId !== 0">
                  <el-form-item label="上级部门" prop="parentId">
                     <el-tree-select v-model="form.parentId" :data="deptOptions"
                        :props="{ value: 'id', label: 'deptName', children: 'children' }" value-key="id"
                        placeholder="选择上级部门" check-strictly />
                  </el-form-item>
               </el-col>
               <el-col :span="12">
                  <el-form-item label="部门名称" prop="deptName">
                     <el-input v-model="form.deptName" placeholder="请输入部门名称" />
                  </el-form-item>
               </el-col>
               <el-col :span="12">
                  <el-form-item label="显示排序" prop="orderNum">
                     <el-input-number v-model="form.orderNum" controls-position="right" :min="0" />
                  </el-form-item>
               </el-col>
               <el-col :span="12">
                  <el-form-item label="负责人" prop="leader">
                     <el-row :gutter="10">
                        <el-col :span="16">
                           <el-input v-model="leaderName" placeholder="请选择负责人" readonly @click="openUserDialog" />
                        </el-col>
                        <el-col :span="8">
                           <el-button type="primary" icon="Search" @click="openUserDialog" style="width: 100%">选择</el-button>
                        </el-col>
                     </el-row>
                  </el-form-item>
               </el-col>
               <el-col :span="12">
                  <el-form-item label="联系电话" prop="phone">
                     <el-input v-model="form.phone" placeholder="请输入联系电话" maxlength="11" />
                  </el-form-item>
               </el-col>
               <el-col :span="12">
                  <el-form-item label="邮箱" prop="email">
                     <el-input v-model="form.email" placeholder="请输入邮箱" maxlength="50" />
                  </el-form-item>
               </el-col>
               <el-col :span="12">
                  <el-form-item label="部门状态">
                     <el-radio-group v-model="form.status">
                        <el-radio v-for="dict in sys_normal_disable" :key="dict.value" :value="dict.value">{{ dict.label
                           }}</el-radio>
                     </el-radio-group>
                  </el-form-item>
               </el-col>
            </el-row>
         </el-form>
         <template #footer>
            <div class="dialog-footer">
               <el-button type="primary" @click="submitForm">确 定</el-button>
               <el-button @click="cancel">取 消</el-button>
            </div>
         </template>
      </el-dialog>

      <!-- 用户选择弹窗 -->
      <el-dialog title="选择用户" v-model="userDialogOpen" width="800px" append-to-body>
         <el-form :model="userQueryParams" ref="userQueryRef" :inline="true">
            <el-form-item label="用户名" prop="userName">
               <el-input v-model="userQueryParams.userName" placeholder="请输入用户名" clearable style="width: 200px"
                  @keyup.enter="getUserList" />
            </el-form-item>
            <el-form-item label="昵称" prop="nickName">
               <el-input v-model="userQueryParams.nickName" placeholder="请输入昵称" clearable style="width: 200px"
                  @keyup.enter="getUserList" />
            </el-form-item>
            <el-form-item>
               <el-button type="primary" icon="Search" @click="getUserList">搜索</el-button>
               <el-button icon="Refresh" @click="resetUserQuery">重置</el-button>
            </el-form-item>
         </el-form>
         <el-table v-loading="userLoading" :data="userList" row-key="id">
            <el-table-column prop="userName" label="用户名" width="150"></el-table-column>
            <el-table-column prop="nickName" label="昵称" width="150"></el-table-column>
            <el-table-column prop="email" label="邮箱" width="200"></el-table-column>
            <el-table-column prop="phone" label="手机号" width="150"></el-table-column>
            <el-table-column label="操作" align="center" width="100">
               <template #default="scope">
                  <el-button type="primary" size="small" @click="selectUser(scope.row)">选择</el-button>
               </template>
            </el-table-column>
         </el-table>
         <el-pagination
            @size-change="handleUserSizeChange"
            @current-change="handleUserCurrentChange"
            :current-page="userQueryParams.pageNum"
            :page-sizes="[10, 20, 30, 50]"
            :page-size="userQueryParams.pageSize"
            :total="userTotal"
            layout="total, sizes, prev, pager, next, jumper">
         </el-pagination>
      </el-dialog>
   </div>
</template>

<script setup name="Dept">
import { listDept, getDept, delDept, addDept, updateDept, listDeptExcludeChild } from "@/api/system/dept"
import { listUser } from "@/api/system/user"
import { useTableRowSelection } from "@/utils/tableRowSelection"

const { rowSelectionTableRef, handleTableRowClick } = useTableRowSelection()
const { proxy } = getCurrentInstance()
const { sys_normal_disable } = proxy.useDict("sys_normal_disable")

const deptList = ref([])
const open = ref(false)
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const selectedRows = ref([])
const single = ref(true)
const multiple = ref(true)
const title = ref("")
const deptOptions = ref([])
const isExpandAll = ref(true)
const refreshTable = ref(true)
const leaderName = ref("")
const userDialogOpen = ref(false)
const userList = ref([])
const userLoading = ref(false)
const userTotal = ref(0)

const userQueryParams = reactive({
   pageNum: 1,
   pageSize: 10,
   userName: undefined,
   nickName: undefined
})

const data = reactive({
   form: {},
   queryParams: {
      deptName: undefined,
      status: undefined
   },
   rules: {
      parentId: [{ required: true, message: "上级部门不能为空", trigger: "blur" }],
      deptName: [{ required: true, message: "部门名称不能为空", trigger: "blur" }],
      orderNum: [{ required: true, message: "显示排序不能为空", trigger: "blur" }],
      email: [{ type: "email", message: "请输入正确的邮箱地址", trigger: ["blur", "change"] }],
      phone: [{ pattern: /^1[3|4|5|6|7|8|9][0-9]\d{8}$/, message: "请输入正确的手机号码", trigger: "blur" }]
   },
})

const { queryParams, form, rules } = toRefs(data)

/** 查询部门列表 */
function getList() {
   loading.value = true
   listDept(queryParams.value).then(response => {
      deptList.value = proxy.handleTree(response.data, "id")
      loading.value = false
   })
}

/** 取消按钮 */
function cancel() {
   open.value = false
   reset()
}

/** 表单重置 */
function reset() {
   form.value = {
      id: undefined,
      parentId: undefined,
      deptName: undefined,
      orderNum: 0,
      leader: undefined,
      phone: undefined,
      email: undefined,
      status: "0"
   }
   leaderName.value = ""
   proxy.resetForm("deptRef")
}

/** 搜索按钮操作 */
function handleQuery() {
   getList()
}

/** 重置按钮操作 */
function resetQuery() {
   proxy.resetForm("queryRef")
   handleQuery()
}

/** 新增按钮操作 */
function handleAdd(row) {
   reset()
   listDept().then(response => {
      deptOptions.value = proxy.handleTree(response.data, "id")
   })
   if (row != undefined) {
      form.value.parentId = row.id
   }
   open.value = true
   title.value = "添加部门"
}

/** 展开/折叠操作 */
function toggleExpandAll() {
   refreshTable.value = false
   isExpandAll.value = !isExpandAll.value
   nextTick(() => {
      refreshTable.value = true
   })
}

/** 多选框选中数据 */
function handleSelectionChange(selection) {
   selectedRows.value = selection
   ids.value = selection.map(item => item.id)
   single.value = selection.length != 1
   multiple.value = !selection.length
}

/** 修改按钮操作 */
function handleUpdate(row) {
   reset()
   listDeptExcludeChild(row.id).then(response => {
      deptOptions.value = proxy.handleTree(response.data, "id")
   })
   getDept(row.id).then(response => {
      form.value = response.data
      if (form.value.leader) {
         listUser({ pageNum: 1, pageSize: 100 }).then(res => {
            const user = res.rows.find(u => u.id === form.value.leader)
            if (user) {
               leaderName.value = user.nickName
            }
         })
      }
      open.value = true
      title.value = "修改部门"
   })
}

/** 提交按钮 */
function submitForm() {
   proxy.$refs["deptRef"].validate(valid => {
      if (valid) {
         if (form.value.id != undefined) {
            updateDept(form.value).then(response => {
               proxy.$modal.msgSuccess("修改成功")
               open.value = false
               getList()
            })
         } else {
            addDept(form.value).then(response => {
               proxy.$modal.msgSuccess("新增成功")
               open.value = false
               getList()
            })
         }
      }
   })
}

/** 打开用户选择弹窗 */
function openUserDialog() {
   userQueryParams.pageNum = 1
   getUserList()
   userDialogOpen.value = true
}

/** 查询用户列表 */
function getUserList() {
   userLoading.value = true
   listUser(userQueryParams).then(response => {
      userList.value = response.rows
      userTotal.value = response.total
      userLoading.value = false
   })
}

/** 重置用户查询条件 */
function resetUserQuery() {
   userQueryParams.pageNum = 1
   userQueryParams.userName = undefined
   userQueryParams.nickName = undefined
   getUserList()
}

/** 选择用户 */
function selectUser(row) {
   form.value.leader = row.id
   leaderName.value = row.nickName
   userDialogOpen.value = false
}

/** 用户分页大小改变 */
function handleUserSizeChange(val) {
   userQueryParams.pageSize = val
   getUserList()
}

/** 用户分页页码改变 */
function handleUserCurrentChange(val) {
   userQueryParams.pageNum = val
   getUserList()
}

/** 删除按钮操作 */
function handleDelete(row) {
   proxy.$modal.confirm('是否确认删除名称为"' + row.deptName + '"的数据项?').then(function () {
      return delDept(row.id)
   }).then(() => {
      getList()
      proxy.$modal.msgSuccess("删除成功")
   }).catch(() => { })
}

getList()
</script>
