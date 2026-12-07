<template>
  <div class="app-container dh-studio-wrapper">
    <el-tabs v-model="activeTab" class="studio-tabs">
      <!-- 形象选择舱 -->
      <el-tab-pane name="model">
        <template #label>
          <div class="tab-pill"><el-icon><User /></el-icon> 形象资源中心</div>
        </template>
        
        <div class="model-browser animate__animated animate__fadeIn">
          <!-- 左侧：全局概览与 AI 建议 -->
          <div class="browser-sidebar">
            <div class="stats-glass-card">
              <div class="stats-header">数字资产概览</div>
              <div class="stats-content">
                <div class="stat-item">
                  <div class="val">{{ modelStats.modelCount || 0 }}</div>
                  <div class="lab">数字教员</div>
                </div>
                <div class="stat-item">
                  <div class="val">{{ modelStats.renderSuccessRate || '99.8%' }}</div>
                  <div class="lab">渲染成功率</div>
                </div>
              </div>
              <div class="ai-tip-box">
                <el-icon><MagicStick /></el-icon>
                <span>AI 建议：上传 4K 绿幕素材可显著提升抠像精度。</span>
              </div>
            </div>

            <!-- 我的声纹资产 -->
            <div class="stats-glass-card mt20">
              <div class="stats-header">我的定制声纹</div>
              <div class="voice-mini-list" v-loading="voiceLoading">
                <div v-for="v in limitedVoiceTaskList" :key="v.id" class="voice-item">
                  <el-icon><Microphone /></el-icon>
                  <div class="v-info">
                    <div class="v-name">{{ v.taskName }}</div>
                    <div class="v-tag" :class="{ 'is-ready': v.status === 'SUCCESS' }">
                      {{ v.status === 'SUCCESS' ? '已就绪' : '训练中 ' + (v.progress || 0) + '%' }}
                    </div>
                  </div>
                  <el-button v-if="v.status === 'SUCCESS'" circle link icon="VideoPlay" @click="handlePlayVoice(v)" class="v-play-btn" />
                </div>
                <div v-if="voiceTaskList.length > 3" class="voice-more-link" @click="activeTab = 'material'">
                  查看更多素材 (共 {{ voiceTaskList.length }} 项)...
                </div>
                <el-empty v-if="!voiceTaskList.length" :image-size="40" description="暂无定制声纹" />
              </div>
              <el-button link type="primary" size="small" class="w-full mt10" @click="goToTaskCenter">前往任务中心查看全部 <el-icon><ArrowRight /></el-icon></el-button>
            </div>

            <div class="quick-nav-list">
              <div class="nav-item" @click="voicePanelOpen = true">
                <el-icon><Microphone /></el-icon>
                <div class="nav-info">
                  <div class="nav-t">定制声纹</div>
                  <div class="nav-d">真人真声克隆</div>
                </div>
              </div>
              <div class="nav-item" @click="handleAddModel">
                <el-icon><Plus /></el-icon>
                <div class="nav-info">
                  <div class="nav-t">形象上传</div>
                  <div class="nav-d">扩充您的数字人库</div>
                </div>
              </div>
            </div>
          </div>

          <!-- 右侧：核心网格 -->
          <div class="browser-main">
            <div class="browser-header">
              <div class="title-group">
                <span class="main-t">教员数字形象</span>
                <span class="sub-t">企业级高保真虚拟形象资产管理</span>
              </div>
              <div class="header-ops">
                <el-radio-group v-model="modelFilter" size="small" class="studio-filter">
                  <el-radio-button label="all">全部</el-radio-button>
                  <el-radio-button label="2d">2D 实拍</el-radio-button>
                  <el-radio-button label="3d">3D 建模</el-radio-button>
                </el-radio-group>
              </div>
            </div>

            <div class="model-grid" v-loading="loading">
              <div 
                v-for="item in modelList" 
                :key="item.id" 
                class="actor-card"
                @click="createProjectWithModel(item)"
              >
                <div class="actor-poster">
                  <el-image :src="item.previewUrl" fit="cover" />
                  <div class="actor-overlay">
                    <el-button type="primary" round icon="MagicStick" @click.stop="createProjectWithModel(item)">立即开拍</el-button>
                    <div class="actor-actions">
                      <el-tooltip content="编辑形象资产" placement="top">
                        <el-button circle size="small" :icon="Edit" @click.stop="handleEditModel(item)" class="action-btn" />
                      </el-tooltip>
                      <el-tooltip content="删除形象资产" placement="top">
                        <el-button circle size="small" :icon="Delete" @click.stop="handleDeleteModel(item)" class="action-btn is-delete" />
                      </el-tooltip>
                    </div>
                  </div>
                </div>
                <div class="actor-meta">
                  <div class="actor-name">{{ item.modelName }}</div>
                  <div class="actor-tag">{{ item.modelType === 1 ? '真人驱动' : '引擎驱动' }}</div>
                </div>
              </div>
            </div>

            <div class="pagination-glass-container" v-if="modelTotal > 0">
              <el-pagination
                v-model:current-page="modelQueryParams.pageNum"
                v-model:page-size="modelQueryParams.pageSize"
                :page-sizes="[12, 24, 36, 48]"
                background
                layout="total, sizes, prev, pager, next, jumper"
                :total="modelTotal"
                @size-change="getModels"
                @current-change="getModels"
              />
            </div>
          </div>
        </div>
      </el-tab-pane>

      <!-- 训练素材库 -->
      <el-tab-pane name="material">
        <template #label>
          <div class="tab-pill"><el-icon><Folder /></el-icon> 训练素材中心</div>
        </template>
        <div class="model-browser animate__animated animate__fadeIn">
          <!-- 左侧：素材统计与指南 -->
          <div class="browser-sidebar">
            <div class="stats-glass-card">
              <div class="stats-header">素材存储概览</div>
              <div class="stats-content">
                <div class="stat-item">
                  <div class="val">{{ materialStats.totalCount || 0 }}</div>
                  <div class="lab">总素材数</div>
                </div>
                <div class="stat-item">
                  <div class="val">{{ materialStats.usedPercent || '0.2%' }}</div>
                  <div class="lab">存储空间</div>
                </div>
              </div>
              <div class="ai-tip-box">
                <el-icon><MagicStick /></el-icon>
                <span>建议：上传绿幕视频时，请确保背景平滑，以便 AI 进行更精准的抠像处理。</span>
              </div>
            </div>

            <div class="quick-nav-list">
              <div class="nav-item" @click="showGuidelines">
                <el-icon><Document /></el-icon>
                <div class="nav-info">
                  <div class="nav-t">拍摄规范</div>
                  <div class="nav-d">查看素材训练标准</div>
                </div>
              </div>
            </div>
          </div>

          <!-- 右侧：素材管理主区 -->
          <div class="browser-main">
            <div class="browser-header">
              <div class="title-group">
                <span class="main-t">训练素材库</span>
                <span class="sub-t">统一管理绿幕视频与语音资产，助力高保真模型训练</span>
              </div>
              <div class="header-ops">
                <el-button type="danger" plain icon="Delete" @click="batchDeleteMaterials" :disabled="!selectedMaterials.length" class="mr10">批量删除</el-button>
                <el-upload
                  :action="materialUploadUrl"
                  :headers="headers"
                  :show-file-list="false"
                  :on-success="handleMaterialUpload"
                  multiple
                  class="inline-block"
                >
                  <el-button type="primary" icon="Upload">上传训练素材</el-button>
                </el-upload>
              </div>
            </div>

            <div class="table-card">
              <el-table 
                :data="materialList" 
                @selection-change="handleMaterialSelection" 
                style="width: 100%" 
                class="studio-table" 
                v-loading="materialLoading"
              >
                <el-table-column type="selection" width="55" />
                <el-table-column prop="name" label="素材名称">
                  <template #default="scope">
                    <div class="material-name-cell" style="display: flex; align-items: center;">
                      <el-icon class="mr10" :style="{ color: scope.row.type === 'video' ? '#3b82f6' : scope.row.type === 'audio' ? '#10b981' : '#f59e0b' }">
                        <VideoCamera v-if="scope.row.type === 'video'" />
                        <Microphone v-else-if="scope.row.type === 'audio'" />
                        <Picture v-else-if="scope.row.type === 'image'" />
                        <Document v-else />
                      </el-icon>
                      {{ scope.row.name }}
                    </div>
                  </template>
                </el-table-column>
                <el-table-column prop="type" label="类型" width="100">
                   <template #default="scope">
                     <el-tag v-if="scope.row.type === 'video'" type="primary" effect="plain" size="small">绿幕视频</el-tag>
                     <el-tag v-else-if="scope.row.type === 'audio'" type="success" effect="plain" size="small">音频素材</el-tag>
                     <el-tag v-else-if="scope.row.type === 'image'" type="warning" effect="plain" size="small">图片素材</el-tag>
                     <el-tag v-else type="info" effect="plain" size="small">其他</el-tag>
                   </template>
                </el-table-column>
                <el-table-column label="抠像状态" width="160" align="center">
                  <template #default="scope">
                    <div v-if="scope.row.mattingStatus" class="status-tag-wrapper">
                      <el-tag 
                        :type="scope.row.mattingStatus === 'SUCCESS' ? 'success' : 'primary'" 
                        :effect="scope.row.mattingStatus === 'SUCCESS' ? 'light' : 'plain'"
                        class="status-premium-tag"
                      >
                        <div class="tag-inner">
                          <el-icon v-if="scope.row.mattingStatus === 'RUNNING'" class="is-loading"><Loading /></el-icon>
                          <el-icon v-if="scope.row.mattingStatus === 'SUCCESS'"><CircleCheck /></el-icon>
                          <span class="status-text">{{ scope.row.mattingStatus === 'SUCCESS' ? '抠像完成' : '处理中 ' + (scope.row.mattingProgress || 0) + '%' }}</span>
                        </div>
                      </el-tag>
                    </div>
                    <div v-else-if="scope.row.type !== 'audio'" class="status-none-box">
                      <span class="dot"></span> 未发起
                    </div>
                  </template>
                </el-table-column>
                <el-table-column prop="createTime" label="上传时间" width="200" />
                <el-table-column label="操作" width="220" fixed="right">
                  <template #default="scope">
                    <el-button v-if="scope.row.type !== 'audio' && !scope.row.mattingStatus" link type="primary" icon="MagicStick" @click="handleMatting(scope.row)">发起抠像</el-button>
                    <el-button v-if="scope.row.mattingStatus === 'SUCCESS'" link type="success" icon="View" @click="previewMatting(scope.row)">查看效果</el-button>
                    <el-button link type="danger" icon="Delete" @click="deleteMaterial(scope.row)">删除</el-button>
                  </template>
                </el-table-column>
              </el-table>
            </div>
          </div>
        </div>
      </el-tab-pane>
      
      <!-- 背景模板管理库 -->
      <el-tab-pane name="template">
        <template #label>
          <div class="tab-pill"><el-icon><Picture /></el-icon> 背景模板管理</div>
        </template>
        <div class="model-browser animate__animated animate__fadeIn">
          <div class="browser-sidebar">
            <div class="stats-glass-card">
              <div class="stats-header">模板库概览</div>
              <div class="stats-content">
                <div class="stat-item">
                  <div class="val">{{ templateList.filter(t => t.templateType === 'background').length }}</div>
                  <div class="lab">背景图</div>
                </div>
                <div class="stat-item">
                  <div class="val">{{ templateList.filter(t => t.templateType === 'intro_outro').length }}</div>
                  <div class="lab">片头片尾</div>
                </div>
              </div>
            </div>
            <div class="quick-nav-list">
              <div class="nav-item" @click="handleTemplateAdminAdd">
                <el-icon><Plus /></el-icon>
                <div class="nav-info">
                  <div class="nav-t">新增模板</div>
                  <div class="nav-d">上传图片或视频素材</div>
                </div>
              </div>
            </div>
          </div>
          <div class="browser-main">
            <div class="browser-header">
              <div class="title-group">
                <span class="main-t">全局背景模板</span>
                <span class="sub-t">为您的数字教员挑选最合适的授课环境</span>
              </div>
            </div>
            <div class="model-grid" v-loading="templateLoading">
              <div v-for="t in templateList" :key="t.id" class="actor-card template-card">
                <div class="actor-poster">
                  <el-image :src="t.previewUrl || t.url" fit="cover" />
                  <div class="actor-overlay">
                    <div class="actor-actions">
                      <el-button circle size="small" :icon="Delete" @click.stop="handleDeleteTemplate(t)" class="action-btn is-delete" />
                    </div>
                  </div>
                </div>
                <div class="actor-meta">
                  <div class="actor-name">{{ t.templateName }}</div>
                  <div class="actor-tag">{{ t.templateType === 'background' ? '背景' : '片头片尾' }}</div>
                </div>
              </div>
              <el-empty v-if="!templateList.length" description="暂无模板，请点击左侧上传" />
            </div>
            <!-- 管理页分页 -->
            <div class="pagination-glass-container mt20" v-if="templateTotal > 0">
              <el-pagination
                v-model:current-page="templateQueryParams.pageNum"
                v-model:page-size="templateQueryParams.pageSize"
                :total="templateTotal"
                layout="total, sizes, prev, pager, next, jumper"
                @current-change="getTemplates"
                @size-change="getTemplates"
              />
            </div>
          </div>
        </div>
      </el-tab-pane>

      <!-- 视频创作工作台 -->
      <el-tab-pane name="project">
        <template #label>
          <div class="tab-pill"><el-icon><Film /></el-icon> 视频创作中心</div>
        </template>
        
        <div class="studio-layout">
          <!-- 左侧：工程档案 -->
          <div class="studio-sidebar animate__animated animate__fadeInLeft">
            <div class="sidebar-top">
              <span class="t">项目存档</span>
              <div>
                <el-button link type="primary" icon="RefreshRight" @click="remixWizardOpen = true" title="录播变身">变身</el-button>
                <el-button link icon="Plus" @click="handleCreateProject" />
              </div>
            </div>
            <el-scrollbar class="project-archive">
              <div 
                v-for="p in projectList" 
                :key="p.id" 
                :class="['archive-item', currentProject?.id === p.id ? 'is-active' : '']"
                @click="handleProjectSelect(p)"
              >
                <div class="p-status" :class="statusClass(p.status)"></div>
                <div class="p-info">
                  <div class="p-name">{{ p.projectName }}</div>
                  <div class="p-date">{{ p.updateTime || '刚刚' }}</div>
                </div>
                <div class="p-ops">
                  <el-button v-if="p.params && p.params.videoUrl" link type="success" icon="View" class="p-preview" @click.stop="previewProject(p)" />
                  <el-button link icon="Edit" class="p-edit" @click.stop="handleRenameProject(p)" />
                  <el-button link type="danger" icon="Delete" class="p-del" @click.stop="handleDeleteProject(p)" />
                </div>
              </div>
            </el-scrollbar>
          </div>

          <!-- 右侧：沉浸式编辑器 -->
          <div class="studio-main">
            <div v-if="currentProject" class="editor-workspace animate__animated animate__fadeIn">
              <div class="editor-header">
                <div class="project-title">
                  <el-icon class="film-icon"><VideoCamera /></el-icon>
                  <el-input v-model="currentProject.projectName" class="title-input" />
                </div>
                <div class="project-actions">
                  <el-button plain icon="List" @click="goToTaskCenter">任务中心</el-button>
                  <el-button plain icon="Collection" @click="saveProject">暂存</el-button>
                  <el-button type="primary" icon="VideoPlay" @click="submitRender">生成并渲染视频</el-button>
                </div>
              </div>

              <div class="config-island">
                <div class="config-group">
                  <label><el-icon><User /></el-icon> 播报教员</label>
                  <el-select v-model="currentProject.modelId" size="small">
                    <el-option v-for="m in modelList" :key="m.id" :label="m.modelName" :value="m.id" />
                  </el-select>
                </div>
                <div class="config-group">
                  <label><el-icon><Microphone /></el-icon> 配音音色</label>
                  <el-select v-model="videoConfig.voiceId" size="small" placeholder="请选择音色" style="width: 160px;">
                    <el-option-group label="系统精品音色 (2D/3D通用)">
                      <el-option label="知性女声-知雅" value="zhiya" />
                      <el-option label="甜美女声-知田" value="zhitian" />
                      <el-option label="沉稳男声-知硕" value="zhishu" />
                      <el-option label="标准男声-知伦" value="zhilun" />
                    </el-option-group>
                    <el-option-group v-if="voiceModelList.length" label="我的定制声纹">
                      <el-option 
                        v-for="v in voiceModelList" 
                        :key="v.id" 
                        :label="v.modelName + ' (定制)'" 
                        :value="v.modelCode || v.id" 
                      />
                    </el-option-group>
                  </el-select>
                </div>
                <div class="config-group prosody-config">
                  <label><el-icon><Odometer /></el-icon> 智能配音设置</label>
                  <div class="prosody-sliders">
                    <div class="slider-item">
                      <span class="lab">语速</span>
                      <el-slider v-model="videoConfig.speechRate" :min="-500" :max="500" :step="10" size="small" />
                    </div>
                    <div class="slider-item">
                      <span class="lab">音高</span>
                      <el-slider v-model="videoConfig.pitchRate" :min="-500" :max="500" :step="10" size="small" />
                    </div>
                    <div class="slider-item">
                      <span class="lab">音量</span>
                      <el-slider v-model="videoConfig.volume" :min="0" :max="100" size="small" />
                    </div>
                  </div>
                </div>
                <div class="config-group">
                  <label><el-icon><Monitor /></el-icon> 画面比例</label>
                  <el-radio-group v-model="videoConfig.orientation" size="small" class="orientation-radio">
                    <el-radio-button label="landscape">横屏</el-radio-button>
                    <el-radio-button label="portrait">竖屏</el-radio-button>
                  </el-radio-group>
                </div>
                <div class="config-group">
                  <label><el-icon><Film /></el-icon> 视频分辨率</label>
                  <el-select v-model="videoConfig.resolution" size="small" style="width: 110px;">
                    <el-option label="1080P HD" value="1080" />
                    <el-option label="720P SD" value="720" />
                  </el-select>
                </div>
              </div>

              <div class="storyboard-container">
                <div class="timeline-label">分镜流水线 (Storyboard)</div>
                <div class="scene-stream">
                  <div v-for="(scene, index) in scenes" :key="index" class="scene-card">
                    <div class="scene-index">{{ index + 1 }}</div>
                    <div class="scene-body">
                      <div class="script-area">
                        <div class="script-label">播报脚本</div>
                        <el-input type="textarea" v-model="scene.contentText" :rows="3" />
                      </div>
                      <div class="visual-area">
                        <div class="bg-card" @click="pickBackground(index)" style="position: relative; overflow: hidden;">
                          <el-image v-if="scene.backgroundUrl" :src="scene.backgroundUrl" fit="cover" />
                          <div v-else class="bg-empty"><el-icon><Picture /></el-icon><span>点击选择背景模板 (50+)</span></div>
                          <div class="bg-edit-mask"><el-icon><Refresh /></el-icon></div>
                          
                          <!-- 实时文本渲染 (所见即所得编辑器) -->
                          <div v-for="(txt, tIdx) in scene.texts" :key="tIdx"
                               class="canvas-text"
                               :style="{ position: 'absolute', top: txt.y + '%', left: txt.x + '%', fontSize: txt.fontSize + 'px', color: txt.color, zIndex: txt.zIndex, fontWeight: 'bold', textShadow: '1px 1px 2px rgba(0,0,0,0.8)' }"
                               @click.stop="openTextEditor(index, tIdx)">
                            {{ txt.content || '文字内容' }}
                          </div>
                        </div>
                        <div style="margin-top: 10px; display: flex; justify-content: space-between;">
                          <el-button size="small" type="primary" plain @click="addTextToScene(index)">+ 添加文字图层</el-button>
                          <el-button size="small" type="success" plain @click="batchApplyStyle(index)" title="将当前场景文字应用到所有场景">批量应用样式</el-button>
                        </div>
                      </div>
                    </div>
                    <div class="scene-ops"><el-button circle link type="danger" icon="Delete" @click="removeScene(index)" /></div>
                  </div>
                  <div class="add-scene-node" @click="addScene"><el-icon><Plus /></el-icon><span>插入后续分镜</span></div>
                </div>
              </div>
            </div>
            <div v-else class="studio-empty"><el-empty description="从资源中心选择一个形象，或者开启一段新的创作旅程" /></div>
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 模型编辑弹窗 -->
    <el-dialog v-model="modelOpen" :title="modelForm.id ? '编辑形象资产' : '上传新形象'" width="500px" custom-class="studio-dialog">
      <el-alert
        title="如何获取厂商标识？"
        type="info"
        show-icon
        :closable="false"
        class="mb20"
      >
        <template #default>
          <div class="alert-content">
            请前往 <a href="https://avatar.console.aliyun.com/" target="_blank" class="premium-link">阿里云虚拟数字人控制台</a> 
            获取您的 <b>AvatarId</b> 并填入下方“厂商标识”栏中。
          </div>
        </template>
      </el-alert>
      <el-form :model="modelForm" label-position="top">
        <el-form-item label="形象编码 (AvatarID)">
          <div v-if="modelForm.isAutoCreate" class="auto-create-placeholder">
            <el-alert title="云端自动生成" type="info" :closable="false" show-icon description="启用云端创建后，系统将自动调用阿里云 API 生成唯一识别码，无需手动填写。" />
          </div>
          <el-input v-else v-model="modelForm.modelCode" placeholder="例如: 2d_model_001" />
        </el-form-item>
        
        <el-form-item label="云端一键创建">
          <el-switch v-model="modelForm.isAutoCreate" active-text="启用自动创建" inactive-text="手动录入 ID" />
        </el-form-item>
        <el-form-item label="模型类型" required>
          <el-radio-group v-model="modelForm.modelType">
            <el-radio :label="1">2D 实拍 (真人驱动)</el-radio>
            <el-radio :label="2">3D 建模 (引擎驱动)</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="形象名称" required>
          <el-input v-model="modelForm.modelName" placeholder="如：数字导师-晓雅" />
        </el-form-item>
        <el-form-item label="预览图链接 (Preview URL)" required>
          <div class="url-upload-group">
            <el-input v-model="modelForm.previewUrl" placeholder="https://" class="flex-1" />
            <el-button type="success" plain icon="Picture" @click="selectFromMattingLib" class="ml10">从抠像库选择</el-button>
            <el-upload
              :action="uploadUrl"
              :headers="headers"
              :show-file-list="false"
              :on-success="handleUploadSuccess"
              class="ml10"
            >
              <el-button type="primary" plain icon="Upload">上传本地图片</el-button>
            </el-upload>
          </div>
        </el-form-item>
        <el-form-item label="训练视频链接 (Video URL)" required v-if="modelForm.isAutoCreate">
          <div class="url-upload-group">
            <el-input v-model="modelForm.videoUrl" placeholder="https://" class="flex-1" />
            <el-button type="success" plain icon="VideoCamera" @click="selectVideoFromLib" class="ml10">从素材库选择</el-button>
          </div>
        </el-form-item>
        <el-form-item label="技术提供商">
          <el-input v-model="modelForm.provider" placeholder="如：Aliyun, Tencent..." />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="modelOpen = false">取消</el-button>
        <el-button type="primary" @click="submitModel">确认保存</el-button>
      </template>
    </el-dialog>
    <!-- 录播变身配置向导 -->
    <el-dialog v-model="remixWizardOpen" title="录播视频一键重制向导" width="600px" custom-class="studio-dialog">
      <el-steps :active="remixStep" finish-status="success" align-center class="mb20">
        <el-step title="上传原始录播" />
        <el-step title="AI 智能解析" />
        <el-step title="选择数字人及模板" />
      </el-steps>
      
      <div v-if="remixStep === 0" class="text-center py-5">
        <el-upload
          drag
          action="#"
          :auto-upload="false"
          class="w-full"
        >
          <el-icon class="el-icon--upload"><upload-filled /></el-icon>
          <div class="el-upload__text">
            拖拽原视频到此处，或 <em>点击上传</em>
          </div>
          <template #tip>
            <div class="el-upload__tip">
              支持 mp4/mov，视频大小不超过 500MB，AI 将自动剥离原声并提取知识结构
            </div>
          </template>
        </el-upload>
      </div>

      <div v-if="remixStep === 1" class="text-center py-5">
        <div v-loading="true" element-loading-text="AI 正在分离人声、识别字幕与课件..." style="height: 150px;"></div>
      </div>

      <div v-if="remixStep === 2">
        <el-form label-position="top">
          <el-form-item label="指定新的播报教员">
            <el-select v-model="remixConfig.modelId" class="w-full">
              <el-option v-for="m in modelList" :key="m.id" :label="m.modelName" :value="m.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="字幕与翻译配置">
            <el-checkbox v-model="remixConfig.translate">生成中英双语字幕</el-checkbox>
            <el-checkbox v-model="remixConfig.removeSilence">智能去除停顿和无意义语气词</el-checkbox>
          </el-form-item>
        </el-form>
      </div>

      <template #footer>
        <el-button v-if="remixStep > 0" @click="remixStep--">上一步</el-button>
        <el-button v-if="remixStep === 0" type="primary" @click="remixStep++">开始解析</el-button>
        <el-button v-if="remixStep === 1" type="primary" @click="remixStep++">解析完成 (模拟)</el-button>
        <el-button v-if="remixStep === 2" type="success" @click="submitRemix">生成重制版工程</el-button>
      </template>
    </el-dialog>
    
    <!-- 模板选择弹窗 -->
    <el-dialog v-model="templateOpen" title="选择模板" width="800px" custom-class="studio-dialog">
       <el-tabs v-model="templateTab">
         <el-tab-pane label="背景模板" name="bg">
            <div class="template-grid" style="display: grid; grid-template-columns: repeat(4, 1fr); gap: 10px; max-height: 400px; overflow-y: auto;">
               <div v-for="bg in bgTemplateList" :key="bg.id" class="template-item" @click="confirmBgTemplate(bg)" style="cursor: pointer; border: 2px solid transparent;">
                  <el-image :src="bg.url" fit="cover" style="width: 100%; height: 100px; border-radius: 8px;"></el-image>
               </div>
            </div>
            <div class="pagination-glass-container mt10" v-if="templateTotal > 0">
              <el-pagination
                v-model:current-page="templateQueryParams.pageNum"
                v-model:page-size="templateQueryParams.pageSize"
                small
                background
                layout="prev, pager, next"
                :total="templateTotal"
                @current-change="getTemplates"
              />
            </div>
         </el-tab-pane>
       </el-tabs>
    </el-dialog>

    <!-- 文本编辑弹窗 -->
    <el-dialog v-model="textEditorOpen" title="编辑文字图层" width="400px" custom-class="studio-dialog">
       <el-form label-position="top">
         <el-form-item label="文字内容">
           <el-input v-model="currentText.content" type="textarea" />
         </el-form-item>
         <el-form-item label="字号大小">
           <el-slider v-model="currentText.fontSize" :min="12" :max="120" />
         </el-form-item>
         <el-form-item label="文字颜色">
           <el-color-picker v-model="currentText.color" />
         </el-form-item>
         <el-form-item label="X 轴位置 (%)">
           <el-slider v-model="currentText.x" :min="0" :max="100" />
         </el-form-item>
         <el-form-item label="Y 轴位置 (%)">
           <el-slider v-model="currentText.y" :min="0" :max="100" />
         </el-form-item>
         <el-form-item label="图层顺序 (Z-Index)">
           <el-input-number v-model="currentText.zIndex" :min="1" />
         </el-form-item>
       </el-form>
       <template #footer>
          <el-button type="danger" @click="deleteTextLayer">删除图层</el-button>
          <el-button type="primary" @click="textEditorOpen = false">完成</el-button>
       </template>
    </el-dialog>
    
    <!-- 声纹定制弹窗 -->
    <VoiceProfilePanel v-model="voicePanelOpen" @success="getVoiceTasks" />

    <!-- 抠像结果预览 -->
    <el-dialog v-model="previewVisible" title="抠像效果预览" width="800px" append-to-body destroy-on-close>
      <div class="matting-preview-box">
        <div class="checkerboard-bg">
          <video v-if="previewItem.type === 'video'" :src="previewItem.mattingResult || previewItem.filePath" controls loop class="preview-media"></video>
          <el-image v-else :src="previewItem.mattingResult || previewItem.filePath" fit="contain" class="preview-media" />
        </div>
        <div class="preview-tips">提示：棋盘格背景代表该区域已透明，您可以直接在视频创作中心使用此素材。</div>
      </div>
    </el-dialog>

    <!-- 抠像库选择弹窗 -->
    <el-dialog v-model="mattingPickerOpen" title="从抠像库中选取形象预览图" width="600px" append-to-body>
      <div class="matting-picker-grid">
        <div 
          v-for="item in mattedImageList" 
          :key="item.id" 
          class="picker-item"
          @click="confirmMattingSelection(item)"
        >
          <el-image :src="item.mattingResult" fit="cover" class="picker-img" />
          <div class="picker-name">{{ item.name }}</div>
          <div class="picker-mask"><el-icon><Check /></el-icon></div>
        </div>
        <el-empty v-if="!mattedImageList.length" description="暂无抠像完成的图片素材" />
      </div>
    </el-dialog>

    <!-- 视频库选择弹窗 -->
    <el-dialog v-model="videoPickerOpen" title="从素材库中选取训练视频" width="600px" append-to-body>
      <div class="matting-picker-grid">
        <div 
          v-for="item in videoMaterialList" 
          :key="item.id" 
          class="picker-item"
          @click="confirmVideoSelection(item)"
        >
          <video :src="item.mattingResult || item.filePath" style="width: 100%; height: 100px; object-fit: cover; border-radius: 8px;"></video>
          <div class="picker-name">{{ item.name }}</div>
          <div class="picker-mask"><el-icon><Check /></el-icon></div>
        </div>
        <el-empty v-if="!videoMaterialList.length" description="暂无视频素材" />
      </div>
    </el-dialog>

    <!-- 模板库管理弹窗 (新增/修改) -->
    <el-dialog v-model="templateFormOpen" title="模板资产管理" width="500px" custom-class="studio-dialog">
      <el-form :model="templateForm" label-position="top">
        <el-form-item label="模板名称" required>
          <el-input v-model="templateForm.templateName" placeholder="如：极简办公室背景" />
        </el-form-item>
        <el-form-item label="模板类型" required>
          <el-radio-group v-model="templateForm.templateType">
            <el-radio label="background">背景图</el-radio>
            <el-radio label="intro_outro">片头片尾</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="资源上传" required>
          <el-upload
            class="avatar-uploader"
            :action="uploadUrl"
            :headers="headers"
            :show-file-list="false"
            :on-success="handleTemplateUpload"
          >
            <img v-if="templateForm.url" :src="templateForm.url" class="avatar" />
            <el-icon v-else class="avatar-uploader-icon"><Plus /></el-icon>
          </el-upload>
          <div class="upload-tip">建议尺寸: 1920x1080 (16:9)</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="templateFormOpen = false">取消</el-button>
        <el-button type="primary" @click="submitTemplate">确认上传</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, computed, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { User, Film, VideoCamera, Plus, Delete, Picture, Refresh, MagicStick, Collection, VideoPlay, Microphone, Odometer, Upload, Edit, List, RefreshRight, UploadFilled, Folder, Document, Check, View } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { getToken } from "@/utils/auth"
import { getAppPath } from '@/utils/huidiandian'
import VoiceProfilePanel from './VoiceProfilePanel.vue'

const router = useRouter()
const activeTab = ref('model'); const modelFilter = ref('all'); const modelList = ref([]); const projectList = ref([]);
const modelStats = ref({ modelCount: 0, renderSuccessRate: '99.8%' });
const currentProject = ref(null); const scenes = ref([]); const loading = ref(false)
const voicePanelOpen = ref(false)
const templateList = ref([]); const templateLoading = ref(false); const templateOpen = ref(false); const templateFormOpen = ref(false); const templateTab = ref('bg'); const bgTemplateList = ref([]);
const templateTotal = ref(0);
const templateQueryParams = ref({ pageNum: 1, pageSize: 12, templateType: 'background' });
const templateForm = ref({ id: null, templateName: '', templateType: 'background', url: '', previewUrl: '', status: 1 })
const remixWizardOpen = ref(false); const remixStep = ref(0); const remixConfig = ref({ modelId: null, translate: true, removeSilence: true })
const videoConfig = ref({ 
  subtitleStyle: 'classic', 
  voiceId: 'zhiya', 
  resolution: '1080',
  orientation: 'landscape', // landscape or portrait
  speechRate: 0,
  pitchRate: 0,
  volume: 50
})
const modelOpen = ref(false); const modelForm = ref({ id: null, modelName: '', modelType: 1, modelCode: '', previewUrl: '', videoUrl: '', provider: 'Aliyun', status: 1, isAutoCreate: false })
const uploadUrl = ref(import.meta.env.VITE_APP_BASE_API + "/ai/dh/model/upload")
const headers = ref({ Authorization: "Bearer " + getToken() })
const currentSceneIndex = ref(0); const textEditorOpen = ref(false); 
const currentText = ref({}); const currentTextIndex = ref(0);
const materialList = ref([]); const selectedMaterials = ref([]); const materialLoading = ref(false);
const materialStats = ref({ totalCount: 0, usedPercent: '0.2%' });
const materialUploadUrl = ref(import.meta.env.VITE_APP_BASE_API + "/ai/dh/material/upload");
const voiceTaskList = ref([]); const voiceLoading = ref(false);
const voiceModelList = ref([]); // 已成功的定制声纹列表
const mattingPickerOpen = ref(false);
const mattedImageList = computed(() => materialList.value.filter(m => m.type === 'image' && m.mattingStatus === 'SUCCESS' && m.mattingResult));
const videoPickerOpen = ref(false);
const videoMaterialList = computed(() => materialList.value.filter(m => m.type === 'video'));

// 监听 Tab 切换
watch(activeTab, (val) => {
  if (val === 'material') {
    getMaterials();
    getMaterialStats();
  } else if (val === 'model') {
    getModels();
    getVoiceTasks();
    getVoiceModels();
    getModelStats();
  }
})

const modelTotal = ref(0);
const modelQueryParams = ref({
  pageNum: 1,
  pageSize: 12,
  modelType: undefined
});

watch(modelFilter, (val) => {
  if (val === 'all') {
    modelQueryParams.value.modelType = undefined;
  } else {
    modelQueryParams.value.modelType = val === '2d' ? 1 : 2;
  }
  modelQueryParams.value.pageNum = 1;
  getModels();
});

const limitedVoiceTaskList = computed(() => {
  return voiceTaskList.value.slice(0, 3)
})

function getModels() {
  loading.value = true;
  const params = {
    pageNum: modelQueryParams.value.pageNum,
    pageSize: modelQueryParams.value.pageSize,
    modelType: modelQueryParams.value.modelType,
    'params[types]': '1,2'
  };
  request.get('/ai/dh/model/list', { params }).then(res => {
    modelList.value = res.rows || [];
    modelTotal.value = res.total || 0;
    loading.value = false;
  }).catch(() => { loading.value = false; })
}
function getModelStats() { request.get('/ai/dh/model/stats').then(res => { modelStats.value = res.data }) }
function handleAddModel() { modelForm.value = { id: null, modelName: '', modelType: 1, modelCode: '', previewUrl: '', videoUrl: '', provider: 'Aliyun', status: 1, isAutoCreate: false }; modelOpen.value = true; }
function handleEditModel(item) { modelForm.value = { ...item }; modelOpen.value = true; }
function submitModel() {
  if (modelForm.value.id) {
    request.put('/ai/dh/model', modelForm.value).then(res => {
      ElMessage.success("形象资产已更新");
      modelOpen.value = false;
      getModels();
    })
  } else {
    if (modelForm.value.isAutoCreate) {
      // 调用云端训练/创建接口
      const params = {
        type: 'avatar',
        name: modelForm.value.modelName,
        imageUrl: modelForm.value.previewUrl,
        videoUrl: modelForm.value.videoUrl,
        orientation: 1 // 默认竖屏
      };
      request.post('/ai/dh/model/train-jobs', params).then(res => {
        ElMessage.success("云端创建任务已提交，请在任务中心关注进度");
        modelOpen.value = false;
        getModels();
      })
    } else {
      request.post('/ai/dh/model', modelForm.value).then(res => {
        ElMessage.success("形象资产已创建");
        modelOpen.value = false;
        getModels();
      })
    }
  }
}
function handleDeleteModel(item) {
  if (item.status === 0) {
    return ElMessage.warning("该资产正在训练中，暂时无法删除");
  }
  ElMessageBox.confirm('确定移除该数字形象资产吗？').then(() => {
    request.delete(`/ai/dh/model/${item.id}`).then(() => { ElMessage.success("形象已移除"); getModels(); })
  })
}
function handleUploadSuccess(res) {
  if (res.code === 200) {
    modelForm.value.previewUrl = res.url;
    ElMessage.success("图片上传成功");
  } else {
    ElMessage.error("上传失败: " + res.msg);
  }
}
function getProjects() { request.get('/ai/dh/project/list').then(res => { projectList.value = res.rows || [] }) }

function handleProjectSelect(row) {
  request.get(`/ai/dh/project/${row.id}`).then(res => {
    currentProject.value = res.data;
    scenes.value = (res.data.scenes || []).map(s => {
      if (s.styleConfig) {
        try {
          const cfg = JSON.parse(s.styleConfig);
          s.texts = Array.isArray(cfg) ? cfg : (cfg.texts || []);
        } catch(e) {
          s.texts = [];
        }
      } else {
        s.texts = s.texts || [];
      }
      return s;
    });
    if (res.data.videoConfig) { try { videoConfig.value = JSON.parse(res.data.videoConfig) } catch(e) {} }
  })
}

function createProjectWithModel(model) {
  const name = `Project_${model.modelName}_${Date.now().toString().slice(-4)}`
  request.post('/ai/dh/project', { projectName: name, modelId: model.id, status: 0 }).then(res => {
    ElMessage.success("创作空间已就绪"); activeTab.value = 'project'; getProjects()
    setTimeout(() => { const newP = projectList.value.find(p => p.projectName === name); if (newP) handleProjectSelect(newP) }, 500)
  })
}

function handleCreateProject() {
  ElMessageBox.prompt('请输入项目名称', '新建项目', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    inputPattern: /\S+/,
    inputErrorMessage: '名称不能为空',
    inputValue: "新剧本_" + Date.now().toString().slice(-4)
  }).then(({ value }) => {
    request.post('/ai/dh/project', { projectName: value, status: 0 }).then(() => { 
      ElMessage.success("新剧本已创建"); 
      getProjects() 
    })
  }).catch(() => {})
}

function handleRenameProject(p) {
  ElMessageBox.prompt('请输入新的项目名称', '重命名项目', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    inputPattern: /\S+/,
    inputErrorMessage: '名称不能为空',
    inputValue: p.projectName
  }).then(({ value }) => {
    request.put('/ai/dh/project', { ...p, projectName: value }).then(() => { 
      ElMessage.success("名称已修改"); 
      getProjects();
      if (currentProject.value?.id === p.id) {
        currentProject.value.projectName = value;
      }
    })
  }).catch(() => {})
}

function saveProject() {
  const data = { ...currentProject.value, scenes: scenes.value, videoConfig: JSON.stringify(videoConfig.value) }
  request.put('/ai/dh/project', data).then(() => ElMessage.success("项目存档成功"))
}

function submitRender() {
  if (!scenes.value.length) return ElMessage.warning("请至少添加一个分镜")
  ElMessageBox.confirm('提交渲染将排队进入 GPU 渲染队列，预计耗时 10 分钟。是否继续？').then(() => {
    request.post(`/ai/dh/project/render/${currentProject.value.id}`).then(() => { 
      ElMessage.success("渲染指令已下达，可在任务中心查看进度")
      getProjects() 
    })
  })
}

function goToTaskCenter() {
  router.push(getAppPath('/thirdParty/task'))
}

function handleDeleteProject(p) {
  ElMessageBox.confirm('确定永久删除该工程吗？').then(() => {
    request.delete(`/ai/dh/project/${p.id}`).then(() => { ElMessage.success("工程已移除"); if(currentProject.value?.id === p.id) currentProject.value = null; getProjects(); })
  })
}

function addScene() { scenes.value.push({ contentText: '', backgroundUrl: '', texts: [] }) }
function removeScene(index) { scenes.value.splice(index, 1) }
function statusClass(s) { return { 2: 'is-done', 1: 'is-running' }[s] || 'is-draft' }

// 素材管理
function getMaterials() { materialLoading.value = true; request.get('/ai/dh/material/list').then(res => { materialList.value = res.data || []; materialLoading.value = false; }) }
function handleMaterialSelection(val) { selectedMaterials.value = val }
function handleMaterialUpload() { 
  ElMessage.success('素材上传成功'); 
  getMaterials(); 
  getMaterialStats(); 
}
function deleteMaterial(row) { 
  ElMessageBox.confirm('确定要永久删除该素材吗？', '系统提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    request.delete('/ai/dh/material/' + row.id).then(() => { 
      ElMessage.success('删除成功'); 
      getMaterials(); 
      getMaterialStats(); 
    })
  }).catch(() => {})
}
function batchDeleteMaterials() { 
  const ids = selectedMaterials.value.map(item => item.id);
  ElMessageBox.confirm(`确定要批量删除选中的 ${ids.length} 个素材吗？`, '警告', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    // 假设后端支持批量删除接口，或者通过多个请求处理
    // 这里先调用单个删除的逻辑演示，或提示尚未实现的逻辑
    Promise.all(ids.map(id => request.delete('/ai/dh/material/' + id))).then(() => {
      ElMessage.success('批量删除成功');
      getMaterials();
      getMaterialStats();
    })
  }).catch(() => {})
}
function handleMatting(row) {
  request.post(`/ai/dh/material/matting/${row.id}`).then(res => {
    ElMessage.success(res.msg);
    getMaterials(); // 立即刷新素材状态
  });
}

const previewVisible = ref(false)
const previewItem = ref({})

function previewMatting(row) {
  previewItem.value = row;
  previewVisible.value = true;
}
function previewProject(p) {
  previewItem.value = {
    type: 'video',
    mattingResult: p.params.videoUrl,
    name: p.projectName
  };
  previewVisible.value = true;
}
function selectFromMattingLib() {
  if (!materialList.value.length) {
    getMaterials();
  }
  mattingPickerOpen.value = true;
}
function confirmMattingSelection(item) {
  modelForm.value.previewUrl = item.mattingResult;
  mattingPickerOpen.value = false;
  ElMessage.success("已选取抠像结果作为预览图");
}
function selectVideoFromLib() {
  if (!materialList.value.length) {
    getMaterials();
  }
  videoPickerOpen.value = true;
}
function confirmVideoSelection(item) {
  modelForm.value.videoUrl = item.mattingResult || item.filePath;
  videoPickerOpen.value = false;
  ElMessage.success("已选取视频素材作为训练源");
}
function showGuidelines() { request.get('/ai/dh/material/guidelines').then(res => { ElMessageBox.alert(res.data.content, res.data.title) }) }
function getMaterialStats() { request.get('/ai/dh/material/stats').then(res => { materialStats.value = res.data }) }

// 背景模板
function getTemplates() {
  templateLoading.value = true;
  request.get('/ai/dh/template/list', { params: templateQueryParams.value }).then(res => {
    // 兼容处理：优先读取分页的 rows，否则读取普通的 data
    templateList.value = res.rows || res.data || [];
    templateTotal.value = res.total || templateList.value.length;
    bgTemplateList.value = templateList.value.filter(t => t.templateType === 'background');
    templateLoading.value = false;
  }).catch(() => { templateLoading.value = false; })
}
function handleTemplateAdminAdd() {
  templateForm.value = { id: null, templateName: '', templateType: 'background', url: '', previewUrl: '', status: 1 };
  templateFormOpen.value = true;
}
function submitTemplate() {
  const isEdit = !!templateForm.value.id;
  const method = isEdit ? 'put' : 'post';
  request[method]('/ai/dh/template', templateForm.value).then(() => {
    ElMessage.success(isEdit ? "模板已更新" : "模板已成功上传至云端库");
    templateFormOpen.value = false;
    getTemplates();
  })
}
function handleDeleteTemplate(t) {
  ElMessageBox.confirm('确定移除该模板吗？').then(() => {
    request.delete(`/ai/dh/template/${t.id}`).then(() => {
      ElMessage.success("模板已移除");
      getTemplates();
    })
  })
}
function handleTemplateUpload(res) {
  if (res.code === 200) {
    templateForm.value.url = res.url;
    templateForm.value.previewUrl = res.url;
    ElMessage.success("文件上传成功");
  }
}
function pickBackground(index) { currentSceneIndex.value = index; templateOpen.value = true; if (!bgTemplateList.value.length) getTemplates(); }
function confirmBgTemplate(bg) { scenes.value[currentSceneIndex.value].backgroundUrl = bg.url; templateOpen.value = false; }

// 文字编辑
function addTextToScene(index) {
  if (!scenes.value[index].texts) scenes.value[index].texts = [];
  scenes.value[index].texts.push({ content: '新建文字', x: 50, y: 50, fontSize: 36, color: '#ffffff', zIndex: 10 });
}
function openTextEditor(sIndex, tIndex) {
  currentSceneIndex.value = sIndex; currentTextIndex.value = tIndex;
  currentText.value = scenes.value[sIndex].texts[tIndex];
  textEditorOpen.value = true;
}
function deleteTextLayer() {
  scenes.value[currentSceneIndex.value].texts.splice(currentTextIndex.value, 1);
  textEditorOpen.value = false;
}
function batchApplyStyle(index) {
  const sourceTexts = JSON.parse(JSON.stringify(scenes.value[index].texts || []));
  scenes.value.forEach((scene, i) => {
    if (i !== index) scene.texts = JSON.parse(JSON.stringify(sourceTexts));
  });
  request.post(`/ai/dh/project/${currentProject.value.id}/scenes/batch-apply`, {}).then(() => {
     ElMessage.success("样式与文本已批量应用至所有场景");
  });
}

function submitRemix() {
  ElMessage.success("已创建录播变身工程！正在跳转...");
  remixWizardOpen.value = false;
  setTimeout(() => { remixStep.value = 0; }, 500);
}

function getVoiceTasks() {
  voiceLoading.value = true;
  request.get('/ai/dh/model/voice-profiles/tasks').then(res => {
    voiceTaskList.value = res.rows || [];
    voiceLoading.value = false;
  }).catch(() => { voiceLoading.value = false; });
}

function handlePlayVoice(v) {
  if (!v.outputResult) return ElMessage.warning("该任务暂无试听文件");
  
  let playUrl = v.outputResult;
  // 兼容逻辑：如果是旧的 `.vop` 模型任务，自动映射到样音
  if (v.outputResult.endsWith('.vop') || v.outputResult.endsWith('.bin')) {
    ElMessage.info("检测到旧版声纹模型，正在使用通用样音为您演示...");
    playUrl = "https://assets.mixkit.co/active_storage/sfx/2869/2869-preview.mp3";
  }

  const audio = new Audio(playUrl);
  audio.play().then(() => {
    ElMessage.info(`正在试听: ${v.taskName}`);
  }).catch((e) => {
    console.error("Audio play error:", e);
    ElMessage.error("播放失败：链接已失效或浏览器暂不支持此音频格式");
  });
}

function getVoiceModels() {
  // 加载已训练成功的声纹 (modelType=3, status=1)
  request.get('/ai/dh/model/list', { params: { modelType: 3, status: 1 } }).then(res => {
    voiceModelList.value = res.rows || [];
  })
}

let pollTimer = null;
onMounted(() => { 
  getModels(); 
  getProjects(); 
  getVoiceTasks(); 
  getVoiceModels(); 
  getModelStats();
  getMaterials();
  getMaterialStats();
  getTemplates();

  pollTimer = setInterval(() => {
    if (activeTab.value === 'material') {
      getMaterials();
    }
    // 声纹任务也需要轮询，因为它在侧边栏显示
    getVoiceTasks();
  }, 10000);
})

onUnmounted(() => {
  if (pollTimer) clearInterval(pollTimer);
})
</script>

<style scoped>
/* 核心容器 - 深邃暗黑背景 */
.dh-studio-wrapper {
  background: #0b0f1a;
  min-height: calc(100vh - 84px);
  padding: 0;
  color: #f3f4f6;
  font-family: 'Inter', 'PingFang SC', sans-serif;
}

/* Tab 导航美化 */
.studio-tabs :deep(.el-tabs__header) {
  margin: 0;
  background: rgba(17, 24, 39, 0.8);
  backdrop-filter: blur(12px);
  padding: 0 40px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.05);
  position: sticky;
  top: 0;
  z-index: 100;
}

.studio-tabs :deep(.el-tabs__nav-wrap::after) {
  display: none;
}

.studio-tabs :deep(.el-tabs__active-bar) {
  height: 3px;
  border-radius: 3px;
  background: linear-gradient(90deg, #3b82f6, #8b5cf6);
  box-shadow: 0 0 12px rgba(59, 130, 246, 0.5);
}

.studio-tabs :deep(.el-tabs__item) {
  height: 64px;
  color: #9ca3af;
  font-weight: 600;
  font-size: 15px;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.studio-tabs :deep(.el-tabs__item.is-active) {
  color: #fff;
  text-shadow: 0 0 10px rgba(59, 130, 246, 0.3);
}

.tab-pill {
  display: flex;
  align-items: center;
  gap: 10px;
}

.tab-pill .el-icon {
  font-size: 18px;
}

/* 形象资源中心 */
.model-browser {
  padding: 40px 60px;
  max-width: 1600px;
  margin: 0 auto;
  display: flex;
  gap: 60px;
}

.browser-sidebar {
  width: 300px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.browser-main {
  flex: 1;
}

.stats-glass-card {
  background: linear-gradient(135deg, rgba(30, 41, 59, 0.6) 0%, rgba(15, 23, 42, 0.6) 100%);
  backdrop-filter: blur(20px);
  border: 1px solid rgba(255, 255, 255, 0.05);
  border-radius: 24px;
  padding: 24px;
  box-shadow: 0 20px 50px rgba(0,0,0,0.3);
}

.stats-header {
  font-size: 13px;
  font-weight: 800;
  color: #64748b;
  text-transform: uppercase;
  letter-spacing: 0.1em;
  margin-bottom: 20px;
}

.stats-content {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
  margin-bottom: 24px;
}

.stat-item .val {
  font-size: 28px;
  font-weight: 900;
  color: #fff;
  font-family: 'Inter', sans-serif;
}

.stat-item .lab {
  font-size: 12px;
  color: #64748b;
  margin-top: 4px;
}

.ai-tip-box {
  background: rgba(59, 130, 246, 0.1);
  border-radius: 12px;
  padding: 12px 16px;
  display: flex;
  gap: 12px;
  align-items: flex-start;
  color: #93c5fd;
  font-size: 12px;
  line-height: 1.5;
}

.ai-tip-box .el-icon {
  font-size: 16px;
  margin-top: 2px;
}

.quick-nav-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px 20px;
  background: #1e293b;
  border-radius: 16px;
  cursor: pointer;
  transition: all 0.3s;
  border: 1px solid transparent;
}

.nav-item:hover {
  background: #2d3a4f;
  border-color: rgba(59, 130, 246, 0.3);
  transform: translateX(8px);
}

.na.voice-item .el-icon {
  font-size: 18px;
  color: #10b981;
}

.matting-preview-box {
  padding: 20px;
  text-align: center;
}

.checkerboard-bg {
  background-image: conic-gradient(#333 90deg, #444 90deg 180deg, #333 180deg 270deg, #444 270deg);
  background-size: 20px 20px;
  border-radius: 8px;
  overflow: hidden;
  min-height: 400px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.preview-media {
  max-width: 100%;
  max-height: 500px;
}

.preview-tips {
  margin-top: 15px;
  color: #999;
  font-size: 13px;
}

.status-cell {
  display: flex;
  align-items: center;
}

.status-none {
  color: rgba(255, 255, 255, 0.3);
  font-size: 12px;
  padding-left: 10px;
}

.mr5 {
  margin-right: 5px;
}

.nav-t {
  font-size: 14px;
  font-weight: 700;
  color: #fff;
}

.nav-d {
  font-size: 11px;
  color: #64748b;
  margin-top: 2px;
}

.mt20 { margin-top: 20px; }
.mt10 { margin-top: 10px; }

.voice-mini-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.voice-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  background: rgba(255, 255, 255, 0.03);
  border-radius: 12px;
  margin-bottom: 8px;
  transition: all 0.3s;
}

.voice-more-link {
  text-align: center;
  font-size: 12px;
  color: #3b82f6;
  padding: 8px;
  cursor: pointer;
  transition: opacity 0.3s;
}

.voice-more-link:hover {
  opacity: 0.8;
  text-decoration: underline;
}

.voice-item .el-icon {
  color: #3b82f6;
  font-size: 16px;
}

.v-name {
  font-size: 13px;
  font-weight: 600;
  color: #e2e8f0;
}

.v-tag {
  font-size: 10px;
  color: #fbbf24;
  margin-top: 2px;
}

.v-tag.is-ready {
  color: #10b981;
}

.browser-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  margin-bottom: 40px;
  padding-bottom: 20px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.05);
}

.title-group .main-t {
  font-size: 32px;
  font-weight: 900;
  letter-spacing: -0.02em;
  background: linear-gradient(135deg, #fff 0%, #94a3b8 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}

.title-group .sub-t {
  display: block;
  margin-top: 8px;
  color: #64748b;
  font-size: 14px;
}

.studio-filter :deep(.el-radio-button__inner) {
  background: #1e293b;
  border-color: #334155;
  color: #94a3b8;
  font-weight: 600;
}

.studio-filter :deep(.el-radio-button__original-radio:checked + .el-radio-button__inner) {
  background: #3b82f6;
  border-color: #3b82f6;
  color: #fff;
  box-shadow: -1px 0 0 0 #3b82f6;
}

.model-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: 32px;
}

.actor-card {
  background: #1e293b;
  border-radius: 20px;
  overflow: hidden;
  cursor: pointer;
  transition: all 0.4s cubic-bezier(0.175, 0.885, 0.32, 1.275);
  border: 1px solid rgba(255, 255, 255, 0.03);
  box-shadow: 0 10px 30px -10px rgba(0, 0, 0, 0.5);
}

.actor-card:hover {
  transform: translateY(-12px) scale(1.02);
  border-color: rgba(59, 130, 246, 0.4);
  box-shadow: 0 20px 40px -15px rgba(59, 130, 246, 0.2);
}

.actor-poster {
  position: relative;
  height: 320px;
}

.actor-poster :deep(.el-image) {
  width: 100%;
  height: 100%;
}

.actor-overlay {
  position: absolute;
  inset: 0;
  background: linear-gradient(to top, rgba(0, 0, 0, 0.8) 0%, transparent 60%);
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: all 0.3s ease;
  backdrop-filter: blur(0px);
}

.actor-card:hover .actor-overlay {
  opacity: 1;
  backdrop-filter: blur(2px);
}

.actor-meta {
  padding: 16px 20px;
  background: #1e293b;
}

.actor-name {
  font-size: 16px;
  font-weight: 700;
  color: #fff;
}

.actor-tag {
  font-size: 12px;
  color: #3b82f6;
  margin-top: 4px;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.05em;
}

/* 工作台布局 */
.studio-layout {
  display: flex;
  height: calc(100vh - 148px);
}

/* 左侧：工程档案 */
.studio-sidebar {
  width: 320px;
  background: #0f172a;
  border-right: 1px solid rgba(255, 255, 255, 0.05);
  display: flex;
  flex-direction: column;
}

.sidebar-top {
  padding: 24px 20px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.sidebar-top .t {
  font-size: 13px;
  font-weight: 800;
  color: #64748b;
  text-transform: uppercase;
  letter-spacing: 0.1em;
}

.project-archive {
  flex: 1;
}

.archive-item {
  display: flex;
  align-items: center;
  padding: 18px 20px;
  gap: 16px;
  cursor: pointer;
  transition: all 0.2s ease;
  border-bottom: 1px solid rgba(255, 255, 255, 0.02);
  position: relative;
}

.archive-item:hover {
  background: rgba(30, 41, 59, 0.5);
}

.archive-item.is-active {
  background: linear-gradient(90deg, rgba(59, 130, 246, 0.15) 0%, transparent 100%);
}

.archive-item.is-active::before {
  content: '';
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 4px;
  background: #3b82f6;
  box-shadow: 2px 0 8px rgba(59, 130, 246, 0.5);
}

.p-status {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  flex-shrink: 0;
  box-shadow: 0 0 8px currentColor;
}

.p-status.is-done { background: #10b981; color: rgba(16, 185, 129, 0.4); }
/* 状态小圆点脉冲效果 */
@keyframes pulse-status {
  0% { box-shadow: 0 0 0 0 rgba(245, 158, 11, 0.4); }
  70% { box-shadow: 0 0 0 6px rgba(245, 158, 11, 0); }
  100% { box-shadow: 0 0 0 0 rgba(245, 158, 11, 0); }
}

.p-status.is-running { 
  background: #f59e0b; 
  color: #f59e0b;
  animation: pulse-status 2s infinite;
}

.p-info {
  flex: 1;
  overflow: hidden;
}

.p-name {
  font-size: 14px;
  font-weight: 600;
  color: #e2e8f0;
  white-space: nowrap;
  text-overflow: ellipsis;
  overflow: hidden;
}

.p-date {
  font-size: 11px;
  color: #64748b;
  margin-top: 4px;
}

.p-ops {
  display: flex;
  gap: 4px;
  opacity: 0;
  transition: 0.2s;
  margin-left: auto;
}

.archive-item:hover .p-ops {
  opacity: 1;
}

.p-edit {
  color: #94a3b8;
}

.p-edit:hover {
  color: #3b82f6;
}

.p-del {
  color: #94a3b8;
}

.p-del:hover {
  color: #ef4444;
}

/* 右侧：编辑器 */
.studio-main {
  flex: 1;
  background: radial-gradient(circle at top right, #111827, #0b0f1a);
  display: flex;
  flex-direction: column;
}

.editor-header {
  padding: 16px 32px;
  background: rgba(30, 41, 59, 0.6);
  backdrop-filter: blur(10px);
  display: flex;
  justify-content: space-between;
  align-items: center;
  border-bottom: 1px solid rgba(255, 255, 255, 0.05);
}

.project-title {
  display: flex;
  align-items: center;
  gap: 12px;
}

.film-icon {
  font-size: 20px;
  color: #3b82f6;
}

.title-input :deep(.el-input__inner) {
  background: transparent;
  border: none;
  font-size: 18px;
  font-weight: 800;
  color: #fff;
  padding: 0;
  width: auto;
  min-width: 200px;
}

.project-actions {
  display: flex;
  gap: 12px;
}

.project-actions .el-button {
  border-radius: 10px;
  font-weight: 600;
  transition: all 0.3s;
}

.project-actions :deep(.el-button--primary) {
  background: linear-gradient(135deg, #3b82f6, #8b5cf6);
  border: none;
  box-shadow: 0 4px 15px rgba(59, 130, 246, 0.3);
}

.project-actions :deep(.el-button--primary:hover) {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(59, 130, 246, 0.4);
}

/* 配置岛 */
.config-island {
  margin: 24px 32px;
  padding: 20px 28px;
  background: rgba(30, 41, 59, 0.4);
  border-radius: 16px;
  border: 1px solid rgba(255, 255, 255, 0.05);
  display: flex;
  gap: 40px;
  backdrop-filter: blur(20px);
}

.config-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.config-group label {
  font-size: 11px;
  font-weight: 800;
  color: #64748b;
  text-transform: uppercase;
  letter-spacing: 0.05em;
}

.config-group :deep(.el-select .el-input__wrapper) {
  background: rgba(15, 23, 42, 0.6);
  border: 1px solid rgba(255, 255, 255, 0.1);
  box-shadow: none;
  border-radius: 8px;
}

.prosody-config {
  flex: 1;
  max-width: 450px;
}

.prosody-sliders {
  display: flex;
  gap: 20px;
  background: rgba(15, 23, 42, 0.4);
  padding: 8px 16px;
  border-radius: 8px;
  border: 1px solid rgba(255, 255, 255, 0.05);
}

.slider-item {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.slider-item .lab {
  font-size: 10px;
  color: #64748b;
  transform: scale(0.9);
  transform-origin: left;
}

.slider-item :deep(.el-slider__runway) {
  height: 4px;
  margin: 8px 0;
}

.slider-item :deep(.el-slider__button) {
  width: 10px;
  height: 10px;
}

/* 分镜容器 */
.storyboard-container {
  flex: 1;
  overflow-y: auto;
  padding: 0 32px 48px;
}

.timeline-label {
  font-size: 14px;
  font-weight: 800;
  color: #475569;
  margin-bottom: 20px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.timeline-label::after {
  content: '';
  flex: 1;
  height: 1px;
  background: rgba(255, 255, 255, 0.05);
}

.scene-stream {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.scene-card {
  background: #1e293b;
  border-radius: 20px;
  padding: 24px;
  display: flex;
  gap: 24px;
  position: relative;
  border: 1px solid rgba(255, 255, 255, 0.03);
  transition: all 0.3s ease;
}

.scene-card:hover {
  background: #242f44;
  border-color: rgba(59, 130, 246, 0.3);
  box-shadow: 0 10px 30px -5px rgba(0, 0, 0, 0.3);
}

.scene-index {
  position: absolute;
  left: -12px;
  top: 50%;
  transform: translateY(-50%);
  width: 28px;
  height: 28px;
  background: #3b82f6;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 900;
  box-shadow: 0 0 15px rgba(59, 130, 246, 0.5);
  border: 2px solid #0b0f1a;
}

.scene-body {
  flex: 1;
  display: flex;
  gap: 24px;
}

.script-area {
  flex: 1;
}

.script-label {
  font-size: 12px;
  font-weight: 700;
  color: #94a3b8;
  margin-bottom: 10px;
}

.script-area :deep(.el-textarea__inner) {
  background: rgba(15, 23, 42, 0.5);
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 12px;
  color: #e2e8f0;
  font-size: 14px;
  line-height: 1.6;
  padding: 12px 16px;
}

.visual-area {
  width: 240px;
}

.bg-card {
  width: 100%;
  height: 135px;
  background: #0f172a;
  border-radius: 12px;
  border: 2px dashed rgba(255, 255, 255, 0.1);
  position: relative;
  overflow: hidden;
  cursor: pointer;
  transition: 0.3s;
}

.bg-card:hover {
  border-color: #3b82f6;
  background: #111a2e;
}

.bg-empty {
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: #64748b;
}

.bg-empty .el-icon {
  font-size: 24px;
}

.bg-empty span {
  font-size: 12px;
  font-weight: 600;
}

.bg-edit-mask {
  position: absolute;
  inset: 0;
  background: rgba(59, 130, 246, 0.4);
  backdrop-filter: blur(4px);
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: 0.3s;
}

.bg-card:hover .bg-edit-mask {
  opacity: 1;
}

.scene-ops {
  display: flex;
  align-items: center;
}

/* 插入分镜按钮 */
.add-scene-node {
  height: 60px;
  border: 2px dashed rgba(255, 255, 255, 0.05);
  border-radius: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  color: #64748b;
  cursor: pointer;
  transition: all 0.3s;
}

.add-scene-node:hover {
  background: rgba(59, 130, 246, 0.05);
  border-color: #3b82f6;
  color: #3b82f6;
}

.add-scene-node .el-icon {
  font-size: 18px;
}

.add-scene-node span {
  font-weight: 700;
  font-size: 14px;
}

/* 空状态 */
.studio-empty {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.studio-empty :deep(.el-empty__description p) {
  color: #64748b;
  font-weight: 600;
}

/* 滚动条美化 */
::-webkit-scrollbar {
  width: 6px;
}

::-webkit-scrollbar-track {
  background: transparent;
}

::-webkit-scrollbar-thumb {
  background: rgba(255, 255, 255, 0.1);
  border-radius: 10px;
}

::-webkit-scrollbar-thumb:hover {
  background: rgba(255, 255, 255, 0.2);
}
.header-ops { display: flex; align-items: center; }
.mr20 { margin-right: 20px; }
.ml10 { margin-left: 10px; }
.mb20 { margin-bottom: 20px; }
.url-upload-group { display: flex; align-items: center; width: 100%; }
.alert-content { font-size: 12px; line-height: 1.6; color: #475569; }
.premium-link { color: #3b82f6; font-weight: 700; text-decoration: none; border-bottom: 1px dashed #3b82f6; transition: 0.3s; }
.premium-link:hover { color: #2563eb; border-bottom-style: solid; }
.actor-actions { 
  position: absolute; 
  top: 15px; 
  right: 15px; 
  display: flex; 
  gap: 12px; 
  z-index: 10;
}

.actor-actions .action-btn { 
  color: #fff; 
  background: rgba(15, 23, 42, 0.7) !important; 
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border: 1.5px solid rgba(255, 255, 255, 0.2) !important;
  box-shadow: 0 4px 15px rgba(0, 0, 0, 0.4);
  width: 36px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1); 
  border-radius: 50% !important;
}

.actor-actions .action-btn:hover { 
  background: #3b82f6 !important; 
  border-color: #93c5fd !important;
  transform: scale(1.15) rotate(5deg); 
  box-shadow: 0 8px 25px rgba(59, 130, 246, 0.5);
}

.actor-actions .is-delete:hover {
  background: #ef4444 !important;
  border-color: #fca5a5 !important;
  box-shadow: 0 8px 25px rgba(239, 68, 68, 0.5);
}

.actor-actions .action-btn:active {
  transform: scale(0.95);
}

.pagination-glass-container {
  margin-top: 40px;
  display: flex;
  justify-content: center;
  background: rgba(15, 23, 42, 0.4);
  backdrop-filter: blur(20px);
  padding: 15px 30px;
  border-radius: 50px;
  border: 1px solid rgba(255, 255, 255, 0.05);
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.2);
}

.pagination-glass-container :deep(.el-pagination.is-background .el-pager li:not(.is-active)) {
  background-color: rgba(255, 255, 255, 0.05);
  color: #94a3b8;
}

.pagination-glass-container :deep(.el-pagination.is-background .btn-prev),
.pagination-glass-container :deep(.el-pagination.is-background .btn-next) {
  background-color: rgba(255, 255, 255, 0.05);
  color: #94a3b8;
}

.pagination-glass-container :deep(.el-pagination__total),
.pagination-glass-container :deep(.el-pagination__jump) {
  color: #64748b;
}

/* 深色表格深度美化 */
.table-card {
  background: rgba(15, 23, 42, 0.4);
  backdrop-filter: blur(20px);
  border: 1px solid rgba(255, 255, 255, 0.05);
  border-radius: 20px;
  padding: 10px;
  margin-top: 20px;
  overflow: hidden;
}

.studio-table {
  background-color: transparent !important;
  --el-table-bg-color: transparent;
  --el-table-tr-bg-color: transparent;
  --el-table-header-bg-color: transparent;
  --el-table-row-hover-bg-color: rgba(59, 130, 246, 0.08);
  --el-table-border-color: rgba(255, 255, 255, 0.05);
  --el-table-text-color: #94a3b8;
  --el-table-header-text-color: #64748b;
  color: #94a3b8;
}

.studio-table :deep(.el-table__inner-wrapper::before) {
  display: none;
}

.studio-table :deep(.el-table__cell) {
  padding: 16px 0;
}

.material-name-cell {
  font-weight: 600;
  color: #f1f5f9;
}

.studio-table :deep(.el-button.is-link) {
  font-weight: 600;
  font-size: 13px;
}

/* 抠像状态专项美化 */
.status-tag-wrapper {
  display: flex;
  justify-content: center;
  align-items: center;
}

.status-premium-tag {
  height: 32px;
  line-height: 30px;
  padding: 0 16px;
  border-radius: 20px;
  border-width: 1.5px;
  font-weight: 600;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.tag-inner {
  display: flex;
  align-items: center;
  gap: 8px; /* 图标与文字的标准间距 */
}

.tag-inner .el-icon {
  font-size: 16px;
}

.status-text {
  font-size: 13px;
  letter-spacing: 0.5px;
}

.status-none-box {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: #64748b;
  font-size: 13px;
  font-weight: 500;
}

.status-none-box .dot {
  width: 6px;
  height: 6px;
  background-color: #475569;
  border-radius: 50%;
  display: inline-block;
}

.status-premium-tag:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.2);
}

/* 抠像预览美化 */
.matting-preview-box {
  padding: 10px;
}

.checkerboard-bg {
  width: 100%;
  min-height: 450px;
  /* 经典的透明图层棋盘格背景 */
  background-image: linear-gradient(45deg, #1e293b 25%, transparent 25%),
    linear-gradient(-45deg, #1e293b 25%, transparent 25%),
    linear-gradient(45deg, transparent 75%, #1e293b 75%),
    linear-gradient(-45deg, transparent 75%, #1e293b 75%);
  background-size: 20px 20px;
  background-position: 0 0, 0 10px, 10px -10px, -10px 0px;
  background-color: #0f172a;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  border: 1px solid rgba(255, 255, 255, 0.1);
}

.preview-media {
  max-width: 100%;
  max-height: 600px;
  object-fit: contain;
}

.preview-tips {
  margin-top: 16px;
  color: #94a3b8;
  font-size: 13px;
  text-align: center;
  font-style: italic;
}

/* 抠像库选择器样式 */
.matting-picker-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
  padding: 10px;
  max-height: 500px;
  overflow-y: auto;
}

.picker-item {
  position: relative;
  border-radius: 12px;
  overflow: hidden;
  cursor: pointer;
  border: 2px solid transparent;
  transition: all 0.3s;
  background: #1e293b;
}

.picker-item:hover {
  transform: translateY(-4px);
  border-color: #3b82f6;
}

.picker-img {
  width: 100%;
  height: 120px;
  display: block;
}

.picker-name {
  padding: 8px;
  font-size: 12px;
  color: #f1f5f9;
  text-align: center;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.picker-mask {
  position: absolute;
  inset: 0;
  background: rgba(59, 130, 246, 0.4);
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: 0.3s;
}

.picker-item:active .picker-mask {
  opacity: 1;
}

.picker-mask .el-icon {
  font-size: 24px;
  color: #fff;
}

/* 模板资产管理预览美化 */
.avatar-uploader :deep(.el-upload) {
  border: 1px dashed rgba(255, 255, 255, 0.2);
  border-radius: 12px;
  cursor: pointer;
  position: relative;
  overflow: hidden;
  transition: all 0.3s;
  width: 240px;
  height: 135px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(15, 23, 42, 0.4);
}

.avatar-uploader :deep(.el-upload:hover) {
  border-color: #3b82f6;
  background: rgba(59, 130, 246, 0.1);
}

.avatar-uploader-icon {
  font-size: 28px;
  color: #8c939d;
}

.avatar {
  width: 100%;
  height: 100%;
  object-fit: contain;
  display: block;
}
</style>
