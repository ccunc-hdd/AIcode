<template>
  <div class="app-container kg-square-wrapper">
    <div class="square-header animate__animated animate__fadeInDown">
      <div class="header-title">
        <el-icon class="title-icon"><Collection /></el-icon>
        <div class="text-group">
          <h1>知识图谱广场</h1>
          <p>浏览已发布的精品课程图谱，探索知识脉络</p>
        </div>
      </div>
      <div class="header-search">
        <el-input v-model="queryParams.graphName" placeholder="搜索图谱名称..." prefix-icon="Search" clearable @input="handleQuery" class="search-input" />
      </div>
    </div>

    <div v-loading="loading" class="square-content">
      <el-row :gutter="24">
        <el-col v-for="item in graphList" :key="item.id" :xs="24" :sm="12" :md="8" :lg="6">
          <div class="graph-card animate__animated animate__fadeInUp" @click="handleView(item)">
            <div class="card-cover">
              <el-icon class="cover-icon"><Connection /></el-icon>
              <div class="hover-overlay">
                <el-button type="primary" round>进入学习</el-button>
              </div>
            </div>
            <div class="card-info">
              <h3 class="name">{{ item.graphName }}</h3>
              <p class="desc">{{ item.description || '暂无描述' }}</p>
              <div class="card-footer">
                <span class="subject">{{ item.subjectCode || '通用学科' }}</span>
                <span class="time">{{ parseTime(item.createTime, '{y}-{m}-{d}') }}</span>
              </div>
            </div>
          </div>
        </el-col>
      </el-row>
      
      <el-empty v-if="!loading && !graphList.length" description="暂无已发布的图谱" :image-size="200" />
    </div>

    <!-- 图谱详情预览对话框 -->
    <el-dialog v-model="viewerOpen" :title="selectedGraph?.graphName" width="90%" fullscreen class="viewer-dialog">
      <div class="viewer-container" v-if="selectedGraph">
        <div class="viewer-side">
          <div class="side-section">
            <h4 class="side-title">知识结构</h4>
            <el-tree :data="nodeTree" :props="defaultProps" default-expand-all highlight-current @node-click="handleNodeClick" class="viewer-tree" />
          </div>
        </div>
        <div class="viewer-main">
          <div class="view-ops">
            <el-radio-group v-model="viewMode" size="small">
              <el-radio-button label="mindmap">思维导图</el-radio-button>
              <el-radio-button label="tree">结构树</el-radio-button>
            </el-radio-group>
          </div>
          <div class="canvas-area">
            <GraphMindMap v-if="viewMode === 'mindmap'" :data="nodeTree" @node-click="handleNodeClick" style="height: 100%" />
            <div v-else class="tree-preview">
               <el-tree :data="nodeTree" :props="defaultProps" default-expand-all highlight-current />
            </div>
          </div>
        </div>
        <div class="viewer-detail" v-if="selectedNode">
          <h3>{{ selectedNode.nodeName }}</h3>
          <div class="node-desc">{{ selectedNode.description || '该知识点暂无深度解析内容。' }}</div>
          <div class="resource-section">
            <h4 class="side-title">学习资源 ({{ resourceList.length }})</h4>
            <div v-for="res in resourceList" :key="res.id" class="res-item" @click="openResource(res)">
              <el-icon><VideoPlay v-if="res.resourceType === 'VIDEO'" /><Document v-else /></el-icon>
              <span>{{ res.resourceName }}</span>
            </div>
            <el-empty v-if="!resourceList.length" description="暂无资源" :image-size="40" />
          </div>
        </div>
        <div v-else class="viewer-detail empty">
           <el-empty description="点击节点查看详情" :image-size="80" />
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { Search, Collection, Connection, VideoPlay, Document } from '@element-plus/icons-vue'
import request from '@/utils/request'
import GraphMindMap from './GraphMindMap.vue'
import { parseTime } from '@/utils/huidiandian'

const loading = ref(false)
const graphList = ref([])
const queryParams = ref({
  graphName: '',
  publishStatus: 1 
})

const viewerOpen = ref(false)
const selectedGraph = ref(null)
const selectedNode = ref(null)
const nodeTree = ref([])
const resourceList = ref([])
const viewMode = ref('mindmap')
const defaultProps = { children: 'children', label: 'nodeName' }

function getList() {
  loading.value = true
  request.get('/ai/kg/graph/list', { params: queryParams.value }).then(res => {
    graphList.value = res.rows || []
    loading.value = false
  })
}

function handleQuery() {
  getList()
}

function handleView(item) {
  selectedGraph.value = item
  viewerOpen.value = true
  selectedNode.value = null
  resourceList.value = []
  getNodes(item.id)
}

function getNodes(graphId) {
  request.get('/ai/kg/node/list', { params: { graphId } }).then(res => {
    nodeTree.value = handleTree(res.rows || [], "id")
  })
}

function handleNodeClick(data) {
  selectedNode.value = data
  request.get(`/ai/kg/node/resource/list/${data.id}`).then(res => {
    resourceList.value = res.data || []
  })
}

function openResource(res) {
  if (res.resourceUrl) {
    window.open(res.resourceUrl, '_blank')
  }
}

function handleTree(data, id, parentId = "parentId", children = "children") {
  let config = { id, parentId, children }; var childrenListMap = {}; var nodeIds = {}; var tree = [];
  for (let d of data) { let pId = d[config.parentId]; if (childrenListMap[pId] == null) { childrenListMap[pId] = []; } nodeIds[d[config.id]] = d; childrenListMap[pId].push(d); }
  for (let d of data) { let pId = d[config.parentId]; if (nodeIds[pId] == null) { tree.push(d); } }
  for (let t of tree) { adaptToChildrenList(t); }
  function adaptToChildrenList(o) { if (childrenListMap[o[config.id]] !== null) { o[config.children] = childrenListMap[o[config.id]]; } if (o[config.children]) { for (let c of o[config.children]) { adaptToChildrenList(c); } } }
  return tree;
}

onMounted(() => {
  getList()
})
</script>

<style scoped>
.kg-square-wrapper {
  background: #f8fafc;
  min-height: calc(100vh - 84px);
  padding: 40px;
}

.square-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 40px;
}

.header-title {
  display: flex;
  align-items: center;
  gap: 20px;
}

.title-icon {
  font-size: 40px;
  color: #3b82f6;
  background: #fff;
  padding: 12px;
  border-radius: 16px;
  box-shadow: 0 10px 25px rgba(59, 130, 246, 0.1);
}

.text-group h1 {
  font-size: 24px;
  font-weight: 900;
  color: #0f172a;
  margin: 0;
}

.text-group p {
  color: #64748b;
  margin-top: 4px;
  font-size: 14px;
}

.search-input :deep(.el-input__wrapper) {
  width: 320px;
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(0,0,0,0.03);
  padding: 8px 16px;
}

.square-content {
  min-height: 400px;
}

.graph-card {
  background: #fff;
  border-radius: 20px;
  overflow: hidden;
  margin-bottom: 30px;
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  border: 1px solid #f1f5f9;
}

.graph-card:hover {
  transform: translateY(-8px);
  box-shadow: 0 20px 40px rgba(0,0,0,0.06);
  border-color: #3b82f6;
}

.card-cover {
  height: 140px;
  background: linear-gradient(135deg, #3b82f6, #6366f1);
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
}

.cover-icon {
  font-size: 50px;
  color: rgba(255,255,255,0.2);
}

.hover-overlay {
  position: absolute;
  inset: 0;
  background: rgba(0,0,0,0.1);
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: opacity 0.3s;
}

.graph-card:hover .hover-overlay {
  opacity: 1;
}

.card-info {
  padding: 20px;
}

.card-info .name {
  font-size: 17px;
  font-weight: 700;
  color: #1e293b;
  margin: 0 0 8px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.card-info .desc {
  font-size: 13px;
  color: #64748b;
  height: 38px;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  margin-bottom: 16px;
  line-height: 1.5;
}

.card-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  border-top: 1px solid #f1f5f9;
  padding-top: 12px;
}

.subject {
  font-size: 11px;
  color: #3b82f6;
  font-weight: 700;
  background: #eff6ff;
  padding: 2px 8px;
  border-radius: 6px;
}

.time {
  font-size: 11px;
  color: #94a3b8;
}

/* Viewer Layout */
.viewer-container {
  display: flex;
  height: calc(100vh - 100px);
  overflow: hidden;
}

.viewer-side {
  width: 280px;
  border-right: 1px solid #f1f5f9;
  padding: 24px;
  overflow-y: auto;
  background: #fff;
}

.side-title {
  font-size: 12px;
  font-weight: 800;
  color: #94a3b8;
  text-transform: uppercase;
  letter-spacing: 0.1em;
  margin-bottom: 16px;
}

.viewer-tree {
  font-size: 14px;
}

.viewer-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: #f8fafc;
  position: relative;
}

.view-ops {
  position: absolute;
  top: 20px;
  right: 20px;
  z-index: 10;
  background: #fff;
  padding: 4px;
  border-radius: 10px;
  box-shadow: 0 4px 12px rgba(0,0,0,0.05);
}

.canvas-area {
  flex: 1;
  overflow: hidden;
}

.viewer-detail {
  width: 360px;
  border-left: 1px solid #f1f5f9;
  padding: 32px;
  background: #fff;
  overflow-y: auto;
}

.viewer-detail h3 {
  font-size: 20px;
  font-weight: 800;
  color: #0f172a;
  margin: 0 0 16px;
}

.node-desc {
  font-size: 14px;
  line-height: 1.7;
  color: #475569;
  margin-bottom: 32px;
  padding-bottom: 24px;
  border-bottom: 1px dashed #e2e8f0;
}

.res-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  background: #f8fafc;
  border-radius: 14px;
  margin-bottom: 12px;
  cursor: pointer;
  transition: all 0.2s;
  border: 1px solid transparent;
}

.res-item:hover {
  background: #fff;
  border-color: #3b82f6;
  box-shadow: 0 4px 12px rgba(59, 130, 246, 0.1);
  transform: translateX(4px);
}

.res-item .el-icon {
  font-size: 20px;
  color: #3b82f6;
}

.res-item span {
  font-size: 13px;
  font-weight: 600;
  color: #334155;
}

.empty {
  display: flex;
  align-items: center;
  justify-content: center;
}
</style>
