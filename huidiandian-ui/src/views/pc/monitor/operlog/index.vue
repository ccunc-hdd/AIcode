<template>
   <div class="app-container">
      <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" class="lc-query-form">
         <el-form-item prop="operIp">
            <el-input v-model="queryParams.operIp" placeholder="请输入操作地址" clearable @keyup.enter="handleQuery" />
         </el-form-item>
         <el-form-item prop="title">
            <el-input v-model="queryParams.title" placeholder="请输入系统模块" clearable @keyup.enter="handleQuery" />
         </el-form-item>
         <el-form-item prop="operName">
            <el-input v-model="queryParams.operName" placeholder="请输入操作人员" clearable @keyup.enter="handleQuery" />
         </el-form-item>
         <el-form-item prop="businessType">
            <el-select v-model="queryParams.businessType" placeholder="请选择操作类型" clearable>
               <el-option label="全部" value="" />
               <el-option v-for="dict in sys_oper_type" :key="dict.value" :label="dict.label" :value="dict.value" />
            </el-select>
         </el-form-item>
      </el-form>

      <div class="lc-operation-toolbar mb8">
         <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
         <el-button icon="Refresh" @click="resetQuery">重置</el-button>
         <el-button icon="Filter" @click="openAdvanced">高级查询</el-button>
         <el-button type="primary" plain icon="View" :disabled="single" @click="handleView(selectedRow)"
            v-hasPermi="['monitor:operlog:query']">详细</el-button>
         <el-button type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete"
            v-hasPermi="['monitor:operlog:remove']">删除</el-button>
         <el-button type="danger" plain icon="Delete" @click="handleClean"
            v-hasPermi="['monitor:operlog:remove']">清空</el-button>
         <el-button type="warning" plain icon="Download" @click="handleExport"
            v-hasPermi="['monitor:operlog:export']">导出</el-button>
         <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
      </div>

      <el-table ref="rowSelectionTableRef" v-loading="loading" :data="operlogList" @selection-change="handleSelectionChange"
         :default-sort="defaultSort" @sort-change="handleSortChange" @row-click="handleTableRowClick">
         <el-table-column type="selection" width="55" align="center" />
         <el-table-column type="index" label="序号" width="70" align="center" />
         <el-table-column label="系统模块" align="left" prop="title" :show-overflow-tooltip="true">
            <template #default="scope">
               <el-button link type="primary" @click="handleView(scope.row)">{{ scope.row.title }}</el-button>
            </template>
         </el-table-column>
         <el-table-column label="操作类型" align="left" prop="businessType">
            <template #default="scope">
               <dict-tag :options="sys_oper_type" :value="scope.row.businessType" />
            </template>
         </el-table-column>
         <el-table-column label="操作人员" align="left" width="110" prop="operName" :show-overflow-tooltip="true"
            sortable="custom" :sort-orders="['descending', 'ascending']" />
         <el-table-column label="操作地址" align="left" prop="operIp" width="130" :show-overflow-tooltip="true" />
         <el-table-column label="操作状态" align="left" prop="status">
            <template #default="scope">
               <dict-tag :options="sys_common_status" :value="scope.row.status" />
            </template>
         </el-table-column>
         <el-table-column label="操作日期" align="left" prop="operTime" width="180" sortable="custom"
            :sort-orders="['descending', 'ascending']">
            <template #default="scope">
               <span>{{ parseTime(scope.row.operTime) }}</span>
            </template>
         </el-table-column>
      </el-table>

      <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
         v-model:limit="queryParams.pageSize" @pagination="getList" />

      <!-- 高级查询 -->
      <el-drawer title="高级查询" v-model="advancedOpen" size="420px" append-to-body>
         <el-form :model="queryParams" ref="queryDrawerRef" label-width="80px">
            <el-form-item label="操作地址" prop="operIp">
               <el-input v-model="queryParams.operIp" placeholder="请输入操作地址" clearable
                  @keyup.enter="handleAdvancedQuery" />
            </el-form-item>
            <el-form-item label="系统模块" prop="title">
               <el-input v-model="queryParams.title" placeholder="请输入系统模块" clearable
                  @keyup.enter="handleAdvancedQuery" />
            </el-form-item>
            <el-form-item label="操作人员" prop="operName">
               <el-input v-model="queryParams.operName" placeholder="请输入操作人员" clearable
                  @keyup.enter="handleAdvancedQuery" />
            </el-form-item>
            <el-form-item label="操作类型" prop="businessType">
               <el-select v-model="queryParams.businessType" placeholder="请选择操作类型" clearable>
                  <el-option label="全部" value="" />
                  <el-option v-for="dict in sys_oper_type" :key="dict.value" :label="dict.label" :value="dict.value" />
               </el-select>
            </el-form-item>
            <el-form-item label="操作状态" prop="status">
               <el-select v-model="queryParams.status" placeholder="请选择操作状态" clearable>
                  <el-option label="全部" value="" />
                  <el-option v-for="dict in sys_common_status" :key="dict.value" :label="dict.label"
                     :value="dict.value" />
               </el-select>
            </el-form-item>
            <el-form-item label="操作时间">
               <el-date-picker v-model="dateRange" value-format="YYYY-MM-DD HH:mm:ss" type="daterange"
                  range-separator="-" start-placeholder="开始日期" end-placeholder="结束日期" style="width: 100%"
                  :default-time="[new Date(2000, 1, 1, 0, 0, 0), new Date(2000, 1, 1, 23, 59, 59)]"></el-date-picker>
            </el-form-item>
         </el-form>
         <template #footer>
            <el-button type="primary" icon="Search" @click="handleAdvancedQuery">查询</el-button>
            <el-button icon="Refresh" @click="resetQuery">重置</el-button>
         </template>
      </el-drawer>

      <!-- 操作日志详细 -->
      <el-dialog title="操作日志详细" v-model="open" width="800px" append-to-body>
         <el-form :model="form" label-width="100px">
            <el-row>
               <el-col :span="12">
                  <el-form-item label="操作模块：">{{ form.title }} / {{ typeFormat(form) }}</el-form-item>
                  <el-form-item label="登录信息：">{{ form.operName }} / {{ form.operIp }} / {{ form.operLocation
                     }}</el-form-item>
               </el-col>
               <el-col :span="12">
                  <el-form-item label="请求地址：">{{ form.operUrl }}</el-form-item>
                  <el-form-item label="请求方式：">{{ form.requestMethod }}</el-form-item>
               </el-col>
               <el-col :span="24">
                  <el-form-item label="操作方法：">{{ form.method }}</el-form-item>
               </el-col>
               <el-col :span="24">
                  <el-form-item label="请求参数：" style="word-break: break-all; white-space: pre-wrap;">{{ form.operParam
                     }}</el-form-item>
               </el-col>
               <el-col :span="24">
                  <el-form-item label="返回参数：">{{ form.jsonResult }}</el-form-item>
               </el-col>
               <el-col :span="8">
                  <el-form-item label="操作状态：">
                     <div v-if="form.status === 0">正常</div>
                     <div v-else-if="form.status === 1">失败</div>
                  </el-form-item>
               </el-col>
               <el-col :span="8">
                  <el-form-item label="消耗时间：">{{ form.costTime }}毫秒</el-form-item>
               </el-col>
               <el-col :span="8">
                  <el-form-item label="操作时间：">{{ parseTime(form.operTime) }}</el-form-item>
               </el-col>
               <el-col :span="24">
                  <el-form-item label="异常信息：" v-if="form.status === 1">{{ form.errorMsg }}</el-form-item>
               </el-col>
            </el-row>
         </el-form>
         <template #footer>
            <div class="dialog-footer">
               <el-button @click="open = false">关 闭</el-button>
            </div>
         </template>
      </el-dialog>
   </div>
</template>

<script setup name="Operlog">
import { list, delOperlog, cleanOperlog } from "@/api/monitor/operlog"
import { useTableRowSelection } from "@/utils/tableRowSelection"

const { rowSelectionTableRef, handleTableRowClick } = useTableRowSelection()
const { proxy } = getCurrentInstance()
const { sys_oper_type, sys_common_status } = proxy.useDict("sys_oper_type", "sys_common_status")

const operlogList = ref([])
const open = ref(false)
const advancedOpen = ref(false)
const selectedRow = ref(null)
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const single = ref(true)
const multiple = ref(true)
const total = ref(0)
const title = ref("")
const dateRange = ref([])
const defaultSort = ref({ prop: "operTime", order: "descending" })

const data = reactive({
   form: {},
   queryParams: {
      pageNum: 1,
      pageSize: 10,
      operIp: undefined,
      title: undefined,
      operName: undefined,
      businessType: undefined,
      status: undefined
   }
})

const { queryParams, form } = toRefs(data)

/** 查询登录日志 */
function getList() {
   loading.value = true
   list(proxy.addDateRange(queryParams.value, dateRange.value)).then(response => {
      operlogList.value = response.rows
      total.value = response.total
      loading.value = false
   })
}

/** 操作日志类型字典翻译 */
function typeFormat(row, column) {
   return proxy.selectDictLabel(sys_oper_type.value, row.businessType)
}

/** 搜索按钮操作 */
function handleQuery() {
   queryParams.value.pageNum = 1
   getList()
}

/** 打开高级查询 */
function openAdvanced() {
   advancedOpen.value = true
}

/** 高级查询确认 */
function handleAdvancedQuery() {
   handleQuery()
   advancedOpen.value = false
}

/** 重置按钮操作 */
function resetQuery() {
   dateRange.value = []
   queryParams.value.status = undefined
   proxy.resetForm("queryRef")
   queryParams.value.pageNum = 1
   rowSelectionTableRef.value.sort(defaultSort.value.prop, defaultSort.value.order)
}

/** 多选框选中数据 */
function handleSelectionChange(selection) {
   ids.value = selection.map(item => item.operId)
   multiple.value = !selection.length
   single.value = selection.length != 1
   selectedRow.value = selection.length === 1 ? selection[0] : null
}

/** 排序触发事件 */
function handleSortChange(column, prop, order) {
   queryParams.value.orderByColumn = column.prop
   queryParams.value.isAsc = column.order
   getList()
}

/** 详细按钮操作 */
function handleView(row) {
   open.value = true
   form.value = row
}

/** 删除按钮操作 */
function handleDelete(row) {
   const operIds = row.operId || ids.value
   proxy.$modal.confirm('是否确认删除日志编号为"' + operIds + '"的数据项?').then(function () {
      return delOperlog(operIds)
   }).then(() => {
      getList()
      proxy.$modal.msgSuccess("删除成功")
   }).catch(() => { })
}

/** 清空按钮操作 */
function handleClean() {
   proxy.$modal.confirm("是否确认清空所有操作日志数据项?").then(function () {
      return cleanOperlog()
   }).then(() => {
      getList()
      proxy.$modal.msgSuccess("清空成功")
   }).catch(() => { })
}

/** 导出按钮操作 */
function handleExport() {
   proxy.download("monitor/operlog/export", {
      ...queryParams.value,
   }, `config_${new Date().getTime()}.xlsx`)
}

getList()
</script>
