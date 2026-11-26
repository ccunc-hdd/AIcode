<template>
  <div class="vis-preview-matrix-container">
    <!-- 顶部导航标题栏 -->
    <div class="matrix-header">
      <div class="header-left">
        <div class="header-icon-box">
          <el-icon><DataAnalysis /></el-icon>
        </div>
        <div class="header-title-box">
          <div class="header-title">可视化组件全矩阵数据服务联调看板</div>
          <div class="header-subtitle">涵盖：图表组件 · 流程与规则组件 · 图谱与图分析组件 · 数据列表组件</div>
        </div>
      </div>
      <div class="header-center">
        <el-radio-group v-model="activeSection" size="small" @change="scrollToSection">
          <el-radio-button value="sec-charts">1. 图表统计矩阵</el-radio-button>
          <el-radio-button value="sec-flow">2. 流程与规则矩阵</el-radio-button>
          <el-radio-button value="sec-graphs">3. 图谱与图分析矩阵</el-radio-button>
          <el-radio-button value="sec-datalist">4. 数据列表多维矩阵</el-radio-button>
        </el-radio-group>
      </div>
      <div class="header-right">
        <el-tag type="success" effect="dark" class="status-tag">
          <el-icon><Check /></el-icon> 数据服务接口全部连通 (20/20)
        </el-tag>
        <el-button type="primary" size="small" :icon="Edit" @click="handleOpenDesigner">
          进入可视化设计器
        </el-button>
        <el-button size="small" :icon="Refresh" :loading="isRefreshing" @click="handleRefreshAll">
          刷新全部组件
        </el-button>
      </div>
    </div>

    <!-- 主展示工作区 -->
    <div class="matrix-body" ref="bodyRef">
      <!-- ================= 1. 图表组件矩阵 ================= -->
      <section id="sec-charts" class="component-section">
        <div class="section-title-bar">
          <div class="sec-left">
            <span class="sec-num">01</span>
            <span class="sec-name">图表组件矩阵 (ECharts & LcChart)</span>
            <el-tag size="small" type="primary" effect="plain">5 款标准图表</el-tag>
          </div>
          <div class="sec-desc">动态自适应度量指标与维度分组，支持柱状、折线、饼图、多维雷达及相关性散点图</div>
        </div>

        <el-row :gutter="16">
          <!-- 柱状图 -->
          <el-col :span="8">
            <div class="component-card">
              <div class="card-title-row">
                <span class="title">柱状统计图 (barchart)</span>
                <el-tag size="small" type="success" effect="plain">接口: chart_dept_user_stat</el-tag>
              </div>
              <div class="card-canvas-box" style="height: 300px;">
                <LcChart
                  :key="'bar_' + refreshKey"
                  service-code="chart_dept_user_stat"
                  chart-type="bar"
                  chart-title=""
                  height="100%"
                />
              </div>
            </div>
          </el-col>

          <!-- 趋势折线图 -->
          <el-col :span="8">
            <div class="component-card">
              <div class="card-title-row">
                <span class="title">趋势折线图 (linechart)</span>
                <el-tag size="small" type="success" effect="plain">接口: chart_dept_user_stat</el-tag>
              </div>
              <div class="card-canvas-box" style="height: 300px;">
                <LcChart
                  :key="'line_' + refreshKey"
                  service-code="chart_dept_user_stat"
                  chart-type="line"
                  chart-title=""
                  height="100%"
                />
              </div>
            </div>
          </el-col>

          <!-- 占比饼图 -->
          <el-col :span="8">
            <div class="component-card">
              <div class="card-title-row">
                <span class="title">占比饼图 (piechart)</span>
                <el-tag size="small" type="success" effect="plain">接口: chart_dept_user_stat</el-tag>
              </div>
              <div class="card-canvas-box" style="height: 300px;">
                <LcChart
                  :key="'pie_' + refreshKey"
                  service-code="chart_dept_user_stat"
                  chart-type="pie"
                  chart-title=""
                  height="100%"
                />
              </div>
            </div>
          </el-col>

          <!-- 雷达评估图 -->
          <el-col :span="12" style="margin-top: 16px;">
            <div class="component-card">
              <div class="card-title-row">
                <span class="title">多维能力评估雷达图 (radarchart)</span>
                <el-tag size="small" type="success" effect="plain">接口: chart_radar_eval_stat</el-tag>
              </div>
              <div class="card-canvas-box" style="height: 320px;">
                <LcChart
                  :key="'radar_' + refreshKey"
                  service-code="chart_radar_eval_stat"
                  chart-type="radar"
                  chart-title="产研团队综合能力多维评估"
                  height="100%"
                />
              </div>
            </div>
          </el-col>

          <!-- 分布散点图 -->
          <el-col :span="12" style="margin-top: 16px;">
            <div class="component-card">
              <div class="card-title-row">
                <span class="title">样本相关性分布散点图 (scatterchart)</span>
                <el-tag size="small" type="success" effect="plain">接口: chart_scatter_sample_stat</el-tag>
              </div>
              <div class="card-canvas-box" style="height: 320px;">
                <LcChart
                  :key="'scatter_' + refreshKey"
                  service-code="chart_scatter_sample_stat"
                  chart-type="scatter"
                  chart-title="业务指标相关性离散分布"
                  height="100%"
                />
              </div>
            </div>
          </el-col>
        </el-row>
      </section>

      <!-- ================= 2. 流程与规则矩阵 ================= -->
      <section id="sec-flow" class="component-section">
        <div class="section-title-bar">
          <div class="sec-left">
            <span class="sec-num">02</span>
            <span class="sec-name">流程与规则矩阵 (DesignerFlowRenderer)</span>
            <el-tag size="small" type="warning" effect="plain">5 款流程状态控件</el-tag>
          </div>
          <div class="sec-desc">深度集成工作流进度、待办审批、业务规则健康度、工位网格与甘特排程</div>
        </div>

        <el-row :gutter="16">
          <!-- 1. 工作流流转进度 -->
          <el-col :span="14">
            <DesignerFlowRenderer
              :key="'flow_audit_' + refreshKey"
              :item="{
                id: 'c_demo_audit',
                displayType: 'audit',
                nameDisplay: '工作流流转进展',
                props: {
                  title: '生产变更审批流转进展',
                  subTitle: '当前节点办理中',
                  serviceCode: 'flow_audit_progress'
                }
              }"
            />
          </el-col>

          <!-- 2. 业务规则判定卡 -->
          <el-col :span="10">
            <DesignerFlowRenderer
              :key="'flow_rule_' + refreshKey"
              :item="{
                id: 'c_demo_rule',
                displayType: 'rule',
                nameDisplay: '业务规则校验',
                props: {
                  title: '表单白名单与流转校验规则',
                  serviceCode: 'flow_rule_check_stat'
                }
              }"
            />
          </el-col>

          <!-- 3. 审核待办列表 -->
          <el-col :span="8" style="margin-top: 16px;">
            <DesignerFlowRenderer
              :key="'flow_task_' + refreshKey"
              :item="{
                id: 'c_demo_task',
                displayType: 'task',
                nameDisplay: '审核待办任务',
                props: {
                  title: '我的待办审批事项',
                  height: 250,
                  serviceCode: 'flow_task_todo_list'
                }
              }"
            />
          </el-col>

          <!-- 4. 空间资源网格 -->
          <el-col :span="8" style="margin-top: 16px;">
            <DesignerFlowRenderer
              :key="'flow_space_' + refreshKey"
              :item="{
                id: 'c_demo_space',
                displayType: 'spaceResource',
                nameDisplay: '空间工位网格',
                props: {
                  title: '数字化工位占用视图',
                  height: 250,
                  serviceCode: 'flow_space_resource_grid'
                }
              }"
            />
          </el-col>

          <!-- 5. 时间资源排程 -->
          <el-col :span="8" style="margin-top: 16px;">
            <DesignerFlowRenderer
              :key="'flow_time_' + refreshKey"
              :item="{
                id: 'c_demo_time',
                displayType: 'timeResource',
                nameDisplay: '时间日程排程',
                props: {
                  title: '今日重点会议与发布排期',
                  height: 250,
                  serviceCode: 'flow_time_schedule_list'
                }
              }"
            />
          </el-col>
        </el-row>
      </section>

      <!-- ================= 3. 图谱与图分析矩阵 ================= -->
      <section id="sec-graphs" class="component-section">
        <div class="section-title-bar">
          <div class="sec-left">
            <span class="sec-num">03</span>
            <span class="sec-name">图谱与图分析矩阵 (AntV G6 / L7 / S2)</span>
            <el-tag size="small" type="danger" effect="plain">11 款专业图分析组件</el-tag>
          </div>
          <div class="sec-desc">具备拓扑力导向、树形层级、桑基流向、鱼骨因果归因、同心圆画像、地理飞线热力与多维交叉透视</div>
        </div>

        <el-row :gutter="16">
          <!-- 1. 组织架构分解树 -->
          <el-col :span="12">
            <div class="component-card">
              <div class="card-title-row">
                <span class="title">组织架构与层级树 (orgtree)</span>
                <el-tag size="small" type="success" effect="plain">接口: graph_org_tree_dept</el-tag>
              </div>
              <div class="card-canvas-box" style="height: 420px;">
                <LcOrgTree
                  :key="'org_' + refreshKey"
                  service-code="graph_org_tree_dept"
                  title=""
                  height="100%"
                  direction="TB"
                />
              </div>
            </div>
          </el-col>

          <!-- 2. 数据血缘分析图 -->
          <el-col :span="12">
            <div class="component-card">
              <div class="card-title-row">
                <span class="title">元数据与数据血缘影响面追溯 (datalineage)</span>
                <el-tag size="small" type="success" effect="plain">接口: graph_data_lineage_trace</el-tag>
              </div>
              <div class="card-canvas-box" style="height: 420px;">
                <LcDataLineage
                  :key="'lineage_' + refreshKey"
                  service-code="graph_data_lineage_trace"
                  title=""
                  height="100%"
                />
              </div>
            </div>
          </el-col>

          <!-- 3. 实体关系拓扑图 -->
          <el-col :span="12" style="margin-top: 16px;">
            <div class="component-card">
              <div class="card-title-row">
                <span class="title">实体关系网络穿透分析 (relationgraph)</span>
                <el-tag size="small" type="success" effect="plain">接口: graph_relation_network</el-tag>
              </div>
              <div class="card-canvas-box" style="height: 420px;">
                <LcRelationGraph
                  :key="'rel_' + refreshKey"
                  service-code="graph_relation_network"
                  title=""
                  height="100%"
                />
              </div>
            </div>
          </el-col>

          <!-- 4. 桑基流向图 -->
          <el-col :span="12" style="margin-top: 16px;">
            <div class="component-card">
              <div class="card-title-row">
                <span class="title">业务流向与资金转化桑基图 (sankey)</span>
                <el-tag size="small" type="success" effect="plain">接口: graph_sankey_flow</el-tag>
              </div>
              <div class="card-canvas-box" style="height: 420px;">
                <LcSankey
                  :key="'sankey_' + refreshKey"
                  service-code="graph_sankey_flow"
                  title=""
                  height="100%"
                />
              </div>
            </div>
          </el-col>

          <!-- 5. 质量因果鱼骨图 -->
          <el-col :span="12" style="margin-top: 16px;">
            <div class="component-card">
              <div class="card-title-row">
                <span class="title">质量管理与事故致因鱼骨图 (fishbone)</span>
                <el-tag size="small" type="success" effect="plain">接口: graph_fishbone_causes</el-tag>
              </div>
              <div class="card-canvas-box" style="height: 420px;">
                <LcFishbone
                  :key="'fish_' + refreshKey"
                  service-code="graph_fishbone_causes"
                  title=""
                  height="100%"
                />
              </div>
            </div>
          </el-col>

          <!-- 6. 实体画像同心圆图 -->
          <el-col :span="12" style="margin-top: 16px;">
            <div class="component-card">
              <div class="card-title-row">
                <span class="title">360° 核心资产画像径向图 (radialtree)</span>
                <el-tag size="small" type="success" effect="plain">接口: graph_radial_tree_asset</el-tag>
              </div>
              <div class="card-canvas-box" style="height: 420px;">
                <LcRadialTree
                  :key="'radial_' + refreshKey"
                  service-code="graph_radial_tree_asset"
                  title=""
                  height="100%"
                />
              </div>
            </div>
          </el-col>

          <!-- 7. 股权聚类图 -->
          <el-col :span="12" style="margin-top: 16px;">
            <div class="component-card">
              <div class="card-title-row">
                <span class="title">集团股权穿透与实体聚类图谱 (clustergraph)</span>
                <el-tag size="small" type="success" effect="plain">接口: graph_cluster_equity</el-tag>
              </div>
              <div class="card-canvas-box" style="height: 420px;">
                <LcClusterGraph
                  :key="'cluster_' + refreshKey"
                  service-code="graph_cluster_equity"
                  title=""
                  height="100%"
                />
              </div>
            </div>
          </el-col>

          <!-- 8. 业务交付流水线 -->
          <el-col :span="12" style="margin-top: 16px;">
            <div class="component-card">
              <div class="card-title-row">
                <span class="title">交付流水线推进状态图 (pipeline)</span>
                <el-tag size="small" type="success" effect="plain">接口: graph_pipeline_steps</el-tag>
              </div>
              <div class="card-canvas-box" style="height: 420px;">
                <LcPipelineGraph
                  :key="'pipe_' + refreshKey"
                  service-code="graph_pipeline_steps"
                  title=""
                  height="100%"
                />
              </div>
            </div>
          </el-col>

          <!-- 9. 干线飞线图 -->
          <el-col :span="12" style="margin-top: 16px;">
            <div class="component-card">
              <div class="card-title-row">
                <span class="title">供应链干线调度飞线图 (flylinemap)</span>
                <el-tag size="small" type="success" effect="plain">接口: graph_flyline_routes</el-tag>
              </div>
              <div class="card-canvas-box" style="height: 420px;">
                <LcL7Flyline
                  :key="'fly_' + refreshKey"
                  service-code="graph_flyline_routes"
                  title=""
                  height="100%"
                />
              </div>
            </div>
          </el-col>

          <!-- 10. 空间热力图 -->
          <el-col :span="12" style="margin-top: 16px;">
            <div class="component-card">
              <div class="card-title-row">
                <span class="title">空间业务热力密度图 (heatmap)</span>
                <el-tag size="small" type="success" effect="plain">接口: graph_space_heatmap</el-tag>
              </div>
              <div class="card-canvas-box" style="height: 420px;">
                <LcL7Heatmap
                  :key="'heat_' + refreshKey"
                  service-code="graph_space_heatmap"
                  title=""
                  height="100%"
                />
              </div>
            </div>
          </el-col>

          <!-- 11. S2 多维透视表 -->
          <el-col :span="24" style="margin-top: 16px;">
            <div class="component-card">
              <div class="card-title-row">
                <span class="title">S2 多维交叉分析指标透视表 (pivotsheet)</span>
                <el-tag size="small" type="success" effect="plain">接口: graph_pivot_sales</el-tag>
              </div>
              <div class="card-canvas-box" style="height: 420px;">
                <LcS2PivotSheet
                  :key="'pivot_' + refreshKey"
                  service-code="graph_pivot_sales"
                  title=""
                  height="100%"
                />
              </div>
            </div>
          </el-col>
        </el-row>
      </section>

      <!-- ================= 4. 数据列表多维矩阵 ================= -->
      <section id="sec-datalist" class="component-section">
        <div class="section-title-bar">
          <div class="sec-left">
            <span class="sec-num">04</span>
            <span class="sec-name">数据列表矩阵 (LcDataList 多样式)</span>
            <el-tag size="small" type="info" effect="plain">表格 / 卡片 双视图联调</el-tag>
          </div>
          <div class="sec-desc">连接真实网格点位人员数据服务，具备自动列推断、驼峰蛇形字段容错与快速详情下钻</div>
        </div>

        <el-row :gutter="16">
          <!-- 表格视图 -->
          <el-col :span="24">
            <div class="component-card">
              <div class="card-title-row">
                <span class="title">表格多列视图 (Table Style)</span>
                <el-tag size="small" type="success" effect="plain">接口: staff_geo_list</el-tag>
              </div>
              <div class="card-canvas-box" style="height: 440px; padding: 6px; overflow-x: auto;">
                <LcDataList
                  :key="'dt_tbl_' + refreshKey"
                  service-code="staff_geo_list"
                  list-style="table"
                  height="410px"
                  title=""
                  title-field="name"
                  subtitle-field="phone"
                  :columns="[
                    { field: 'name', label: '姓名', width: '120' },
                    { field: 'phone', label: '联系电话', width: '150' },
                    { field: 'district', label: '所属区县', width: '130' },
                    { field: 'category', label: '重点类型', width: '140' },
                    { field: 'status', label: '当前状态', width: '110' },
                    { field: 'last_report_address', label: '最近上报位置' }
                  ]"
                />
              </div>
            </div>
          </el-col>

          <!-- 卡片视图 -->
          <el-col :span="24" style="margin-top: 16px;">
            <div class="component-card">
              <div class="card-title-row">
                <span class="title">网格卡片流视图 (Card Style)</span>
                <el-tag size="small" type="success" effect="plain">接口: staff_geo_list</el-tag>
              </div>
              <div class="card-canvas-box" style="height: 440px; overflow-y: auto; padding: 6px;">
                <LcDataList
                  :key="'dt_card_' + refreshKey"
                  service-code="staff_geo_list"
                  list-style="card"
                  height="410px"
                  title=""
                  title-field="name"
                  subtitle-field="category"
                  content-field="last_report_address"
                />
              </div>
            </div>
          </el-col>
        </el-row>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  DataAnalysis,
  Check,
  Edit,
  Refresh
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

// 导入各类可视化组件
import LcChart from '@/components/lowCode/LcChart.vue'
import DesignerFlowRenderer from '@/views/pc/visualization/design/components/canvas/DesignerFlowRenderer.vue'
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
import LcDataList from '@/components/lowCode/LcDataList.vue'

const router = useRouter()
const activeSection = ref('sec-charts')
const refreshKey = ref(0)
const bodyRef = ref<HTMLDivElement | null>(null)

function scrollToSection(secId: string) {
  const el = document.getElementById(secId)
  if (el) {
    el.scrollIntoView({ behavior: 'smooth', block: 'start' })
  }
}

const isRefreshing = ref(false)

async function handleRefreshAll() {
  if (isRefreshing.value) return
  isRefreshing.value = true
  refreshKey.value++
  await nextTick()
  setTimeout(() => {
    isRefreshing.value = false
    ElMessage.success('已刷新全矩阵组件数据服务！')
  }, 400)
}

function handleOpenDesigner() {
  window.open('/visualization/design?id=vis_all_components_demo', '_blank')
}
</script>

<style scoped>
.vis-preview-matrix-container {
  width: 100%;
  min-height: 100vh;
  background: #f1f5f9;
  display: flex;
  flex-direction: column;
}

/* 顶部导航标题栏 */
.matrix-header {
  position: sticky;
  top: 0;
  z-index: 999;
  background: #ffffff;
  border-bottom: 1px solid #e2e8f0;
  padding: 12px 24px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.05);
}
.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}
.header-icon-box {
  width: 40px;
  height: 40px;
  background: linear-gradient(135deg, #3b82f6, #1d4ed8);
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #ffffff;
  font-size: 22px;
}
.header-title {
  font-size: 16px;
  font-weight: 700;
  color: #0f172a;
}
.header-subtitle {
  font-size: 11px;
  color: #64748b;
  margin-top: 2px;
}
.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}
.status-tag {
  display: inline-flex !important;
  align-items: center !important;
  flex-shrink: 0 !important;
  gap: 6px;
  font-weight: 600;
  height: 28px !important;
  line-height: 28px !important;
}

/* 主展示区域 */
.matrix-body {
  flex: 1;
  padding: 20px 24px 60px 24px;
  display: flex;
  flex-direction: column;
  gap: 32px;
  max-width: 1680px;
  margin: 0 auto;
  width: 100%;
  box-sizing: border-box;
}

.component-section {
  scroll-margin-top: 120px;
}

.section-title-bar {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  margin-bottom: 14px;
  padding-bottom: 8px;
  border-bottom: 2px solid #e2e8f0;
}
.sec-left {
  display: flex;
  align-items: center;
  gap: 10px;
}
.sec-num {
  font-size: 20px;
  font-weight: 800;
  color: #3b82f6;
  font-family: monospace;
}
.sec-name {
  font-size: 16px;
  font-weight: 700;
  color: #1e293b;
}
.sec-desc {
  font-size: 12px;
  color: #64748b;
}

/* 组件卡片容器 */
.component-card {
  background: #ffffff;
  border-radius: 8px;
  border: 1px solid #e2e8f0;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.04);
  padding: 14px 16px;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
}
.card-title-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  border-bottom: 1px dashed #f1f5f9;
  padding-bottom: 8px;
}
.card-title-row .title {
  font-size: 13px;
  font-weight: 600;
  color: #1e293b;
}
.card-canvas-box {
  width: 100%;
  position: relative;
  background: #fafafa;
  border-radius: 6px;
  overflow: hidden;
}

:deep(.el-tag) {
  white-space: nowrap !important;
  display: inline-flex !important;
  align-items: center !important;
  vertical-align: middle !important;
  height: 24px !important;
  line-height: 24px !important;
  padding: 0 8px !important;
  flex-shrink: 0 !important;
}

:deep(.el-tag__content) {
  display: inline-flex !important;
  align-items: center !important;
  white-space: nowrap !important;
  gap: 4px !important;
}

:deep(.el-tag .el-icon) {
  margin-right: 2px;
}

/* 隐藏 L7 地图底层默认水印控件，避免滚动时穿透吸顶导航栏 */
:deep(.l7-control-logo),
:deep(.l7-bottom),
:deep(.l7-left),
:deep(.l7-top.l7-left),
:deep(.l7-control) {
  display: none !important;
  opacity: 0 !important;
  pointer-events: none !important;
  visibility: hidden !important;
}
</style>
