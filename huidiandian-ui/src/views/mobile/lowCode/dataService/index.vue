<template>
  <div class="data-service-page">
    <mobile-page-header title="数据服务">
      <template #right>
        <div class="header-actions">
          <span v-hasPermi="['lowcode:dataService:add']" class="header-action" @click="handleAdd">
            <van-icon name="plus" size="18" />
          </span>
        </div>
      </template>
    </mobile-page-header>

    <div class="page-body">
      <van-search v-model="queryParams.name" placeholder="搜索接口服务名称" shape="round" @search="handleQuery"
        @clear="handleQuery" />
      <van-field v-model="queryParams.code" class="code-search-field" placeholder="按服务编码筛选" clearable
        @keyup.enter="handleQuery" @clear="handleQuery">
        <template #button>
          <van-button class="search-btn" size="small" round type="primary" @click="handleQuery">查询</van-button>
        </template>
      </van-field>

      <!-- 服务类型筛选 -->
      <div class="filter-row">
        <span class="filter-label">类型</span>
        <div class="filter-chips">
          <span class="chip" :class="{ active: queryParams.type === undefined }" @click="setType(undefined)">全部</span>
          <span v-for="item in typeOptions" :key="item.value" class="chip"
            :class="{ active: queryParams.type === item.value }" @click="setType(item.value)">{{ item.text }}</span>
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
        <div class="service-list">
          <div v-for="item in dataServiceList" :key="item.id" class="service-card">
            <div class="card-head">
              <span class="service-name" @click="handleDetail(item)">{{ item.name }}</span>
              <van-tag plain :type="item.type === '1' ? 'primary' : 'success'">
                {{ item.type === '1' ? '模型配置' : '自定义SQL' }}
              </van-tag>
            </div>

            <div class="card-row">
              <span class="row-label">服务编码</span>
              <span class="row-value">{{ item.code || '-' }}</span>
            </div>
            <div class="card-row">
              <span class="row-label">创建时间</span>
              <span class="row-value">{{ parseTime(item.createTime) }}</span>
            </div>

            <div class="card-meta">
              <span class="meta-item">缓存结果</span>
              <van-tag :type="item.isCache === '1' ? 'success' : 'info'">{{ item.isCache === '1' ? '是' : '否' }}</van-tag>
              <span class="meta-item">状态</span>
              <van-switch v-model="item.status" size="20px" active-value="0" inactive-value="1"
                @change="handleStatusChange(item)" />
            </div>

            <div class="card-actions">
              <van-button v-hasPermi="['lowcode:dataService:edit']" class="card-btn" size="small" round plain
                type="primary" @click="handleUpdate(item)">修改</van-button>
              <van-button v-hasPermi="['lowcode:dataService:remove']" class="card-btn danger" size="small" round plain
                type="danger" @click="handleDelete(item)">删除</van-button>
              <van-button class="card-btn" size="small" round plain type="primary"
                @click="handleDetail(item)">详情</van-button>
              <van-popover v-if="getMoreActions(item).length" :show="moreServiceId === item.id"
                :actions="getMoreActions(item)" placement="top-end"
                @update:show="(v) => (moreServiceId = v ? item.id : null)"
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
          <van-empty v-if="!loading && dataServiceList.length === 0" description="暂无数据服务" />
          <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
          <div v-if="!hasMore && !loading && dataServiceList.length > 0" class="list-end">共 {{ total }} 条数据</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 查看 / 新增 / 修改数据服务 -->
    <van-popup v-model:show="formOpen" position="bottom" round :style="popupStyle('form', '92%')"
      @closed="onFormClosed">
      <div class="form-panel">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'form')" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">{{ formTitle }}</h3>
          <span class="panel-action" @click="formOpen = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <van-form ref="serviceFormRef" :scroll-to-error="false">
            <div class="section-title">基础信息</div>
            <van-cell-group :border="false">
              <van-field v-model="form.name" label="服务名称" placeholder="请输入接口服务名称" required
                :readonly="formReadonly" :rules="[{ required: true, message: '接口服务名称不能为空' }]" />
              <van-field v-model="form.code" label="服务编码" placeholder="建议使用全英文，如 getUserList" required
                :readonly="formReadonly" :rules="[{ required: true, message: '服务编码不能为空' }]" />
              <van-field :model-value="optionLabel(typeOptions, form.type)" label="服务类型" placeholder="请选择服务类型"
                readonly is-link required :rules="[{ required: true, message: '服务类型不能为空' }]"
                @click="openPicker('type')" />
              <van-field label="状态">
                <template #input>
                  <van-radio-group v-model="form.status" direction="horizontal" class="radio-group">
                    <van-radio name="0">正常</van-radio>
                    <van-radio name="1">停用</van-radio>
                  </van-radio-group>
                </template>
              </van-field>
            </van-cell-group>

            <template v-if="form.type === '1'">
              <div class="section-title">模型配置</div>
              <van-cell-group :border="false">
                <van-field :model-value="form.modelName" label="关联模型" placeholder="请选择低代码模型" readonly is-link
                  required :rules="[{ required: true, message: '关联模型不能为空' }]" @click="openModelSelect('modelId')" />
              </van-cell-group>
            </template>

            <template v-if="form.type === '2'">
              <div class="section-title">自定义 SQL 查询</div>
              <van-cell-group :border="false">
                <van-field :model-value="helperModelName" label="辅助模型" placeholder="选择模型以快速提取字段" readonly is-link
                  @click="openModelSelect('helperModelId')" />
                <van-field v-model="form.requirementDesc" type="textarea" rows="3" autosize maxlength="500"
                  show-word-limit label="功能需求说明" placeholder="请输入接口的功能需求详细说明" :readonly="formReadonly" />
                <van-field v-model="form.customSql" type="textarea" rows="8" autosize label="自定义SQL" required
                  :readonly="formReadonly"
                  placeholder="请输入SQL查询语句。例如：select * from sys_user where user_id = :userId"
                  :rules="[{ required: true, message: '自定义SQL不能为空' }]" />
              </van-cell-group>
              <div v-if="columnList.length > 0" class="column-box">
                <div class="column-title">点击插入字段</div>
                <div class="column-tags">
                  <van-tag v-for="col in columnList" :key="col.id" class="column-tag" plain type="primary"
                    @click="insertColumn(col.columnName)">
                    {{ col.columnName }}
                  </van-tag>
                </div>
              </div>
            </template>

            <div class="section-title">运行配置</div>
            <van-cell-group :border="false">
              <van-field label="结果缓存">
                <template #input>
                  <van-switch v-model="form.isCache" size="22px" active-value="1" inactive-value="0" />
                </template>
              </van-field>
              <van-field v-if="form.isCache === '1'" v-model="form.cacheTime" type="digit" label="缓存时长(秒)"
                placeholder="请输入缓存时长" required
                :rules="[{ required: true, message: '请输入缓存时长' }]" />
              <van-field label="接口限流">
                <template #input>
                  <van-switch v-model="form.isLimit" size="22px" active-value="1" inactive-value="0" />
                </template>
              </van-field>
              <van-field v-if="form.isLimit === '1'" v-model="form.limitCount" type="digit" label="限流次数"
                placeholder="请输入限流次数" required
                :rules="[{ required: true, message: '请输入限流次数' }]" />
              <van-field v-if="form.isLimit === '1'" v-model="form.limitTime" type="digit" label="限流时长(秒)"
                placeholder="请输入限流时长" required
                :rules="[{ required: true, message: '请输入限流时长' }]" />
              <van-field v-model="form.remark" type="textarea" rows="2" autosize maxlength="200" show-word-limit
                label="备注留言" placeholder="请输入内容" :readonly="formReadonly" />
            </van-cell-group>
          </van-form>
        </div>

        <div class="panel-footer">
          <van-button v-if="!formReadonly" class="footer-btn" round plain @click="formOpen = false">取消</van-button>
          <van-button v-else class="footer-btn" round plain @click="formOpen = false">关闭</van-button>
          <van-button v-if="!formReadonly" class="footer-btn" round type="primary" :loading="saving"
            @click="submitForm">确定</van-button>
          <van-button v-else-if="form.type === '2' && form.customSql" class="footer-btn" round type="primary"
            :loading="sqlTestLoading" @click="handleSqlTest">测试SQL</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 选择模型 -->
    <van-popup v-model:show="modelSelectOpen" position="bottom" round
      :style="popupStyle('model', '85%')">
      <div class="model-panel">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'model')" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">选择低代码模型</h3>
          <span class="panel-action" @click="modelSelectOpen = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="model-search">
          <van-search v-model="modelQueryParams.tableName" placeholder="搜索表名称" shape="round" @search="handleModelQuery"
            @clear="handleModelQuery" />
          <div class="model-search-row">
            <van-field v-model="modelQueryParams.tableComment" class="model-comment-field" placeholder="按表描述筛选" />
            <van-button class="model-search-btn" size="small" round type="primary" @click="handleModelQuery">查询</van-button>
          </div>
        </div>

        <div class="panel-body">
          <div v-for="row in modelList" :key="row.id" class="model-card" @click="confirmModelSelect(row)">
            <div class="model-head">
              <span class="model-name">{{ row.moduleName || row.tableName }}</span>
              <van-icon name="arrow" class="model-arrow" />
            </div>
            <div class="model-desc">{{ row.tableName || '-' }}</div>
          </div>

          <van-loading v-if="modelLoading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!modelLoading && modelList.length === 0" description="暂无模型" />
          <div v-if="modelHasMore && !modelLoading" class="load-more" @click="loadMoreModel">加载更多</div>
        </div>

        <div class="panel-footer">
          <van-button class="footer-btn" round plain @click="modelSelectOpen = false">取消</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 调用日志 -->
    <van-popup v-model:show="logOpen" position="bottom" round :style="popupStyle('log', '88%')" @closed="onLogClosed">
      <div class="log-panel">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'log')" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">调用日志</h3>
          <span class="panel-action" @click="logOpen = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div v-if="logServiceName" class="log-subtitle">服务：{{ logServiceName }}</div>

        <div class="panel-body">
          <div v-for="log in logList" :key="log.id" class="log-card">
            <div class="log-head">
              <span class="log-time">{{ parseTime(log.createTime) }}</span>
              <van-tag :type="log.status === '0' ? 'success' : 'danger'">
                {{ log.status === '0' ? '成功' : '失败' }}
              </van-tag>
            </div>
            <div class="log-meta">
              <span class="meta-item">IP {{ log.ipaddr || '-' }}</span>
              <span class="meta-item">耗时 {{ log.costTime === null || log.costTime === undefined ? '-' : log.costTime }} ms</span>
            </div>
            <div v-if="log.requestParams" class="log-block">
              <span class="block-label">请求参数</span>
              <span class="block-value">{{ log.requestParams }}</span>
            </div>
            <div v-if="log.errorMessage" class="log-error">{{ log.errorMessage }}</div>
          </div>

          <van-loading v-if="logLoading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!logLoading && logList.length === 0" description="暂无调用日志" />
          <div v-if="logHasMore && !logLoading" class="load-more" @click="loadMoreLog">加载更多</div>
          <div v-if="!logHasMore && !logLoading && logList.length > 0" class="list-end">共 {{ logTotal }} 条日志</div>
        </div>

        <div class="panel-footer">
          <van-button class="footer-btn" round plain @click="logOpen = false">关闭</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 接口测试 -->
    <van-popup v-model:show="testOpen" position="bottom" round :style="popupStyle('test', '92%')"
      @closed="onTestClosed">
      <div class="test-panel">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'test')" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">接口测试</h3>
          <span class="panel-action" @click="testOpen = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <van-cell-group :border="false">
            <van-field :model-value="testForm.name" label="服务名称" readonly />
            <van-field :model-value="testForm.code" label="服务编码" readonly />
            <van-field :model-value="testForm.method" label="请求方式" readonly is-link @click="openPicker('method')" />
            <van-field v-model="testForm.paramsStr" type="textarea" rows="5" autosize label="请求参数"
              placeholder='请输入JSON格式参数，例如: {"userId": 1, "page": 1, "perPage": 10}' />
          </van-cell-group>

          <div class="test-tip">
            <div class="tip-line">调用地址：/api/lc/data-service/{{ testForm.code || '-' }}</div>
            <div class="tip-line">参数使用标准 JSON 格式，支持分页参数 page、perPage。</div>
          </div>

          <div class="result-box">
            <div class="result-title">返回结果</div>
            <div class="result-content">{{ testForm.response || '点击执行后查看结果...' }}</div>
          </div>
        </div>

        <div class="panel-footer">
          <van-button class="footer-btn" round plain @click="handleCopyTestCode">复制调用</van-button>
          <van-button class="footer-btn" round type="primary" :loading="testLoading" @click="handleExecuteTest">执行</van-button>
        </div>
      </div>
    </van-popup>

    <!-- SQL 执行测试 -->
    <van-popup v-model:show="sqlTestOpen" position="bottom" round :style="popupStyle('sqlTest', '88%')">
      <div class="test-panel">
        <div class="panel-header" @touchstart.passive="onDragStart($event, 'sqlTest')" @touchmove.passive="onDragMove"
          @touchend="onDragEnd" @touchcancel="onDragEnd">
          <h3 class="panel-title">SQL 执行测试</h3>
          <span class="panel-action" @click="sqlTestOpen = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <van-cell-group :border="false">
            <van-field :model-value="form.name" label="服务名称" readonly />
            <van-field :model-value="form.code" label="服务编码" readonly />
            <van-field v-model="sqlTestParams" type="textarea" rows="4" autosize label="请求参数"
              placeholder='请输入 JSON 格式参数，例如: {"userId": 1, "page": 1, "perPage": 10}' />
          </van-cell-group>

          <div class="test-tip">
            <div class="tip-line">直接执行当前编辑器中的 SQL，支持未保存前的实时预览。</div>
            <div class="tip-line">支持分页参数 page、perPage。</div>
          </div>

          <div class="result-box">
            <div class="result-title">执行结果</div>
            <div class="result-content">{{ sqlTestResult || '点击执行后查看结果...' }}</div>
          </div>
        </div>

        <div class="panel-footer">
          <van-button class="footer-btn" round plain @click="sqlTestOpen = false">关闭</van-button>
          <van-button class="footer-btn" round type="primary" :loading="sqlTestLoading" @click="executeSqlTest">执行</van-button>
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

<script setup name="MobileDataService">
import { ref, reactive, computed, onMounted } from 'vue'
import { showToast, showSuccessToast, showConfirmDialog } from 'vant'
import { listDataService, getDataService, addDataService, updateDataService, delDataService, listDataServiceLog, executeDataService } from '@/api/lowCode/dataService'
import { listModelTable, listModelColumnWithParam } from '@/api/lowCode/model'
import { copyText } from '@/utils/huidiandian'
import request from '@/utils/request'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const typeOptions = [
  { text: '基于模型配置', value: '1' },
  { text: '自定义SQL查询', value: '2' }
]
const statusOptions = [
  { text: '正常', value: '0' },
  { text: '停用', value: '1' }
]
const methodOptions = [
  { text: 'GET', value: 'GET' },
  { text: 'POST', value: 'POST' }
]

// 列表
const dataServiceList = ref([])
const total = ref(0)
const loading = ref(true)
const refreshing = ref(false)
const pageSize = 10
const queryParams = reactive({
  pageNum: 1,
  pageSize,
  name: undefined,
  code: undefined,
  type: undefined,
  status: undefined
})
const hasMore = computed(() => dataServiceList.value.length < total.value)

// 表单
const formOpen = ref(false)
const formTitle = ref('')
const formReadonly = ref(false)
const saving = ref(false)
const submitted = ref(false)
const serviceFormRef = ref(null)
const form = ref({})
const helperModelName = ref('')
const columnList = ref([])
const currentSelectField = ref('modelId')

// 模型选择
const modelSelectOpen = ref(false)
const modelLoading = ref(false)
const modelList = ref([])
const modelTotal = ref(0)
const modelQueryParams = reactive({
  page: 1,
  size: 10,
  tableName: undefined,
  tableComment: undefined
})
const modelHasMore = computed(() => modelList.value.length < modelTotal.value)

// 调用日志
const logOpen = ref(false)
const logLoading = ref(false)
const logList = ref([])
const logTotal = ref(0)
const logServiceName = ref('')
const logQueryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  serviceCode: undefined
})
const logHasMore = computed(() => logList.value.length < logTotal.value)

// 接口测试
const testOpen = ref(false)
const testLoading = ref(false)
const testForm = reactive({
  name: '',
  code: '',
  method: 'GET',
  paramsStr: '{\n  "page": 1,\n  "perPage": 10\n}',
  response: ''
})

// SQL 执行测试
const sqlTestOpen = ref(false)
const sqlTestLoading = ref(false)
const sqlTestParams = ref('{}')
const sqlTestResult = ref('')

// 选项选择器
const pickerVisible = ref(false)
const pickerType = ref('')
const pickerTitle = ref('')
const pickerColumns = ref([])
const pickerValue = ref([])

/** 选项文案 */
function optionLabel(options, value) {
  const item = options.find(option => option.value === value)
  return item ? (item.text || item.label || '') : ''
}

/** 查询数据服务列表 */
function getList(reset = false) {
  if (reset) {
    queryParams.pageNum = 1
  }
  loading.value = true
  listDataService(queryParams).then(response => {
    const rows = response.data?.records || response.rows || []
    total.value = Number(response.data?.total || response.total) || 0
    dataServiceList.value = queryParams.pageNum === 1 ? rows : [...dataServiceList.value, ...rows]
    loading.value = false
    refreshing.value = false
  }).catch(() => {
    loading.value = false
    refreshing.value = false
  })
}

/** 保持当前页码刷新列表 */
function refreshList() {
  getList()
}

/** 搜索按钮操作 */
function handleQuery() {
  getList(true)
}

/** 服务类型筛选 */
function setType(type) {
  queryParams.type = type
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
    name: undefined,
    code: undefined,
    type: '2',
    modelId: undefined,
    modelName: undefined,
    configJson: undefined,
    customSql: undefined,
    status: '0',
    isCache: '0',
    cacheTime: 60,
    isLimit: '0',
    limitCount: 100,
    limitTime: 60,
    requirementDesc: undefined,
    remark: undefined
  }
  helperModelName.value = ''
  columnList.value = []
  formReadonly.value = false
  serviceFormRef.value && serviceFormRef.value.resetValidation()
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  formTitle.value = '添加数据服务'
  formOpen.value = true
}

/** 查看详情按钮操作 */
function handleDetail(row) {
  reset()
  getDataService(row.id).then(response => {
    form.value = response.data || {}
    formReadonly.value = true
    formTitle.value = '数据服务详情'
    formOpen.value = true
  }).catch(() => {
    showToast('数据服务加载失败')
  })
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  getDataService(row.id).then(response => {
    form.value = response.data || {}
    formTitle.value = '修改数据服务'
    formOpen.value = true
  }).catch(() => {
    showToast('数据服务加载失败')
  })
}

/** 表单弹层关闭后刷新列表 */
function onFormClosed() {
  formReadonly.value = false
  columnList.value = []
  if (submitted.value) {
    submitted.value = false
    getList(true)
  } else {
    refreshList()
  }
}

/** 状态修改 */
function handleStatusChange(row) {
  const text = row.status === '0' ? '启用' : '停用'
  showConfirmDialog({
    title: '状态确认',
    message: '确认要"' + text + '""' + row.name + '"服务吗？'
  }).then(() => {
    updateDataService({ id: row.id, status: row.status }).then(() => {
      showSuccessToast(text + '成功')
    }).catch(() => {
      row.status = row.status === '0' ? '1' : '0'
      showToast(text + '失败')
    })
  }).catch(() => {})
}

/** 删除按钮操作 */
function handleDelete(row) {
  showConfirmDialog({
    title: '删除确认',
    message: '是否确认删除数据服务编号为"' + row.id + '"的数据项？'
  }).then(() => {
    return delDataService(row.id)
  }).then(() => {
    showSuccessToast('删除成功')
    getList(true)
  }).catch(() => {})
}

/**
 * 当前展开「更多操作」下拉的数据服务 id（同时只展开一个）
 * 按钮区规范：一行内最多三个直接展示的按钮，其余收进「更多操作」下拉。
 */
const moreServiceId = ref(null)

/** 「更多操作」下拉项：按行数据动态生成（原按钮无权限码，故不做权限过滤） */
function getMoreActions(item) {
  return [
    { text: '测试', key: 'test' },
    { text: '复制调用', key: 'copyUsage' },
    { text: '日志', key: 'log' }
  ]
}

/** 「更多操作」选中处理 */
function handleMoreSelect(action, item) {
  moreServiceId.value = null
  const handlers = {
    test: handleTest,
    copyUsage: handleCopyServiceUsage,
    log: handleLog
  }
  const handler = handlers[action.key]
  if (typeof handler === 'function') {
    handler(item)
  }
}

/** 提交按钮 */
function submitForm() {
  serviceFormRef.value.validate().then(() => {
    const payload = {
      id: form.value.id,
      name: form.value.name,
      code: form.value.code,
      type: form.value.type,
      modelId: form.value.modelId,
      modelName: form.value.modelName,
      configJson: form.value.configJson,
      customSql: form.value.customSql,
      status: form.value.status,
      isCache: form.value.isCache,
      cacheTime: form.value.cacheTime,
      isLimit: form.value.isLimit,
      limitCount: form.value.limitCount,
      limitTime: form.value.limitTime,
      requirementDesc: form.value.requirementDesc,
      remark: form.value.remark
    }
    const isUpdate = payload.id != undefined
    saving.value = true
    const action = isUpdate ? updateDataService : addDataService
    action(payload).then(() => {
      showSuccessToast(isUpdate ? '修改成功' : '新增成功')
      submitted.value = true
      saving.value = false
      formOpen.value = false
    }).catch(() => {
      saving.value = false
    })
  }).catch(() => {
    showToast('请完善必填信息')
  })
}

/** 打开模型选择 */
function openModelSelect(field) {
  currentSelectField.value = field
  modelQueryParams.page = 1
  modelQueryParams.tableName = undefined
  modelQueryParams.tableComment = undefined
  modelList.value = []
  modelSelectOpen.value = true
  getModelList()
}

/** 查询模型列表 */
function getModelList() {
  modelLoading.value = true
  listModelTable(modelQueryParams).then(response => {
    const rows = response.data?.records || response.rows || []
    modelTotal.value = Number(response.data?.total || response.total) || 0
    modelList.value = modelQueryParams.page === 1 ? rows : [...modelList.value, ...rows]
    modelLoading.value = false
  }).catch(() => {
    modelLoading.value = false
  })
}

function handleModelQuery() {
  modelQueryParams.page = 1
  getModelList()
}

function loadMoreModel() {
  modelQueryParams.page++
  getModelList()
}

/** 选中模型 */
function confirmModelSelect(row) {
  if (currentSelectField.value === 'modelId') {
    form.value.modelId = row.id
    form.value.modelName = row.tableName
  } else {
    helperModelName.value = row.tableName
    loadColumns(row.id)
  }
  modelSelectOpen.value = false
}

/** 查询辅助模型字段 */
function loadColumns(tableId) {
  columnList.value = []
  listModelColumnWithParam({ tableId }).then(response => {
    columnList.value = response.data?.records || response.rows || []
  }).catch(() => {
    columnList.value = []
  })
}

/** 插入字段到 SQL */
function insertColumn(columnName) {
  if (!form.value.customSql) {
    form.value.customSql = columnName
  } else {
    form.value.customSql += ' ' + columnName
  }
}

/** 复制数据服务接口调用 */
function handleCopyServiceUsage(row) {
  const method = (row.method || 'GET').toLowerCase()
  const paramField = method === 'get' ? 'params' : 'data'
  const codeSnippet = `request({
    url: '/lowcode/api/execute/${row.code}',
    method: '${method}',
    ${paramField}: {}
}).then(res => {
    console.log('数据服务[${row.name}]返回结果:', res);
}).catch(err => {
    console.error(err);
});`
  copyText(codeSnippet).then(() => {
    showSuccessToast('接口调用代码已复制至剪贴板')
  }).catch(() => {
    showToast('复制失败')
  })
}

/** 测试按钮操作 */
function handleTest(row) {
  testForm.name = row.name || ''
  testForm.code = row.code || ''
  testForm.method = row.method || 'GET'
  testForm.paramsStr = '{\n  "page": 1,\n  "perPage": 10\n}'
  testForm.response = ''
  testOpen.value = true
}

function onTestClosed() {
  refreshList()
}

/** 执行接口测试 */
function handleExecuteTest() {
  let params = {}
  if (testForm.paramsStr) {
    try {
      params = JSON.parse(testForm.paramsStr)
    } catch (e) {
      showToast('JSON参数格式错误')
      return
    }
  }
  testLoading.value = true
  executeDataService(testForm.code, testForm.method, params).then(res => {
    testForm.response = JSON.stringify(res, null, 2)
  }).catch(err => {
    testForm.response = JSON.stringify(err, null, 2)
  }).finally(() => {
    testLoading.value = false
  })
}

/** 复制测试弹层中的调用代码 */
function handleCopyTestCode() {
  const method = (testForm.method || 'GET').toLowerCase()
  const paramField = method === 'get' ? 'params' : 'data'
  const codeSnippet = `request({
    url: '/lowcode/api/execute/${testForm.code}',
    method: '${method}',
    ${paramField}: ${testForm.paramsStr}
}).then(res => {
    console.log('请求结果:', res);
});`
  copyText(codeSnippet).then(() => {
    showSuccessToast('代码片段已复制到剪贴板')
  }).catch(() => {
    showToast('复制失败')
  })
}

/** SQL 执行测试入口 */
function handleSqlTest() {
  if (!form.value.customSql) {
    showToast('暂无 SQL 可测试')
    return
  }
  sqlTestParams.value = '{}'
  sqlTestResult.value = ''
  sqlTestOpen.value = true
}

/** 执行 SQL 测试 */
async function executeSqlTest() {
  let paramMap = {}
  if (sqlTestParams.value && sqlTestParams.value.trim() !== '') {
    try {
      paramMap = JSON.parse(sqlTestParams.value)
    } catch (e) {
      showToast('参数 JSON 格式错误，请检查')
      return
    }
  }
  sqlTestLoading.value = true
  sqlTestResult.value = '正在执行中...'
  try {
    const res = await request({
      url: '/lowcode/dataService/test',
      method: 'post',
      data: {
        ...form.value,
        customSql: form.value.customSql,
        testParams: paramMap
      }
    })
    sqlTestResult.value = JSON.stringify(res, null, 2)
  } catch (e) {
    sqlTestResult.value = '执行出错：\n' + (e.message || e)
  } finally {
    sqlTestLoading.value = false
  }
}

/** 日志按钮操作 */
function handleLog(row) {
  logServiceName.value = row.name || ''
  logList.value = []
  logTotal.value = 0
  logQueryParams.serviceCode = row.code
  logQueryParams.pageNum = 1
  logOpen.value = true
  getLogList()
}

/** 查询日志记录 */
function getLogList() {
  logLoading.value = true
  listDataServiceLog(logQueryParams).then(response => {
    const rows = response.rows || response.data?.records || response.data?.list || []
    logTotal.value = Number(response.total || response.data?.total) || 0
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
  refreshList()
}

/** 打开选项选择器 */
function openPicker(type) {
  let options = []
  let current = ''
  if (type === 'type') {
    options = typeOptions
    current = form.value.type
  } else if (type === 'method') {
    options = methodOptions
    current = testForm.method
  }
  pickerType.value = type
  pickerColumns.value = options
  pickerTitle.value = type === 'type' ? '选择服务类型' : '选择请求方式'
  const matched = options.some(option => option.value === current)
  pickerValue.value = [matched ? current : (options[0] ? options[0].value : '')]
  pickerVisible.value = true
}

/** 选项确认 */
function handlePickerConfirm({ selectedOptions }) {
  const value = selectedOptions[0] ? selectedOptions[0].value : ''
  if (pickerType.value === 'type') {
    form.value.type = value
  } else if (pickerType.value === 'method') {
    testForm.method = value
  }
  pickerVisible.value = false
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
    formOpen.value = false
  } else if (target === 'model') {
    modelSelectOpen.value = false
  } else if (target === 'log') {
    logOpen.value = false
  } else if (target === 'test') {
    testOpen.value = false
  } else if (target === 'sqlTest') {
    sqlTestOpen.value = false
  }
}

onMounted(() => {
  getList(true)
})
</script>

<style lang="scss" scoped>
.data-service-page {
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

  .header-action {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 44px;
    height: 44px;
    color: #fff;
  }
}

.code-search-field {
  margin-top: 8px;
  border-radius: 12px;
  background: #fff;

  .search-btn {
    min-height: 36px;
    padding: 0 16px;
    font-size: 13px;
  }
}

.filter-row {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 0 0;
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

.service-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-top: 12px;
  min-width: 0;

  .list-loading {
    display: flex;
    justify-content: center;
    padding: 24px 0;
  }
}

.service-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;
  min-width: 0;

  .card-head {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;

    .service-name {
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

  .card-meta {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 6px 10px;
    margin-top: 8px;
    font-size: 12px;
    color: #94A3B8;
    min-width: 0;

    .meta-item {
      display: inline-flex;
      align-items: center;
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
      /* 允许收缩，保证 320px 窄屏一行放下且不出现横向滚动 */
      flex: 0 1 auto;
      min-width: 0;
      min-height: 36px;
      margin: 0;
      padding: 0 8px;
      font-size: 12px;
      white-space: nowrap;

      &.danger {
        color: #EF4444;
        border-color: #FECACA;
      }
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

:deep(.van-radio) {
  min-height: 44px;
}

:deep(.van-cell-group) {
  border-radius: 12px;
  overflow: hidden;
  margin: 0 12px;
}

.section-title {
  padding: 14px 16px 8px;
  font-size: 12px;
  color: #94A3B8;
}

.radio-group {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 16px;
}

.column-box {
  margin: 10px 12px 0;
  padding: 12px;
  background: #fff;
  border-radius: 12px;
  min-width: 0;

  .column-title {
    font-size: 12px;
    color: #94A3B8;
    margin-bottom: 8px;
  }

  .column-tags {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    min-width: 0;

    .column-tag {
      min-height: 28px;
      padding: 0 10px;
      font-size: 12px;
      line-height: 28px;
    }
  }
}

/* 模型选择弹层 */
.model-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;
}

.model-search {
  flex-shrink: 0;
  background: #F8FAFC;

  .model-search-row {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 0 12px 4px;
    min-width: 0;

    .model-comment-field {
      flex: 1;
      min-width: 0;
      min-height: 44px;
      border-radius: 12px;
      background: #fff;
    }

    .model-search-btn {
      flex-shrink: 0;
      min-height: 44px;
      padding: 0 18px;
      font-size: 13px;
    }
  }
}

.model-card {
  margin: 0 12px 10px;
  padding: 12px 14px;
  background: #fff;
  border-radius: 16px;
  min-width: 0;

  .model-head {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;

    .model-name {
      flex: 1;
      min-width: 0;
      font-size: 14px;
      font-weight: 700;
      color: #0F172A;
      word-break: break-all;
    }

    .model-arrow {
      flex-shrink: 0;
      color: #94A3B8;
    }
  }

  .model-desc {
    margin-top: 4px;
    font-size: 12px;
    color: #64748B;
    word-break: break-all;
  }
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
    flex-wrap: wrap;
    gap: 6px 12px;
    margin-top: 6px;
    font-size: 12px;
    color: #64748B;

    .meta-item {
      word-break: break-all;
    }
  }

  .log-block {
    display: flex;
    gap: 8px;
    margin-top: 6px;
    font-size: 12px;
    min-width: 0;

    .block-label {
      flex-shrink: 0;
      color: #94A3B8;
    }

    .block-value {
      flex: 1;
      min-width: 0;
      color: #334155;
      word-break: break-all;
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
}

/* 测试弹层 */
.test-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;

  .test-tip {
    margin: 12px 12px 0;
    padding: 10px 12px;
    background: #EFF6FF;
    border-radius: 12px;
    font-size: 12px;
    color: #1D4ED8;

    .tip-line {
      word-break: break-all;

      & + .tip-line {
        margin-top: 4px;
      }
    }
  }

  .result-box {
    margin: 12px 12px 0;
    background: #fff;
    border-radius: 12px;
    padding: 12px;
    min-width: 0;

    .result-title {
      font-size: 12px;
      color: #94A3B8;
      margin-bottom: 8px;
    }

    .result-content {
      max-height: 240px;
      overflow-y: auto;
      -webkit-overflow-scrolling: touch;
      padding: 10px;
      border-radius: 10px;
      background: #F8FAFC;
      font-family: Consolas, Monaco, monospace;
      font-size: 12px;
      line-height: 1.6;
      color: #334155;
      white-space: pre-wrap;
      word-break: break-all;
    }
  }
}
</style>
