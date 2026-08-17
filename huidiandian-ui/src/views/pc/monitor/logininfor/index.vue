<template>
   <div class="app-container">
      <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" class="lc-query-form">
         <el-form-item prop="ipaddr">
            <el-input v-model="queryParams.ipaddr" placeholder="请输入登录地址" clearable @keyup.enter="handleQuery" />
         </el-form-item>
         <el-form-item prop="userName">
            <el-input v-model="queryParams.userName" placeholder="请输入用户名称" clearable @keyup.enter="handleQuery" />
         </el-form-item>
         <el-form-item prop="status">
            <el-select v-model="queryParams.status" placeholder="请选择登录状态" clearable>
               <el-option label="全部" value="" />
               <el-option v-for="dict in sys_common_status" :key="dict.value" :label="dict.label" :value="dict.value" />
            </el-select>
         </el-form-item>
         <el-form-item class="is-range">
            <el-date-picker v-model="dateRange" value-format="YYYY-MM-DD HH:mm:ss" type="daterange" range-separator="-"
               start-placeholder="开始日期" end-placeholder="结束日期"
               :default-time="[new Date(2000, 1, 1, 0, 0, 0), new Date(2000, 1, 1, 23, 59, 59)]"></el-date-picker>
         </el-form-item>
      </el-form>

      <div class="lc-operation-toolbar mb8">
         <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
         <el-button icon="Refresh" @click="resetQuery">重置</el-button>
         <el-button type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete"
            v-hasPermi="['monitor:logininfor:remove']">删除</el-button>
         <el-button type="danger" plain icon="Delete" @click="handleClean"
            v-hasPermi="['monitor:logininfor:remove']">清空</el-button>
         <el-button type="primary" plain icon="Unlock" :disabled="single" @click="handleUnlock"
            v-hasPermi="['monitor:logininfor:unlock']">解锁</el-button>
         <el-button type="warning" plain icon="Download" @click="handleExport"
            v-hasPermi="['monitor:logininfor:export']">导出</el-button>
         <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
      </div>

      <el-table ref="rowSelectionTableRef" v-loading="loading" :data="logininforList" @selection-change="handleSelectionChange"
         :default-sort="defaultSort" @sort-change="handleSortChange" @row-click="handleTableRowClick">
         <el-table-column type="selection" width="55" align="center" />
         <el-table-column type="index" label="序号" width="70" align="center" />
         <el-table-column label="用户名称" align="left" prop="userName" :show-overflow-tooltip="true" sortable="custom"
            :sort-orders="['descending', 'ascending']" />
         <el-table-column label="地址" align="left" prop="ipaddr" width="150" :show-overflow-tooltip="true" />
         <el-table-column label="登录地点" align="left" prop="loginLocation" :show-overflow-tooltip="true" />
         <el-table-column label="登录状态" align="left" prop="status" width="100">
            <template #default="scope">
               <dict-tag :options="sys_common_status" :value="scope.row.status" />
            </template>
         </el-table-column>
         <el-table-column label="描述" align="left" prop="msg" :show-overflow-tooltip="true" />
         <el-table-column label="访问时间" align="left" prop="loginTime" sortable="custom"
            :sort-orders="['descending', 'ascending']" width="180">
            <template #default="scope">
               <span>{{ parseTime(scope.row.loginTime) }}</span>
            </template>
         </el-table-column>
      </el-table>

      <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
         v-model:limit="queryParams.pageSize" @pagination="getList" />
   </div>
</template>

<script setup name="Logininfor">
import { list, delLogininfor, cleanLogininfor, unlockLogininfor } from "@/api/monitor/logininfor"
import { useTableRowSelection } from "@/utils/tableRowSelection"

const { rowSelectionTableRef, handleTableRowClick } = useTableRowSelection()
const { proxy } = getCurrentInstance()
const { sys_common_status } = proxy.useDict("sys_common_status")

const logininforList = ref([])
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const single = ref(true)
const multiple = ref(true)
const selectName = ref("")
const total = ref(0)
const dateRange = ref([])
const defaultSort = ref({ prop: "loginTime", order: "descending" })

// 查询参数
const queryParams = ref({
   pageNum: 1,
   pageSize: 10,
   ipaddr: undefined,
   userName: undefined,
   status: undefined,
   orderByColumn: undefined,
   isAsc: undefined
})

/** 查询登录日志列表 */
function getList() {
   loading.value = true
   list(proxy.addDateRange(queryParams.value, dateRange.value)).then(response => {
      logininforList.value = response.rows
      total.value = response.total
      loading.value = false
   })
}

/** 搜索按钮操作 */
function handleQuery() {
   queryParams.value.pageNum = 1
   getList()
}

/** 重置按钮操作 */
function resetQuery() {
   dateRange.value = []
   proxy.resetForm("queryRef")
   queryParams.value.pageNum = 1
   rowSelectionTableRef.value.sort(defaultSort.value.prop, defaultSort.value.order)
}

/** 多选框选中数据 */
function handleSelectionChange(selection) {
   ids.value = selection.map(item => item.infoId)
   multiple.value = !selection.length
   single.value = selection.length != 1
   selectName.value = selection.map(item => item.userName)
}

/** 排序触发事件 */
function handleSortChange(column, prop, order) {
   queryParams.value.orderByColumn = column.prop
   queryParams.value.isAsc = column.order
   getList()
}

/** 删除按钮操作 */
function handleDelete(row) {
   const infoIds = row.infoId || ids.value
   proxy.$modal.confirm('是否确认删除访问编号为"' + infoIds + '"的数据项?').then(function () {
      return delLogininfor(infoIds)
   }).then(() => {
      getList()
      proxy.$modal.msgSuccess("删除成功")
   }).catch(() => { })
}

/** 清空按钮操作 */
function handleClean() {
   proxy.$modal.confirm("是否确认清空所有登录日志数据项?").then(function () {
      return cleanLogininfor()
   }).then(() => {
      getList()
      proxy.$modal.msgSuccess("清空成功")
   }).catch(() => { })
}

/** 解锁按钮操作 */
function handleUnlock() {
   const username = selectName.value
   proxy.$modal.confirm('是否确认解锁用户"' + username + '"数据项?').then(function () {
      return unlockLogininfor(username)
   }).then(() => {
      proxy.$modal.msgSuccess("用户" + username + "解锁成功")
   }).catch(() => { })
}

/** 导出按钮操作 */
function handleExport() {
   proxy.download("monitor/logininfor/export", {
      ...queryParams.value,
   }, `logininfor_${new Date().getTime()}.xlsx`)
}

getList()
</script>
