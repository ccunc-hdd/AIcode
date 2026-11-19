<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" class="lc-query-form">
      <el-form-item prop="siteName">
        <el-input v-model="queryParams.siteName" placeholder="请输入站点名称" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item prop="siteCode">
        <el-input v-model="queryParams.siteCode" placeholder="请输入站点编码" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item prop="status">
        <el-select v-model="queryParams.status" placeholder="请选择状态" clearable style="width: 160px">
          <el-option label="正常" value="0" />
          <el-option label="停用" value="1" />
        </el-select>
      </el-form-item>
    </el-form>

    <div class="lc-operation-toolbar mb8">
      <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
      <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      <el-button type="primary" plain icon="Plus" @click="handleAdd"
        v-hasPermi="['lowcode:site:add']">新增</el-button>
      <el-button type="success" plain icon="Edit" :disabled="single" @click="handleUpdate"
        v-hasPermi="['lowcode:site:edit']">修改</el-button>
      <el-button type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete"
        v-hasPermi="['lowcode:site:remove']">删除</el-button>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </div>

    <el-table v-loading="loading" :data="siteList" style="width: 100%" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column type="index" label="序号" width="70" align="center" />
      <el-table-column label="站点名称" align="left" prop="siteName" min-width="150" show-overflow-tooltip>
        <template #default="scope">
          <el-button link type="primary" @click="handleUpdate(scope.row)">{{ scope.row.siteName }}</el-button>
        </template>
      </el-table-column>
      <el-table-column label="站点编码" align="left" prop="siteCode" width="140" show-overflow-tooltip />
      <el-table-column label="所属单位" align="left" prop="unitName" width="160" show-overflow-tooltip />
      <el-table-column label="站点模块" align="left" min-width="180">
        <template #default="scope">
          <el-popover v-if="rowModules(scope.row).length" placement="left" :width="480" trigger="click">
            <template #reference>
              <el-button link type="primary">{{ rowModules(scope.row).length }} 个模块</el-button>
            </template>
            <el-table :data="rowModules(scope.row)" size="small" border max-height="320">
              <el-table-column label="模块名称" prop="moduleName" min-width="120" show-overflow-tooltip />
              <el-table-column label="表名" prop="tableName" min-width="150" show-overflow-tooltip />
              <el-table-column label="类型" width="90" align="center">
                <template #default="m">
                  <el-tag size="small" :type="m.row.tableCategory === 'system' ? 'info' : 'primary'">
                    {{ m.row.tableCategory === 'system' ? '系统模块' : '业务模块' }}
                  </el-tag>
                </template>
              </el-table-column>
            </el-table>
          </el-popover>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="生成状态" align="center" width="100">
        <template #default="scope">
          <el-tag :type="scope.row.genStatus === '1' ? 'success' : 'info'" size="small">
            {{ scope.row.genStatus === '1' ? '已生成' : '未生成' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="生成时间" align="left" prop="genTime" width="170">
        <template #default="scope">
          <span>{{ scope.row.genTime ? parseTime(scope.row.genTime) : '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" align="center" width="80">
        <template #default="scope">
          <el-tag :type="scope.row.status === '0' ? 'success' : 'danger'" size="small">
            {{ scope.row.status === '1' ? '停用' : '正常' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="230" fixed="right">
        <template #default="scope">
          <el-button link type="primary" icon="MagicStick" :loading="generatingId === scope.row.id"
            @click="handleGenerate(scope.row)" v-hasPermi="['lowcode:site:generate']">一键生成</el-button>
          <el-button link type="success" icon="View" :disabled="scope.row.genStatus !== '1'"
            @click="handlePreview(scope.row)">预览</el-button>
          <el-button link type="danger" icon="Delete" @click="handleDelete(scope.row)"
            v-hasPermi="['lowcode:site:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize" @pagination="getList" />

    <!-- 添加或修改站点对话框：表格化配置布局，label 背景色区分 -->
    <el-dialog :title="title" v-model="open" width="1000px" append-to-body>
      <el-form ref="siteRef" :model="form" :rules="rules" label-width="0px">
        <div class="cfg-scroll">
          <table class="cfg-table">
            <colgroup>
              <col style="width: 132px" />
              <col />
            </colgroup>
            <tbody>
              <tr class="cfg-group"><th colspan="2">基础信息</th></tr>
              <tr>
                <th class="cfg-label"><span class="cfg-required">*</span>站点名称</th>
                <td class="cfg-value">
                  <el-form-item prop="siteName">
                    <el-input v-model="form.siteName" placeholder="请输入站点名称（管理端识别用）" maxlength="100" />
                  </el-form-item>
                </td>
              </tr>
              <tr>
                <th class="cfg-label"><span class="cfg-required">*</span>站点编码</th>
                <td class="cfg-value">
                  <el-form-item prop="siteCode">
                    <el-input v-model="form.siteCode" placeholder="小写字母开头，字母/数字/下划线，如 demo01"
                      :disabled="form.id != null && form.genStatus === '1'" maxlength="21" />
                    <div v-if="form.id != null && form.genStatus === '1'" class="form-tip">
                      站点已生成页面，站点编码不可修改
                    </div>
                  </el-form-item>
                </td>
              </tr>
              <tr>
                <th class="cfg-label">站点显示名称</th>
                <td class="cfg-value">
                  <el-form-item prop="displayName">
                    <el-input v-model="form.displayName" placeholder="展示在站点头部/底部/首页，默认同站点名称"
                      maxlength="100" />
                  </el-form-item>
                </td>
              </tr>
              <tr>
                <th class="cfg-label">站点标语</th>
                <td class="cfg-value">
                  <el-form-item prop="slogan">
                    <el-input v-model="form.slogan" placeholder="一句话介绍单位，展示在首页横幅副标题"
                      maxlength="200" />
                  </el-form-item>
                </td>
              </tr>

              <tr class="cfg-group"><th colspan="2">展示配置</th></tr>
              <tr>
                <th class="cfg-label">主题色</th>
                <td class="cfg-value">
                  <el-form-item prop="themeColor">
                    <div class="cfg-color-row">
                      <el-color-picker v-model="form.themeColor" :predefine="THEME_PRESETS" />
                      <span class="cfg-color-value">{{ form.themeColor || '#1677ff' }}</span>
                      <el-button link type="primary" @click="form.themeColor = '#1677ff'">恢复默认</el-button>
                    </div>
                  </el-form-item>
                </td>
              </tr>
              <tr>
                <th class="cfg-label">站点图标</th>
                <td class="cfg-value">
                  <el-form-item prop="siteIcon">
                    <div class="cfg-upload">
                      <image-upload v-model="form.siteIcon" :limit="1" :file-size="2" :is-show-tip="false" />
                    </div>
                    <div class="form-tip">建议上传正方形 PNG/JPG，展示在站点头部与首页横幅</div>
                  </el-form-item>
                </td>
              </tr>
              <tr>
                <th class="cfg-label">首页横幅</th>
                <td class="cfg-value">
                  <el-form-item prop="bannerImage">
                    <div class="cfg-upload">
                      <image-upload v-model="form.bannerImage" :limit="1" :file-size="5" :is-show-tip="false" />
                    </div>
                    <div class="form-tip">未上传时首页横幅使用主题色渐变背景</div>
                  </el-form-item>
                </td>
              </tr>

              <tr class="cfg-group"><th colspan="2">数据配置</th></tr>
              <tr>
                <th class="cfg-label"><span class="cfg-required">*</span>所属单位</th>
                <td class="cfg-value">
                  <el-form-item prop="unitId">
                    <el-tree-select v-model="form.unitId" :data="deptOptions"
                      :props="{ value: 'id', label: 'label', children: 'children' }"
                      value-key="id" placeholder="请选择单位（部门）" check-strictly filterable clearable
                      style="width: 100%" />
                    <div class="form-tip">站点内各模块页面只展示该单位及其子部门的数据</div>
                  </el-form-item>
                </td>
              </tr>
              <tr>
                <th class="cfg-label"><span class="cfg-required">*</span>站点模块</th>
                <td class="cfg-value">
                  <el-form-item prop="modelIdList">
                    <div class="site-model-selected">
                      <div class="site-model-toolbar">
                        <span class="site-model-count">已选 {{ selectedModels.length }} 个模块</span>
                        <el-button type="primary" plain icon="Plus" size="small" @click="openModelDialog">选择模块</el-button>
                      </div>
                      <el-table v-if="selectedModels.length" :data="selectedModels" size="small" border max-height="200">
                        <el-table-column label="模块名称" prop="moduleName" min-width="140" show-overflow-tooltip />
                        <el-table-column label="表名" prop="tableName" min-width="160" show-overflow-tooltip />
                        <el-table-column label="类型" width="100" align="center">
                          <template #default="m">
                            <el-tag size="small" :type="m.row.tableCategory === 'system' ? 'info' : 'primary'">
                              {{ m.row.tableCategory === 'system' ? '系统模块' : '业务模块' }}
                            </el-tag>
                          </template>
                        </el-table-column>
                      </el-table>
                      <div v-else class="site-model-empty">暂未选择模块，点击「选择模块」添加</div>
                    </div>
                    <div class="form-tip">仅列出业务表包含 unit_id 字段、可按单位过滤数据的模块；选择 lc_nrfb（内容发布）后首页资讯可点击查看详情</div>
                  </el-form-item>
                </td>
              </tr>
              <tr>
                <th class="cfg-label">状态</th>
                <td class="cfg-value">
                  <el-form-item prop="status">
                    <el-radio-group v-model="form.status">
                      <el-radio value="0">正常</el-radio>
                      <el-radio value="1">停用</el-radio>
                    </el-radio-group>
                  </el-form-item>
                </td>
              </tr>
              <tr>
                <th class="cfg-label">备注</th>
                <td class="cfg-value">
                  <el-form-item prop="remark">
                    <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="请输入内容"
                      maxlength="500" />
                  </el-form-item>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 站点模块选择对话框：左侧可选模块，右侧已选模块 -->
    <el-dialog title="选择站点模块" v-model="modelDialogOpen" width="920px" append-to-body>
      <el-row :gutter="12">
        <el-col :span="14">
          <div class="site-model-panel-title">可选模块</div>
          <el-input v-model="modelKeyword" placeholder="搜索模块名称 / 表名" clearable prefix-icon="Search"
            class="site-model-search" />
          <el-table :data="filteredModelOptions" size="small" border height="380">
            <el-table-column label="模块名称" prop="moduleName" min-width="130" show-overflow-tooltip />
            <el-table-column label="表名" prop="tableName" min-width="150" show-overflow-tooltip />
            <el-table-column label="类型" width="96" align="center">
              <template #default="m">
                <el-tag size="small" :type="m.row.tableCategory === 'system' ? 'info' : 'primary'">
                  {{ m.row.tableCategory === 'system' ? '系统模块' : '业务模块' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="70" align="center">
              <template #default="m">
                <el-button link type="primary" :disabled="isModelChecked(m.row)" @click="addModel(m.row)">添加</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-col>
        <el-col :span="10">
          <div class="site-model-panel-title">已选模块（{{ dialogSelectedModels.length }}）</div>
          <el-table :data="dialogSelectedModels" size="small" border height="420">
            <el-table-column label="模块名称" prop="moduleName" min-width="110" show-overflow-tooltip />
            <el-table-column label="表名" prop="tableName" min-width="130" show-overflow-tooltip />
            <el-table-column label="操作" width="60" align="center">
              <template #default="m">
                <el-button link type="danger" @click="removeModel(m.row)">移除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-col>
      </el-row>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="confirmModelDialog">确 定</el-button>
          <el-button @click="modelDialogOpen = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="Site">
import { listSite, listSiteModelOptions, getSite, addSite, updateSite, delSite, generateSite } from '@/api/lowCode/site'
import { listDeptTree } from '@/api/system/dept'
import { ElLoading } from 'element-plus'

const { proxy } = getCurrentInstance()

const siteList = ref([])
const deptOptions = ref([])
const modelOptions = ref([])
const open = ref(false)
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const single = ref(true)
const multiple = ref(true)
const total = ref(0)
const title = ref('')
const generatingId = ref(null)

/** 主题色预设（常用站点主色） */
const THEME_PRESETS = ['#1677ff', '#0b4ea2', '#0f766e', '#9a3412', '#6b21a8', '#166534', '#831843', '#dc2626']

const data = reactive({
  form: {},
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    siteName: undefined,
    siteCode: undefined,
    status: undefined
  },
  rules: {
    siteName: [{ required: true, message: '站点名称不能为空', trigger: 'blur' }],
    siteCode: [
      { required: true, message: '站点编码不能为空', trigger: 'blur' },
      { pattern: /^[a-z][a-z0-9_]{1,20}$/, message: '小写字母开头，仅含字母/数字/下划线，长度 2-21 位', trigger: 'blur' }
    ],
    themeColor: [
      { pattern: /^#([0-9a-fA-F]{3}|[0-9a-fA-F]{6})$/, message: '请输入十六进制颜色，如 #1677ff', trigger: 'change' }
    ],
    unitId: [{ required: true, message: '请选择所属单位', trigger: 'change' }],
    modelIdList: [{ required: true, type: 'array', min: 1, message: '请至少选择一个模块', trigger: 'change' }]
  }
})

const { queryParams, form, rules } = toRefs(data)

/** 模块ID -> 模块信息映射（表格展示用） */
const moduleMap = computed(() => {
  const map = {}
  modelOptions.value.forEach(m => { map[String(m.id)] = m })
  return map
})

/** 站点已选模块列表 */
function rowModules(row) {
  if (!row || !row.modelIds) return []
  return String(row.modelIds).split(',').filter(Boolean)
    .map(id => moduleMap.value[id]).filter(Boolean)
}

/** 主表单已选模块列表（只读展示） */
const selectedModels = computed(() => rowModules({ modelIds: (form.value.modelIdList || []).join(',') }))

/** 模块选择弹窗搜索关键词 */
const modelKeyword = ref('')
const modelDialogOpen = ref(false)
const dialogModelIds = ref([])

/** 弹窗右侧已选模块 */
const dialogSelectedModels = computed(() => dialogModelIds.value.map(id => moduleMap.value[id]).filter(Boolean))

/** 弹窗左侧过滤后的可选模块 */
const filteredModelOptions = computed(() => {
  const kw = modelKeyword.value.trim().toLowerCase()
  if (!kw) return modelOptions.value
  return modelOptions.value.filter(m =>
    `${m.moduleName || ''}${m.tableName || ''}${m.tableComment || ''}`.toLowerCase().includes(kw))
})

/** 模块是否已选中（弹窗内） */
function isModelChecked(row) {
  return dialogModelIds.value.includes(String(row.id))
}

/** 打开模块选择弹窗 */
function openModelDialog() {
  dialogModelIds.value = [...(form.value.modelIdList || [])]
  modelKeyword.value = ''
  modelDialogOpen.value = true
}

/** 添加模块到已选 */
function addModel(row) {
  const id = String(row.id)
  if (!dialogModelIds.value.includes(id)) {
    dialogModelIds.value = [...dialogModelIds.value, id]
  }
}

/** 从已选移除模块 */
function removeModel(row) {
  dialogModelIds.value = dialogModelIds.value.filter(id => id !== String(row.id))
}

/** 确认模块选择 */
function confirmModelDialog() {
  form.value.modelIdList = [...dialogModelIds.value]
  proxy.$refs['siteRef']?.validateField('modelIdList', () => { })
  modelDialogOpen.value = false
}

/** 查询站点列表 */
function getList() {
  loading.value = true
  listSite(queryParams.value).then(response => {
    siteList.value = response.rows
    total.value = response.total
    loading.value = false
  }).catch(() => {
    loading.value = false
  })
}

/** 加载单位树与模块选项 */
function loadOptions() {
  listDeptTree({}).then(response => {
    deptOptions.value = response.data || []
  })
  listSiteModelOptions().then(response => {
    modelOptions.value = response.data || []
  })
}

/** 取消按钮 */
function cancel() {
  open.value = false
  reset()
}

/** 表单重置 */
function reset() {
  modelKeyword.value = ''
  dialogModelIds.value = []
  modelDialogOpen.value = false
  form.value = {
    id: undefined,
    siteName: undefined,
    siteCode: undefined,
    displayName: undefined,
    siteIcon: undefined,
    themeColor: '#1677ff',
    slogan: undefined,
    bannerImage: undefined,
    unitId: undefined,
    modelIdList: [],
    status: '0',
    remark: undefined,
    genStatus: '0'
  }
  proxy.resetForm('siteRef')
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  proxy.resetForm('queryRef')
  handleQuery()
}

/** 多选框选中数据 */
function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id)
  single.value = selection.length != 1
  multiple.value = !selection.length
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  open.value = true
  title.value = '添加站点'
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  const id = row.id || ids.value[0]
  getSite(id).then(response => {
    const site = response.data || {}
    form.value = {
      ...site,
      modelIdList: site.modelIds ? String(site.modelIds).split(',').filter(Boolean) : []
    }
    open.value = true
    title.value = '修改站点'
  })
}

/** 提交按钮 */
function submitForm() {
  proxy.$refs['siteRef'].validate(valid => {
    if (!valid) return
    const payload = {
      ...form.value,
      modelIds: (form.value.modelIdList || []).join(',')
    }
    delete payload.modelIdList
    const request = payload.id != null ? updateSite(payload) : addSite(payload)
    request.then(() => {
      proxy.$modal.msgSuccess(payload.id != null ? '修改成功' : '新增成功')
      // 已生成过页面的站点：展示配置（主题色/图标/标语/横幅等）固化在页面源码中，需重新生成才会生效
      if (payload.id != null && form.value.genStatus === '1') {
        proxy.$modal.msgWarning('展示配置已保存，需重新「一键生成」后才会在站点页面生效')
      }
      open.value = false
      getList()
    })
  })
}

/** 删除按钮操作 */
function handleDelete(row) {
  const deleteIds = row.id || ids.value
  proxy.$modal.confirm('是否确认删除所选站点数据？').then(function () {
    return delSite(deleteIds)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess('删除成功')
  }).catch(() => { })
}

/** 一键生成：生成站点头部/底部/首页及各模块列表页、查看页，并逐页编译发布 */
function handleGenerate(row) {
  if (generatingId.value) return
  proxy.$modal.confirm(`确认对站点「${row.siteName}」执行一键生成？将生成站点头部、底部、首页及各模块列表页/查看页，并逐页编译发布，预计耗时 1-3 分钟。`).then(() => {
    generatingId.value = row.id
    const loadingInstance = ElLoading.service({
      lock: true,
      text: '正在生成站点页面并编译发布，预计 1-3 分钟，请勿关闭当前页面...',
      background: 'rgba(0, 0, 0, 0.6)'
    })
    generateSite(row.id).then(response => {
      const data = (response && response.data) || {}
      proxy.$modal.msgSuccess(`生成成功：共 ${data.pageCount || 0} 个页面`)
      getList()
    }).finally(() => {
      loadingInstance.close()
      generatingId.value = null
    })
  }).catch(() => { })
}

/** 预览：新窗口打开站点首页 */
function handlePreview(row) {
  const appId = sessionStorage.getItem('App-Id')
  const prefix = appId ? '/app/' + appId : ''
  const url = window.location.origin + prefix + '/portal/site/' + row.siteCode
  window.open(url, '_blank')
}

loadOptions()
getList()
</script>

<style scoped>
.form-tip {
  margin-top: 4px;
  color: #8a94a6;
  font-size: 12px;
  line-height: 18px;
}

/* 站点配置表格：label 单元格带背景色，分组行分隔 */
.cfg-scroll {
  max-height: 62vh;
  overflow-y: auto;
  padding-right: 4px;
}

.cfg-table {
  width: 100%;
  border-collapse: collapse;
  border: 1px solid #ebeef5;
}

.cfg-table th,
.cfg-table td {
  border-bottom: 1px solid #ebeef5;
}

.cfg-table tbody tr:last-child th,
.cfg-table tbody tr:last-child td {
  border-bottom: none;
}

.cfg-group th {
  padding: 10px 14px;
  background: #e9eef5;
  color: #303133;
  font-size: 13px;
  font-weight: 600;
  text-align: left;
}

.cfg-label {
  padding: 10px 16px 0 14px;
  background: #f5f7fa;
  color: #606266;
  font-size: 13px;
  font-weight: 500;
  text-align: right;
  vertical-align: top;
  white-space: nowrap;
}

.cfg-required {
  color: #f56c6c;
  margin-right: 4px;
}

.cfg-value {
  padding: 6px 16px 0;
  vertical-align: top;
}

.cfg-color-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.cfg-color-value {
  color: #606266;
  font-size: 13px;
  font-family: Consolas, Monaco, monospace;
}

.cfg-upload :deep(.el-upload--picture-card),
.cfg-upload :deep(.el-upload-list--picture-card .el-upload-list__item) {
  width: 96px;
  height: 96px;
}

.site-model-selected {
  width: 100%;
}

.site-model-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 6px;
}

.site-model-count {
  color: #606266;
  font-size: 12px;
}

.site-model-empty {
  padding: 16px;
  text-align: center;
  color: #909399;
  font-size: 12px;
  border: 1px dashed var(--el-border-color);
  border-radius: 4px;
}

.site-model-panel-title {
  margin-bottom: 8px;
  font-size: 13px;
  font-weight: 600;
  color: #303133;
}

.site-model-search {
  margin-bottom: 8px;
}
</style>
