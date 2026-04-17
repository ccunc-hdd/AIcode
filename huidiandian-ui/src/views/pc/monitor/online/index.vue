<template>
   <div class="app-container">
      <el-form :model="queryParams" ref="queryRef" :inline="true">
         <el-form-item label="登录地址" prop="ipaddr">
            <el-input v-model="queryParams.ipaddr" placeholder="请输入登录地址" clearable style="width: 200px"
               @keyup.enter="handleQuery" />
         </el-form-item>
         <el-form-item label="用户名称" prop="userName">
            <el-input v-model="queryParams.userName" placeholder="请输入用户名称" clearable style="width: 200px"
               @keyup.enter="handleQuery" />
         </el-form-item>
         <el-form-item v-if="!currentAppId" label="所属应用" prop="appId">
            <el-select v-model="queryParams.appId" placeholder="请选择应用" clearable style="width: 200px">
               <el-option label="平台管理" value=" " />
               <el-option v-for="item in appList" :key="item.appKey" :label="item.appName" :value="item.appKey" />
            </el-select>
         </el-form-item>
         <el-form-item>
            <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
            <el-button icon="Refresh" @click="resetQuery">重置</el-button>
         </el-form-item>
      </el-form>
      <el-table v-loading="loading" :data="onlineList.slice((pageNum - 1) * pageSize, pageNum * pageSize)"
         style="width: 100%;">
         <el-table-column label="登录名称" align="left" prop="userName" :show-overflow-tooltip="true" />
         <el-table-column label="所属部门" align="left" prop="deptName" :show-overflow-tooltip="true" />
         <el-table-column v-if="!currentAppId" label="应用" align="left" prop="appName"
            :show-overflow-tooltip="true" />
         <el-table-column label="主机" align="left" prop="ipaddr" :show-overflow-tooltip="true" />
         <el-table-column label="登录地点" align="left" prop="loginLocation" :show-overflow-tooltip="true" />
         <el-table-column label="操作系统" align="left" prop="os" :show-overflow-tooltip="true" />
         <el-table-column label="浏览器" align="left" prop="browser" :show-overflow-tooltip="true" />
         <el-table-column label="登录时间" align="left" prop="loginTime" width="180">
            <template #default="scope">
               <span>{{ parseTime(scope.row.loginTime) }}</span>
            </template>
         </el-table-column>
         <el-table-column label="操作" align="left" class-name="small-padding fixed-width">
            <template #default="scope">
               <el-button link type="primary" icon="Delete" @click="handleForceLogout(scope.row)"
                  v-hasPermi="['monitor:online:forceLogout']">强退</el-button>
            </template>
         </el-table-column>
      </el-table>

      <pagination v-show="total > 0" :total="total" v-model:page="pageNum" v-model:limit="pageSize" />
   </div>
</template>

<script setup name="Online">
import { forceLogout, list as initData } from "@/api/monitor/online"
import { listApp } from "@/api/system/app"

const { proxy } = getCurrentInstance()
const currentAppId = sessionStorage.getItem('App-Id')

const onlineList = ref([])
const appList = ref([])
const loading = ref(true)
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)

const queryParams = ref({
   ipaddr: undefined,
   userName: undefined,
   appId: undefined
})

/** 查询登录日志列表 */
function getList() {
   loading.value = true
   initData(queryParams.value).then(response => {
      onlineList.value = response.rows
      total.value = response.total
      loading.value = false
   })
}

/** 查询应用列表 */
function getAppList() {
   listApp().then(response => {
      appList.value = response.rows
   })
}

/** 搜索按钮操作 */
function handleQuery() {
   pageNum.value = 1
   getList()
}

/** 重置按钮操作 */
function resetQuery() {
   proxy.resetForm("queryRef")
   handleQuery()
}

/** 强退按钮操作 */
function handleForceLogout(row) {
   proxy.$modal.confirm('是否确认强退名称为"' + row.userName + '"的用户?').then(function () {
      return forceLogout(row.tokenId)
   }).then(() => {
      getList()
      proxy.$modal.msgSuccess("删除成功")
   }).catch(() => { })
}

getList()
if (!currentAppId) {
   getAppList()
}
</script>
