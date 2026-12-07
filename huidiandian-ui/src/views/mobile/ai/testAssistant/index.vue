<template>
  <div class="test-assistant-page">
    <mobile-page-header title="测试助手" />

    <div class="page-body">
      <!-- 步骤切换 -->
      <div class="step-chips">
        <span v-for="step in steps" :key="step.id" class="chip" :class="{ active: currentStep === step.id }"
          @click="switchStep(step.id)">
          <span class="chip-index">{{ step.id }}</span>
          <span class="chip-name">{{ step.name }}</span>
          <span class="chip-progress">{{ step.progress }}%</span>
        </span>
      </div>

      <div class="step-progress">
        <div class="progress-track">
          <div class="progress-bar" :style="{ width: currentStepProgress + '%' }"></div>
        </div>
      </div>

      <!-- 当前步骤操作按钮 -->
      <div class="step-actions">
        <van-button v-for="action in currentActions" :key="action.label" size="small" round :type="action.type"
          :plain="action.plain" :loading="action.loading" class="step-btn" @click="action.handler()">
          {{ action.label }}
        </van-button>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <div class="data-list">
          <template v-if="currentStep === 1">
            <div v-for="row in relateList" :key="row.moduleId" class="data-card">
              <div class="card-head">
                <span class="card-title">{{ row.moduleName }}</span>
                <van-tag v-if="row.autoConfig" plain type="warning">待自动配置</van-tag>
                <van-tag v-else plain type="success">已配置</van-tag>
              </div>
              <div class="card-sub">{{ row.tableName }}</div>
              <div class="info-row">
                <span class="info-label">模块分类</span>
                <span class="info-value">{{ row.subsystemName || '-' }}</span>
              </div>
              <div class="info-row">
                <span class="info-label">列表类型</span>
                <span class="info-value">{{ listTypeLabel(row.listDisplayType) }}</span>
              </div>
              <div class="info-row">
                <span class="info-label">关联模块</span>
                <span class="info-value">{{ row.relateFieldCount || 0 }} 个关联字段 / {{ row.relateModuleCount || 0 }} 个模块</span>
              </div>
              <div class="info-row">
                <span class="info-label">页签数量</span>
                <span class="info-value">{{ row.tabFieldCount || 0 }} 个</span>
              </div>
              <div class="info-row">
                <span class="info-label">左树字段</span>
                <span class="info-value">{{ row.leftTreeField || '未配置' }}</span>
              </div>
              <div class="card-foot">
                <van-button size="small" round plain type="primary" class="foot-btn" @click="toggleRelateDetail(row)">
                  {{ expandedModuleId === row.moduleId ? '收起明细' : '查看' }}
                </van-button>
                <van-button size="small" round plain type="primary" class="foot-btn" @click="showVisualColumn(row)">
                  字段维护
                </van-button>
              </div>
              <div v-if="expandedModuleId === row.moduleId" class="card-detail">
                <div class="detail-block" v-if="row.relateFields && row.relateFields.length > 0">
                  <div class="detail-title">关联字段明细</div>
                  <div v-for="(field, fIdx) in row.relateFields" :key="fIdx" class="detail-line">
                    <div class="detail-main">{{ field.columnName }}（{{ field.columnComment }}）</div>
                    <div class="detail-sub">关联模块：{{ field.relateTableName }}（{{ field.relateModuleName }}）
                      <span v-if="field.tabDisplay === '1'">[已设页签]</span>
                    </div>
                  </div>
                </div>
                <div class="detail-block" v-if="row.tabFieldNames && row.tabFieldNames.length > 0">
                  <div class="detail-title">页签字段</div>
                  <div class="detail-line">
                    <div class="detail-main">{{ row.tabFieldNames.join('、') }}</div>
                  </div>
                </div>
                <div class="detail-block" v-if="!row.relateFields || row.relateFields.length === 0">
                  <div class="detail-line">
                    <div class="detail-sub">该模块暂无关联字段</div>
                  </div>
                </div>
              </div>
            </div>
          </template>

          <template v-else-if="currentStep === 2">
            <div v-for="row in fieldGroupList" :key="row.moduleId" class="data-card">
              <div class="card-head">
                <span class="card-title">{{ row.moduleName }}</span>
                <van-tag v-if="row._aiStatus === 'running'" plain type="primary">分组中</van-tag>
                <van-tag v-else-if="row._aiStatus === 'failed'" plain type="danger">分组失败</van-tag>
                <van-tag v-else-if="hasGroups(row)" plain type="success">已分组</van-tag>
                <van-tag v-else-if="row.autoGroup" plain type="warning">待AI分组</van-tag>
                <van-tag v-else plain>无需分组</van-tag>
              </div>
              <div class="card-sub">{{ row.tableName }}</div>
              <div class="info-row">
                <span class="info-label">模块分类</span>
                <span class="info-value">{{ row.subsystemName || '-' }}</span>
              </div>
              <div class="info-row">
                <span class="info-label">字段数量</span>
                <span class="info-value">{{ row.fieldCount || 0 }} 个字段</span>
              </div>
              <div class="info-row">
                <span class="info-label">分组数量</span>
                <span class="info-value">{{ row.groupCount || 0 }} 个分组</span>
              </div>
              <div class="info-row" v-if="row.groupNames && row.groupNames.length > 0">
                <span class="info-label">分组名称</span>
                <span class="info-value">{{ row.groupNames.join('、') }}</span>
              </div>
              <div class="info-row" v-if="row._aiMsg">
                <span class="info-label">失败原因</span>
                <span class="info-value danger-text">{{ row._aiMsg }}</span>
              </div>
              <div class="card-foot">
                <van-button size="small" round type="warning" class="foot-btn solid" :disabled="!row.autoGroup"
                  @click="openFieldGroup(row)">AI 分组</van-button>
                <van-button size="small" round plain type="primary" class="foot-btn" @click="showVisualColumn(row)">
                  查看
                </van-button>
              </div>
            </div>
          </template>

          <template v-else-if="currentStep === 3">
            <div v-for="row in workflowModules" :key="row.moduleId" class="data-card">
              <div class="card-head">
                <span class="card-title">{{ row.moduleName }}</span>
                <van-tag v-if="row.isWorkflowEnabled === '1'" plain type="success">已启用</van-tag>
                <van-tag v-else-if="row._aiStatus === 'running'" plain type="primary">判定中</van-tag>
                <van-tag v-else-if="row._aiStatus === 'failed'" plain type="danger">判定失败</van-tag>
                <van-tag v-else plain>未启用</van-tag>
              </div>
              <div class="card-sub">{{ row.tableName }}</div>
              <div class="info-row">
                <span class="info-label">模块分类</span>
                <span class="info-value">{{ row.subsystemName || '-' }}</span>
              </div>
              <div class="info-row">
                <span class="info-label">模型说明</span>
                <span class="info-value">{{ row.moduleComment || '-' }}</span>
              </div>
              <div class="info-row" v-if="row.isWorkflowEnabled === '1'">
                <span class="info-label">绑定流程</span>
                <span class="info-value">{{ flowNameOf(row.flowCode) }}（{{ row.flowCode || '-' }}）</span>
              </div>
              <div class="info-row" v-if="row._aiMsg">
                <span class="info-label">失败原因</span>
                <span class="info-value danger-text">{{ row._aiMsg }}</span>
              </div>
              <div class="card-foot">
                <van-button size="small" round type="warning" class="foot-btn solid"
                  :disabled="row.isWorkflowEnabled === '1' || batchLoading || row._aiStatus === 'running'"
                  @click="toggleWorkflow(row)">
                  AI 判定
                </van-button>
              </div>
            </div>
          </template>

          <template v-else>
            <div v-for="row in testDataList" :key="row.id" class="data-card">
              <div class="card-head">
                <span class="card-title">{{ row.name }}</span>
                <span class="status-badge" :class="getStatusClass(row.status)">{{ row.status }}</span>
              </div>
              <div class="card-sub">{{ row.tableName }}</div>
              <div class="info-row">
                <span class="info-label">模块分类</span>
                <span class="info-value">{{ row.typeName || '-' }}</span>
              </div>
              <div class="info-row">
                <span class="info-label">数据数量</span>
                <span class="info-value">{{ row.dataNums || 0 }} 条</span>
              </div>
              <div class="progress-track small">
                <div class="progress-bar" :style="{ width: row.progress + '%', backgroundColor: getStatusColor(row.status) }"></div>
              </div>
              <div class="card-foot">
                <van-button size="small" round type="primary" class="foot-btn solid" @click="openGenerateForm(row)">
                  生成
                </van-button>
                <van-button size="small" round plain type="success" class="foot-btn" @click="showModulePage(row)">
                  查看
                </van-button>
                <van-button size="small" round plain type="danger" class="foot-btn" @click="removeModuleTestData(row)">
                  清空
                </van-button>
              </div>
            </div>
          </template>

          <van-loading v-if="listLoading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!listLoading && currentListCount === 0" :description="emptyText" />
          <div v-if="hasMore && !listLoading" class="load-more" @click="loadMore">加载更多</div>
        </div>
      </van-pull-refresh>
    </div>

    <!-- 配置左树字段 -->
    <van-popup v-model:show="leftTreeOpen" position="bottom" round :style="{ height: '85%' }" @closed="handleLeftTreeClosed">
      <div class="panel">
        <div class="panel-header" @touchstart.passive="onTouchStart" @touchmove.passive="onTouchMove" @touchend.passive="onTouchEnd">
          <h3 class="panel-title">配置左树字段</h3>
          <van-icon name="cross" size="18" @click="leftTreeOpen = false" />
        </div>
        <div class="panel-tip">
          将为下列未设置左树显示字段的模块，把第一个数据源为分类树且选项超过两个的选择类字段设置为左树显示。
        </div>
        <div class="panel-body">
          <div v-for="(row, index) in leftTreeList" :key="row.columnId || index" class="panel-card">
            <div class="panel-card-head">
              <span class="panel-card-title">{{ row.moduleName }}</span>
              <span class="panel-card-remove" @click="removeLeftTreeRow(index, row)">移除</span>
            </div>
            <div class="info-row">
              <span class="info-label">模块分类</span>
              <span class="info-value">{{ row.subsystemName || '-' }}</span>
            </div>
            <div class="info-row">
              <span class="info-label">左树字段</span>
              <span class="info-value">{{ row.columnComment }}（{{ row.columnName }}）</span>
            </div>
            <div class="info-row">
              <span class="info-label">组件</span>
              <span class="info-value">{{ componentLabel(row.componentType) }}</span>
            </div>
            <div class="info-row">
              <span class="info-label">选项数</span>
              <span class="info-value">{{ row.optionCount }}</span>
            </div>
          </div>
          <van-empty v-if="leftTreeList.length === 0" description="已移除全部模块，如需配置请重新打开" />
        </div>
        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="leftTreeOpen = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="leftTreeConfiguring"
            :disabled="leftTreeList.length === 0" @click="confirmLeftTreeConfig">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 配置左图字段 -->
    <van-popup v-model:show="leftImageOpen" position="bottom" round :style="{ height: '85%' }" @closed="handleLeftImageClosed">
      <div class="panel">
        <div class="panel-header" @touchstart.passive="onTouchStart" @touchmove.passive="onTouchMove" @touchend.passive="onTouchEnd">
          <h3 class="panel-title">配置左图字段</h3>
          <van-icon name="cross" size="18" @click="leftImageOpen = false" />
        </div>
        <div class="panel-tip">
          将为下列列表展示形式需要图片且未配置图片字段的模块，把第一个图片上传字段设置为图片字段。
        </div>
        <div class="panel-body">
          <div v-for="(row, index) in leftImageList" :key="row.moduleId || index" class="panel-card">
            <div class="panel-card-head">
              <span class="panel-card-title">{{ row.moduleName }}</span>
              <span class="panel-card-remove" @click="removeLeftImageRow(index, row)">移除</span>
            </div>
            <div class="info-row">
              <span class="info-label">模块分类</span>
              <span class="info-value">{{ row.subsystemName || '-' }}</span>
            </div>
            <div class="info-row">
              <span class="info-label">列表类型</span>
              <span class="info-value">{{ listTypeLabel(row.listDisplayType) }}</span>
            </div>
            <div class="info-row">
              <span class="info-label">左图字段</span>
              <span class="info-value">{{ row.columnComment }}（{{ row.columnName }}）</span>
            </div>
            <div class="info-row">
              <span class="info-label">组件</span>
              <span class="info-value">{{ componentLabel(row.componentType) }}</span>
            </div>
          </div>
          <van-empty v-if="leftImageList.length === 0" description="已移除全部模块，如需配置请重新打开" />
        </div>
        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="leftImageOpen = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="leftImageConfiguring"
            :disabled="leftImageList.length === 0" @click="confirmLeftImageConfig">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- AI 字段分组 -->
    <van-popup v-model:show="fieldGroupOpen" position="bottom" round :style="{ height: '90%' }" @closed="handleFieldGroupClosed">
      <div class="panel">
        <div class="panel-header" @touchstart.passive="onTouchStart" @touchmove.passive="onTouchMove" @touchend.passive="onTouchEnd">
          <h3 class="panel-title">AI 字段分组 · {{ fieldGroupRow ? fieldGroupRow.moduleName : '' }}</h3>
          <van-icon name="cross" size="18" @click="closeFieldGroup" />
        </div>
        <div class="panel-body">
          <div v-if="fieldGroupState.error" class="panel-alert error">{{ fieldGroupState.error }}</div>
          <div v-else-if="fieldGroupState.groups.length > 0" class="panel-alert success">
            AI 已返回 {{ fieldGroupState.groups.length }} 个分组，可直接应用，或修改提问内容后重新生成
          </div>
          <van-field v-model="fieldGroupState.question" label="提问内容" type="textarea" rows="8" autosize
            :readonly="fieldGroupState.generating" placeholder="正在加载提问内容..." class="stack-field" />
          <van-field v-model="fieldGroupState.result" label="返回结果" type="textarea" rows="6" autosize readonly
            :placeholder="fieldGroupState.generating ? 'AI 正在生成分组方案...' : 'AI 返回的 JSON 分组数据'" class="stack-field" />
          <div v-if="fieldGroupState.groups.length > 0" class="preview-block">
            <div class="preview-title">分组预览</div>
            <div v-for="(group, gIdx) in fieldGroupState.groups" :key="gIdx" class="preview-line">
              <span class="preview-name">{{ group.name }}</span>
              <span class="preview-count">{{ group.columns.length }} 个字段</span>
              <span class="preview-fields">{{ formatGroupFields(group.columns) }}</span>
            </div>
          </div>
        </div>
        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="closeFieldGroup">取消</van-button>
          <van-button v-if="fieldGroupState.generating" round block type="warning" class="footer-btn"
            @click="pauseFieldGroup">暂停生成</van-button>
          <van-button v-else round block type="primary" class="footer-btn" :disabled="!fieldGroupState.question"
            @click="startFieldGroup">{{ fieldGroupState.paused ? '继续执行' : '执行生成' }}</van-button>
          <van-button round block type="success" class="footer-btn" :loading="fieldGroupState.applying"
            :disabled="fieldGroupState.groups.length === 0 || fieldGroupState.generating" @click="applyFieldGroups">应用分组</van-button>
        </div>
      </div>
    </van-popup>

    <!-- AI 工作流判定 -->
    <van-popup v-model:show="workflowOpen" position="bottom" round :style="{ height: '90%' }" @closed="handleWorkflowClosed">
      <div class="panel">
        <div class="panel-header" @touchstart.passive="onTouchStart" @touchmove.passive="onTouchMove" @touchend.passive="onTouchEnd">
          <h3 class="panel-title">AI 判定工作流 · {{ workflowBatchName }}</h3>
          <van-icon name="cross" size="18" @click="closeWorkflow" />
        </div>
        <div class="panel-body">
          <div v-if="workflowState.error" class="panel-alert error">{{ workflowState.error }}</div>
          <div v-else-if="workflowState.decisions.length > 0" class="panel-alert success">
            AI 已返回 {{ workflowState.decisions.length }} 个模块的判定，可调整后应用
          </div>
          <van-field v-model="workflowState.question" label="提问内容" type="textarea" rows="7" autosize
            :readonly="workflowState.generating" placeholder="正在加载提问内容..." class="stack-field" />
          <van-field v-model="workflowState.result" label="返回结果" type="textarea" rows="5" autosize readonly
            :placeholder="workflowState.generating ? 'AI 正在判定各模块是否需要开启工作流...' : 'AI 返回的 JSON 判定数据'" class="stack-field" />
          <div v-if="workflowState.decisions.length > 0" class="preview-block">
            <div class="preview-title">判定结果（可人工调整）</div>
            <div v-for="(row, rIdx) in workflowState.decisions" :key="rIdx" class="decision-card">
              <div class="decision-head">
                <span class="decision-name">{{ row.moduleName }}</span>
                <van-switch v-model="row.enableWorkflow" size="20px" :disabled="workflowState.applying"
                  @change="onEnableChange(row)" />
              </div>
              <van-field v-if="row.enableWorkflow" :model-value="flowLabel(row.flowCode)" label="绑定流程" readonly
                is-link placeholder="选择流程" class="stack-field" @click="openFlowPicker(rIdx)" />
              <div class="decision-reason">{{ row.reason || '无建议原因' }}</div>
            </div>
          </div>
        </div>
        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="closeWorkflow">取消</van-button>
          <van-button v-if="workflowState.generating" round block type="warning" class="footer-btn"
            @click="pauseWorkflow">暂停生成</van-button>
          <van-button v-else round block type="primary" class="footer-btn" :disabled="!workflowState.question"
            @click="startWorkflow">{{ workflowState.paused ? '继续执行' : '执行生成' }}</van-button>
          <van-button round block type="success" class="footer-btn" :loading="workflowState.applying"
            :disabled="workflowState.decisions.length === 0 || workflowState.generating" @click="applyDecisions">应用判定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 流程选择 -->
    <van-popup v-model:show="flowPickerOpen" position="bottom" round>
      <van-picker :columns="flowOptions" :model-value="flowPickerValue" title="选择绑定流程"
        @confirm="onFlowPickerConfirm" @cancel="flowPickerOpen = false" />
    </van-popup>

    <!-- 生成测试数据 -->
    <van-popup v-model:show="generateOpen" position="bottom" round :style="{ height: '60%' }" @closed="handleGenerateClosed">
      <div class="panel">
        <div class="panel-header" @touchstart.passive="onTouchStart" @touchmove.passive="onTouchMove" @touchend.passive="onTouchEnd">
          <h3 class="panel-title">生成测试数据 · {{ generateRow ? generateRow.name : '' }}</h3>
          <van-icon name="cross" size="18" @click="generateOpen = false" />
        </div>
        <div class="panel-body">
          <div class="panel-alert info">
            将为模块「{{ generateRow ? generateRow.name : '' }}」生成测试数据，提交后系统会按提示词生成数据并自动创建列表页面。
          </div>
          <van-field v-model="generateCount" type="digit" label="生成条数" placeholder="请输入生成条数" required
            class="stack-field" />
        </div>
        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="generateOpen = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="generating" @click="submitGenerate">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 查看返回结果 -->
    <van-popup v-model:show="resultOpen" position="bottom" round :style="{ height: '80%' }" @closed="resultOpen = false">
      <div class="panel">
        <div class="panel-header" @touchstart.passive="onTouchStart" @touchmove.passive="onTouchMove" @touchend.passive="onTouchEnd">
          <h3 class="panel-title">{{ resultTitle }}</h3>
          <van-icon name="cross" size="18" @click="resultOpen = false" />
        </div>
        <div class="panel-body">
          <div class="result-text">{{ resultContent || '暂无内容' }}</div>
        </div>
        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="resultOpen = false">关闭</van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup name="MobileAiTestAssistant">
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { showToast, showSuccessToast, showConfirmDialog } from 'vant'
import request from '@/utils/request'
import { getToken } from '@/utils/auth'
import { getAppPath } from '@/utils/huidiandian'
import { getModelTable, listModelColumnWithParam } from '@/api/lowCode/model'
import { listPageSource, publishPageVersion, getNextVersion } from '@/api/lowCode/dynamicPage'
import { listModelData, updateModelData } from '@/api/lowCode/data'
import {
  buildSfcTemplate, buildAgentListSfcFromModelColumns, buildSubListSfcTemplate, isSubTableModel
} from '@/utils/sfcGenerator'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

const router = useRouter()

/** 字段智能分组提示词 ID（与电脑版一致） */
const FIELD_GROUP_PROMPT_ID = '320000000000000023'
/** 测试数据生成提示词 ID（与电脑版一致） */
const TEST_DATA_PROMPT_ID = '317189421122326528'
/** 生成测试数据默认条数 */
const DEFAULT_TEST_DATA_COUNT = 10

const steps = ref([
  { id: 1, name: '检查关联模块', progress: 0 },
  { id: 2, name: '设置字段分组', progress: 0 },
  { id: 3, name: '配置工作流', progress: 0 },
  { id: 4, name: '添加测试数据', progress: 0 }
])
const currentStep = ref(1)

const listLoading = ref(false)
const refreshing = ref(false)
const batchLoading = ref(false)

// 第一步：检查关联模块
const relateList = ref([])
const expandedModuleId = ref(null)

// 第二步：字段分组
const fieldGroupList = ref([])

// 第三步：工作流
const workflowModules = ref([])
const flowList = ref([])
const workflowTargets = ref([])

// 第四步：测试数据
const testDataList = ref([])
const testDataTotal = ref(0)
const pageNum = ref(1)
const pageSize = 10

// 配置左树字段
const leftTreeOpen = ref(false)
const leftTreeLoading = ref(false)
const leftTreeConfiguring = ref(false)
const leftTreeList = ref([])

// 配置左图字段
const leftImageOpen = ref(false)
const leftImageLoading = ref(false)
const leftImageConfiguring = ref(false)
const leftImageList = ref([])

// AI 分组
const fieldGroupOpen = ref(false)
const fieldGroupRow = ref(null)
const fieldGroupState = reactive({
  question: '', result: '', generating: false, paused: false, applying: false, error: '', groups: [], taskId: ''
})

// AI 判定
const workflowOpen = ref(false)
const workflowState = reactive({
  question: '', result: '', generating: false, paused: false, applying: false, error: '', decisions: [], taskId: ''
})

// 流程选择
const flowPickerOpen = ref(false)
const flowPickerValue = ref([])
const flowPickerRowIndex = ref(-1)

// 生成测试数据
const generateOpen = ref(false)
const generateRow = ref(null)
const generateCount = ref(DEFAULT_TEST_DATA_COUNT)
const generating = ref(false)
const relateLoading = ref(false)

// 返回结果查看
const resultOpen = ref(false)
const resultTitle = ref('')
const resultContent = ref('')

// 弹层关闭后是否需要刷新背后数据
let needReload = false
// 弹层手势关闭
const touchStartY = ref(0)

const listTypeLabels = {
  table: '常规',
  timeline: '时间轴',
  calendar: '日历',
  gantt: '甘特图',
  gallery: '画廊',
  'image-text': '图文',
  'text-only': '题文',
  card: '卡片',
  collapse: '折叠面板'
}

const componentTypeLabels = {
  select: '下拉选择',
  radio: '单选',
  cascader: '级联选择',
  'tree-select': '树选择',
  'image-upload': '图片上传',
  video: '视频'
}

const currentStepProgress = computed(() => {
  const step = steps.value.find(s => s.id === currentStep.value)
  return step ? step.progress : 0
})

const currentListCount = computed(() => {
  if (currentStep.value === 1) return relateList.value.length
  if (currentStep.value === 2) return fieldGroupList.value.length
  if (currentStep.value === 3) return workflowModules.value.length
  return testDataList.value.length
})

const hasMore = computed(() => currentStep.value === 4 && testDataList.value.length < testDataTotal.value)

const emptyText = computed(() => {
  const step = steps.value.find(s => s.id === currentStep.value)
  return step ? `暂无${step.name}数据` : '暂无数据'
})

const workflowBatchName = computed(() => {
  const first = workflowTargets.value[0]
  return first ? first.subsystemName : ''
})

const flowOptions = computed(() => flowList.value.map(f => ({
  text: `${f.flowName}（${f.flowCode}）`,
  value: f.flowCode
})))

const currentActions = computed(() => {
  if (currentStep.value === 1) {
    return [
      {
        label: '批量配置选项卡', type: 'primary', plain: false, loading: batchLoading.value,
        handler: runBatchAutoConfig
      },
      {
        label: '配置左树字段', type: 'primary', plain: true, loading: leftTreeLoading.value,
        handler: openLeftTreeConfig
      },
      {
        label: '配置左图字段', type: 'primary', plain: true, loading: leftImageLoading.value,
        handler: openLeftImageConfig
      }
    ]
  }
  if (currentStep.value === 2) {
    return [
      {
        label: 'AI 分组批量操作', type: 'warning', plain: false, loading: batchLoading.value,
        handler: runBatchAiGroup
      }
    ]
  }
  if (currentStep.value === 3) {
    return [
      {
        label: 'AI 判定批量操作', type: 'warning', plain: false, loading: batchLoading.value,
        handler: runBatchAiJudge
      }
    ]
  }
  return [
    { label: '配置关联数据', type: 'primary', plain: false, loading: relateLoading.value, handler: configureRelateData },
    { label: '清空全部测试数据', type: 'danger', plain: true, loading: false, handler: clearAllTestData }
  ]
})

/** 简易延时 */
function sleep(ms) {
  return new Promise(resolve => setTimeout(resolve, ms))
}

/** 切换步骤 */
function switchStep(stepId) {
  if (currentStep.value === stepId) return
  currentStep.value = stepId
  expandedModuleId.value = null
  loadCurrentList()
}

/** 加载当前步骤数据 */
function loadCurrentList() {
  if (currentStep.value === 1) {
    loadRelateList()
  } else if (currentStep.value === 2) {
    loadFieldGroupList()
  } else if (currentStep.value === 3) {
    loadWorkflowList()
  } else {
    loadTestDataList(true)
  }
}

function onRefresh() {
  refreshing.value = true
  if (currentStep.value === 4) {
    loadTestDataList(true)
  } else {
    loadCurrentList()
  }
}

function stopRefresh() {
  listLoading.value = false
  refreshing.value = false
}

// ===================== 步骤进度（后端 sys_config 持久化） =====================

/** 从后端加载各步骤已记录的进度 */
async function loadStepProgress() {
  try {
    const res = await request({ url: '/sysintro/assist/step/progress', method: 'get' })
    if (res.code === 200 && res.data) {
      Object.entries(res.data).forEach(([stepId, progress]) => {
        const step = steps.value.find(s => s.id === Number(stepId))
        if (step) step.progress = Number(progress) || 0
      })
    }
  } catch (error) {
    console.error('加载步骤进度失败:', error)
  }
}

/** 步骤完成：通知后端记录进度并更新本地 */
async function markStepFinished(stepId) {
  const step = steps.value.find(s => s.id === stepId)
  try {
    const res = await request({ url: `/sysintro/assist/step/finish/${stepId}`, method: 'post' })
    if (res.code === 200) {
      if (step) step.progress = 100
    } else {
      console.warn('记录步骤进度失败:', res.msg)
    }
  } catch (error) {
    console.error('记录步骤进度失败:', error)
  }
}

// ===================== 第一步：检查关联模块 =====================

/** 加载检查关联模块列表 */
async function loadRelateList() {
  listLoading.value = true
  try {
    const res = await request({ url: '/sysintro/module/relate/check/list', method: 'get' })
    if (res.code === 200 && res.data) {
      relateList.value = res.data
    } else {
      relateList.value = []
      showToast(res.msg || '加载关联检查列表失败')
    }
  } catch (error) {
    console.error('加载关联检查列表失败:', error)
    relateList.value = []
    showToast('加载关联检查列表失败')
  } finally {
    stopRefresh()
  }
}

/** 展开或收起模块关联明细 */
function toggleRelateDetail(row) {
  expandedModuleId.value = expandedModuleId.value === row.moduleId ? null : row.moduleId
}

/** 检查关联模块批量操作：自动配置选项卡 */
async function runBatchAutoConfig() {
  if (relateList.value.length === 0) {
    await loadRelateList()
  }
  const pending = relateList.value.filter(m => m.autoConfig)
  if (pending.length === 0) {
    showToast('没有满足自动配置条件的模块：需有2个及以上关联到业务模块的字段且均未设置选项卡显示')
    markStepFinished(1)
    return
  }
  const totalFields = pending.reduce((sum, m) => sum + (m.relateFieldCount || 0), 0)
  const moduleText = pending.slice(0, 3).map(m => `「${m.moduleName}」(${m.relateFieldCount}个字段)`).join('、')
  try {
    await showConfirmDialog({
      title: '检查关联模块批量操作',
      message: `将为 ${pending.length} 个模块的 ${totalFields} 个相关字段自动开启选项卡显示：\n` +
        moduleText + (pending.length > 3 ? ` 等 ${pending.length} 个模块` : '')
    })
  } catch {
    return
  }
  batchLoading.value = true
  try {
    const res = await request({ url: '/sysintro/module/relate/autoConfigTab', method: 'post' })
    if (res.code === 200 && res.data) {
      const data = res.data
      showSuccessToast(`自动配置完成：${data.moduleCount || 0} 个模块共 ${data.fieldCount || 0} 个字段已设置为选项卡显示`)
      markStepFinished(1)
    } else {
      showToast(res.msg || '自动配置失败')
    }
    await loadRelateList()
  } catch (error) {
    console.error('自动配置选项卡失败:', error)
    showToast('自动配置选项卡失败')
  } finally {
    batchLoading.value = false
  }
}

/** 列表展示形式中文名 */
function listTypeLabel(type) {
  return listTypeLabels[type] || type || '常规'
}

/** 组件类型中文名 */
function componentLabel(type) {
  return componentTypeLabels[type] || type || '-'
}

/** 打开模块可视化字段维护 */
function showVisualColumn(row) {
  router.push(getAppPath('/columns/model/visualColumn/' + row.moduleId))
}

// ===================== 配置左树字段 =====================

/** 打开左树字段配置弹层：先查询待配置的模块与字段清单 */
async function openLeftTreeConfig() {
  leftTreeLoading.value = true
  try {
    const res = await request({ url: '/sysintro/module/tree/check/list', method: 'get' })
    if (res.code === 200 && res.data && res.data.length > 0) {
      leftTreeList.value = res.data
      needReload = false
      leftTreeOpen.value = true
    } else {
      showToast(res.code === 200
        ? '所有业务模块均已设置左树显示字段，或没有可配置的选择类字段'
        : (res.msg || '获取左树字段检查列表失败'))
    }
  } catch (error) {
    console.error('获取左树字段检查列表失败:', error)
    showToast('获取左树字段检查列表失败')
  } finally {
    leftTreeLoading.value = false
  }
}

/** 弹层内移除模块：确认配置时仅对剩余模块生效 */
function removeLeftTreeRow(index, row) {
  leftTreeList.value.splice(index, 1)
  showToast(`已移除「${row.moduleName}」，确定时将跳过该模块`)
}

/** 确认批量配置左树字段 */
async function confirmLeftTreeConfig() {
  leftTreeConfiguring.value = true
  try {
    const res = await request({
      url: '/sysintro/module/tree/config',
      method: 'post',
      data: leftTreeList.value.map(r => r.columnId)
    })
    if (res.code === 200) {
      const count = res.data && res.data.moduleCount != null ? res.data.moduleCount : leftTreeList.value.length
      showSuccessToast(`已为 ${count} 个模块配置左树显示`)
      needReload = true
      leftTreeOpen.value = false
    } else {
      showToast(res.msg || '配置左树字段失败')
    }
  } catch (error) {
    console.error('配置左树字段失败:', error)
    showToast('配置左树字段失败')
  } finally {
    leftTreeConfiguring.value = false
  }
}

/** 左树配置弹层关闭后刷新背后数据 */
function handleLeftTreeClosed() {
  leftTreeConfiguring.value = false
  touchStartY.value = 0
  if (needReload) {
    needReload = false
    loadCurrentList()
  }
}

// ===================== 配置左图字段 =====================

/** 打开左图字段配置弹层：先查询待配置的模块与字段清单 */
async function openLeftImageConfig() {
  leftImageLoading.value = true
  try {
    const res = await request({ url: '/sysintro/module/image/check/list', method: 'get' })
    if (res.code === 200 && res.data && res.data.length > 0) {
      leftImageList.value = res.data
      needReload = false
      leftImageOpen.value = true
    } else {
      showToast(res.code === 200
        ? '列表展示形式需要图片的模块均已配置图片字段，或当前没有可配置的图片字段'
        : (res.msg || '获取左图字段检查列表失败'))
    }
  } catch (error) {
    console.error('获取左图字段检查列表失败:', error)
    showToast('获取左图字段检查列表失败')
  } finally {
    leftImageLoading.value = false
  }
}

/** 弹层内移除模块：确认配置时仅对剩余模块生效 */
function removeLeftImageRow(index, row) {
  leftImageList.value.splice(index, 1)
  showToast(`已移除「${row.moduleName}」，确定时将跳过该模块`)
}

/** 确认批量配置左图字段 */
async function confirmLeftImageConfig() {
  leftImageConfiguring.value = true
  try {
    const res = await request({
      url: '/sysintro/module/image/config',
      method: 'post',
      data: leftImageList.value.map(r => r.moduleId)
    })
    if (res.code === 200) {
      const count = res.data && res.data.moduleCount != null ? res.data.moduleCount : leftImageList.value.length
      showSuccessToast(`已为 ${count} 个模块配置图片字段`)
      needReload = true
      leftImageOpen.value = false
    } else {
      showToast(res.msg || '配置左图字段失败')
    }
  } catch (error) {
    console.error('配置左图字段失败:', error)
    showToast('配置左图字段失败')
  } finally {
    leftImageConfiguring.value = false
  }
}

/** 左图配置弹层关闭后刷新背后数据 */
function handleLeftImageClosed() {
  leftImageConfiguring.value = false
  touchStartY.value = 0
  if (needReload) {
    needReload = false
    loadCurrentList()
  }
}

// ===================== 第二步：设置字段分组 =====================

/** 加载字段分组检查列表（保留旧行执行状态） */
async function loadFieldGroupList() {
  listLoading.value = true
  try {
    const res = await request({ url: '/sysintro/module/fieldGroup/check/list', method: 'get' })
    if (res.code === 200 && res.data) {
      const prevMap = new Map(fieldGroupList.value.map(row => [row.moduleId, { s: row._aiStatus, m: row._aiMsg }]))
      fieldGroupList.value = (res.data || []).map(row => {
        const prev = prevMap.get(row.moduleId)
        return prev ? { ...row, _aiStatus: prev.s, _aiMsg: prev.m } : { ...row, _aiStatus: '' }
      })
    } else {
      fieldGroupList.value = []
      showToast(res.msg || '加载字段分组列表失败')
    }
  } catch (error) {
    console.error('加载字段分组列表失败:', error)
    fieldGroupList.value = []
    showToast('加载字段分组列表失败')
  } finally {
    stopRefresh()
  }
}

/** 模块是否已配置字段分组 */
function hasGroups(row) {
  return Array.isArray(row.groupNames) && row.groupNames.length > 0
}

/** AI 分组批量操作：逐个模块自动执行并展示结果 */
async function runBatchAiGroup() {
  if (fieldGroupList.value.length === 0) {
    await loadFieldGroupList()
  }
  const pending = fieldGroupList.value.filter(m => m.autoGroup)
  if (pending.length === 0) {
    showToast('没有满足 AI 分组条件的模块：需业务字段不少于 9 个且尚未配置分组')
    markStepFinished(2)
    return
  }
  const moduleText = pending.slice(0, 3).map(m => `「${m.moduleName}」(${m.fieldCount}个字段)`).join('、')
  try {
    await showConfirmDialog({
      title: 'AI 分组批量操作',
      message: `将为 ${pending.length} 个模块逐个调用 AI 生成字段分组并自动应用：\n` +
        moduleText + (pending.length > 3 ? ` 等 ${pending.length} 个模块` : '') +
        '\n\n执行过程中可在弹层内点击「暂停生成」停止。'
    })
  } catch {
    return
  }
  batchLoading.value = true
  let successCount = 0
  const failList = []
  try {
    for (const row of pending) {
      row._aiStatus = 'running'
      row._aiMsg = ''
      const result = await waitFieldGroupResult(row)
      if (result.success) {
        // 应用成功：弹层由弹层自身关闭，稍作停顿再进入下一个模块
        row._aiStatus = 'success'
        successCount++
        await sleep(450)
      } else if (result.aborted) {
        row._aiStatus = ''
        failList.push({ moduleName: row.moduleName, msg: '已手动暂停批量执行' })
        break
      } else {
        row._aiStatus = 'failed'
        row._aiMsg = result.msg || '执行失败'
        failList.push({ moduleName: row.moduleName, msg: row._aiMsg })
        closeFieldGroup()
        await sleep(450)
      }
    }
  } finally {
    batchLoading.value = false
    fieldGroupOpen.value = false
    await loadFieldGroupList()
  }
  const summary = `成功 ${successCount} 个，失败 ${failList.length} 个` +
    (failList.length > 0 ? '：' + failList.map(f => `\n「${f.moduleName}」${f.msg}`).join('') : '')
  if (successCount > 0 && failList.length === 0) {
    showSuccessToast(`AI 分组完成：${successCount} 个模块已设置字段分组`)
    markStepFinished(2)
    return
  }
  if (successCount > 0) {
    markStepFinished(2)
  }
  showResult('AI 分组批量操作完成', summary + '\n\n失败模块可点击模块卡片内「AI 分组」单独处理。')
}

/** 打开单模块 AI 分组弹层（人工模式） */
function openFieldGroup(row) {
  row._aiStatus = 'running'
  row._aiMsg = ''
  fieldGroupResolve = null
  openFieldGroupPopup({ ...row })
}

/** 打开 AI 分组弹层并加载提问内容 */
function openFieldGroupPopup(row) {
  fieldGroupRow.value = row
  resetFieldGroupState()
  needReload = false
  fieldGroupOpen.value = true
  loadFieldGroupQuestion(row)
}

/** 重置 AI 分组弹层状态 */
function resetFieldGroupState() {
  abortFieldGroupStream()
  fieldGroupState.question = ''
  fieldGroupState.result = ''
  fieldGroupState.generating = false
  fieldGroupState.paused = false
  fieldGroupState.applying = false
  fieldGroupState.error = ''
  fieldGroupState.groups = []
  fieldGroupState.taskId = ''
}

/** 加载 AI 分组提问内容并自动发送给 AI */
async function loadFieldGroupQuestion(row) {
  const fieldListText = buildFieldListText(row.fields)
  let content = ''
  try {
    const res = await request({
      url: '/ai/prompt/detail',
      method: 'get',
      params: { id: FIELD_GROUP_PROMPT_ID, moduleId: row.moduleId }
    })
    if (res.code === 200 && res.content) {
      content = res.content
    }
  } catch (error) {
    console.error('获取 AI 分组提示词失败:', error)
  }
  if (!content) {
    content = `请为模块「${row.moduleName}」的表单字段设计「字段分组」。

待分组的字段清单（columnName(中文注释:组件类型)）：
${fieldListText}

分组要求：依据字段业务语义分组，每组 3～8 个字段；组名用简短中文（4～10 字）；字段清单中每个字段必须且只能出现在一个分组中；零散难以归类的字段放入「其他信息」组。

输出硬性约束：只返回一个 JSON 数组，禁止 Markdown 代码块与任何解释文字；数组元素结构为 [{"name": "组名", "columns": ["columnName1", "columnName2"]}]；columns 中的值必须是字段清单里的 columnName。`
  }
  fieldGroupState.question = content.replace('{{FIELD_LIST}}', fieldListText)
  await startFieldGroup()
}

/** 构建注入提示词的字段清单文本 */
function buildFieldListText(fields) {
  if (!fields || fields.length === 0) {
    return '（无字段）'
  }
  return fields
    .map(f => `${f.columnName}(${f.columnComment || f.columnName}:${f.componentType || 'input'})`)
    .join('\n')
}

/** 执行/继续执行 AI 分组 */
async function startFieldGroup() {
  if (!fieldGroupState.question) {
    showToast('提问内容不能为空')
    return
  }
  if (fieldGroupAbort) {
    fieldGroupAbort.abort()
    fieldGroupAbort = null
  }
  fieldGroupAbort = new AbortController()
  fieldGroupState.taskId = 'field_group_' + (fieldGroupRow.value ? fieldGroupRow.value.moduleId : '') +
    '_' + Date.now() + '_' + Math.random().toString(36).substring(2, 9)
  fieldGroupState.generating = true
  fieldGroupState.paused = false
  fieldGroupState.error = ''
  fieldGroupState.groups = []
  fieldGroupState.result = ''
  await runAiStream('field_group', fieldGroupState, fieldGroupAbort)
}

/** 暂停生成 */
function pauseFieldGroup() {
  if (fieldGroupAbort) {
    fieldGroupAbort.abort()
    fieldGroupAbort = null
  }
  fieldGroupState.generating = false
  fieldGroupState.paused = true
  showToast('已暂停生成，可点击「继续执行」重新生成')
}

/** 解析 AI 返回的分组 JSON */
function parseFieldGroups() {
  const rawGroups = extractJsonArray(fieldGroupState.result)
  if (!rawGroups || rawGroups.length === 0) {
    fieldGroupState.error = 'AI 返回内容无法解析为分组 JSON，可修改提问内容后重新生成'
    fieldGroupState.groups = []
    return
  }
  fieldGroupState.groups = rawGroups
    .map(g => ({
      name: String(g && g.name != null ? g.name : '').trim(),
      columns: (g && Array.isArray(g.columns) ? g.columns : []).map(String).filter(Boolean)
    }))
    .filter(g => g.name && g.columns.length > 0)
  if (fieldGroupState.groups.length === 0) {
    fieldGroupState.error = 'AI 分组结果为空，可修改提问内容后重新生成'
  }
}

/** 分组预览字段文本：columnName 转中文注释 */
function formatGroupFields(columns) {
  const fieldMap = {}
  ;(fieldGroupRow.value?.fields || []).forEach(f => {
    fieldMap[f.columnName] = f.columnComment || f.columnName
  })
  const names = columns.slice(0, 3).map(c => fieldMap[c] || c)
  return names.join('、') + (columns.length > 3 ? ` 等 ${columns.length} 个` : '')
}

/** 应用分组（silent 为批量模式：跳过确认与成功提示，直接落库） */
async function applyFieldGroups(silent = false) {
  if (fieldGroupState.groups.length === 0) return
  if (!silent) {
    try {
      await showConfirmDialog({
        title: '应用字段分组',
        message: `确定为模块「${fieldGroupRow.value.moduleName}」应用 ${fieldGroupState.groups.length} 个字段分组？系统将插入分组标题行并重排字段顺序。`
      })
    } catch {
      return
    }
  }
  fieldGroupState.applying = true
  try {
    const res = await request({
      url: '/sysintro/module/fieldGroup/save',
      method: 'post',
      data: {
        moduleId: fieldGroupRow.value.moduleId,
        groups: fieldGroupState.groups.map(g => ({ name: g.name, columns: g.columns }))
      }
    })
    if (res.code === 200) {
      if (!silent) {
        showSuccessToast(`「${fieldGroupRow.value.moduleName}」分组应用成功：${res.data?.groupCount || fieldGroupState.groups.length} 个分组`)
      }
      const target = fieldGroupList.value.find(m => m.moduleId === fieldGroupRow.value.moduleId)
      if (target) {
        target._aiStatus = 'success'
        target._aiMsg = ''
      }
      needReload = true
      markStepFinished(2)
      fieldGroupOpen.value = false
    } else {
      fieldGroupState.error = res.msg || '应用分组失败'
      if (silent) {
        showToast(fieldGroupState.error)
      }
    }
  } catch (error) {
    console.error('应用分组失败:', error)
    fieldGroupState.error = '应用分组失败'
    if (silent) {
      showToast(fieldGroupState.error)
    }
  } finally {
    fieldGroupState.applying = false
  }
}

/** 关闭 AI 分组弹层 */
function closeFieldGroup() {
  if (fieldGroupAbort) {
    fieldGroupAbort.abort()
    fieldGroupAbort = null
  }
  fieldGroupState.generating = false
  fieldGroupOpen.value = false
}

/** AI 分组弹层关闭后刷新背后数据并清理行状态 */
function handleFieldGroupClosed() {
  touchStartY.value = 0
  if (fieldGroupRow.value) {
    const target = fieldGroupList.value.find(m => m.moduleId === fieldGroupRow.value.moduleId)
    if (target && target._aiStatus === 'running' && !needReload) {
      target._aiStatus = ''
      target._aiMsg = ''
    }
  }
  if (needReload) {
    needReload = false
    loadFieldGroupList()
  }
}

/** 等待单模块 AI 分组执行完成（批量模式使用） */
function waitFieldGroupResult(row) {
  return new Promise(resolve => {
    fieldGroupResolve = resolve
    openFieldGroupPopup({ ...row })
  })
}

// ===================== 第三步：配置工作流 =====================

/** 加载模块工作流检查结果（保留旧行执行状态） */
async function loadWorkflowList() {
  listLoading.value = true
  try {
    const res = await request({ url: '/sysintro/module/workflow/check/list', method: 'get' })
    if (res.code === 200 && res.data) {
      const prevMap = new Map(workflowModules.value.map(row => [row.moduleId, { s: row._aiStatus, m: row._aiMsg }]))
      workflowModules.value = (res.data.modules || []).map(row => {
        const prev = prevMap.get(row.moduleId)
        return prev ? { ...row, _aiStatus: prev.s, _aiMsg: prev.m } : { ...row, _aiStatus: '' }
      })
      flowList.value = res.data.flows || []
    } else {
      workflowModules.value = []
      flowList.value = []
      showToast(res.msg || '加载工作流检查数据失败')
    }
  } catch (error) {
    console.error('加载工作流检查数据失败:', error)
    workflowModules.value = []
    flowList.value = []
  } finally {
    stopRefresh()
  }
}

/** 流程编码转流程名称 */
function flowNameOf(code) {
  const flow = flowList.value.find(f => f.flowCode === code)
  return flow ? flow.flowName : (code || '-')
}

/** 打开单模块 AI 判定弹层 */
function toggleWorkflow(row) {
  if (row.isWorkflowEnabled === '1') {
    showToast('该模块已启用工作流')
    return
  }
  workflowResolve = null
  workflowTargets.value = [{ ...row }]
  openWorkflowPopup()
}

/** 打开 AI 判定弹层并加载提问内容 */
function openWorkflowPopup() {
  resetWorkflowState()
  needReload = false
  workflowOpen.value = true
  loadWorkflowQuestion()
}

/** 重置 AI 判定弹层状态 */
function resetWorkflowState() {
  abortWorkflowStream()
  workflowState.question = ''
  workflowState.result = ''
  workflowState.generating = false
  workflowState.paused = false
  workflowState.applying = false
  workflowState.error = ''
  workflowState.decisions = []
  workflowState.taskId = ''
}

/** 构建提问内容并自动发送给 AI */
async function loadWorkflowQuestion() {
  workflowState.question = buildWorkflowQuestion()
  await startWorkflow()
}

/** 构建当前批次提问内容 */
function buildWorkflowQuestion() {
  const rows = workflowTargets.value
  const subsystemName = rows.length > 0 ? rows[0].subsystemName : ''
  const moduleLines = rows
    .map((m, index) => `${index + 1}. ${m.moduleName}（模型说明：${m.moduleComment || '无'}；物理表：${m.tableName}）`)
    .join('\n')
  const flowLines = flowList.value
    .map(f => `- ${f.flowCode}：${f.flowName}（版本 ${f.flowVersion || '1'}）`)
    .join('\n')
  return '你是业务系统配置顾问，请判断下列业务模块是否需要开启「工作流」（业务审批流程）。\n\n' +
    `【模块分类：${subsystemName}】需要判定的模块（共 ${rows.length} 个）：\n` +
    moduleLines + '\n\n' +
    '【可绑定的已发布工作流（flowCode=流程编码，只能从下列中选择，禁止自创流程编码）】\n' +
    flowLines + '\n\n' +
    '判定依据：\n' +
    '- 业务存在多级审批、流转、会签、驳回等诉求时开启工作流，并选择最匹配的流程；\n' +
    '- 仅做增删改查维护、无审批诉求的模块不需要开启，enableWorkflow 置 false；\n' +
    '- 每个模块输出 20 字以内的 reason（判定原因）。\n\n' +
    '输出硬性约束：只返回一个 JSON 对象，禁止 Markdown 代码块与任何解释文字；' +
    '结构为 {"decisions":[{"moduleName":"模块中文名","enableWorkflow":true,"flowCode":"流程编码","reason":"原因"}]}；' +
    'moduleName 必须取自上方模块清单；enableWorkflow 为 false 时 flowCode 必须为 null；清单中每个模块必须且只能出现一次。'
}

/** 执行/继续执行 AI 判定 */
async function startWorkflow() {
  if (!workflowState.question) {
    showToast('提问内容不能为空')
    return
  }
  if (workflowAbort) {
    workflowAbort.abort()
    workflowAbort = null
  }
  workflowAbort = new AbortController()
  workflowState.taskId = 'workflow_judge_' + Date.now() + '_' + Math.random().toString(36).substring(2, 9)
  workflowState.generating = true
  workflowState.paused = false
  workflowState.error = ''
  workflowState.decisions = []
  workflowState.result = ''
  await runAiStream('workflow', workflowState, workflowAbort)
}

/** 暂停生成 */
function pauseWorkflow() {
  if (workflowAbort) {
    workflowAbort.abort()
    workflowAbort = null
  }
  workflowState.generating = false
  workflowState.paused = true
  showToast('已暂停生成，可修改提问内容后点击「继续执行」重新生成')
}

/** 解析 AI 返回的判定结果 */
function parseWorkflowDecisions() {
  const decisions = parseDecisions(workflowState.result)
  workflowState.decisions = decisions && decisions.length > 0 ? mergeDecisions(decisions) : []
  if (workflowState.decisions.length === 0) {
    workflowState.error = 'AI 返回内容无法解析为判定结果，可修改提问内容后重新生成'
  }
}

/** 解析 AI 返回的判定 JSON：{"decisions":[{moduleName, enableWorkflow, flowCode, reason}]} */
function parseDecisions(text) {
  const obj = extractJsonObject(text)
  const list = obj && Array.isArray(obj.decisions) ? obj.decisions : null
  if (!list) return null
  return list
    .map(d => ({
      moduleName: String(d && d.moduleName != null ? d.moduleName : '').trim(),
      enableWorkflow: !!(d && d.enableWorkflow),
      flowCode: d && d.enableWorkflow && d.flowCode ? String(d.flowCode).trim() : '',
      reason: String(d && d.reason != null ? d.reason : '').trim()
    }))
    .filter(d => d.moduleName)
}

/** 将 AI 判定结果映射为可编辑行 */
function mergeDecisions(decisions) {
  const rows = workflowTargets.value
  const moduleMap = new Map(rows.map(m => [m.moduleName, m]))
  const validCodes = new Set(flowList.value.map(f => f.flowCode))
  const coveredNames = new Set()
  const result = []
  for (const d of decisions) {
    const module = moduleMap.get(d.moduleName)
    if (!module) continue
    coveredNames.add(d.moduleName)
    let flowCode = d.flowCode
    let flowTip = ''
    if (d.enableWorkflow && !validCodes.has(flowCode)) {
      flowCode = ''
      flowTip = 'AI 建议的流程不在已发布列表中，请人工选择'
    }
    result.push({
      moduleId: module.moduleId,
      moduleName: module.moduleName,
      subsystemName: module.subsystemName,
      enableWorkflow: d.enableWorkflow,
      flowCode: d.enableWorkflow ? flowCode : '',
      reason: (flowTip ? flowTip + '；' : '') + d.reason
    })
  }
  for (const module of rows) {
    if (!coveredNames.has(module.moduleName)) {
      result.push({
        moduleId: module.moduleId,
        moduleName: module.moduleName,
        subsystemName: module.subsystemName,
        enableWorkflow: false,
        flowCode: '',
        reason: 'AI 未返回该模块的判定，默认不开启，可人工调整'
      })
    }
  }
  return result
}

/** 结果行开关切换：关闭开启时清空已选流程 */
function onEnableChange(row) {
  if (!row.enableWorkflow) {
    row.flowCode = ''
  }
}

/** 绑定流程显示文本 */
function flowLabel(code) {
  if (!code) return ''
  return `${flowNameOf(code)}（${code}）`
}

/** 打开流程选择器 */
function openFlowPicker(rowIndex) {
  flowPickerRowIndex.value = rowIndex
  const row = workflowState.decisions[rowIndex]
  flowPickerValue.value = row && row.flowCode ? [row.flowCode] : []
  flowPickerOpen.value = true
}

/** 确认选择绑定流程 */
function onFlowPickerConfirm({ selectedOptions }) {
  const option = selectedOptions && selectedOptions[0]
  const row = workflowState.decisions[flowPickerRowIndex.value]
  if (row && option) {
    row.flowCode = option.value
  }
  flowPickerOpen.value = false
}

/** 应用判定（silent 为批量模式：跳过确认与成功提示，直接落库） */
async function applyDecisions(silent = false) {
  if (workflowState.decisions.length === 0) return
  if (workflowState.decisions.some(d => d.enableWorkflow && !d.flowCode)) {
    showToast('存在开启工作流但未绑定流程的模块，请先为每个模块选择流程')
    return
  }
  const enabledList = workflowState.decisions.filter(d => d.enableWorkflow)
  const enabledText = enabledList.length > 0
    ? '\n' + enabledList.map(d => `${d.moduleName}：${flowNameOf(d.flowCode)}`).join('\n')
    : ''
  if (!silent) {
    try {
      await showConfirmDialog({
        title: '应用工作流判定',
        message: `确定为「${workflowBatchName.value}」的 ${workflowState.decisions.length} 个模块应用工作流配置？` +
          `其中 ${enabledList.length} 个模块将开启工作流：${enabledText}`
      })
    } catch {
      return
    }
  }
  workflowState.applying = true
  try {
    const res = await request({
      url: '/sysintro/module/workflow/save',
      method: 'post',
      data: {
        items: workflowState.decisions.map(d => ({
          moduleId: d.moduleId,
          enabled: d.enableWorkflow ? '1' : '0',
          flowCode: d.enableWorkflow ? d.flowCode : null
        }))
      }
    })
    if (res.code === 200) {
      const count = res.data?.enabledCount ?? enabledList.length
      if (!silent) {
        showSuccessToast(`「${workflowBatchName.value}」工作流配置应用成功：${count} 个模块开启工作流`)
      }
      workflowState.decisions.forEach(d => {
        const target = workflowModules.value.find(m => m.moduleId === d.moduleId)
        if (target) {
          target._aiStatus = 'success'
          target._aiMsg = ''
        }
      })
      needReload = true
      markStepFinished(3)
      workflowOpen.value = false
    } else {
      workflowState.error = res.msg || '应用工作流配置失败'
      if (silent) {
        showToast(workflowState.error)
      }
    }
  } catch (error) {
    console.error('应用工作流配置失败:', error)
    workflowState.error = '应用工作流配置失败'
    if (silent) {
      showToast(workflowState.error)
    }
  } finally {
    workflowState.applying = false
  }
}

/** 关闭 AI 判定弹层 */
function closeWorkflow() {
  if (workflowAbort) {
    workflowAbort.abort()
    workflowAbort = null
  }
  workflowState.generating = false
  workflowOpen.value = false
}

/** AI 判定弹层关闭后刷新背后数据并清理行状态 */
function handleWorkflowClosed() {
  touchStartY.value = 0
  workflowTargets.value.forEach(row => {
    const target = workflowModules.value.find(m => m.moduleId === row.moduleId)
    if (target && target._aiStatus === 'running' && !needReload) {
      target._aiStatus = ''
      target._aiMsg = ''
    }
  })
  if (needReload) {
    needReload = false
    loadWorkflowList()
  }
}

/** AI 判定批量操作：按模块分类分批执行 */
async function runBatchAiJudge() {
  const candidates = workflowModules.value.filter(m => m.isWorkflowEnabled !== '1')
  if (candidates.length === 0) {
    showToast('没有可参与判定的模块（已启用工作流的模块自动排除）')
    return
  }
  const batches = buildBatches(candidates)
  const flowText = flowList.value.slice(0, 5).map(f => `\n- ${f.flowName}（${f.flowCode}）`).join('')
  try {
    await showConfirmDialog({
      title: 'AI 判定批量操作',
      message: `将为 ${candidates.length} 个模块按模块分类分 ${batches.length} 批逐个调用 AI 判定并自动应用。\n` +
        '随提问提供给 AI 的已发布工作流：' + flowText +
        '\n\n执行过程中可在弹层内点击「暂停生成」停止。'
    })
  } catch {
    return
  }
  batchLoading.value = true
  let successCount = 0
  const failList = []
  try {
    for (const batch of batches) {
      workflowTargets.value = batch.rows.map(row => ({ ...row }))
      const result = await waitWorkflowResult(batch)
      if (result.success) {
        // 应用成功：弹层由弹层自身关闭，稍作停顿再进入下一批次
        batch.rows.forEach(row => {
          row._aiStatus = 'success'
          row._aiMsg = ''
        })
        successCount++
        await sleep(450)
      } else if (result.aborted) {
        batch.rows.forEach(row => {
          row._aiStatus = ''
          row._aiMsg = ''
        })
        failList.push({ moduleName: batch.subsystemName, msg: '已手动暂停批量执行' })
        break
      } else {
        const failMsg = result.msg || '执行失败'
        batch.rows.forEach(row => {
          row._aiStatus = 'failed'
          row._aiMsg = failMsg
        })
        failList.push({ moduleName: batch.subsystemName, msg: failMsg })
        closeWorkflow()
        await sleep(450)
      }
    }
  } finally {
    batchLoading.value = false
    workflowOpen.value = false
    await loadWorkflowList()
  }
  const summary = `成功 ${successCount} 个分类批次，失败 ${failList.length} 个分类批次` +
    (failList.length > 0 ? '：' + failList.map(f => `\n「${f.moduleName}」${f.msg}`).join('') : '')
  if (successCount > 0 && failList.length === 0) {
    showSuccessToast(`AI 判定完成：${successCount} 个分类批次的模块已应用工作流配置`)
    markStepFinished(3)
    return
  }
  if (successCount > 0) {
    markStepFinished(3)
  }
  showResult('AI 判定批量操作完成', summary + '\n\n失败模块可点击模块卡片内「AI 判定」单独处理。')
}

/** 按模块分类分组（保持模块原有顺序） */
function buildBatches(rows) {
  const groupMap = new Map()
  for (const row of rows) {
    if (!groupMap.has(row.subsystemName)) {
      groupMap.set(row.subsystemName, [])
    }
    groupMap.get(row.subsystemName).push(row)
  }
  return Array.from(groupMap.entries()).map(([subsystemName, list]) => ({ subsystemName, rows: list }))
}

/** 等待单批次 AI 判定执行完成（批量模式使用） */
function waitWorkflowResult(batch) {
  return new Promise(resolve => {
    workflowResolve = resolve
    openWorkflowPopup()
  })
}

// ===================== 第四步：添加测试数据 =====================

/** 加载模块测试数据列表 */
async function loadTestDataList(reset = false) {
  if (reset) {
    pageNum.value = 1
  }
  listLoading.value = true
  try {
    const res = await request({ url: '/sysintro/module/list', method: 'get' })
    if (res.code === 200 && res.data) {
      const all = res.data.map(item => ({
        id: item.moduleId,
        name: item.moduleName,
        typeName: item.subsystemName,
        tableName: item.tableName,
        dataNums: item.dataCount || 0,
        status: item.dataCount > 0 ? '已完成' : '未开始',
        progress: item.dataCount > 0 ? 100 : 0
      }))
      testDataTotal.value = all.length
      testDataList.value = reset ? all.slice(0, pageSize) : all.slice(0, pageNum.value * pageSize)
    } else {
      testDataList.value = []
      testDataTotal.value = 0
      showToast(res.msg || '加载模块列表失败')
    }
  } catch (error) {
    console.error('加载模块列表失败:', error)
    testDataList.value = []
    testDataTotal.value = 0
    showToast('加载模块列表失败')
  } finally {
    stopRefresh()
  }
}

function loadMore() {
  pageNum.value++
  loadTestDataList()
}

/** 状态样式 */
function getStatusClass(status) {
  if (status === '已完成') return 'status-completed'
  if (status === '进行中') return 'status-in-progress'
  return 'status-not-started'
}

function getStatusColor(status) {
  if (status === '已完成') return '#52C41A'
  if (status === '进行中') return '#F59E0B'
  return '#CBD5E1'
}

/** 仅当列表中所有模块都已有测试数据时，才允许标记总步骤完成 */
function markStepFinishedIfAllDone() {
  if (testDataList.value.length > 0 && testDataList.value.every(m => m.dataNums > 0)) {
    markStepFinished(4)
  }
}

/** 清空全部测试数据 */
async function clearAllTestData() {
  try {
    await showConfirmDialog({ title: '清空确认', message: '确定清空所有测试数据？' })
  } catch {
    return
  }
  try {
    await request({ url: '/sysintro/module/test/date/deleteBatch', method: 'delete' })
    showSuccessToast('操作成功')
    await loadTestDataList(true)
  } catch (error) {
    console.error('清空全部测试数据失败:', error)
  }
}

/** 清空单个模块测试数据 */
async function removeModuleTestData(row) {
  try {
    await showConfirmDialog({ title: '清空确认', message: `确定清空模块「${row.name}」的测试数据？` })
  } catch {
    return
  }
  try {
    await request({ url: '/sysintro/module/test/date/delete/' + row.id, method: 'delete' })
    showSuccessToast('操作成功')
    await loadTestDataList(true)
  } catch (error) {
    console.error('清空模块测试数据失败:', error)
  }
}

/** 配置关联数据 */
async function configureRelateData() {
  const emptyModules = testDataList.value.filter(m => m.dataNums == 0)
  if (emptyModules.length > 0) {
    showToast(emptyModules.map(m => m.name).join('、') + '还没有数据，请添加后再执行此操作')
    return
  }
  try {
    await showConfirmDialog({
      title: '配置关联数据',
      message: `将为 ${testDataList.value.length} 个模块的关联字段自动分配关联数据（已有值的字段不覆盖），耗时较长，确定执行？`
    })
  } catch {
    return
  }
  relateLoading.value = true
  try {
    for (const module of testDataList.value) {
      const colRes = await listModelColumnWithParam({ tableId: module.id })
      const columns = colRes.data?.records || colRes.data || colRes.rows || []
      const relateFields = columns.filter(c => c.componentType === 'input-relate' && c.relate)
      if (relateFields.length === 0) continue

      const dataRes = await listModelData(module.tableName, { pageNum: 1, pageSize: 1000000 })
      const moduleData = dataRes.rows || dataRes.data?.records || dataRes.data || []
      if (moduleData.length === 0) continue

      for (const field of relateFields) {
        const relateTable = field.relate
        const selectCount = field.selectLimit === 1 ? 1 : 3
        const relateRes = await listModelData(relateTable, { pageNum: 1, pageSize: 1000000 })
        const allRelateData = relateRes.rows || relateRes.data?.records || relateRes.data || []
        if (allRelateData.length === 0) continue

        const idPool = [...allRelateData]
        let poolIndex = 0
        for (let i = 0; i < moduleData.length; i++) {
          const row = moduleData[i]
          if (row[field.columnName]) continue
          const selected = []
          for (let j = 0; j < selectCount; j++) {
            if (poolIndex >= idPool.length) {
              idPool.sort(() => Math.random() - 0.5)
              poolIndex = 0
            }
            selected.push(idPool[poolIndex])
            poolIndex++
          }
          const relateIds = selected.map(r => r.id).join(',')
          await updateModelData(module.tableName, row.id, { [field.columnName]: relateIds })
        }
      }
    }
    showSuccessToast('关联数据配置完成')
    await loadTestDataList(true)
    markStepFinishedIfAllDone()
  } catch (error) {
    console.error('配置关联数据失败:', error)
    showToast('配置关联数据失败')
  } finally {
    relateLoading.value = false
  }
}

/** 打开测试数据生成弹层 */
async function openGenerateForm(row) {
  generateRow.value = row
  generateCount.value = DEFAULT_TEST_DATA_COUNT
  try {
    const res = await request({
      url: '/ai/prompt/detail',
      method: 'get',
      params: { id: TEST_DATA_PROMPT_ID, moduleId: row.id }
    })
    if (res.code === 200 && res.content) {
      needReload = false
      generateOpen.value = true
    } else {
      showToast('未找到对应的提示词配置')
    }
  } catch (error) {
    console.error('获取提示词失败:', error)
    showToast('获取提示词失败')
  }
}

/** 提交生成测试数据 */
async function submitGenerate() {
  const count = Number(generateCount.value)
  if (!count || count <= 0) {
    showToast('请输入正确的生成条数')
    return
  }
  generating.value = true
  try {
    const promptRes = await request({
      url: '/ai/prompt/detail',
      method: 'get',
      params: { id: TEST_DATA_PROMPT_ID, moduleId: generateRow.value.id }
    })
    const aiPrompt = promptRes.content
    const res = await request({
      url: '/sysintro/module/generateTestData',
      method: 'post',
      data: {
        moduleId: generateRow.value.id,
        count: count,
        aiPrompt: aiPrompt
      }
    })
    if (res.code === 200) {
      showSuccessToast(res.msg || '生成测试数据成功')
      generating.value = false
      generateOpen.value = false
      await loadTestDataList(true)
      markStepFinishedIfAllDone()
      await generatePagesAndMenu(generateRow.value)
    } else {
      showToast(res.msg || '生成测试数据失败')
    }
  } catch (error) {
    console.error('生成测试数据失败:', error)
    showToast('生成测试数据失败')
  } finally {
    generating.value = false
  }
}

/** 生成测试数据弹层关闭后刷新背后数据 */
function handleGenerateClosed() {
  generating.value = false
  touchStartY.value = 0
  if (needReload) {
    needReload = false
    loadTestDataList(true)
  }
}

/** 发布自动生成的页面 */
async function publishAutoPage(pageCode, modelId, row) {
  const moduleName = row.tableName || 'module'
  const routePath = `/dynamic/${moduleName}/${pageCode}`
  const versionRes = await getNextVersion({ pageCode, terminalType: 'pc', modelId })
  const versionNum = versionRes.data || 'v1.0.0'
  return publishPageVersion({
    pageCode,
    versionNum,
    routePath,
    terminalType: 'pc',
    modelId
  })
}

/** 自动生成页面、菜单并打开列表页 */
async function generatePagesAndMenu(moduleRow) {
  try {
    const [tableRes, colRes] = await Promise.all([
      getModelTable(moduleRow.id),
      listModelColumnWithParam({ tableId: moduleRow.id })
    ])
    const table = tableRes.data
    const columns = colRes.data?.records || colRes.data || colRes.rows || []

    const pageRes = await listPageSource({ modelId: table.id, terminalType: 'pc' })
    const existingPages = pageRes.rows || pageRes.data?.records || pageRes.data || []
    const existingList = existingPages.find(p => p.pageType === 'list')
    const existingForm = existingPages.find(p => p.pageType === 'form')

    if (existingList && existingForm) {
      showToast('页面已存在，正在打开')
      showModulePage(moduleRow)
      return
    }

    const vueListSource = isSubTableModel(columns, table.tableName)
      ? buildSubListSfcTemplate(table, columns)
      : buildAgentListSfcFromModelColumns(table, columns)

    const listPageData = {
      pageName: table.moduleName + '管理',
      pageCode: 'list',
      modelId: table.id,
      pageCategory: table.categoryId,
      pageType: 'list',
      terminalType: 'pc',
      status: '0',
      vueSource: vueListSource
    }
    if (existingList) {
      listPageData.id = existingList.id
    }
    const saveListRes = await request({
      url: '/api/lowcode/page/source/save',
      method: 'post',
      data: listPageData
    })
    if (saveListRes.code !== 200) {
      throw new Error('生成列表页失败')
    }

    const formPageData = {
      pageName: table.moduleName + ' - 表单页面',
      pageCode: 'form',
      modelId: table.id,
      pageCategory: table.categoryId,
      pageType: 'form',
      terminalType: 'pc',
      status: '0',
      vueSource: buildSfcTemplate(table, columns)
    }
    if (existingForm) {
      formPageData.id = existingForm.id
    }
    const saveFormRes = await request({
      url: '/api/lowcode/page/source/save',
      method: 'post',
      data: formPageData
    })
    if (saveFormRes.code !== 200) {
      throw new Error('生成表单页失败')
    }

    try {
      const publishRes = await publishAutoPage('list', table.id, moduleRow)
      if (publishRes.code !== 200) {
        console.warn('列表页发布失败:', publishRes.msg)
      }
    } catch (pubErr) {
      console.warn('列表页发布异常:', pubErr)
    }

    try {
      const publishFormRes = await publishAutoPage('form', table.id, moduleRow)
      if (publishFormRes.code !== 200) {
        console.warn('表单页发布失败:', publishFormRes.msg)
      }
    } catch (pubErr) {
      console.warn('表单页发布异常:', pubErr)
    }

    const menuName = moduleRow.name
    const menuPath = moduleRow.tableName ? moduleRow.tableName.substring(3) : 'module'
    const menuComponent = 'custom/' + menuPath + '/list'
    const menuListRes = await request({
      url: '/system/menu/list',
      method: 'get',
      params: { menuName }
    })
    const existingMenu = menuListRes.data?.find(m => m.menuName === menuName)
    if (!existingMenu) {
      try {
        await request({
          url: '/system/menu',
          method: 'post',
          data: {
            menuName,
            parentId: moduleRow.subsystemId || 0,
            orderNum: 0,
            path: menuPath,
            component: menuComponent,
            query: '',
            isFrame: '1',
            isCache: '0',
            menuType: 'C',
            visible: '1',
            status: '0'
          }
        })
      } catch (menuError) {
        console.warn('生成菜单时出错:', menuError)
      }
    }
    showModulePage(moduleRow)
  } catch (error) {
    console.error('生成页面或菜单失败:', error)
    showToast('生成页面或菜单失败')
  }
}

/** 打开模块页面 */
function showModulePage(row) {
  router.push(getAppPath('/dynamic/' + row.tableName + '/list'))
}

// ===================== AI 流式请求 =====================

let fieldGroupAbort = null
let workflowAbort = null
let fieldGroupResolve = null
let workflowResolve = null

/** 中止 AI 分组流式请求（仅断开请求，不结算批量结果） */
function abortFieldGroupStream() {
  if (fieldGroupAbort) {
    fieldGroupAbort.abort()
    fieldGroupAbort = null
  }
}

/** 中止 AI 判定流式请求（仅断开请求，不结算批量结果） */
function abortWorkflowStream() {
  if (workflowAbort) {
    workflowAbort.abort()
    workflowAbort = null
  }
}

/** 从 SSE data 行提取文本片段 */
function extractStreamChunkText(rawContent) {
  const text = (rawContent || '').trim()
  if (!text || text === '[DONE]') {
    return ''
  }
  try {
    const parsed = JSON.parse(text)
    if (parsed && typeof parsed === 'object') {
      if (parsed.content != null) {
        return String(parsed.content)
      }
      if (parsed.choices?.[0]?.delta?.content != null) {
        return String(parsed.choices[0].delta.content)
      }
      return ''
    }
  } catch (e) {
    // 非 JSON 对象，按原样追加
  }
  return text
}

/** 宽容解析 AI 返回的 JSON 数组 */
function extractJsonArray(text) {
  if (!text) return null
  let t = text.trim()
  const fence = t.match(/```(?:json)?\s*([\s\S]*?)```/)
  if (fence) t = fence[1].trim()
  const start = t.indexOf('[')
  const end = t.lastIndexOf(']')
  if (start < 0 || end <= start) return null
  try {
    const parsed = JSON.parse(t.substring(start, end + 1))
    return Array.isArray(parsed) ? parsed : null
  } catch (e) {
    return null
  }
}

/** 宽容解析 AI 返回的 JSON 对象 */
function extractJsonObject(text) {
  if (!text) return null
  let t = text.trim()
  const fence = t.match(/```(?:json)?\s*([\s\S]*?)```/)
  if (fence) t = fence[1].trim()
  const start = t.indexOf('{')
  const end = t.lastIndexOf('}')
  if (start < 0 || end <= start) return null
  try {
    return JSON.parse(t.substring(start, end + 1))
  } catch (e) {
    return null
  }
}

/** 统一 AI 流式请求：结果写入 state.result */
async function runAiStream(kind, state, controller) {
  try {
    const response = await fetch(`${import.meta.env.VITE_APP_BASE_API}/ai/chat/stream`, {
      method: 'POST',
      headers: {
        'Authorization': 'Bearer ' + getToken(),
        'Content-Type': 'application/json',
        'Accept': 'text/event-stream'
      },
      signal: controller.signal,
      body: JSON.stringify({
        content: state.question,
        taskId: state.taskId
      })
    })
    if (!response.ok) {
      throw new Error(`AI 接口请求失败: HTTP ${response.status}`)
    }
    const reader = response.body.getReader()
    const decoder = new TextDecoder()
    let buffer = ''
    let fullText = ''
    try {
      while (true) {
        const { value, done } = await reader.read()
        if (value) {
          buffer += decoder.decode(value, { stream: true })
        }
        let lineBreakIdx
        while ((lineBreakIdx = buffer.indexOf('\n')) >= 0) {
          const line = buffer.slice(0, lineBreakIdx).replace(/\r$/, '')
          buffer = buffer.slice(lineBreakIdx + 1)
          if (line.startsWith('data:')) {
            const content = line.slice(5).trim()
            if (content === '[DONE]') {
              state.result = fullText
              state.generating = false
              finishAiStream(kind, state, true)
              return
            }
            if (content !== '') {
              const chunkText = extractStreamChunkText(content)
              if (chunkText) {
                fullText += chunkText
                state.result = fullText
              }
            }
          }
        }
        if (done) break
      }
    } finally {
      reader.releaseLock()
    }
    state.result = fullText
    state.generating = false
    finishAiStream(kind, state, true)
  } catch (err) {
    if (err.name === 'AbortError') {
      state.generating = false
      state.paused = true
      return
    }
    console.error('AI 流式请求失败:', err)
    state.generating = false
    state.error = 'AI 请求失败: ' + (err.message || '未知错误') + '，可点击「继续执行」重试'
    finishAiStream(kind, state, false)
  }
}

/** 流式结束收尾：批量模式下结算当前模块并自动应用 */
function finishAiStream(kind, state, streamOk) {
  if (kind === 'field_group') {
    fieldGroupAbort = null
    if (streamOk && !fieldGroupResolve) {
      // 人工模式：解析分组并展示结果
      parseFieldGroups()
      return
    }
    if (!fieldGroupResolve) return
    const resolve = fieldGroupResolve
    fieldGroupResolve = null
    if (!streamOk) {
      resolve({ success: false, msg: state.error })
      return
    }
    parseFieldGroups()
    if (fieldGroupState.groups.length === 0) {
      resolve({ success: false, msg: fieldGroupState.error })
      return
    }
    applyFieldGroups(true).then(() => {
      resolve({ success: true })
    })
    return
  }
  workflowAbort = null
  if (streamOk && !workflowResolve) {
    parseWorkflowDecisions()
    return
  }
  if (!workflowResolve) return
  const resolve = workflowResolve
  workflowResolve = null
  if (!streamOk) {
    resolve({ success: false, msg: state.error })
    return
  }
  parseWorkflowDecisions()
  if (workflowState.decisions.length === 0) {
    resolve({ success: false, msg: workflowState.error })
  } else if (workflowState.decisions.some(d => d.enableWorkflow && !d.flowCode)) {
    resolve({ success: false, msg: 'AI 判定缺少有效绑定流程，无法自动应用，可单独处理' })
  } else {
    applyDecisions(true).then(() => {
      resolve({ success: true })
    })
  }
}

/** 查看返回结果 */
function showResult(title, content) {
  resultTitle.value = title
  resultContent.value = content
  resultOpen.value = true
}

// ===================== 弹层手势关闭 =====================

function onTouchStart(event) {
  touchStartY.value = event.touches[0].clientY
}

function onTouchMove(event) {
  if (event.touches[0].clientY - touchStartY.value > 80) {
    closeTopPopup()
  }
}

function onTouchEnd() {
  touchStartY.value = 0
}

/** 下滑手势关闭当前最上层弹层 */
function closeTopPopup() {
  if (resultOpen.value) {
    resultOpen.value = false
  } else if (generateOpen.value) {
    generateOpen.value = false
  } else if (flowPickerOpen.value) {
    flowPickerOpen.value = false
  } else if (workflowOpen.value) {
    closeWorkflow()
  } else if (fieldGroupOpen.value) {
    closeFieldGroup()
  } else if (leftImageOpen.value) {
    leftImageOpen.value = false
  } else if (leftTreeOpen.value) {
    leftTreeOpen.value = false
  }
}

onMounted(() => {
  loadStepProgress()
  loadRelateList()
})
</script>

<style lang="scss" scoped>
.test-assistant-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: 90px;
}

.page-body {
  padding: 12px;
}

.step-chips {
  display: flex;
  flex-wrap: nowrap;
  overflow-x: auto;
  gap: 8px;
  padding: 4px 0 8px;
  -webkit-overflow-scrolling: touch;

  .chip {
    flex-shrink: 0;
    display: inline-flex;
    align-items: center;
    gap: 6px;
    min-height: 44px;
    padding: 0 14px;
    border-radius: 22px;
    background: #fff;
    color: #64748B;
    font-size: 13px;

    .chip-index {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      width: 20px;
      height: 20px;
      border-radius: 50%;
      background: #F1F5F9;
      color: #64748B;
      font-size: 12px;
    }

    .chip-progress {
      font-size: 12px;
      color: #94A3B8;
    }

    &.active {
      background: #3B82F6;
      color: #fff;
      font-weight: 600;

      .chip-index {
        background: rgba(255, 255, 255, .25);
        color: #fff;
      }

      .chip-progress {
        color: rgba(255, 255, 255, .85);
      }
    }
  }
}

.step-progress {
  padding: 0 2px 10px;
}

.progress-track {
  width: 100%;
  height: 6px;
  background: #E2E8F0;
  border-radius: 3px;
  overflow: hidden;

  &.small {
    margin-top: 10px;
  }
}

.progress-bar {
  height: 100%;
  background: #3B82F6;
  transition: width .3s;
}

.step-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;

  .step-btn {
    min-height: 44px;
    padding: 0 14px;
    font-size: 13px;
  }
}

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

.data-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;
  min-width: 0;

  .card-head {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px;

    .card-title {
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

  .card-sub {
    margin-top: 2px;
    font-size: 12px;
    color: #94A3B8;
    word-break: break-all;
  }

  .card-foot {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 10px;
    margin-top: 10px;
    padding-top: 10px;
    border-top: 1px solid #F1F5F9;

    .foot-btn {
      min-height: 44px;
      padding: 0 14px;
      font-size: 13px;
    }
  }

  .card-detail {
    margin-top: 10px;
    padding: 10px 12px;
    background: #F8FAFC;
    border-radius: 12px;

    .detail-block + .detail-block {
      margin-top: 8px;
      padding-top: 8px;
      border-top: 1px dashed #E2E8F0;
    }

    .detail-title {
      font-size: 12px;
      font-weight: 600;
      color: #475569;
      margin-bottom: 4px;
    }

    .detail-line + .detail-line {
      margin-top: 6px;
    }

    .detail-main {
      font-size: 12px;
      color: #334155;
      word-break: break-all;
    }

    .detail-sub {
      font-size: 12px;
      color: #94A3B8;
      margin-top: 2px;
      word-break: break-all;
    }
  }
}

.info-row {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  margin-top: 4px;
  font-size: 12px;
  line-height: 18px;

  .info-label {
    flex-shrink: 0;
    width: 62px;
    color: #94A3B8;
  }

  .info-value {
    flex: 1;
    min-width: 0;
    color: #475569;
    word-break: break-all;
  }

  .danger-text {
    color: #EF4444;
  }
}

.status-badge {
  flex-shrink: 0;
  padding: 3px 8px;
  border-radius: 8px;
  font-size: 12px;
}

.status-completed {
  background: #F0FDF4;
  color: #16A34A;
}

.status-in-progress {
  background: #FFFBEB;
  color: #B45309;
}

.status-not-started {
  background: #F1F5F9;
  color: #64748B;
}

.load-more {
  text-align: center;
  padding: 12px 0;
  color: #3B82F6;
  font-size: 13px;
}

/* 弹层通用结构 */
.panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #fff;
}

.panel-header {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
  min-height: 52px;
  padding: 0 16px;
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
}

.panel-tip {
  flex-shrink: 0;
  padding: 10px 16px;
  background: #EFF6FF;
  color: #1D4ED8;
  font-size: 12px;
  line-height: 18px;
}

.panel-alert {
  margin: 12px 16px 0;
  padding: 8px 12px;
  border-radius: 10px;
  font-size: 12px;
  line-height: 18px;

  &.info {
    background: #EFF6FF;
    color: #1D4ED8;
  }

  &.success {
    background: #F0FDF4;
    color: #15803D;
  }

  &.error {
    background: #FEF2F2;
    color: #B91C1C;
  }
}

.panel-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 12px 16px;
  min-width: 0;
}

.panel-card {
  padding: 12px;
  margin-bottom: 10px;
  background: #F8FAFC;
  border: 1px solid #F1F5F9;
  border-radius: 12px;

  .panel-card-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;

    .panel-card-title {
      flex: 1;
      min-width: 0;
      font-size: 14px;
      font-weight: 700;
      color: #0F172A;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .panel-card-remove {
      flex-shrink: 0;
      display: inline-flex;
      align-items: center;
      min-height: 44px;
      padding: 0 4px;
      color: #EF4444;
      font-size: 13px;
    }
  }
}

.panel-footer {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
  flex-shrink: 0;
  padding: 10px 16px calc(10px + env(safe-area-inset-bottom));
  border-top: 1px solid #F1F5F9;

  .footer-btn {
    flex: 1;
    min-width: 96px;
    min-height: 44px;
    font-size: 14px;
  }
}

.stack-field {
  padding-left: 0;
  padding-right: 0;

  :deep(.van-field__label) {
    width: 100%;
    margin-bottom: 6px;
    font-size: 13px;
    color: #475569;
  }

  :deep(.van-field__value) {
    background: #F8FAFC;
    border-radius: 10px;
    padding: 8px 10px;
  }

  :deep(.van-field__control) {
    font-size: 13px;
    line-height: 20px;
    color: #334155;
  }
}

.preview-block {
  margin-top: 12px;
  border: 1px solid #F1F5F9;
  border-radius: 12px;
  padding: 10px 12px;

  .preview-title {
    font-size: 13px;
    font-weight: 600;
    color: #475569;
    margin-bottom: 6px;
  }

  .preview-line {
    display: flex;
    flex-wrap: wrap;
    align-items: baseline;
    gap: 8px;
    padding: 6px 0;
    font-size: 12px;

    & + .preview-line {
      border-top: 1px dashed #F1F5F9;
    }

    .preview-name {
      font-weight: 600;
      color: #0F172A;
    }

    .preview-count {
      color: #3B82F6;
    }

    .preview-fields {
      flex: 1;
      min-width: 0;
      color: #94A3B8;
      word-break: break-all;
    }
  }
}

.decision-card {
  padding: 10px 0;
  border-top: 1px dashed #F1F5F9;

  &:first-of-type {
    border-top: none;
  }

  .decision-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    min-height: 44px;

    .decision-name {
      flex: 1;
      min-width: 0;
      font-size: 14px;
      font-weight: 600;
      color: #0F172A;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .decision-reason {
    margin-top: 4px;
    font-size: 12px;
    line-height: 18px;
    color: #94A3B8;
    word-break: break-all;
  }
}

.result-text {
  font-size: 13px;
  line-height: 22px;
  color: #334155;
  white-space: pre-wrap;
  word-break: break-all;
}
</style>
