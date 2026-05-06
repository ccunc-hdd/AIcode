<template>
  <div class="app-container kg-designer-wrapper">
    <!-- 顶部状态栏 -->
    <div class="kg-header-stat animate__animated animate__fadeInDown">
      <div class="stat-group">
        <div class="stat-item">
          <div class="label">当前活跃资产</div>
          <div class="value active-text">{{ selectedGraph?.graphName || '等待选择...' }}</div>
        </div>
        <div class="stat-divider"></div>
        <div class="stat-item">
          <div class="label">知识节点</div>
          <div class="value">{{ allNodes.length }} <span class="unit">个</span></div>
        </div>
        <div class="stat-item">
          <div class="label">关联资源</div>
          <div class="value">{{ graphStats.totalResources || 0 }} <span class="unit">份</span></div>
        </div>
        <div class="stat-item">
          <div class="label">挂载率</div>
          <div class="value">{{ (graphStats.mountRate * 100).toFixed(1) }} <span class="unit">%</span></div>
        </div>
      </div>
      
      <div class="header-actions">
        <div class="action-group glass-action-bar">
          <el-upload
            action=""
            :http-request="handleImportGraph"
            :show-file-list="false"
            accept=".txt,.csv,.xlsx,.xmind,.doc,.docx,.pdf"
          >
            <el-tooltip content="支持 PDF, Word, TXT, XMind, Excel 等格式的自动解析" placement="top">
              <el-button link icon="Upload">AI 智能提取</el-button>
            </el-tooltip>
          </el-upload>
          <div class="v-divider"></div>
          <el-button link icon="Download" @click="handleExportGraph">导出</el-button>
          <div class="v-divider"></div>
          <el-button link icon="User" @click="handleManageMembers">协作管理</el-button>
          <div class="v-divider"></div>
          <el-button link icon="Collection" @click="goToSquare" class="square-link-btn">图谱广场</el-button>
        </div>
        <el-button type="primary" size="large" icon="Plus" @click="handleAddGraph"
          class="premium-btn ml20">构建新图谱</el-button>
      </div>
    </div>

    <el-row :gutter="20" class="kg-main-content">
      <!-- 左侧：资产与关系 -->
      <el-col :span="6">
        <div class="glass-panel side-panel animate__animated animate__fadeInLeft">
          <div class="panel-section">
            <div class="section-header">
              <el-icon>
                <DataLine />
              </el-icon>
              <span>资产目录</span>
            </div>
            <div class="graph-search" style="padding: 10px;">
              <el-input v-model="graphQueryParams.graphName" placeholder="搜图谱..." size="small" clearable @keyup.enter="getGraphList" />
              <el-input v-model="graphQueryParams['params[nodeKeyword]']" placeholder="反查知识点..." size="small" clearable class="mt5" @keyup.enter="getGraphList" />
            </div>
            <div class="graph-scroll-area">
              <div v-for="item in graphList" :key="item.id"
                :class="['graph-card', selectedGraph?.id === item.id ? 'is-active' : '']"
                @click="handleGraphSelect(item)">
                <div class="card-glow"></div>
                <div class="card-content">
                  <el-icon class="folder-icon">
                    <FolderOpened v-if="selectedGraph?.id === item.id" />
                    <Folder v-else />
                  </el-icon>
                  <span class="name">{{ item.graphName }}</span>
                  <el-tag v-if="item.publishStatus === 1" type="success" size="small" effect="plain" class="status-tag">已发布</el-tag>
                  <el-dropdown trigger="click" @click.stop>
                    <el-icon class="more-btn">
                      <MoreFilled />
                    </el-icon>
                    <template #dropdown>
                      <el-dropdown-menu>
                        <el-dropdown-item icon="Edit" @click="handleEditGraph(item)">更名</el-dropdown-item>
                        <el-dropdown-item :icon="item.publishStatus === 1 ? 'CircleClose' : 'CircleCheck'"
                          @click="handlePublishGraph(item)">发布设置</el-dropdown-item>
                        <el-dropdown-item icon="CopyDocument" @click="handleCopyGraph(item)">复制图谱</el-dropdown-item>
                        <el-dropdown-item icon="Delete" @click="handleDeleteGraph(item)"
                          class="text-danger">移除</el-dropdown-item>
                      </el-dropdown-menu>
                    </template>
                  </el-dropdown>
                </div>
              </div>
              <el-empty v-if="!graphList.length" description="暂无图谱" :image-size="40" />
            </div>
          </div>

          <div class="panel-section mt24">
            <div class="section-header">
              <el-icon>
                <Share />
              </el-icon>
              <span>拓扑关系库</span>
              <el-button link type="primary" icon="Plus" @click="handleAddRelation"
                :disabled="!selectedGraph">新增</el-button>
            </div>
            <div class="rel-list">
              <div v-for="rel in relationList" :key="rel.id" class="rel-strip animate__animated animate__fadeIn">
                <div class="rel-flow">
                  <span class="node-tag">{{ getNodeName(rel.sourceNodeId) }}</span>
                  <div class="flow-arrow">
                    <span class="type-label">{{ rel.relationType }}</span>
                    <el-icon>
                      <Right />
                    </el-icon>
                  </div>
                  <span class="node-tag">{{ getNodeName(rel.targetNodeId) }}</span>
                </div>
                <el-popconfirm title="确定要解除这段逻辑关系吗？" @confirm="handleDeleteRelation(rel)">
                  <template #reference>
                    <el-icon class="del-icon" title="解除连接">
                      <Close />
                    </el-icon>
                  </template>
                </el-popconfirm>
              </div>
              <el-empty v-if="!relationList.length" description="未建立连接" :image-size="40" />
            </div>
          </div>
        </div>
      </el-col>

      <!-- 中间：核心结构矩阵 -->
      <el-col :span="10">
        <div class="glass-panel main-panel animate__animated animate__fadeIn">
          <div class="matrix-header">
            <div class="title-group">
              <div class="m-title">
                <el-icon><Menu /></el-icon>
                <span>知识结构矩阵</span>
              </div>
              <div class="m-subtitle" v-if="selectedGraph">{{ selectedGraph.graphName }}</div>
            </div>
            <div class="matrix-actions">
              <el-radio-group v-model="viewMode" size="small" class="view-switcher">
                <el-radio-button label="tree">树形视图</el-radio-button>
                <el-radio-button label="mindmap">导图模式</el-radio-button>
              </el-radio-group>
              <div class="ops-divider"></div>
              <el-select v-model="nodeFilterHasResource" size="small" style="width:100px" placeholder="资源状态" clearable @change="getNodes">
                <el-option label="已挂载" value="true" />
                <el-option label="未挂载" value="false" />
              </el-select>
              <div class="ops-divider"></div>
              <el-input v-model="filterText" placeholder="检索知识点..." prefix-icon="Search" class="compact-search" clearable />
            </div>
          </div>

          <div class="matrix-toolbar" v-if="selectedGraph">
            <div class="tool-group">
              <el-button type="primary" icon="Plus" size="small" @click="handleAddNode(null)">添加根节点</el-button>
              <el-button type="primary" plain icon="CopyDocument" size="small" @click="handleBatchAdd">批量新增</el-button>
            </div>
            <div class="tool-group">
              <el-button type="danger" plain icon="Delete" size="small" @click="handleBatchDelete">批量删除</el-button>
            </div>
          </div>

          <div class="tree-container">
            <el-tree v-show="viewMode === 'tree'" ref="treeRef" :data="nodeTree" :props="defaultProps" node-key="id"
              default-expand-all highlight-current :filter-node-method="filterNode" @node-click="handleNodeClick"
              show-checkbox :indent="32"
              class="studio-tree">
              <template #default="{ node, data }">
                <div class="custom-tree-node" :class="{'is-active': selectedNode?.id === data.id}">
                  <div class="node-content">
                    <span class="type-dot" :class="data.children?.length ? 'has-children' : 'is-leaf'"></span>
                    <span class="node-label">{{ node.label }}</span>
                    <el-tag v-if="data.resourceCount" size="small" class="node-res-count">{{ data.resourceCount }}</el-tag>
                  </div>
                  <div class="node-hover-actions">
                    <el-tooltip content="添加子项" placement="top">
                      <el-button link icon="Plus" @click.stop="handleAddNode(data)" />
                    </el-tooltip>
                    <el-button link icon="Edit" @click.stop="handleRenameNode(data)" />
                    <el-button link type="danger" icon="Delete" @click.stop="handleDeleteNode(data)" />
                  </div>
                </div>
              </template>
            </el-tree>
            <GraphMindMap v-if="viewMode === 'mindmap'" :data="nodeTree" @node-click="handleNodeClick"
              style="height: 100%; min-height: 400px;" />
            <div v-if="!selectedGraph" class="selection-placeholder">
              <el-icon class="huge-icon">
                <Pointer />
              </el-icon>
              <p>请从左侧资产目录选择一个图谱以开始编辑</p>
            </div>
          </div>
        </div>
      </el-col>

      <!-- 右侧：详情与 AI 工坊 -->
      <el-col :span="8">
        <div v-if="selectedNode" class="glass-panel detail-panel animate__animated animate__fadeInRight">
          <el-tabs v-model="activeDetailTab" class="studio-tabs">
            <el-tab-pane name="info">
              <template #label>节点画像</template>
              <el-scrollbar height="calc(100vh - 300px)">
                <div class="node-profile-container" style="padding-right: 12px; padding-bottom: 20px;">
                  <div class="profile-header">
                  <div class="p-title">
                    <span class="p-main">属性编辑</span>
                    <span class="p-sub">完善知识点元数据与深度解析</span>
                  </div>
                  <el-button link type="primary" icon="View" @click="previewOpen = true">预览最终效果</el-button>
                </div>

                <el-form label-position="top" class="compact-studio-form">
                  <div class="form-card">
                    <el-form-item label="核心概念名称">
                      <el-input v-model="selectedNode.nodeName" placeholder="输入知识点名称" class="premium-input" />
                    </el-form-item>
                    
                    <el-row :gutter="16">
                      <el-col :span="12">
                        <el-form-item label="认知维度">
                          <el-select v-model="selectedNode.cognitiveDimension" placeholder="级别" class="premium-select">
                            <el-option label="记忆" value="REMEMBER" />
                            <el-option label="理解" value="UNDERSTAND" />
                            <el-option label="应用" value="APPLY" />
                            <el-option label="分析" value="ANALYZE" />
                            <el-option label="评价" value="EVALUATE" />
                            <el-option label="创造" value="CREATE" />
                          </el-select>
                        </el-form-item>
                      </el-col>
                      <el-col :span="12">
                        <el-form-item label="类型架构">
                          <el-select v-model="selectedNode.nodeType" placeholder="类型" class="premium-select">
                            <el-option label="概念型" value="CONCEPT" />
                            <el-option label="事实型" value="FACT" />
                            <el-option label="程序型" value="PROCEDURE" />
                            <el-option label="元认知型" value="META" />
                          </el-select>
                        </el-form-item>
                      </el-col>
                    </el-row>

                    <el-form-item label="教学目标">
                      <el-input v-model="selectedNode.teachingGoal" type="textarea" :rows="2" placeholder="设定教学预期目标..." class="premium-input" />
                    </el-form-item>
                  </div>

                  <div class="form-card mt16 editor-card">
                    <div class="card-label">概念深度解析</div>
                    <div class="integrated-editor">
                      <Editor v-model="selectedNode.description" :min-height="300" :key="selectedNode.id" />
                    </div>
                  </div>

                  <el-button type="primary" block size="large" @click="handleUpdateNode"
                    class="premium-save-btn mt20">
                    <el-icon class="mr4"><CircleCheck /></el-icon> 更新画像数据
                  </el-button>
                </el-form>
              </div>
              </el-scrollbar>
            </el-tab-pane>

            <el-tab-pane name="resource">
              <template #label>关联资产 ({{ resourceList.length }})</template>
              <div class="resource-manager">
                <div class="res-actions">
                  <el-button type="primary" plain icon="Plus" size="small"
                    @click="handleAddResource">新增多媒体挂载</el-button>
                  
                  <div class="smart-mount-wrapper">
                    <el-select v-model="smartMountModule" placeholder="选择业务模块检索" size="small" style="width: 150px; margin-right: 8px;">
                      <el-option label="不限模块 (全库)" value="" />
                      <el-option label="课程资源" value="course_recording" />
                      <el-option label="项目资源" value="project_docs" />
                      <el-option label="公共题库" value="public_library" />
                      <el-option label="数字人素材" value="digital_human" />
                    </el-select>
                    <el-button type="success" plain icon="MagicStick" size="small"
                      @click="handleSmartMount">智能挂载匹配</el-button>
                  </div>
                </div>
                <el-scrollbar height="calc(100vh - 450px)">
                  <div class="res-list">
                    <div v-for="res in resourceList" :key="res.id" class="res-strip animate__animated animate__fadeIn">
                      <el-icon :class="res.resourceType">
                        <VideoPlay v-if="res.resourceType === 'VIDEO'" />
                        <Document v-else />
                      </el-icon>
                      <span class="name">{{ res.resourceName }}</span>
                      <div class="res-ops">
                        <el-icon class="view-icon" title="预览/播放" @click="handlePreviewResource(res)">
                          <VideoPlay v-if="res.resourceType === 'VIDEO'" />
                          <View v-else />
                        </el-icon>
                        <el-icon class="edit-icon" title="编辑" @click="handleEditResource(res)">
                          <Edit />
                        </el-icon>
                        <el-popconfirm title="确定要删除此挂载资源吗？" @confirm="handleDeleteResource(res)">
                          <template #reference>
                            <el-icon class="del-icon" title="删除">
                              <Delete />
                            </el-icon>
                          </template>
                        </el-popconfirm>
                      </div>
                    </div>
                  </div>
                </el-scrollbar>
              </div>
            </el-tab-pane>

            <el-tab-pane name="ai">
              <template #label>AI 智作中心</template>
              <div class="ai-hub">
                <div class="ai-header-fixed">
                  <div class="hub-header">
                    <span class="ai-spark"><el-icon>
                        <MagicStick />
                      </el-icon> 智能辅学助手</span>
                  </div>
                  <div class="ai-input-zone">
                    <el-input v-model="kgQuestion" placeholder="基于当前节点深度问答..." @keyup.enter="handleKgQa">
                      <template #append><el-button icon="Promotion" @click="handleKgQa" /></template>
                    </el-input>
                  </div>
                  <div class="ai-quick-tools">
                    <el-button round size="small" @click="handleAiAssist">生成教案</el-button>
                    <el-button round size="small" @click="handleGenerateExam">命题测试</el-button>
                    <el-button round size="small" @click="handleRegenerateQa" icon="Refresh">重试</el-button>
                    <el-button round size="small" @click="handleClearQa" icon="Delete">清空</el-button>
                  </div>
                </div>


                <div v-loading="qaLoading" element-loading-text="AI 正在深度解析中..." class="ai-loading-placeholder">
                  <div v-if="aiResult" class="ai-result-view animate__animated animate__fadeIn">
                    <div class="res-title">生成结果 <el-icon @click="copyText(aiResultText)">
                        <CopyDocument />
                      </el-icon></div>
                    <el-scrollbar class="result-content-scroll">
                      <div class="markdown-body" v-html="formattedAiResult"></div>
                    </el-scrollbar>
                  </div>
                </div>

              </div>
            </el-tab-pane>
          </el-tabs>
        </div>
        <div v-else class="glass-panel empty-detail animate__animated animate__fadeIn">
          <el-empty description="选中左侧节点以查看画像" :image-size="100" />
        </div>
      </el-col>
    </el-row>

    <!-- 弹窗部分保持精简 -->
    <el-dialog v-model="graphOpen" :title="graphForm.id ? '编辑资产' : '创建新图谱资产'" width="420px"
      custom-class="studio-dialog">
      <el-form :model="graphForm" label-position="top">
        <el-form-item label="图谱资产名称" required>
          <el-input v-model="graphForm.graphName" placeholder="例如：人教版高中物理必修一" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="graphOpen = false">取消</el-button>
        <el-button type="primary" @click="submitGraph">确认保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="nodeOpen" title="知识节点编辑" width="420px" custom-class="studio-dialog">
      <el-form :model="nodeForm" label-position="top">
        <el-form-item label="节点显示名称" required>
          <el-input v-model="nodeForm.nodeName" placeholder="输入节点名称" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="nodeOpen = false">取消</el-button>
        <el-button type="primary" @click="submitNode">保存节点</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="relationOpen" title="构建逻辑关系" width="480px" custom-class="studio-dialog">
      <el-form :model="relationForm" label-position="top">
        <div class="rel-form-row">
          <el-form-item label="起始节点" class="flex-1">
            <el-select v-model="relationForm.sourceNodeId" filterable placeholder="选择起点">
              <el-option v-for="n in allNodes" :key="n.id" :label="n.nodeName" :value="n.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="逻辑谓词" class="flex-1">
            <el-select v-model="relationForm.relationType" placeholder="选择或输入" filterable allow-create
              default-first-option>
              <el-option label="包含" value="包含" />
              <el-option label="属于" value="属于" />
              <el-option label="先修" value="先修" />
              <el-option label="衍生" value="衍生" />
              <el-option label="关联" value="关联" />
              <el-option label="实现" value="实现" />
            </el-select>
          </el-form-item>
          <el-form-item label="目标节点" class="flex-1">
            <el-select v-model="relationForm.targetNodeId" filterable placeholder="选择终点">
              <el-option v-for="n in allNodes" :key="n.id" :label="n.nodeName" :value="n.id" />
            </el-select>
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="relationOpen = false">取消</el-button>
        <el-button type="primary" @click="submitRelation">建立连接</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="resourceOpen" title="多媒体资源挂载" width="480px" custom-class="studio-dialog">
      <el-form :model="resourceForm" label-position="top">
        <el-form-item label="资源类型架构">
          <el-radio-group v-model="resourceForm.resourceType">
            <el-radio-button label="VIDEO">视频</el-radio-button>
            <el-radio-button label="DOC">教学文档</el-radio-button>
            <el-radio-button label="ACTIVITY">学习任务/活动</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="资源标题"><el-input v-model="resourceForm.resourceName"
            placeholder="输入资源显示名称" /></el-form-item>
        <el-form-item label="外部引用链接 (URL)"><el-input v-model="resourceForm.resourceUrl"
            placeholder="https://" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="resourceOpen = false">取消</el-button>
        <el-button type="primary" @click="submitResource">完成挂载</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="batchAddOpen" title="批量新增知识节点" width="480px" custom-class="studio-dialog">
      <el-form :model="batchAddForm" label-position="top">
        <el-form-item label="挂载父节点">
          <el-input :model-value="selectedNode ? selectedNode.nodeName : '根节点 (图谱最高层级)'" disabled />
        </el-form-item>
        <el-form-item label="批量节点名称（每行一个）" required>
          <el-input type="textarea" v-model="batchAddForm.textContent" :rows="8" placeholder="请输入节点名称，回车换行&#10;物理基础&#10;力学原理&#10;电磁学" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="batchAddOpen = false">取消</el-button>
        <el-button type="primary" @click="submitBatchAdd">确认批量新增</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="previewOpen" title="知识点解析预览" width="800px" custom-class="studio-dialog">
      <div class="preview-container glass-panel">
        <div class="preview-header">
          <h2>{{ selectedNode?.nodeName }}</h2>
          <div class="preview-tags">
            <el-tag v-if="selectedNode?.cognitiveDimension" size="small">{{ selectedNode.cognitiveDimension }}</el-tag>
            <el-tag v-if="selectedNode?.nodeType" type="info" size="small" class="ml10">{{ selectedNode.nodeType }}</el-tag>
          </div>
        </div>
        <el-divider />
        <div class="rich-content" v-html="selectedNode?.description"></div>
      </div>
    </el-dialog>

    <!-- 智能挂载确认弹窗 -->
    <el-dialog v-model="smartMountOpen" title="AI 智能资源匹配结果" width="900px" custom-class="studio-dialog">
      <div class="smart-mount-container">
        <div class="tip-banner">
          <el-icon><InfoFilled /></el-icon>
          <span>AI 已为您自动匹配到以下课堂实录与课件，请确认挂载并设置认知要求。</span>
        </div>
        
        <el-table ref="mountTableRef" :data="smartMountList" style="width: 100%" class="mount-table">
          <el-table-column type="selection" width="55" />
          <el-table-column label="知识点" prop="nodeName" width="150" />
          <el-table-column label="匹配资源" prop="resourceName">
            <template #default="{row}">
              <div class="res-item">
                <el-icon><VideoPlay v-if="row.resourceType === 'VIDEO'" /><Document v-else /></el-icon>
                <span>{{ row.resourceName }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="匹配度" width="100">
            <template #default="{row}">
              <el-progress :percentage="row.matchScore * 100" :stroke-width="4" :show-text="false" />
              <span class="score-text">{{ (row.matchScore * 100).toFixed(0) }}%</span>
            </template>
          </el-table-column>
          <el-table-column label="认知要求设定" width="200">
            <template #default="{row}">
              <el-select v-model="row.cognitiveDimension" size="small" placeholder="选择认知维度">
                <el-option label="记忆" value="REMEMBER" />
                <el-option label="理解" value="UNDERSTAND" />
                <el-option label="应用" value="APPLY" />
                <el-option label="分析" value="ANALYZE" />
                <el-option label="评价" value="EVALUATE" />
                <el-option label="创造" value="CREATE" />
              </el-select>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <template #footer>
        <div class="dialog-footer" style="display: flex; justify-content: space-between; align-items: center;">
          <div class="batch-ops">
            <el-dropdown trigger="click" @command="handleBatchCognitive">
              <el-button size="small">批量设置认知要求<el-icon class="el-icon--right"><ArrowDown /></el-icon></el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="REMEMBER">记忆</el-dropdown-item>
                  <el-dropdown-item command="UNDERSTAND">理解</el-dropdown-item>
                  <el-dropdown-item command="APPLY">应用</el-dropdown-item>
                  <el-dropdown-item command="ANALYZE">分析</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
          <div>
            <el-button @click="smartMountOpen = false">取消</el-button>
            <el-button type="primary" @click="submitSmartMount" :loading="mountLoading">确认挂载并更新画像</el-button>
          </div>
        </div>
      </template>
    </el-dialog>

    <!-- 视频播放弹窗 -->
    <el-dialog v-model="videoPlayerOpen" :title="currentResource?.resourceName" width="800px" custom-class="video-dialog" destroy-on-close>
      <div class="video-player-wrapper" style="text-align: center;">
        <video controls autoplay class="main-video" style="max-width: 100%; border-radius: 8px;" :src="currentResource?.resourceUrl"></video>
      </div>
    </el-dialog>

    <!-- 发布设置弹窗 -->
    <el-dialog v-model="publishOpen" title="图谱发布设置" width="400px" custom-class="studio-dialog">
      <el-form :model="publishForm" label-position="top">
        <el-form-item label="发布状态">
          <el-radio-group v-model="publishForm.publishStatus">
            <el-radio :label="1">正式发布</el-radio>
            <el-radio :label="0">草稿状态</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="可见性范围">
          <el-select v-model="publishForm.visibility" placeholder="请选择可见性" style="width: 100%">
            <el-option label="私有 (仅限创建者和协作成员)" :value="1" />
            <el-option label="单位内 (所属部门教员可见)" :value="2" />
            <el-option label="完全公开 (所有人可见)" :value="3" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="publishOpen = false">取消</el-button>
        <el-button type="primary" @click="submitPublish">保存设置</el-button>
      </template>
    </el-dialog>

    <!-- 协作管理弹窗 -->
    <el-dialog v-model="memberOpen" title="共建协作管理" width="600px" custom-class="studio-dialog">
      <div class="member-manager-view">
        <div class="member-actions mb20">
          <el-button type="primary" icon="Plus" @click="handleAddMember">添加教员</el-button>
        </div>
        <el-table :data="memberList" border stripe>
          <el-table-column prop="userName" label="教员姓名" />
          <el-table-column prop="role" label="角色">
            <template #default="{row}">
              <el-tag :type="row.role === 'ADMIN' ? 'danger' : 'info'">{{ row.role === 'ADMIN' ? '管理员' : '编辑者' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="100">
            <template #default="{row}">
              <el-button link type="danger" @click="handleRemoveMember(row)">移除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-dialog>

    <!-- 用户选择弹窗 -->
    <el-dialog v-model="userSelectOpen" title="选择教员" width="700px" custom-class="studio-dialog" append-to-body>
      <div class="user-select-container">
        <el-form :inline="true" :model="userQueryParams" class="mb10">
          <el-form-item label="用户姓名">
            <el-input v-model="userQueryParams.nickName" placeholder="请输入姓名" clearable style="width: 200px" @keyup.enter="getUserList" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="Search" @click="getUserList">搜索</el-button>
          </el-form-item>
        </el-form>
        
        <el-table 
          ref="userTableRef"
          :data="userList" 
          v-loading="userLoading" 
          border 
          height="350px" 
          row-key="id"
          @selection-change="handleUserSelectionChange"
        >
          <el-table-column type="selection" width="55" :reserve-selection="true" />
          <el-table-column prop="userName" label="账号" width="120" />
          <el-table-column prop="nickName" label="姓名" width="120" />
          <el-table-column prop="dept.deptName" label="部门" />
        </el-table>
        <div class="pagination-container" style="padding-top: 15px; display: flex; justify-content: flex-end;">
          <el-pagination
            v-show="userTotal > 0"
            :total="userTotal"
            layout="prev, pager, next"
            v-model:current-page="userQueryParams.pageNum"
            v-model:page-size="userQueryParams.pageSize"
            @current-change="getUserList"
          />
        </div>
      </div>
      <template #footer>
        <el-button @click="userSelectOpen = false">取消</el-button>
        <el-button type="primary" @click="submitBatchAddMembers" :loading="batchLoading">确认添加 ({{ selectedUsers.length }})</el-button>
      </template>
    </el-dialog>

  </div>
</template>

<script setup>
import { ref, watch, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  DataLine, Folder, FolderOpened, MoreFilled, Share, Plus, Search,
  FolderChecked, Delete, MagicStick, VideoPlay, Document, Promotion,
  Edit, Close, Right, Pointer, CopyDocument, List, User, Upload, Download, CircleCheck, CircleClose, View, InfoFilled, ArrowDown
} from '@element-plus/icons-vue'
import request from '@/utils/request'
import { marked } from 'marked'
import GraphMindMap from './GraphMindMap.vue'
import Editor from "@/components/Editor"

const router = useRouter();

// 状态定义
const viewMode = ref('tree');
const graphList = ref([]); const selectedGraph = ref(null); const allNodes = ref([]); const nodeTree = ref([]); const relationList = ref([]); const resourceList = ref([]);
const selectedNode = ref(null); const aiResult = ref(""); const kgQuestion = ref(""); const filterText = ref(""); const activeDetailTab = ref("info");
const batchAddOpen = ref(false); const batchAddForm = ref({ textContent: '', parentId: null });
const loading = ref(false); const qaLoading = ref(false); const treeRef = ref(null);

const graphStats = ref({ totalNodes: 0, totalResources: 0, mountRate: 0 });
const graphQueryParams = ref({ graphName: '', 'params[nodeKeyword]': '' });
const nodeFilterHasResource = ref('');

const graphOpen = ref(false); const graphForm = ref({ id: null, graphName: "" });
const smartMountOpen = ref(false); const smartMountList = ref([]); const mountLoading = ref(false); const mountTableRef = ref(null);
const videoPlayerOpen = ref(false); const currentResource = ref(null);
const nodeOpen = ref(false); const nodeForm = ref({ id: null, nodeName: "", parentId: null, graphId: null });
const relationOpen = ref(false); const relationForm = ref({ sourceNodeId: null, targetNodeId: null, relationType: "", graphId: null });
const resourceOpen = ref(false); const resourceForm = ref({ nodeId: null, resourceType: "VIDEO", resourceName: "", resourceUrl: "" });
const smartMountModule = ref("");
const previewOpen = ref(false);

const publishOpen = ref(false);
const publishForm = ref({ id: null, publishStatus: 1, visibility: 1 });
const memberOpen = ref(false);
const memberList = ref([]);
const userSelectOpen = ref(false);
const userList = ref([]);
const userTotal = ref(0);
const userLoading = ref(false);
const userTableRef = ref(null);
const selectedUsers = ref([]);
const batchLoading = ref(false);
const userQueryParams = ref({
  pageNum: 1,
  pageSize: 10,
  nickName: undefined,
  status: '0'
});

const defaultProps = { children: 'children', label: 'nodeName' }

const totalResourceCount = computed(() => allNodes.value.reduce((acc, curr) => acc + (curr.resourceCount || 0), 0))
const formattedAiResult = computed(() => {
  if (!aiResult.value) return "";
  let rawContent = typeof aiResult.value === 'string' ? aiResult.value : (aiResult.value.data || JSON.stringify(aiResult.value));

  // 1. 尝试解析 JSON 
  let dataObj = null;
  if (typeof rawContent === 'string' && (rawContent.trim().startsWith('{') || rawContent.trim().startsWith('['))) {
    try { dataObj = JSON.parse(rawContent.trim()); } catch (e) { /* ignore */ }
  }

  // 2. 如果是业务消息对象 (含有 msg)
  if (dataObj && !Array.isArray(dataObj) && dataObj.msg) {
    return marked.parse(String(dataObj.msg));
  }

  // 3. 如果是题目集对象 (数组格式，用于命题测试)
  if (Array.isArray(dataObj)) {
    let html = '<div class="quiz-container">';
    dataObj.forEach((item, index) => {
      html += `
        <div class="quiz-card animate__animated animate__fadeInUp" style="animation-delay: ${index * 0.1}s">
          <div class="quiz-header">
            <span class="quiz-num">Q${index + 1}</span>
            <span class="quiz-question">${item.question || '未命题'}</span>
          </div>
          <div class="quiz-options">
            ${(item.options || []).map(opt => `<div class="quiz-opt">${opt}</div>`).join('')}
          </div>
          <div class="quiz-footer">
            <div class="quiz-ans">正确答案：<span class="ans-val">${item.answer || '-'}</span></div>
            <div class="quiz-ana"><b>解析：</b>${item.analysis || '暂无解析'}</div>
          </div>
        </div>
      `;
    });
    html += '</div>';
    return html;
  }

  // 4. 普通 Markdown 渲染
  return marked.parse(String(rawContent));
})

// 提取纯文本用于复制
const aiResultText = computed(() => {
  if (!aiResult.value) return "";
  let rawContent = typeof aiResult.value === 'string' ? aiResult.value : (aiResult.value.data || JSON.stringify(aiResult.value));

  let dataObj = null;
  if (typeof rawContent === 'string' && (rawContent.trim().startsWith('{') || rawContent.trim().startsWith('['))) {
    try { dataObj = JSON.parse(rawContent.trim()); } catch (e) { }
  }

  if (dataObj && !Array.isArray(dataObj) && dataObj.msg) return dataObj.msg;
  if (Array.isArray(dataObj)) {
    return dataObj.map((item, i) => `Q${i + 1}: ${item.question}\n选项: ${item.options?.join(', ')}\n答案: ${item.answer}\n解析: ${item.analysis}`).join('\n\n');
  }
  return String(rawContent);
})

watch(filterText, (val) => treeRef.value?.filter(val))

// 图谱管理
function getGraphList() {
  request.get('/ai/kg/graph/list', { params: graphQueryParams.value }).then(res => {
    graphList.value = res.rows || []
    if (graphList.value.length > 0 && !selectedGraph.value) handleGraphSelect(graphList.value[0])
  })
}
function handleAddGraph() { graphForm.value = { id: null, graphName: "" }; graphOpen.value = true; }
function handleEditGraph(item) { graphForm.value = { ...item }; graphOpen.value = true; }
function submitGraph() {
  const req = graphForm.value.id ? request.put('/ai/kg/graph', graphForm.value) : request.post('/ai/kg/graph', graphForm.value);
  req.then(() => { ElMessage.success("资产已更新"); graphOpen.value = false; getGraphList(); })
}
function handleDeleteGraph(item) {
  ElMessageBox.confirm('移除该资产将同步清理所有节点与关系。确定继续？', '警告', { type: 'warning' }).then(() => {
    request.delete(`/ai/kg/graph/${item.id}`).then(() => { ElMessage.success("已移除"); if (selectedGraph.value?.id === item.id) selectedGraph.value = null; getGraphList(); })
  })
}

// 节点管理
function handleGraphSelect(row) { selectedGraph.value = row; getNodes(); getRelations(); getStats(); }
function getStats() {
  if (!selectedGraph.value) return;
  request.get('/ai/kg/graph/' + selectedGraph.value.id + '/stats').then(res => {
    graphStats.value = res.data;
  })
}
function getNodes() {
  if (!selectedGraph.value) return
  request.get('/ai/kg/node/list', { params: { graphId: selectedGraph.value.id, 'params[hasResource]': nodeFilterHasResource.value } }).then(res => {
    const rows = res.rows || []; allNodes.value = rows; nodeTree.value = handleTree(rows, "id");
  })
}
function handleAddNode(parent) {
  if (!selectedGraph.value) { return ElMessage.warning("请先从左侧选择一个图谱资产") }
  nodeForm.value = { id: null, nodeName: "", parentId: parent ? parent.id : 0, graphId: selectedGraph.value.id };
  nodeOpen.value = true;
}
function submitNode() {
  const req = nodeForm.value.id ? request.put('/ai/kg/node', nodeForm.value) : request.post('/ai/kg/node', nodeForm.value);
  req.then(() => { ElMessage.success("节点已保存"); nodeOpen.value = false; getNodes(); })
}
function handleNodeClick(data) { selectedNode.value = { ...data }; getResources(data.id); }
function handleUpdateNode() {
  request.put('/ai/kg/node', selectedNode.value).then(() => { ElMessage.success("画像已更新"); getNodes(); })
}
function handleDeleteNode(data) {
  ElMessageBox.confirm('确定移除该知识点及其子节点吗？').then(() => {
    request.delete(`/ai/kg/node/${data.id}`).then(() => { ElMessage.success("已移除"); getNodes(); if (selectedNode.value?.id === data.id) selectedNode.value = null; })
  })
}
function handleRenameNode(data) {
  ElMessageBox.prompt('请输入新的节点名称', '重命名节点', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    inputPattern: /\S+/,
    inputErrorMessage: '名称不能为空',
    inputValue: data.nodeName
  }).then(({ value }) => {
    request.put('/ai/kg/node', { ...data, nodeName: value }).then(() => {
      ElMessage.success("节点已更名");
      getNodes();
      if (selectedNode.value?.id === data.id) selectedNode.value.nodeName = value;
    })
  }).catch(() => { })
}

// 批量删除节点
function handleBatchDelete() {
  if (!treeRef.value) return;
  const checkedNodes = treeRef.value.getCheckedNodes();
  if (checkedNodes.length === 0) {
    return ElMessage.warning("请先在树形结构中勾选要删除的节点");
  }
  const ids = checkedNodes.map(node => node.id).join(',');
  ElMessageBox.confirm(`确定要移除选中的 ${checkedNodes.length} 个知识点及其关联子节点吗？`, '警告', { type: 'warning' }).then(() => {
    request.delete(`/ai/kg/node/${ids}`).then(() => { 
      ElMessage.success("批量移除成功"); 
      getNodes(); 
    });
  });
}

// 批量新增状态
function handleBatchAdd() {
  if (!selectedGraph.value) return ElMessage.warning("请先选择图谱资产");
  batchAddForm.value = { textContent: '', parentId: selectedNode.value ? selectedNode.value.id : 0 };
  batchAddOpen.value = true;
}

function submitBatchAdd() {
  if (!batchAddForm.value.textContent.trim()) return ElMessage.warning("请输入节点名称");
  const nodes = batchAddForm.value.textContent.split('\n').filter(s => s.trim());
  let requests = nodes.map(name => {
    return request.post('/ai/kg/node', {
      graphId: selectedGraph.value.id,
      parentId: batchAddForm.value.parentId,
      nodeName: name.trim()
    });
  });
  Promise.all(requests).then(() => {
    ElMessage.success(`成功批量新增 ${nodes.length} 个知识点`);
    batchAddOpen.value = false;
    getNodes();
  });
}

// 关系管理
function getRelations() { if (!selectedGraph.value) return; request.get('/ai/kg/relation/list', { params: { graphId: selectedGraph.value.id } }).then(res => { relationList.value = res.rows || [] }) }
function handleAddRelation() {
  if (!selectedGraph.value) return;
  if (allNodes.value.length < 2) {
    return ElMessage.warning("构建关系前，请先在矩阵中至少创建 2 个知识节点");
  }
  relationForm.value = { sourceNodeId: null, targetNodeId: null, relationType: "", graphId: selectedGraph.value.id };
  relationOpen.value = true;
}
function submitRelation() { request.post('/ai/kg/relation', relationForm.value).then(() => { ElMessage.success("逻辑连接已建立"); relationOpen.value = false; getRelations(); }) }
function handleDeleteRelation(rel) { request.delete(`/ai/kg/relation/${rel.id}`).then(() => { ElMessage.success("连接已解除"); getRelations(); }) }

// 辅助工具
function getNodeName(id) {
  const node = allNodes.value.find(n => n.id === id);
  return node ? node.nodeName : '未知节点';
}

// 资源管理
function getResources(nodeId) { request.get(`/ai/kg/node/resource/list/${nodeId}`).then(res => { resourceList.value = res.data || [] }) }
function handleAddResource() { resourceForm.value = { nodeId: selectedNode.value.id, resourceType: "VIDEO", resourceName: "", resourceUrl: "" }; resourceOpen.value = true; }
function handleEditResource(res) { resourceForm.value = { ...res }; resourceOpen.value = true; }
function submitResource() {
  const method = resourceForm.value.id ? 'put' : 'post';
  request[method]('/ai/kg/node/resource', resourceForm.value).then(() => {
    ElMessage.success(resourceForm.value.id ? "资源已更新" : "资源挂载成功");
    resourceOpen.value = false;
    getResources(selectedNode.value.id);
    getNodes();
  })
}
function handleDeleteResource(res) { request.delete(`/ai/kg/node/resource/${res.id}`).then(() => { ElMessage.success("资源已移除"); getResources(selectedNode.value.id); getNodes(); }) }

// 智能挂载与预览
function handlePreviewResource(res) {
  if (res.resourceType === 'VIDEO') {
    currentResource.value = res;
    videoPlayerOpen.value = true;
  } else {
    window.open(res.resourceUrl, '_blank');
  }
}

function handleSmartMount() {
  if (!selectedNode.value) {
    ElMessage.warning("请先在左侧选择知识节点");
    return;
  }
  const params = smartMountModule.value ? { moduleName: smartMountModule.value } : {};
  request.post(`/ai/kg/node/resource/smart-mount`, { graphId: selectedGraph.value.id, ...params }).then(res => {
    smartMountList.value = res.data || [];
    smartMountOpen.value = true;
  });
}

function handleBatchCognitive(command) {
  const selectedRows = mountTableRef.value.getSelectionRows();
  if (selectedRows.length === 0) return ElMessage.warning("请在表格中勾选要批量设置的项");
  selectedRows.forEach(row => {
    row.cognitiveDimension = command;
  });
}

function submitSmartMount() {
  const selectedRows = mountTableRef.value.getSelectionRows();
  if (selectedRows.length === 0) return ElMessage.warning("请勾选要挂载的资源");
  mountLoading.value = true;
  request.post('/ai/kg/node/resource/confirm-mount', selectedRows).then(() => {
    ElMessage.success("智能挂载完成");
    smartMountOpen.value = false;
    mountLoading.value = false;
    if (selectedNode.value) getResources(selectedNode.value.id);
    getNodes();
  }).catch(() => { mountLoading.value = false; });
}

// AI 增强
function handleKgQa() { if (!kgQuestion.value.trim() || !selectedGraph.value) return; qaLoading.value = true; request.post('/ai/kg/qa', { graphId: selectedGraph.value.id, question: kgQuestion.value }).then(res => { aiResult.value = res.data || res; qaLoading.value = false; }) }
function handleClearQa() {
  aiResult.value = "";
  kgQuestion.value = "";
}

function handleRegenerateQa() {
  if (kgQuestion.value) handleKgQa();
}

function handleGenerateExam() { if (!selectedNode.value) return; qaLoading.value = true; request.post('/ai/kg/questions/generate', { nodeId: selectedNode.value.id, count: 5 }).then(res => { aiResult.value = res.data || res; qaLoading.value = false; ElMessage.success("习题生成成功"); activeDetailTab.value = "ai"; }) }
function handleAiAssist() { if (!selectedNode.value) return; qaLoading.value = true; request.get(`/ai/assist/lesson-plan/${selectedNode.value.id}`).then(res => { aiResult.value = res.data || res; qaLoading.value = false; activeDetailTab.value = "ai"; }) }

// 顶栏额外操作绑定
function handleImportGraph(options) {
  if (!selectedGraph.value) {
    ElMessage.warning("请先从左侧选择一个图谱资产，或创建一个新图谱");
    return;
  }
  const formData = new FormData();
  formData.append('file', options.file);
  const loading = ElMessage({
    message: 'AI 正在解析提取文件中，请耐心等待...',
    type: 'info',
    duration: 0
  });
  
  request.post(`/ai/kg/graph/${selectedGraph.value.id}/imports`, formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
    timeout: 60000 // 增加超时时间以等待大模型响应
  }).then(res => {
    loading.close();
    ElMessage.success(res.msg || "解析并提取成功");
    getNodes(); // 刷新节点列表
  }).catch(() => {
    loading.close();
  });
}
function handleExportGraph() {
  if (!selectedGraph.value) return ElMessage.warning("请选择要导出的图谱资产");
  request.get(`/ai/kg/graph/${selectedGraph.value.id}/export`, { responseType: 'blob' }).then((res) => {
    const url = window.URL.createObjectURL(new Blob([res]));
    const link = document.createElement('a');
    link.href = url;
    link.setAttribute('download', `图谱知识点_${new Date().getTime()}.xlsx`);
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
  }).catch(() => {
    ElMessage.error("导出失败，请联系管理员");
  })
}
function handleManageMembers() {
  if (!selectedGraph.value) return ElMessage.warning("请先从左侧选择一个图谱资产");
  request.get(`/ai/kg/graph/${selectedGraph.value.id}/members`).then(res => {
    memberList.value = res.data || [];
    memberOpen.value = true;
  });
}
function handleAddMember() {
  userSelectOpen.value = true;
  selectedUsers.value = [];
  if (userTableRef.value) userTableRef.value.clearSelection();
  getUserList();
}

function getUserList() {
  userLoading.value = true;
  request.get('/system/user/list', { params: userQueryParams.value }).then(res => {
    userList.value = res.rows;
    userTotal.value = res.total;
    userLoading.value = false;
  });
}

function handleUserSelectionChange(selection) {
  selectedUsers.value = selection;
}

function submitBatchAddMembers() {
  if (selectedUsers.value.length === 0) return ElMessage.warning("请至少选择一位教员");
  batchLoading.value = true;
  
  const promises = selectedUsers.value.map(user => {
    return request.post('/ai/kg/graph/member', {
      graphId: selectedGraph.value.id,
      userId: user.id,
      userName: user.nickName || user.userName,
      role: 'EDITOR'
    });
  });

  Promise.all(promises).then(() => {
    ElMessage.success(`成功添加 ${selectedUsers.value.length} 位协作教员`);
    userSelectOpen.value = false;
    batchLoading.value = false;
    handleManageMembers();
  }).catch(() => {
    batchLoading.value = false;
  });
}
function handleRemoveMember(row) {
  ElMessageBox.confirm(`确定要移除协作者 ${row.userName} 吗？`).then(() => {
    request.delete(`/ai/kg/graph/member/${row.id}`).then(() => {
      ElMessage.success("成员已移除");
      handleManageMembers();
    });
  });
}

function handlePublishGraph(item) {
  publishForm.value = { 
    id: item.id, 
    publishStatus: item.publishStatus || 0, 
    visibility: item.visibility || 1 
  };
  publishOpen.value = true;
}
function submitPublish() {
  request.put('/ai/kg/graph', publishForm.value).then(() => {
    ElMessage.success("发布设置已保存");
    publishOpen.value = false;
    getGraphList();
  });
}


function handleCopyGraph(item) {
  ElMessageBox.prompt('请输入新图谱资产名称', '复制图谱', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    inputPattern: /\S+/,
    inputErrorMessage: '名称不能为空',
    inputValue: `${item.graphName}_副本`
  }).then(({ value }) => {
    request.post(`/ai/kg/graph/${item.id}/copy`, { graphName: value }).then(res => {
      ElMessage.success(res.msg || "图谱复制成功");
      getGraphList();
    });
  });
}

function handleTree(data, id, parentId = "parentId", children = "children") {
  let config = { id, parentId, children }; var childrenListMap = {}; var nodeIds = {}; var tree = [];
  for (let d of data) { let pId = d[config.parentId]; if (childrenListMap[pId] == null) { childrenListMap[pId] = []; } nodeIds[d[config.id]] = d; childrenListMap[pId].push(d); }
  for (let d of data) { let pId = d[config.parentId]; if (nodeIds[pId] == null) { tree.push(d); } }
  for (let t of tree) { adaptToChildrenList(t); }
  function adaptToChildrenList(o) { if (childrenListMap[o[config.id]] !== null) { o[config.children] = childrenListMap[o[config.id]]; } if (o[config.children]) { for (let c of o[config.children]) { adaptToChildrenList(c); } } }
  return tree;
}
function copyText(text) { navigator.clipboard.writeText(text).then(() => ElMessage.success("已复制到剪贴板")) }
function filterNode(value, data) { if (!value) return true; return data.nodeName.includes(value) }
function goToSquare() {
  router.push('/thirdParty/kgSquare');
}

onMounted(() => { getGraphList() })
</script>

<style scoped>
/* 核心容器 - 柔和背景与网格装饰 */
.kg-designer-wrapper {
  background: radial-gradient(circle at top right, #f8fafc, #f1f5f9);
  min-height: calc(100vh - 84px);
  padding: 24px;
  color: #1e293b;
  font-family: 'Inter', 'PingFang SC', sans-serif;
  position: relative;
  overflow-x: hidden;
}

/* 隐藏所有滚动条但保持滚动功能 */
:deep(*)::-webkit-scrollbar {
  display: none;
}

:deep(*) {
  -ms-overflow-style: none;
  scrollbar-width: none;
}

.kg-designer-wrapper::before {
  content: '';
  position: absolute;
  inset: 0;
  background-image: radial-gradient(#e2e8f0 1px, transparent 1px);
  background-size: 24px 24px;
  opacity: 0.5;
  pointer-events: none;
}

/* 顶部状态栏 - 悬浮玻璃感 */
.kg-header-stat {
  display: flex;
  gap: 48px;
  padding: 24px 40px;
  background: rgba(255, 255, 255, 0.8);
  backdrop-filter: blur(12px);
  border-radius: 24px;
  border: 1px solid rgba(255, 255, 255, 0.5);
  box-shadow: 0 10px 25px -5px rgba(0, 0, 0, 0.05);
  margin-bottom: 24px;
  align-items: center;
  position: relative;
  z-index: 10;
  white-space: nowrap;
  overflow: hidden;
}

.stat-group {
  display: flex;
  align-items: center;
  gap: 32px;
}

.stat-divider {
  width: 1px;
  height: 32px;
  background: linear-gradient(to bottom, transparent, rgba(0,0,0,0.1), transparent);
}

.stat-item .label {
  font-size: 10px;
  font-weight: 800;
  color: #94a3b8;
  text-transform: uppercase;
  letter-spacing: 0.1em;
  margin-bottom: 4px;
}

.stat-item .value {
  font-size: 20px;
  font-weight: 900;
  color: #0f172a;
  line-height: 1.2;
}

.stat-item .active-text {
  background: linear-gradient(135deg, #2563eb, #3b82f6);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}

.stat-item .unit {
  font-size: 12px;
  color: #94a3b8;
  font-weight: 600;
  margin-left: 2px;
}

.header-actions {
  margin-left: auto;
  display: flex;
  align-items: center;
}

.glass-action-bar {
  background: rgba(255, 255, 255, 0.5);
  border: 1px solid rgba(0,0,0,0.05);
  padding: 6px 16px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.v-divider {
  width: 1px;
  height: 14px;
  background: rgba(0,0,0,0.1);
  margin: 0 4px;
}

.square-link-btn {
  color: #3b82f6 !important;
  font-weight: 700;
}

.premium-btn {
  border-radius: 14px;
  font-weight: 700;
  padding: 12px 24px;
  background: linear-gradient(135deg, #2563eb, #3b82f6);
  border: none;
  box-shadow: 0 8px 16px -4px rgba(37, 99, 235, 0.4);
  transition: all 0.3s;
}

.premium-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 12px 20px -4px rgba(37, 99, 235, 0.5);
}

/* 通用玻璃面板 */
.glass-panel {
  background: rgba(255, 255, 255, 0.7);
  backdrop-filter: blur(10px);
  border-radius: 24px;
  border: 1px solid rgba(255, 255, 255, 0.6);
  box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.02), 0 2px 4px -1px rgba(0, 0, 0, 0.02);
  overflow: hidden;
  display: flex;
  flex-direction: column;
  transition: all 0.3s ease;
}

/* 左侧面板优化 */
.side-panel {
  padding: 24px;
  height: calc(100vh - 220px);
}

.section-header {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 15px;
  font-weight: 800;
  color: #334155;
  margin-bottom: 20px;
}

.section-header .el-icon {
  color: #3b82f6;
}

.graph-scroll-area {
  flex: 1;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 4px 12px 12px 4px;
}

.graph-card {
  position: relative;
  padding: 16px;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.5);
  border: 1px solid #f1f5f9;
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.graph-card:hover {
  background: #fff;
  border-color: #3b82f6;
  transform: scale(1.02);
  box-shadow: 0 10px 20px rgba(59, 130, 246, 0.08);
}

.graph-card.is-active {
  background: #eff6ff;
  border-color: #3b82f6;
  box-shadow: 0 4px 15px rgba(59, 130, 246, 0.1);
}

.card-content {
  display: flex;
  align-items: center;
  gap: 14px;
  position: relative;
  z-index: 2;
}

.folder-icon {
  font-size: 20px;
  color: #3b82f6;
}

.name {
  font-size: 14px;
  font-weight: 700;
  color: #1e293b;
  flex: 1;
}

.status-tag {
  margin-left: 8px;
  font-weight: 800;
  border-radius: 6px;
  font-size: 10px;
  height: 20px;
  line-height: 18px;
}

.rel-list {
  padding: 4px;
}

.rel-strip {
  background: rgba(255, 255, 255, 0.6);
  border-radius: 14px;
  padding: 14px 16px;
  margin-bottom: 12px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  transition: all 0.3s;
  border: 1px solid #f1f5f9;
}

.rel-strip:hover {
  background: #fff;
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.05);
}

.rel-flow {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: 1;
  white-space: nowrap;
  overflow: hidden;
}

.node-tag {
  background: #f1f5f9;
  color: #475569;
  padding: 4px 10px;
  border-radius: 8px;
  font-size: 12px;
  font-weight: 700;
  max-width: 90px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.flow-arrow {
  display: flex;
  flex-direction: column;
  align-items: center;
  min-width: 50px;
}

.type-label {
  font-size: 10px;
  color: #94a3b8;
  font-weight: 800;
  margin-bottom: -2px;
}

.del-icon {
  cursor: pointer;
  color: #94a3b8;
  font-size: 18px;
  transition: all 0.2s;
  padding: 4px;
}

.del-icon:hover {
  color: #ef4444;
  transform: rotate(90deg);
}

.tree-container {
  flex: 1;
  overflow-y: auto;
  padding: 8px 16px;
}

.matrix-header {
  padding: 20px 24px;
  border-bottom: 1px solid rgba(0, 0, 0, 0.05);
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: rgba(255, 255, 255, 0.3);
}

.matrix-actions {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-wrap: nowrap;
}

.view-switcher {
  display: flex;
  flex-wrap: nowrap;
  white-space: nowrap;
}

.view-switcher :deep(.el-radio-button__inner) {
  background: rgba(255, 255, 255, 0.5);
  border: 1px solid rgba(0,0,0,0.05);
}

.ops-divider {
  width: 1px;
  height: 20px;
  background: rgba(0,0,0,0.1);
}

.compact-search :deep(.el-input__wrapper) {
  background: rgba(255, 255, 255, 0.5);
  border-radius: 10px;
  width: 160px;
  transition: all 0.3s;
}

.compact-search :deep(.el-input__wrapper:hover) {
  width: 220px;
}

.matrix-toolbar {
  padding: 12px 24px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: rgba(255, 255, 255, 0.2);
  border-bottom: 1px solid rgba(0,0,0,0.03);
}

.tool-group {
  display: flex;
  gap: 8px;
}

.m-title {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 16px;
  font-weight: 800;
  color: #1e293b;
}

.m-title .el-icon {
  color: #3b82f6;
  font-size: 18px;
}

.m-subtitle {
  font-size: 11px;
  color: #94a3b8;
  margin-top: 2px;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.05em;
}

.studio-tree {
  background: transparent;
}

.studio-tree :deep(.el-tree-node__content) {
  height: 48px;
  border-radius: 12px;
  margin-bottom: 4px;
  transition: all 0.2s;
  padding-right: 12px;
}

.studio-tree :deep(.el-tree-node__content:hover) {
  background: rgba(255, 255, 255, 0.8);
  box-shadow: 0 4px 12px rgba(0,0,0,0.03);
}

.studio-tree :deep(.el-tree-node.is-current > .el-tree-node__content) {
  background: #fff;
  box-shadow: 0 4px 15px rgba(59, 130, 246, 0.1);
  border-left: 4px solid #3b82f6;
}

.custom-tree-node {
  flex: 1;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-right: 8px;
}

.node-content {
  display: flex;
  align-items: center;
  gap: 10px;
}

.type-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
}

.type-dot.has-children {
  background: #3b82f6;
  box-shadow: 0 0 8px rgba(59, 130, 246, 0.5);
}

.type-dot.is-leaf {
  background: #94a3b8;
}

.node-label {
  font-size: 14px;
  font-weight: 600;
  color: #334155;
}

.node-res-count {
  font-weight: 800;
  font-size: 10px;
  border-radius: 6px;
  background: #eff6ff;
  color: #3b82f6;
  border: none;
}

.node-hover-actions {
  display: flex;
  gap: 4px;
  opacity: 0;
  transform: translateX(10px);
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.custom-tree-node:hover .node-hover-actions {
  opacity: 1;
  transform: translateX(0);
}

.node-hover-actions .el-button {
  padding: 4px;
  font-size: 16px;
}

.node-hover-actions .el-button:hover {
  background: rgba(59, 130, 246, 0.1);
  border-radius: 6px;
}

/* 右侧详情面板 */
.detail-panel {
  height: calc(100vh - 220px);
  padding: 32px;
  overflow: visible !important;
}

/* 针对内部容器保持可见性以支持 Hover */
.detail-panel :deep(.el-tabs__content) {
  overflow: visible !important;
}

.studio-tabs :deep(.el-tabs__item) {
  font-weight: 800;
  font-size: 15px;
  color: #64748b;
}

.studio-tabs :deep(.el-tabs__item.is-active) {
  color: #3b82f6;
}

.studio-form {
  padding-top: 24px;
}

.studio-form :deep(.el-form-item__label) {
  font-weight: 800;
  color: #475569;
  font-size: 12px;
  text-transform: uppercase;
  letter-spacing: 0.05em;
}

.studio-form :deep(.el-input__wrapper),
.studio-form :deep(.el-textarea__inner) {
  border-radius: 12px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  box-shadow: none;
}

.save-btn {
  border-radius: 16px;
  background: linear-gradient(135deg, #3b82f6, #2563eb);
  border: none;
  height: 54px;
  font-size: 16px;
}

/* AI 智作中心高级美化 */
.ai-hub {
  height: calc(100vh - 350px);
  padding: 12px 0;
  display: flex;
  flex-direction: column;
}

.hub-header {
  display: flex;
  align-items: center;
}

.ai-spark {
  color: #2563eb;
  background: linear-gradient(135deg, #eff6ff, #dbeafe);
  padding: 8px 16px;
  border-radius: 12px;
  font-weight: 800;
  font-size: 13px;
  display: flex;
  align-items: center;
  gap: 8px;
  border: 1px solid rgba(59, 130, 246, 0.1);
  box-shadow: 0 4px 12px rgba(59, 130, 246, 0.05);
}

.ai-input-zone :deep(.el-input__wrapper) {
  border-radius: 12px 0 0 12px;
  background: #f8fafc;
  border: 2px solid transparent !important;
  border-right: none !important;
  padding: 4px 12px;
  height: 38px;
  transition: all 0.3s;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.03);
}

.ai-input-zone :deep(.el-input__wrapper.is-focus) {
  border-color: #3b82f6 !important;
  background: #fff;
  box-shadow: 0 8px 20px rgba(59, 130, 246, 0.1);
}

.ai-input-zone :deep(.el-input-group__append) {
  background: transparent;
  border: none;
  padding-left: 0;
}

.ai-input-zone :deep(.el-input-group__append button) {
  background: #3b82f6;
  color: #fff;
  border-radius: 0 10px 10px 0;
  width: 38px;
  height: 38px;
  margin-left: 0;
  border: none !important;
  box-shadow: none !important;
  transition: all 0.3s;
  display: flex;
  align-items: center;
  justify-content: center;
}

.ai-input-zone :deep(.el-input-group__append button:hover) {
  background: #2563eb;
  transform: scale(1.05);
}

.ai-quick-tools {
  display: flex;
  gap: 10px;
}

.ai-quick-tools .el-button {
  border-radius: 12px;
  padding: 8px 16px;
  font-weight: 700;
  border: 1px solid #e2e8f0;
  background: #fff;
  color: #64748b;
  transition: all 0.3s;
}

.ai-quick-tools .el-button:hover {
  border-color: #3b82f6;
  color: #3b82f6;
  background: #eff6ff;
  transform: translateY(-2px);
}

.ai-result-view {
  margin: 8px 4px;
  background: linear-gradient(to bottom right, #fff, #f8fafc);
  border: 1px solid #e2e8f0;
  border-radius: 20px;
  padding: 24px;
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.04);
  width: calc(100% - 8px);
  box-sizing: border-box;
  word-break: break-word;
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.ai-loading-placeholder {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.ai-header-fixed {
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding-bottom: 16px;
  background: #fff;
  z-index: 5;
}

.result-content-scroll {
  flex: 1;
  overflow: hidden;
}

.result-content-scroll :deep(.el-scrollbar__wrap) {
  padding-right: 12px;
}

.markdown-body {
  font-size: 14px;
  line-height: 1.6;
  color: #334155;
}

.res-title {
  font-size: 14px;
  font-weight: 800;
  color: #1e293b;
  margin-bottom: 16px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  border-bottom: 1px solid #f1f5f9;
  padding-bottom: 12px;
}

.res-title .el-icon {
  cursor: pointer;
  transition: all 0.2s;
  color: #94a3b8;
}

.res-title .el-icon:hover {
  color: #3b82f6;
  transform: scale(1.1);
}

.markdown-body :deep(h1),
.markdown-body :deep(h2) {
  color: #0f172a;
  border-bottom: 1px solid #e2e8f0;
  padding-bottom: 8px;
}

@keyframes bounce {

  0%,
  100% {
    transform: translateY(0);
  }

  50% {
    transform: translateY(-10px);
  }
}

/* 关联资产管理美化 */
.resource-manager {
  padding-top: 16px;
}

.res-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  
  .smart-mount-wrapper {
    display: flex;
    align-items: center;
  }
}

.res-list {
  padding: 10px 16px 16px 10px;
}

.res-strip {
  display: flex;
  align-items: center;
  padding: 12px 16px;
  background: rgba(248, 250, 252, 0.8);
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  margin-bottom: 12px;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.res-strip:hover {
  background: #fff;
  border-color: #3b82f6;
  transform: scale(1.02);
  box-shadow: 0 10px 20px rgba(59, 130, 246, 0.08);
}

.res-strip .el-icon {
  font-size: 22px;
  margin-right: 14px;
  color: #3b82f6;
  flex-shrink: 0;
}

.res-strip .VIDEO {
  color: #f59e0b;
}

.res-strip .name {
  flex: 1;
  font-size: 14px;
  font-weight: 700;
  color: #334155;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.res-ops {
  display: flex;
  gap: 8px;
  opacity: 0;
  transition: opacity 0.2s;
}

.res-strip:hover .res-ops {
  opacity: 1;
}

.res-ops .el-icon {
  cursor: pointer;
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 8px;
  font-size: 18px;
  margin-right: 0;
  transition: all 0.2s;
  background: #fff;
  border: 1px solid #e2e8f0;
  box-shadow: 0 2px 5px rgba(0, 0, 0, 0.05);
}

.res-ops .edit-icon {
  color: #3b82f6;
}

.res-ops .del-icon {
  color: #ef4444;
}

.res-ops .edit-icon:hover {
  background: #3b82f6;
  color: #fff;
  border-color: #3b82f6;
}

.res-ops .del-icon:hover {
  background: #ef4444;
  color: #fff;
  border-color: #ef4444;
}

.mt24 {
  margin-top: 24px;
}

/* 节点画像深度美化 */
.node-profile-container {
  padding: 12px 0;
}

.compact-studio-form {
  display: flex;
  flex-direction: column;
  flex: 1;
  overflow: hidden;
}

.compact-studio-form > .form-card:first-child {
  flex-shrink: 0;
}

.editor-card {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  min-height: 320px;
}

.profile-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.profile-header .p-title {
  display: flex;
  flex-direction: column;
}

.p-main {
  font-size: 18px;
  font-weight: 900;
  color: #0f172a;
}

.p-sub {
  font-size: 11px;
  color: #94a3b8;
  font-weight: 700;
  text-transform: uppercase;
}

.form-card {
  background: rgba(255, 255, 255, 0.4);
  border: 1px solid rgba(0, 0, 0, 0.05);
  border-radius: 20px;
  padding: 20px;
}

.card-label {
  font-size: 12px;
  font-weight: 800;
  color: #475569;
  margin-bottom: 12px;
  text-transform: uppercase;
}

.premium-input :deep(.el-input__wrapper),
.premium-input :deep(.el-textarea__inner),
.premium-select :deep(.el-input__wrapper) {
  background: rgba(255, 255, 255, 0.6) !important;
  border-radius: 12px !important;
  border: 1px solid rgba(0,0,0,0.05) !important;
  box-shadow: none !important;
}

.integrated-editor {
  flex: 1;
  border-radius: 16px;
  overflow: hidden;
  border: 1px solid rgba(0, 0, 0, 0.08);
  box-shadow: 0 4px 12px rgba(0,0,0,0.02);
  display: flex;
  flex-direction: column;
}

.integrated-editor :deep(.editor) {
  display: flex;
  flex-direction: column;
  height: 100%;
}

.integrated-editor :deep(.ql-toolbar) {
  flex-shrink: 0;
  background: #f8fafc !important;
  border: none !important;
  border-bottom: 1px solid #f1f5f9 !important;
  padding: 12px !important;
}

.integrated-editor :deep(.ql-container) {
  flex: 1;
  overflow-y: auto;
  height: 0;
  border: none !important;
  background: #fff !important;
}

.premium-save-btn {
  flex-shrink: 0;
  height: 52px;
  border-radius: 16px;
  font-weight: 800;
  font-size: 15px;
  letter-spacing: 1px;
  background: linear-gradient(135deg, #2563eb, #3b82f6);
  border: none;
  box-shadow: 0 8px 20px -4px rgba(37, 99, 235, 0.4);
}

.premium-save-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 12px 24px -4px rgba(37, 99, 235, 0.5);
}

.preview-container {
  padding: 32px;
  background: #fff;
  min-height: 400px;
}

.preview-header h2 {
  margin: 0;
  font-size: 24px;
  font-weight: 900;
  color: #0f172a;
}

.preview-tags {
  margin-top: 12px;
}

.rich-content {
  font-size: 16px;
  line-height: 1.8;
  color: #334155;
}

.rich-content :deep(img) {
  max-width: 100%;
  border-radius: 12px;
  box-shadow: 0 10px 30px rgba(0,0,0,0.1);
  margin: 20px 0;
}
</style>

<style scoped>
/* 智能挂载弹窗样式 */
.smart-mount-container {
  padding: 10px;
}
.tip-banner {
  background: rgba(var(--el-color-primary-rgb), 0.1);
  padding: 12px 16px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 20px;
  color: var(--el-color-primary);
}
.mount-table {
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.05);
}
.res-item {
  display: flex;
  align-items: center;
  gap: 8px;
}
.score-text {
  font-size: 12px;
  color: #64748b;
  margin-top: 4px;
  display: block;
}
.dialog-footer {
  padding-top: 20px;
}
.video-player-wrapper {
  background: #000;
  border-radius: 12px;
  overflow: hidden;
  line-height: 0;
}
.view-icon {
  color: var(--el-color-primary);
  cursor: pointer;
  margin-right: 8px;
}
.view-icon:hover {
  transform: scale(1.2);
}
</style>
