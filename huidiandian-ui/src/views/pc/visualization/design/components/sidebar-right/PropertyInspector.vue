<template>
  <div class="property-inspector-panel">
    <!-- 顶部药丸切换 Tab：组件属性、专有配置、页面配置 同级并列 -->
    <div class="inspector-tab-header">
      <div
        class="tab-pill"
        :class="{ active: activeTab === 'component' }"
        @click="activeTab = 'component'"
      >
        <el-icon><Operation /></el-icon>
        <span>组件属性</span>
      </div>
      <div
        class="tab-pill"
        :class="{ active: activeTab === 'specific' }"
        @click="activeTab = 'specific'"
      >
        <el-icon><SetUp /></el-icon>
        <span>专有配置</span>
      </div>
      <div
        class="tab-pill"
        :class="{ active: activeTab === 'page' }"
        @click="activeTab = 'page'"
      >
        <el-icon><Setting /></el-icon>
        <span>页面配置</span>
      </div>
    </div>

    <!-- 面板内容滚动区 -->
    <div class="inspector-body">
      <!-- 1. 组件通用属性面板 -->
      <template v-if="activeTab === 'component'">
        <div v-if="!store.selectedComponent" class="no-selection-tip">
          <div class="empty-icon-wrap">
            <el-icon :size="48"><Pointer /></el-icon>
          </div>
          <p class="empty-title">未选中任何组件</p>
          <p class="empty-desc">请在中间画布中点击或拖入组件，在此配置详细属性</p>
        </div>

        <div v-else class="props-scroll-body">
          <!-- 选中组件的精致头部摘要卡片 -->
          <div class="selected-header-card">
            <div class="comp-badge">
              <span class="type-name">{{ getComponentLabel(store.selectedComponent.displayType) }}</span>
              <span class="type-code">{{ store.selectedComponent.displayType }}</span>
            </div>
            <div class="comp-actions">
              <el-tooltip content="复制组件ID" placement="top">
                <el-button link size="small" class="copy-id-btn" @click="copyComponentId">
                  <span class="comp-id-label">#{{ store.selectedComponent.i }}</span>
                  <el-icon><CopyDocument /></el-icon>
                </el-button>
              </el-tooltip>
              <el-tooltip content="删除当前组件" placement="top">
                <el-button link type="danger" size="small" @click="handleDeleteComponent">
                  <el-icon><Delete /></el-icon>
                </el-button>
              </el-tooltip>
            </div>
          </div>

          <!-- 前往同级专有配置快捷横幅 -->
          <div class="specific-shortcut-banner" @click="activeTab = 'specific'">
            <div class="banner-left">
              <el-icon class="banner-icon"><SetUp /></el-icon>
              <span class="banner-text">{{ store.selectedComponent.displayType === 'datalist' ? '数据列表专有配置 (表格操作列/数据接口)' : '组件自身专有配置' }}</span>
              <el-tag size="small" type="primary" effect="plain" class="banner-tag">
                {{ getComponentLabel(store.selectedComponent.displayType) }}
              </el-tag>
            </div>
            <div class="banner-right">
              <span>去专有配置</span>
              <el-icon><ArrowRight /></el-icon>
            </div>
          </div>

          <!-- 折叠面板分组 -->
          <el-collapse v-model="activeCollapse" class="custom-collapse">
            <!-- 专有业务属性（含数据服务、列字段、表格操作列等），使用户在“组件属性”中也能直接展开配置 -->
            <el-collapse-item name="specific">
              <template #title>
                <div class="collapse-title">
                  <el-icon class="title-icon icon-specific"><SetUp /></el-icon>
                  <span>专有业务配置 {{ store.selectedComponent.displayType === 'datalist' ? '(含表格操作列/CRUD)' : '' }}</span>
                </div>
              </template>
              <SpecificPropEditor :item="store.selectedComponent" />
            </el-collapse-item>

            <el-collapse-item name="basic">
              <template #title>
                <div class="collapse-title">
                  <el-icon class="title-icon icon-basic"><EditPen /></el-icon>
                  <span>基础属性</span>
                </div>
              </template>
              <BasicPropEditor :item="store.selectedComponent" />
            </el-collapse-item>

            <el-collapse-item name="validation">
              <template #title>
                <div class="collapse-title">
                  <el-icon class="title-icon icon-valid"><Lock /></el-icon>
                  <span>校验与控制</span>
                </div>
              </template>
              <ValidationPropEditor :item="store.selectedComponent" />
            </el-collapse-item>

            <el-collapse-item name="style">
              <template #title>
                <div class="collapse-title">
                  <el-icon class="title-icon icon-style"><Brush /></el-icon>
                  <span>外观样式</span>
                </div>
              </template>
              <StylePropEditor :item="store.selectedComponent" />
            </el-collapse-item>

            <el-collapse-item name="condition">
              <template #title>
                <div class="collapse-title">
                  <el-icon class="title-icon icon-cond"><Lightning /></el-icon>
                  <span>联动显隐 (ShowConfig)</span>
                </div>
              </template>
              <ShowConditionEditor :item="store.selectedComponent" />
            </el-collapse-item>
          </el-collapse>
        </div>
      </template>

      <!-- 2. 组件自身专有配置面板 (与组件属性、页面配置同级) -->
      <template v-else-if="activeTab === 'specific'">
        <div v-if="!store.selectedComponent" class="no-selection-tip">
          <div class="empty-icon-wrap icon-wrap-specific">
            <el-icon :size="48"><SetUp /></el-icon>
          </div>
          <p class="empty-title">未选中任何组件</p>
          <p class="empty-desc">请在中间画布中选择一个组件以配置其特有的专有属性</p>
        </div>

        <div v-else class="props-scroll-body">
          <!-- 选中组件的精致头部摘要卡片 -->
          <div class="selected-header-card">
            <div class="comp-badge">
              <span class="type-name">{{ getComponentLabel(store.selectedComponent.displayType) }}</span>
              <span class="type-code">{{ store.selectedComponent.displayType }}</span>
            </div>
            <div class="comp-actions">
              <el-tooltip content="复制组件ID" placement="top">
                <el-button link size="small" class="copy-id-btn" @click="copyComponentId">
                  <span class="comp-id-label">#{{ store.selectedComponent.i }}</span>
                  <el-icon><CopyDocument /></el-icon>
                </el-button>
              </el-tooltip>
              <el-tooltip content="删除当前组件" placement="top">
                <el-button link type="danger" size="small" @click="handleDeleteComponent">
                  <el-icon><Delete /></el-icon>
                </el-button>
              </el-tooltip>
            </div>
          </div>

          <!-- 专有配置主容器 -->
          <div class="specific-editor-wrapper">
            <div class="specific-section-title">
              <div class="title-left">
                <el-icon class="section-icon"><SetUp /></el-icon>
                <span>【{{ getComponentLabel(store.selectedComponent.displayType) }}】专有属性</span>
              </div>
              <span class="field-binding-hint">绑定: {{ store.selectedComponent.vModel || '未绑定物理字段' }}</span>
            </div>

            <!-- 渲染专有属性表单 -->
            <SpecificPropEditor :item="store.selectedComponent" />
          </div>
        </div>
      </template>

      <!-- 3. 页面全局配置面板 -->
      <template v-else-if="activeTab === 'page'">
        <div class="props-scroll-body">
          <PageGlobalConfigEditor />
        </div>
      </template>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useVisualizationDesignerStore } from '../../stores/visualizationDesignerStore'
import BasicPropEditor from './props/BasicPropEditor.vue'
import SpecificPropEditor from './props/SpecificPropEditor.vue'
import ValidationPropEditor from './props/ValidationPropEditor.vue'
import StylePropEditor from './props/StylePropEditor.vue'
import ShowConditionEditor from './props/ShowConditionEditor.vue'
import PageGlobalConfigEditor from './PageGlobalConfigEditor.vue'
import {
  Operation,
  Setting,
  Pointer,
  CopyDocument,
  Delete,
  EditPen,
  SetUp,
  Lock,
  Brush,
  Lightning,
  ArrowRight
} from '@element-plus/icons-vue'

const store = useVisualizationDesignerStore()
const activeTab = ref<'component' | 'specific' | 'page'>('component')
const activeCollapse = ref(['specific', 'basic', 'validation', 'style', 'condition'])

// 当在画布中切换选中组件时，如果在“页面配置”则顺滑切回“组件属性”；若在“专有配置”则保持在专有配置
watch(() => store.selectedId, (newId) => {
  if (newId && activeTab.value === 'page') {
    activeTab.value = 'component'
  }
})

const COMP_LABEL_MAP: Record<string, string> = {
  input: '文本输入',
  string: '单行文本',
  textarea: '多行文本',
  text: '多行文本',
  'input-number': '数字计数',
  number: '数值输入',
  editor: '富文本',
  remark: '说明字段',
  select: '下拉选择',
  radio: '单选框',
  checkbox: '复选框',
  'checkbox-group': '多选框组',
  cascader: '级联选择器',
  switch: '状态开关',
  rate: '评分组件',
  slider: '数值滑块',
  'color-picker': '颜色选择器',
  transfer: '穿梭框',
  'date-picker': '日期选择',
  date: '日期',
  datetime: '日期时间',
  'time-picker': '时间选择',
  'time-select': '时间点',
  upload: '文件上传',
  'image-upload': '图片上传',
  audio: '音频上传',
  video: '视频播放',
  'input-relate': '相关字段',
  'relate-user': '相关用户',
  'relate-dept': '所属部门',
  'city-select': '城市选择',
  map: '地图选点',
  canvas: '画布容器',
  tabs: '标签页容器',
  cards: '卡片容器',
  collapse: '折叠面板',
  buttons: '操作按钮组',
  barchart: '柱状图',
  linechart: '折线图',
  piechart: '饼图',
  orgtree: '组织架构树',
  datalineage: '数据血缘图',
  relationgraph: '关联网络图',
  sankey: '桑基流向图',
  fishbone: '因果鱼骨图',
  radialtree: '实体径向图',
  clustergraph: '股权聚类图',
  pipeline: '推进流水线',
  flylinemap: '干线飞线图',
  heatmap: '空间热力图',
  pivotsheet: '多维透视表',
  link: '文本链接',
  keywords: '关键词标签',
  captcha: '图形验证码',
  autonumber: '自动编号',
  progress: '进度条',
  files: '多附件上传',
  imgs: '多图片上传',
  sign: '电子签名',
  formula: '公式计算',
  qrcode: '二维码/条码',
  tree: '树形控件',
  menu: '导航菜单',
  carousel: '走马灯轮播',
  img2: '图片展板',
  steps: '步骤条',
  timeline: '时间线',
  breadcrumb: '面包屑导航',
  badge: '徽标标记',
  searchinput: '搜索框',
  iframe: 'Iframe网页',
  dialog: '模态弹窗',
  phone: '电话呼叫',
  sms: '快捷短信',
  theader: '门户顶部导航',
  tfooter: '门户页脚',
  loginandregister: '内嵌登录框',
  radarchart: '雷达评估图',
  scatterchart: '分布散点图',
  audit: '工作流进度',
  task: '审核待办列表',
  rule: '业务规则',
  spaceresource: '空间资源网格',
  timeresource: '时间资源排程',
    custom: '自定义循环体',
  datalist: '数据列表'
}

function getComponentLabel(type?: string): string {
  if (!type) return '自定义组件'
  return COMP_LABEL_MAP[type.toLowerCase()] || type
}

function copyComponentId() {
  if (!store.selectedComponent?.i) return
  const id = String(store.selectedComponent.i)
  if (navigator.clipboard) {
    navigator.clipboard.writeText(id)
    ElMessage.success('组件ID已复制到剪贴板')
  }
}

function handleDeleteComponent() {
  if (store.selectedComponent?.i) {
    ElMessageBox.confirm('确定要删除该组件吗？删除后不可恢复。', '删除确认', {
      confirmButtonText: '确定删除',
      cancelButtonText: '取消',
      type: 'warning'
    }).then(() => {
      store.removeComponent(store.selectedComponent.i)
      ElMessage.success('组件已成功删除')
    }).catch(() => {})
  }
}
</script>

<style scoped>
.property-inspector-panel {
  height: 100%;
  display: flex;
  flex-direction: column;
  background-color: #ffffff;
}

/* 顶部胶囊 Tab */
.inspector-tab-header {
  display: flex;
  background-color: #f1f5f9;
  border-radius: 8px;
  padding: 4px;
  margin: 12px 12px 8px 12px;
  gap: 4px;
}
.tab-pill {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  padding: 7px 0;
  font-size: 13px;
  font-weight: 500;
  color: #64748b;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1);
}
.tab-pill:hover {
  color: #1e293b;
}
.tab-pill.active {
  background-color: #ffffff;
  color: #2563eb;
  font-weight: 600;
  box-shadow: 0 1px 3px 0 rgba(0, 0, 0, 0.1), 0 1px 2px -1px rgba(0, 0, 0, 0.1);
}

/* 内容滚动区 */
.inspector-body {
  flex: 1;
  overflow-y: auto;
  padding: 0 12px 24px 12px;
}
.props-scroll-body {
  padding-top: 4px;
}

/* 空状态 */
.no-selection-tip {
  padding: 60px 16px;
  text-align: center;
  display: flex;
  flex-direction: column;
  align-items: center;
}
.empty-icon-wrap {
  width: 72px;
  height: 72px;
  border-radius: 50%;
  background-color: #f1f5f9;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #94a3b8;
  margin-bottom: 16px;
}
.empty-title {
  font-size: 14px;
  font-weight: 600;
  color: #334155;
  margin: 0 0 6px 0;
}
.empty-desc {
  font-size: 12px;
  color: #94a3b8;
  line-height: 1.5;
  margin: 0;
  max-width: 220px;
}

/* 选中组件摘要卡片 */
.selected-header-card {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 12px;
  background: linear-gradient(135deg, #eff6ff 0%, #f8fafc 100%);
  border: 1px solid #dbeafe;
  border-radius: 8px;
  margin-bottom: 12px;
}
.comp-badge {
  display: flex;
  align-items: center;
  gap: 8px;
}
.type-name {
  font-size: 13px;
  font-weight: 600;
  color: #1e3a8a;
}
.type-code {
  font-size: 11px;
  font-family: monospace;
  background-color: #dbeafe;
  color: #1d4ed8;
  padding: 1px 6px;
  border-radius: 4px;
}
.comp-actions {
  display: flex;
  align-items: center;
  gap: 4px;
}
.copy-id-btn {
  font-size: 11px;
  color: #64748b;
  display: flex;
  align-items: center;
  gap: 2px;
}
.copy-id-btn:hover {
  color: #2563eb;
}
.comp-id-label {
  font-family: monospace;
}

/* 快捷专有配置横幅 */
.specific-shortcut-banner {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 9px 12px;
  background: linear-gradient(135deg, #f5f3ff 0%, #ede9fe 100%);
  border: 1px solid #ddd6fe;
  border-radius: 8px;
  margin-bottom: 12px;
  cursor: pointer;
  transition: all 0.2s ease;
}
.specific-shortcut-banner:hover {
  transform: translateY(-1px);
  box-shadow: 0 3px 8px rgba(124, 58, 237, 0.12);
  border-color: #c4b5fd;
}
.banner-left {
  display: flex;
  align-items: center;
  gap: 6px;
}
.banner-icon {
  font-size: 15px;
  color: #7c3aed;
}
.banner-text {
  font-size: 12px;
  font-weight: 600;
  color: #5b21b6;
}
.banner-tag {
  font-size: 10px;
  height: 18px;
  line-height: 16px;
  padding: 0 4px;
}
.banner-right {
  display: flex;
  align-items: center;
  gap: 2px;
  font-size: 11px;
  color: #7c3aed;
  font-weight: 500;
}

/* 专有配置主容器 */
.specific-editor-wrapper {
  background: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  padding: 12px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.04);
}
.specific-section-title {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-bottom: 10px;
  margin-bottom: 12px;
  border-bottom: 1px solid #f1f5f9;
}
.title-left {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  font-weight: 600;
  color: #1e293b;
}
.section-icon {
  color: #7c3aed;
  font-size: 15px;
}
.field-binding-hint {
  font-size: 11px;
  color: #64748b;
  font-family: monospace;
  background-color: #f8fafc;
  padding: 1px 6px;
  border-radius: 4px;
  border: 1px solid #e2e8f0;
}
.icon-wrap-specific {
  background-color: #f5f3ff;
  color: #8b5cf6;
}

/* 折叠面板定制 */
.custom-collapse {
  border: none;
}
:deep(.el-collapse-item__header) {
  height: 42px;
  font-size: 13px;
  font-weight: 600;
  color: #334155;
  border-bottom: 1px solid #f1f5f9;
}
:deep(.el-collapse-item__wrap) {
  border-bottom: 1px solid #f1f5f9;
}
:deep(.el-collapse-item__content) {
  padding: 12px 2px;
}
.collapse-title {
  display: flex;
  align-items: center;
  gap: 8px;
}
.title-icon {
  font-size: 15px;
}
.icon-basic { color: #3b82f6; }
.icon-specific { color: #6366f1; }
.icon-valid { color: #f59e0b; }
.icon-style { color: #ec4899; }
.icon-cond { color: #8b5cf6; }
.comp-type-chip {
  margin-left: 6px;
  font-size: 10px;
  height: 20px;
  line-height: 18px;
  padding: 0 6px;
}
</style>
