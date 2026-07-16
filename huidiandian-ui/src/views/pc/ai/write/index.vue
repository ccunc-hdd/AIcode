<template>
  <div class="workbench-container">
    <!-- 顶部导航栏 -->
    <div class="workbench-header">
      <div class="header-left">
        <el-icon class="back-icon" @click="handleBack">
          <ArrowLeft />
        </el-icon>
        <span class="workbench-title">页面模板设计工作台</span>
        <el-tag v-if="currentVersion" class="version-tag" style="margin-left: 12px; background: rgba(255,255,255,0.15); border: 1px solid rgba(255,255,255,0.25); color: white;">
          当前版本: {{ currentVersion }}
        </el-tag>
      </div>
      <div class="header-actions">
        <el-button type="primary" bg class="action-btn" icon="View" @click="handlePreview(form)">预览</el-button>
        <el-dropdown trigger="click">
          <el-button type="primary" bg class="action-btn" icon="Position">
            发布任务 <el-icon class="el-icon--right"><arrow-down /></el-icon>
          </el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item icon="MagicStick" @click="handlePublishTest(form)">编译测试版</el-dropdown-item>
              <el-dropdown-item icon="Position" @click="handlePublish(form)">正式编译发布</el-dropdown-item>
              <el-dropdown-item icon="Document" @click="handleVersionHistory(form)">历史版本</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
        <el-button type="primary" bg class="action-btn" :icon="form.terminalType === 'pc' ? 'Cellphone' : 'Monitor'"
          @click="handleTerminalSwitch">
          {{ form.terminalType === 'pc' ? '移动端' : '电脑端' }}
        </el-button>
      </div>
    </div>

    <div class="workbench-body">
      <!-- 左侧基础配置 -->
      <div class="workbench-aside">
        <div class="aside-header">
          <el-icon>
            <Setting />
          </el-icon>
          <span>基础信息配置</span>
        </div>
        <div class="aside-content">
          <el-form :model="form" label-position="top" class="config-form">
            <el-form-item label="文件名">
              <el-input v-model="form.pageName" placeholder="页面显示名称" />
            </el-form-item>
            <el-form-item label="模板名称">
              <el-input v-model="form.pageCode" readonly class="readonly-input" />
            </el-form-item>
            <el-form-item label="模板类型">
              <el-tree-select v-model="form.pageCategory" :data="categoryOptions"
                :props="{ children: 'children' }" value-key="id" placeholder="请选择类型" check-strictly
                clearable style="width: 100%" />
            </el-form-item>
            <el-form-item label="适配终端">
              <el-select v-model="form.terminalType" disabled style="width: 100%">
                <el-option label="电脑端" value="pc" />
                <el-option label="移动端" value="mobile" />
              </el-select>
            </el-form-item>
            <el-form-item label="功能类型">
              <el-tree-select v-model="form.pageFunctionType" :data="pageFuncOptions"
                :props="{ children: 'children' }" value-key="id" placeholder="请选择功能" check-strictly
                clearable style="width: 100%" />
            </el-form-item>
            <el-form-item label="当前版本">
              <el-input :model-value="currentVersion || '未发布'" readonly class="readonly-input">
                <template #prefix>
                  <el-icon><Document /></el-icon>
                </template>
              </el-input>
            </el-form-item>
          </el-form>
        </div>
      </div>

      <!-- 右侧主内容区 -->
      <div class="workbench-main">
        <div class="main-tabs">
          <div v-for="(tab, index) in steps" :key="index" class="tab-item" :class="{ active: currentStep === index }"
            @click="currentStep = index">
            {{ index + 1 }}、{{ tab }}
          </div>
          <div class="tab-extra">
            <el-icon class="full-screen">
              <FullScreen />
            </el-icon>
          </div>
        </div>

        <div class="main-actions">
          <el-button v-if="currentStep > 0" icon="ArrowLeft" @click="handlePrev">上一步</el-button>
          <el-button type="primary" icon="DocumentChecked" @click="handleSave">保存</el-button>
          <el-button v-if="currentStep === 1" type="warning" plain icon="MagicStick" @click="handleOptimizeRequirement">
            优化需求
          </el-button>
          <el-button v-if="currentStep === 2" type="primary" plain icon="EditPen" @click="handleWriteCode">
            编写代码
          </el-button>
          <el-button v-if="currentStep === 2" type="danger" plain icon="Cpu" :loading="agentRunning" @click="handleRunAgent">
            AI一键编写
          </el-button>
          <el-button v-if="currentStep === 2" type="warning" plain icon="MagicStick" @click="handlePageOptimize">
            页面优化
          </el-button>

          <el-button v-if="currentStep < steps.length - 1" type="primary" class="next-btn" @click="handleNext">
            下一步 <el-icon>
              <ArrowRight />
            </el-icon>
          </el-button>
        </div>

        <div class="main-editor">
          <!-- 步骤 0: 需求概要 -->
          <div v-if="currentStep === 0" class="step-content">
            <el-input v-model="form.remark" type="textarea" :rows="18" placeholder="请输入需求概要内容..."
              class="content-textarea" />
          </div>

          <!-- 步骤 1: 需求分析 -->
          <div v-if="currentStep === 1" class="step-content">
            <el-input v-model="form.pageDescription" type="textarea" :rows="18" placeholder="请输入需求分析结果..."
              class="content-textarea" />
          </div>

          <!-- 步骤 2: 代码编写 -->
          <div v-if="currentStep === 2" class="step-content">
            <el-input v-model="form.vueSource" type="textarea" :rows="18" placeholder="这里是代码编写区域..."
              class="content-textarea" />
          </div>

          <!-- 步骤 3: 组件开发 -->
          <div v-if="currentStep === 3" class="step-content">
            <div class="service-list-container">
              <div class="section-title">
                <div class="title-left">
                  <el-icon>
                    <Connection />
                  </el-icon>
                  <span>关联本页面的数据接口 (自定义SQL)</span>
                </div>
                <div class="title-right" style="display: flex; gap: 10px;">
                  <el-button type="primary" icon="Plus" @click="handleAddService">新增数据服务</el-button>
                  <el-button type="success" plain icon="EditPen" @click="handleOpenSmartWriteService">智能编写数据服务</el-button>
                  <el-button type="primary" plain icon="MagicStick" @click="handleOpenDevWizard">动态接口开发</el-button>
                  <el-input v-model="serviceQueryParams.code" placeholder="搜索服务编码" clearable prefix-icon="Search"
                    style="width: 240px" @clear="handleServiceQuery" @keyup.enter="handleServiceQuery">
                    <template #append>
                      <el-button icon="Search" @click="handleServiceQuery" />
                    </template>
                  </el-input>
                </div>
              </div>

              <el-table v-loading="serviceLoading" :data="associatedServices" border stripe style="width: 100%">
                <el-table-column label="服务名称" prop="name" show-overflow-tooltip />
                <el-table-column label="服务编码" prop="code" width="180" />
                <el-table-column label="状态" width="100" align="center">
                  <template #default="scope">
                    <el-tag :type="scope.row.status === '0' ? 'success' : 'danger'">
                      {{ scope.row.status === '0' ? '正常' : '停用' }}
                    </el-tag>
                  </template>
                </el-table-column>
                <el-table-column label="缓存" width="80" align="center">
                  <template #default="scope">
                    <el-icon :color="scope.row.isCache === '1' ? '#67C23A' : '#909399'">
                      <CircleCheckFilled v-if="scope.row.isCache === '1'" />
                      <CircleCloseFilled v-else />
                    </el-icon>
                  </template>
                </el-table-column>
                <el-table-column label="限流" width="80" align="center">
                  <template #default="scope">
                    <el-icon :color="scope.row.isLimit === '1' ? '#E6A23C' : '#909399'">
                      <WarningFilled v-if="scope.row.isLimit === '1'" />
                      <CircleCloseFilled v-else />
                    </el-icon>
                  </template>
                </el-table-column>
                <el-table-column label="创建时间" prop="createTime" width="160">
                  <template #default="scope">
                    <span>{{ parseTime(scope.row.createTime, '{y}-{m}-{d}') }}</span>
                  </template>
                </el-table-column>
                <el-table-column label="操作" width="260" align="center" class-name="small-padding fixed-width">
                  <template #default="scope">
                    <el-button link type="primary" icon="VideoPlay" @click="handleTestService(scope.row)">测试</el-button>
                    <el-button link type="primary" icon="DocumentCopy" @click="handleCopyServiceUsage(scope.row)">复制调用</el-button>
                    <el-button link type="primary" icon="Edit" @click="handleEditService(scope.row)">修改</el-button>
                    <el-button link type="danger" icon="Delete" @click="handleDeleteService(scope.row)">删除</el-button>
                  </template>
                </el-table-column>
              </el-table>

              <pagination v-show="serviceTotal > 0" :total="serviceTotal" v-model:page="serviceQueryParams.pageNum"
                v-model:limit="serviceQueryParams.pageSize" @pagination="getAssociatedServices"
                class="service-pagination" />

              <div v-if="!associatedServices.length && !serviceLoading" class="empty-service">
                <el-empty description="暂无关联的自定义SQL数据接口" :image-size="100" />
              </div>
            </div>
          </div>

          <!-- 步骤 4: 前后端开发 -->
          <div v-if="currentStep === 4" class="step-content">
            <div class="placeholder-box" style="flex-direction: column; gap: 20px;">
              <el-icon :size="60" color="#e6e9f0">
                <MagicStick />
              </el-icon>
              <div style="text-align: center; max-width: 650px;">
                <p style="margin-bottom: 15px; color: #606266;">点击下方按钮获取“前后端开发”提示词，将提示词复制到AI开发工具中实现前后端开发</p>
                <el-alert
                  title="导出说明"
                  type="info"
                  :description="exportDescription"
                  show-icon
                  :closable="false"
                  style="margin-bottom: 25px; text-align: left; line-height: 1.6;"
                />
                <div style="display: flex; justify-content: center; gap: 15px;">
                  <el-button type="primary" size="large" icon="MagicStick" @click="handleGetPrompt">获取提示词</el-button>
                  <el-button type="success" size="large" icon="Download" @click="handleExportVue">导出Vue页面</el-button>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 通用 AI 推荐对话框 -->
    <AiRecommendDialog v-model="aiDialog.open" :title="aiDialog.title" :prompt-params="aiDialog.promptParams"
      :show-result="aiDialog.showResult" :alert-config="aiDialog.alertConfig" @confirm="aiDialog.onConfirm" />

    <!-- 发布对话框 -->
    <el-dialog title="发布新版本" v-model="publishOpen" width="500px" append-to-body>
      <el-form ref="publishRef" :model="publishForm" :rules="publishRules" label-width="120px">
        <el-form-item label="目标页面" prop="pageCode">
          <el-input v-model="publishForm.pageCode" disabled />
        </el-form-item>
        <el-form-item label="发布版本号" prop="versionNum">
          <el-input v-model="publishForm.versionNum" placeholder="如: v1.0.0" />
        </el-form-item>
        <el-form-item label="绑定路由路径" prop="routePath">
          <el-input v-model="publishForm.routePath" placeholder="系统自动生成" disabled />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitPublish" :loading="publishing">发 布</el-button>
          <el-button @click="publishOpen = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 历史版本对话框 -->
    <el-dialog title="历史版本管理" v-model="versionOpen" width="800px" append-to-body>
      <el-table v-loading="versionLoading" :data="versionList">
        <el-table-column label="版本号" align="center" prop="versionNum" />
        <el-table-column label="产物路径" align="center" prop="modulePath" show-overflow-tooltip />
        <el-table-column label="发布时间" align="center" prop="createTime" width="180">
          <template #default="scope">
            <span>{{ parseTime(scope.row.createTime) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-button link type="warning" icon="RefreshLeft" @click="handleRollback(scope.row)">回退到此版本</el-button>
          </template>
        </el-table-column>
      </el-table>
      <pagination v-show="versionTotal > 0" :total="versionTotal" v-model:page="versionQueryParams.pageNum"
        v-model:limit="versionQueryParams.pageSize" @pagination="getVersionList" />
    </el-dialog>

    <!-- 静态转动态 向导对话框 -->
    <el-dialog title="静态转动态" v-model="wizardOpen" width="1000px" append-to-body custom-class="wizard-dialog">
      <div class="wizard-header">
        <div class="wizard-steps">
          <div v-for="(s, i) in wizardSteps" :key="i" class="wizard-step-item"
            :class="{ active: currentWizardStep >= i, current: currentWizardStep === i }">
            <div class="step-num">{{ i + 1 }}</div>
            <div class="step-text">{{ s }}</div>
            <div v-if="i < wizardSteps.length - 1" class="step-line"></div>
          </div>
        </div>
      </div>

      <div class="wizard-body">
        <div class="step-indicator" style="display: flex; align-items: center; justify-content: space-between; width: 100%;">
          <div style="display: flex; align-items: center;">
            <el-icon>
              <Document />
            </el-icon>
            <span style="margin-left: 5px;">第 {{ currentWizardStep + 1 }} 步：{{ wizardSteps[currentWizardStep] }}</span>
            <el-tag v-if="currentWizardStep < 6" type="warning" effect="light" round style="margin-left: 10px;">
              请在同一轮对话中使用
            </el-tag>
          </div>
        </div>

        <!-- 第一步：分析页面映射 -->
        <div v-if="currentWizardStep === 0" class="step-one-container">
          <div class="question-box">
            <div class="box-label">
              <span>提问内容 (第一步：分析页面与字段映射):</span>
              <el-button link type="primary" :icon="CopyDocument" @click="handleCopy(wizardContent)">复制提示词</el-button>
            </div>
            <el-input v-model="wizardContent" type="textarea" :rows="8" placeholder="正在加载提示词内容..."
              class="wizard-textarea" />
          </div>
          <div class="code-box" style="margin-top: 15px;">
            <div class="box-label">映射与分析报告 (请粘贴 AI 返回的分析与字段映射报告...):</div>
            <el-input v-model="wizardAnalysisCode" type="textarea" :rows="12" placeholder="请粘贴 AI 返回的分析与字段映射报告..."
              class="wizard-textarea" />
          </div>
        </div>

        <!-- 第二步：编写业务 SQL -->
        <div v-else-if="currentWizardStep === 1" class="step-two-container">
          <div class="question-box">
            <div class="box-label">
              <span>提问内容 (第二步：编写业务 SQL):</span>
              <el-button link type="primary" :icon="CopyDocument" @click="handleCopy(wizardContent)">复制提示词</el-button>
            </div>
            <el-input v-model="wizardContent" type="textarea" :rows="8" placeholder="正在加载提示词内容..."
              class="wizard-textarea" />
          </div>
          <div class="code-box" style="margin-top: 15px;">
            <div class="box-label">SQL 设计结果 (请粘贴 AI 返回的 SQL 设计结果):</div>
            <el-input v-model="wizardSqlCode" type="textarea" :rows="12" placeholder="请粘贴 AI 返回的业务 SQL 语句设计结果..."
              class="wizard-textarea" />
          </div>
        </div>

        <!-- 第三步：生成 JSON 配置 -->
        <div v-else-if="currentWizardStep === 2" class="step-three-container">
          <div class="question-box">
            <div class="box-label">
              <span>提问内容 (第三步：生成 JSON 配置):</span>
              <el-button link type="primary" :icon="CopyDocument" @click="handleCopy(wizardContent)">复制提示词</el-button>
            </div>
            <el-input v-model="wizardContent" type="textarea" :rows="8" placeholder="正在加载提示词内容..."
              class="wizard-textarea" />
          </div>
          <div class="code-box" style="margin-top: 15px;">
            <div class="box-label">JSON 配置 (请粘贴 AI 返回的 JSON 数据服务配置，或直接点击下一步跳过):</div>
            <el-input v-model="wizardJsonConfig" type="textarea" :rows="12" placeholder="请粘贴 AI 返回的 JSON 配置，第一步可为空..."
              class="wizard-textarea" />
          </div>
        </div>

        <!-- 第四步：生成 Vue 基础脚本 -->
        <div v-else-if="currentWizardStep === 3" class="step-four-container">
          <div class="question-box">
            <div class="box-label">
              <span>提问内容 (第四步：生成 Vue 基础脚本):</span>
              <el-button link type="primary" :icon="CopyDocument" @click="handleCopy(wizardContent)">复制提示词</el-button>
            </div>
            <el-input v-model="wizardContent" type="textarea" :rows="8" placeholder="正在加载提示词内容..."
              class="wizard-textarea" />
          </div>
          <div class="code-box" style="margin-top: 15px;">
            <div class="box-label">Vue 基础脚本 Setup 代码 (请粘贴 AI 返回的 script setup 基础代码):</div>
            <el-input v-model="wizardScriptBaseCode" type="textarea" :rows="12" placeholder="请粘贴 AI 返回的 Vue 基础脚本 setup 代码..."
              class="wizard-textarea" />
          </div>
        </div>

        <!-- 第五步：补全高级脚本(ECharts/字典) -->
        <div v-else-if="currentWizardStep === 4" class="step-five-container">
          <div class="question-box">
            <div class="box-label">
              <span>提问内容 (第五步：补全高级脚本):</span>
              <el-button link type="primary" :icon="CopyDocument" @click="handleCopy(wizardContent)">复制提示词</el-button>
            </div>
            <el-input v-model="wizardContent" type="textarea" :rows="8" placeholder="正在加载提示词内容..."
              class="wizard-textarea" />
          </div>
          <div class="code-box" style="margin-top: 15px;">
            <div class="box-label">Vue 完整脚本 Setup 代码 (请粘贴 AI 返回的完整/合并后的 script setup 代码):</div>
            <el-input v-model="wizardScriptCode" type="textarea" :rows="12" placeholder="请粘贴 AI 返回的完整 Vue 脚本 setup 代码..."
              class="wizard-textarea" />
          </div>
        </div>

        <!-- 第六步：重写 HTML 模板 -->
        <div v-else-if="currentWizardStep === 5" class="step-six-container">
          <div class="question-box">
            <div class="box-label">
              <span>提问内容 (第六步：重写 HTML 模板):</span>
              <el-button link type="primary" :icon="CopyDocument" @click="handleCopy(wizardContent)">复制提示词</el-button>
            </div>
            <el-input v-model="wizardContent" type="textarea" :rows="8" placeholder="正在加载提示词内容..."
              class="wizard-textarea" />
          </div>
          <div class="code-box" style="margin-top: 15px;">
            <div class="box-label">Vue 页面 HTML 模板 (请粘贴 AI 返回的 template 代码):</div>
            <el-input v-model="wizardTemplateCode" type="textarea" :rows="12" placeholder="请粘贴 AI 返回的 Vue 页面 template 代码..."
              class="wizard-textarea" />
          </div>
        </div>

        <!-- 第七步：SQL 确认与集成 -->
        <div v-else-if="currentWizardStep === 6" class="step-seven-container">
          <div class="box-label">解析后的 SQL 列表 (请确认并修改 SQL/服务编码):</div>
          <el-table :data="wizardSqlList" border stripe row-key="code" preserve-expanded-content
            style="width: 100%; margin-top: 10px;">
            <el-table-column type="expand">
              <template #default="props">
                <div style="padding: 15px; background-color: #f8f9fc; border-radius: 4px;">
                  <div class="box-label">SQL 语句修改:</div>
                  <el-input v-model="props.row.customSql" type="textarea" :rows="8" placeholder="请输入 SQL 语句..." />
                </div>
              </template>
            </el-table-column>
            <el-table-column label="服务名称" prop="name" />
            <el-table-column label="服务编码" prop="code">
              <template #default="scope">
                <el-input v-model="scope.row.code" placeholder="请输入服务编码" />
              </template>
            </el-table-column>
            <el-table-column label="操作" width="100" align="center">
              <template #default="scope">
                <el-button link type="danger" :icon="Delete" @click="handleRemoveWizardSql(scope.$index)">移除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>

      <template #footer>
        <div class="wizard-footer">
          <div class="footer-left">
            当前步骤: <span class="highlight">第 {{ currentWizardStep + 1 }} 步 / 共 {{ wizardSteps.length }} 步</span>
          </div>
          <div class="wizard-footer-buttons">
            <el-button v-if="currentWizardStep > 0" @click="handleWizardPrev">上一步</el-button>
            <el-button type="primary" @click="handleWizardNext">
              <el-icon v-if="currentWizardStep < wizardSteps.length - 1">
                <ArrowRight />
              </el-icon>
              {{ currentWizardStep === wizardSteps.length - 1 ? '确 定' : '下一步' }}
            </el-button>
            <el-button @click="wizardOpen = false">关 闭</el-button>
          </div>
        </div>
      </template>
    </el-dialog>

    <!-- Agent 运行进度对话框 -->
    <el-dialog :title="agentDialogTitle" v-model="agentDialogOpen" width="650px" append-to-body :close-on-click-modal="false" :close-on-press-escape="false" :show-close="!agentRunning">
      <div class="agent-progress-container" style="padding: 10px;">
        <el-progress :percentage="agentPercentage" :status="agentProgressStatus" :stroke-width="18" striped striped-flow />
        <div class="agent-status-text" style="margin-top: 15px; font-weight: bold; color: #303133; font-size: 15px;">
          {{ agentStatusText }}
        </div>
        <div class="agent-logs-box" style="margin-top: 15px; background-color: #1e1e1e; color: #f5f7fa; padding: 15px; border-radius: 6px; height: 300px; overflow-y: auto; font-family: 'Consolas', 'Courier New', monospace; font-size: 12px; line-height: 1.6; border: 1px solid #333;">
          <div v-for="(log, idx) in agentLogs" :key="idx" style="margin-bottom: 4px;" :style="{ color: log.type === 'error' ? '#f56c6c' : (log.type === 'warning' ? '#e6a23c' : (log.type === 'success' ? '#67c23a' : '#abb2bf')) }">
            [{{ log.time }}] {{ log.text }}
          </div>
        </div>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button v-if="agentRunning && agentDialogMode === 'agent'" type="warning" plain @click="handlePauseAgent">暂 停</el-button>
          <el-button :disabled="agentRunning" type="primary" @click="agentDialogOpen = false">确 定</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 数据服务编辑/详情对话框 -->
    <DataServiceDialog v-model="dataServiceOpen" :title="dataServiceTitle" :data="serviceData" :readonly="isView"
      :nodeId="form.pageCategory" :moduleId="form.modelId" :templateId="form.id" @success="getAssociatedServices" />

    <SmartWriteDataServiceDialog v-model="smartWriteOpen" :nodeId="form.pageCategory" :moduleId="form.modelId"
      :templateId="form.id" :pageId="form.id" @progress="handleSmartWriteProgress" @success="handleSmartWriteSuccess" />

    <ApiTestDialog v-model="testOpen" :data="testData" />

    <!-- 提示词查看对话框 -->
    <el-dialog v-model="promptDialog.open" :title="promptDialog.title" width="800px" append-to-body>
      <div style="background-color: #f8f9fc; padding: 20px; border-radius: 8px;">
        <el-input v-model="promptDialog.content" type="textarea" :rows="20" readonly placeholder="正在获取提示词内容..."
          class="prompt-textarea" />
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" icon="CopyDocument" @click="handleCopy(promptDialog.content)">复 制</el-button>
          <el-button @click="promptDialog.open = false">关 闭</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 页面优化对话框 -->
    <el-dialog title="页面优化" v-model="optimizeDialog.open" width="900px" append-to-body>
      <div class="optimize-dialog-body">
        <el-tabs v-model="optimizeDialog.insertTab" type="border-card" class="optimize-insert-tabs">
          <el-tab-pane name="blocks">
            <template #label>
              主要区块
              <el-badge
                :value="optimizeDialog.components.length"
                :hidden="optimizeDialog.components.length === 0"
                type="primary"
                class="optimize-tab-badge"
              />
            </template>
            <div class="optimize-tab-hint">点击标签在下方需求框插入对应页面代码</div>
            <div v-if="optimizeDialog.components.length === 0" class="optimize-empty">
              页面中未识别到业务区域区块或带 ref 的组件。
            </div>
            <div v-else class="optimize-tag-scroll">
              <el-tag
                v-for="comp in optimizeDialog.components"
                :key="comp.key"
                :type="comp.type === 'ref' ? 'success' : (comp.type === 'tab' ? 'warning' : (comp.type === 'row-actions' ? 'danger' : 'primary'))"
                :effect="optimizeDialog.selectedKey === comp.key ? 'dark' : 'light'"
                class="component-tag"
                style="cursor: pointer; padding: 8px 12px; height: auto;"
                @click="handleOptimizeComponentClick(comp)"
              >
                <template v-if="comp.type === 'tab'">
                  <span style="font-weight: bold;">{{ comp.label || comp.ref }}</span>
                  <span style="margin-left: 6px; opacity: 0.85;">(关联模块)</span>
                </template>
                <template v-else-if="comp.type === 'block'">
                  <span style="font-weight: bold;">{{ comp.label || comp.ref }}</span>
                  <span style="margin-left: 6px; opacity: 0.85;">(业务区域)</span>
                </template>
                <template v-else-if="comp.type === 'section'">
                  <span style="font-weight: bold;">{{ comp.label || comp.ref }}</span>
                  <span style="margin-left: 6px; opacity: 0.85;">(页面区域)</span>
                </template>
                <template v-else-if="comp.type === 'row-actions'">
                  <span style="font-weight: bold;">{{ comp.label || comp.ref }}</span>
                  <span style="margin-left: 6px; opacity: 0.85;">(循环体操作区)</span>
                </template>
                <template v-else>
                  <span style="font-weight: bold;">{{ comp.label || ('ref="' + comp.ref + '"') }}</span>
                  <span style="opacity: 0.75; margin-left: 6px;">(&lt;{{ comp.tagName }}&gt;)</span>
                </template>
              </el-tag>
            </div>
          </el-tab-pane>

          <el-tab-pane name="services">
            <template #label>
              关联数据服务
              <el-badge
                :value="optimizeDialog.dataServices.length"
                :hidden="optimizeDialog.dataServices.length === 0"
                type="warning"
                class="optimize-tab-badge"
              />
            </template>
            <div class="optimize-tab-hint">点击标签在下方需求框插入服务编码</div>
            <div v-if="optimizeDialog.dataServiceLoading" class="optimize-empty" style="border-style: none; background: transparent;">
              正在加载关联数据服务...
            </div>
            <div v-else-if="optimizeDialog.dataServices.length === 0" class="optimize-empty">
              暂无关联的自定义 SQL 数据服务，请先在「数据服务」步骤中创建。
            </div>
            <div v-else class="optimize-tag-scroll">
              <el-tag
                v-for="service in optimizeDialog.dataServices"
                :key="service.key"
                type="warning"
                :effect="optimizeDialog.selectedServiceKey === service.key ? 'dark' : 'light'"
                style="cursor: pointer; padding: 8px 12px; height: auto;"
                @click="handleOptimizeDataServiceClick(service)"
              >
                <span style="font-weight: bold;">{{ service.code }}</span>
                <span style="margin-left: 6px; opacity: 0.85;">({{ service.name }})</span>
              </el-tag>
            </div>
          </el-tab-pane>
        </el-tabs>

        <div>
          <div style="font-weight: bold; margin-bottom: 8px; font-size: 14px; color: #303133;">
            输入修改需求:
          </div>
          <el-input
            ref="requirementInputRef"
            v-model="optimizeDialog.requirement"
            type="textarea"
            :rows="8"
            placeholder="请输入修改需求；可切换上方 Tabs 点击标签插入页面代码或数据服务编码，并说明该服务的用途（如静默执行、控制显隐、展示数据等）..."
          />
        </div>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitPageOptimize" :loading="optimizeDialog.submitting">开始优化</el-button>
          <el-button @click="optimizeDialog.open = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="Write">
import { ref, onMounted, getCurrentInstance, watch, reactive, computed, nextTick } from 'vue';
import JSZip from 'jszip';
import ApiTestDialog from '@/components/lowCode/ApiTestDialog';
import DataServiceDialog from '@/components/lowCode/DataServiceDialog';
import SmartWriteDataServiceDialog from '@/components/lowCode/SmartWriteDataServiceDialog';
import { useRoute, useRouter } from 'vue-router';
import { getToken } from "@/utils/auth";
import {
  ArrowLeft, Setting, View, FolderChecked, Cellphone, Monitor,
  DocumentChecked, ArrowRight, FullScreen, Position, Document,
  ArrowDown, MagicStick, EditPen, Connection, CircleCheckFilled,
  CircleCloseFilled, WarningFilled, CopyDocument, Delete, Download
} from '@element-plus/icons-vue';
import {
  getPageSource, savePageSource, listPageSource,
  publishPageVersion, listPageVersions, rollbackPageVersion,
  getNextVersion, getPageRegistry
} from "@/api/lowCode/dynamicPage";
import { listModelTable } from "@/api/lowCode/model";
import { listDataService, batchAddDataService, getDataService, updateDataService, delDataService } from "@/api/lowCode/dataService";
import { parseTime, getAppPath, copyText } from '@/utils/huidiandian';
import request from '@/utils/request';

const { proxy } = getCurrentInstance();
const route = useRoute();
const router = useRouter();

const loading = ref(false);
const currentStep = ref(0);
const steps = ['需求概要', '需求分析', '代码编写', '组件开发', '前后端开发'];
const currentVersion = ref('');

// 关联数据服务
const associatedServices = ref([]);
const serviceLoading = ref(false);
const serviceTotal = ref(0);
const serviceQueryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  code: undefined
});

// 静态转动态向导
const wizardOpen = ref(false);
const currentWizardStep = ref(0);
const wizardSteps = ['分析页面映射', '编写业务SQL', '生成JSON配置', '生成Vue基础脚本', '补全高级脚本', '重写HTML模板', 'SQL确认与集成'];
const wizardContent = ref('');
const wizardAnalysisCode = ref('');
const wizardSqlCode = ref('');
const wizardJsonConfig = ref('');
const wizardScriptBaseCode = ref('');
const wizardScriptCode = ref('');
const wizardTemplateCode = ref('');
const wizardVueCode = ref('');
const wizardSqlList = ref([]);

// Agent 智能一键转换相关状态
const agentRunning = ref(false);
const agentDialogOpen = ref(false);
const agentDialogMode = ref('agent'); // agent | smartWrite | optimize
const agentDialogTitle = computed(() => {
  if (agentDialogMode.value === 'smartWrite') return '智能编写数据服务';
  if (agentDialogMode.value === 'optimize') return '页面优化';
  return 'AI 一键编写 Agent';
});
const agentPercentage = ref(0);
const agentProgressStatus = ref('');
const agentStatusText = ref('');
const agentLogs = ref([]);
/** @type {AbortController|null} */
let agentAbortController = null;
/** @type {ReadableStreamDefaultReader|null} */
let agentStreamReader = null;
let agentUserPaused = false;
// Agent 已写库标志：为 true 时向导最终提交无需再调 batchAddDataService
const agentDataServiceSaved = ref(false);

// 数据服务内嵌编辑/测试
const dataServiceOpen = ref(false);
const dataServiceTitle = ref("");
const isView = ref(false);
const serviceData = ref({});
const smartWriteOpen = ref(false);

const testOpen = ref(false);
const testData = ref({});

const wizardDefaultContent = [
  `1、第一步：分析页面与字段映射。请复制提问内容并发送给 AI，获取分析与物理映射报告，并将其粘贴在下方输入框内。`,
  `2、第二步：编写业务 SQL。请复制提问内容并发送给 AI，为所有自定义服务设计纯 SQL，并将其粘贴在下方输入框内。`,
  `3、第三步：生成 JSON 配置。请复制提问内容并发送给 AI，获取生成的 JSON 数据服务配置，并将其粘贴在下方输入框内。`,
  `4、第四步：生成 Vue 基础脚本。请复制提问内容并发送给 AI，获取生成的 Vue Script Setup 基础逻辑与 CRUD 代码，并将其粘贴在下方输入框内。`,
  `5、第五步：补全高级脚本(ECharts/字典)。请复制提问内容并发送给 AI，将高级逻辑与 ECharts 渲染合并，获取完整的 Vue Script Setup 代码并将其粘贴在下方输入框内。`,
  `6、第六步：重写 HTML 模板。请复制提问内容并发送给 AI，获取重写后的 HTML 模板，并将其粘贴在下方输入框内。`,
  `7、第七步：SQL 确认与集成。请确认解析出来的 SQL 与服务编码无误后，点击“确定”进行集成。`
];

watch(currentStep, (val) => {
  if (val === 3 && form.value.id) {
    handleServiceQuery();
  }
});

const form = ref({
  id: undefined,
  pageCode: '',
  pageName: '',
  pageCategory: undefined,
  pageFunctionType: undefined,
  terminalType: 'pc',
  modelId: undefined,
  pageDescription: '',
  requirementAnalysis: '',
  vueSource: '',
  testVersion: ''
});

const exportDescription = computed(() => {
  const isMobile = form.value.terminalType === 'mobile';
  const targetPath = isMobile ? 'src/views/mobile/dynamic/' : 'src/views/pc/dynamic/';
  const folderName = form.value.modelTableName || form.value.pageCategory || 'default';
  return `解压下载得到的 ZIP 压缩包，然后将解压出的整个文件夹（如 ${folderName}）直接复制到前端项目的 ${targetPath} 目录下。放入该目录后，系统将自动高优先级直接加载该本地 Vue 页面，支持本地实时热重载开发调试。`;
});

const categoryOptions = ref([]);
const pageFuncOptions = ref([]);
const modelOptions = ref([]);

// 发布与版本逻辑
const publishOpen = ref(false);
const versionOpen = ref(false);
const publishing = ref(false);
const versionLoading = ref(false);
const versionList = ref([]);
const versionTotal = ref(0);
const currentPageCode = ref("");
const publishForm = ref({});
const versionQueryParams = ref({
  pageNum: 1,
  pageSize: 10
});

const publishRules = {
  versionNum: [{ required: true, message: "版本号不能为空", trigger: "blur" }],
  routePath: [{ required: true, message: "绑定路由不能为空", trigger: "blur" }]
};

// 页面优化相关状态
const requirementInputRef = ref(null);
const optimizeDialog = reactive({
  open: false,
  submitting: false,
  requirement: '',
  insertTab: 'blocks',
  selectedKey: '',
  selectedServiceKey: '',
  components: [],
  dataServiceLoading: false,
  dataServices: []
});

// ==================== 通用 AI 推荐对话框逻辑 ====================
const aiDialog = reactive({
  open: false,
  title: '',
  promptParams: {},
  showResult: true,
  alertConfig: null,
  onConfirm: null
});

/** 提示词对话框逻辑 */
const promptDialog = reactive({
  open: false,
  title: '前后端开发提示词',
  content: ''
});

function openAiDialog(title, promptParams, onConfirm, config = {}) {
  aiDialog.title = title;
  aiDialog.promptParams = promptParams;
  aiDialog.onConfirm = onConfirm;
  aiDialog.showResult = config.showResult !== false;
  aiDialog.alertConfig = config.alertConfig || null;
  aiDialog.open = true;
}

/** 复制代码内容 */
async function handleCopy(text) {
  if (!text) {
    proxy.$modal.msgWarning("暂无内容可复制");
    return;
  }
  try {
    await copyText(text);
    proxy.$modal.msgSuccess("复制成功");
  } catch (e) {
    proxy.$modal.msgError("复制失败，请手动选中内容");
  }
}

onMounted(() => {
  const id = route.params.id;
  if (id) {
    loadData(id);
  }
  getCategoryList();
  getPageFuncList();
  getModelList();
});

/** 监听路由变化，重新加载数据 */
watch(() => route.params.id, (newId) => {
  if (newId) {
    loadData(newId);
  }
});

/** 加载页面数据 */
async function loadData(id) {
  loading.value = true;
  try {
    const res = await getPageSource(id);
    if (res.data) {
      form.value = { ...res.data };
      form.value.remark = res.data.remark || res.data.pageDescription;
      loadCurrentVersion(res.data.pageCode, res.data.terminalType, res.data.modelId, res.data.pageCategory, res.data.modelTableName);
    }
  } finally {
    loading.value = false;
  }
}

/** 加载当前页面版本 */
async function loadCurrentVersion(pageCode, terminalType, modelId, pageCategory, modelTableName) {
  try {
    const moduleName = modelTableName || pageCategory || 'default';
    let routePath = `/dynamic/${moduleName}/${pageCode}`;
    if (terminalType === 'mobile') {
      routePath = `/mobile${routePath}`;
    }
    const res = await getPageRegistry(routePath, undefined, { ignoreGlobalError: true });
    if (res.data && res.data.currentVersion) {
      currentVersion.value = res.data.currentVersion;
    } else {
      currentVersion.value = '未发布';
    }
  } catch (e) {
    console.error("获取当前版本失败:", e);
    currentVersion.value = '未发布';
  }
}

/** 查询分类树列表 */
function getCategoryList() {
  request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType: 'module_type' }
  }).then(res => {
    categoryOptions.value = res.data;
  });
}

/** 查询功能类型树列表 */
function getPageFuncList() {
  request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType: 'page_func_type' }
  }).then(res => {
    pageFuncOptions.value = res.data;
  });
}

/** 查询模型列表 */
function getModelList() {
  listModelTable({ page: 1, size: 100 }).then(response => {
    modelOptions.value = response.data.records || [];
  });
}

/** 保存 */
async function handleSave() {
  try {
    const res = await savePageSource(form.value);
    if (res.code === 200) {
      proxy.$modal.msgSuccess("保存成功");
      // 更新表单，获取可能产生的 ID
      if (res.data && res.data.id) {
        form.value.id = res.data.id;
      }
    }
  } catch (e) {
    console.error(e);
  }
}

/** 预览操作 */
async function handlePreview(row) {
  // 校验发布状态，获取最近的 20 个版本记录来分辨是否有正式版或测试版
  proxy.$modal.loading("正在校验发布状态...");
  try {
    const res = await listPageVersions({
      pageCode: row.pageCode,
      terminalType: row.terminalType,
      modelId: row.modelId,
      pageNum: 1,
      pageSize: 20
    });
    proxy.$modal.closeLoading();

    const versions = res.rows || [];
    const testVersions = versions.filter(v => v.versionNum.startsWith('test'));
    const officialVersions = versions.filter(v => !v.versionNum.startsWith('test'));

    if (officialVersions.length === 0 && testVersions.length === 0) {
      proxy.$modal.msgWarning("该页面尚未发布，请先执行“正式编译发布”或“编译测试版”操作后再进行预览");
      return;
    }

    const previewAction = (versionNum) => {
      const moduleName = row.modelTableName || row.pageCategory || 'common';
      let routePath = `/dynamic/${moduleName}/${row.pageCode}`;
      if (row.terminalType === 'mobile') {
        routePath = `/mobile${routePath}`;
      }
      const appId = sessionStorage.getItem('App-Id');
      if (appId) {
        routePath = `/app/${appId}${routePath}`;
      }
      if (versionNum && versionNum.startsWith('test')) {
        routePath += `?_version=${versionNum}`;
      }
      window.open(window.location.origin + routePath, "_blank");
    };

    if (form.value.testVersion || testVersions.length > 0) {
      const latestTest = form.value.testVersion || testVersions[0].versionNum;
      proxy.$modal.confirm("检测到最近有编译过测试版，是否预览测试版本？（选“取消”则预览正式版）").then(() => {
        previewAction(latestTest);
      }).catch(() => {
        if (officialVersions.length === 0) {
          proxy.$modal.msgWarning("尚未发布正式版本，无法预览正式版");
          return;
        }
        previewAction();
      });
      return;
    }

    if (officialVersions.length === 0) {
      proxy.$modal.msgWarning("该页面尚未发布，请先执行“正式编译发布”操作后再进行预览");
      return;
    }
    previewAction();
  } catch (e) {
    proxy.$modal.closeLoading();
    console.error("查询校验版本失败", e);
    proxy.$modal.msgError("预览失败，请稍后重试");
  }
}

/** 编译测试版操作 */
async function handlePublishTest(row) {
  // 编译发布前先自动保存
  await handleSave();
  proxy.$modal.loading("正在编译测试版本，请耐心等待...");
  try {
    const moduleName = row.modelTableName || row.pageCategory;
    let routePath = `/dynamic/${moduleName}/${row.pageCode}`;
    if (row.terminalType === 'mobile') {
      routePath = `/mobile${routePath}`;
    }
    const res = await publishPageVersion({
      pageCode: row.pageCode,
      terminalType: row.terminalType,
      modelId: row.modelId,
      pageCategory: row.pageCategory,
      routePath: routePath,
      isTest: true
    });
    proxy.$modal.closeLoading();
    if (res.code === 200) {
      proxy.$modal.msgSuccess("编译测试版成功！");
      form.value.testVersion = res.data;
      currentVersion.value = res.data;
    }
  } catch (e) {
    proxy.$modal.closeLoading();
    console.error(e);
  }
}

/** 发布操作 */
async function handlePublish(row) {
  // 编译发布前先自动保存
  await handleSave();


  const moduleName = row.modelTableName || row.pageCategory;
  // 格式为 /dynamic/模块表名/页面名称 (对应低代码动态页规范)
  let routePath = `/dynamic/${moduleName}/${row.pageCode}`;
  if (row.terminalType === 'mobile') {
    routePath = `/mobile${routePath}`;
  }

  publishForm.value = {
    pageCode: row.pageCode,
    versionNum: "",
    modelId: row.modelId,
    routePath: routePath,
    pageCategory: row.pageCategory,
    terminalType: row.terminalType
  };
  publishOpen.value = true;
  getNextVersion({ pageCode: row.pageCode, terminalType: row.terminalType, modelId: row.modelId }).then(response => {
    publishForm.value.versionNum = response.data;
  });
}

/**
 * 从页面源码中提取 lc-list/LcList 组件的使用信息（ref、tableName/serviceCode、插槽作用域变量）
 * 供 AI 优化时精确获取自定义循环体变量名
 */
function extractLcListSlotInfo(code) {
  const items = [];
  const template = extractVueTemplateCode(code || '');

  // 1. 匹配所有 <LcList 或 <lc-list 开始标签，提取 ref / tableName / serviceCode
  const lcListTagReg = /<(LcList|lc-list)\b([\s\S]*?)(?:\/>|>)/g;
  let tagMatch;
  while ((tagMatch = lcListTagReg.exec(template)) !== null) {
    const attrs = tagMatch[2];
    const refMatch = attrs.match(/ref\s*=\s*["']([^"']+)["']/);
    const tableMatch = attrs.match(/(?:table-name|tableName)\s*=\s*["':]*([a-zA-Z0-9_]+)["']?/);
    const serviceMatch = attrs.match(/(?:service-code|serviceCode)\s*=\s*["':]*([a-zA-Z0-9_]+)["']?/);
    items.push({
      ref: refMatch ? refMatch[1] : null,
      tableName: tableMatch ? tableMatch[1] : null,
      serviceCode: serviceMatch ? serviceMatch[1] : null,
      slots: []
    });
  }

  // 2. 匹配所有 <template #slotName="..." 中的作用域变量
  const slotReg = /<template\s+#([a-zA-Z0-9_-]+)(?:\s*=\s*["']?\{\s*([^}]+)\}["']?)?/g;
  let slotMatch;
  const targetSlots = ['operation', 'toolbar'];
  while ((slotMatch = slotReg.exec(template)) !== null) {
    const slotName = slotMatch[1];
    const vars = slotMatch[2] ? slotMatch[2].trim() : null;
    if (targetSlots.includes(slotName)) {
      if (items.length > 0) {
        items[items.length - 1].slots.push({ slotName, vars });
      }
    }
  }

  // 3. 解包后的 lc-list 平铺结构（lc_lclist_N-wrapper / card-actions 行操作区）
  const unpackedWrapperReg = /<div\b[^>]*\bclass\s*=\s*["'][^"']*\blc_lclist_\d+-wrapper\b[^"']*["'][^>]*>/gi;
  let unpackedMatch;
  while ((unpackedMatch = unpackedWrapperReg.exec(template)) !== null) {
    const openTag = unpackedMatch[0];
    const refMatch = /\bref\s*=\s*["']([^"']+)["']/.exec(openTag);
    const prefixMatch = /\blc_lclist_(\d+)\b/.exec(openTag);
    const prefix = prefixMatch ? `lc_lclist_${prefixMatch[1]}` : null;
    const wrapperCode = extractElementAt(template, unpackedMatch.index);
    const slots = [];
    if (wrapperCode && /\bcard-actions\b/.test(wrapperCode)) {
      slots.push({
        slotName: 'card-actions',
        vars: 'row',
        region: '解包列表卡片循环体操作区（v-for row in dataList 内 .card-actions）'
      });
    }
    if (wrapperCode && /<el-table-column\b[^>]*\blabel\s*=\s*["']操作["']/.test(wrapperCode)) {
      slots.push({
        slotName: 'table-operation',
        vars: 'row, scope',
        region: '解包列表表格操作列'
      });
    }
    items.push({
      ref: refMatch ? refMatch[1] : prefix,
      tableName: null,
      serviceCode: null,
      prefix,
      unpacked: true,
      slots
    });
  }

  return items.filter(item => item.ref || item.tableName || item.serviceCode || item.slots?.length);
}


function escapeRegExp(str) {
  return String(str).replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}

/** 解包后组件实例 wrapper 的 ref 命名：lc_lcform_1 / lc_lcrelateformlist_1 */
const UNPACK_WRAPPER_REF_REG = /^lc_[a-z0-9]+_\d+$/;

/** 常见页面布局区域 class，用于识别无 ref 的原生区块 */
const LAYOUT_SECTION_CLASSES = [
  'header-bar', 'header-left', 'header-right', 'main-area', 'page-header', 'page-body', 'page-footer',
  'workbench-root', 'workbench-layout', 'left-panel', 'right-panel', 'toolbar-area', 'filter-panel',
  'content-area', 'relate-tabs-layout', 'tab-content-pane', 'shared-relate-content'
];

/** LC_BLOCK / NATIVE_BLOCK 语义化展示名 */
const BLOCK_FRIENDLY_NAMES = {
  header_info: '顶部报送信息',
  header_actions: '顶部操作区',
  main: '主内容区',
  stats_bar: '指标统计',
  top_right: '右上消息',
  middle_left: '中部左侧',
  middle_right: '中部右侧',
  bottom_left: '底部左侧',
  bottom_right_chart1: '底部图表1',
  bottom_right_chart2: '底部图表2'
};

/** 解包实例 ref → 中文类型名 */
const UNPACK_REF_TYPE_LABELS = {
  lcform: '表单',
  lclist: '列表',
  lcrelateformlist: '关联表单列表',
  lcbutton: '按钮',
  lcstats: '统计卡片',
  lcchart: '图表',
  lccalendar: '日历',
  lctodolist: '待办列表',
  lcmessagelist: '消息列表',
  lcauditrecord: '审核记录',
  lcgantt: '甘特图'
};

/** 解包实例 ref 的友好展示名，如 lc_lcform_1 → 表单1 */
function resolveUnpackRefLabel(refValue) {
  const match = /^lc_(lc[a-z]+)_(\d+)$/.exec(refValue || '');
  if (!match) {
    return refValue || '';
  }
  const typeLabel = UNPACK_REF_TYPE_LABELS[match[1]] || match[1];
  return `${typeLabel}${match[2]}`;
}

/** 业务区块 id 的友好展示名 */
function resolveBlockDisplayLabel(blockId) {
  if (!blockId) {
    return '';
  }
  if (BLOCK_FRIENDLY_NAMES[blockId]) {
    return BLOCK_FRIENDLY_NAMES[blockId];
  }
  if (UNPACK_WRAPPER_REF_REG.test(blockId)) {
    return resolveUnpackRefLabel(blockId);
  }
  return blockId;
}

/**
 * 从 LC_BLOCK 注释前的「业务区域：xxx」取中文名（一键编写标注）。
 */
function resolveBusinessAreaLabel(code, blockId) {
  if (!code || !blockId) {
    return '';
  }
  const startReg = new RegExp(
    `<!--\\s*(?:LC_DYNAMIC_START|LC_BLOCK|NATIVE_BLOCK|BLOCK)\\s*:\\s*${escapeRegExp(blockId)}\\s*-->`,
    'i'
  );
  const m = startReg.exec(code);
  if (!m) {
    return '';
  }
  const prefix = code.slice(Math.max(0, m.index - 120), m.index);
  const labelMatch = /<!--\s*业务区域[：:]\s*([^->]+?)\s*-->\s*$/i.exec(prefix);
  if (labelMatch && labelMatch[1]) {
    return labelMatch[1].trim();
  }
  return '';
}

/**
 * 从 activeTab === '字段名' 附近推断关联模块中文提示。
 * 取该 Tab 条件后首个中文 label。
 */
function inferRelateTabLabel(code, tabName) {
  if (!code || !tabName) {
    return tabName;
  }
  const escaped = escapeRegExp(tabName);
  // 优先取该 Tab 下第一个 el-form-item / el-table-column 的中文 label（避免命中无关属性）
  const preferredReg = new RegExp(
    `activeTab\\s*===\\s*['"]${escaped}['"][\\s\\S]{0,800}?<(?:el-form-item|el-table-column)\\b[^>]*\\blabel\\s*=\\s*["']([^"']+)["']`,
    'i'
  );
  const preferred = preferredReg.exec(code);
  if (preferred && preferred[1] && /[\u4e00-\u9fff]/.test(preferred[1])) {
    return `${tabName}（${preferred[1]}…）`;
  }
  const afterReg = new RegExp(
    `activeTab\\s*===\\s*['"]${escaped}['"][\\s\\S]{0,500}?\\blabel\\s*=\\s*["']([^"']+)["']`,
    'i'
  );
  const match = afterReg.exec(code);
  if (match && match[1] && /[\u4e00-\u9fff]/.test(match[1])) {
    return `${tabName}（${match[1]}…）`;
  }
  return tabName;
}

/**
 * 扫描解包后共享 form/list 中按 activeTab 分区的关联模块。
 * 典型页面：一个 lc-relate-form-list + 一份静态展开字段，用 v-if 切换 20+ 个子表。
 */
function collectRelateTabModules(code) {
  const tabs = [];
  const seen = new Set();
  const tabReg = /activeTab\s*===\s*['"]([\w]+)['"]/g;
  let match;
  while ((match = tabReg.exec(code)) !== null) {
    const tabName = match[1];
    if (seen.has(tabName)) {
      continue;
    }
    seen.add(tabName);
    tabs.push({
      tabName,
      label: inferRelateTabLabel(code, tabName),
      firstIndex: match.index
    });
  }
  tabs.sort((a, b) => a.firstIndex - b.firstIndex);
  return tabs;
}

/**
 * 提取某个关联 Tab 对应的模板片段（表单列 / 查询项 / 表格列等）。
 * 仅收集带 activeTab === 'tabName' 条件的顶层元素，避免整页插入。
 */
function extractRelateTabModuleCode(source, tabName) {
  if (!source || !tabName) {
    return '';
  }
  const condHint = new RegExp(`activeTab\\s*===\\s*['"]${escapeRegExp(tabName)}['"]`);
  const allowedTags = new Set(['el-col', 'el-form-item', 'el-table-column', 'div', 'template']);
  const snippets = [];
  const openTagReg = /<([a-zA-Z][a-zA-Z0-9_-]*)\b[^>]*>/g;
  let match;
  let budget = 48;
  let totalLen = 0;
  const maxLen = 28000;

  while ((match = openTagReg.exec(source)) !== null && budget > 0 && totalLen < maxLen) {
    const tag = match[1].toLowerCase();
    if (!allowedTags.has(tag)) {
      continue;
    }
    if (!condHint.test(match[0])) {
      continue;
    }
    let nested = false;
    for (const prev of snippets) {
      if (match.index > prev.start && match.index < prev.end) {
        nested = true;
        break;
      }
    }
    if (nested) {
      continue;
    }
    const snippet = extractElementAt(source, match.index);
    if (!snippet) {
      continue;
    }
    snippets.push({
      start: match.index,
      end: match.index + snippet.length,
      text: snippet
    });
    budget -= 1;
    totalLen += snippet.length;
  }

  if (!snippets.length) {
    return '';
  }
  return `<!-- 关联模块 activeTab=${tabName} 共 ${snippets.length} 处 -->\n`
    + snippets.map(item => item.text).join('\n');
}

/** 判断 HTML 注释是否为页面级区域标题（排除表单项/字段级注释） */
function isSectionComment(text) {
  const label = String(text || '').trim();
  if (label.length < 4 || label.length > 40) {
    return false;
  }
  if (/^\d+[\.\、]/.test(label)) {
    return false;
  }
  // 字段级 / 组件内部注释
  if (/只读|渲染|模式$|弹窗|抽屉|展示$|拉手$/.test(label)) {
    return false;
  }
  if (/^(单行|文本域|数字|下拉|级联|树选择|单选|多选|开关|日期|时间|评分|滑块|颜色|穿梭|富文本|代码编辑|关联|图片|音频|视频|文件|城市|部门|地图|默认|动态|表格|卡片|分页|导入|批量|高级|内置|工具栏|核心|操作|审核|流程|普通文本|单个|固定时间|第一个字段|选项翻译)/.test(label)) {
    return false;
  }
  // 必须像页面区域标题（栏/区/面板/布局/导航等）
  return /(?:栏|区域|编辑区|工作区|信息区|模块区|导航|侧边|主区域|布局|面板|信息栏|内容区|模块编辑)/.test(label);
}

/** 仅保留解包组件实例级 ref，过滤 formRef / treeRef 等内部实现 ref */
function isMainComponentRef(refValue) {
  return UNPACK_WRAPPER_REF_REG.test(refValue || '');
}

/** 从指定位置起提取第一个完整元素（含子节点） */
function extractElementAt(source, searchFrom = 0) {
  if (!source || searchFrom >= source.length) {
    return '';
  }
  const slice = source.slice(searchFrom);
  const openMatch = /^\s*<([a-zA-Z][a-zA-Z0-9_-]*)\b[^>]*>/m.exec(slice);
  if (!openMatch) {
    return '';
  }
  const tagName = openMatch[1];
  const startIndex = searchFrom + openMatch.index;
  const openTag = openMatch[0].trimStart();
  if (/\/\s*>$/.test(openTag)) {
    return openTag;
  }

  const openTagReg = new RegExp(`<${escapeRegExp(tagName)}\\b[^>]*>`, 'gi');
  const closeTagReg = new RegExp(`</${escapeRegExp(tagName)}\\s*>`, 'gi');
  let pos = startIndex + openMatch[0].length;
  let depth = 1;

  while (depth > 0 && pos < source.length) {
    openTagReg.lastIndex = pos;
    closeTagReg.lastIndex = pos;
    const nextOpen = openTagReg.exec(source);
    const nextClose = closeTagReg.exec(source);
    if (!nextClose) {
      break;
    }
    if (nextOpen && nextOpen.index < nextClose.index) {
      depth += 1;
      pos = nextOpen.index + nextOpen[0].length;
      continue;
    }
    depth -= 1;
    if (depth === 0) {
      return source.slice(startIndex, nextClose.index + nextClose[0].length);
    }
    pos = nextClose.index + nextClose[0].length;
  }

  return source.slice(startIndex, Math.min(source.length, startIndex + 3000));
}

/** 按注释标题提取紧随其后的区域元素 */
function extractSectionByComment(source, label) {
  if (!source || !label) {
    return '';
  }
  const commentReg = new RegExp(`<!--\\s*${escapeRegExp(label)}\\s*-->`, 'i');
  const match = commentReg.exec(source);
  if (!match) {
    return '';
  }
  return extractElementAt(source, match.index + match[0].length);
}

/** 按布局 class 提取区域元素 */
function extractSectionByClass(source, className) {
  if (!source || !className) {
    return '';
  }
  const classReg = new RegExp(
    `<([a-zA-Z][a-zA-Z0-9_-]*)\\b[^>]*\\bclass\\s*=\\s*["'][^"']*\\b${escapeRegExp(className)}\\b[^"']*["'][^>]*>`,
    'i'
  );
  const match = classReg.exec(source);
  if (!match) {
    return '';
  }
  return extractElementAt(source, match.index);
}

/** 扫描页面级区域注释（如 <!-- 上方报送基本信息栏 -->） */
function collectSectionCommentBlocks(code) {
  const blocks = [];
  const seenStarts = new Set();
  const commentLineReg = /^\s*<!--\s*(.+?)\s*-->\s*$/gm;
  let match;
  while ((match = commentLineReg.exec(code)) !== null) {
    const label = match[1].trim();
    if (!isSectionComment(label)) {
      continue;
    }
    const snippet = extractElementAt(code, match.index + match[0].length);
    if (!snippet) {
      continue;
    }
    const elemStart = code.indexOf(snippet, match.index);
    if (elemStart === -1 || seenStarts.has(elemStart)) {
      continue;
    }
    seenStarts.add(elemStart);
    blocks.push({ label, elemStart });
  }
  return blocks;
}

/** 扫描常见布局 class 区域（兜底：无注释时仍可识别 header-bar / main-area 等） */
function collectLayoutClassBlocks(code, seenStarts) {
  const blocks = [];
  for (const className of LAYOUT_SECTION_CLASSES) {
    const snippet = extractSectionByClass(code, className);
    if (!snippet) {
      continue;
    }
    const elemStart = code.indexOf(snippet);
    if (elemStart === -1 || seenStarts.has(elemStart)) {
      continue;
    }
    seenStarts.add(elemStart);
    blocks.push({ label: className, elemStart, className });
  }
  return blocks;
}

/** 从 Vue 单文件源码中提取 template 片段，避免 script/style 干扰区块识别 */
function extractVueTemplateCode(source) {
  if (!source) {
    return '';
  }
  const startMatch = /<template\b[^>]*>/i.exec(source);
  if (!startMatch) return source;

  const startIndex = startMatch.index + startMatch[0].length;
  const openTagReg = /<template\b[^>]*>/gi;
  const closeTagReg = /<\/template>/gi;
  let pos = startIndex;
  let depth = 1;

  while (depth > 0 && pos < source.length) {
    openTagReg.lastIndex = pos;
    closeTagReg.lastIndex = pos;
    const nextOpen = openTagReg.exec(source);
    const nextClose = closeTagReg.exec(source);
    if (!nextClose) break;

    if (nextOpen && nextOpen.index < nextClose.index) {
      depth += 1;
      pos = nextOpen.index + nextOpen[0].length;
      continue;
    }

    depth -= 1;
    if (depth === 0) {
      return source.slice(startIndex, nextClose.index);
    }
    pos = nextClose.index + nextClose[0].length;
  }

  // 兜底：截取失败则返回原串，避免功能不可用
  return source;
}

/** 扫描页面级（非嵌套）LC_BLOCK，并记录起始下标 */
function collectPageLevelLcBlocks(code) {
  const blocks = [];
  const seenKeys = new Set();
  const startReg = /<!--\s*(?:LC_DYNAMIC_START|LC_BLOCK|NATIVE_BLOCK|BLOCK)\s*:\s*([\w_-]+)\s*-->/gi;
  const endReg = /<!--\s*(?:\/(?:LC_BLOCK|NATIVE_BLOCK|BLOCK)|LC_DYNAMIC_END)\s*-->/gi;
  const markers = [];

  let m;
  while ((m = startReg.exec(code)) !== null) {
    markers.push({ kind: 'start', index: m.index, blockId: m[1] });
  }
  while ((m = endReg.exec(code)) !== null) {
    markers.push({ kind: 'end', index: m.index });
  }
  markers.sort((a, b) => a.index - b.index || (a.kind === 'end' ? 1 : -1));

  let depth = 0;
  for (const marker of markers) {
    if (marker.kind === 'end') {
      depth = Math.max(0, depth - 1);
      continue;
    }
    if (depth === 0) {
      const blockId = marker.blockId;
      const uniqueKey = `block:${blockId}`;
      if (!seenKeys.has(uniqueKey)) {
        seenKeys.add(uniqueKey);
        blocks.push({
          blockId,
          startIndex: marker.index,
          label: resolveBusinessAreaLabel(code, blockId) || resolveBlockDisplayLabel(blockId)
        });
      }
    }
    depth += 1;
  }
  return blocks;
}

/**
 * 定位 class 含 card-actions 的真实开标签（忽略注释里的「.card-actions」文字）。
 * 旧逻辑用 /\bcard-actions\b/ + lastIndexOf('<div')，会先命中
 * 「<!-- 行操作固定落在卡片底部 .card-actions -->」，从而抽到注释前的兄弟节点。
 */
function findListRowActionOpenTag(source, searchFrom = 0, searchTo = -1) {
  if (!source || searchFrom >= source.length) {
    return null;
  }
  const end = searchTo > searchFrom ? Math.min(searchTo, source.length) : source.length;
  const slice = source.slice(searchFrom, end);
  const openTagReg = /<(div)\b[^>]*\bclass\s*=\s*["'][^"']*\bcard-actions\b[^"']*["'][^>]*>/gi;
  const match = openTagReg.exec(slice);
  if (!match) {
    return null;
  }
  return {
    tagName: match[1],
    index: searchFrom + match.index,
    openTag: match[0]
  };
}

/** 从指定范围提取 card-actions 行操作区（解包列表循环体） */
function extractListRowActionSnippet(source, searchFrom = 0, searchTo = -1) {
  const found = findListRowActionOpenTag(source, searchFrom, searchTo);
  if (!found) {
    return '';
  }
  return extractElementAt(source, found.index);
}

/** 提取业务区域区块代码（LC_BLOCK / NATIVE_BLOCK / LC_DYNAMIC_START 等标记） */
function extractBlockCode(source, blockId, startIndex = -1) {
  if (!source || !blockId) {
    return '';
  }
  const startReg = new RegExp(
    `<!--\\s*(?:LC_DYNAMIC_START|LC_BLOCK|NATIVE_BLOCK|BLOCK)\\s*:\\s*${escapeRegExp(blockId)}\\s*-->`,
    'i'
  );
  let startMatch;
  if (startIndex >= 0) {
    startReg.lastIndex = startIndex;
    startMatch = startReg.exec(source);
    if (!startMatch || startMatch.index !== startIndex) {
      return '';
    }
  } else {
    startMatch = startReg.exec(source);
  }
  if (!startMatch) {
    return '';
  }
  const blockStartIndex = startMatch.index;
  const afterStart = blockStartIndex + startMatch[0].length;
  const innerStartReg = /<!--\s*(?:LC_DYNAMIC_START|LC_BLOCK|NATIVE_BLOCK|BLOCK)\s*:\s*[\w_-]+\s*-->/gi;
  const endReg = /<!--\s*(?:\/(?:LC_BLOCK|NATIVE_BLOCK|BLOCK)|LC_DYNAMIC_END)\s*-->/gi;
  let pos = afterStart;
  let depth = 1;

  while (depth > 0 && pos < source.length) {
    innerStartReg.lastIndex = pos;
    endReg.lastIndex = pos;
    const nextStart = innerStartReg.exec(source);
    const nextEnd = endReg.exec(source);
    if (!nextEnd) {
      break;
    }
    if (nextStart && nextStart.index < nextEnd.index) {
      depth += 1;
      pos = nextStart.index + nextStart[0].length;
      continue;
    }
    depth -= 1;
    if (depth === 0) {
      return source.slice(blockStartIndex, nextEnd.index + nextEnd[0].length);
    }
    pos = nextEnd.index + nextEnd[0].length;
  }

  return source.slice(blockStartIndex, Math.min(source.length, blockStartIndex + 3000));
}

/** 提取带 ref 元素的完整代码片段（含嵌套子节点） */
function extractRefElementCode(source, refValue, startIndex = -1) {
  if (!source || !refValue) {
    return '';
  }
  const openReg = new RegExp(
    `<([a-zA-Z][a-zA-Z0-9_-]*)\\b([^>]*\\bref\\s*=\\s*["']${escapeRegExp(refValue)}["'][^>]*)>`,
    'gi'
  );
  if (startIndex >= 0) {
    openReg.lastIndex = startIndex;
  }
  const openMatch = openReg.exec(source);
  if (!openMatch) {
    return '';
  }
  if (startIndex >= 0 && openMatch.index !== startIndex) {
    return '';
  }
  return extractElementAt(source, openMatch.index);
}

/** 根据识别项提取对应页面代码 */
function getOptimizeComponentCode(comp) {
  const source = extractVueTemplateCode(form.value.vueSource || '');
  if (!comp || !source) {
    return '';
  }
  const startIndex = typeof comp.startIndex === 'number' ? comp.startIndex : -1;
  if (comp.type === 'block') {
    return extractBlockCode(source, comp.ref, startIndex);
  }
  if (comp.type === 'tab') {
    return extractRelateTabModuleCode(source, comp.ref);
  }
  if (comp.type === 'section') {
    if (startIndex >= 0) {
      return extractElementAt(source, startIndex);
    }
    if (comp.className) {
      return extractSectionByClass(source, comp.className);
    }
    return extractSectionByComment(source, comp.ref);
  }
  if (comp.type === 'row-actions') {
    if (startIndex >= 0) {
      const at = extractElementAt(source, startIndex);
      // 校验仍指向真实 card-actions，避免旧 startIndex 指向注释前的兄弟节点
      if (at && /<div\b[^>]*\bclass\s*=\s*["'][^"']*\bcard-actions\b/i.test(at.slice(0, Math.min(at.length, 400)))) {
        return at;
      }
    }
    return extractListRowActionSnippet(source, startIndex >= 0 ? startIndex : 0);
  }
  return extractRefElementCode(source, comp.ref, startIndex);
}

/** 加载页面优化对话框中的关联数据服务 */
async function loadOptimizeDataServices() {
  if (!form.value.id) {
    optimizeDialog.dataServices = [];
    return;
  }
  optimizeDialog.dataServiceLoading = true;
  try {
    const response = await listDataService({
      pageId: form.value.id,
      type: '2',
      pageNum: 1,
      pageSize: 200
    });
    optimizeDialog.dataServices = (response.rows || []).map(service => ({
      key: `service:${service.code}`,
      id: service.id,
      code: service.code,
      name: service.name
    }));
  } catch (e) {
    optimizeDialog.dataServices = [];
  } finally {
    optimizeDialog.dataServiceLoading = false;
  }
}

/** 从修改需求中提取引用的数据服务编码 */
function getMentionedOptimizeDataServices() {
  const requirement = optimizeDialog.requirement || '';
  const reg = /数据服务\[([^\]]+)\]/g;
  const codes = new Set();
  let match;
  while ((match = reg.exec(requirement)) !== null) {
    const code = match[1].trim();
    if (code) {
      codes.add(code);
    }
  }
  const serviceMap = new Map(optimizeDialog.dataServices.map(service => [service.code, service]));
  return [...codes].map(code => ({
    code,
    name: serviceMap.get(code)?.name || code
  }));
}

/** 页面优化 */
function handlePageOptimize() {
  optimizeDialog.requirement = '';
  optimizeDialog.insertTab = 'blocks';
  optimizeDialog.selectedKey = '';
  optimizeDialog.selectedServiceKey = '';
  optimizeDialog.components = [];
  optimizeDialog.dataServices = [];

  const code = extractVueTemplateCode(form.value.vueSource || '');
  const seenKeys = new Set();

  // 1. 识别页面级业务区域区块（跳过嵌套 LC_BLOCK，避免与外层重复）
  for (const block of collectPageLevelLcBlocks(code)) {
    const uniqueKey = `block:${block.blockId}`;
    if (seenKeys.has(uniqueKey)) {
      continue;
    }
    seenKeys.add(uniqueKey);
    optimizeDialog.components.push({
      key: uniqueKey,
      tagName: 'BLOCK',
      ref: block.blockId,
      label: block.label,
      type: 'block',
      startIndex: block.startIndex
    });

    // 列表区块内若有真实 class="card-actions"，额外提供「循环体操作区」快捷标签
    const blockCode = extractBlockCode(code, block.blockId, block.startIndex);
    const blockEnd = block.startIndex + (blockCode ? blockCode.length : 0);
    const rowActionOpen = findListRowActionOpenTag(code, block.startIndex, blockEnd);
    if (rowActionOpen) {
      const rowKey = `row-actions:${block.blockId}`;
      if (!seenKeys.has(rowKey)) {
        seenKeys.add(rowKey);
        optimizeDialog.components.push({
          key: rowKey,
          tagName: 'ROW-ACTIONS',
          ref: block.blockId,
          label: `${block.label || block.blockId} · 循环体操作区`,
          type: 'row-actions',
          startIndex: rowActionOpen.index
        });
      }
    }
  }

  // 1.1 识别关联 Tab 分区模块（静态展开后的 activeTab === '字段名'）
  for (const tab of collectRelateTabModules(code)) {
    const uniqueKey = `tab:${tab.tabName}`;
    if (seenKeys.has(uniqueKey) || seenKeys.has(`block:${tab.tabName}`)) {
      continue;
    }
    seenKeys.add(uniqueKey);
    optimizeDialog.components.push({
      key: uniqueKey,
      tagName: 'TAB',
      ref: tab.tabName,
      label: tab.label,
      type: 'tab'
    });
  }

  // 2. 识别页面级区域注释（如 <!-- 上方报送基本信息栏 -->）
  const sectionSeenStarts = new Set();
  for (const section of collectSectionCommentBlocks(code)) {
    const uniqueKey = `section:${section.label}`;
    if (seenKeys.has(uniqueKey)) {
      continue;
    }
    seenKeys.add(uniqueKey);
    sectionSeenStarts.add(section.elemStart);
    optimizeDialog.components.push({
      key: uniqueKey,
      tagName: 'SECTION',
      ref: section.label,
      label: section.label,
      type: 'section',
      startIndex: section.elemStart
    });
  }

  // 3. 识别常见布局 class 区域（header-bar / main-area 等）
  for (const section of collectLayoutClassBlocks(code, sectionSeenStarts)) {
    const uniqueKey = `section-class:${section.className}`;
    if (seenKeys.has(uniqueKey)) {
      continue;
    }
    seenKeys.add(uniqueKey);
    optimizeDialog.components.push({
      key: uniqueKey,
      tagName: 'SECTION',
      ref: section.label,
      label: section.label,
      className: section.className,
      type: 'section',
      startIndex: section.elemStart
    });
  }

  // 4. 识别解包组件实例 wrapper（仅 lc_xxx_N，过滤 formRef/treeRef 等内部 ref）
  // 若已有同名 LC_BLOCK，则跳过，避免重复展示
  const tagReg = /<([a-zA-Z][a-zA-Z0-9_-]*)\b([^>]*)>/g;
  let match;
  while ((match = tagReg.exec(code)) !== null) {
    const tagName = match[1];
    const attrStr = match[2];
    const refMatch = /\bref\s*=\s*["']([^"']+)["']/.exec(attrStr);
    const refValue = refMatch ? refMatch[1] : '';
    if (!refValue || !isMainComponentRef(refValue)) {
      continue;
    }
    const uniqueKey = `ref:${refValue}`;
    if (seenKeys.has(uniqueKey) || seenKeys.has(`block:${refValue}`)) {
      continue;
    }
    seenKeys.add(uniqueKey);
    optimizeDialog.components.push({
      key: uniqueKey,
      tagName,
      ref: refValue,
      label: resolveUnpackRefLabel(refValue),
      type: 'ref',
      startIndex: match.index
    });
  }

  optimizeDialog.open = true;
  loadOptimizeDataServices();
}

/** 构建插入需求框的区块代码文本 */
function buildOptimizeInsertText(comp) {
  const snippet = getOptimizeComponentCode(comp);
  let label;
  if (comp.type === 'block') {
    label = `区块 ${comp.label || comp.ref}`;
  } else if (comp.type === 'tab') {
    label = `关联模块 ${comp.label || comp.ref}`;
  } else if (comp.type === 'section') {
    label = `区域 ${comp.label || comp.ref}`;
  } else if (comp.type === 'row-actions') {
    label = `列表循环体操作区 ${comp.label || comp.ref}`;
  } else {
    label = `${comp.label || ('ref="' + comp.ref + '"')} <${comp.tagName}>`;
  }
  if (!snippet) {
    return `【${label} - 未能定位到对应代码】\n\n`;
  }
  const hint = comp.type === 'row-actions'
    ? '（说明：以上为每行卡片底部 class="card-actions" 行操作区。改行内按钮可在此片段补丁；若要挪到循环体上方/工具栏，请写明目标位置，并使用「此处删除 + 目标处插入」跨区块补丁。）\n\n'
    : '';
  return `【${label}】\n${snippet}\n${hint}`;
}

/** 点击数据服务标签：在需求框光标处插入服务编码 */
function handleOptimizeDataServiceClick(service) {
  optimizeDialog.selectedServiceKey = service.key;
  insertCodeToRequirement(`数据服务[${service.code}] `);
}

/** 点击区块标签：在需求框光标处插入对应页面代码 */
function handleOptimizeComponentClick(comp) {
  optimizeDialog.selectedKey = comp.key;
  insertCodeToRequirement(buildOptimizeInsertText(comp));
}

/** 在需求文本框末尾追加文本（点击标签不覆盖已有内容） */
function insertCodeToRequirement(insertText) {
  const text = optimizeDialog.requirement || '';
  const sep = text.length > 0 && !/\n$/.test(text) ? '\n' : '';
  optimizeDialog.requirement = text + sep + insertText;

  nextTick(() => {
    const inputEl = requirementInputRef.value?.$el?.querySelector('textarea');
    if (!inputEl) {
      return;
    }
    inputEl.focus();
    const newPos = optimizeDialog.requirement.length;
    inputEl.setSelectionRange(newPos, newPos);
  });
}

/** 提交页面优化需求 */
async function submitPageOptimize() {
  if (!optimizeDialog.requirement || !optimizeDialog.requirement.trim()) {
    proxy.$modal.msgWarning("请输入修改需求");
    return;
  }
  
  optimizeDialog.submitting = true;

  const sourceBeforeOptimize = form.value.vueSource || '';
  // 提取当前页面源码（用于解析 LcList 插槽信息）
  const code = sourceBeforeOptimize;
  // 提取自定义组件标签名列表
  const compNames = optimizeDialog.components.map(c => c.tagName);
  
  // 开启进度弹窗
  agentDialogMode.value = 'optimize';
  agentDialogOpen.value = true;
  agentPercentage.value = 10;
  agentProgressStatus.value = '';
  agentStatusText.value = '正在呼叫 AI 进行页面代码优化...';
  agentLogs.value = [];
  
  const addLog = (text, type = 'info') => {
    const time = new Date().toLocaleTimeString();
    agentLogs.value.push({ time, text, type });
    nextTick(() => {
      const el = document.querySelector('.agent-logs-box');
      if (el) {
        el.scrollTop = el.scrollHeight;
      }
    });
  };
  
  addLog('已收集优化修改需求，正在准备页面元数据与自定义组件文档...', 'info');
  const selectedDataServices = getMentionedOptimizeDataServices();
  if (selectedDataServices.length > 0) {
    addLog(`修改需求中引用了 ${selectedDataServices.length} 个数据服务: ${selectedDataServices.map(s => s.code).join('、')}`, 'info');
  }
  optimizeDialog.open = false;

  try {
    const response = await fetch(import.meta.env.VITE_APP_BASE_API + '/ai/page/optimize', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Accept': 'text/event-stream',
        'Authorization': 'Bearer ' + getToken()
      },
      body: JSON.stringify({
        templateId: form.value.id,
        modelId: form.value.modelId || '',
        pageCategory: form.value.pageCategory || '',
        requirement: optimizeDialog.requirement,
        customComponents: compNames,
        lcListSlotInfo: extractLcListSlotInfo(code),
        // 传编辑器当前源码，避免后端读到未保存/过期的 DB 版本导致补丁无变化
        vueSource: form.value.vueSource || '',
        selectedDataServices
      })
    });

    if (!response.ok) {
      throw new Error(`HTTP 异常: ${response.status}`);
    }

    const reader = response.body.getReader();
    const decoder = new TextDecoder('utf-8');
    let buffer = '';

    while (true) {
      const { value, done } = await reader.read();
      if (done) break;
      
      buffer += decoder.decode(value, { stream: true });
      const lines = buffer.split('\n');
      buffer = lines.pop();

      for (const line of lines) {
        const trimmed = line.trim();
        if (trimmed.startsWith('data:')) {
          const jsonStr = trimmed.substring(5).trim();
          try {
            const data = JSON.parse(jsonStr);
            const { type, message } = data;
            if (type === 'progress') {
              agentStatusText.value = message;
              addLog(message, 'info');
              if (message.includes('正在收集')) agentPercentage.value = 30;
              else if (message.includes('正在调用')) agentPercentage.value = 60;
            } else if (type === 'error') {
              agentStatusText.value = '代码优化失败';
              addLog(message, 'error');
              agentProgressStatus.value = 'exception';
            } else if (type === 'success') {
              agentPercentage.value = 100;
              const cleanedCode = message.replace(/```vue\n?|```\n?/g, '').trim();
              if (cleanedCode === sourceBeforeOptimize) {
                agentStatusText.value = '优化完成但源码无变化';
                agentProgressStatus.value = 'warning';
                addLog('AI 返回结果与当前源码相同，页面未发生实际修改。请检查需求描述是否明确，或点击「循环体操作区」标签插入精确代码片段后重试。', 'error');
              } else {
                agentStatusText.value = '代码优化成功！';
                agentProgressStatus.value = 'success';
                form.value.vueSource = cleanedCode;
                addLog('页面优化代码已自动重构回填至源码编辑器。', 'success');
                await handleSave();
              }
            } else if (type === 'warning') {
              addLog(message, 'error');
              agentProgressStatus.value = 'warning';
            }
          } catch (e) {
            console.error('解析 SSE 数据段失败:', e);
          }
        }
      }
    }
  } catch (err) {
    addLog(`连接 AI 发生异常: ${err.message}`, 'error');
    agentProgressStatus.value = 'exception';
    agentStatusText.value = '优化失败';
  } finally {
    optimizeDialog.submitting = false;
  }
}

/** 优化需求 */
function handleOptimizeRequirement() {
  if (!openAiDialog) return;
  const promptId = form.value.terminalType === 'pc' ? '148' : '125';
  openAiDialog('优化需求方案', {
    id: promptId,
    nodeId: form.value.pageCategory,
    moduleId: form.value.modelId,
    templateId: form.value.id,
    columnId: '',
    dataId: '',
  }, (resultText) => {
    if (resultText) {
      form.value.pageDescription = resultText;
      proxy.$modal.msgSuccess("需求方案已优化");
    }
  });
}

// 查找分类节点
function findNodeById(list, id) {
  if (!list || !id) return null;
  for (const node of list) {
    if (node.id === id) {
      return node;
    }
    if (node.children && node.children.length > 0) {
      const found = findNodeById(node.children, id);
      if (found) return found;
    }
  }
  return null;
}

/** 编写代码 */
function handleWriteCode() {
  if (!openAiDialog) return;

  const currentNode = findNodeById(categoryOptions.value, form.value.pageCategory);
  const isWorkPortal = currentNode && currentNode.value === 'work_portal';

  if (isWorkPortal) {
    // 提示词：推荐工作门户
    const promptId = "314685957855121408";
       
      openAiDialog(form.value.terminalType === 'pc' ? '自动编写电脑端' : '自动编写移动端', {
        id: promptId,
        nodeId: form.value.pageCategory,
        moduleId: form.value.modelId,
        templateId: form.value.id,
        columnId: '',
        dataId: '',
   
      }, (resultText) => {
        if (resultText) {
          // 过滤 ```vue 等 markdown 标识
          const cleanedCode = resultText.replace(/```vue\n?|```\n?/g, '').trim();
          form.value.vueSource = cleanedCode;
          proxy.$modal.msgSuccess("代码已编写");
        }
      });
  } else {
    const promptId = form.value.terminalType === 'pc' ? '129' : '115';

    openAiDialog(form.value.terminalType === 'pc' ? '自动编写电脑端' : '自动编写移动端', {
      id: promptId,
      nodeId: form.value.pageCategory,
      moduleId: form.value.modelId,
      templateId: form.value.id,
      columnId: '',
      dataId: '',
    }, (resultText) => {
      if (resultText) {
        // 过滤 ```vue 等 markdown 标识
        const cleanedCode = resultText.replace(/```vue\n?|```\n?/g, '').trim();
        form.value.vueSource = cleanedCode;
        proxy.$modal.msgSuccess("代码已编写");
      }
    });
  }
}

/** 提交发布 */
function submitPublish() {
  proxy.$refs["publishRef"].validate(async valid => {
    if (!valid) return;

    publishing.value = true;
    proxy.$modal.loading("正在编译并发布，大约需要 10-30 秒，请耐心等待...");

    try {
      await publishPageVersion(publishForm.value);
      publishOpen.value = false;
      proxy.$modal.msgSuccess("编译并发布成功！");
      currentVersion.value = publishForm.value.versionNum;
    } finally {
      proxy.$modal.closeLoading();
      publishing.value = false;
    }
  });
}

/** 历史版本查看 */
function handleVersionHistory(row) {
  versionQueryParams.value.pageCode = row.pageCode;
  versionQueryParams.value.terminalType = row.terminalType;
  versionQueryParams.value.modelId = row.modelId;
  versionQueryParams.value.pageNum = 1;
  versionOpen.value = true;
  getVersionList();
}

/** 查询版本列表 */
function getVersionList() {
  versionLoading.value = true;
  listPageVersions(versionQueryParams.value).then(response => {
    const list = response.rows || [];
    versionList.value = list.filter(item => !item.versionNum.startsWith('test-'));
    versionTotal.value = versionList.value.length;
  }).finally(() => {
    versionLoading.value = false;
  });
}

/** 回退版本 */
function handleRollback(row) {
  proxy.$modal.confirm(`确认要将页面回滚到版本 ${row.versionNum} 吗？`).then(function () {
    return rollbackPageVersion({
      pageCode: row.pageCode,
      versionNum: row.versionNum,
      terminalType: row.terminalType,
      modelId: row.modelId
    });
  }).then(() => {
    proxy.$modal.msgSuccess("回退成功，源码已还原，预览已生效");
    versionOpen.value = false;
    // 重新加载当前页面数据以更新编辑器代码
    if (form.value.id) {
      loadData(form.value.id);
    }
  });

}

/** 下一步 */
function handleNext() {
  if (currentStep.value < steps.length - 1) {
    currentStep.value++;
  }
}

/** 切换终端（PC/手机） */
async function handleTerminalSwitch() {
  const targetTerminal = form.value.terminalType === 'pc' ? 'mobile' : 'pc';
  const targetLabel = targetTerminal === 'mobile' ? '手机版' : '电脑端';

  proxy.$modal.loading(`正在切换到${targetLabel}...`);

  try {
    // 1. 检查是否存在对应终端的页面
    const res = await listPageSource({
      pageCode: form.value.pageCode,
      terminalType: targetTerminal
    });

    let targetId;
    const list = res.rows || res.data?.records || res.data || [];

    if (list.length > 0) {
      targetId = list[0].id;
    } else {
      // 2. 如果不存在，则以当前页面为模板创建一个
      const newData = {
        ...form.value,
        id: undefined,
        terminalType: targetTerminal,
        pageName: form.value.pageName
      };
      const saveRes = await savePageSource(newData);
      // 利用后端返回的 ID (AjaxResult.data)
      targetId = saveRes.data?.id;

      // 如果后端没返回 ID，降级从列表重新查询
      if (!targetId) {
        const resCheck = await listPageSource({
          pageCode: form.value.pageCode,
          terminalType: targetTerminal
        });
        const listCheck = resCheck.rows || resCheck.data?.records || resCheck.data || [];
        if (listCheck.length > 0) {
          targetId = listCheck[0].id;
        }
      }
    }

    if (targetId) {
      router.push(getAppPath(`/ai/write/${targetId}`));
    } else {
      proxy.$modal.msgError(`切换失败，无法确定${targetLabel}页面 ID`);
    }
  } catch (e) {
    console.error(e);
    proxy.$modal.msgError("操作失败");
  } finally {
    proxy.$modal.closeLoading();
  }
}

/** 上一步 */
function handlePrev() {
  if (currentStep.value > 0) {
    currentStep.value--;
  }
}

/** 返回上一页 */
function handleBack() {
  router.back();
}

/** 搜索关联的数据服务 */
function handleServiceQuery() {
  serviceQueryParams.pageNum = 1;
  getAssociatedServices();
}

/** 获取关联的数据服务 */
function getAssociatedServices() {
  if (!form.value.id) return;
  serviceLoading.value = true;
  listDataService({
    ...serviceQueryParams,
    pageId: form.value.id,
    type: '2' // 只显示自定义SQL类型的接口
  }).then(response => {
    associatedServices.value = response.rows || [];
    serviceTotal.value = response.total || 0;
    serviceLoading.value = false;
  }).catch(() => {
    serviceLoading.value = false;
  });
}

/** 新增数据服务 */
function handleAddService() {
  if (!form.value.id) {
    proxy.$modal.msgWarning("请先保存当前页面数据，再添加数据服务");
    return;
  }
  isView.value = false;
  dataServiceTitle.value = "新增数据服务";
  serviceData.value = {
    pageId: form.value.id, // 默认绑定当前页面 ID
    type: '2' // 默认设为自定义SQL类型
  };
  dataServiceOpen.value = true;
}

/** 打开智能编写数据服务 */
function handleOpenSmartWriteService() {
  if (!form.value.id) {
    proxy.$modal.msgWarning("请先保存当前页面数据，再智能编写数据服务");
    return;
  }
  smartWriteOpen.value = true;
}

/** 智能编写进度 → 复用 Agent 进度弹窗 */
function handleSmartWriteProgress(payload) {
  if (!payload) return;
  if (payload.phase === 'start') {
    agentDialogMode.value = 'smartWrite';
    agentDialogOpen.value = true;
    agentRunning.value = true;
    agentPercentage.value = payload.percentage || 5;
    agentProgressStatus.value = '';
    agentStatusText.value = payload.statusText || '正在智能编写数据服务...';
    agentLogs.value = [];
  } else {
    if (payload.percentage !== undefined) {
      agentPercentage.value = payload.percentage;
    }
    if (payload.statusText) {
      agentStatusText.value = payload.statusText;
    }
    if (payload.phase === 'done') {
      agentRunning.value = false;
      agentProgressStatus.value = 'success';
    } else if (payload.phase === 'error') {
      agentRunning.value = false;
      agentProgressStatus.value = 'exception';
    }
  }
  if (payload.log) {
    const time = new Date().toLocaleTimeString();
    agentLogs.value.push({ time, text: payload.log.text, type: payload.log.type || 'info' });
    nextTick(() => {
      const el = document.querySelector('.agent-logs-box');
      if (el) {
        el.scrollTop = el.scrollHeight;
      }
    });
  }
}

/** 智能编写成功后刷新数据服务列表 */
function handleSmartWriteSuccess() {
  serviceQueryParams.code = undefined;
  serviceQueryParams.pageNum = 1;
  getAssociatedServices();
}

/** 修改数据服务 */
function handleEditService(row) {
  isView.value = false;
  dataServiceTitle.value = "修改数据服务";
  serviceData.value = { ...row };
  dataServiceOpen.value = true;
}

/** 复制数据服务接口调用 */
function handleCopyServiceUsage(row) {
  const method = (row.method || 'GET').toLowerCase();
  const paramField = method === 'get' ? 'params' : 'data';
  const codeSnippet = `request({
  url: '/lowcode/api/execute/${row.code}',
  method: '${method}',
  ${paramField}: {}
}).then(res => {
  console.log('数据服务[${row.name}]返回结果:', res);
}).catch(err => {
  console.error(err);
});`;

  copyText(codeSnippet).then(() => {
    proxy.$modal.msgSuccess("接口调用代码已复制至剪贴板");
  }).catch(err => {
    proxy.$modal.msgError("复制失败");
  });
}

/** 删除数据服务 */
function handleDeleteService(row) {
  const id = row.id;
  proxy.$modal.confirm('是否确认删除数据服务名称为 "' + row.name + '" 的数据项？').then(function() {
    return delDataService(id);
  }).then(() => {
    handleServiceQuery();
    proxy.$modal.msgSuccess("删除成功");
  }).catch(() => {});
}

/** 测试数据服务 */
function handleTestService(row) {
  testData.value = { ...row };
  testOpen.value = true;
}

/** 打开开发向导 */
function handleOpenDevWizard() {
  currentWizardStep.value = 0;
  wizardAnalysisCode.value = '';
  wizardSqlCode.value = '';
  wizardJsonConfig.value = '';
  wizardScriptBaseCode.value = '';
  wizardScriptCode.value = '';
  wizardTemplateCode.value = '';
  wizardVueCode.value = '';
  wizardSqlList.value = [];
  wizardOpen.value = true;

  loadWizardPrompt(0);
}

/** 将步骤 1.1 字段映射分析注入后续步骤提示词 */
function injectWizardAnalysis(promptContent) {
  if (!promptContent || !wizardAnalysisCode.value) {
    return promptContent;
  }
  const analysis = wizardAnalysisCode.value;
  if (promptContent.includes('[此处粘贴阶段1.1生成的分析与映射结果]')) {
    return promptContent.replace('[此处粘贴阶段1.1生成的分析与映射结果]', analysis);
  }
  if (promptContent.includes('[请在此处粘贴阶段1.1生成的分析与映射结果]')) {
    return promptContent.replace('[请在此处粘贴阶段1.1生成的分析与映射结果]', analysis);
  }
  return promptContent;
}

/** 加载特定向导步骤的提示词 */
function loadWizardPrompt(step) {
  if (step === 0) {
    proxy.$modal.loading("正在生成第一步提示词...");
    request({
      url: '/ai/prompt/detail',
      method: 'get',
      params: {
        id: '320000000000000001',
        nodeId: form.value.pageCategory || '',
        moduleId: form.value.modelId || '',
        templateId: form.value.id || '',
        columnId: '',
        dataServiceId: '',
        selectedModelIds: '',
        dataId: ''
      }
    }).then(res => {
      let promptContent = res.data || res.content || '';
      wizardContent.value = promptContent;
    }).catch(e => {
      console.error("加载第一步提示词失败", e);
      wizardContent.value = wizardDefaultContent[0];
    }).finally(() => {
      proxy.$modal.closeLoading();
    });
  } else if (step === 1) {
    proxy.$modal.loading("正在生成第二步提示词...");
    request({
      url: '/ai/prompt/detail',
      method: 'get',
      params: {
        id: '320000000000000002',
        nodeId: form.value.pageCategory || '',
        moduleId: form.value.modelId || '',
        templateId: form.value.id || '',
        columnId: '',
        dataServiceId: '',
        selectedModelIds: '',
        dataId: ''
      }
    }).then(res => {
      let promptContent = res.data || res.content || '';
      if (promptContent.includes('[此处粘贴阶段1.1生成的分析与映射结果]')) {
        promptContent = promptContent.replace('[此处粘贴阶段1.1生成的分析与映射结果]', wizardAnalysisCode.value);
      } else {
        promptContent = promptContent.replace('[请在此处粘贴阶段1.1生成的分析与映射结果]', wizardAnalysisCode.value);
      }
      wizardContent.value = promptContent;
    }).catch(e => {
      console.error("加载第二步提示词失败", e);
      proxy.$modal.msgError("加载第二步提示词失败: " + e.message);
      wizardContent.value = wizardDefaultContent[1];
    }).finally(() => {
      proxy.$modal.closeLoading();
    });
  } else if (step === 2) {
    proxy.$modal.loading("正在生成第三步提示词...");
    request({
      url: '/ai/prompt/detail',
      method: 'get',
      params: {
        id: '114',
        nodeId: form.value.pageCategory || '',
        moduleId: form.value.modelId || '',
        templateId: form.value.id || '',
        columnId: '',
        dataServiceId: '',
        selectedModelIds: '',
        dataId: ''
      }
    }).then(res => {
      let promptContent = res.data || res.content || '';
      if (promptContent.includes('[此处粘贴阶段1.2生成的SQL设计结果]')) {
        promptContent = promptContent.replace('[此处粘贴阶段1.2生成的SQL设计结果]', wizardSqlCode.value);
      } else {
        promptContent = promptContent.replace('[请在此处粘贴阶段1.2生成的SQL设计结果]', wizardSqlCode.value);
      }
      wizardContent.value = promptContent;
    }).catch(e => {
      console.error("加载第三步提示词失败", e);
      proxy.$modal.msgError("加载第三步提示词失败: " + e.message);
      wizardContent.value = wizardDefaultContent[2];
    }).finally(() => {
      proxy.$modal.closeLoading();
    });
  } else if (step === 3) {
    proxy.$modal.loading("正在生成第四步提示词...");
    request({
      url: '/ai/prompt/detail',
      method: 'get',
      params: {
        id: '320000000000000003',
        nodeId: form.value.pageCategory || '',
        moduleId: form.value.modelId || '',
        templateId: form.value.id || '',
        columnId: '',
        dataServiceId: '',
        selectedModelIds: '',
        dataId: ''
      }
    }).then(res => {
      let promptContent = res.data || res.content || '';
      if (promptContent.includes('[请在此处粘贴阶段一生成的 JSON 配置数组]')) {
        promptContent = promptContent.replace('[请在此处粘贴阶段一生成的 JSON 配置数组]', wizardJsonConfig.value);
      } else if (promptContent.includes('[此处粘贴阶段一生成的 JSON 配置数组]')) {
        promptContent = promptContent.replace('[此处粘贴阶段一生成的 JSON 配置数组]', wizardJsonConfig.value);
      } else if (promptContent.includes('{generated_json_config}')) {
        promptContent = promptContent.replace('{generated_json_config}', wizardJsonConfig.value);
      }
      promptContent = injectWizardAnalysis(promptContent);
      wizardContent.value = promptContent;
    }).catch(e => {
      console.error("加载第四步提示词失败", e);
      proxy.$modal.msgError("加载第四步提示词失败: " + e.message);
      wizardContent.value = wizardDefaultContent[3];
    }).finally(() => {
      proxy.$modal.closeLoading();
    });
  } else if (step === 4) {
    proxy.$modal.loading("正在生成第五步提示词...");
    request({
      url: '/ai/prompt/detail',
      method: 'get',
      params: {
        id: '318622790901174272',
        nodeId: form.value.pageCategory || '',
        moduleId: form.value.modelId || '',
        templateId: form.value.id || '',
        columnId: '',
        dataServiceId: '',
        selectedModelIds: '',
        dataId: ''
      }
    }).then(res => {
      let promptContent = res.data || res.content || '';
      if (promptContent.includes('{generated_base_script}')) {
        promptContent = promptContent.replace('{generated_base_script}', wizardScriptBaseCode.value);
      }
      if (promptContent.includes('{generated_json_config}')) {
        promptContent = promptContent.replace('{generated_json_config}', wizardJsonConfig.value);
      }
      promptContent = injectWizardAnalysis(promptContent);
      wizardContent.value = promptContent;
    }).catch(e => {
      console.error("加载第五步提示词失败", e);
      proxy.$modal.msgError("加载第五步提示词失败: " + e.message);
      wizardContent.value = wizardDefaultContent[4];
    }).finally(() => {
      proxy.$modal.closeLoading();
    });
  } else if (step === 5) {
    proxy.$modal.loading("正在生成第六步提示词...");
    request({
      url: '/ai/prompt/detail',
      method: 'get',
      params: {
        id: '154',
        nodeId: form.value.pageCategory || '',
        moduleId: form.value.modelId || '',
        templateId: form.value.id || '',
        columnId: '',
        dataServiceId: '',
        selectedModelIds: '',
        dataId: ''
      }
    }).then(res => {
      let promptContent = res.data || res.content || '';
      if (promptContent.includes('{generated_script_setup}')) {
        promptContent = promptContent.replace('{generated_script_setup}', wizardScriptCode.value);
      } else if (promptContent.includes('[请在此处粘贴第二步生成的 script setup 代码]')) {
        promptContent = promptContent.replace('[请在此处粘贴第二步生成的 script setup 代码]', wizardScriptCode.value);
      } else if (promptContent.includes('[此处粘贴第二步生成的 script setup 代码]')) {
        promptContent = promptContent.replace('[此处粘贴第二步生成的 script setup 代码]', wizardScriptCode.value);
      }
      promptContent = injectWizardAnalysis(promptContent);
      wizardContent.value = promptContent;
    }).catch(e => {
      console.error("加载第六步提示词失败", e);
      proxy.$modal.msgError("加载第六步提示词失败: " + e.message);
      wizardContent.value = wizardDefaultContent[5];
    }).finally(() => {
      proxy.$modal.closeLoading();
    });
  } else if (step === 6) {
    wizardContent.value = wizardDefaultContent[6];
  }
}

/** 向导上一步 */
function handleWizardPrev() {
  if (currentWizardStep.value > 0) {
    currentWizardStep.value--;
    loadWizardPrompt(currentWizardStep.value);
  }
}

/** 向导下一步 */
async function handleWizardNext() {
  if (currentWizardStep.value === 0) {
    if (!wizardAnalysisCode.value || !wizardAnalysisCode.value.trim()) {
      proxy.$modal.msgWarning("请粘贴分析与映射报告");
      return;
    }
    currentWizardStep.value++;
    loadWizardPrompt(currentWizardStep.value);
  } else if (currentWizardStep.value === 1) {
    if (!wizardSqlCode.value || !wizardSqlCode.value.trim()) {
      proxy.$modal.msgWarning("请粘贴业务 SQL 语句设计结果");
      return;
    }
    currentWizardStep.value++;
    loadWizardPrompt(currentWizardStep.value);
  } else if (currentWizardStep.value === 2) {
    if (!wizardJsonConfig.value || !wizardJsonConfig.value.trim()) {
      // JSON配置可以为空，直接进入下一步，并将 SQL 列表置空
      wizardSqlList.value = [];
      currentWizardStep.value++;
      loadWizardPrompt(currentWizardStep.value);
      return;
    }
    try {
      const list = JSON.parse(wizardJsonConfig.value);
      if (!Array.isArray(list)) {
        throw new Error("格式必须为 JSON 数组");
      }
      
      // 规范化字段与类型
      list.forEach(item => {
        if (!item.customSql && item.sql) {
          item.customSql = item.sql;
        }
        if (!item.type) {
          item.type = '2'; // 强行设为自定义 SQL
        }
      });

      proxy.$modal.loading("正在校验接口配置及 SQL 语句...");
      let res;
      try {
        res = await request({
          url: '/lowcode/dataService/validate',
          method: 'post',
          headers: {
            ignoreGlobalError: true
          },
          data: list
        });
      } finally {
        proxy.$modal.closeLoading();
      }

      if (res && res.code !== 200) {
        proxy.$modal.msgError(res.msg || "接口配置校验失败");
        return;
      }

      proxy.$modal.msgSuccess("配置校验通过！");
      wizardSqlList.value = list;
      
      // 将校验通过并规范化的 JSON 重新写回输入框
      wizardJsonConfig.value = JSON.stringify(list, null, 2);

      currentWizardStep.value++;
      loadWizardPrompt(currentWizardStep.value);
    } catch (e) {
      proxy.$modal.msgError("JSON 解析或校验失败: " + e.message);
    }
  } else if (currentWizardStep.value === 3) {
    if (!wizardScriptBaseCode.value || !wizardScriptBaseCode.value.trim()) {
      proxy.$modal.msgWarning("请粘贴 Vue 基础脚本 setup 代码");
      return;
    }
    currentWizardStep.value++;
    loadWizardPrompt(currentWizardStep.value);
  } else if (currentWizardStep.value === 4) {
    if (!wizardScriptCode.value || !wizardScriptCode.value.trim()) {
      proxy.$modal.msgWarning("请粘贴 Vue 完整脚本 setup 代码");
      return;
    }
    currentWizardStep.value++;
    loadWizardPrompt(currentWizardStep.value);
  } else if (currentWizardStep.value === 5) {
    if (!wizardTemplateCode.value || !wizardTemplateCode.value.trim()) {
      proxy.$modal.msgWarning("请粘贴 Vue 页面 HTML 模板代码");
      return;
    }
    
    // 组装代码：合并 template + script setup + style scoped
    const cleanCodeBlock = (code) => {
      if (!code) return '';
      return code.replace(/```vue\n?|```html\n?|```javascript\n?|```js\n?|```\n?/gi, '').trim();
    };

    const extractStyleBlock = (sourceCode) => {
      if (!sourceCode) return '<style scoped>\n.iframe-container {\n  max-height: 70vh;\n  overflow-y: auto;\n}\n</style>';
      const match = sourceCode.match(/<style[^>]*>[\s\S]*<\/style>/i);
      if (match) {
        let style = match[0];
        if (!style.includes('.iframe-container')) {
          style = style.replace('</style>', '\n.iframe-container {\n  max-height: 70vh;\n  overflow-y: auto;\n}\n</style>');
        }
        return style;
      }
      return '<style scoped>\n.iframe-container {\n  max-height: 70vh;\n  overflow-y: auto;\n}\n</style>';
    };

    const template = cleanCodeBlock(wizardTemplateCode.value);
    const script = cleanCodeBlock(wizardScriptCode.value);
    const style = extractStyleBlock(form.value.vueSource);
    
    wizardVueCode.value = `${template}\n\n${script}\n\n${style}`;
    
    currentWizardStep.value++;
    loadWizardPrompt(currentWizardStep.value);
  } else {
    // 完成向导，将更新后的 Vue 代码回填 (只有非空时才做改变)
    if (wizardVueCode.value && wizardVueCode.value.trim()) {
      form.value.vueSource = wizardVueCode.value;
    }

    if (wizardSqlList.value && wizardSqlList.value.length > 0) {
      // Agent 已经将数据服务写入数据库，无需再次提交，直接刷新列表并关闭向导
      if (agentDataServiceSaved.value) {
        proxy.$modal.msgSuccess("AI 转换完成，数据服务已由 Agent 自动写入数据库");
        wizardOpen.value = false;
        agentDataServiceSaved.value = false; // 重置标志
        handleServiceQuery(); // 刷新数据服务列表
      } else {
        // 手动向导模式：前端收集数据后批量提交
        const finalData = wizardSqlList.value.map(item => {
          const associatedTables = Array.isArray(item.associatedTables) ? item.associatedTables : [];
          const selectedModules = [];
          associatedTables.forEach(tName => {
            const matched = modelOptions.value.find(m => m.tableName === tName || m.moduleName === tName);
            if (matched) {
              selectedModules.push({
                id: matched.id,
                tableName: matched.tableName,
                moduleName: matched.moduleName
              });
            }
          });
          const aiConfig = {
            selectedModules,
            functionType: item.functionType || 'select',
            queryOutput: item.queryOutput || 'list',
            pageSize: item.pageSize !== undefined ? Number(item.pageSize) : 10,
            listSize: item.listSize !== undefined ? Number(item.listSize) : 10,
            promptText: '',
            aiSql: item.customSql || ''
          };
          return {
            ...item,
            configJson: JSON.stringify({ aiConfig }),
            status: 0,
            type: '2', // 默认类型为 2 (自定义 SQL)
            pageId: form.value.id // 当前页面 ID
          };
        });

        batchAddDataService(finalData).then(response => {
          proxy.$modal.msgSuccess("配置已生成，并成功批量新增数据服务");
          wizardOpen.value = false;
          handleServiceQuery(); // 刷新数据服务列表
        }).catch(e => {
          proxy.$modal.msgError("批量新增失败: " + e.message);
        });
      }
    } else {
      wizardOpen.value = false;
      proxy.$modal.msgWarning("由于没有解析到 SQL 配置，仅关闭向导");
    }
  }
}

/** 移除向导解析出来的 SQL */
function handleRemoveWizardSql(index) {
  wizardSqlList.value.splice(index, 1);
}

/** 请求后端释放 Agent 模板锁 */
async function requestCancelAgent() {
  if (!form.value.id) {
    return;
  }
  try {
    await fetch(import.meta.env.VITE_APP_BASE_API + '/ai/agent/cancel', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': 'Bearer ' + getToken()
      },
      body: JSON.stringify({
        templateId: form.value.id,
        modelId: form.value.modelId || '',
        pageCategory: form.value.pageCategory || ''
      })
    });
  } catch (e) {
    console.warn('释放 Agent 转换锁失败:', e);
  }
}

/** 暂停 AI 一键转换 Agent */
async function handlePauseAgent() {
  if (!agentRunning.value) {
    return;
  }
  agentUserPaused = true;
  await requestCancelAgent();
  agentAbortController?.abort();
  agentStreamReader?.cancel().catch(() => {});
}

/** 启动 AI 一键转换 Agent */
async function handleRunAgent() {
  if (!form.value.id) {
    proxy.$modal.msgWarning('请先保存页面后再执行一键转换');
    return;
  }

  try {
    await savePageSource(form.value);
  } catch (e) {
    proxy.$modal.msgError('保存页面失败，无法启动转换');
    return;
  }

  agentAbortController = new AbortController();
  agentStreamReader = null;
  agentUserPaused = false;
  agentRunning.value = true;
  agentDialogMode.value = 'agent';
  agentDialogOpen.value = true;
  agentPercentage.value = 5;
  agentProgressStatus.value = '';
  agentStatusText.value = '正在启动 AI 转换智能 Agent...';
  agentLogs.value = [];
  
  const addLog = (text, type = 'info') => {
    const time = new Date().toLocaleTimeString();
    agentLogs.value.push({ time, text, type });
    nextTick(() => {
      const el = document.querySelector('.agent-logs-box');
      if (el) {
        el.scrollTop = el.scrollHeight;
      }
    });
  };
  
  addLog('Agent 实例已就绪，正在分析元数据与页面上下文...', 'info');

  // 清理可能残留的模板转换锁（如上次暂停/异常退出未释放）
  await requestCancelAgent();

  try {
    const response = await fetch(import.meta.env.VITE_APP_BASE_API + '/ai/agent/staticToDynamic', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Accept': 'text/event-stream',
        'Authorization': 'Bearer ' + getToken()
      },
      body: JSON.stringify({
        templateId: form.value.id,
        modelId: form.value.modelId || '',
        pageCategory: form.value.pageCategory || ''
      }),
      signal: agentAbortController.signal
    });

    if (!response.ok) {
      throw new Error(`HTTP 异常: ${response.status}`);
    }

    agentStreamReader = response.body.getReader();
    const decoder = new TextDecoder('utf-8');
    let buffer = '';

    while (true) {
      const { value, done } = await agentStreamReader.read();
      if (done) break;
      
      buffer += decoder.decode(value, { stream: true });
      const lines = buffer.split('\n');
      buffer = lines.pop(); // 最后一行为未完成的片段，留作下次拼接

      for (const line of lines) {
        const trimmed = line.trim();
        if (trimmed.startsWith('data:')) {
          const jsonStr = trimmed.substring(5).trim();
          try {
            const data = JSON.parse(jsonStr);
            processAgentEvent(data, addLog);
          } catch (e) {
            console.error('解析 SSE 数据段失败:', e);
          }
        }
      }
    }

    if (agentRunning.value) {
      agentRunning.value = false;
      agentStatusText.value = 'Agent 连接已结束';
    }
  } catch (err) {
    if (err.name === 'AbortError') {
      if (agentUserPaused) {
        addLog('用户已暂停一键转换（前端连接已断开，后台任务可能仍在执行片刻）', 'warning');
        agentStatusText.value = '转换已暂停';
        agentProgressStatus.value = 'warning';
      }
    } else {
      addLog(`连接 Agent 发生异常: ${err.message}`, 'error');
      agentProgressStatus.value = 'exception';
      agentStatusText.value = 'AI 转换失败';
    }
    agentRunning.value = false;
  } finally {
    agentUserPaused = false;
    agentAbortController = null;
    agentStreamReader = null;
  }
}

/** 处理 Agent 实时返回的事件日志（仅记录进度，不回填动态接口开发向导） */
function processAgentEvent(data, addLog) {
  const { type, message } = data;
  if (type === 'progress') {
    agentStatusText.value = message;
    addLog(message, 'info');
    if (message.includes('[0/3]') || message.includes('[0a/3]') || message.includes('[0b/3]') || message.includes('[0c/3]') || message.includes('[0d/3]')) agentPercentage.value = 10;
    else if (message.includes('[1/3]')) agentPercentage.value = 35;
    else if (message.includes('[2/3]')) agentPercentage.value = 65;
    else if (message.includes('[3/3]')) agentPercentage.value = 94;
  } else if (type === 'info') {
    addLog(message, 'info');
  } else if (type === 'warning') {
    addLog(message, 'warning');
  } else if (type === 'error') {
    agentStatusText.value = 'AI 转换失败';
    addLog(message, 'error');
    if (message.includes('正在转换中')) {
      requestCancelAgent().then(() => {
        addLog('已尝试释放转换锁，请重新点击「AI一键转换」', 'warning');
      });
    }
    agentProgressStatus.value = 'exception';
    agentRunning.value = false;
  } else if (type === 'dynamicPage') {
    form.value.vueSource = message;
    addLog('【步骤 0d】API 优先生成页面已保存。', 'success');
  } else if (type === 'staticPage') {
    form.value.vueSource = message;
    addLog('【步骤 0】初始化静态页已生成并保存。', 'success');
  } else if (type === 'step0Analysis') {
    addLog('【步骤 0a】字段区块分析完成。', 'success');
  } else if (type === 'analysis') {
    addLog('【步骤 1.1】字段映射分析完成。', 'success');
  } else if (type === 'sql') {
    addLog('【步骤 1.2】业务 SQL 设计完成。', 'success');
  } else if (type === 'json') {
    addLog('【步骤 1.3】数据服务 JSON 配置生成完成。', 'success');
  } else if (type === 'baseScript') {
    addLog('【步骤 2.1】Vue 基础逻辑 CRUD 代码生成完成。', 'success');
  } else if (type === 'script') {
    addLog('【步骤 2.2】高级交互脚本补全完成。', 'success');
  } else if (type === 'template') {
    addLog('【步骤 3】Vue HTML 模板重写完成。', 'success');
  } else if (type === 'dataServiceSaved') {
    agentDataServiceSaved.value = true;
    addLog(`数据服务已写入数据库，共 ${message} 个`, 'success');
  } else if (type === 'success') {
    agentPercentage.value = 100;
    agentStatusText.value = '智能一键转换成功！';
    addLog(message, 'success');
    agentProgressStatus.value = 'success';
    agentRunning.value = false;

    if (form.value.id) {
      loadData(form.value.id);
    }
    handleServiceQuery();
  }
}



/** 获取特定提示词 */
function handleGetPrompt() {
  const promptId = "165";
  proxy.$modal.loading("正在获取提示词...");
  request({
    url: '/ai/prompt/detail',
    method: 'get',
    params: {
      id: promptId,
      nodeId: form.value.pageCategory || '',
      moduleId: form.value.modelId || '',
      templateId: form.value.id || '',
      columnId: ''
    }
  }).then(res => {
    // res.data 即为替换变量后的提示词内容
    promptDialog.content = res.data || res.content || "";
    promptDialog.open = true;
  }).finally(() => {
    proxy.$modal.closeLoading();
  });
}

/** 导出Vue页面 */
async function handleExportVue() {
  if (!form.value.vueSource) {
    proxy.$modal.msgWarning("暂无页面代码内容，无法导出");
    return;
  }
  // 提取模块结构：有物理表模型则使用表名（modelTableName），无物理表则是子系统分类（pageCategory）
  const moduleName = form.value.modelTableName || form.value.pageCategory || 'default';
  const pageName = form.value.pageCode || form.value.pageName || 'template';

  const isMobile = form.value.terminalType === 'mobile';
  const targetPath = isMobile ? 'huidiandian-ui/src/views/mobile/dynamic/' : 'huidiandian-ui/src/views/pc/dynamic/';

  proxy.$modal.loading("正在压缩并生成导出文件夹...");
  try {
    const zip = new JSZip();
    // 在 ZIP 压缩包中创建对应文件夹结构，并放入 .vue 文件
    zip.folder(moduleName).file(`${pageName}.vue`, form.value.vueSource);

    const blob = await zip.generateAsync({ type: 'blob' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `${moduleName}.zip`;
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    URL.revokeObjectURL(url);
    
    // 弹窗提示用户将解压后的文件夹放入 views 目录下
    proxy.$modal.alert(
      `导出成功！压缩包中已打包好对应的文件夹结构。\n\n请解压该压缩包，并将解压得到的整个文件夹（如 ${moduleName}）直接放入前端项目 ${targetPath} 目录下。\n\n放入该目录后，系统会自动优先读取该本地页面文件，支持本地实时热重载开发！`,
      "导出成功与配置指南"
    );
  } catch (error) {
    console.error("生成压缩包失败:", error);
    proxy.$modal.msgError("导出失败，请重试");
  } finally {
    proxy.$modal.closeLoading();
  }
}
</script>

<style scoped lang="scss">
.workbench-container {
  height: calc(100vh - 84px);
  display: flex;
  flex-direction: column;
  background-color: #f5f7fa;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
}

/* 顶部导航 */
.workbench-header {
  height: 60px;
  background: linear-gradient(90deg, #1d6edc 0%, #175bb5 100%);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  color: white;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.1);
  z-index: 100;

  .header-left {
    display: flex;
    align-items: center;

    .back-icon {
      font-size: 20px;
      cursor: pointer;
      margin-right: 15px;
      padding: 5px;
      border-radius: 50%;
      transition: background 0.3s;

      &:hover {
        background: rgba(255, 255, 255, 0.2);
      }
    }

    .workbench-title {
      font-size: 20px;
      font-weight: 600;
      letter-spacing: 1px;
    }
  }

  .header-actions {
    display: flex;
    gap: 12px;

    .action-btn {
      background: rgba(255, 255, 255, 0.15);
      border: 1px solid rgba(255, 255, 255, 0.3);
      color: white;

      &:hover {
        background: rgba(255, 255, 255, 0.25);
        border-color: white;
      }
    }
  }
}

/* 主体内容 */
.workbench-body {
  flex: 1;
  display: flex;
  overflow: hidden;
}

/* 左侧边栏 */
.workbench-aside {
  width: 280px;
  background: white;
  border-right: 1px solid #e6e9f0;
  display: flex;
  flex-direction: column;
  box-shadow: 2px 0 8px rgba(0, 0, 0, 0.03);

  .aside-header {
    padding: 18px 20px;
    background-color: #e8f3ff;
    color: #303133;
    font-weight: 700;
    display: flex;
    align-items: center;
    gap: 10px;
    border-bottom: 1px solid #dcdfe6;

    .el-icon {
      font-size: 18px;
      color: #1d6edc;
    }
  }

  .aside-content {
    flex: 1;
    overflow-y: auto;
    padding: 24px 20px;

    .config-form {
      :deep(.el-form-item__label) {
        font-weight: 600;
        color: #606266;
        padding-bottom: 8px;
      }

      .readonly-input {
        :deep(.el-input__wrapper) {
          background-color: #f9fbff;
          box-shadow: none;
          border: 1px dashed #dcdfe6;
        }
      }
    }
  }
}

/* 右侧主区域 */
.workbench-main {
  flex: 1;
  background: #fdfdfd;
  display: flex;
  flex-direction: column;
  padding: 0;
  overflow: hidden;

  /* 标签页 */
  .main-tabs {
    background: white;
    display: flex;
    align-items: center;
    border-bottom: 1px solid #e6e9f0;
    padding: 0 10px;
    height: 50px;

    .tab-item {
      padding: 0 24px;
      height: 100%;
      display: flex;
      align-items: center;
      cursor: pointer;
      color: #606266;
      font-size: 14px;
      transition: all 0.3s;
      border-bottom: 3px solid transparent;

      &:hover {
        color: #1d6edc;
        background: #f8fbff;
      }

      &.active {
        color: #1d6edc;
        font-weight: 700;
        border-bottom-color: #1d6edc;
        background: #f0f7ff;
      }
    }

    .tab-extra {
      margin-left: auto;
      padding-right: 15px;
      color: #909399;

      .full-screen {
        cursor: pointer;
        padding: 5px;
        border-radius: 4px;

        &:hover {
          background: #f0f2f5;
          color: #303133;
        }
      }
    }
  }

  /* 操作按钮 */
  .main-actions {
    padding: 20px 30px;
    display: flex;
    gap: 15px;
    background: white;

    .next-btn {
      background: #1d6edc;
      border-color: #1d6edc;

      .el-icon {
        margin-left: 5px;
      }
    }
  }

  /* 编辑器/内容区 */
  .main-editor {
    flex: 1;
    padding: 0 30px 30px;
    overflow-y: auto;

    .content-textarea {
      :deep(.el-textarea__inner) {
        border-radius: 8px;
        padding: 20px;
        font-size: 15px;
        line-height: 1.8;
        color: #333;
        border: 1px solid #e6e9f0;
        box-shadow: 0 2px 12px rgba(0, 0, 0, 0.02);
        background-color: white;

        &:focus {
          border-color: #1d6edc;
          box-shadow: 0 0 0 3px rgba(29, 110, 220, 0.1);
        }
      }
    }

    .prompt-textarea {
      :deep(.el-textarea__inner) {
        border: none;
        background-color: transparent;
        padding: 0;
        font-family: 'Courier New', Courier, monospace;
        font-size: 14px;
        line-height: 1.6;
        color: #333;
        resize: none;
      }
    }

    .service-list-container {
      background: white;
      border-radius: 8px;
      padding: 24px;
      box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05);
      border: 1px solid #e6e9f0;

      .section-title {
        display: flex;
        align-items: center;
        justify-content: space-between;
        margin-bottom: 20px;
        padding-bottom: 12px;
        border-bottom: 1px solid #f0f2f5;

        .title-left {
          display: flex;
          align-items: center;
          gap: 10px;
          font-size: 16px;
          font-weight: 700;
          color: #303133;

          .el-icon {
            color: #1d6edc;
            font-size: 18px;
          }
        }
      }

      .service-pagination {
        margin-top: 20px;
        padding: 0;

        :deep(.el-pagination) {
          justify-content: flex-end;
        }
      }

      .empty-service {
        padding: 40px 0;
      }
    }

    .placeholder-box {
      height: 400px;
      display: flex;
      align-items: center;
      justify-content: center;
      border: 2px dashed #e6e9f0;
      border-radius: 8px;
      color: #909399;
      font-size: 16px;
      background: #fcfcfc;
    }
  }
}

/* 向导对话框样式 */
.wizard-dialog {
  :deep(.el-dialog__body) {
    padding: 0;
  }
}

.wizard-header {
  background-color: #f8f9fb;
  padding: 30px 40px;
  border-bottom: 1px solid #eef0f4;

  .wizard-steps {
    display: flex;
    justify-content: space-between;
    align-items: center;
    max-width: 800px;
    margin: 0 auto;

    .wizard-step-item {
      position: relative;
      display: flex;
      flex-direction: column;
      align-items: center;
      flex: 1;
      gap: 10px;

      .step-num {
        width: 32px;
        height: 32px;
        border-radius: 50%;
        background: white;
        border: 2px solid #dcdfe6;
        display: flex;
        align-items: center;
        justify-content: center;
        font-weight: bold;
        color: #909399;
        z-index: 2;
        transition: all 0.3s;
      }

      .step-text {
        font-size: 14px;
        color: #909399;
        transition: all 0.3s;
      }

      .step-line {
        position: absolute;
        top: 16px;
        left: calc(50% + 20px);
        right: calc(-50% + 20px);
        height: 2px;
        background: #ebedf0;
        z-index: 1;
      }

      &.active {
        .step-num {
          border-color: #1d6edc;
          color: #1d6edc;
        }

        .step-text {
          color: #303133;
        }

        .step-line {
          background: #1d6edc;
        }
      }

      &.current {
        .step-num {
          background: #1d6edc;
          color: white;
        }

        .step-text {
          color: #1d6edc;
          font-weight: bold;
        }
      }
    }
  }
}

.wizard-body {
  padding: 24px 40px;

  .step-indicator {
    display: flex;
    align-items: center;
    gap: 8px;
    color: #1d6edc;
    font-weight: bold;
    font-size: 16px;
    margin-bottom: 20px;

    .el-icon {
      font-size: 18px;
    }
  }

  .box-label {
    font-size: 14px;
    color: #606266;
    margin-bottom: 12px;
    font-weight: 500;
    display: flex;
    justify-content: space-between;
    align-items: center;
  }

  .code-box {
    background-color: #f7f9ff;
    border: 1px solid #e1e8ff;
    border-radius: 8px;
    padding: 20px;
  }

  .question-box {
    background-color: #f7f9ff;
    border: 1px solid #e1e8ff;
    border-radius: 8px;
    padding: 20px;

    .wizard-textarea {
      :deep(.el-textarea__inner) {
        background-color: white;
        border-color: #dcdfe6;
        color: #333;
        font-size: 14px;
        line-height: 1.6;
        padding: 15px;

        &:focus {
          border-color: #1d6edc;
        }
      }
    }
  }
}

.wizard-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px 0;

  .footer-left {
    font-size: 14px;
    color: #909399;

    .highlight {
      color: #1d6edc;
      font-weight: bold;
    }
  }

  .footer-right {
    display: flex;
    gap: 12px;
  }
}

/* 响应式调整 */
@media (max-width: 1200px) {
  .workbench-aside {
    width: 240px;
  }
}

.optimize-dialog-body {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.optimize-insert-tabs {
  :deep(.el-tabs__header) {
    margin-bottom: 0;
  }

  :deep(.el-tabs__content) {
    padding: 10px 12px 12px;
  }

  :deep(.el-tabs__item) {
    display: inline-flex;
    align-items: center;
    gap: 6px;
  }
}

.optimize-tab-badge {
  :deep(.el-badge__content) {
    position: static;
    transform: none;
    margin-left: 2px;
  }
}

.optimize-tab-hint {
  font-size: 12px;
  color: #909399;
  margin-bottom: 8px;
}

.optimize-empty {
  color: #909399;
  font-size: 13px;
  padding: 10px;
  border: 1px dashed #dcdfe6;
  border-radius: 4px;
  background: #fafafa;
}

.optimize-tag-scroll {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  max-height: 220px;
  overflow-y: auto;
  padding: 2px 4px 2px 2px;
}
</style>
