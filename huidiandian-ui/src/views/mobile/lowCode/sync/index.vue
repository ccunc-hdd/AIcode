<template>
  <div class="sync-page">
    <mobile-page-header title="数据同步">
      <template #right>
        <div class="header-actions">
          <span v-hasPermi="['lowCode:sync:add']" class="header-action" @click="handleAdd">
            <van-icon name="plus" size="18" />
          </span>
        </div>
      </template>
    </mobile-page-header>

    <div class="page-body">
      <van-search v-model="queryParams.syncName" placeholder="搜索同步名称" shape="round" @search="handleQuery"
        @clear="handleQuery" />

      <!-- 源类型筛选 -->
      <div class="filter-row">
        <span class="filter-label">源类型</span>
        <div class="filter-chips">
          <span class="chip" :class="{ active: queryParams.sourceType === undefined }"
            @click="setSourceType(undefined)">全部</span>
          <span v-for="item in sourceTypeOptions" :key="item.value" class="chip"
            :class="{ active: queryParams.sourceType === item.value }"
            @click="setSourceType(item.value)">{{ item.text }}</span>
        </div>
      </div>

      <!-- 状态筛选 -->
      <div class="filter-row">
        <span class="filter-label">状态</span>
        <div class="filter-chips">
          <span class="chip" :class="{ active: queryParams.status === undefined }"
            @click="setStatus(undefined)">全部</span>
          <span v-for="item in statusOptions" :key="item.value" class="chip"
            :class="{ active: queryParams.status === item.value }" @click="setStatus(item.value)">{{ item.text }}</span>
        </div>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="sync-list">
          <div v-for="item in configList" :key="item.id" class="sync-card">
            <div class="card-head">
              <span class="sync-name">{{ item.syncName }}</span>
              <van-tag :type="item.status === '0' ? 'success' : 'danger'">
                {{ item.status === '0' ? '正常' : '停用' }}
              </van-tag>
            </div>

            <div class="card-meta">
              <van-tag plain :type="item.sourceType === 'database' ? 'primary' : 'success'">
                {{ item.sourceType === 'database' ? '数据库' : 'API' }}
              </van-tag>
              <span class="meta-item"><van-icon name="idcard" /> {{ item.id }}</span>
            </div>

            <div class="card-row">
              <span class="row-label">目标表</span>
              <span class="row-value">{{ item.targetTable || '-' }}</span>
            </div>
            <div class="card-row">
              <span class="row-label">Cron表达式</span>
              <span class="row-value">{{ item.cronExpression || '-' }}</span>
            </div>
            <div class="card-row">
              <span class="row-label">创建时间</span>
              <span class="row-value">{{ item.createTime || '-' }}</span>
            </div>

            <div class="card-actions">
              <van-button v-hasPermi="['lowCode:sync:edit']" class="card-btn" size="small" round plain type="primary"
                @click="handleUpdate(item)">修改</van-button>
              <van-button v-hasPermi="['lowCode:sync:execute']" class="card-btn" size="small" round plain type="primary"
                @click="handleExecute(item)">执行同步</van-button>
              <van-button v-hasPermi="['lowCode:sync:remove']" class="card-btn" size="small" round plain type="danger"
                @click="handleDelete(item)">删除</van-button>
              <van-popover v-if="getMoreActions().length" :show="moreCardId === item.id" :actions="getMoreActions()"
                placement="top-end" @update:show="(v) => (moreCardId = v ? item.id : null)"
                @select="(action) => handleMoreSelect(action, item)">
                <template #reference>
                  <van-button class="card-btn" size="small" round plain type="primary">
                    更多操作<van-icon name="arrow-down" size="12" />
                  </van-button>
                </template>
              </van-popover>
            </div>
          </div>

          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && configList.length === 0" description="暂无数据同步配置" />
          <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
          <div v-if="!hasMore && !loading && configList.length > 0" class="list-end">共 {{ total }} 条数据</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 添加 / 修改数据同步配置 -->
    <van-popup v-model:show="open" position="bottom" round :style="popupStyle('form', '92%')" @closed="onFormClosed">
      <div class="form-panel">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'form')" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">{{ title }}</h3>
          <span class="panel-action" @click="open = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <van-form ref="syncFormRef" class="sync-form" :scroll-to-error="false">
            <div class="section-title">基础信息</div>
            <van-cell-group :border="false">
              <van-field v-model="form.syncName" label="同步名称" placeholder="请输入同步名称" required
                :rules="[{ required: true, message: '同步名称不能为空' }]" />
              <van-field :model-value="optionLabel(sourceTypeOptions, form.sourceType)" label="源类型"
                placeholder="请选择源类型" readonly is-link required
                :rules="[{ required: true, message: '源类型不能为空' }]" @click="openPicker('sourceType')" />
            </van-cell-group>

            <div class="section-title">目标配置</div>
            <van-cell-group :border="false">
              <van-field v-model="form.targetTable" label="目标表" placeholder="请选择或输入模型表" required
                :rules="[{ required: true, message: '目标表不能为空' }]" @blur="fetchTargetColumns()">
                <template #button>
                  <van-button class="pick-btn" size="small" round plain type="primary"
                    @click="handleTableSelectOpen">选择</van-button>
                </template>
              </van-field>
              <van-field :model-value="optionLabel(strategyOptions, form.syncStrategy)" label="同步策略"
                placeholder="请选择策略" readonly is-link @click="openPicker('syncStrategy')" />
            </van-cell-group>

            <van-collapse v-model="activePanels" class="form-collapse">
              <van-collapse-item title="源配置" name="source">
                <template v-if="form.sourceType === 'api'">
                  <van-field v-model="apiConfig.url" label="请求地址" placeholder="http://api.example.com/data" />
                  <van-field :model-value="apiConfig.method" label="请求方式" readonly is-link
                    @click="openPicker('apiMethod')" />
                  <van-field v-model="apiConfig.dataPath" label="数据路径" placeholder="响应中数据的路径，如: data.list" />
                  <van-field v-model="apiConfig.headers" type="textarea" rows="2" autosize label="请求头 (JSON)"
                    placeholder='{"Authorization": "Bearer token"}' />
                  <div class="section-action">
                    <van-button class="section-btn" round block plain type="primary" :loading="fieldLoading"
                      @click="handleFetchSourceFields">抓取 API 字段</van-button>
                  </div>
                </template>
                <template v-else>
                  <van-field :model-value="optionLabel(dbTypeOptions, dbConfig.dbType)" label="数据库类型" readonly is-link
                    @click="openPicker('dbType')" />
                  <van-field v-model="dbConfig.sourceTable" label="源表名" placeholder="请输入源数据库表名" />
                  <van-field v-model="dbConfig.url" label="连接串" placeholder="jdbc:mysql://localhost:3306/db_name" />
                  <van-field v-model="dbConfig.username" label="用户名" placeholder="请输入用户名" />
                  <van-field v-model="dbConfig.password" type="password" label="密码" placeholder="请输入密码" />
                  <div class="section-action">
                    <van-button class="section-btn" round block plain type="primary" :loading="fieldLoading"
                      @click="handleFetchSourceFields">抓取数据库字段</van-button>
                  </div>
                </template>
              </van-collapse-item>

              <van-collapse-item :title="'字段映射（' + fieldMappings.length + '）'" name="mapping">
                <div v-if="fieldMappings.length === 0" class="mapping-empty">
                  暂无字段映射，可先选择目标表获取目标字段
                </div>
                <div v-for="(mapping, index) in fieldMappings" :key="index" class="mapping-card">
                  <div class="mapping-head">
                    <span class="mapping-index">映射 {{ index + 1 }}</span>
                    <span class="mapping-del" @click="removeMapping(index)">
                      <van-icon name="delete-o" /> 删除
                    </span>
                  </div>
                  <van-field v-model="mapping.source" label="源字段" placeholder="API键名或DB列名" />
                  <van-field v-model="mapping.target" label="目标表字段" placeholder="选择或输入">
                    <template #button>
                      <van-button class="pick-btn" size="small" round plain type="primary"
                        @click="openColumnPicker(index)">选择</van-button>
                    </template>
                  </van-field>
                </div>
                <div class="section-action">
                  <van-button class="section-btn" round block plain type="primary" @click="addMapping">添加映射</van-button>
                </div>
              </van-collapse-item>

              <van-collapse-item title="调度与备注" name="schedule">
                <van-field v-model="form.cronExpression" label="Cron表达式" placeholder="0 0/5 * * * ? (每5分钟一次)" />
                <van-field label="状态">
                  <template #input>
                    <van-radio-group v-model="form.status" direction="horizontal" class="radio-group">
                      <van-radio name="0">正常</van-radio>
                      <van-radio name="1">停用</van-radio>
                    </van-radio-group>
                  </template>
                </van-field>
                <van-field v-model="form.remark" type="textarea" rows="2" autosize label="备注" placeholder="请输入备注" />
              </van-collapse-item>
            </van-collapse>
          </van-form>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="open = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="saving" @click="submitForm">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 同步日志 -->
    <van-popup v-model:show="logOpen" position="bottom" round :style="popupStyle('log', '85%')" @closed="onLogClosed">
      <div class="log-panel">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'log')" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">同步日志</h3>
          <span class="panel-action" @click="logOpen = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div v-if="logConfigName" class="log-subtitle">同步任务：{{ logConfigName }}</div>

        <div class="panel-body">
          <div v-for="log in logList" :key="log.id" class="log-card">
            <div class="log-head">
              <span class="log-time">{{ log.createTime || '-' }}</span>
              <van-tag :type="log.status === '0' ? 'success' : 'danger'">
                {{ log.status === '0' ? '成功' : '失败' }}
              </van-tag>
            </div>
            <div class="log-meta">
              <span class="meta-item">数量 {{ log.syncCount === null || log.syncCount === undefined ? '-' : log.syncCount }}</span>
              <span class="meta-item">耗时 {{ log.costTime === null || log.costTime === undefined ? '-' : log.costTime }} ms</span>
            </div>
            <div v-if="log.errorMessage" class="log-error">{{ log.errorMessage }}</div>
            <div class="log-actions">
              <van-button v-hasPermi="['lowCode:sync:log:remove']" class="log-btn" size="small" round plain type="danger"
                @click="handleDeleteLog(log)">删除日志</van-button>
            </div>
          </div>

          <van-loading v-if="logLoading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!logLoading && logList.length === 0" description="暂无同步日志" />
          <div v-if="logHasMore && !logLoading" class="load-more" @click="loadMoreLog">加载更多</div>
          <div v-if="!logHasMore && !logLoading && logList.length > 0" class="list-end">共 {{ logTotal }} 条日志</div>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="logOpen = false">关闭</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 选择模型表 -->
    <van-popup v-model:show="tableSelectOpen" position="bottom" round :style="popupStyle('table', '85%')">
      <div class="table-panel">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'table')" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">选择模型表</h3>
          <span class="panel-action" @click="tableSelectOpen = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="table-search">
          <van-search v-model="tableQueryParams.tableName" placeholder="搜索表名称" shape="round" @search="handleTableQuery"
            @clear="handleTableQuery" />
          <div class="table-search-row">
            <van-field v-model="tableQueryParams.tableComment" class="table-comment-field" placeholder="按表描述筛选" />
            <van-button class="table-search-btn" size="small" round type="primary"
              @click="handleTableQuery">查询</van-button>
          </div>
        </div>

        <div class="panel-body">
          <div v-for="row in tableList" :key="row.tableName" class="table-card" @click="handleTableSelect(row)">
            <div class="table-head">
              <span class="table-name">{{ row.tableName }}</span>
              <van-icon name="arrow" class="table-arrow" />
            </div>
            <div class="table-desc">{{ row.tableComment || '无描述' }}</div>
            <div class="table-meta">
              <span class="meta-item">模块 {{ row.moduleName || '-' }}</span>
              <span class="meta-item">实体类 {{ row.className || '-' }}</span>
            </div>
          </div>

          <van-loading v-if="tableLoading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!tableLoading && tableList.length === 0" description="暂无模型表" />
          <div v-if="tableHasMore && !tableLoading" class="load-more" @click="loadMoreTable">加载更多</div>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="tableSelectOpen = false">关闭</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 选项选择 -->
    <van-popup v-model:show="pickerVisible" position="bottom" round>
      <van-picker :title="pickerTitle" :columns="pickerColumns" :model-value="pickerValue"
        @confirm="handlePickerConfirm" @cancel="pickerVisible = false" />
    </van-popup>
  </div>
</template>

<script setup name="MobileSync">
import { ref, reactive, computed, onMounted } from 'vue'
import { showToast, showSuccessToast, showConfirmDialog } from 'vant'
import {
  listConfig, getConfig, delConfig, addConfig, updateConfig,
  executeSync, listLog, getColumns, fetchSourceFields, delLog
} from '@/api/lowCode/sync'
import { listModelTable } from '@/api/lowCode/model'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'
import { checkPermi } from '@/utils/permission'

const sourceTypeOptions = [
  { text: '数据库', value: 'database' },
  { text: 'API', value: 'api' }
]
const statusOptions = [
  { text: '正常', value: '0' },
  { text: '停用', value: '1' }
]
const strategyOptions = [
  { text: '追加写入 (Insert)', value: 'insert' },
  { text: '覆盖/更新 (Upsert)', value: 'upsert' }
]
const apiMethodOptions = [
  { text: 'GET', value: 'GET' },
  { text: 'POST', value: 'POST' }
]
const dbTypeOptions = [
  { text: 'MySQL', value: 'mysql' },
  { text: 'PostgreSQL', value: 'postgresql' },
  { text: 'Oracle', value: 'oracle' }
]

const configList = ref([])
const total = ref(0)
const loading = ref(true)
const refreshing = ref(false)
const pageSize = 10

const queryParams = reactive({
  pageNum: 1,
  pageSize,
  syncName: undefined,
  sourceType: undefined,
  status: undefined
})

const hasMore = computed(() => configList.value.length < total.value)

// 当前展开「更多操作」下拉的配置 id（同时只展开一个）
const moreCardId = ref(null)

// 配置表单
const open = ref(false)
const title = ref('')
const saving = ref(false)
const submitted = ref(false)
const syncFormRef = ref(null)
const form = ref({})
const activePanels = ref(['source'])
const fieldLoading = ref(false)

// API / DB 源配置子表单及映射
const apiConfig = ref({ url: '', method: 'GET', headers: '', dataPath: 'data' })
const dbConfig = ref({ dbType: 'mysql', url: '', username: '', password: '', sourceTable: '' })
const fieldMappings = ref([])
const targetColumns = ref([])

// 同步日志
const logOpen = ref(false)
const logLoading = ref(true)
const logList = ref([])
const logTotal = ref(0)
const logConfigName = ref('')
const logQueryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  configId: undefined
})
const logHasMore = computed(() => logList.value.length < logTotal.value)

// 模型表选择
const tableSelectOpen = ref(false)
const tableLoading = ref(false)
const tableList = ref([])
const tableTotal = ref(0)
const tableQueryParams = reactive({
  page: 1,
  size: 10,
  tableName: undefined,
  tableComment: undefined
})
const tableHasMore = computed(() => tableList.value.length < tableTotal.value)

// 选项选择器
const pickerVisible = ref(false)
const pickerTitle = ref('')
const pickerType = ref('')
const pickerColumns = ref([])
const pickerValue = ref([])
const activeMappingIndex = ref(-1)

const pickerTitles = {
  sourceType: '选择源类型',
  syncStrategy: '选择同步策略',
  apiMethod: '选择请求方式',
  dbType: '选择数据库类型',
  targetColumn: '选择目标表字段'
}

/** 选项文案 */
function optionLabel(options, value) {
  const item = options.find(option => option.value === value)
  return item ? item.text : ''
}

/** 查询数据同步配置列表 */
function getList(reset = false) {
  if (reset) {
    queryParams.pageNum = 1
  }
  loading.value = true
  listConfig(queryParams).then(res => {
    const data = res.data || {}
    const rows = data.list || []
    total.value = data.total || 0
    configList.value = queryParams.pageNum === 1 ? rows : [...configList.value, ...rows]
    loading.value = false
    refreshing.value = false
  }).catch(() => {
    loading.value = false
    refreshing.value = false
  })
}

/** 搜索按钮操作 */
function handleQuery() {
  getList(true)
}

/** 源类型筛选 */
function setSourceType(sourceType) {
  queryParams.sourceType = sourceType
  getList(true)
}

/** 状态筛选 */
function setStatus(status) {
  queryParams.status = status
  getList(true)
}

function loadMore() {
  queryParams.pageNum++
  getList()
}

function onRefresh() {
  refreshing.value = true
  getList(true)
}

/** 表单重置 */
function reset() {
  form.value = {
    id: undefined,
    syncName: undefined,
    sourceType: 'api',
    sourceConfig: undefined,
    targetTable: undefined,
    fieldMapping: undefined,
    syncStrategy: 'upsert',
    cronExpression: undefined,
    status: '0',
    remark: undefined
  }
  apiConfig.value = { url: '', method: 'GET', headers: '', dataPath: 'data' }
  dbConfig.value = { dbType: 'mysql', url: '', username: '', password: '', sourceTable: '' }
  fieldMappings.value = []
  targetColumns.value = []
  activePanels.value = ['source']
  syncFormRef.value && syncFormRef.value.resetValidation()
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  title.value = '添加数据同步配置'
  open.value = true
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  getConfig(row.id).then(res => {
    form.value = res.data || {}

    // 解析源配置
    if (form.value.sourceConfig) {
      try {
        const config = JSON.parse(form.value.sourceConfig)
        if (form.value.sourceType === 'api') {
          apiConfig.value = { ...apiConfig.value, ...config }
        } else {
          dbConfig.value = { ...dbConfig.value, ...config }
        }
      } catch (e) {
        // 源配置格式异常时保留子表单默认值
      }
    }

    // 解析字段映射
    if (form.value.fieldMapping) {
      try {
        fieldMappings.value = JSON.parse(form.value.fieldMapping) || []
      } catch (e) {
        fieldMappings.value = []
      }
    }

    title.value = '修改数据同步配置'
    open.value = true
    fetchTargetColumns()
  }).catch(() => {
    showToast('同步配置加载失败')
  })
}

/** 表单弹层关闭后刷新列表 */
function onFormClosed() {
  if (submitted.value) {
    submitted.value = false
    getList(true)
  } else {
    getList()
  }
}

/** 提交按钮 */
function submitForm() {
  syncFormRef.value.validate().then(() => {
    // 序列化配置
    if (form.value.sourceType === 'api') {
      form.value.sourceConfig = JSON.stringify(apiConfig.value)
    } else {
      form.value.sourceConfig = JSON.stringify(dbConfig.value)
    }
    form.value.fieldMapping = JSON.stringify(fieldMappings.value)

    saving.value = true
    const isUpdate = form.value.id != undefined
    const request = isUpdate ? updateConfig(form.value) : addConfig(form.value)
    request.then(() => {
      showSuccessToast(isUpdate ? '修改成功' : '新增成功')
      submitted.value = true
      saving.value = false
      open.value = false
    }).catch(() => {
      saving.value = false
    })
  }).catch(() => {
    showToast('请完善必填信息')
  })
}

/** 增加字段映射 */
function addMapping() {
  fieldMappings.value.push({
    source: '',
    target: '',
    title: ''
  })
}

/** 移除字段映射 */
function removeMapping(index) {
  fieldMappings.value.splice(index, 1)
}

/** 获取目标表列信息 */
function fetchTargetColumns(autoFill = false) {
  if (!form.value.targetTable) return
  getColumns(form.value.targetTable).then(res => {
    targetColumns.value = res.data || []
    // 自动填充映射表格：根据目标表的列生成初始行
    if (autoFill && fieldMappings.value.length === 0) {
      fieldMappings.value = targetColumns.value.map(col => ({
        source: col.columnName || '',
        target: col.columnName,
        title: col.columnName
      }))
    }
  }).catch(() => {
    targetColumns.value = []
  })
}

/** 抓取源字段并自动填充映射 */
function handleFetchSourceFields() {
  if (form.value.sourceType === 'api' && !apiConfig.value.url) {
    showToast('请先输入 API 请求地址')
    return
  }
  const payload = {
    sourceType: form.value.sourceType,
    sourceConfig: form.value.sourceType === 'api' ? JSON.stringify(apiConfig.value) : JSON.stringify(dbConfig.value)
  }

  fieldLoading.value = true
  fetchSourceFields(payload).then(res => {
    const keys = res.data
    if (keys && keys.length > 0) {
      keys.forEach(key => {
        // 检查是否已存在
        const exists = fieldMappings.value.some(mapping => mapping.source === key)
        if (!exists) {
          fieldMappings.value.push({
            source: key,
            target: '',
            title: key
          })
        }
      })
      if (!activePanels.value.includes('mapping')) {
        activePanels.value = [...activePanels.value, 'mapping']
      }
      showSuccessToast('抓取成功，已追加至映射列表')
    } else {
      showToast('未能从源响应中识别到字段')
    }
  }).catch(() => {}).finally(() => {
    fieldLoading.value = false
  })
}

/** 打开选项选择器 */
function openPicker(type) {
  let options = []
  let current = ''
  if (type === 'sourceType') {
    options = sourceTypeOptions
    current = form.value.sourceType
  } else if (type === 'syncStrategy') {
    options = strategyOptions
    current = form.value.syncStrategy
  } else if (type === 'apiMethod') {
    options = apiMethodOptions
    current = apiConfig.value.method
  } else if (type === 'dbType') {
    options = dbTypeOptions
    current = dbConfig.value.dbType
  }
  pickerType.value = type
  activeMappingIndex.value = -1
  pickerColumns.value = options
  pickerTitle.value = pickerTitles[type]
  const matched = options.some(option => option.value === current)
  pickerValue.value = [matched ? current : (options[0] ? options[0].value : '')]
  pickerVisible.value = true
}

/** 打开目标表字段选择器 */
function openColumnPicker(index) {
  if (targetColumns.value.length === 0) {
    showToast('请先选择目标表并获取列信息')
    return
  }
  pickerType.value = 'targetColumn'
  activeMappingIndex.value = index
  pickerColumns.value = targetColumns.value.map(col => ({
    text: col.columnName + (col.dataType ? ' · ' + col.dataType : ''),
    value: col.columnName
  }))
  pickerTitle.value = pickerTitles.targetColumn
  const current = fieldMappings.value[index] ? fieldMappings.value[index].target : ''
  const matched = pickerColumns.value.some(option => option.value === current)
  pickerValue.value = [matched ? current : pickerColumns.value[0].value]
  pickerVisible.value = true
}

/** 选项确认 */
function handlePickerConfirm({ selectedOptions }) {
  const value = selectedOptions[0] ? selectedOptions[0].value : ''
  if (pickerType.value === 'sourceType') {
    form.value.sourceType = value
  } else if (pickerType.value === 'syncStrategy') {
    form.value.syncStrategy = value
  } else if (pickerType.value === 'apiMethod') {
    apiConfig.value.method = value
  } else if (pickerType.value === 'dbType') {
    dbConfig.value.dbType = value
  } else if (pickerType.value === 'targetColumn' && fieldMappings.value[activeMappingIndex.value]) {
    fieldMappings.value[activeMappingIndex.value].target = value
  }
  pickerVisible.value = false
}

/** 查询模型表列表 */
function getTableList(reset = false) {
  if (reset) {
    tableQueryParams.page = 1
  }
  tableLoading.value = true
  listModelTable(tableQueryParams).then(response => {
    const data = response.data || {}
    const rows = data.records || []
    tableTotal.value = data.total || 0
    tableList.value = tableQueryParams.page === 1 ? rows : [...tableList.value, ...rows]
    tableLoading.value = false
  }).catch(() => {
    tableLoading.value = false
  })
}

/** 搜索模型表 */
function handleTableQuery() {
  tableQueryParams.page = 1
  getTableList()
}

/** 开启模型表选择弹窗 */
function handleTableSelectOpen() {
  tableQueryParams.page = 1
  tableSelectOpen.value = true
  getTableList()
}

function loadMoreTable() {
  tableQueryParams.page++
  getTableList()
}

/** 选中模型表 */
function handleTableSelect(row) {
  form.value.targetTable = row.tableName
  tableSelectOpen.value = false
  // 选择新表时清空旧映射，并触发自动填充
  fieldMappings.value = []
  fetchTargetColumns(true)
}

/** 执行同步按钮操作 */
function handleExecute(row) {
  showConfirmDialog({
    title: '执行确认',
    message: '是否确认立刻执行同步任务"' + row.syncName + '"？'
  }).then(() => {
    return executeSync(row.id)
  }).then(() => {
    showSuccessToast('指令已发送，请查看日志')
  }).catch(() => {})
}

/** 删除按钮操作 */
function handleDelete(row) {
  showConfirmDialog({
    title: '删除确认',
    message: '是否确认删除数据同步配置编号为"' + row.id + '"的数据项？'
  }).then(() => {
    return delConfig(row.id)
  }).then(() => {
    showSuccessToast('删除成功')
    getList(true)
  }).catch(() => {})
}

/**
 * 「更多操作」下拉项：按权限码生成，权限码与 PC 版逐字一致
 * popover 选项为数据驱动，无法使用 v-hasPermi，故用 checkPermi 过滤
 */
function getMoreActions() {
  const actions = []
  if (checkPermi(['lowCode:sync:log:list'])) {
    actions.push({ text: '查看日志', key: 'log' })
  }
  return actions
}

/** 「更多操作」选中处理 */
function handleMoreSelect(action, row) {
  moreCardId.value = null
  const handlers = {
    log: handleLog
  }
  const handler = handlers[action.key]
  if (typeof handler === 'function') {
    handler(row)
  }
}

/** 日志按钮操作 */
function handleLog(row) {
  logConfigName.value = row.syncName || ''
  logList.value = []
  logTotal.value = 0
  logQueryParams.configId = row.id
  logQueryParams.pageNum = 1
  logOpen.value = true
  getLogList()
}

/** 查询日志列表 */
function getLogList(reset = false) {
  if (reset) {
    logQueryParams.pageNum = 1
  }
  logLoading.value = true
  listLog(logQueryParams).then(response => {
    const data = response.data || {}
    const rows = data.list || []
    logTotal.value = data.total || 0
    logList.value = logQueryParams.pageNum === 1 ? rows : [...logList.value, ...rows]
    logLoading.value = false
  }).catch(() => {
    logLoading.value = false
  })
}

function loadMoreLog() {
  logQueryParams.pageNum++
  getLogList()
}

/** 日志弹层关闭后刷新列表 */
function onLogClosed() {
  getList()
}

/** 删除日志 */
function handleDeleteLog(log) {
  showConfirmDialog({
    title: '删除确认',
    message: '是否确认删除该条同步日志？'
  }).then(() => {
    return delLog(log.id)
  }).then(() => {
    showSuccessToast('删除成功')
    getLogList(true)
  }).catch(() => {})
}

/** 手势下拉关闭：拖动距离记录 */
const dragTarget = ref('')
const dragOffset = ref(0)
let dragStartY = 0

/** 弹层样式：拖动时跟随手指下移 */
function popupStyle(target, height) {
  const style = { height }
  if (dragTarget.value === target && dragOffset.value > 0) {
    style.transform = `translate3d(0, ${dragOffset.value}px, 0)`
    style.transition = 'none'
  }
  return style
}

function onDragStart(event, target) {
  dragStartY = event.touches[0].clientY
  dragTarget.value = target
  dragOffset.value = 0
}

function onDragMove(event) {
  if (!dragTarget.value) return
  const delta = event.touches[0].clientY - dragStartY
  dragOffset.value = delta > 0 ? delta : 0
}

function onDragEnd() {
  if (!dragTarget.value) return
  const target = dragTarget.value
  const closedByDrag = dragOffset.value > 80
  dragTarget.value = ''
  dragOffset.value = 0
  if (!closedByDrag) return
  if (target === 'form') {
    open.value = false
  } else if (target === 'log') {
    logOpen.value = false
  } else if (target === 'table') {
    tableSelectOpen.value = false
  }
}

onMounted(() => {
  getList(true)
})
</script>

<style lang="scss" scoped>
.sync-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: calc(90px + env(safe-area-inset-bottom));
}

.page-body {
  padding: 12px;
}

/* 头部操作按钮保持 44px 触控区 */
:deep(.header-inner .header-right) {
  width: auto;
  min-width: 56px;
}

.header-actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 8px;

  .header-action {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 44px;
    height: 44px;
    color: #fff;
  }
}

.filter-row {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 0 0 10px;
  min-width: 0;

  .filter-label {
    flex-shrink: 0;
    font-size: 12px;
    color: #94A3B8;
  }
}

.filter-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  min-width: 0;

  .chip {
    position: relative;
    display: inline-flex;
    align-items: center;
    min-height: 34px;
    padding: 0 14px;
    border-radius: 17px;
    background: #fff;
    color: #64748B;
    font-size: 13px;

    /* 视觉保持 34px，触控区补到 44px */
    &::before {
      content: '';
      position: absolute;
      top: -5px;
      right: 0;
      bottom: -5px;
      left: 0;
    }

    &.active {
      background: #3B82F6;
      color: #fff;
      font-weight: 600;
    }
  }
}

.sync-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-width: 0;

  .list-loading {
    display: flex;
    justify-content: center;
    padding: 24px 0;
  }
}

.sync-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;
  min-width: 0;

  .card-head {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;

    .sync-name {
      flex: 1;
      min-width: 0;
      font-size: 15px;
      font-weight: 700;
      color: #0F172A;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .card-meta {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-top: 8px;
    font-size: 12px;
    color: #94A3B8;
    min-width: 0;

    .meta-item {
      display: inline-flex;
      align-items: center;
      gap: 3px;
    }
  }

  .card-row {
    display: flex;
    gap: 8px;
    margin-top: 6px;
    font-size: 12px;
    min-width: 0;

    .row-label {
      flex-shrink: 0;
      color: #94A3B8;
    }

    .row-value {
      flex: 1;
      min-width: 0;
      color: #334155;
      word-break: break-all;
    }
  }

  .card-actions {
    display: flex;
    align-items: center;
    /* 按钮区固定一行；超过三个按钮时收进「更多操作」下拉 */
    flex-wrap: nowrap;
    gap: 6px;
    margin-top: 12px;
    padding-top: 10px;
    border-top: 1px solid #F1F5F9;

    .card-btn {
      min-width: 0;
      min-height: 36px;
      padding: 0 8px;
      font-size: 12px;
    }
  }
}

.load-more {
  text-align: center;
  padding: 14px 0;
  min-height: 44px;
  color: #3B82F6;
  font-size: 13px;
}

.list-end {
  text-align: center;
  padding: 12px 0;
  color: #94A3B8;
  font-size: 12px;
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
    font-size: 16px;
    font-weight: 700;
    color: #0F172A;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .panel-action {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    width: 44px;
    height: 44px;
    flex-shrink: 0;
    color: #64748B;
  }
}

.panel-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 12px 0;
}

.panel-footer {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 16px calc(10px + env(safe-area-inset-bottom));
  background: #fff;
  border-top: 1px solid #F1F5F9;
  flex-shrink: 0;

  .footer-btn {
    flex: 1;
    min-width: 0;
    min-height: 44px;
    font-size: 15px;
  }
}

/* 表单弹层 */
.form-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;
}

.sync-form {
  :deep(.van-field__label) {
    width: 96px;
    font-size: 13px;
  }

  :deep(.van-field__body) {
    min-width: 0;
  }

  :deep(.van-field__control) {
    font-size: 13px;
    min-width: 0;
  }

  .radio-group {
    display: flex;
    flex-wrap: wrap;
    gap: 4px 16px;
  }

  .section-title {
    padding: 4px 16px 8px;
    font-size: 12px;
    color: #94A3B8;
  }

  .form-collapse {
    margin-top: 12px;

    :deep(.van-collapse-item__title) {
      font-size: 13px;
      color: #0F172A;
      min-height: 48px;
    }

    :deep(.van-collapse-item__content) {
      padding: 0;
      background: #fff;
    }
  }

  .section-action {
    padding: 12px 16px;
  }

  .section-btn {
    min-height: 44px;
    font-size: 13px;
  }

  .pick-btn {
    height: 44px;
    padding: 0 12px;
    font-size: 12px;
  }

  .mapping-empty {
    padding: 16px;
    font-size: 12px;
    color: #94A3B8;
  }

  .mapping-card {
    margin: 0 16px 12px;
    padding: 8px 10px 4px;
    border: 1px solid #F1F5F9;
    border-radius: 12px;
    background: #F8FAFC;
    min-width: 0;

    :deep(.van-field) {
      padding-left: 0;
      padding-right: 0;
      background: transparent;
    }

    .mapping-head {
      display: flex;
      align-items: center;
      justify-content: space-between;
      min-height: 44px;

      .mapping-index {
        font-size: 12px;
        font-weight: 600;
        color: #64748B;
      }

      .mapping-del {
        display: inline-flex;
        align-items: center;
        gap: 3px;
        min-height: 44px;
        padding: 0 6px;
        font-size: 12px;
        color: #EF4444;
      }
    }
  }
}

:deep(.van-radio) {
  min-height: 44px;
}

/* 日志弹层 */
.log-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;

  .log-subtitle {
    flex-shrink: 0;
    padding: 10px 16px 0;
    font-size: 12px;
    color: #94A3B8;
    word-break: break-all;
  }
}

.log-card {
  margin: 0 12px 10px;
  padding: 12px 14px;
  background: #fff;
  border-radius: 16px;
  min-width: 0;

  .log-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    min-width: 0;

    .log-time {
      flex: 1;
      min-width: 0;
      font-size: 13px;
      font-weight: 700;
      color: #0F172A;
      word-break: break-all;
    }
  }

  .log-meta {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-top: 6px;
    font-size: 12px;
    color: #64748B;

    .meta-item {
      display: inline-flex;
      align-items: center;
      gap: 3px;
    }
  }

  .log-error {
    margin-top: 6px;
    padding: 8px 10px;
    border-radius: 10px;
    background: #FEF2F2;
    font-size: 12px;
    color: #B91C1C;
    word-break: break-all;
  }

  .log-actions {
    display: flex;
    justify-content: flex-end;
    margin-top: 10px;
    padding-top: 10px;
    border-top: 1px solid #F1F5F9;

    .log-btn {
      min-height: 44px;
      padding: 0 16px;
      font-size: 13px;
    }
  }
}

/* 模型表选择弹层 */
.table-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;

  .table-search {
    flex-shrink: 0;
    background: #F8FAFC;

    .table-search-row {
      display: flex;
      align-items: center;
      gap: 10px;
      padding: 0 12px 4px;
      min-width: 0;

      .table-comment-field {
        flex: 1;
        min-width: 0;
        min-height: 44px;
        border-radius: 12px;
        background: #fff;
      }

      .table-search-btn {
        flex-shrink: 0;
        min-height: 44px;
        padding: 0 18px;
        font-size: 13px;
      }
    }
  }

  .table-card {
    margin: 0 12px 10px;
    padding: 12px 14px;
    background: #fff;
    border-radius: 16px;
    min-width: 0;

    .table-head {
      display: flex;
      align-items: center;
      gap: 8px;
      min-width: 0;

      .table-name {
        flex: 1;
        min-width: 0;
        font-size: 14px;
        font-weight: 700;
        color: #0F172A;
        word-break: break-all;
      }

      .table-arrow {
        flex-shrink: 0;
        color: #94A3B8;
      }
    }

    .table-desc {
      margin-top: 4px;
      font-size: 12px;
      color: #64748B;
      word-break: break-all;
    }

    .table-meta {
      display: flex;
      flex-wrap: wrap;
      gap: 4px 12px;
      margin-top: 6px;
      font-size: 12px;
      color: #94A3B8;

      .meta-item {
        word-break: break-all;
      }
    }
  }
}
</style>
