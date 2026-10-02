<template>
  <div class="assist-page">
    <mobile-page-header title="开发助手" />

    <van-tabs v-model:active="activeTab" sticky :offset-top="52" class="assist-tabs" @change="handleTabChange">
      <van-tab v-for="tab in tabs" :key="tab.key" :title="tab.label" :name="tab.key" />
    </van-tabs>

    <div class="page-body">
      <div class="info-card">
        <span class="info-label">系统名称</span>
        <span class="info-value">{{ systemName || '智能低代码平台' }}</span>
      </div>

      <!-- 推荐子系统：顶部操作 -->
      <div v-if="activeTab === 'subsystem'" class="top-actions">
        <span class="action-chip primary" @click="handleReRecommendSubsystem">重新推荐子系统</span>
        <span class="action-chip" @click="handleRecommendCategory">子系统分类</span>
        <span class="action-chip" @click="openSubsystemForm(null)">添加子系统</span>
        <span class="action-chip success" @click="handleConfirmSubsystemSubmit">确认提交</span>
      </div>

      <!-- 推荐字段：顶部操作 -->
      <div v-else-if="activeTab === 'field'" class="top-actions">
        <span class="action-chip primary" @click="handleBatchDesignFields">批量设计字段</span>
        <span class="action-chip" @click="handleRefreshTree">刷新子系统</span>
      </div>

      <!-- 推荐页面：顶部操作 -->
      <div v-else-if="activeTab === 'page'" class="top-actions">
        <span class="action-chip primary" @click="handleAddWorkPortal">设计工作门户</span>
        <span class="action-chip success" @click="handleDesignWorkBench">设计工作台</span>
        <span class="action-chip" @click="batchActionVisible = true">批量操作</span>
        <span class="action-chip" @click="exportPageListMarkdown">导出页面清单</span>
        <span class="action-chip" @click="handleBatchExportVue">批量导出页面</span>
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <!-- 子系统 / 模块 / 字段 页签共用子系统树 -->
        <div v-if="isTreeTab" class="card-list">
          <div v-for="(node, nodeIndex) in subsystemList" :key="node.id || 'temp_' + nodeIndex" class="sub-card">
            <div class="sub-head">
              <span class="sub-name">{{ node.name || '未命名子系统' }}</span>
              <van-tag v-if="node.value" plain type="primary">{{ node.value }}</van-tag>
              <van-tag :type="node.id ? 'success' : 'default'" plain>{{ node.id ? '已添加' : '未添加' }}</van-tag>
            </div>

            <div v-if="node.children && node.children.length > 0" class="module-list">
              <div v-for="(mod, modIndex) in node.children" :key="mod.id || 'temp_mod_' + modIndex" class="module-row">
                <span class="module-name">{{ mod.name || '未命名模块' }}</span>
                <div class="module-ops">
                  <template v-if="activeTab === 'module'">
                    <span class="op-link" @click="handleEditModule(mod)">修改</span>
                    <span v-if="mod.id" class="op-link danger" @click="handleDeleteModule(mod)">删除</span>
                  </template>
                  <template v-else-if="activeTab === 'field' && mod.id">
                    <span class="op-link" @click="handleDesignForm(mod)">字段管理</span>
                    <span class="op-link" @click="handleVisualColumn(mod)">表单设计器</span>
                  </template>
                </div>
              </div>
            </div>

            <div class="sub-actions">
              <template v-if="activeTab === 'subsystem'">
                <span class="op-link" @click="openSubsystemForm(node)">编辑</span>
                <span v-if="!node.id" class="op-link danger" @click="handleRemoveNode(node)">移除</span>
                <span v-if="node.id" class="op-link" @click="handleSubsystemAnalysis(node)">需求分析</span>
                <span v-if="node.id" class="op-link danger" @click="handleDeleteSubsystem(node)">删除</span>
              </template>
              <template v-else-if="activeTab === 'module'">
                <span class="op-link primary" @click="openModuleAdjust(node)">智能调整模块</span>
                <span class="op-link" @click="handleEditSubsystem(node)">修改</span>
              </template>
              <template v-else>
                <span class="op-link primary" @click="openFieldAdjust(node)">智能调整模块字段</span>
              </template>
            </div>
          </div>

          <van-loading v-if="treeLoading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!treeLoading && subsystemList.length === 0" description="暂无子系统数据" />
          <div v-if="!treeLoading && subsystemList.length > 0" class="list-end">
            共 {{ subsystemList.length }} 个子系统
          </div>
        </div>

        <!-- 推荐页面：页面树 -->
        <div v-else-if="activeTab === 'page'" class="card-list">
          <div v-for="node in flatPageNodes" :key="node.rowKey" class="page-card"
            :style="{ marginLeft: (node.level || 0) * 10 + 'px' }">
            <div class="page-head">
              <span class="page-name">{{ node.name || '未命名节点' }}</span>
              <van-tag plain :type="categoryTagType(node.category)">{{ categoryLabel(node.category) }}</van-tag>
            </div>

            <div v-if="node.category === '3'" class="page-status">
              <span class="status-item" :class="node.edit ? 'ok' : 'pending'">电脑端{{ node.edit ? '已编写' : '待编写' }}</span>
              <span class="status-item" :class="node.mobileEdit ? 'ok' : 'pending'">移动端{{ node.mobileEdit ? '已编写' : '待编写' }}</span>
            </div>

            <div v-if="node.hasChildren || (node.children && node.children.length > 0)" class="expand-row"
              @click="togglePageNode(node)">
              <span>{{ isPageNodeExpanded(node) ? '收起下级' : '加载下级' }}</span>
              <van-icon :name="isPageNodeExpanded(node) ? 'arrow-up' : 'arrow-down'" />
            </div>

            <div class="page-actions">
              <template v-if="node.category === '1'">
                <span class="op-link primary" @click="handleRecommendOp(node)">详情操作</span>
                <span class="op-link warning" @click="handleRecommendRoleWorkPortal(node)">门户工作台</span>
                <span class="op-link" @click="handleBatchWriteMobile(node)">批量编写手机版</span>
                <span v-if="node.nodeValue === '门户网站'" class="op-link" @click="handleRecommendPortal(node)">门户网站</span>
              </template>
              <template v-else-if="node.category === '2'">
                <span class="op-link" @click="handleRecommendSingle(node)">推荐详情页</span>
                <span v-if="node.parentValue === '门户网站'" class="op-link" @click="handleRecommendFront(node)">推荐前台页面</span>
                <span class="op-link danger" @click="handleRecommendDynamic(node)">推荐基础页面</span>
                <span class="op-link" @click="toDynamicPage(node)">自带基础页面</span>
              </template>
              <template v-else-if="node.category === '3'">
                <span v-if="!isConfigOnlyNode(node)" class="op-link primary" @click="handleGoWrite(node)">编写代码</span>
                <span v-if="node.workPortalConfigId" class="op-link warning" @click="goWorkPortalConfig(node)">门户配置</span>
                <span v-if="node.workbenchConfigId" class="op-link warning" @click="goWorkbenchConfig(node)">工作台配置</span>
                <span v-if="!isConfigOnlyNode(node)" class="op-link danger" @click="handleDeletePage(node)">删除</span>
              </template>
            </div>
          </div>

          <van-loading v-if="pageLoading" class="list-loading" size="20px">加载中...</van-loading>
          <van-empty v-if="!pageLoading && flatPageNodes.length === 0" description="暂无页面数据" />
          <div v-if="!pageLoading && flatPageNodes.length > 0" class="list-end">
            共 {{ flatPageNodes.length }} 个节点
          </div>
        </div>

        <!-- 推荐规则 / 推荐智能点 -->
        <div v-else class="card-list">
          <van-empty :description="activeTab === 'rule' ? '规则引擎配置功能开发中' : '智能点配置功能开发中'" />
        </div>
      </van-pull-refresh>
    </div>

    <!-- 通用 AI 生成与对话 -->
    <van-popup v-model:show="ai.visible" position="bottom" round :style="{ height: '90%' }" @closed="handleAiClosed">
      <div class="panel">
        <div class="panel-header" @touchstart.passive="onTouchStart" @touchmove.passive="swipeClose($event, 'ai')"
          @touchend.passive="onTouchEnd">
          <h3>{{ ai.title }}</h3>
          <span class="close-btn" @click="ai.visible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div ref="aiBodyRef" class="chat-body">
          <div class="bubble-row right">
            <div class="bubble user">
              <div class="bubble-head">
                <span class="bubble-title">提问内容</span>
                <span class="bubble-link" @click="copyQuestion">复制</span>
              </div>
              <van-field v-model="ai.question" type="textarea" :autosize="collapsedAutosize"
                class="bubble-field" placeholder="正在加载提问内容..." />
            </div>
          </div>

          <div class="bubble-row left">
            <div class="bubble assistant">
              <div class="bubble-head">
                <span class="bubble-title">返回结果</span>
                <van-loading v-if="ai.loading" size="14px">生成中</van-loading>
                <span v-else-if="ai.result" class="bubble-link" @click="handleAiContinue">继续编写</span>
              </div>
              <van-field v-model="ai.result" type="textarea" :autosize="collapsedAutosize"
                class="bubble-field" placeholder="等待推荐结果..." />
            </div>
          </div>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="handleAiCancel">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="ai.loading" :disabled="ai.loading"
            @click="handleAiExecute">开始编写</van-button>
          <van-button round block type="success" class="footer-btn" :disabled="ai.loading"
            @click="handleAiConfirm">确定应用</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 添加 / 编辑子系统 -->
    <van-popup v-model:show="subsystemForm.visible" position="bottom" round :style="{ height: '60%' }"
      @closed="handleSubsystemFormClosed">
      <div class="panel">
        <div class="panel-header" @touchstart.passive="onTouchStart" @touchmove.passive="swipeClose($event, 'subsystem')"
          @touchend.passive="onTouchEnd">
          <h3>{{ subsystemForm.isEdit ? '编辑子系统' : '添加子系统' }}</h3>
          <span class="close-btn" @click="subsystemForm.visible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <van-cell-group :border="false">
            <van-field v-model="subsystemForm.name" label="子系统名称" placeholder="请输入子系统名称" maxlength="100" required
              :rules="[{ required: true, message: '子系统名称不能为空' }]" />
            <van-field v-model="subsystemForm.requirements" label="需求说明" type="textarea" autosize rows="4"
              maxlength="2000" placeholder="请输入该子系统的需求说明" />
          </van-cell-group>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="subsystemForm.visible = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" @click="handleSubsystemFormSubmit">确定</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 智能调整模块 -->
    <van-popup v-model:show="moduleAdjust.visible" position="bottom" round :style="{ height: '90%' }"
      @closed="handleModuleAdjustClosed">
      <div class="panel">
        <div class="panel-header" @touchstart.passive="onTouchStart" @touchmove.passive="swipeClose($event, 'module')"
          @touchend.passive="onTouchEnd">
          <h3>{{ moduleAdjust.subsystemName || '相关模块推荐' }}</h3>
          <span class="close-btn" @click="moduleAdjust.visible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-actions">
          <span class="action-chip" @click="handleAddModuleRow">添加模块</span>
          <span v-if="!isSystemManagementNode(moduleAdjust.subsystemName)" class="action-chip primary"
            @click="handleReRecommendModules">重新推荐模块</span>
          <span class="action-chip" @click="handleModuleRequirementAnalysis">已有模块需求分析</span>
        </div>

        <div class="panel-body">
          <div v-for="(mod, index) in moduleAdjust.list" :key="index" class="edit-row">
            <van-field v-model="mod.name" class="edit-field" placeholder="请输入模块名称" maxlength="100" />
            <div class="edit-row-ops">
              <template v-if="mod.added">
                <span class="op-link primary" @click="handleEditModule(mod)">需求分析</span>
                <span class="badge">已添加</span>
              </template>
              <span v-else class="op-link danger" @click="handleRemoveModuleRow(index)">删除</span>
            </div>
          </div>
          <van-empty v-if="moduleAdjust.list.length === 0" description="暂无模块，请重新推荐或手动添加" />
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="moduleAdjust.visible = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="moduleAdjust.saving"
            @click="handleModuleAdjustSubmit">确认提交</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 智能调整模块字段 -->
    <van-popup v-model:show="fieldAdjust.visible" position="bottom" round :style="{ height: '95%' }"
      @closed="handleFieldAdjustClosed">
      <div class="panel">
        <div class="panel-header" @touchstart.passive="onTouchStart" @touchmove.passive="swipeClose($event, 'field')"
          @touchend.passive="onTouchEnd">
          <h3>{{ fieldAdjust.subsystemName || '模块字段调整' }}</h3>
          <span class="close-btn" @click="fieldAdjust.visible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-actions">
          <span class="action-chip" @click="fieldMoreVisible = true">更多操作</span>
          <span v-if="currentFieldModule" class="action-chip primary" @click="handleGenerateFields(currentFieldModule)">
            生成字段
          </span>
          <span v-if="currentFieldModule" class="action-chip" @click="handleGenerateRelatedFields(currentFieldModule)">
            相关字段
          </span>
          <span v-if="currentFieldModule" class="action-chip" @click="handleGenerateSelectFields(currentFieldModule)">
            选择类字段
          </span>
        </div>

        <van-tabs v-if="fieldAdjust.modules.length > 0" v-model:active="fieldAdjust.activeModule" shrink
          class="module-tabs">
          <van-tab v-for="mod in fieldAdjust.modules" :key="mod.key" :title="mod.name || '未命名模块'" :name="mod.key" />
        </van-tabs>

        <div class="panel-body">
          <van-loading v-if="fieldAdjust.loading" class="list-loading" size="20px">加载中...</van-loading>
          <template v-else>
            <div v-for="(field, index) in currentFields" :key="field.id || 'new_' + index" class="field-card">
              <div class="field-head" @click="openFieldForm(field)">
                <span class="field-name">{{ field.name || '未命名字段' }}</span>
                <van-tag :type="field.isNew ? 'warning' : 'success'" plain>
                  {{ field.isNew ? '待新增' : '已添加' }}
                </van-tag>
              </div>
              <div class="field-meta">
                <span class="meta-item">{{ field.columnName || '未填写英文名' }}</span>
                <span class="meta-item">{{ getComponentTypeLabel(field.fieldType) }}</span>
              </div>
              <div class="field-ops">
                <span class="op-link" @click="openFieldForm(field)">编辑</span>
                <span v-if="isSelectField(field.fieldType) && !field.isNew" class="op-link primary"
                  @click="openDict(currentFieldModule, field)">数据字典</span>
                <span v-if="field.isNew" class="op-link danger" @click="handleRemoveField(currentFieldModule, index)">
                  移除
                </span>
                <span v-else class="op-link danger" @click="handleDeleteField(currentFieldModule, index)">删除</span>
              </div>
            </div>
            <van-empty v-if="currentFields.length === 0" description="暂无字段" />
          </template>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="fieldAdjust.visible = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" :loading="fieldAdjust.saving"
            @click="handleFieldSubmit">保存</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 字段编辑 -->
    <van-popup v-model:show="fieldForm.visible" position="bottom" round :style="{ height: '70%' }"
      @closed="handleFieldFormClosed">
      <div class="panel">
        <div class="panel-header" @touchstart.passive="onTouchStart" @touchmove.passive="swipeClose($event, 'fieldForm')"
          @touchend.passive="onTouchEnd">
          <h3>字段编辑</h3>
          <span class="close-btn" @click="fieldForm.visible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-body">
          <van-cell-group :border="false">
            <van-field v-model="fieldForm.name" label="字段名称" placeholder="请输入名称" maxlength="100" required
              :rules="[{ required: true, message: '字段名称不能为空' }]" />
            <van-field v-model="fieldForm.columnName" label="字段英文名称" placeholder="请输入英文名称"
              :readonly="!fieldForm.isNew" :disabled="!fieldForm.isNew" />
            <van-field v-model="fieldForm.typeLabel" label="字段类别" readonly is-link placeholder="请选择字段类别"
              :disabled="!fieldForm.isNew || fieldForm.columnName === 'category_id'" @click="openFieldTypePicker" />
          </van-cell-group>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="fieldForm.visible = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" @click="handleFieldFormSubmit">确定</van-button>
        </div>
      </div>
    </van-popup>

    <van-popup v-model:show="fieldTypePickerVisible" position="bottom" round>
      <van-picker :columns="fieldTypeColumns" @confirm="handleFieldTypeConfirm" @cancel="fieldTypePickerVisible = false" />
    </van-popup>

    <!-- 数据字典 -->
    <van-popup v-model:show="dict.visible" position="bottom" round :style="{ height: '90%' }" @closed="handleDictClosed">
      <div class="panel">
        <div class="panel-header" @touchstart.passive="onTouchStart" @touchmove.passive="swipeClose($event, 'dict')"
          @touchend.passive="onTouchEnd">
          <h3>{{ dict.moduleName }}-{{ dict.fieldName }} 数据字典</h3>
          <span class="close-btn" @click="dict.visible = false">
            <van-icon name="cross" size="18" />
          </span>
        </div>

        <div class="panel-actions">
          <span class="action-chip" @click="handleAddDictEntry">添加选项</span>
          <span class="action-chip primary" @click="handleAiGenerateDict">请生成数据字典</span>
        </div>

        <div class="panel-body">
          <van-loading v-if="dict.loading" class="list-loading" size="20px">加载中...</van-loading>
          <template v-else>
            <div v-for="item in flatDictEntries" :key="item.node.id" class="edit-row"
              :style="{ marginLeft: item.level * 16 + 'px' }">
              <van-field v-model="item.node.name" class="edit-field" placeholder="请输入分选项名称" maxlength="100" />
              <div class="edit-row-ops">
                <span v-if="item.node.isSaved" class="op-link primary" @click="handleAddSubDictEntry(item.node)">添加子项</span>
                <span v-if="item.node.isSaved" class="op-link danger" @click="handleDeleteDictEntry(item.node)">删除</span>
                <span v-else class="op-link danger" @click="handleRemoveDictEntry(item.node)">移除</span>
              </div>
            </div>
            <van-empty v-if="flatDictEntries.length === 0" description="暂无字典选项" />
          </template>
        </div>

        <div class="panel-footer">
          <van-button round block plain class="footer-btn" @click="dict.visible = false">取消</van-button>
          <van-button round block type="primary" class="footer-btn" @click="handleDictSubmit">确认提交</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 批量操作（推荐页面） -->
    <van-action-sheet v-model:show="batchActionVisible" :actions="batchActions" cancel-text="取消"
      close-on-click-action @select="handleBatchAction" />

    <!-- 字段调整更多操作 -->
    <van-action-sheet v-model:show="fieldMoreVisible" :actions="fieldMoreActions" cancel-text="取消"
      close-on-click-action @select="handleFieldMoreAction" />

    <!-- 删除方式选择 -->
    <van-action-sheet v-model:show="deleteType.visible" :actions="deleteTypeActions" cancel-text="取消"
      close-on-click-action @select="handleDeleteTypeSelect" />
  </div>
</template>

<script setup name="MobileAiAssist">
import { ref, reactive, computed, getCurrentInstance, onMounted, nextTick, watch } from 'vue'
import { useRouter } from 'vue-router'
import { showToast, showSuccessToast, showConfirmDialog } from 'vant'
import { getConfigKey } from '@/api/system/config'
import { delCategoryTree, batchSaveCategoryTree } from '@/api/system/categoryTree'
import { listModelColumnWithParam, batchSaveModelColumn } from '@/api/lowCode/model'
import { delPageSourceByCode, getPageSource } from '@/api/lowCode/dynamicPage'
import { listWorkPortal, addWorkPortal, listPortalModels } from '@/api/lowCode/workPortal'
import { listWorkbench, addWorkbench } from '@/api/lowCode/workbench'
import { getAppPath, copyText } from '@/utils/huidiandian'
import { getToken } from '@/utils/auth'
import { extractJsonItems, idKey } from '@/utils/aiAutoConfig'
import request from '@/utils/request'
import MobilePageHeader from '@/views/mobile/components/MobilePageHeader.vue'

/** 与电脑版一致的提示词 ID */
const PROMPT = {
  subsystemRecommend: '112',
  subsystemCategory: '121',
  subsystemDetailOp: '127',
  subsystemDetailOpData: '305149983517184000',
  subsystemDetailOpUser: '305151470142099456',
  subsystemRolePortal: '352010000000000004',
  subsystemPortalSite: '153',
  moduleReRecommend: '150',
  moduleRequirement: '315334873248305152',
  moduleDetailPage: '132',
  moduleFrontPage: '162',
  moduleBasePage: '305159229076017152',
  workPortal: '128',
  workbench: '313508337834659840',
  fieldSubsystem: '140',
  fieldModule: '141',
  fieldRelated: '136',
  fieldSelect: '156',
  fieldSubsystemRelated: '166',
  dict: '149'
}

const { proxy } = getCurrentInstance()
const router = useRouter()
const { lc_component_to_mysql_type: fieldTypeOptions } = proxy.useDict('lc_component_to_mysql_type')

const tabs = [
  { key: 'subsystem', label: '推荐子系统' },
  { key: 'module', label: '推荐模块' },
  { key: 'field', label: '推荐字段' },
  { key: 'page', label: '推荐页面' },
  { key: 'rule', label: '推荐规则' },
  { key: 'aiPoint', label: '推荐智能点' }
]

const activeTab = ref('subsystem')
const refreshing = ref(false)
const treeLoading = ref(false)
const pageLoading = ref(false)
const systemName = ref('')

const isTreeTab = computed(() => ['subsystem', 'module', 'field'].includes(activeTab.value))

/** 子系统树（推荐子系统 / 推荐模块 / 推荐字段 共用） */
const subsystemList = ref([])
/** 本地存在尚未“确认提交”的调整时，关闭弹层不重新拉取，避免覆盖未提交内容 */
const treeDirty = ref(false)

/** 页面推荐树 */
const pageRecommendList = ref([])
const expandedPageKeys = ref({})
const workPortalNodeId = ref('')

// ==================== 通用工具 ====================

/** 安全解析 AI 返回的 JSON 数组 */
function safeParseJson(resultText) {
  try {
    const jsonMatch = resultText.match(/\[\s*\{[\s\S]*\}\s*\]/)
    const jsonStr = jsonMatch ? jsonMatch[0] : resultText
    try {
      return JSON.parse(jsonStr)
    } catch (jsonErr) {
      try {
        return new Function(`return ${jsonStr}`)()
      } catch (evalErr) {
        return null
      }
    }
  } catch (e) {
    return null
  }
}

/** 从 AI 文本中提取 JSON 对象或数组 */
function safeParseAny(resultText) {
  const jsonMatch = resultText.match(/\{[\s\S]*\}|\[[\s\S]*\]/)
  if (!jsonMatch) return null
  try {
    return JSON.parse(jsonMatch[0])
  } catch (e) {
    try {
      return new Function(`return ${jsonMatch[0]}`)()
    } catch (e2) {
      return null
    }
  }
}

/** 按组件类型从字典解析 SQL 物理类型 */
function resolveColumnType(componentType) {
  if (!componentType) return undefined
  const dict = fieldTypeOptions.value.find(d => d.label === String(componentType).toLowerCase())
  return dict ? dict.value : undefined
}

/** 选择类字段默认使用文本选项 */
function resolveOptionType(componentType, explicitOptionType) {
  if (explicitOptionType) return explicitOptionType
  const selectTypes = ['cascader', 'select', 'radio', 'checkbox', 'tree-select', 'transfer', 'checkbox-group']
  return selectTypes.includes(componentType) ? 'text' : undefined
}

function normalizeRelateType(type) {
  return ['insert', 'select'].includes(type) ? type : 'select'
}

function isSelectField(type) {
  return ['cascader', 'select', 'radio', 'checkbox'].includes(type)
}

/** 是否为相关字段类型 */
function isRelateFieldType(rawType) {
  if (!rawType) return false
  const type = String(rawType).trim()
  return type === 'input-relate' || type === '相关字段' || type === '关联选择' || type === '关联字段'
}

/** AI 推荐相关字段：选择数量限制，未指定时默认 99 */
function resolveRelateSelectLimit(componentType, explicitLimit) {
  if (!isRelateFieldType(componentType)) return undefined
  if (explicitLimit != null && explicitLimit !== '') {
    const n = Number(explicitLimit)
    return Number.isFinite(n) && n > 0 ? n : 99
  }
  return 99
}

function getComponentTypeLabel(componentType) {
  if (!componentType) return '未设置'
  const dict = fieldTypeOptions.value.find(d => d.label === componentType)
  return dict ? (dict.remark || dict.label) : componentType
}

// ==================== 通用 AI 生成与对话 ====================

const aiBodyRef = ref(null)
const ai = reactive({
  visible: false,
  title: '',
  question: '',
  result: '',
  loading: false,
  taskId: '',
  onConfirm: null
})
let aiAbortController = null

// ===== 对话气泡：通栏 + 固定 6 行高度（超出部分由内容框内部滚动） =====
const BUBBLE_LINE_HEIGHT = 20      // 与 .bubble-field 的 line-height 保持一致
const BUBBLE_COLLAPSED_LINES = 6   // 内容框最多显示 6 行，超出上下滚动
const BUBBLE_COLLAPSED_HEIGHT = BUBBLE_LINE_HEIGHT * BUBBLE_COLLAPSED_LINES // 120px

const collapsedAutosize = { minHeight: 0, maxHeight: BUBBLE_COLLAPSED_HEIGHT }

/** 打开 AI 生成弹层，先拉取提示词正文 */
function openAiDialog(title, promptParams, onConfirm) {
  ai.title = title
  ai.question = ''
  ai.result = ''
  ai.loading = false
  ai.taskId = ''
  ai.onConfirm = onConfirm
  ai.visible = true
  if (promptParams && promptParams.id) {
    request({
      url: '/ai/prompt/detail',
      method: 'get',
      params: promptParams
    }).then(res => {
      ai.question = res.content || ''
    }).catch(() => {
      showToast('获取提示词失败')
    })
  }
}

/** 流式分片文本提取 */
function extractStreamChunkText(rawContent) {
  const text = (rawContent || '').trim()
  if (!text || text === '[DONE]') return ''
  try {
    const parsed = JSON.parse(text)
    if (parsed && typeof parsed === 'object') {
      if (parsed.content != null) return String(parsed.content)
      if (parsed.choices?.[0]?.delta?.content != null) return String(parsed.choices[0].delta.content)
      return ''
    }
  } catch (e) {
    // 非 JSON 对象时按原样追加
  }
  return text
}

/** 结果区自动滚动到底部 */
function scrollChatToBottom() {
  nextTick(() => {
    const el = aiBodyRef.value
    if (el) {
      el.scrollTop = el.scrollHeight
    }
  })
}

watch(() => ai.result, () => {
  if (ai.loading) {
    scrollChatToBottom()
  }
})

/** 开始编写 */
function handleAiExecute() {
  if (!ai.question) {
    showToast('提问内容不能为空')
    return
  }
  if (!ai.taskId) {
    ai.taskId = 'task_' + Date.now() + '_' + Math.random().toString(36).substring(2, 9)
    ai.result = ''
  }
  performStreamRequest(ai.question, ai.taskId)
}

/** 继续编写 */
function handleAiContinue() {
  if (!ai.result) return
  const newTaskId = 'task_cont_' + Date.now() + '_' + Math.random().toString(36).substring(2, 9)
  const lastPart = ai.result.slice(-500)
  const continuationPrompt = `请接着下面的内容继续写，不要重复已有的内容：\n\n[...省略前面内容...]\n${lastPart}`
  performStreamRequest(continuationPrompt, newTaskId, true)
}

/** 统一的流式请求 */
async function performStreamRequest(content, taskId, isAppend = false) {
  ai.loading = true
  const originalResult = isAppend ? ai.result : ''
  if (aiAbortController) aiAbortController.abort()
  aiAbortController = new AbortController()

  try {
    const response = await fetch(`${import.meta.env.VITE_APP_BASE_API}/ai/chat/stream`, {
      method: 'POST',
      headers: {
        'Authorization': 'Bearer ' + getToken(),
        'Content-Type': 'application/json',
        'Accept': 'text/event-stream'
      },
      signal: aiAbortController.signal,
      body: JSON.stringify({
        content: content,
        taskId: taskId
      })
    })

    if (!response.ok) {
      throw new Error(`HTTP error! status: ${response.status}`)
    }

    const contentType = response.headers.get('content-type') || ''
    if (contentType.includes('application/json')) {
      const errJson = await response.json().catch(() => ({}))
      ai.loading = false
      showToast(errJson.msg || '推荐执行失败')
      return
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
            const chunk = line.slice(5)
            if (chunk === '[DONE]') {
              ai.loading = false
              showSuccessToast(isAppend ? '已继续生成完成' : '推荐已完成')
              return
            }
            const chunkText = extractStreamChunkText(chunk)
            if (chunkText) {
              fullText += chunkText
              ai.result = originalResult + fullText
            }
          }
        }

        if (done) break
      }
    } finally {
      reader.releaseLock()
    }

    ai.loading = false
    showSuccessToast(isAppend ? '已继续生成完成' : '推荐已完成')
  } catch (err) {
    if (err.name === 'AbortError') {
      return
    }
    ai.loading = false
    showToast('连接中断，请重试')
  }
}

/** 确定应用 */
function handleAiConfirm() {
  if (!ai.result) {
    showToast('暂无推荐结果可确认')
    return
  }
  const confirm = ai.onConfirm
  ai.visible = false
  if (typeof confirm === 'function') {
    confirm(ai.result)
  }
}

/** 取消生成 */
function handleAiCancel() {
  if (aiAbortController) {
    aiAbortController.abort()
    aiAbortController = null
  }
  ai.loading = false
  ai.visible = false
}

/** 关闭后终止请求并刷新背后数据 */
function handleAiClosed() {
  if (aiAbortController) {
    aiAbortController.abort()
    aiAbortController = null
  }
  ai.loading = false
  refreshActiveTab()
}

/** 复制提问内容 */
function copyQuestion() {
  if (!ai.question) {
    showToast('暂无内容可复制')
    return
  }
  copyText(ai.question).then(() => {
    showSuccessToast('复制成功')
  }).catch(() => {
    showToast('复制失败，请手动选中内容')
  })
}

// ==================== 弹层手势关闭 ====================

const dragStartY = ref(0)

function onTouchStart(event) {
  dragStartY.value = event.touches[0].clientY
}

function swipeClose(event, target) {
  if (event.touches[0].clientY - dragStartY.value <= 80) return
  if (target === 'ai') ai.visible = false
  else if (target === 'subsystem') subsystemForm.visible = false
  else if (target === 'module') moduleAdjust.visible = false
  else if (target === 'field') fieldAdjust.visible = false
  else if (target === 'fieldForm') fieldForm.visible = false
  else if (target === 'dict') dict.visible = false
}

function onTouchEnd() {
  dragStartY.value = 0
}

// ==================== 数据加载 ====================

/** 获取系统名称 */
function getSystemName() {
  getConfigKey('sys.index.title').then(res => {
    if (res.msg) {
      systemName.value = res.msg
    }
  }).catch(() => {})
}

/** 获取子系统树 */
function getSubsystemTree() {
  treeLoading.value = true
  return request({
    url: '/subsystem/tree',
    method: 'get',
    params: { categoryType: 'module_type' }
  }).then(res => {
    const data = (res.data || []).filter(item => item.nodeValue !== 'work_portal' && item.value !== 'work_portal')
    const mapLabelToName = (nodes) => {
      nodes.forEach(node => {
        if (node.label && !node.name) {
          node.name = node.label
        }
        if (node.children && node.children.length > 0) {
          mapLabelToName(node.children)
        }
      })
    }
    mapLabelToName(data)
    subsystemList.value = data
    treeDirty.value = false
  }).catch(() => {}).finally(() => {
    treeLoading.value = false
    refreshing.value = false
  })
}

/** 获取页面推荐树 */
function getPageTree() {
  pageLoading.value = true
  return request({
    url: '/subsystem/tree',
    method: 'get',
    params: { isLoadPage: true }
  }).then(res => {
    pageRecommendList.value = (res.data || []).map(node => transformPageNode(node, 0))
    expandedPageKeys.value = {}
    workPortalNodeId.value = findInternalNodeId(pageRecommendList.value, 'work_portal')
  }).catch(() => {}).finally(() => {
    pageLoading.value = false
    refreshing.value = false
  })
}

/** 拉取某个节点的下级 */
function fetchPageChildren(row) {
  return request({
    url: '/subsystem/tree',
    method: 'get',
    params: {
      parentId: row.id,
      nodeType: row.nodeType,
      isLoadPage: true
    }
  }).then(res => {
    return (res.data || []).map(node => {
      const transformed = transformPageNode(node, (row.level || 0) + 1)
      transformed.parentValue = row.nodeValue
      return transformed
    }).filter(c => c.rowKey !== row.rowKey)
  })
}

/** 节点数据转换 */
function transformPageNode(node, level = 0) {
  const { children, ...rest } = node
  const result = {
    ...rest,
    rowKey: `${node.nodeType}_${node.id}`,
    category: node.nodeType,
    level: level
  }
  if (node.label && !result.name) {
    result.name = node.label
  }
  return result
}

/** 递归查找内部节点 ID */
function findInternalNodeId(list, value) {
  for (const node of list) {
    if (node.value === value) return node.id
    if (node.children && node.children.length > 0) {
      const foundId = findInternalNodeId(node.children, value)
      if (foundId) return foundId
    }
  }
  return ''
}

/** 按展开状态拍平页面树（保留原始节点引用，便于加载下级后刷新） */
const flatPageNodes = computed(() => {
  const out = []
  const walk = (nodes) => {
    nodes.forEach(n => {
      out.push(n)
      if (n.children && n.children.length > 0 && expandedPageKeys.value[n.rowKey]) {
        walk(n.children)
      }
    })
  }
  walk(pageRecommendList.value)
  return out
})

function isPageNodeExpanded(node) {
  return !!expandedPageKeys.value[node.rowKey]
}

/** 展开 / 收起页面节点（首次展开时拉取下级） */
async function togglePageNode(node) {
  if (expandedPageKeys.value[node.rowKey]) {
    expandedPageKeys.value = { ...expandedPageKeys.value, [node.rowKey]: false }
    return
  }
  if ((!node.children || node.children.length === 0) && node.hasChildren) {
    pageLoading.value = true
    try {
      const children = await fetchPageChildren(node)
      node.children = children
    } catch (e) {
      node.children = []
    } finally {
      pageLoading.value = false
    }
  }
  expandedPageKeys.value = { ...expandedPageKeys.value, [node.rowKey]: true }
}

function categoryLabel(cat) {
  return { '1': '子系统', '2': '模块', '3': '页面' }[cat] || cat
}

function categoryTagType(cat) {
  return { '1': 'primary', '2': 'success', '3': 'warning' }[cat] || 'default'
}

/** 刷新当前页签背后数据 */
function refreshActiveTab() {
  if (activeTab.value === 'page') {
    getPageTree()
  } else if (isTreeTab.value) {
    refreshTreeAfterModal()
  }
}

/** 关闭弹层后刷新子系统树（存在未提交调整时保持当前列表） */
function refreshTreeAfterModal() {
  if (treeDirty.value) return
  getSubsystemTree()
}

function handleTabChange() {
  if (activeTab.value === 'page' && pageRecommendList.value.length === 0) {
    getPageTree()
  }
}

function onRefresh() {
  refreshing.value = true
  if (activeTab.value === 'page') {
    getPageTree()
  } else {
    getSubsystemTree()
  }
}

function handleRefreshTree() {
  getSubsystemTree().then(() => {
    showSuccessToast('已刷新')
  })
}

// ==================== 推荐子系统 ====================

const subsystemForm = reactive({
  visible: false,
  isEdit: false,
  node: null,
  name: '',
  requirements: ''
})

function openSubsystemForm(node) {
  subsystemForm.isEdit = !!node
  subsystemForm.node = node || null
  subsystemForm.name = node ? (node.name || '') : ''
  subsystemForm.requirements = node ? (node.requirements || '') : ''
  subsystemForm.visible = true
}

function handleSubsystemFormSubmit() {
  if (!subsystemForm.name || !subsystemForm.name.trim()) {
    showToast('子系统名称不能为空')
    return
  }
  const name = subsystemForm.name.trim()
  const requirements = subsystemForm.requirements
  if (subsystemForm.node) {
    subsystemForm.node.name = name
    subsystemForm.node.requirements = requirements
  } else {
    subsystemList.value.push({
      id: null,
      tempId: Math.floor(Date.now() + Math.random() * 1000),
      name: name,
      requirements: requirements,
      parentId: 1,
      nodeType: '1',
      children: []
    })
  }
  subsystemForm.visible = false
  treeDirty.value = true
  showSuccessToast('已更新，请点击确认提交保存')
}

/** 关闭后刷新背后数据 */
function handleSubsystemFormClosed() {
  refreshTreeAfterModal()
}

/** 移除未保存的节点 */
function handleRemoveNode(row) {
  const removeNode = (list) => {
    const index = list.findIndex(item => item === row)
    if (index > -1) {
      list.splice(index, 1)
      return true
    }
    for (const item of list) {
      if (item.children && removeNode(item.children)) return true
    }
    return false
  }
  removeNode(subsystemList.value)
  treeDirty.value = true
  showSuccessToast('已移除')
}

/** 重新推荐子系统 */
function handleReRecommendSubsystem() {
  openAiDialog('重新推荐子系统', { id: PROMPT.subsystemRecommend }, (resultText) => {
    processRecommendResult(resultText)
  })
}

/** 处理 AI 推荐结果并合并到列表 */
function processRecommendResult(resultText) {
  const parsed = safeParseJson(resultText)
  if (!Array.isArray(parsed) || parsed.length === 0) {
    showToast('未能从结果中解析出有效内容，请检查返回格式')
    return
  }

  let addSubsystemCount = 0
  let addModuleCount = 0

  parsed.forEach(item => {
    if (!item.name) return

    let subsystemNode = subsystemList.value.find(s => s.name === item.name)
    if (!subsystemNode) {
      subsystemNode = {
        id: null,
        tempId: Math.floor(Date.now() + Math.random() * 1000),
        name: item.name,
        requirements: item.requirements,
        parentId: 1,
        nodeType: '1',
        children: []
      }
      subsystemList.value.push(subsystemNode)
      addSubsystemCount++
    } else if (item.requirements) {
      subsystemNode.requirements = item.requirements
    }

    if (Array.isArray(item.tables)) {
      item.tables.forEach(tableName => {
        if (!tableName) return
        if (!subsystemNode.children) subsystemNode.children = []
        const childExists = subsystemNode.children.some(c => c.name === tableName)
        if (!childExists) {
          subsystemNode.children.push({
            id: null,
            tempId: Math.floor(Date.now() + Math.random() * 1000),
            name: tableName,
            parentId: subsystemNode.id || subsystemNode.tempId,
            nodeType: '2',
            children: []
          })
          addModuleCount++
        }
      })
    }
  })

  if (addSubsystemCount + addModuleCount > 0) {
    treeDirty.value = true
    showSuccessToast(`已添加 ${addSubsystemCount} 个子系统、${addModuleCount} 个模块`)
  } else {
    showToast('推荐项已在列表中存在，无需重复添加')
  }
}

/** 子系统分类 */
function handleRecommendCategory() {
  openAiDialog('子系统分类', {
    id: PROMPT.subsystemCategory,
    nodeId: '',
    moduleId: '',
    templateId: '',
    columnId: '',
    dataServiceId: '',
    selectedModelIds: '',
    dataId: ''
  }, (resultText) => {
    processCategoryResult(resultText)
  })
}

/** 处理 AI 子系统分类结果 */
function processCategoryResult(resultText) {
  const parsed = safeParseJson(resultText)
  if (!Array.isArray(parsed) || parsed.length === 0) {
    showToast('未能从分类结果中解析出有效内容，请检查返回格式')
    return
  }

  const categoryMap = new Map()
  parsed.forEach(item => {
    if (item.name && item.type) {
      categoryMap.set(item.name, item.type)
    }
  })

  const updateNodeValue = (nodes) => {
    nodes.forEach(node => {
      if (categoryMap.has(node.name)) {
        node.value = categoryMap.get(node.name)
      }
      if (node.children && node.children.length > 0) {
        updateNodeValue(node.children)
      }
    })
  }
  updateNodeValue(subsystemList.value)
  treeDirty.value = true
  showSuccessToast('子系统分类已更新')
}

/** 子系统深度分析 */
function handleSubsystemAnalysis(row) {
  router.push({
    path: getAppPath('/lowCode/subsystem/detail'),
    query: { cagetoryId: row.id }
  })
}

/** 删除已保存的子系统 */
function handleDeleteSubsystem(row) {
  showConfirmDialog({
    title: '删除确认',
    message: `确认要删除子系统“${row.name}”吗？`
  }).then(() => {
    return delCategoryTree(row.id)
  }).then(() => {
    showSuccessToast('删除成功')
    getSubsystemTree()
  }).catch(() => {})
}

/** 确认提交（全量保存子系统与模块） */
function handleConfirmSubsystemSubmit() {
  if (!subsystemList.value || subsystemList.value.length === 0) {
    showToast('当前没有可提交的子系统')
    return
  }

  const flatNodes = []
  const collectNodesDfs = (list) => {
    list.forEach(item => {
      flatNodes.push({
        id: item.id,
        tempId: item.tempId,
        label: item.name,
        nodeType: item.nodeType,
        modelId: item.modelId,
        parentId: item.parentId,
        value: item.value,
        sort: item.sort,
        requirements: item.requirements
      })
      if (item.children && item.children.length > 0) {
        collectNodesDfs(item.children)
      }
    })
  }
  collectNodesDfs(subsystemList.value)

  request({
    url: '/subsystem/batchUpdate',
    method: 'post',
    data: flatNodes
  }).then(() => {
    showSuccessToast('保存成功')
    treeDirty.value = false
    getSubsystemTree()
  }).catch(() => {
    showToast('保存失败，请重试')
  })
}

// ==================== 推荐模块 ====================

const moduleAdjust = reactive({
  visible: false,
  saving: false,
  subsystemId: '',
  subsystemName: '',
  list: []
})

/** 是否“系统管理”子系统（该系统不展示推荐模块入口） */
function isSystemManagementNode(subsystemName) {
  return subsystemName === '系统管理'
}

function openModuleAdjust(node) {
  moduleAdjust.subsystemId = node.id
  moduleAdjust.subsystemName = node.name || ''
  moduleAdjust.saving = false
  moduleAdjust.list = (node.children || []).map(m => ({
    ...m,
    added: true
  }))
  moduleAdjust.visible = true
}

function handleModuleAdjustClosed() {
  refreshTreeAfterModal()
}

function handleAddModuleRow() {
  moduleAdjust.list.push({
    name: '',
    categoryId: moduleAdjust.subsystemId,
    orderNum: moduleAdjust.list.length + 1,
    added: false
  })
}

function handleRemoveModuleRow(index) {
  moduleAdjust.list.splice(index, 1)
}

/** 修改模块 / 需求分析：跳转模型编辑页 */
function handleEditModule(mod) {
  if (!mod.name || !mod.name.trim()) {
    showToast('请先输入模块名称')
    return
  }
  moduleAdjust.visible = false
  const path = mod.id ? `/lowCode/model/edit/${mod.id}` : '/lowCode/model/edit'
  const query = mod.id ? {} : { moduleName: mod.name.trim(), tableComment: mod.name.trim() }
  router.push({ path: getAppPath(path), query })
}

function handleEditSubsystem(node) {
  const path = node.id ? `/system/categoryTree/edit/${node.id}` : '/system/categoryTree/edit'
  const query = node.id ? {} : { nodeName: node.name, categoryType: 'module_type' }
  router.push({ path: getAppPath(path), query })
}

/** 删除已保存的模块 */
function handleDeleteModule(mod) {
  showConfirmDialog({
    title: '删除确认',
    message: `确认要删除模块“${mod.name}”吗？`
  }).then(() => {
    return request({
      url: `/api/lc/model/table/${mod.id}`,
      method: 'delete'
    })
  }).then(() => {
    showSuccessToast('删除成功')
    getSubsystemTree()
  }).catch(() => {})
}

/** 重新推荐模块 */
function handleReRecommendModules() {
  openAiDialog('重新推荐业务模块', {
    id: PROMPT.moduleReRecommend,
    nodeId: moduleAdjust.subsystemId || ''
  }, (resultText) => {
    const jsonMatch = resultText.match(/\[[\s\S]*\]/)
    if (!jsonMatch) {
      showToast('未能解析出模块列表，请检查返回格式')
      return
    }
    let parsed
    try {
      parsed = JSON.parse(jsonMatch[0])
    } catch (e) {
      showToast('内容解析失败')
      return
    }
    if (!Array.isArray(parsed) || parsed.length === 0) {
      showToast('推荐结果为空')
      return
    }

    let addCount = 0
    parsed.forEach(item => {
      const name = typeof item === 'string' ? item : item.name
      const content = typeof item === 'string' ? '' : item.content
      if (name && !moduleAdjust.list.some(m => (m.name || '').trim() === name.trim())) {
        moduleAdjust.list.push({
          name: name.trim(),
          tableComment: content ? content.trim() : '',
          categoryId: moduleAdjust.subsystemId,
          orderNum: moduleAdjust.list.length + 1,
          added: false
        })
        addCount++
      }
    })
    if (addCount > 0) {
      showSuccessToast(`已同步 ${addCount} 个推荐模块`)
    } else {
      showToast('所有推荐模块已在当前列表中')
    }
  })
}

/** 已有模块需求分析 */
function handleModuleRequirementAnalysis() {
  openAiDialog('已有模块需求分析', {
    id: PROMPT.moduleRequirement,
    nodeId: moduleAdjust.subsystemId || '',
    moduleId: '',
    templateId: '',
    columnId: '',
    dataServiceId: '',
    selectedModelIds: '',
    dataId: ''
  }, (resultText) => {
    const jsonMatch = resultText.match(/\[[\s\S]*\]/)
    if (!jsonMatch) {
      showToast('未能解析出需求分析结果，请检查返回格式')
      return
    }
    let parsed
    try {
      parsed = JSON.parse(jsonMatch[0])
    } catch (e) {
      showToast('需求分析解析失败')
      return
    }
    if (!Array.isArray(parsed) || parsed.length === 0) {
      showToast('分析结果为空')
      return
    }

    let updateCount = 0
    parsed.forEach(item => {
      const name = item.name
      const content = item.content
      if (name && content) {
        const targetModule = moduleAdjust.list.find(m => m.name && m.name.trim() === name.trim())
        if (targetModule) {
          targetModule.tableComment = content.trim()
          updateCount++
        }
      }
    })
    if (updateCount > 0) {
      showSuccessToast(`已为 ${updateCount} 个模块补充需求分析描述`)
    } else {
      showToast('未匹配到相对应的已有模块')
    }
  })
}

/** 批量保存模块调整 */
function handleModuleAdjustSubmit() {
  if (!moduleAdjust.list || moduleAdjust.list.length === 0) {
    showToast('当前没有可提交的模块')
    return
  }
  if (moduleAdjust.list.some(m => !m.name || !m.name.trim())) {
    showToast('模块名称不能为空')
    return
  }

  moduleAdjust.saving = true
  const submitData = moduleAdjust.list.map((m, idx) => ({
    id: m.id || null,
    moduleName: m.name.trim(),
    tableName: m.tableName,
    tableComment: m.tableComment || null,
    categoryId: m.categoryId || moduleAdjust.subsystemId,
    orderNum: m.orderNum || (idx + 1)
  }))

  request({
    url: '/api/lc/model/table/batchUpdate',
    method: 'post',
    data: submitData
  }).then(() => {
    showSuccessToast('模块调整保存成功')
    treeDirty.value = false
    moduleAdjust.visible = false
  }).catch(() => {
    showToast('操作失败，请确保后端服务正常')
  }).finally(() => {
    moduleAdjust.saving = false
  })
}

// ==================== 推荐字段 ====================

const fieldMoreVisible = ref(false)
const fieldMoreActions = [
  { name: '生成子系统各模块字段', value: 'subsystemFields' },
  { name: '生成子系统各模块相关字段', value: 'subsystemRelated' }
]

const fieldAdjust = reactive({
  visible: false,
  loading: false,
  saving: false,
  subsystemId: '',
  subsystemName: '',
  activeModule: '',
  modules: []
})

const currentFieldModule = computed(() => {
  if (!fieldAdjust.activeModule) return null
  return fieldAdjust.modules.find(m => m.key === fieldAdjust.activeModule) || null
})

const currentFields = computed(() => {
  const mod = currentFieldModule.value
  return mod ? (mod.fields || []) : []
})

function openFieldAdjust(node) {
  fieldAdjust.subsystemId = node.id
  fieldAdjust.subsystemName = node.name || ''
  fieldAdjust.saving = false
  fieldAdjust.loading = true
  fieldAdjust.modules = (node.children || []).map(m => ({
    ...m,
    key: String(m.id || m.tempId),
    fields: []
  }))
  fieldAdjust.activeModule = fieldAdjust.modules.length > 0 ? fieldAdjust.modules[0].key : ''
  fieldAdjust.visible = true
  loadAllModulesFields()
}

function handleFieldAdjustClosed() {
  refreshTreeAfterModal()
}

/** 一次性加载所有模块字段 */
function loadAllModulesFields() {
  const targets = fieldAdjust.modules.filter(m => m.id)
  if (targets.length === 0) {
    fieldAdjust.loading = false
    return Promise.resolve()
  }
  fieldAdjust.loading = true
  return Promise.all(targets.map(m => loadModuleFields(m))).finally(() => {
    fieldAdjust.loading = false
  })
}

/** 加载单个模块字段 */
function loadModuleFields(mod) {
  return listModelColumnWithParam({ tableId: mod.id, columnCategory: 'business' }).then(res => {
    if (res.code === 200 && res.data && res.data.records) {
      mod.fields = res.data.records.map(col => ({
        id: col.id,
        name: col.columnComment || col.columnName,
        columnName: col.columnName,
        fieldType: col.componentType || 'input',
        relate: col.relate || '',
        relateType: normalizeRelateType(col.relateType),
        selectLimit: col.selectLimit,
        isList: col.isList,
        isQuery: col.isQuery,
        options: col.options || '',
        optionType: col.optionType || (isSelectField(col.componentType) ? 'text' : undefined),
        added: true,
        isNew: false
      }))
    }
  }).catch(() => {
    showToast('加载字段失败')
  })
}

/** 中文类型 → 标准组件类型 */
const chineseTypeMap = {
  '文本': 'input',
  '输入': 'input',
  '单行文本': 'input',
  '多行文本': 'textarea',
  '大文本': 'textarea',
  '数字': 'number',
  '整数': 'number',
  '选项': 'select',
  '下拉选择': 'select',
  '下拉选择器': 'select',
  '级联': 'cascader',
  '级联选择': 'cascader',
  '级联选择器': 'cascader',
  '复选框': 'checkbox',
  '多选': 'checkbox',
  '多选框': 'checkbox',
  '单选框': 'radio',
  '单选': 'radio',
  '日期': 'date',
  '日期时间': 'datetime',
  '时间': 'time',
  '日期范围': 'daterange',
  '范围选择': 'daterange',
  '文件上传': 'upload',
  '附件上传': 'upload',
  '图片上传': 'upload-image',
  '图片': 'upload-image',
  '开关': 'switch',
  '滑块': 'slider',
  '评分': 'rate',
  '城市选择': 'cascader',
  '省市区选择': 'cascader',
  '地址选择': 'cascader',
  '颜色': 'color-picker',
  '颜色选择': 'color-picker',
  '富文本': 'editor',
  '富文本编辑器': 'editor',
  '相关字段': 'input-relate',
  '关联选择': 'input-relate',
  '关联字段': 'input-relate',
  '相关用户': 'relate-user',
  '用户选择': 'relate-user',
  '所属部门': 'relate-dept',
  '部门选择': 'relate-dept',
  '部门级联': 'relate-dept'
}

function mapChineseType(chineseType) {
  if (!chineseType) return 'input'
  return chineseTypeMap[chineseType] || chineseType
}

/** 统一字段分发逻辑 */
function distributeFields(targetMod, columns, options = {}) {
  const convertRelateToText = !!options.convertRelateToText
  const replacedTypes = new Set()
  const initialFieldsLength = targetMod.fields.length

  columns.forEach(f => {
    let fieldRelate = f.relate || ''
    const columnName = f.name || ''
    const fieldName = typeof f === 'string' ? f : (f.desc || '')

    const excludeFields = ['id', 'title', 'summary', 'category_id', 'attachment', 'user_id', 'dept_id', 'unit_id', 'create_time', 'update_time', 'audit_status', 'del_flag']
    if (excludeFields.includes(columnName.toLowerCase()) || excludeFields.includes(fieldName.toLowerCase())) return

    const dictEntry = fieldTypeOptions.value.find(d => d.remark === f.type)
    let fieldType = dictEntry ? dictEntry.label : (f.type || 'input')
    let relateType = f.relateType

    if (convertRelateToText && (isRelateFieldType(fieldType) || isRelateFieldType(f.type))) {
      fieldType = 'input'
      fieldRelate = ''
      relateType = ''
    }

    const typeToDefaultCol = {
      'input': 'title',
      'textarea': 'summary',
      'upload': 'attachment'
    }
    let defaultColName = typeToDefaultCol[fieldType]
    if (isSelectField(fieldType)) {
      defaultColName = 'category_id'
    }

    if (initialFieldsLength === 4 && defaultColName && !replacedTypes.has(defaultColName)) {
      const defaultField = targetMod.fields.find(ex => ex.columnName === defaultColName)
      if (defaultField && !defaultField.isNew) {
        defaultField.name = fieldName
        if (defaultColName !== 'category_id') {
          defaultField.fieldType = fieldType
        } else {
          defaultField.options = Array.isArray(f.options) ? f.options.join(',') : (f.options || '')
          defaultField.optionType = f.optionType || 'text'
        }
        replacedTypes.add(defaultColName)
        return
      }
    }

    const isExist = targetMod.fields.some(ex =>
      (fieldName && ex.name === fieldName) ||
      (columnName && ex.columnName === columnName)
    )

    if (!isExist) {
      const newField = {
        name: fieldName,
        fieldType: fieldType,
        columnName: columnName,
        relate: fieldRelate,
        relateType: normalizeRelateType(relateType),
        options: Array.isArray(f.options) ? f.options.join(',') : (f.options || ''),
        optionType: f.optionType || (isSelectField(fieldType) ? 'text' : undefined),
        isList: String(f.list || '').trim() === '显示' ? 1 : 0,
        added: false,
        isNew: true
      }
      const selectLimit = resolveRelateSelectLimit(fieldType, f.selectLimit ?? f.select_limit)
      if (selectLimit != null) {
        newField.selectLimit = selectLimit
      }
      targetMod.fields.push(newField)
    }
  })
}

/** 为单个模块生成字段 */
function handleGenerateFields(mod) {
  if (!mod || !mod.id) {
    showToast('模块信息不完整，请先保存模块')
    return
  }
  openAiDialog(`为模块“${mod.name}”生成字段`, {
    id: PROMPT.fieldModule,
    moduleId: mod.id || ''
  }, (resultText) => {
    const jsonMatch = resultText.match(/\[[\s\S]*\]/)
    if (!jsonMatch) {
      showToast('未能解析出字段列表，请检查返回格式')
      return
    }
    let parsed
    try {
      parsed = JSON.parse(jsonMatch[0])
    } catch (e) {
      try {
        parsed = new Function(`return ${jsonMatch[0]}`)()
      } catch (e2) {
        showToast('字段解析失败')
        return
      }
    }
    if (Array.isArray(parsed)) {
      distributeFields(mod, parsed, { convertRelateToText: true })
      showSuccessToast(`已生成 ${parsed.length} 个字段建议`)
    }
  })
}

/** 为单个模块生成相关字段 */
function handleGenerateRelatedFields(mod) {
  if (!mod || !mod.id) {
    showToast('模块信息不完整，请先保存模块')
    return
  }
  openAiDialog(`为模块“${mod.name}”生成相关字段`, {
    id: PROMPT.fieldRelated,
    nodeId: fieldAdjust.subsystemId || '',
    moduleId: mod.id || ''
  }, (resultText) => {
    const parsed = safeParseAny(resultText)
    const columnsArray = Array.isArray(parsed) ? parsed : (parsed && Array.isArray(parsed.columns) ? parsed.columns : [])
    if (columnsArray.length > 0) {
      distributeFields(mod, columnsArray)
      showSuccessToast(`已生成 ${columnsArray.length} 个相关字段建议`)
    } else {
      showToast('未能解析出相关字段，请检查返回格式')
    }
  })
}

/** 为单个模块生成选择类字段 */
function handleGenerateSelectFields(mod) {
  if (!mod || !mod.id) {
    showToast('模块信息不完整，请先保存模块')
    return
  }
  openAiDialog(`为模块“${mod.name}”生成选择类字段建议`, {
    id: PROMPT.fieldSelect,
    nodeId: fieldAdjust.subsystemId || '',
    moduleId: mod.id || ''
  }, (resultText) => {
    const parsed = safeParseAny(resultText)
    const columnsArray = Array.isArray(parsed) ? parsed : (parsed && Array.isArray(parsed.columns) ? parsed.columns : [])
    if (columnsArray.length > 0) {
      distributeFields(mod, columnsArray)
      showSuccessToast(`已生成 ${columnsArray.length} 个选择类字段建议`)
    } else {
      showToast('未能解析出选择类字段，请检查返回格式')
    }
  })
}

/** 更多操作：子系统级字段生成 */
function handleFieldMoreAction(action) {
  fieldMoreVisible.value = false
  if (action.value === 'subsystemFields') {
    handleGenerateSubsystemFields()
  } else if (action.value === 'subsystemRelated') {
    handleGenerateAllRelatedFields()
  }
}

/** 全量生成各模块字段（提示词 140） */
function handleGenerateSubsystemFields() {
  openAiDialog(`为子系统“${fieldAdjust.subsystemName}”生成各模块字段建议`, {
    id: PROMPT.fieldSubsystem,
    nodeId: fieldAdjust.subsystemId || ''
  }, (resultText) => {
    const parsed = safeParseAny(resultText)
    if (!Array.isArray(parsed)) {
      showToast('未能解析出字段建议，请检查返回格式')
      return
    }
    parsed.forEach(item => {
      const moduleName = item.name || item.module
      if (!moduleName) return
      const targetMod = fieldAdjust.modules.find(m => m.name === moduleName || m.tableName === moduleName)
      if (targetMod) {
        distributeFields(targetMod, item.columns || [], { convertRelateToText: true })
      }
    })
    showSuccessToast('子系统模块字段建议已分发')
  })
}

/** 为整个子系统所有模块生成相关字段（提示词 166） */
function handleGenerateAllRelatedFields() {
  openAiDialog(`为子系统“${fieldAdjust.subsystemName}”生成各模块相关字段`, {
    id: PROMPT.fieldSubsystemRelated,
    nodeId: fieldAdjust.subsystemId || ''
  }, (resultText) => {
    const parsed = safeParseAny(resultText)
    if (!Array.isArray(parsed)) {
      showToast('未能解析出相关字段，请检查返回格式')
      return
    }
    parsed.forEach(item => {
      if (!item.module) return
      const targetMod = fieldAdjust.modules.find(m => m.name === item.module || m.tableName === item.module)
      if (targetMod) {
        distributeFields(targetMod, item.columns || [])
      }
    })
    showSuccessToast('全局模块相关字段建议已生成并分发')
  })
}

/** 移除未保存的字段 */
function handleRemoveField(mod, index) {
  if (!mod) return
  mod.fields.splice(index, 1)
}

/** 已保存字段的删除方式 */
const deleteType = reactive({
  visible: false,
  target: '',
  mod: null,
  index: -1,
  row: null
})

const deleteTypeActions = computed(() => {
  if (deleteType.target === 'field') {
    return [
      { name: '逻辑删除（仅清除低代码配置）', value: 'logical' },
      { name: '物理删除（同时删除数据库字段）', value: 'physical', color: '#EF4444' }
    ]
  }
  return [
    { name: '逻辑删除（停用页面配置）', value: 'logical' },
    { name: '物理删除（删除配置与路由元数据）', value: 'physical', color: '#EF4444' }
  ]
})

function handleDeleteField(mod, index) {
  deleteType.target = 'field'
  deleteType.mod = mod
  deleteType.index = index
  deleteType.row = null
  deleteType.visible = true
}

function handleDeletePage(row) {
  deleteType.target = 'page'
  deleteType.row = row
  deleteType.mod = null
  deleteType.index = -1
  deleteType.visible = true
}

function handleDeleteTypeSelect(action) {
  deleteType.visible = false
  const isPhysical = action.value === 'physical'
  if (deleteType.target === 'field') {
    const mod = deleteType.mod
    const index = deleteType.index
    const field = mod && mod.fields ? mod.fields[index] : null
    if (!field) return
    request({
      url: `/api/lc/model/column/${field.id}`,
      method: 'delete',
      params: { isPhysical: isPhysical }
    }).then(() => {
      showSuccessToast('删除成功')
      mod.fields.splice(index, 1)
    }).catch(() => {})
    return
  }
  const row = deleteType.row
  if (!row) return
  delPageSourceByCode(row.tableName, isPhysical).then(() => {
    showSuccessToast('删除成功')
    refreshPageNode(row.parentId)
  }).catch(() => {})
}

/** 跳转字段管理 */
function handleDesignForm(mod) {
  if (!mod.id) {
    showToast('请先保存模块后再进行字段管理')
    return
  }
  router.push(getAppPath('/columns/model/column/' + mod.id))
}

/** 跳转表单设计器 */
function handleVisualColumn(mod) {
  if (!mod.id) {
    showToast('请先保存模块后再进行表单设计')
    return
  }
  router.push(getAppPath('/columns/model/visualColumn/' + mod.id))
}

/** 批量设计字段（多轮生成与字段替换） */
function handleBatchDesignFields() {
  if (!subsystemList.value || subsystemList.value.length === 0) {
    showToast('暂无可处理的子系统')
    return
  }
  showConfirmDialog({
    title: '请在电脑端执行',
    message: '批量设计字段会为所有子系统模块依次生成并写入字段，耗时较长，请在电脑端执行，以免中途中断。',
    showCancelButton: false,
    confirmButtonText: '知道了'
  }).then(() => {}).catch(() => {})
}

/** 保存字段 */
function handleFieldSubmit() {
  if (fieldAdjust.modules.length === 0) return
  const allFieldsToSave = []
  const targetTypes = ['input', 'date', 'datetime', 'time', 'cascader', 'number', 'slider', 'switch', 'rate']

  fieldAdjust.modules.forEach(mod => {
    (mod.fields || []).forEach(f => {
      if (!mod.id || !f.name) return
      const isNewField = !f.id || f.isNew
      const type = (f.fieldType || '').toLowerCase()
      const isTargetType = targetTypes.includes(type)

      let isListVal = f.isList || 0
      let isQueryVal = f.isQuery || 0
      if (isNewField) {
        isQueryVal = isTargetType ? 1 : 0
      }

      const payload = {
        id: f.id,
        tableId: mod.id,
        columnComment: f.name,
        columnName: f.columnName,
        componentType: f.fieldType,
        columnType: resolveColumnType(f.fieldType),
        columnCategory: 'business',
        relate: f.relate || '',
        relateType: normalizeRelateType(f.relateType),
        options: f.options || '',
        optionType: f.optionType || (isSelectField(f.fieldType) ? 'text' : undefined),
        isList: isListVal,
        isInsert: 1,
        isEdit: 1,
        isDetail: 1,
        isQuery: isQueryVal,
        isExport: 0,
        isImport: 0
      }
      const selectLimit = isNewField
        ? resolveRelateSelectLimit(f.fieldType, f.selectLimit)
        : (isRelateFieldType(f.fieldType) && f.selectLimit != null ? Number(f.selectLimit) : undefined)
      if (selectLimit != null) {
        payload.selectLimit = selectLimit
      }
      allFieldsToSave.push(payload)
    })
  })

  if (allFieldsToSave.length === 0) {
    showToast('暂无待保存的字段')
    return
  }

  fieldAdjust.saving = true
  batchSaveModelColumn(allFieldsToSave).then(res => {
    if (res.code === 200) {
      showSuccessToast('保存成功')
      loadAllModulesFields()
    }
  }).catch(() => {
    showToast('保存失败')
  }).finally(() => {
    fieldAdjust.saving = false
  })
}

/** 字段编辑弹层 */
const fieldForm = reactive({
  visible: false,
  mod: null,
  field: null,
  isNew: false,
  name: '',
  columnName: '',
  typeLabel: ''
})

const fieldTypePickerVisible = ref(false)

const fieldTypeColumns = computed(() => {
  return fieldTypeOptions.value.map(d => ({ text: d.remark || d.label, value: d.label }))
})

function openFieldForm(field) {
  fieldForm.mod = currentFieldModule.value
  fieldForm.field = field
  fieldForm.isNew = !!field.isNew
  fieldForm.name = field.name || ''
  fieldForm.columnName = field.columnName || ''
  fieldForm.typeLabel = getComponentTypeLabel(field.fieldType)
  fieldForm.visible = true
}

function openFieldTypePicker() {
  if (!fieldForm.isNew || fieldForm.columnName === 'category_id') {
    showToast('已保存字段或类别字段不支持修改字段类别')
    return
  }
  fieldTypePickerVisible.value = true
}

function handleFieldTypeConfirm({ selectedOptions }) {
  if (selectedOptions && selectedOptions[0]) {
    fieldForm.typeLabel = selectedOptions[0].text
    fieldForm.field.fieldType = selectedOptions[0].value
  }
  fieldTypePickerVisible.value = false
}

function handleFieldFormSubmit() {
  if (!fieldForm.name || !fieldForm.name.trim()) {
    showToast('字段名称不能为空')
    return
  }
  if (!fieldForm.isNew && (!fieldForm.field.columnName || !fieldForm.field.columnName.trim())) {
    showToast('字段英文名称不能为空')
    return
  }
  const field = fieldForm.field
  field.name = fieldForm.name.trim()
  if (field.isNew) {
    field.columnName = (fieldForm.columnName || '').trim()
    field.optionType = resolveOptionType(field.fieldType, field.optionType)
  }
  fieldForm.visible = false
  showSuccessToast('已更新')
}

function handleFieldFormClosed() {
  fieldForm.mod = null
  fieldForm.field = null
}

// ==================== 数据字典 ====================

const dict = reactive({
  visible: false,
  loading: false,
  module: {},
  field: null,
  moduleName: '',
  fieldName: '',
  entries: []
})

const dictCategoryType = computed(() => {
  return (dict.module.tableName || '') + '_' + (dict.field && dict.field.columnName ? dict.field.columnName : '')
})

/** 拍平字典树用于渲染 */
const flatDictEntries = computed(() => {
  const out = []
  const walk = (list, level) => {
    list.forEach(node => {
      out.push({ node, level })
      if (node.children && node.children.length > 0) {
        walk(node.children, level + 1)
      }
    })
  }
  walk(dict.entries, 0)
  return out
})

function openDict(mod, field) {
  if (!mod || !field) return
  dict.module = mod
  dict.field = field
  dict.moduleName = mod.name || ''
  dict.fieldName = field.name || ''
  dict.entries = []
  dict.visible = true
  loadDictEntries()
}

function handleDictClosed() {
  const mod = dict.module
  const field = dict.field
  dict.entries = []
  dict.field = null
  // 关闭后刷新背后字段数据；该模块存在未保存的新增字段时不覆盖本地编辑
  if (mod && field && (mod.fields || []).every(f => !f.isNew)) {
    loadModuleFields(mod)
  }
}

/** 解析 options 文本为条目 */
function parseOptionsTextToEntries(options) {
  const text = String(options).trim()
  if (!text || text === '[]') return []
  try {
    const parsed = JSON.parse(text)
    if (Array.isArray(parsed)) {
      return parsed.map((item, index) => ({
        name: item.label || item.name || item.nodeName || String(item.id ?? item.value ?? ''),
        isSaved: true,
        id: item.id ?? item.value ?? ('temp_' + Date.now() + index),
        parentId: 0,
        orderNum: (index + 1) * 10,
        children: []
      }))
    }
  } catch (e) {
    // 逗号分隔
  }
  return text.split(',').map((item, index) => {
    const parts = item.split(':')
    const name = (parts.length > 1 ? parts.slice(1).join(':') : parts[0]).trim()
    return {
      name,
      isSaved: true,
      id: 'temp_' + Date.now() + index,
      parentId: 0,
      orderNum: (index + 1) * 10,
      children: []
    }
  }).filter(e => e.name)
}

function mapDictTreeData(list) {
  return list.map((node, index) => {
    const item = {
      name: node.name || node.label || node.nodeName,
      isSaved: true,
      id: node.id,
      parentId: node.parentId,
      orderNum: (index + 1) * 10,
      children: []
    }
    if (node.children && node.children.length > 0) {
      item.children = mapDictTreeData(node.children)
    }
    return item
  })
}

/** 加载字典条目 */
function loadDictEntries() {
  const optionType = dict.field.optionType === 'text' ? 'text' : 'remote'
  const initialOptions = dict.field.options || ''
  if (optionType === 'text' && initialOptions && String(initialOptions).trim() !== '[]') {
    dict.entries = parseOptionsTextToEntries(initialOptions)
    return
  }
  dict.loading = true
  request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType: dictCategoryType.value }
  }).then(res => {
    if (res.code === 200 && res.data && res.data.length > 0) {
      dict.entries = mapDictTreeData(res.data)
    } else if (initialOptions && String(initialOptions).trim() !== '[]') {
      dict.entries = parseOptionsTextToEntries(initialOptions)
    } else {
      dict.entries = []
    }
  }).catch(() => {
    dict.entries = initialOptions ? parseOptionsTextToEntries(initialOptions) : []
  }).finally(() => {
    dict.loading = false
  })
}

function handleAddDictEntry() {
  const nextSort = dict.entries.length > 0
    ? Math.max(...dict.entries.map(e => e.orderNum || 0)) + 10
    : 10
  dict.entries.push({
    name: '',
    id: 'new_' + Date.now() + Math.random(),
    parentId: 0,
    orderNum: nextSort,
    isSaved: false,
    children: []
  })
}

function handleAddSubDictEntry(row) {
  if (!row.isSaved) {
    showToast('新添加的节点请先保存，再添加子项')
    return
  }
  if (!row.children) row.children = []
  const nextSort = row.children.length > 0
    ? Math.max(...row.children.map(e => e.orderNum || 0)) + 10
    : 10
  row.children.push({
    name: '',
    id: 'new_' + Date.now() + Math.random(),
    parentId: row.id,
    orderNum: nextSort,
    isSaved: false,
    children: []
  })
}

function handleRemoveDictEntry(row) {
  const removeFromTree = (list) => {
    for (let i = 0; i < list.length; i++) {
      if (list[i] === row) {
        list.splice(i, 1)
        return true
      }
      if (list[i].children && removeFromTree(list[i].children)) {
        return true
      }
    }
    return false
  }
  removeFromTree(dict.entries)
}

function handleDeleteDictEntry(row) {
  showConfirmDialog({
    title: '删除确认',
    message: `确认要删除“${row.name}”吗？`
  }).then(() => {
    return delCategoryTree(row.id)
  }).then(() => {
    handleRemoveDictEntry(row)
    showSuccessToast('删除成功')
  }).catch(() => {})
}

/** 将 AI 返回的字典项拆成独立名称 */
function flattenDictItems(list) {
  const result = []
  ;(list || []).forEach(item => {
    const name = (typeof item === 'string' ? item : (item?.desc || item?.name || item?.label || '')).trim()
    if (!name) return
    if (/[,，、]/.test(name)) {
      name.split(/[,，、]+/).forEach(part => {
        const n = part.trim()
        if (n) result.push(n)
      })
    } else {
      result.push(name)
    }
  })
  return result
}

/** AI 生成数据字典 */
function handleAiGenerateDict() {
  openAiDialog(`为“${dict.moduleName}-${dict.fieldName}”生成数据字典建议`, {
    id: PROMPT.dict,
    nodeId: fieldAdjust.subsystemId || '',
    columnId: dict.field.id || '',
    moduleId: dict.module.id || dict.module.tempId || ''
  }, (resultText) => {
    let list = []
    const jsonMatch = resultText.match(/\{[\s\S]*\}|\[[\s\S]*\]/)
    if (jsonMatch) {
      try {
        const parsed = JSON.parse(jsonMatch[0])
        list = Array.isArray(parsed) ? parsed : (parsed.options || parsed.columns || parsed.data || [])
      } catch (e) {
        try {
          const parsed = new Function(`return ${jsonMatch[0]}`)()
          list = Array.isArray(parsed) ? parsed : (parsed.options || parsed.columns || parsed.data || [])
        } catch (e2) {
          list = []
        }
      }
    }
    list = flattenDictItems(list)
    if (list.length === 0) {
      const matches = resultText.match(/"([^"]+)"/g)
      if (matches) {
        list = flattenDictItems(matches.map(m => m.replace(/"/g, '')))
      } else {
        list = resultText.split(/[,\s，\n、]+/).filter(i => i.trim() && i.length < 20)
      }
    }
    if (list.length === 0) {
      showToast('未能解析出字典建议，请检查返回格式')
      return
    }

    let placeholderIndex = 0
    let addedCount = 0
    list.forEach(item => {
      const name = (typeof item === 'string' ? item : (item.desc || item.name || '')).trim()
      if (!name || name === '...' || dict.entries.some(e => e.name === name)) return

      let replaced = false
      while (placeholderIndex < dict.entries.length) {
        const entry = dict.entries[placeholderIndex]
        const isPlaceholder = /^(分类|选项)([一二三四五六七八九十]+|[0-9]+)$/.test(entry.name)
        if (isPlaceholder) {
          entry.name = name
          entry.isSaved = false
          replaced = true
          placeholderIndex++
          break
        }
        placeholderIndex++
      }
      if (!replaced) {
        const nextSort = dict.entries.length > 0
          ? Math.max(...dict.entries.map(e => e.orderNum || 0)) + 10
          : 10
        dict.entries.push({
          name,
          id: 'new_' + Date.now() + Math.random(),
          parentId: 0,
          orderNum: nextSort,
          isSaved: false,
          children: []
        })
        addedCount++
      }
    })
    showSuccessToast(`已生成字典建议（新增 ${addedCount} 项），请确认提交`)
  })
}

/** 确认提交字典 */
function handleDictSubmit() {
  const allNodes = []
  let globalOrder = 10
  const flatten = (list, pid) => {
    list.forEach(node => {
      allNodes.push({
        id: typeof node.id === 'string' && node.isSaved ? node.id : null,
        parentId: node.parentId || pid || 0,
        nodeName: node.name,
        categoryType: dictCategoryType.value,
        orderNum: globalOrder,
        status: '0'
      })
      globalOrder += 10
      if (node.children && node.children.length > 0) {
        flatten(node.children, typeof node.id === 'string' && node.isSaved ? node.id : null)
      }
    })
  }
  flatten(dict.entries, 0)

  if (allNodes.length === 0) {
    showToast('请至少添加一个选项')
    return
  }
  if (allNodes.some(n => !n.nodeName || !String(n.nodeName).trim())) {
    showToast('字典选项名称不能为空')
    return
  }

  batchSaveCategoryTree(allNodes).then(res => {
    if (res.code === 200) {
      showSuccessToast('数据字典已保存')
      if (dict.field) {
        dict.field.options = allNodes.map(n => n.nodeName).join(',')
        dict.field.optionType = 'text'
      }
      loadDictEntries()
    }
  }).catch(() => {
    showToast('保存失败')
  })
}

// ==================== 推荐页面 ====================

const batchActionVisible = ref(false)
const batchActions = [
  { name: '设计模块基础页面', value: 'designPages' },
  { name: '设计模块详情页面', value: 'detailPages' },
  { name: '设计子系统页面', value: 'subsystemPages' },
  { name: '批量编写前一半', value: 'writeFirstHalf' },
  { name: '批量编写后一半', value: 'writeSecondHalf' }
]

function handleBatchAction(action) {
  batchActionVisible.value = false
  showConfirmDialog({
    title: '请在电脑端执行',
    message: `“${action.name}”需要连续调用智能体编写页面代码，请在电脑端执行以保证执行完整性。`,
    showCancelButton: false,
    confirmButtonText: '知道了'
  }).then(() => {}).catch(() => {})
}

/** 刷新指定页面节点（或其父节点） */
function refreshPageNode(nodeOrId) {
  if (!nodeOrId) {
    getPageTree()
    return
  }
  const targetId = typeof nodeOrId === 'object' ? nodeOrId.id : nodeOrId
  const findNode = (nodes) => {
    for (const node of nodes) {
      if (String(node.id) === String(targetId)) return node
      if (node.children && node.children.length > 0) {
        const hit = findNode(node.children)
        if (hit) return hit
      }
    }
    return null
  }
  const node = findNode(pageRecommendList.value)
  if (node && node.hasChildren) {
    fetchPageChildren(node).then(children => {
      node.children = children
      expandedPageKeys.value = { ...expandedPageKeys.value, [node.rowKey]: true }
    }).catch(() => {})
  } else {
    getPageTree()
  }
}

/** 解析 AI 返回的页面列表 */
function parseAiResult(resultText) {
  let pageList = []
  try {
    const jsonMatch = resultText.match(/\[\s*\{.*\}\s*\]/s)
    const jsonStr = jsonMatch ? jsonMatch[0] : resultText
    try {
      pageList = JSON.parse(jsonStr)
    } catch (jsonErr) {
      pageList = new Function(`return ${jsonStr}`)()
    }
  } catch (e) {
    const lines = resultText.split('\n')
    lines.forEach(line => {
      const match = line.match(/(.+)\s*\|\s*(.+)\s*\|\s*(.+)/)
      if (match) {
        pageList.push({
          name: match[1].trim().replace(/^\d+\.\s*/, ''),
          type: match[2].trim(),
          content: match[3].trim()
        })
      }
    })
  }

  if (Array.isArray(pageList)) {
    return pageList.map(item => ({
      name: item.name || item.title || '未命名页面',
      type: Array.isArray(item.type) ? item.type[0] : (item.type || '页面'),
      content: item.content || item.description || item.desc || ''
    }))
  }
  return []
}

/** 提交解析后的页面列表并刷新树 */
function commitPages(pageList, rowOrId, type) {
  if (!pageList || pageList.length === 0) {
    showToast('未能解析出页面方案，请检查返回格式')
    return Promise.resolve()
  }
  const nodeId = rowOrId && typeof rowOrId === 'object' ? rowOrId.id : rowOrId
  return request({
    url: '/subsystem/createPage',
    method: 'post',
    params: {
      nodeId: nodeId,
      type: type
    },
    data: pageList
  }).then(res => {
    showSuccessToast(res.msg || `成功创建 ${res.data || pageList.length} 个页面`)
    refreshPageNode(rowOrId)
  }).catch(() => {})
}

/** 子系统：推荐详情操作页面 */
function handleRecommendOp(row) {
  let promptId = PROMPT.subsystemDetailOp
  if (row.nodeValue === '数据分析') {
    promptId = PROMPT.subsystemDetailOpData
  }
  if (row.nodeValue === '用户端') {
    promptId = PROMPT.subsystemDetailOpUser
  }
  openAiDialog('推荐详情操作页面', {
    id: promptId,
    nodeId: row.id,
    moduleId: '',
    templateId: '',
    columnId: '',
    dataId: ''
  }, (resultText) => {
    commitPages(parseAiResult(resultText), row, 'sys')
  })
}

/** 模块：推荐前台页面 */
function handleRecommendFront(row) {
  openAiDialog('推荐前台页面', {
    id: PROMPT.moduleFrontPage,
    nodeId: row.parentId,
    moduleId: row.id,
    templateId: '',
    columnId: '',
    dataServiceId: '',
    selectedModelIds: '',
    dataId: ''
  }, (resultText) => {
    commitPages(parseAiResult(resultText), row, 'module')
  })
}

/** 模块：推荐基础页面 */
function handleRecommendDynamic(row) {
  openAiDialog('推荐基础页面', {
    id: PROMPT.moduleBasePage,
    nodeId: row.parentId,
    moduleId: row.id,
    templateId: '',
    columnId: '',
    dataServiceId: '',
    selectedModelIds: '',
    dataId: ''
  }, (resultText) => {
    commitPages(parseAiResult(resultText), row, 'module')
  })
}

/** 模块：推荐单个详情页 */
function handleRecommendSingle(row) {
  openAiDialog('推荐单个详情页', {
    id: PROMPT.moduleDetailPage,
    nodeId: row.parentId,
    moduleId: row.id,
    templateId: '',
    columnId: '',
    dataId: ''
  }, (resultText) => {
    commitPages(parseAiResult(resultText), row, 'module')
  })
}

/** 子系统：门户网站推荐 */
function handleRecommendPortal(row) {
  openAiDialog('推荐网站页面', {
    id: PROMPT.subsystemPortalSite,
    nodeId: row.id,
    moduleId: '',
    templateId: '',
    columnId: '',
    dataId: ''
  }, (resultText) => {
    commitPages(parseAiResult(resultText), workPortalNodeId.value, 'sys')
  })
}

/** 设计工作门户 */
function handleAddWorkPortal() {
  openAiDialog('推荐工作门户', {
    id: PROMPT.workPortal,
    nodeId: '',
    moduleId: '',
    templateId: '',
    columnId: '',
    dataId: ''
  }, (resultText) => {
    commitPages(parseAiResult(resultText), workPortalNodeId.value, 'sys')
  })
}

/** 设计工作台 */
function handleDesignWorkBench() {
  openAiDialog('设计工作台', {
    id: PROMPT.workbench,
    nodeId: '',
    moduleId: '',
    templateId: '',
    columnId: '',
    dataServiceId: '',
    selectedModelIds: '',
    dataId: ''
  }, (resultText) => {
    commitPages(parseAiResult(resultText), workPortalNodeId.value, 'sys')
  })
}

/** 批量编写手机版页面（智能体任务） */
function handleBatchWriteMobile(node) {
  showConfirmDialog({
    title: '请在电脑端执行',
    message: `“批量编写手机版”需要针对子系统“${node.name}”下的全部页面连续调用智能体编写代码，请在电脑端执行。`,
    showCancelButton: false,
    confirmButtonText: '知道了'
  }).then(() => {}).catch(() => {})
}

/** 子系统：按业务角色推荐工作门户与工作台 */
function handleRecommendRoleWorkPortal(row) {
  openAiDialog('推荐工作门户与工作台', {
    id: PROMPT.subsystemRolePortal,
    nodeId: row.id,
    moduleId: '',
    templateId: '',
    columnId: '',
    dataId: ''
  }, (resultText) => {
    commitRolePortalWorkbenchRecommend(resultText, row)
  })
}

function pairedWorkbenchName(portalName) {
  const name = String(portalName || '').trim()
  if (!name) return ''
  if (name.endsWith('工作门户')) return name.slice(0, -4) + '工作台'
  if (name.endsWith('工作台')) return name
  return name + '工作台'
}

function normalizePortalName(roleName, portalObj) {
  const fromAi = String(portalObj?.portalName || portalObj?.portal_name || '').trim()
  if (fromAi) return fromAi
  const role = String(roleName || '').trim()
  if (!role) return ''
  return role.endsWith('工作门户') ? role : role + '工作门户'
}

function normalizeWorkbenchName(roleName, portalName, workbenchObj) {
  const fromAi = String(workbenchObj?.workbenchName || workbenchObj?.workbench_name || '').trim()
  if (fromAi) return fromAi
  if (portalName) return pairedWorkbenchName(portalName)
  const role = String(roleName || '').trim()
  if (!role) return ''
  return role.endsWith('工作台') ? role : (role.endsWith('工作门户') ? role.slice(0, -4) + '工作台' : role + '工作台')
}

function buildPortalSavePayload(portalObj, categoryId, knownModelIds, portalName) {
  const mainModelId = idKey(portalObj?.mainModelId ?? portalObj?.main_model_id)
  if (!mainModelId || !knownModelIds.has(mainModelId)) return null
  return {
    portalName,
    categoryId: idKey(categoryId) || categoryId,
    mainModelId,
    remark: portalObj?.remark != null ? String(portalObj.remark) : undefined,
    bizStages: [],
    publishStatus: '0',
    status: '0'
  }
}

function buildWorkbenchSavePayload(workbenchObj, knownModelIds, workbenchName) {
  const mainModelId = idKey(workbenchObj?.mainModelId ?? workbenchObj?.main_model_id)
  if (!mainModelId || !knownModelIds.has(mainModelId)) return null
  return {
    workbenchName,
    mainModelId,
    layoutStyle: 'top_left',
    categoryEnabled: '0',
    leftModelId: null,
    rightModelId: null,
    remark: workbenchObj?.remark != null ? String(workbenchObj.remark) : undefined,
    categories: [],
    publishStatus: '0',
    status: '0'
  }
}

/** 解析 AI 结果并写入通用工作门户 / 工作台基本信息 */
async function commitRolePortalWorkbenchRecommend(resultText, row) {
  const items = extractJsonItems(resultText)
  if (!items.length) {
    showToast('未能解析 AI 返回的推荐结果，请重试')
    return
  }

  let portalAdded = 0
  let portalSkipped = 0
  let workbenchAdded = 0
  let workbenchSkipped = 0
  let invalid = 0

  try {
    const modelsRes = await listPortalModels(row.id)
    const allModels = modelsRes.data || []
    const knownModelIds = new Set(allModels.map(m => idKey(m.id)).filter(Boolean))
    if (!knownModelIds.size) {
      showToast(`子系统「${row.name}」下暂无业务模块，无法写入配置`)
      return
    }

    const portalRes = await listWorkPortal({ categoryId: row.id, pageNum: 1, pageSize: 500 })
    const portalNameSet = new Set((portalRes.rows || []).map(p => String(p.portalName || '').trim()).filter(Boolean))
    const workbenchRes = await listWorkbench({ pageNum: 1, pageSize: 1000 })
    const workbenchNameSet = new Set((workbenchRes.rows || []).map(r => String(r.workbenchName || '').trim()).filter(Boolean))

    for (const item of items) {
      if (!item) continue
      const roleName = item.roleName || item.role_name || ''
      let portalObj = item.portal || item.workPortal || null
      let workbenchObj = item.workbench || item.workBench || null

      if (!portalObj && (item.portalName || item.portal_name)) {
        portalObj = {
          portalName: item.portalName || item.portal_name,
          remark: item.portalRemark || item.portal_remark || item.remark,
          mainModelId: item.portalMainModelId || item.portal_main_model_id || item.mainModelId || item.main_model_id
        }
      }
      if (!workbenchObj && (item.workbenchName || item.workbench_name)) {
        workbenchObj = {
          workbenchName: item.workbenchName || item.workbench_name,
          remark: item.workbenchRemark || item.workbench_remark || item.remark,
          mainModelId: item.workbenchMainModelId || item.workbench_main_model_id || item.mainModelId || item.main_model_id
        }
      }
      if (!workbenchObj && portalObj) {
        const portalNameHint = normalizePortalName(roleName, portalObj)
        workbenchObj = {
          workbenchName: pairedWorkbenchName(portalNameHint) || normalizeWorkbenchName(roleName, portalNameHint, null),
          remark: portalObj.remark,
          mainModelId: portalObj.mainModelId ?? portalObj.main_model_id
        }
      }
      if (workbenchObj && portalObj) {
        const wbMid = idKey(workbenchObj.mainModelId ?? workbenchObj.main_model_id)
        if (!wbMid) {
          workbenchObj.mainModelId = portalObj.mainModelId ?? portalObj.main_model_id
        }
      }

      if (portalObj) {
        const portalName = normalizePortalName(roleName, portalObj)
        if (!portalName) {
          invalid++
        } else if (portalNameSet.has(portalName)) {
          portalSkipped++
        } else {
          const payload = buildPortalSavePayload(portalObj, row.id, knownModelIds, portalName)
          if (!payload) {
            invalid++
          } else {
            await addWorkPortal(payload, { headers: { repeatSubmit: false } })
            portalNameSet.add(portalName)
            portalAdded++
          }
        }
      }

      if (workbenchObj) {
        const portalNameHint = normalizePortalName(roleName, portalObj)
          || String(item.portalName || item.portal_name || '').trim()
        const workbenchName = normalizeWorkbenchName(roleName, portalNameHint, workbenchObj)
        if (!workbenchName) {
          invalid++
        } else if (workbenchNameSet.has(workbenchName)) {
          workbenchSkipped++
        } else {
          const payload = buildWorkbenchSavePayload(workbenchObj, knownModelIds, workbenchName)
          if (!payload) {
            invalid++
          } else {
            await addWorkbench(payload, { headers: { repeatSubmit: false } })
            workbenchNameSet.add(workbenchName)
            workbenchAdded++
          }
        }
      }
    }

    const parts = [
      `门户新增 ${portalAdded}、跳过 ${portalSkipped}`,
      `工作台新增 ${workbenchAdded}、跳过 ${workbenchSkipped}`
    ]
    if (invalid) parts.push(`无效 ${invalid}`)

    if (portalAdded + workbenchAdded === 0 && invalid === 0) {
      showSuccessToast(`全部已存在，已按名称跳过（${parts.join('；')}）`)
    } else if (portalAdded + workbenchAdded === 0) {
      showToast(`未写入有效配置（${parts.join('；')}）`)
    } else {
      showSuccessToast(`写入完成：${parts.join('；')}`)
      refreshPageNode(row)
    }
  } catch (e) {
    showToast(e?.message || '写入配置失败')
  }
}

/** 模块：跳转自带基础页面 */
function toDynamicPage(row) {
  router.push(getAppPath(`/lowcode/dynamicPage?modelId=${row.id}`))
}

/** 页面：编写代码 */
function handleGoWrite(row) {
  if (!row.id) {
    showToast('无效的页面 ID')
    return
  }
  if (isConfigOnlyNode(row)) {
    showToast('请先在配置页生成页面后再编写代码')
    return
  }
  router.push(getAppPath(`/ai/write/${row.id}`))
}

/** 仅配置、尚未生成页面的树节点 */
function isConfigOnlyNode(row) {
  const code = String(row.tableName || '')
  return code.startsWith('wp_cfg_') || code.startsWith('wb_cfg_')
}

/** 解析菜单中通用工作门户/工作台配置页 path */
function resolveConfigMenuPath(preferredFragments) {
  const routes = router.getRoutes() || []
  for (const frag of preferredFragments) {
    const needle = String(frag).toLowerCase()
    const hit = routes.find(r => {
      const p = String(r.path || '').toLowerCase()
      if (p.includes('/role')) return false
      return p.includes(needle)
    })
    if (hit?.path) return hit.path
  }
  return ''
}

function goWorkPortalConfig(row) {
  const configId = row.workPortalConfigId
  if (!configId) {
    showToast('未找到关联的工作门户配置')
    return
  }
  const menuPath = resolveConfigMenuPath(['/lowcode/workportal', '/lowCode/workPortal', 'workportal'])
    || '/lowCode/workPortal'
  router.push({ path: getAppPath(menuPath), query: { configId: String(configId) } })
}

function goWorkbenchConfig(row) {
  const configId = row.workbenchConfigId
  if (!configId) {
    showToast('未找到关联的工作台配置')
    return
  }
  const menuPath = resolveConfigMenuPath(['/lowcode/workbench', '/lowCode/workbench', 'workbench'])
    || '/lowCode/workbench'
  router.push({ path: getAppPath(menuPath), query: { configId: String(configId) } })
}

/** 批量导出页面源码 */
function handleBatchExportVue() {
  showConfirmDialog({
    title: '请在电脑端执行',
    message: '“批量导出页面”会打包全部页面源码为压缩包，需解压后放入前端工程，请在电脑端执行。',
    showCancelButton: false,
    confirmButtonText: '知道了'
  }).then(() => {}).catch(() => {})
}

/** 导出页面清单为 Markdown */
async function exportPageListMarkdown() {
  let mdContent = '| 文件中文名 | 文件物理名 | 页面层级 | 所属模块 | 功能需求说明 | 文件路径地址 | 文件访问网址 |\n'
  mdContent += '| --- | --- | --- | --- | --- | --- | --- |\n'

  const pagesData = []

  async function collect(nodes, currentSubsystem, currentModule) {
    for (const node of nodes) {
      if (node.category === '1') {
        const newSubsystem = node.name
        if (node.children && node.children.length > 0) {
          await collect(node.children, newSubsystem, currentModule)
        } else if (node.hasChildren) {
          try {
            const children = await fetchPageChildren(node)
            await collect(children, newSubsystem, currentModule)
          } catch (e) {}
        }
      } else if (node.category === '2') {
        const newModule = node.name
        if (node.children && node.children.length > 0) {
          await collect(node.children, currentSubsystem, newModule)
        } else if (node.hasChildren) {
          try {
            const children = await fetchPageChildren(node)
            await collect(children, currentSubsystem, newModule)
          } catch (e) {}
        }
      } else if (node.category === '3') {
        let belongModule = currentModule || currentSubsystem || '系统'
        if (currentSubsystem === '工作门户') {
          belongModule = '系统'
        }
        try {
          const pageRes = await getPageSource(node.id)
          const pageData = pageRes.data
          if (pageData) {
            const fileChineseName = (pageData.pageName || node.name || '').trim()
            if (pageData.status !== '0') continue
            if (fileChineseName.endsWith('（删除）') || fileChineseName.endsWith('（作废）')) continue

            const filePhysicalName = pageData.pageCode + '.vue'
            let pageLevel = '系统'
            if (currentModule) {
              pageLevel = '模块'
            } else if (currentSubsystem) {
              pageLevel = '子系统'
            }

            const reqDesc = (pageData.requirementAnalysis || pageData.remark || '').replace(/\r?\n/g, '<br/>')
            const moduleNameEng = pageData.modelTableName || pageData.pageCategory || 'default'
            const filePath = `\\huidiandian-ui\\src\\views\\pc\\dynamic\\${moduleNameEng}\\${filePhysicalName}`
            const accessUrl = `http://localhost/dynamic/${moduleNameEng}/${pageData.pageCode}`

            pagesData.push(`| ${fileChineseName} | ${filePhysicalName} | ${pageLevel} | ${belongModule} | ${reqDesc} | ${filePath} | ${accessUrl} |`)
          }
        } catch (e) {}
      }
    }
  }

  try {
    await collect(pageRecommendList.value, null, null)
    if (pagesData.length === 0) {
      showToast('暂无可用页面数据')
      return
    }
    mdContent += pagesData.join('\n')
    const blob = new Blob([mdContent], { type: 'text/markdown;charset=utf-8' })
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = 'pageList.md'
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    URL.revokeObjectURL(url)
    showSuccessToast('导出页面清单成功')
  } catch (error) {
    showToast('导出页面清单失败，请重试')
  }
}

onMounted(() => {
  getSystemName()
  getSubsystemTree()
})
</script>

<style lang="scss" scoped>
.assist-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: calc(90px + env(safe-area-inset-bottom));
  box-sizing: border-box;
}

.assist-tabs {
  background: #fff;

  :deep(.van-tabs__nav) {
    padding-bottom: 4px;
  }
}

.page-body {
  padding: 12px;
}

.info-card {
  display: flex;
  align-items: center;
  gap: 8px;
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;
  margin-bottom: 12px;

  .info-label {
    flex-shrink: 0;
    font-size: 12px;
    color: #94A3B8;
  }

  .info-value {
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

.top-actions,
.panel-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}

.panel-actions {
  padding: 10px 16px 0;
  margin-bottom: 0;
  flex-shrink: 0;
}

.action-chip {
  display: inline-flex;
  align-items: center;
  min-height: 44px;
  padding: 0 14px;
  border-radius: 22px;
  background: #fff;
  border: 1px solid #E2E8F0;
  color: #475569;
  font-size: 13px;

  &.primary {
    background: #EFF6FF;
    border-color: #BFDBFE;
    color: #3B82F6;
    font-weight: 600;
  }

  &.success {
    background: #ECFDF5;
    border-color: #A7F3D0;
    color: #059669;
    font-weight: 600;
  }
}

.card-list {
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

.list-end {
  text-align: center;
  padding: 12px 0;
  color: #94A3B8;
  font-size: 12px;
}

/* 子系统卡片（推荐子系统 / 推荐模块 / 推荐字段 共用） */
.sub-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;
  min-width: 0;

  .sub-head {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px;

    .sub-name {
      flex: 1;
      min-width: 0;
      font-size: 15px;
      font-weight: 700;
      color: #0F172A;
      word-break: break-all;
    }
  }

  .module-list {
    margin-top: 10px;
    border-top: 1px solid #F1F5F9;
    padding-top: 6px;

    .module-row {
      display: flex;
      align-items: center;
      gap: 8px;
      padding: 8px 0;
      min-width: 0;

      .module-name {
        flex: 1;
        min-width: 0;
        font-size: 13px;
        color: #475569;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
    }
  }

  .module-ops,
  .sub-actions {
    display: flex;
    align-items: center;
    gap: 4px;
    flex-shrink: 0;
  }

  .sub-actions {
    margin-top: 10px;
    padding-top: 8px;
    border-top: 1px solid #F1F5F9;
    flex-wrap: wrap;
    gap: 12px;
  }
}

.op-link {
  display: inline-flex;
  align-items: center;
  min-height: 44px;
  font-size: 13px;
  color: #64748B;

  &.primary {
    color: #3B82F6;
    font-weight: 600;
  }

  &.warning {
    color: #D97706;
    font-weight: 600;
  }

  &.danger {
    color: #EF4444;
  }
}

/* 页面卡片 */
.page-card {
  background: #fff;
  border-radius: 16px;
  padding: 14px 16px;
  min-width: 0;

  .page-head {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px;

    .page-name {
      flex: 1;
      min-width: 0;
      font-size: 14px;
      font-weight: 700;
      color: #0F172A;
      word-break: break-all;
    }
  }

  .page-status {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    margin-top: 8px;

    .status-item {
      font-size: 12px;
      padding: 2px 8px;
      border-radius: 8px;

      &.ok {
        background: #ECFDF5;
        color: #059669;
      }

      &.pending {
        background: #F1F5F9;
        color: #94A3B8;
      }
    }
  }

  .expand-row {
    display: flex;
    align-items: center;
    gap: 4px;
    min-height: 44px;
    font-size: 13px;
    color: #3B82F6;
  }

  .page-actions {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 12px;
    margin-top: 6px;
    padding-top: 8px;
    border-top: 1px solid #F1F5F9;
  }
}

/* 弹层通用骨架 */
.panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background-color: #F8FAFC;
  box-sizing: border-box;
}

.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  height: 52px;
  padding: 0 16px;
  background: #fff;
  flex-shrink: 0;

  h3 {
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

.close-btn {
  flex-shrink: 0;
  min-width: 44px;
  min-height: 44px;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  color: #64748B;
}

.panel-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 12px;
  min-height: 0;

  :deep(.van-field__control) {
    font-size: 14px;
  }
}

.panel-footer {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 16px calc(10px + env(safe-area-inset-bottom));
  background: #fff;
  border-top: 1px solid #F1F5F9;
  flex-shrink: 0;

  .footer-btn {
    flex: 1;
    min-width: 0;
    min-height: 44px;
    font-size: 14px;
  }
}

/* AI 对话气泡 */
.chat-body {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding: 12px 16px;
  min-height: 0;
}

.bubble-row {
  display: flex;
  margin-bottom: 12px;

  /* 通栏：提问与返回结果都占满整行宽度，不再左右错开 */
  &.right,
  &.left {
    justify-content: stretch;
  }
}

.bubble {
  width: 100%;
  max-width: 100%;
  min-width: 0;
  border-radius: 14px;
  padding: 10px 12px;
  box-sizing: border-box;

  &.user {
    background: #EFF6FF;
    border: 1px solid #BFDBFE;
  }

  &.assistant {
    background: #fff;
    border: 1px solid #E2E8F0;
  }

  .bubble-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    margin-bottom: 4px;

    .bubble-title {
      font-size: 12px;
      font-weight: 600;
      color: #64748B;
    }

    .bubble-link {
      display: inline-flex;
      align-items: center;
      min-height: 44px;
      padding: 0 4px;
      font-size: 13px;
      color: #3B82F6;
    }
  }

  .bubble-field {
    padding: 0;
    background: transparent;

    :deep(.van-field__control) {
      font-size: 13px;
      line-height: 20px;
      color: #334155;
    }
  }
}

/* 模块 / 字典 编辑行 */
.edit-row {
  display: flex;
  align-items: center;
  gap: 8px;
  background: #fff;
  border-radius: 12px;
  padding: 6px 10px;
  margin-bottom: 8px;
  min-width: 0;

  .edit-field {
    flex: 1;
    min-width: 0;
    padding: 8px 0;

    :deep(.van-field__control) {
      font-size: 14px;
    }
  }

  .edit-row-ops {
    display: flex;
    align-items: center;
    gap: 8px;
    flex-shrink: 0;

    .badge {
      font-size: 11px;
      padding: 2px 8px;
      border-radius: 8px;
      background: #EFF6FF;
      color: #3B82F6;
    }
  }
}

/* 字段卡片 */
.module-tabs {
  background: #fff;
  flex-shrink: 0;
}

.field-card {
  background: #fff;
  border-radius: 12px;
  padding: 12px;
  margin-bottom: 8px;
  min-width: 0;

  .field-head {
    display: flex;
    align-items: center;
    gap: 8px;

    .field-name {
      flex: 1;
      min-width: 0;
      font-size: 14px;
      font-weight: 700;
      color: #0F172A;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .field-meta {
    display: flex;
    flex-wrap: wrap;
    gap: 12px;
    margin-top: 4px;
    font-size: 12px;
    color: #94A3B8;
  }

  .field-ops {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 12px;
    margin-top: 6px;
    padding-top: 6px;
    border-top: 1px solid #F1F5F9;
  }
}
</style>
