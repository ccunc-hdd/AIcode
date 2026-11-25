import { createApp } from 'vue'
import * as Vue from 'vue'

import Cookies from 'js-cookie'

import ElementPlus from 'element-plus'
import * as ElementPlusAll from 'element-plus'
import 'element-plus/dist/index.css'
import 'element-plus/theme-chalk/dark/css-vars.css'
import locale from 'element-plus/es/locale/lang/zh-cn'
import VueAMap from '@vuemap/vue-amap'
import '@vuemap/vue-amap/dist/style.css'
import FullCalendar from '@fullcalendar/vue3'
import dayGridPlugin from '@fullcalendar/daygrid'
import timeGridPlugin from '@fullcalendar/timegrid'
import interactionPlugin from '@fullcalendar/interaction'
import 'dhtmlx-gantt/codebase/dhtmlxgantt.css'
import { gantt } from 'dhtmlx-gantt'
import '@fortawesome/fontawesome-free/css/all.css'
import '@/assets/styles/index.scss' // global css

// Vant
import Vant from 'vant';
import 'vant/lib/index.css';

import NProgress from 'nprogress'
import 'nprogress/nprogress.css'

// Vue-ECharts
import VChart from 'vue-echarts';
window.__HC_VUE_ECHARTS__ = VChart;

import App from './App'
import store from './store'
import router from './router'
import * as VueRouter from 'vue-router'
import directive from './directive' // directive

// 注册指令
import plugins from './plugins' // plugins
import { download } from '@/utils/request'
import request from '@/utils/request'

// svg图标
import 'virtual:svg-icons-register'
import SvgIcon from '@/components/SvgIcon'
import elementIcons from '@/components/SvgIcon/svgicon'

import './permission' // permission control

import { useDict } from '@/utils/dict'
import useDictStore from '@/store/modules/dict'
import useUserStore from '@/store/modules/user'
import useMetadataStore from '@/store/modules/metadata'
import { getConfigKey } from "@/api/system/config"
import { parseTime, resetForm, addDateRange, handleTree, selectDictLabel, selectDictLabels } from '@/utils/huidiandian'

import * as VueUse from '@vueuse/core'
import IconSelect from '@/components/IconSelect'
import iFrame from '@/components/iFrame'
import { defineAsyncComponent } from 'vue'

const DataServiceDialog = defineAsyncComponent(() => import('@/components/lowCode/DataServiceDialog.vue'))
const ApiTestDialog = defineAsyncComponent(() => import('@/components/lowCode/ApiTestDialog.vue'))
// Monaco 体积大，异步加载避免阻塞首屏 mount（否则会长时间停在「加载资源中...」）
const MonacoEditor = defineAsyncComponent(() => import('@/components/lowCode/MonacoEditor.vue'))

// 分页组件
import Pagination from '@/components/Pagination'
// 自定义表格工具组件
import RightToolbar from '@/components/RightToolbar'
// 富文本组件
import Editor from "@/components/Editor"
// 文件上传组件
import FileUpload from "@/components/FileUpload"
// 图片上传组件
import ImageUpload from "@/components/ImageUpload"
// 音频上传组件
import AudioUpload from "@/components/AudioUpload"
// 视频上传组件
import VideoUpload from "@/components/VideoUpload"
// 图片预览组件
import ImagePreview from "@/components/ImagePreview"
// 字典标签组件
import DictTag from '@/components/DictTag'
// AI 推荐对话框
import AiRecommendDialog from '@/components/AiRecommendDialog'
// 城市选择组件
import CitySelect from '@/components/lowCode/CitySelect'
// 地图选择组件
import MapSelect from '@/components/lowCode/MapSelect'
// 地图单元格/展示解析组件
import LcMapCell from '@/components/lowCode/LcMapCell.vue'
// 关联字段组件
import RelatedField from '@/components/RelatedField/index.vue'
import AutoWrite from '@/components/AutoWrite/index.vue'
// 面包屑组件
import Breadcrumb from '@/components/Breadcrumb'
// 导航折叠
import Hamburger from '@/components/Hamburger'
// 顶部导航
import TopNav from '@/components/TopNav'
// 全屏
import Screenfull from '@/components/Screenfull'
// 大小选择
import SizeSelect from '@/components/SizeSelect'

// 搜索组件
import HeaderSearch from '@/components/HeaderSearch'
// 主题选择
import ThemePicker from '@/components/ThemePicker'
// 字典数据
import DictData from '@/components/DictData'

// AntV 全矩阵可视化组件 (G6 / L7 / S2)
import LcGraph from '@/components/lowCode/LcGraph.vue'
import LcOrgTree from '@/components/lowCode/LcOrgTree.vue'
import LcDataLineage from '@/components/lowCode/LcDataLineage.vue'
import LcRelationGraph from '@/components/lowCode/LcRelationGraph.vue'
import LcSankey from '@/components/lowCode/LcSankey.vue'
import LcFishbone from '@/components/lowCode/LcFishbone.vue'
import LcRadialTree from '@/components/lowCode/LcRadialTree.vue'
import LcClusterGraph from '@/components/lowCode/LcClusterGraph.vue'
import LcPipelineGraph from '@/components/lowCode/LcPipelineGraph.vue'
import LcL7Flyline from '@/components/lowCode/LcL7Flyline.vue'
import LcL7Heatmap from '@/components/lowCode/LcL7Heatmap.vue'
import LcS2PivotSheet from '@/components/lowCode/LcS2PivotSheet.vue'

const app = createApp(App)


// 全局方法挂载
app.config.globalProperties.useDict = useDict
app.config.globalProperties.download = download
app.config.globalProperties.parseTime = parseTime
app.config.globalProperties.resetForm = resetForm
app.config.globalProperties.handleTree = handleTree
app.config.globalProperties.addDateRange = addDateRange
app.config.globalProperties.getConfigKey = getConfigKey
app.config.globalProperties.selectDictLabel = selectDictLabel
app.config.globalProperties.selectDictLabels = selectDictLabels

import DynamicRenderer from '@/components/lowCode/DynamicRenderer'
import LcForm from '@/components/lowCode/LcForm.vue'
import LcList from '@/components/lowCode/LcList.vue'
import LcRelateFormList from '@/components/lowCode/LcRelateFormList.vue'
import LcChart from '@/components/lowCode/LcChart.vue'
import LcDataList from '@/components/lowCode/LcDataList.vue'
import LcStats from '@/components/lowCode/LcStats.vue'
import LcButton from '@/components/lowCode/LcButton.vue'
import LcButtonLink from '@/components/lowCode/LcButtonLink.vue'
import LcAuditRecord from '@/components/lowCode/LcAuditRecord.vue'
import LcFlowChart from '@/components/lowCode/LcFlowChart.vue'
import LcMessageList from '@/components/lowCode/LcMessageList.vue'
import LcTodoList from '@/components/lowCode/LcTodoList.vue'
import LcCalendar from '@/components/lowCode/LcCalendar.vue'
import LcGantt from '@/components/lowCode/LcGantt.vue'
import LcX6Designer from '@/components/lowCode/LcX6Designer.vue'

// 全局组件挂载
app.component('DictTag', DictTag)
app.component('Pagination', Pagination)
app.component('FileUpload', FileUpload)
app.component('ImageUpload', ImageUpload)
app.component('AudioUpload', AudioUpload)
app.component('VideoUpload', VideoUpload)
app.component('ImagePreview', ImagePreview)
app.component('RightToolbar', RightToolbar)
app.component('Editor', Editor)
app.component('AiRecommendDialog', AiRecommendDialog)
app.component('CitySelect', CitySelect)
app.component('MapSelect', MapSelect)
app.component('LcMapCell', LcMapCell)
app.component('FullCalendar', FullCalendar)
app.component('DynamicRenderer', DynamicRenderer)
app.component('LcForm', LcForm)
app.component('LcList', LcList)
app.component('LcRelateFormList', LcRelateFormList)
app.component('LcChart', LcChart)
app.component('LcDataList', LcDataList)
app.component('LcGraph', LcGraph)
app.component('LcOrgTree', LcOrgTree)
app.component('LcDataLineage', LcDataLineage)
app.component('LcRelationGraph', LcRelationGraph)
app.component('LcSankey', LcSankey)
app.component('LcFishbone', LcFishbone)
app.component('LcRadialTree', LcRadialTree)
app.component('LcClusterGraph', LcClusterGraph)
app.component('LcPipelineGraph', LcPipelineGraph)
app.component('LcL7Flyline', LcL7Flyline)
app.component('LcL7Heatmap', LcL7Heatmap)
app.component('LcS2PivotSheet', LcS2PivotSheet)
app.component('LcStats', LcStats)
app.component('LcButton', LcButton)
app.component('LcButtonLink', LcButtonLink)
app.component('LcAuditRecord', LcAuditRecord)
app.component('LcFlowChart', LcFlowChart)
app.component('LcMessageList', LcMessageList)
app.component('LcTodoList', LcTodoList)
app.component('LcCalendar', LcCalendar)
app.component('LcGantt', LcGantt)
app.component('LcX6Designer', LcX6Designer)
app.component('MonacoEditor', MonacoEditor)
app.component('RelatedField', RelatedField)
app.component('AutoWrite', AutoWrite)
app.component('HeaderSearch', HeaderSearch)
app.component('ThemePicker', ThemePicker)
app.component('Breadcrumb', Breadcrumb)
app.component('Hamburger', Hamburger)
app.component('TopNav', TopNav)
app.component('Screenfull', Screenfull)
app.component('SizeSelect', SizeSelect)
app.component('svg-icon', SvgIcon)
app.component('SvgIcon', SvgIcon) // 同时支持大写形式
app.component('IconSelect', IconSelect)
app.component('iFrame', iFrame)
app.component('DataServiceDialog', DataServiceDialog)
app.component('ApiTestDialog', ApiTestDialog)

app.use(DictData) // 字典数据通常是一个插件形式导入

app.use(router)
app.use(store)
app.use(plugins)
app.use(elementIcons)
app.use(VueAMap)

directive(app)
app.use(Vant)
app.component('VChart', VChart)

// 使用element-plus 并且设置全局的大小
app.use(ElementPlus, {
  locale: locale,
  // 支持 large、default、small
  size: Cookies.get('size') || 'default'
})

app.mount('#app')

// 为动态低代码页面提供全局工具（同步可拿到的先挂上，保证路由首屏可用）
window.request = request
window.__HC_REQUEST__ = request
// 解包后远程模块将 import { download } 改写为读此全局；缺失则导出/下载模板变为空操作
window.__HC_DOWNLOAD__ = download
window.__HC_BASE_API__ = import.meta.env.VITE_APP_BASE_API || ''
window.__HC_API_URL__ = (path) => {
  const base = window.__HC_BASE_API__ || ''
  const normalized = path.startsWith('/') ? path : `/${path}`
  return location.origin + base + normalized
}
window.__HC_APP__ = app
window.__HC_VUE__ = Vue
window.__HC_ROUTER__ = router
// 远程 page.js 求值时解构 useRouter/useRoute；必须同步挂载。
// 不可放入 requestIdleCallback：CLI 一键编写后立刻预览会抢跑，出现 TypeError: useRouter is not a function。
window.__HC_VUE_ROUTER__ = VueRouter
// 解包页在模块求值时解构 ElMessage/ElMessageBox；必须同步挂载，不可放到 idle 延迟
window.ElementPlus = ElementPlusAll
window.axios = request
window.Cookies = Cookies
window.NProgress = NProgress
window.VueUse = VueUse
// 高德地图全局配置（运行时从系统参数配置动态拉取并注入）
window.__AMAP_KEY__ = ''
window.__AMAP_SECURITY_JS_CODE__ = ''
window._AMapSecurityConfig = {}
window.__HC_FULLCALENDAR__ = FullCalendar
window.__HC_FULLCALENDAR_PLUGINS__ = {
  dayGridPlugin,
  timeGridPlugin,
  interactionPlugin
}
window.__HC_GANTT__ = gantt

window.useUserStore = useUserStore
window.useDictStore = useDictStore
window.useMetadataStore = useMetadataStore

window.__HC_STORES__ = {
  dict: useDictStore(),
  metadata: useMetadataStore(),
  user: useUserStore()
}

window.Pagination = Pagination
window.DictTag = DictTag
window.FileUpload = FileUpload
window.ImageUpload = ImageUpload
window.AudioUpload = AudioUpload
window.VideoUpload = VideoUpload
window.ImagePreview = ImagePreview
window.RightToolbar = RightToolbar
window.Editor = Editor
window.AiRecommendDialog = AiRecommendDialog
window.CitySelect = CitySelect
window.MapSelect = MapSelect
window.LcMapCell = LcMapCell
window.FullCalendar = FullCalendar
window.FullCalendarPlugins = window.__HC_FULLCALENDAR_PLUGINS__
window.gantt = gantt
window.MonacoEditor = MonacoEditor
window.RelatedField = RelatedField
window.AutoWrite = AutoWrite
window.HeaderSearch = HeaderSearch
window.ThemePicker = ThemePicker
window.DictData = DictData
window.Breadcrumb = Breadcrumb
window.Hamburger = Hamburger
window.TopNav = TopNav
window.Screenfull = Screenfull
window.SizeSelect = SizeSelect
window.SvgIcon = SvgIcon
window.IconSelect = IconSelect
window.iFrame = iFrame
window.LcForm = LcForm
window.LcList = LcList
window.LcRelateFormList = LcRelateFormList
window.LcChart = LcChart
window.LcDataList = LcDataList
window.LcGraph = LcGraph
window.LcOrgTree = LcOrgTree
window.LcDataLineage = LcDataLineage
window.LcRelationGraph = LcRelationGraph
window.LcSankey = LcSankey
window.LcFishbone = LcFishbone
window.LcRadialTree = LcRadialTree
window.LcClusterGraph = LcClusterGraph
window.LcPipelineGraph = LcPipelineGraph
window.LcL7Flyline = LcL7Flyline
window.LcL7Heatmap = LcL7Heatmap
window.LcS2PivotSheet = LcS2PivotSheet
window.LcStats = LcStats
window.LcButton = LcButton
window.LcButtonLink = LcButtonLink
window.LcAuditRecord = LcAuditRecord
window.LcFlowChart = LcFlowChart
window.LcMessageList = LcMessageList
window.LcTodoList = LcTodoList
window.LcCalendar = LcCalendar
window.LcGantt = LcGantt
window.LcX6Designer = LcX6Designer
window.DataServiceDialog = DataServiceDialog
window.ApiTestDialog = ApiTestDialog
window.vant = Vant
window.VChart = VChart

// 注意：静态 import 会被提升到模块执行前，写在 mount 后也会阻塞首屏。
// 仅低代码运行时需要的重依赖改为空闲时动态 import，避免登录进首页时主线程被大包解析打满。
const loadDeferredGlobals = async () => {
  try {
    // vue-router 已在上方同步挂到 window.__HC_VUE_ROUTER__，勿再延迟
    const echartsMod = await import('echarts')
    window.__HC_ECHART__ = echartsMod
    window.echarts = echartsMod

    const { getLcData } = await import('@/api/lc/dataService')
    window.getLcData = getLcData

    const chartMod = await import('chart.js/auto')
    window.Chart = chartMod.default || chartMod

    const draggableMod = await import('vuedraggable')
    window.vuedraggable = draggableMod.default || draggableMod

    const ElementPlusIconsVue = await import('@element-plus/icons-vue')
    window.ElementPlusIconsVue = ElementPlusIconsVue

    // AntV X6 图编辑引擎：低代码可视化操作页面使用（与 echarts 同款宿主全局挂载）
    const x6Mod = await import('@antv/x6')
    window.__HC_X6__ = x6Mod
    window.X6 = x6Mod

    // 异步同步系统多地图平台配置
    const { fetchMapConfig } = await import('@/utils/mapConfig')
    fetchMapConfig().catch(() => {})
  } catch (e) {
    console.warn('[main] deferred globals load failed:', e)
  }
}
if (typeof window !== 'undefined' && 'requestIdleCallback' in window) {
  window.requestIdleCallback(() => { loadDeferredGlobals() }, { timeout: 3000 })
} else {
  setTimeout(() => { loadDeferredGlobals() }, 0)
}
