<template>
  <div class="dict-page">
    <mobile-page-header title="字典管理" />

    <div class="page-body">
      <div class="search-box">
        <van-field v-model="queryParams.dictName" placeholder="请输入字典名称" clearable class="search-field"
          @keyup.enter="handleQuery" />
        <van-field v-model="queryParams.dictType" placeholder="请输入字典类型" clearable class="search-field"
          @keyup.enter="handleQuery" />
        <van-button type="primary" round block size="small" class="search-btn" @click="handleQuery">查询</van-button>
      </div>

      <!-- 状态筛选 -->
      <div class="filter-chips">
        <span class="chip" :class="{ active: queryParams.status === undefined }" @click="setStatus(undefined)">全部</span>
        <span v-for="dict in sys_normal_disable" :key="dict.value" class="chip"
          :class="{ active: queryParams.status === dict.value }" @click="setStatus(dict.value)">{{ dict.label }}</span>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="dict-list">
          <div v-for="dict in typeList" :key="dict.id" class="dict-card" @click="openDataPanel(dict)">
            <div class="dict-head">
              <span class="dict-name">{{ dict.dictName }}</span>
              <span class="status-tag" :class="getStatusClass(dict.status)">{{ getStatusLabel(dict.status) }}</span>
            </div>
            <div class="dict-meta">
              <span class="meta-item"><van-icon name="label-o" /> {{ dict.dictType }}</span>
            </div>
            <div v-if="dict.remark" class="dict-remark">{{ dict.remark }}</div>
            <div class="dict-foot">
              <span class="meta-item"><van-icon name="clock-o" /> {{ formatTime(dict.createTime) }}</span>
              <span class="foot-actions">
                <span class="pick-hint"><van-icon name="orders-o" /> 字典数据 <van-icon name="arrow" /></span>
                <span v-hasPermi="['system:dict:edit']" class="op-icon" @click.stop="handleUpdateType(dict)">
                  <van-icon name="edit" />
                </span>
                <span v-hasPermi="['system:dict:remove']" class="op-icon danger" @click.stop="handleDeleteType(dict)">
                  <van-icon name="delete-o" />
                </span>
              </span>
            </div>
          </div>

          <van-loading v-if="loading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!loading && typeList.length === 0" description="暂无字典类型" />
          <div v-if="hasMore && !loading" class="load-more" @click="loadMore">加载更多</div>
          <div v-if="!hasMore && !loading && typeList.length > 0" class="list-end">共 {{ total }} 条数据</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 底部操作条 -->
    <div class="action-bar">
      <van-button v-hasPermi="['system:dict:add']" type="primary" round icon="plus" class="add-btn"
        @click="handleAddType">新增字典类型</van-button>
      <van-button v-hasPermi="['system:dict:remove']" round icon="replay" class="icon-btn"
        @click="handleRefreshCache" />
    </div>

    <!-- 新增 / 修改字典类型 -->
    <van-popup v-model:show="typeFormVisible" position="bottom" round :style="{ height: '90%' }"
      @closed="refreshTypeList">
      <div class="form-panel">
        <div class="panel-header" @touchstart="startDragHandle"
          @touchend="(e) => endDragHandle(e, closeTypeForm)">
          <h3>{{ typeFormTitle }}</h3>
          <van-icon name="cross" size="18" @click="closeTypeForm" />
        </div>

        <div class="panel-body">
          <van-form ref="typeFormRef" :scroll-to-error="false">
            <van-cell-group :border="false">
              <van-field v-model="typeForm.dictName" label="字典名称" placeholder="请输入字典名称" maxlength="100" required
                :rules="[{ required: true, message: '字典名称不能为空' }]" />
              <van-field v-model="typeForm.dictType" label="字典类型" placeholder="请输入字典类型" maxlength="100" required
                :rules="[{ required: true, message: '字典类型不能为空' }]" />
              <van-field label="状态" required>
                <template #input>
                  <van-radio-group v-model="typeForm.status" direction="horizontal" class="status-group">
                    <van-radio v-for="dict in sys_normal_disable" :key="dict.value" :name="dict.value">{{ dict.label
                      }}</van-radio>
                  </van-radio-group>
                </template>
              </van-field>
              <van-field v-model="typeForm.remark" label="备注" type="textarea" rows="3" maxlength="500"
                placeholder="请输入内容" />
            </van-cell-group>
          </van-form>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="closeTypeForm">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="typeSaving"
            @click="submitTypeForm">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 字典数据维护（第二屏） -->
    <van-popup v-model:show="dataPanelVisible" position="bottom" round :style="{ height: '92%' }"
      @closed="refreshTypeList">
      <div class="data-panel">
        <div class="panel-header" @touchstart="startDragHandle"
          @touchend="(e) => endDragHandle(e, closeDataPanel)">
          <div class="header-text">
            <h3>字典数据</h3>
            <span class="header-sub">{{ currentType.dictName }}</span>
          </div>
          <van-icon name="cross" size="18" @click="closeDataPanel" />
        </div>

        <div class="data-search">
          <van-field v-model="dataQuery.dictLabel" placeholder="请输入字典标签" clearable class="search-field"
            @keyup.enter="handleDataQuery" />
          <van-button type="primary" round size="small" class="search-btn" @click="handleDataQuery">查询</van-button>
        </div>

        <div class="filter-chips">
          <span class="chip" :class="{ active: dataQuery.status === undefined }"
            @click="setDataStatus(undefined)">全部</span>
          <span v-for="dict in sys_normal_disable" :key="dict.value" class="chip"
            :class="{ active: dataQuery.status === dict.value }" @click="setDataStatus(dict.value)">{{ dict.label }}</span>
        </div>

        <div class="data-list-wrap">
          <van-pull-refresh v-model="dataRefreshing" @refresh="onDataRefresh">
            <div class="data-list">
              <div v-for="item in dataList" :key="item.id" class="data-card">
                <div class="data-head">
                  <span v-if="isPlainLabel(item)" class="data-label">{{ item.dictLabel }}</span>
                  <span v-else class="data-label label-tag" :class="[getLabelClass(item.listClass), item.cssClass]">{{
                    item.dictLabel }}</span>
                  <span class="status-tag" :class="getStatusClass(item.status)">{{ getStatusLabel(item.status) }}</span>
                </div>
                <div class="data-meta">
                  <span class="meta-item"><van-icon name="label-o" /> 键值 {{ item.dictValue }}</span>
                  <span class="meta-item"><van-icon name="sort" /> 排序 {{ item.dictSort ?? 0 }}</span>
                </div>
                <div v-if="item.remark" class="data-remark">{{ item.remark }}</div>
                <div class="data-foot">
                  <span class="meta-item"><van-icon name="clock-o" /> {{ formatTime(item.createTime) }}</span>
                  <span class="foot-actions">
                    <span v-hasPermi="['system:dict:edit']" class="op-icon" @click.stop="handleUpdateData(item)">
                      <van-icon name="edit" />
                    </span>
                    <span v-hasPermi="['system:dict:remove']" class="op-icon danger" @click.stop="handleDeleteData(item)">
                      <van-icon name="delete-o" />
                    </span>
                  </span>
                </div>
              </div>

              <van-loading v-if="dataLoading" class="list-loading" size="20px">加载中...</van-loading>
              <van-empty v-if="!dataLoading && dataList.length === 0" description="暂无字典数据" />
              <div v-if="hasMoreData && !dataLoading" class="load-more" @click="loadMoreData">加载更多</div>
              <div v-if="!hasMoreData && !dataLoading && dataList.length > 0" class="list-end">共 {{ dataTotal }}
                条数据</div>
            </div>
          </van-pull-refresh>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="closeDataPanel">关闭</van-button>
          <van-button v-hasPermi="['system:dict:add']" round block type="primary" class="footer-btn" icon="plus"
            @click="handleAddData">新增数据</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 新增 / 修改字典数据 -->
    <van-popup v-model:show="dataFormVisible" position="bottom" round :style="{ height: '90%' }"
      @closed="refreshDataList">
      <div class="form-panel">
        <div class="panel-header" @touchstart="startDragHandle"
          @touchend="(e) => endDragHandle(e, closeDataForm)">
          <h3>{{ dataFormTitle }}</h3>
          <van-icon name="cross" size="18" @click="closeDataForm" />
        </div>

        <div class="panel-body">
          <van-form ref="dataFormRef" :scroll-to-error="false">
            <van-cell-group :border="false">
              <van-field :model-value="dataForm.dictType" label="字典类型" readonly />
              <van-field v-model="dataForm.dictLabel" label="数据标签" placeholder="请输入数据标签" maxlength="100" required
                :rules="[{ required: true, message: '数据标签不能为空' }]" />
              <van-field v-model="dataForm.dictValue" label="数据键值" placeholder="请输入数据键值" maxlength="100" required
                :rules="[{ required: true, message: '数据键值不能为空' }]" />
              <van-field v-model="dataForm.cssClass" label="样式属性" placeholder="请输入样式属性" maxlength="100" />
              <van-field label="显示排序" required :rules="[{ required: true, message: '数据顺序不能为空' }]">
                <template #input>
                  <van-stepper v-model="dataForm.dictSort" :min="0" :max="9999" integer input-width="52px"
                    button-size="28px" />
                </template>
              </van-field>
              <van-field label="回显样式" readonly is-link :model-value="getListClassLabel(dataForm.listClass)"
                @click="listClassVisible = true" />
              <van-field label="状态" required>
                <template #input>
                  <van-radio-group v-model="dataForm.status" direction="horizontal" class="status-group">
                    <van-radio v-for="dict in sys_normal_disable" :key="dict.value" :name="dict.value">{{ dict.label
                      }}</van-radio>
                  </van-radio-group>
                </template>
              </van-field>
              <van-field v-model="dataForm.remark" label="备注" type="textarea" rows="3" maxlength="500"
                placeholder="请输入内容" />
            </van-cell-group>
          </van-form>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="closeDataForm">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="dataSaving"
            @click="submitDataForm">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 回显样式选择 -->
    <van-popup v-model:show="listClassVisible" position="bottom" round>
      <van-picker title="选择回显样式" :columns="listClassColumns" @confirm="onListClassConfirm"
        @cancel="listClassVisible = false" />
    </van-popup>
  </div>
</template>

<script setup name="MobileDict">
import { ref, reactive, computed, getCurrentInstance, onMounted } from 'vue'
import { showToast, showSuccessToast, showConfirmDialog } from 'vant'
import { listType, getType, delType, addType, updateType, refreshCache } from '@/api/system/dict/type'
import { listData, getData, delData, addData, updateData } from '@/api/system/dict/data'
import useDictStore from '@/store/modules/dict'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const { proxy } = getCurrentInstance()
const { sys_normal_disable } = proxy.useDict('sys_normal_disable')

// 数据标签回显样式（与电脑版保持一致）
const listClassOptions = [
  { value: 'default', label: '默认' },
  { value: 'primary', label: '主要' },
  { value: 'success', label: '成功' },
  { value: 'info', label: '信息' },
  { value: 'warning', label: '警告' },
  { value: 'danger', label: '危险' }
]

/* ---------------- 字典类型列表 ---------------- */
const typeList = ref([])
const loading = ref(true)
const refreshing = ref(false)
const total = ref(0)

const queryParams = reactive({
  pageNum: 1,
  pageSize: 15,
  dictName: undefined,
  dictType: undefined,
  status: undefined
})

const hasMore = computed(() => typeList.value.length < total.value)

const typeFormVisible = ref(false)
const typeFormTitle = ref('')
const typeForm = ref({})
const typeFormRef = ref(null)
const typeSaving = ref(false)

/* ---------------- 字典数据列表 ---------------- */
const dataPanelVisible = ref(false)
const currentType = ref({})
const dataList = ref([])
const dataLoading = ref(true)
const dataRefreshing = ref(false)
const dataTotal = ref(0)

const dataQuery = reactive({
  pageNum: 1,
  pageSize: 15,
  dictType: undefined,
  dictLabel: undefined,
  status: undefined
})

const hasMoreData = computed(() => dataList.value.length < dataTotal.value)

const dataFormVisible = ref(false)
const dataFormTitle = ref('')
const dataForm = ref({})
const dataFormRef = ref(null)
const dataSaving = ref(false)
const listClassVisible = ref(false)

const listClassColumns = listClassOptions.map(item => ({
  text: item.label + '(' + item.value + ')',
  value: item.value
}))

/** 查询字典类型列表 */
function getTypeList() {
  loading.value = true
  listType(queryParams).then(res => {
    const rows = res.rows || []
    total.value = res.total || 0
    typeList.value = queryParams.pageNum === 1 ? rows : [...typeList.value, ...rows]
    loading.value = false
    refreshing.value = false
  }).catch(() => {
    loading.value = false
    refreshing.value = false
  })
}

/** 回到第一页重新查询 */
function refreshTypeList() {
  queryParams.pageNum = 1
  getTypeList()
}

function handleQuery() {
  refreshTypeList()
}

function setStatus(status) {
  queryParams.status = status
  refreshTypeList()
}

function loadMore() {
  queryParams.pageNum++
  getTypeList()
}

function onRefresh() {
  refreshing.value = true
  refreshTypeList()
}

/** 查询字典数据列表 */
function getDataList() {
  dataLoading.value = true
  listData(dataQuery).then(res => {
    const rows = res.rows || []
    dataTotal.value = res.total || 0
    dataList.value = dataQuery.pageNum === 1 ? rows : [...dataList.value, ...rows]
    dataLoading.value = false
    dataRefreshing.value = false
  }).catch(() => {
    dataLoading.value = false
    dataRefreshing.value = false
  })
}

function refreshDataList() {
  dataQuery.pageNum = 1
  getDataList()
}

/** 打开字典数据维护弹层 */
function openDataPanel(dict) {
  currentType.value = dict
  dataQuery.dictType = dict.dictType
  dataQuery.dictLabel = undefined
  dataQuery.status = undefined
  dataQuery.pageNum = 1
  dataPanelVisible.value = true
  getDataList()
}

function handleDataQuery() {
  refreshDataList()
}

function setDataStatus(status) {
  dataQuery.status = status
  refreshDataList()
}

function loadMoreData() {
  dataQuery.pageNum++
  getDataList()
}

function onDataRefresh() {
  dataRefreshing.value = true
  refreshDataList()
}

/* ---------------- 字典取值与格式化 ---------------- */
function getStatusLabel(value) {
  const dict = sys_normal_disable.value.find(item => item.value === value)
  return dict ? dict.label : '未知'
}

function getStatusClass(value) {
  return value === '0' ? 'on' : 'off'
}

function getListClassLabel(value) {
  const item = listClassOptions.find(option => option.value === value)
  return item ? item.label + '(' + item.value + ')' : '默认(default)'
}

function getLabelClass(listClass) {
  return 'lc-' + (listClass || 'default')
}

/** 与电脑版一致：默认样式且无自定义样式时按纯文本展示 */
function isPlainLabel(row) {
  const listClass = row.listClass
  const cssClass = row.cssClass
  return (listClass == '' || listClass == 'default' || listClass == null) && (cssClass == '' || cssClass == null)
}

function formatTime(time) {
  return time ? time.substring(0, 16) : '-'
}

/* ---------------- 表单重置 ---------------- */
function resetTypeForm() {
  typeSaving.value = false
  typeForm.value = {
    id: undefined,
    dictName: undefined,
    dictType: undefined,
    status: '0',
    remark: undefined
  }
  typeFormRef.value && typeFormRef.value.resetValidation()
}

function resetDataForm() {
  dataSaving.value = false
  dataForm.value = {
    id: undefined,
    dictLabel: undefined,
    dictValue: undefined,
    cssClass: undefined,
    listClass: 'default',
    dictSort: 0,
    status: '0',
    remark: undefined
  }
  dataFormRef.value && dataFormRef.value.resetValidation()
}

/* ---------------- 字典类型增删改 ---------------- */
function handleAddType() {
  resetTypeForm()
  typeFormTitle.value = '添加字典类型'
  typeFormVisible.value = true
}

function handleUpdateType(row) {
  resetTypeForm()
  const dictId = row && row.id
  if (!dictId) {
    showToast('未获取到字典类型编号')
    return
  }
  getType(dictId).then(res => {
    typeForm.value = res.data || {}
    typeFormTitle.value = '修改字典类型'
    typeFormVisible.value = true
  }).catch(() => {
    showToast('字典类型加载失败')
  })
}

function submitTypeForm() {
  typeFormRef.value.validate().then(() => {
    typeSaving.value = true
    const data = typeForm.value
    const request = data.id != undefined ? updateType(data) : addType(data)
    request.then(() => {
      showSuccessToast(data.id != undefined ? '修改成功' : '新增成功')
      typeFormVisible.value = false
    }).catch(() => {
      typeSaving.value = false
    })
  }).catch(() => {
    showToast('请完善必填信息')
  })
}

function handleDeleteType(row) {
  showConfirmDialog({
    title: '删除确认',
    message: '是否确认删除字典编号为"' + row.id + '"的数据项？'
  }).then(() => {
    return delType(row.id)
  }).then(() => {
    showSuccessToast('删除成功')
    refreshTypeList()
  }).catch(() => {})
}

/** 刷新字典缓存 */
function handleRefreshCache() {
  refreshCache().then(() => {
    showSuccessToast('刷新成功')
    useDictStore().cleanDict()
  }).catch(() => {})
}

/* ---------------- 字典数据增删改 ---------------- */
function handleAddData() {
  resetDataForm()
  dataForm.value.dictType = dataQuery.dictType
  dataFormTitle.value = '添加字典数据'
  dataFormVisible.value = true
}

function handleUpdateData(row) {
  const id = row && row.id
  if (!id) {
    showToast('未获取到字典数据编号')
    return
  }
  resetDataForm()
  getData(id).then(res => {
    const detail = res.data || {}
    dataForm.value = { ...detail, dictSort: Number(detail.dictSort) || 0 }
    dataFormTitle.value = '修改字典数据'
    dataFormVisible.value = true
  }).catch(() => {
    showToast('字典数据加载失败')
  })
}

function submitDataForm() {
  dataFormRef.value.validate().then(() => {
    dataSaving.value = true
    const data = { ...dataForm.value, dictSort: Number(dataForm.value.dictSort) || 0 }
    const request = data.id != undefined ? updateData(data) : addData(data)
    request.then(() => {
      useDictStore().removeDict(data.dictType)
      showSuccessToast(data.id != undefined ? '修改成功' : '新增成功')
      dataFormVisible.value = false
    }).catch(() => {
      dataSaving.value = false
    })
  }).catch(() => {
    showToast('请完善必填信息')
  })
}

function handleDeleteData(row) {
  showConfirmDialog({
    title: '删除确认',
    message: '是否确认删除字典标签为"' + row.dictLabel + '"的数据项？'
  }).then(() => {
    return delData(row.id)
  }).then(() => {
    useDictStore().removeDict(dataQuery.dictType)
    showSuccessToast('删除成功')
    refreshDataList()
  }).catch(() => {})
}

function onListClassConfirm({ selectedOptions }) {
  const option = selectedOptions && selectedOptions[0]
  dataForm.value.listClass = option ? option.value : 'default'
  listClassVisible.value = false
}

/* ---------------- 弹层关闭 ---------------- */
function closeTypeForm() {
  typeFormVisible.value = false
}

function closeDataPanel() {
  dataPanelVisible.value = false
}

function closeDataForm() {
  dataFormVisible.value = false
}

/** 面板顶部下拉手势关闭 */
const dragStartY = ref(0)

function startDragHandle(event) {
  dragStartY.value = event.touches[0].clientY
}

function endDragHandle(event, close) {
  if (event.changedTouches[0].clientY - dragStartY.value > 60) {
    close()
  }
}

onMounted(() => {
  getTypeList()
})
</script>

<style lang="scss" scoped>
.dict-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: calc(90px + env(safe-area-inset-bottom));
}

.page-body {
  padding: 12px;
}

.search-box {
  background: #fff;
  border-radius: 16px;
  padding: 8px 12px 12px;
  margin-bottom: 10px;

  .search-field {
    padding: 8px 0;
    background: transparent;

    :deep(.van-field__control) {
      font-size: 14px;
    }
  }

  .search-btn {
    min-height: 44px;
    margin-top: 6px;
  }
}

.filter-chips {
  display: flex;
  flex-wrap: nowrap;
  overflow-x: auto;
  gap: 8px;
  padding: 4px 0 12px;
  -webkit-overflow-scrolling: touch;

  .chip {
    flex-shrink: 0;
    display: inline-flex;
    align-items: center;
    min-height: 44px;
    padding: 0 14px;
    border-radius: 22px;
    background: #fff;
    color: #64748B;
    font-size: 13px;

    &.active {
      background: #3B82F6;
      color: #fff;
      font-weight: 600;
    }
  }
}

.dict-list,
.data-list {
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

.dict-card,
.data-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;
  min-width: 0;
}

.dict-card {
  .dict-head {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;
  }

  .dict-name {
    flex: 1;
    min-width: 0;
    font-size: 15px;
    font-weight: 700;
    color: #0F172A;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .dict-meta {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 12px;
    margin-top: 8px;
    font-size: 12px;
    color: #64748B;
    word-break: break-all;
  }

  .dict-remark {
    margin-top: 6px;
    font-size: 12px;
    color: #94A3B8;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.dict-foot,
.data-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-top: 10px;
  padding-top: 8px;
  border-top: 1px solid #F1F5F9;
  font-size: 12px;
  color: #94A3B8;
}

.data-card {
  .data-head {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;
  }

  .data-label {
    flex: 1;
    min-width: 0;
    font-size: 15px;
    font-weight: 700;
    color: #0F172A;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .data-meta {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 12px;
    margin-top: 8px;
    font-size: 12px;
    color: #64748B;
    word-break: break-all;
  }

  .data-remark {
    margin-top: 6px;
    font-size: 12px;
    color: #94A3B8;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.meta-item {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  min-width: 0;
}

.status-tag {
  flex-shrink: 0;
  display: inline-flex;
  align-items: center;
  padding: 1px 8px;
  border-radius: 8px;
  font-size: 12px;

  &.on {
    background: #ECFDF5;
    color: #10B981;
  }

  &.off {
    background: #FEF2F2;
    color: #EF4444;
  }
}

.label-tag {
  flex: 0 1 auto;
  padding: 1px 8px;
  border-radius: 6px;
  font-size: 13px;
  font-weight: 600;
  background: #F1F5F9;
  color: #64748B;

  &.lc-default {
    background: #F1F5F9;
    color: #64748B;
  }

  &.lc-primary {
    background: #EFF6FF;
    color: #3B82F6;
  }

  &.lc-success {
    background: #ECFDF5;
    color: #10B981;
  }

  &.lc-info {
    background: #F1F5F9;
    color: #64748B;
  }

  &.lc-warning {
    background: #FFFBEB;
    color: #F59E0B;
  }

  &.lc-danger {
    background: #FEF2F2;
    color: #EF4444;
  }
}

.foot-actions {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  flex-shrink: 0;
}

.pick-hint {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  min-height: 44px;
  padding: 0 4px;
  color: #3B82F6;
  font-size: 13px;
}

.op-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 44px;
  min-height: 44px;
  color: #3B82F6;
  font-size: 16px;

  &.danger {
    color: #EF4444;
  }
}

.load-more {
  text-align: center;
  padding: 12px 0;
  color: #3B82F6;
  font-size: 13px;
}

.list-end {
  text-align: center;
  padding: 12px 0;
  color: #94A3B8;
  font-size: 12px;
}

/* 底部操作条 */
.action-bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 20;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px calc(10px + env(safe-area-inset-bottom));
  background: rgba(255, 255, 255, 0.96);
  border-top: 1px solid #F1F5F9;

  .add-btn {
    flex: 1;
    min-height: 44px;
    font-size: 15px;
  }

  .icon-btn {
    width: 44px;
    min-height: 44px;
    color: #3B82F6;
    border-color: #BFDBFE;
    background: #EFF6FF;
  }
}

/* 表单弹层 */
.form-panel,
.data-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #F8FAFC;
}

.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  min-height: 52px;
  padding: 0 16px;
  background: #fff;
  flex-shrink: 0;

  h3 {
    margin: 0;
    font-size: 16px;
    font-weight: 700;
    color: #0F172A;
  }

  .header-text {
    display: flex;
    flex-direction: column;
    min-width: 0;
  }

  .header-sub {
    font-size: 12px;
    color: #94A3B8;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .van-icon {
    min-width: 44px;
    min-height: 44px;
    display: flex;
    align-items: center;
    justify-content: flex-end;
    color: #64748B;
  }
}

.panel-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 12px 0;

  .van-form {
    :deep(.van-field__label) {
      width: 76px;
    }

    :deep(.van-field__body) {
      min-width: 0;
    }
  }

  .status-group {
    display: flex;
    flex-wrap: wrap;
    gap: 12px;
  }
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
    min-height: 44px;
    font-size: 15px;
  }
}

/* 字典数据弹层 */
.data-panel {
  .data-search {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 10px 16px 0;
    background: #fff;
    flex-shrink: 0;

    .search-field {
      flex: 1;
      min-width: 0;
      padding: 8px 0;
      background: transparent;

      :deep(.van-field__control) {
        font-size: 14px;
      }
    }

    .search-btn {
      flex-shrink: 0;
      min-height: 44px;
      padding: 0 16px;
    }
  }

  .filter-chips {
    padding: 10px 16px 12px;
    background: #fff;
  }

  .data-list-wrap {
    flex: 1;
    min-height: 0;
    overflow-y: auto;
    -webkit-overflow-scrolling: touch;
    padding: 12px;
  }
}
</style>
