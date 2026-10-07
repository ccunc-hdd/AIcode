import { createApp } from 'vue'
import * as Vue from 'vue'

import Cookies from 'js-cookie'

import ElementPlus from 'element-plus'
import * as ElementPlusAll from 'element-plus'
import 'element-plus/dist/index.css'
import 'element-plus/theme-chalk/dark/css-vars.css'
import locale from 'element-plus/es/locale/lang/zh-cn'
import VueAMap, { initAMapApiLoader } from '@vuemap/vue-amap'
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

const app = createApp(App)

// 初始化 Vue-AMap（可供业务页面直接使用 <el-amap /> 系列组件）
initAMapApiLoader({
  key: '811e59b6adbe2cfa9b3af00c2063b3fe',
  securityJsCode: '2cf8a89abd391bd4d9640f89eaf14919',
  plugins: ['AMap.PlaceSearch', 'AMap.AutoComplete', 'AMap.Geocoder', 'AMap.DistrictSearch', 'AMap.Driving', 'AMap.Riding']
})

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
app.component('FullCalendar', FullCalendar)
app.component('DynamicRenderer', DynamicRenderer)
app.component('LcForm', LcForm)
app.component('LcList', LcList)
app.component('LcRelateFormList', LcRelateFormList)
app.component('LcChart', LcChart)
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
// 高德地图全局配置（MapSelect 等组件会自动读取）
window.__AMAP_KEY__ = '811e59b6adbe2cfa9b3af00c2063b3fe'
window.__AMAP_SECURITY_JS_CODE__ = '2cf8a89abd391bd4d9640f89eaf14919'
window._AMapSecurityConfig = { securityJsCode: window.__AMAP_SECURITY_JS_CODE__ }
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
  } catch (e) {
    console.warn('[main] deferred globals load failed:', e)
  }
}
if (typeof window !== 'undefined' && 'requestIdleCallback' in window) {
  window.requestIdleCallback(() => { loadDeferredGlobals() }, { timeout: 3000 })
} else {
  setTimeout(() => { loadDeferredGlobals() }, 0)
}
