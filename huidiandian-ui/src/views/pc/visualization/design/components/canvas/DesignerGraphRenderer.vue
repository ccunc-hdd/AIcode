<template>
  <div class="designer-graph-card">
    <!-- 顶部状态栏与数据源徽标 -->
    <div class="graph-top-bar">
      <div class="graph-title-area">
        <span class="graph-title-text">{{ item.props?.title || item.nameDisplay }}</span>
        <span v-if="item.props?.subTitle" class="graph-subtitle-text">{{ item.props?.subTitle }}</span>
      </div>
      <div class="graph-status-area">
        <el-tag v-if="hasService" size="small" type="success" effect="plain" class="source-tag">
          <el-icon><Connection /></el-icon>
          <span>数据服务: {{ serviceCode }}</span>
        </el-tag>
        <el-tag v-else size="small" type="info" effect="plain" class="source-tag">
          <span>静态演示图谱</span>
        </el-tag>
      </div>
    </div>

    <!-- 画布渲染区域 -->
    <div class="graph-canvas-wrapper" :style="{ height: graphHeight + 'px' }">
      <!-- 1. 组织架构树 (orgtree) -->
      <LcOrgTree
        v-if="item.displayType === 'orgtree'"
        :key="'org_' + item.id + '_' + refreshKey + '_' + (item.props?.direction || 'TB')"
        :data="hasService ? null : orgTreeData"
        :service-code="hasService ? serviceCode : ''"
        :title="''"
        :height="graphHeight + 'px'"
        :direction="item.props?.direction || 'TB'"
      />

      <!-- 2. 数据血缘分析图 (datalineage) -->
      <LcDataLineage
        v-else-if="item.displayType === 'datalineage'"
        :key="'lineage_' + item.id + '_' + refreshKey"
        :data="hasService ? null : lineageData"
        :service-code="hasService ? serviceCode : ''"
        :title="''"
        :height="graphHeight + 'px'"
      />

      <!-- 3. 桑基流向分析图 (sankey) -->
      <LcSankey
        v-else-if="item.displayType === 'sankey'"
        :key="'sankey_' + item.id + '_' + refreshKey"
        :service-code="hasService ? serviceCode : ''"
        :title="''"
        :height="graphHeight + 'px'"
      />

      <!-- 4. 因果鱼骨分析图 (fishbone) -->
      <LcFishbone
        v-else-if="item.displayType === 'fishbone'"
        :key="'fishbone_' + item.id + '_' + refreshKey"
        :service-code="hasService ? serviceCode : ''"
        :title="''"
        :height="graphHeight + 'px'"
      />

      <!-- 5. 实体画像径向同心圆图 (radialtree) -->
      <LcRadialTree
        v-else-if="item.displayType === 'radialtree'"
        :key="'radial_' + item.id + '_' + refreshKey"
        :service-code="hasService ? serviceCode : ''"
        :title="''"
        :height="graphHeight + 'px'"
      />

      <!-- 6. 股权穿透与实体聚类图 (clustergraph) -->
      <LcClusterGraph
        v-else-if="item.displayType === 'clustergraph'"
        :key="'cluster_' + item.id + '_' + refreshKey"
        :service-code="hasService ? serviceCode : ''"
        :title="''"
        :height="graphHeight + 'px'"
      />

      <!-- 7. 业务推进与交付流水线 (pipeline) -->
      <LcPipelineGraph
        v-else-if="item.displayType === 'pipeline'"
        :key="'pipe_' + item.id + '_' + refreshKey"
        :service-code="hasService ? serviceCode : ''"
        :title="''"
        :height="graphHeight + 'px'"
      />

      <!-- 8. 物流干线飞线图 (flylinemap) -->
      <LcL7Flyline
        v-else-if="item.displayType === 'flylinemap'"
        :key="'fly_' + item.id + '_' + refreshKey"
        :service-code="hasService ? serviceCode : ''"
        :title="''"
        :height="graphHeight + 'px'"
      />

      <!-- 9. 空间热力密度图 (heatmap) -->
      <LcL7Heatmap
        v-else-if="item.displayType === 'heatmap'"
        :key="'heat_' + item.id + '_' + refreshKey"
        :service-code="hasService ? serviceCode : ''"
        :title="''"
        :height="graphHeight + 'px'"
      />

      <!-- 10. 多维交叉分析透视表 (pivotsheet) -->
      <LcS2PivotSheet
        v-else-if="item.displayType === 'pivotsheet'"
        :key="'pivot_' + item.id + '_' + refreshKey"
        :service-code="hasService ? serviceCode : ''"
        :title="''"
        :height="graphHeight + 'px'"
      />

      <!-- 11. 关系网络图 (relationgraph) -->
      <LcRelationGraph
        v-else-if="item.displayType === 'relationgraph'"
        :key="'rel_' + item.id + '_' + refreshKey"
        :service-code="hasService ? serviceCode : ''"
        :title="''"
        :height="graphHeight + 'px'"
      />

      <!-- 兜底通用图 -->
      <LcGraph
        v-else
        :key="'graph_' + item.id + '_' + refreshKey"
        :data="relationGraphData"
        :title="''"
        :height="graphHeight + 'px'"
        :options="relationGraphOptions"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, nextTick } from 'vue'
import { Connection } from '@element-plus/icons-vue'
import LcOrgTree from '@/components/lowCode/LcOrgTree.vue'
import LcDataLineage from '@/components/lowCode/LcDataLineage.vue'
import LcRelationGraph from '@/components/lowCode/LcRelationGraph.vue'
import LcGraph from '@/components/lowCode/LcGraph.vue'
import LcSankey from '@/components/lowCode/LcSankey.vue'
import LcFishbone from '@/components/lowCode/LcFishbone.vue'
import LcRadialTree from '@/components/lowCode/LcRadialTree.vue'
import LcClusterGraph from '@/components/lowCode/LcClusterGraph.vue'
import LcPipelineGraph from '@/components/lowCode/LcPipelineGraph.vue'
import LcL7Flyline from '@/components/lowCode/LcL7Flyline.vue'
import LcL7Heatmap from '@/components/lowCode/LcL7Heatmap.vue'
import LcS2PivotSheet from '@/components/lowCode/LcS2PivotSheet.vue'
import type { ComponentItem } from '../../../types/designer'

const props = defineProps<{
  item: ComponentItem
}>()

const refreshKey = ref(0)

const hasService = computed(() => {
  return !!props.item.props?.serviceCode
})

const serviceCode = computed(() => {
  return props.item.props?.serviceCode || ''
})

const graphHeight = computed(() => {
  const h = Number(props.item.props?.height)
  return h > 0 ? h : 420
})

// 默认组织架构演示数据
const orgTreeData = computed(() => {
  if (props.item.props?.customData && typeof props.item.props.customData === 'object') {
    return props.item.props.customData
  }
  return {
    id: '1',
    name: '集团总部 / 数字化中心',
    subtitle: '最高层级',
    children: [
      {
        id: '2',
        name: '研发中心',
        subtitle: '核心系统开发',
        children: [
          { id: '2-1', name: '架构与引擎组', subtitle: '底座研发' },
          { id: '2-2', name: '大模型应用组', subtitle: 'AI与可视化' }
        ]
      },
      {
        id: '3',
        name: '数字运营中心',
        subtitle: '全国业务运营',
        children: [
          { id: '3-1', name: '客户成功部', subtitle: '交付运维' }
        ]
      }
    ]
  }
})

// 默认血缘分析演示数据
const lineageData = computed(() => {
  if (props.item.props?.customData && props.item.props.customData.nodes) {
    return props.item.props.customData
  }
  return {
    nodes: [
      { id: 't1', label: 'sys_user', type: 'table', subTitle: '物理表' },
      { id: 't2', label: 'sys_dept', type: 'table', subTitle: '物理表' },
      { id: 'm1', label: '用户管理模型', type: 'model', subTitle: 'Model' },
      { id: 's1', label: 'user_page_list', type: 'service', subTitle: 'SQL服务' },
      { id: 'p1', label: '用户列表页', type: 'page', subTitle: 'List' },
      { id: 'r1', label: '/system/user', type: 'menu', subTitle: '菜单' }
    ],
    edges: [
      { source: 't1', target: 'm1', label: '映射' },
      { source: 't2', target: 'm1', label: '关联' },
      { source: 'm1', target: 's1', label: '依赖' },
      { source: 's1', target: 'p1', label: '消费' },
      { source: 'p1', target: 'r1', label: '挂载' }
    ]
  }
})

// 默认力导向关系网络演示数据
const relationGraphData = computed(() => {
  return {
    nodes: [
      { id: 'center', style: { labelText: '核心实体', fill: '#1890ff', stroke: '#096dd9', radius: 8, size: [120, 40] } },
      { id: 'n1', style: { labelText: '关联业务A', fill: '#52c41a', stroke: '#389e0d', radius: 8, size: [110, 36] } },
      { id: 'n2', style: { labelText: '关联业务B', fill: '#52c41a', stroke: '#389e0d', radius: 8, size: [110, 36] } },
      { id: 'n3', style: { labelText: '风险实体C', fill: '#ff4d4f', stroke: '#cf1322', radius: 8, size: [110, 36] } },
      { id: 'n4', style: { labelText: '资源实体D', fill: '#fa8c16', stroke: '#d46b08', radius: 8, size: [110, 36] } }
    ],
    edges: [
      { source: 'center', target: 'n1', style: { endArrow: true } },
      { source: 'center', target: 'n2', style: { endArrow: true } },
      { source: 'center', target: 'n3', style: { stroke: '#ff4d4f', endArrow: true } },
      { source: 'center', target: 'n4', style: { endArrow: true } }
    ]
  }
})

const relationGraphOptions = computed(() => ({
  node: { type: 'rect' },
  edge: { type: 'line' },
  layout: {
    type: 'fruchterman',
    gravity: 5,
    speed: 4
  },
  behaviors: ['drag-canvas', 'zoom-canvas', 'drag-element']
}))

watch(
  () => [props.item.props?.height, props.item.props?.direction, props.item.props?.title],
  () => {
    refreshKey.value++
  }
)
</script>

<style scoped>
.designer-graph-card {
  width: 100%;
  background: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05);
}

.graph-top-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 16px;
  background: #f8fafc;
  border-bottom: 1px solid #f1f5f9;
}

.graph-title-area {
  display: flex;
  align-items: center;
  gap: 8px;
}

.graph-title-text {
  font-size: 14px;
  font-weight: 600;
  color: #1e293b;
}

.graph-subtitle-text {
  font-size: 12px;
  color: #64748b;
}

.source-tag {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.graph-canvas-wrapper {
  width: 100%;
  position: relative;
  background: #ffffff;
}
</style>
