<template>
  <div class="app-container graph-demo-container">
    <el-card shadow="never" style="margin-bottom: 20px;">
      <template #header>
        <div class="card-header">
          <span style="font-weight: 600; font-size: 16px;">AntV 全矩阵低代码可视化组件体验中心</span>
          <div style="display: flex; gap: 8px;">
            <el-tag type="success" effect="dark">G6 5.x 图分析</el-tag>
            <el-tag type="primary" effect="dark">L7 地理空间</el-tag>
            <el-tag type="warning" effect="dark">S2 交叉透视表</el-tag>
          </div>
        </div>
      </template>
      <div style="color: #606266; font-size: 13px; line-height: 1.6;">
        基于 AntV 全栈可视化生态（G6 图分析 / L7 空间地理 / S2 多维透视表）深度封装的 11 项企业级生产组件。全面支持自适应尺寸、防 Vue 3 Proxy 深度响应式劫持、全屏导出与 SQL 动态数据服务驱动。
      </div>
    </el-card>

    <el-tabs v-model="activeTab" type="border-card">
      <!-- 1. 组织架构树 -->
      <el-tab-pane label="1. 组织架构树 (LcOrgTree)" name="orgTree">
        <div style="padding: 10px 0;">
          <lc-org-tree :data="orgTreeSampleData" height="540px" @node:click="onOrgNodeClick" />
        </div>
      </el-tab-pane>

      <!-- 2. 数据血缘追溯 -->
      <el-tab-pane label="2. 数据血缘分析 (LcDataLineage)" name="lineage">
        <div style="padding: 10px 0;">
          <lc-data-lineage :data="lineageSampleData" height="540px" @node:click="onLineageNodeClick" />
        </div>
      </el-tab-pane>

      <!-- 3. 桑基流向分析图 -->
      <el-tab-pane label="3. 业务流向桑基图 (LcSankey)" name="sankey">
        <div style="padding: 10px 0;">
          <lc-sankey height="540px" />
        </div>
      </el-tab-pane>

      <!-- 4. 因果鱼骨分析图 -->
      <el-tab-pane label="4. 根因追溯鱼骨图 (LcFishbone)" name="fishbone">
        <div style="padding: 10px 0;">
          <lc-fishbone height="540px" />
        </div>
      </el-tab-pane>

      <!-- 5. 实体画像同心圆图 -->
      <el-tab-pane label="5. 实体画像径向图 (LcRadialTree)" name="radial">
        <div style="padding: 10px 0;">
          <lc-radial-tree height="540px" />
        </div>
      </el-tab-pane>

      <!-- 6. 股权穿透与实体聚类图 -->
      <el-tab-pane label="6. 股权穿透聚类图 (LcClusterGraph)" name="cluster">
        <div style="padding: 10px 0;">
          <lc-cluster-graph height="540px" />
        </div>
      </el-tab-pane>

      <!-- 7. 推进流水线状态图 -->
      <el-tab-pane label="7. 业务流水线流转 (LcPipelineGraph)" name="pipeline">
        <div style="padding: 10px 0;">
          <lc-pipeline-graph height="460px" />
        </div>
      </el-tab-pane>

      <!-- 8. 全国物流干线飞线图 -->
      <el-tab-pane label="8. 物流干线飞线图 (LcL7Flyline)" name="flyline">
        <div style="padding: 10px 0;">
          <lc-l7-flyline height="540px" />
        </div>
      </el-tab-pane>

      <!-- 9. 空间热力密度图 -->
      <el-tab-pane label="9. 空间热力密度图 (LcL7Heatmap)" name="heatmap">
        <div style="padding: 10px 0;">
          <lc-l7-heatmap height="540px" />
        </div>
      </el-tab-pane>

      <!-- 10. S2 多维交叉透视表 -->
      <el-tab-pane label="10. 多维交叉透视表 (LcS2PivotSheet)" name="pivotsheet">
        <div style="padding: 10px 0;">
          <lc-s2-pivot-sheet height="480px" />
        </div>
      </el-tab-pane>

      <!-- 11. 地图字段智能解析与数据列表展示 -->
      <el-tab-pane label="11. 地图字段列表解析 (LcDataList & LcMapCell)" name="mapList">
        <div style="padding: 10px 0;">
          <div style="margin-bottom: 12px; display: flex; align-items: center; justify-content: space-between;">
            <div style="font-size: 13px; color: #475569;">
              💡 演示在数据列表组件中，数据库存储的<strong>路线规划/选点定位/电子围栏等 JSON 字段</strong>被自动智能解析为易读胶囊标签。
            </div>
            <el-radio-group v-model="mapListStyle" size="small">
              <el-radio-button label="table">表格列表模式</el-radio-button>
              <el-radio-button label="card">卡片模式</el-radio-button>
            </el-radio-group>
          </div>
          <lc-data-list
            :list-style="mapListStyle"
            :columns="mapListColumns"
            :mock-data="mapListMockData"
            height="460px"
            title-field="title"
            subtitle-field="dept"
          />
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup name="GraphDemo">
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import LcOrgTree from '@/components/lowCode/LcOrgTree.vue'
import LcDataLineage from '@/components/lowCode/LcDataLineage.vue'
import LcSankey from '@/components/lowCode/LcSankey.vue'
import LcFishbone from '@/components/lowCode/LcFishbone.vue'
import LcRadialTree from '@/components/lowCode/LcRadialTree.vue'
import LcClusterGraph from '@/components/lowCode/LcClusterGraph.vue'
import LcPipelineGraph from '@/components/lowCode/LcPipelineGraph.vue'
import LcL7Flyline from '@/components/lowCode/LcL7Flyline.vue'
import LcL7Heatmap from '@/components/lowCode/LcL7Heatmap.vue'
import LcS2PivotSheet from '@/components/lowCode/LcS2PivotSheet.vue'

const activeTab = ref('sankey')

// 组织架构树模拟数据
const orgTreeSampleData = {
  id: '1',
  name: '惠点点数字化控股集团',
  subtitle: '总经办 / 集团总部',
  badge: '总部',
  children: [
    {
      id: '2',
      name: '技术研发与创新中心',
      subtitle: '负责人: 张架构 / 68人',
      badge: '重点',
      children: [
        {
          id: '2-1',
          name: '低代码引擎开发组',
          subtitle: '核心底座研发 / 22人'
        },
        {
          id: '2-2',
          name: 'AI Agent 与大模型实验室',
          subtitle: '智能编码与算法 / 18人'
        }
      ]
    },
    {
      id: '3',
      name: '产品运营与客户成功部',
      subtitle: '负责人: 李总监 / 45人',
      children: [
        {
          id: '3-1',
          name: '行业解决方案中心',
          subtitle: '政企与工业数字化 / 20人'
        },
        {
          id: '3-2',
          name: '售后技术支持中心',
          subtitle: '7x24保障运维 / 25人'
        }
      ]
    }
  ]
}

// 数据血缘分析模拟数据
const lineageSampleData = {
  nodes: [
    { id: 't_user', label: 'sys_user', type: 'table', subTitle: '物理表' },
    { id: 't_dept', label: 'sys_dept', type: 'table', subTitle: '物理表' },
    { id: 't_nrfb', label: 'lc_nrfb', type: 'table', subTitle: '物理表' },

    { id: 'm_user', label: '系统用户模型', type: 'model', subTitle: 'Model: 1001' },
    { id: 'm_nrfb', label: '内容发布模型', type: 'model', subTitle: 'Model: 34911' },

    { id: 's_user_page', label: 'user_page_list', type: 'service', subTitle: '分页查询' },
    { id: 's_user_detail', label: 'user_get_by_id', type: 'service', subTitle: '单条详情' },
    { id: 's_nrfb_list', label: 'nrfb_query_page', type: 'service', subTitle: '动态SQL' },

    { id: 'p_user_list', label: '用户管理列表页', type: 'page', subTitle: 'List' },
    { id: 'p_user_form', label: '用户详情表单页', type: 'page', subTitle: 'Form' },
    { id: 'p_nrfb_list', label: '内容发布列表页', type: 'page', subTitle: 'List' },

    { id: 'menu_user', label: '/system/user', type: 'menu', subTitle: '系统路由' },
    { id: 'menu_nrfb', label: '/dynamic/lc_nrfb/list', type: 'menu', subTitle: '动态路由' }
  ],
  edges: [
    { source: 't_user', target: 'm_user', label: '映射' },
    { source: 't_dept', target: 'm_user', label: '关联' },
    { source: 't_nrfb', target: 'm_nrfb', label: '映射' },

    { source: 'm_user', target: 's_user_page', label: '依赖' },
    { source: 'm_user', target: 's_user_detail', label: '依赖' },
    { source: 'm_nrfb', target: 's_nrfb_list', label: '依赖' },

    { source: 's_user_page', target: 'p_user_list', label: '消费数据' },
    { source: 's_user_detail', target: 'p_user_form', label: '回填数据' },
    { source: 's_nrfb_list', target: 'p_nrfb_list', label: '消费数据' },

    { source: 'p_user_list', target: 'menu_user', label: '挂载' },
    { source: 'p_nrfb_list', target: 'menu_nrfb', label: '挂载' }
  ]
}

function onOrgNodeClick(e) {
  const item = e.target?.data || e.item || {}
  ElMessage.info(`点击组织节点：${item.label || item.name || '未知'}`)
}

function onLineageNodeClick(info) {
  ElMessage.success(`分析节点：${info.node.label}，已高亮影响链路`)
}

// 地图列表测试数据
const mapListStyle = ref('table')
const mapListColumns = [
  { field: 'title', label: '任务名称', width: 140 },
  { field: 'dept', label: '所属部门', width: 120 },
  { field: 'routeField', label: '路线规划字段(JSON存储)', width: 260 },
  { field: 'pointField', label: '选点位置字段(JSON存储)', width: 220 },
  { field: 'status', label: '执行状态', width: 100 }
]

const mapListMockData = [
  {
    id: 1,
    title: '物料配送任务 A',
    dept: '物流保障部',
    status: '配送中',
    routeField: JSON.stringify({
      mode: 'route',
      transport: 'driving',
      start: { name: '中石化大厦', address: '北京市西城区德胜街道报警点中石化', lng: 116.387591, lat: 39.951769 },
      end: { name: '交大东校区', address: '北京市海淀区高梁桥斜街82号', lng: 116.346048, lat: 39.948148 },
      waypoints: [
        { name: '志强北园', address: '北京市海淀区志强园小区', lng: 116.36584, lat: 39.953947 },
        { name: '中国儿童中心', address: '北京市西城区西直门南小街70号', lng: 116.362215, lat: 39.934868 }
      ],
      distanceText: '8.8 公里',
      durationText: '35 分钟'
    }),
    pointField: JSON.stringify({
      lng: 116.397428,
      lat: 39.90923,
      name: '天安门广场',
      address: '北京市东城区东长安街'
    })
  },
  {
    id: 2,
    title: '应急调度任务 B',
    dept: '安全督导组',
    status: '已就位',
    routeField: JSON.stringify({
      mode: 'route',
      transport: 'riding',
      start: { name: '北京南站', address: '北京市丰台区永外大街车站路12号', lng: 116.378517, lat: 39.865089 },
      end: { name: '西单大悦城', address: '北京市西城区西单北大街131号', lng: 116.373402, lat: 39.911048 },
      waypoints: [],
      distanceText: '6.2 公里',
      durationText: '25 分钟'
    }),
    pointField: '116.403963, 39.915119'
  },
  {
    id: 3,
    title: '巡检日常记录 C',
    dept: '巡防中队',
    status: '已归档',
    routeField: '普通无路线数据',
    pointField: JSON.stringify({
      lng: 116.38887,
      lat: 39.92889,
      name: '北海公园',
      address: '北京市西城区文津街1号'
    })
  }
]
</script>

<style scoped>
.graph-demo-container {
  padding: 20px;
  background-color: #f5f7fa;
  min-height: calc(100vh - 84px);
}
.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
</style>
