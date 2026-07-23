<template>
  <div class="workbench-container" :class="{ 'is-optimize-drawer-open': optimizeDrawerOpen }">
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
          <template v-if="optimizeStaging.phase === 'diffReview' && !historyDiffViewing">
            <el-button type="success" @click="acceptOptimizeChanges">采纳修改</el-button>
            <el-button type="danger" plain @click="rejectOptimizeChanges">放弃修改</el-button>
          </template>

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
          <div v-if="currentStep === 2" class="step-content code-editor-step">
            <div
              v-if="diffActive || optimizeStaging.phase === 'diffReview'"
              class="optimize-diff-bar"
            >
              <span class="diff-bar-text">
                <template v-if="historyDiffViewing">📜 历史版本对比（只读）</template>
                <template v-else>⚡ AI 优化完成 — {{ diffBarSummary }}</template>
              </span>
              <div class="diff-bar-actions">
                <template v-if="historyDiffViewing">
                  <el-button size="small" @click="exitHistoryDiff">关闭对比</el-button>
                </template>
                <template v-else>
                  <el-button v-if="diffActive" size="small" @click="toggleDiffLayout">
                    {{ diffInlineMode ? '左右对比' : '上下对比' }}
                  </el-button>
                  <el-button type="success" size="small" @click="acceptOptimizeChanges">采纳修改</el-button>
                  <el-button type="danger" size="small" @click="rejectOptimizeChanges">放弃修改</el-button>
                </template>
              </div>
            </div>
            <div id="editor-wrapper" class="editor-wrapper">
              <div id="normal-editor" v-show="!diffActive" class="monaco-editor-wrap">
                <MonacoEditor
                  v-model="form.vueSource"
                  language="html"
                  theme="vs"
                  height="100%"
                  :read-only="editorReadOnly"
                />
              </div>
              <div id="diff-editor" v-show="diffActive" ref="diffContainerRef" class="diff-editor-wrap"></div>
            </div>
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

    <!-- 分区表映射确认：z-index 高于 Agent 进度框，避免被挡住 -->
    <el-dialog title="确认分区表结构映射" v-model="zoneConfirm.open" width="860px" append-to-body
      :z-index="5200" :close-on-click-modal="false" :close-on-press-escape="false" :show-close="false">
      <el-alert v-if="zoneConfirm.hasUnresolved" type="error" show-icon :closable="false" style="margin-bottom: 12px;"
        title="存在未匹配到表结构的分区（标红行），请从白名单选择表后再继续，否则无法继续编写。" />
      <el-table :data="zoneConfirm.zones" border size="small" max-height="420"
        :row-class-name="({ row }) => (!row.optionalTable && !row.tableResolved) ? 'zone-map-row-error' : ''">
        <el-table-column prop="label" label="分区" min-width="140" />
        <el-table-column prop="component" label="组件" width="140" />
        <el-table-column label="物理表" min-width="220">
          <template #default="{ row }">
            <el-select v-if="!row.optionalTable || row.tableName || zoneTableOptions.length"
              v-model="row.tableName" filterable clearable placeholder="请选择表（可输入过滤）" style="width: 100%"
              popper-class="ai-write-confirm-select-dropdown"
              @change="(v) => onZoneTableChange(row, v)">
              <el-option v-for="t in zoneTableOptions" :key="t.value" :label="t.label" :value="t.value" />
            </el-select>
            <span v-else style="color: #909399;">无需绑表</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.optionalTable && !row.tableName" type="info">可选</el-tag>
            <el-tag v-else-if="row.tableResolved" type="success">已匹配</el-tag>
            <el-tag v-else type="danger">未匹配</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="warnReason" label="提示" min-width="200" show-overflow-tooltip>
          <template #default="{ row }">
            <span :style="{ color: row.tableResolved ? '' : '#f56c6c' }">{{ row.warnReason || '-' }}</span>
          </template>
        </el-table-column>
      </el-table>
      <template #footer>
        <el-button @click="submitZoneConfirm(false)">中止编写</el-button>
        <el-button type="primary" :disabled="zoneConfirm.hasUnresolved" @click="submitZoneConfirm(true)">确认并继续</el-button>
      </template>
    </el-dialog>

    <!-- SQL 字段映射确认 -->
    <el-dialog title="确认 SQL 字段映射" v-model="sqlConfirm.open" width="960px" append-to-body
      :z-index="5210" :close-on-click-modal="false" :close-on-press-escape="false" :show-close="false">
      <el-alert v-if="sqlConfirm.hasUnresolved" type="error" show-icon :closable="false" style="margin-bottom: 12px;"
        title="存在未匹配物理列的字段（标红行）。请从选中表的字段中选择物理列后再继续，或中止后调整表结构/需求。" />
      <el-alert v-else-if="sqlConfirm.selectedTables.length" type="info" show-icon :closable="false" style="margin-bottom: 12px;"
        :title="'当前可选表：' + sqlConfirm.selectedTables.join('、')" />
      <el-table :data="sqlConfirm.fieldMappings" border size="small" max-height="360"
        :row-class-name="({ row }) => row.mapped === false ? 'zone-map-row-error' : ''">
        <el-table-column prop="serviceCode" label="服务码" min-width="160" show-overflow-tooltip />
        <el-table-column prop="alias" label="别名" width="130" />
        <el-table-column label="物理列" min-width="240">
          <template #default="{ row }">
            <el-select v-model="row.physicalColumn" filterable clearable allow-create default-first-option
              placeholder="请选择物理列（可输入过滤）" style="width: 100%"
              popper-class="ai-write-confirm-select-dropdown"
              @change="(v) => onSqlFieldChange(row, v)">
              <el-option v-for="c in sqlConfirm.allowedColumns" :key="c.value" :label="c.label" :value="c.value" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column prop="expr" label="表达式" min-width="120" show-overflow-tooltip />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.mapped !== false" type="success">已映射</el-tag>
            <el-tag v-else type="danger">未映射</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="warnReason" label="提示" min-width="160" show-overflow-tooltip>
          <template #default="{ row }">
            <span :style="{ color: row.mapped === false ? '#f56c6c' : '' }">{{ row.warnReason || '-' }}</span>
          </template>
        </el-table-column>
      </el-table>
      <template #footer>
        <el-button @click="submitSqlConfirm(false)">中止编写</el-button>
        <el-button type="primary" @click="submitSqlConfirm(true)">确认并继续</el-button>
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

    <!-- 页面优化侧栏：无遮罩 + 点击穿透，避免挡住 Diff 操作条 -->
    <el-drawer
      v-model="optimizeDrawerOpen"
      title="AI 智能助手"
      direction="rtl"
      size="420px"
      :modal="false"
      modal-penetrable
      :lock-scroll="false"
      :close-on-click-modal="false"
      append-to-body
      class="optimize-assist-drawer"
      @close="handleOptimizeAbort"
      :before-close="handleDrawerBeforeClose"
    >
      <div class="optimize-drawer-body">
        <div v-if="patchApplyBoard.visible" class="optimize-patch-board">
          <div class="optimize-patch-board-title">
            <template v-if="patchApplyBoard.mode === 'full_page'">本轮：整页替换</template>
            <template v-else>
              补丁应用状态
              <span class="optimize-patch-board-stats">
                共 {{ patchApplyBoard.total }} · 已应用 {{ patchApplyBoard.successCount }} · 未应用 {{ patchApplyBoard.failCount }}
              </span>
            </template>
          </div>
          <el-alert
            v-if="patchApplyBoard.candidateStatus === 'pending'"
            type="warning"
            :closable="false"
            show-icon
            class="optimize-patch-gate-alert"
            :title="pendingGateHint"
          />
          <el-alert
            v-else-if="patchApplyBoard.candidateStatus === 'ready'"
            type="success"
            :closable="false"
            show-icon
            class="optimize-patch-gate-alert"
            title="候选已通过门禁，可审阅 Diff"
          />
          <el-alert
            v-else-if="patchApplyBoard.candidateStatus === 'rejected'"
            type="error"
            :closable="false"
            show-icon
            class="optimize-patch-gate-alert"
            title="本轮改动未通过检查，未写入编辑器"
            :description="patchApplyBoard.rejectReason || '请重试；若仍失败可查看下方执行记录'"
          />
          <el-alert
            v-if="patchApplyBoard.mode === 'full_page'"
            type="info"
            :closable="false"
            show-icon
            class="optimize-patch-gate-alert"
            :title="fullPageBoardHint"
          />
          <el-alert
            v-else-if="patchApplyBoard.parseError"
            type="warning"
            :closable="false"
            show-icon
            class="optimize-patch-gate-alert"
            :title="patchApplyBoard.parseError"
          />
          <div v-if="patchApplyBoard.patches.length" class="optimize-patch-board-list">
            <div
              v-for="item in patchApplyBoard.patches"
              :key="'patch-' + item.index"
              class="optimize-patch-item"
              :class="item.success ? 'is-success' : 'is-fail'"
            >
              <div class="optimize-patch-item-header">
                <el-tag :type="item.success ? 'success' : 'danger'" size="small">
                  #{{ item.index }} {{ item.success ? '已应用' : '未应用' }}
                </el-tag>
              </div>
              <div v-if="item.searchSummary" class="optimize-patch-summary">
                <span class="optimize-patch-label">SEARCH</span>{{ item.searchSummary }}
              </div>
              <div v-if="item.replaceSummary" class="optimize-patch-summary">
                <span class="optimize-patch-label">REPLACE</span>{{ item.replaceSummary }}
              </div>
              <div v-if="item.reason" class="optimize-patch-reason">{{ item.reason }}</div>
            </div>
          </div>
        </div>

        <div
          v-if="optimizeStaging.phase === 'running' || (patchApplyBoard.candidateStatus === 'rejected' && progressLogs.length)"
          class="optimize-progress-view"
        >
          <el-progress
            v-if="optimizeStaging.phase === 'running'"
            :percentage="progressPercent"
            :stroke-width="16"
            striped
            striped-flow
          />
          <div class="optimize-progress-status">{{ progressStatus || '正在执行优化...' }}</div>
          <div class="optimize-progress-logs">
            <div
              v-for="(log, idx) in progressLogs"
              :key="idx"
              :class="'log-' + log.type"
            >
              [{{ log.time }}] {{ log.text }}
            </div>
          </div>
        </div>

        <div v-else-if="optimizeStaging.phase === 'diffReview'" class="optimize-diff-review">
          <el-alert
            type="success"
            :closable="false"
            show-icon
            title="AI 优化完成，请在左侧编辑器中审阅 Diff 对比，确认后点击下方或顶部的「采纳修改」/「放弃修改」。"
          />

          <div v-if="optimizeStaging.dataServiceChanges.length > 0" class="optimize-ds-changes">
            <div class="optimize-ds-changes-title">
              数据服务草稿 Diff（{{ optimizeStaging.dataServiceChanges.length }}）
            </div>
            <div
              v-for="change in optimizeStaging.dataServiceChanges"
              :key="(change.draftId || change.id) + '-' + change.action + '-' + (change.versionNo || '')"
              class="optimize-ds-change-card"
            >
              <div class="optimize-ds-change-header">
                <el-tag :type="change.action === 'add' ? 'success' : 'warning'" size="small">
                  {{ change.action === 'add' ? '新增' : '修改' }}
                </el-tag>
                <el-tag v-if="change.versionNo != null" type="info" size="small" effect="plain">
                  v{{ change.versionNo }}
                </el-tag>
                <span class="optimize-ds-change-code">{{ change.code }}</span>
              </div>
              <div class="optimize-ds-change-name">{{ change.name }}</div>
              <div v-if="change.fieldSummary" class="optimize-ds-change-summary">
                变更：{{ change.fieldSummary }}
              </div>
              <div class="optimize-ds-change-actions">
                <el-button link type="primary" size="small" @click="openSqlDiff(change)">SQL 对比</el-button>
                <el-tooltip
                  v-if="change.action === 'add'"
                  content="草稿未入库，无法对正式表测试"
                  placement="top"
                >
                  <span>
                    <el-button link type="info" size="small" disabled>运行测试</el-button>
                  </span>
                </el-tooltip>
                <el-tooltip
                  v-else
                  content="测试的是正式表当前 SQL，不是草稿 SQL"
                  placement="top"
                >
                  <el-button link type="primary" size="small" @click="handleTestDataServiceChange(change)">
                    测试正式表 SQL
                  </el-button>
                </el-tooltip>
              </div>
            </div>
          </div>
        </div>

        <template v-else>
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
              <div class="optimize-tab-hint">优先点更细的子区块；可多选插入。过大区块会自动省略中间内容，并尽量附带关联 script。</div>
              <div v-if="optimizeDialog.components.length === 0" class="optimize-empty">
                页面中未识别到业务区域区块或带 ref 的组件。
              </div>
              <div v-else class="optimize-tag-scroll">
                <el-tag
                  v-for="comp in optimizeDialog.components"
                  :key="comp.key"
                  :type="comp.type === 'ref' ? 'success' : (comp.type === 'tab' ? 'warning' : (comp.type === 'row-actions' ? 'danger' : 'primary'))"
                  :effect="optimizeDialog.selectedKeys.includes(comp.key) ? 'dark' : 'light'"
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

            <el-tab-pane name="modules" label="模块字段">
              <div class="optimize-tab-hint">选择模块后点击字段，可在下方需求框插入「模块名(表名)的字段中文(字段英文)」</div>
              <ModuleFieldInsertPanel @insert="handleOptimizeFieldInsert" />
            </el-tab-pane>

            <el-tab-pane v-if="optimizeHistory.length > 0" name="history">
              <template #label>
                优化历史
                <el-badge
                  :value="optimizeHistory.length"
                  type="info"
                  class="optimize-tab-badge"
                />
              </template>
              <div class="optimize-tab-hint">每次采纳后记录快照，可查看 Diff 或回滚至指定轮次</div>
              <div
                v-for="item in [...optimizeHistory].reverse()"
                :key="item.id"
                class="optimize-history-card"
              >
                <div class="optimize-history-header">
                  <span class="optimize-history-round">第 {{ item.round }} 轮</span>
                  <span class="optimize-history-time">{{ item.acceptedAt }}</span>
                </div>
                <div class="optimize-history-req">{{ item.requirement || '（无需求描述）' }}</div>
                <div v-if="item.dsChangeCount > 0" class="optimize-history-meta">
                  含 {{ item.dsChangeCount }} 个数据服务变更
                  <template v-if="item.dsVersionSummary">（{{ item.dsVersionSummary }}）</template>
                </div>
                <div class="optimize-history-actions">
                  <el-button link type="primary" size="small" @click="viewHistoryDiff(item)">查看 Diff</el-button>
                  <el-button link type="warning" size="small" @click="rollbackToHistory(item)">恢复此版本</el-button>
                </div>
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
              placeholder="请输入修改需求；可写「新建统计接口」「修改数据服务[编码] 的 SQL」等。可切换上方 Tabs 点击标签插入页面代码、数据服务编码或模块字段描述，并说明用途（如静默执行、控制显隐、展示数据等）..."
            />
          </div>

          <div style="margin-top: 12px;">
            <div style="font-weight: bold; margin-bottom: 8px; font-size: 14px; color: #303133;">
              报错/异常信息（可选）:
            </div>
            <el-input
              v-model="optimizeDialog.errorContext"
              type="textarea"
              :rows="4"
              placeholder="可粘贴编译错误、控制台报错或异常现象（如 xxx is not defined、点击无反应）。修 Bug 时优先采信此处原文。"
            />
          </div>

          <div v-if="showSessionActions" class="optimize-session-info">
            <el-alert type="info" :closable="false" show-icon>
              已完成 {{ optimizeStaging.sessionRound }} 轮优化，可继续追加需求或结束对话。
            </el-alert>
          </div>

          <div v-if="compileCheck.status === 'checking'" class="optimize-compile-panel">
            <el-alert type="info" :closable="false" show-icon title="正在校验 Vue 语法..." />
          </div>
          <div v-else-if="compileCheck.status === 'pass'" class="optimize-compile-panel">
            <el-alert type="success" :closable="false" show-icon title="语法校验通过" />
          </div>
          <div v-else-if="compileCheck.status === 'fail'" class="optimize-compile-panel">
            <el-alert type="error" :closable="false" show-icon title="编译校验未通过，建议修复后重新优化" />
            <pre class="compile-error-text">{{ compileCheck.error }}</pre>
            <div class="compile-error-actions">
              <el-button type="warning" size="small" @click="sendErrorToFix">一键送入修复</el-button>
              <el-button type="primary" size="small" :loading="optimizeDialog.submitting" @click="sendErrorAndResubmit">
                填入报错并重新优化
              </el-button>
            </div>
          </div>
          <div v-else-if="compileCheck.status === 'unavailable'" class="optimize-compile-panel">
            <el-alert type="warning" :closable="false" show-icon
              :title="'编译校验服务暂不可用：' + (compileCheck.error || '')" />
          </div>

          <div v-if="!canContinueOptimize && showSessionActions" class="optimize-session-limit">
            <el-alert type="warning" :closable="false" show-icon
              title="已连续优化 3 轮，请先结束当前对话，再开启新优化。" />
          </div>
        </template>
      </div>
      <template #footer>
        <div class="optimize-drawer-footer">
          <template v-if="optimizeStaging.phase === 'idle'">
            <el-button
              type="primary"
              @click="submitPageOptimize"
              :loading="optimizeDialog.submitting"
              :disabled="!canContinueOptimize && showSessionActions"
            >
              {{ showSessionActions ? '继续优化' : '开始优化' }}
            </el-button>
            <el-button v-if="showSessionActions" @click="endOptimizeSession">结束对话</el-button>
            <el-button v-if="showSessionActions" type="danger" plain @click="rollbackSessionAll">放弃全部并回滚</el-button>
            <el-button v-else @click="handleOptimizeAbort">取 消</el-button>
          </template>
          <el-button v-else-if="optimizeStaging.phase === 'running'" disabled>优化进行中...</el-button>
          <template v-else-if="optimizeStaging.phase === 'diffReview'">
            <el-button type="success" @click="acceptOptimizeChanges">采纳修改</el-button>
            <el-button type="danger" plain @click="rejectOptimizeChanges">放弃修改</el-button>
          </template>
        </div>
      </template>
    </el-drawer>

    <DataServiceSqlDiffDialog v-model="sqlDiffOpen" :change="sqlDiffChange" />
    <DataServiceRollbackDialog
      v-model="rollbackDialogOpen"
      :items="rollbackDialogItems"
      @confirm="handleRollbackConfirm"
    />
  </div>
</template>

<script setup name="Write">
import { ref, onMounted, onBeforeUnmount, getCurrentInstance, watch, reactive, computed, nextTick } from 'vue';
import * as monaco from 'monaco-editor';
import JSZip from 'jszip';
import ApiTestDialog from '@/components/lowCode/ApiTestDialog';
import DataServiceDialog from '@/components/lowCode/DataServiceDialog';
import SmartWriteDataServiceDialog from '@/components/lowCode/SmartWriteDataServiceDialog';
import ModuleFieldInsertPanel from '@/components/lowCode/ModuleFieldInsertPanel.vue';
import MonacoEditor from '@/components/lowCode/MonacoEditor.vue';
import DataServiceSqlDiffDialog from '@/components/lowCode/DataServiceSqlDiffDialog.vue';
import DataServiceRollbackDialog from '@/components/lowCode/DataServiceRollbackDialog.vue';
import { usePageOptimize } from '@/composables/usePageOptimize';
import { extractVueTemplateCode, extractElementAt } from '@/composables/useBlockTags';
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
import { listModelTable, listBusinessColumnSimple } from "@/api/lowCode/model";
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

// AI 一键编写 Agent 相关状态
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
/** 上次写入「仍在等待」日志的时间戳，用于节流 ping */
let agentLastPingLogAt = 0;
const categoryOptions = ref([]);
const pageFuncOptions = ref([]);
const modelOptions = ref([]);

// Agent 已写库标志：为 true 时向导最终提交无需再调 batchAddDataService
const agentDataServiceSaved = ref(false);

const zoneConfirm = reactive({
  open: false,
  sessionId: '',
  templateId: '',
  hasUnresolved: false,
  allowedTables: [],
  zones: []
});

/** W1 分区选表选项：优先全部已加载模型表，兜底用后端白名单 */
const zoneTableOptions = computed(() => {
  const seen = new Set();
  const options = [];
  (modelOptions.value || []).forEach((m) => {
    const tableName = m?.tableName;
    if (!tableName || seen.has(tableName)) {
      return;
    }
    seen.add(tableName);
    options.push({
      value: tableName,
      label: m.moduleName ? `${m.moduleName}（${tableName}）` : tableName
    });
  });
  if (options.length) {
    return options;
  }
  return (zoneConfirm.allowedTables || []).map((t) => ({ value: t, label: t }));
});

const sqlConfirm = reactive({
  open: false,
  sessionId: '',
  templateId: '',
  hasUnresolved: false,
  fieldMappings: [],
  selectedTables: [],
  allowedColumns: []
});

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

// ==================== 页面优化（Monaco + Diff + 侧栏） ====================
const diffActive = ref(false);
const diffContainerRef = ref(null);
const diffInlineMode = ref(false);
let diffEditor = null;

async function enterDiffMode(originalCode, newCode) {
  diffActive.value = true;
  await nextTick();
  const container = diffContainerRef.value;
  if (!container) {
    return;
  }
  diffEditor = monaco.editor.createDiffEditor(container, {
    automaticLayout: true,
    readOnly: true,
    renderSideBySide: !diffInlineMode.value,
    originalEditable: false,
    fontSize: 14,
    minimap: { enabled: false },
    scrollBeyondLastLine: false
  });
  diffEditor.setModel({
    original: monaco.editor.createModel(originalCode, 'html'),
    modified: monaco.editor.createModel(newCode, 'html')
  });
}

function exitDiffMode() {
  if (diffEditor) {
    try {
      const model = diffEditor.getModel();
      model?.original?.dispose();
      model?.modified?.dispose();
    } catch (e) {
      console.warn('Diff model dispose 异常（已忽略）:', e);
    }
    try {
      diffEditor.dispose();
    } catch (e) {
      console.warn('Diff editor dispose 异常（已忽略）:', e);
    }
    diffEditor = null;
  }
  diffActive.value = false;
}

function toggleDiffLayout() {
  diffInlineMode.value = !diffInlineMode.value;
  if (diffEditor) {
    diffEditor.updateOptions({ renderSideBySide: !diffInlineMode.value });
  }
}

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

/** 查询全部模型表（供 W1 分区表映射选择、数据服务关联匹配） */
function getModelList() {
  listModelTable({ page: 1, size: 10000 }).then(response => {
    modelOptions.value = response.data?.records || response.rows || [];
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
    const showTree = wrapperCode && /\blc_lclist_\d+_prop_showTree\b/.test(wrapperCode)
      || (wrapperCode && /v-if\s*=\s*["'][^"']*\blc_lclist_\d+_prop_showTree\b/.test(wrapperCode));
    if (wrapperCode && (showTree || (wrapperCode.includes('@node-click') && wrapperCode.includes('_handleTreeNodeClick')))) {
      slots.push({
        slotName: 'tree-click',
        vars: 'nodeData',
        region: `解包列表左树点击区（须写入 ${prefix}_queryParams[${prefix}_prop_treeRelationField.value] 并调用 ${prefix}_handleQuery）`
      });
    }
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

const {
  drawerOpen: optimizeDrawerOpen,
  requirementInputRef,
  editorReadOnly,
  optimizeDialog,
  optimizeStaging,
  progressLogs,
  progressStatus,
  progressPercent,
  canContinueOptimize,
  showSessionActions,
  diffBarSummary,
  compileCheck,
  optimizeHistory,
  historyDiffViewing,
  patchApplyBoard,
  fullPageBoardHint,
  pendingGateHint,
  sqlDiffOpen,
  sqlDiffChange,
  rollbackDialogOpen,
  rollbackDialogItems,
  registerDiffCallbacks,
  handlePageOptimize,
  handleOptimizeComponentClick,
  handleOptimizeDataServiceClick,
  handleOptimizeFieldInsert,
  submitPageOptimize,
  acceptOptimizeChanges,
  rejectOptimizeChanges,
  rollbackSessionAll,
  endOptimizeSession,
  handleOptimizeAbort,
  handleDrawerBeforeClose,
  openSqlDiff,
  handleTestDataServiceChange,
  handleRollbackConfirm,
  sendErrorToFix,
  sendErrorAndResubmit,
  viewHistoryDiff,
  exitHistoryDiff,
  rollbackToHistory,
  cleanupOnUnmount
} = usePageOptimize({
  form,
  proxy,
  onSave: handleSave,
  extractLcListSlotInfo,
  onTestDataService: (row) => {
    testData.value = { ...row };
    testOpen.value = true;
  }
});

registerDiffCallbacks({ enterDiff: enterDiffMode, exitDiff: exitDiffMode });

watch(optimizeDrawerOpen, async (open) => {
  // 侧栏开合后主区宽度变化，等动画结束再触发布局，避免 Diff 半截空白
  if (!diffActive.value || !diffEditor) {
    return;
  }
  await nextTick();
  setTimeout(() => {
    try {
      diffEditor?.layout();
    } catch (e) {
      console.warn('Diff layout 刷新失败（已忽略）:', e);
    }
  }, open ? 320 : 50);
});

onBeforeUnmount(() => {
  cleanupOnUnmount();
});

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
        proxy.$modal.msgSuccess("AI 一键编写完成，数据服务已由 Agent 自动写入数据库");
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
    console.warn('释放 Agent 编写任务锁失败:', e);
  }
}

/** 暂停 AI 一键编写 Agent */
async function handlePauseAgent() {
  if (!agentRunning.value) {
    return;
  }
  agentUserPaused = true;
  await requestCancelAgent();
  agentAbortController?.abort();
  agentStreamReader?.cancel().catch(() => {});
}

/** 启动 AI 一键编写 Agent */
async function handleRunAgent() {
  if (!form.value.id) {
    proxy.$modal.msgWarning('请先保存页面后再执行一键编写');
    return;
  }

  try {
    await savePageSource(form.value);
  } catch (e) {
    proxy.$modal.msgError('保存页面失败，无法启动一键编写');
    return;
  }

  agentAbortController = new AbortController();
  agentStreamReader = null;
  agentUserPaused = false;
  agentLastPingLogAt = 0;
  agentRunning.value = true;
  agentDialogMode.value = 'agent';
  agentDialogOpen.value = true;
  agentPercentage.value = 5;
  agentProgressStatus.value = '';
  agentStatusText.value = '正在启动 AI 一键编写 Agent...';
  agentLogs.value = [];
  
  const addLog = (text, type = 'info') => {
    const logs = agentLogs.value;
    const last = logs.length ? logs[logs.length - 1] : null;
    // 结构化事件与兼容 progress 可能同文案连发，跳过连续重复
    if (last && last.text === text && last.type === type) {
      return;
    }
    const time = new Date().toLocaleTimeString();
    logs.push({ time, text, type });
    nextTick(() => {
      const el = document.querySelector('.agent-logs-box');
      if (el) {
        el.scrollTop = el.scrollHeight;
      }
    });
  };
  
  addLog('正在连接一键编写流水线，准备加载页面模板上下文...', 'info');

  // 清理可能残留的编写任务锁（如上次暂停/异常退出未释放）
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
      // 按 SSE 事件边界 \n\n 拆分；兼容 \r\n，并合并同一事件的多行 data:
      buffer = buffer.replace(/\r\n/g, '\n').replace(/\r/g, '\n');
      let sep;
      while ((sep = buffer.indexOf('\n\n')) >= 0) {
        const rawEvent = buffer.slice(0, sep);
        buffer = buffer.slice(sep + 2);
        const dataLines = [];
        for (const line of rawEvent.split('\n')) {
          if (line.startsWith('data:')) {
            dataLines.push(line.slice(5).replace(/^ /, ''));
          }
        }
        if (!dataLines.length) {
          continue;
        }
        const jsonStr = dataLines.join('\n').trim();
        if (!jsonStr) {
          continue;
        }
        try {
          const data = JSON.parse(jsonStr);
          processAgentEvent(data, addLog);
        } catch (e) {
          console.error('解析 SSE 数据段失败:', e, jsonStr.slice(0, 200));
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
        addLog('用户已暂停一键编写（前端连接已断开，后台任务可能仍在执行片刻）', 'warning');
        agentStatusText.value = '一键编写已暂停';
        agentProgressStatus.value = 'warning';
      }
    } else {
      addLog(`连接 Agent 发生异常: ${err.message}`, 'error');
      agentProgressStatus.value = 'exception';
      agentStatusText.value = 'AI 一键编写失败';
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

  // 结构化步骤事件：进度由 stepId/status 字段驱动，message 仅展示
  if (type === 'pipeline_started') {
    agentPercentage.value = 5;
    agentStatusText.value = message || '流水线已启动';
    addLog(message || '流水线已启动', 'info');
    return;
  }
  if (type === 'step_started') {
    applyStepProgress(data.stepId, 'started');
    if (message) {
      agentStatusText.value = message;
      addLog(message, 'info');
    }
    return;
  }
  if (type === 'step_retrying') {
    if (message) {
      addLog(message, 'warning');
    }
    return;
  }
  if (type === 'step_succeeded') {
    applyStepProgress(data.stepId, 'succeeded');
    if (message) {
      addLog(message, 'success');
    }
    return;
  }
  if (type === 'step_failed') {
    agentProgressStatus.value = 'exception';
    agentStatusText.value = message || '步骤失败';
    agentRunning.value = false;
    if (message) {
      addLog(message, 'error');
    }
    return;
  }
  if (type === 'pipeline_finished') {
    const ok = data.payload && data.payload.success === true;
    if (ok) {
      agentPercentage.value = 100;
      agentProgressStatus.value = 'success';
      agentStatusText.value = message || 'AI 一键编写成功！';
      agentRunning.value = false;
      if (form.value.id) {
        loadData(form.value.id);
      }
      handleServiceQuery();
    } else {
      agentProgressStatus.value = 'exception';
      agentStatusText.value = message || '流水线结束';
      agentRunning.value = false;
    }
    if (message) {
      addLog(message, ok ? 'success' : 'error');
    }
    return;
  }

  if (type === 'ping') {
    // 后端 15s 心跳：只刷新状态文案，避免日志刷屏；每约 60s 记一条，消除「假死」感
    agentStatusText.value = agentStatusText.value || '流水线运行中，等待大模型响应…';
    const now = Date.now();
    if (!agentLastPingLogAt || now - agentLastPingLogAt >= 60000) {
      agentLastPingLogAt = now;
      addLog('仍在等待中（连接正常，大模型尚未返回）…', 'info');
    }
  } else if (type === 'progress') {
    agentStatusText.value = message;
    addLog(message, 'info');
    // 兼容旧版：仅在尚无结构化事件驱动进度时，用文本标签估算
    if (message.includes('[0/3]') || message.includes('[0a/3]') || message.includes('[0b/3]') || message.includes('[0c/3]') || message.includes('[0d/3]')) agentPercentage.value = 10;
    else if (message.includes('[1/3]')) agentPercentage.value = 35;
    else if (message.includes('[2/3]')) agentPercentage.value = 65;
    else if (message.includes('[3/3]')) agentPercentage.value = 94;
    // 后端已进入确认等待，但确认事件未落到弹窗时给出提示
    if (message.includes('等待用户确认分区表映射') && !zoneConfirm.open) {
      addLog('未收到分区确认载荷，若弹窗未出现请暂停后重试（已修复大包 SSE 冲掉确认事件的问题）', 'warning');
    }
    if (message.includes('等待用户确认 SQL 字段映射') && !sqlConfirm.open) {
      addLog('未收到 SQL 字段确认载荷，若弹窗未出现请暂停后重试', 'warning');
    }
  } else if (type === 'info') {
    addLog(message, 'info');
  } else if (type === 'warning') {
    addLog(message, 'warning');
  } else if (type === 'error') {
    agentStatusText.value = 'AI 一键编写失败';
    addLog(message, 'error');
    if (message.includes('正在一键编写中') || message.includes('正在转换中')) {
      requestCancelAgent().then(() => {
        addLog('已尝试释放编写任务锁，请重新点击「AI一键编写」', 'warning');
      });
    }
    agentProgressStatus.value = 'exception';
    agentRunning.value = false;
  } else if (type === 'dynamicPage') {
    form.value.vueSource = message;
    addLog('【W3】Vue 页面已通过编译门禁并保存。', 'success');
  } else if (type === 'staticPage') {
    form.value.vueSource = message;
    addLog('【步骤 0】初始化静态页已生成并保存。', 'success');
  } else if (type === 'step0Analysis') {
    addLog('【步骤 0a】字段区块分析完成。', 'success');
  } else if (type === 'analysis' || type === 'sql' || type === 'json') {
    // 产物事件：步骤成功文案已由 step_succeeded 输出，此处不再重复记日志
  } else if (type === 'baseScript') {
    addLog('【步骤 2.1】Vue 基础逻辑 CRUD 代码生成完成。', 'success');
  } else if (type === 'script') {
    addLog('【步骤 2.2】高级交互脚本补全完成。', 'success');
  } else if (type === 'template') {
    addLog('【步骤 3】Vue HTML 模板重写完成。', 'success');
  } else if (type === 'dataServiceSaved') {
    agentDataServiceSaved.value = true;
    addLog(`最终事务提交完成，已发布数据服务 ${message} 个。`, 'success');
  } else if (type === 'confirm_zone_mapping') {
    openZoneConfirm(data.payload || {}, message, addLog);
  } else if (type === 'confirm_sql_fields') {
    openSqlConfirm(data.payload || {}, message, addLog);
  } else if (type === 'success') {
    agentPercentage.value = 100;
    agentStatusText.value = 'AI 一键编写成功！';
    addLog(message, 'success');
    agentProgressStatus.value = 'success';
    agentRunning.value = false;

    if (form.value.id) {
      loadData(form.value.id);
    }
    handleServiceQuery();
  }
}

/** 按结构化 stepId 更新进度条（不依赖 message 文本） */
function applyStepProgress(stepId, phase) {
  if (!stepId) {
    return;
  }
  const started = {
    W1: 20,
    W2: 50,
    W3: 75
  };
  const succeeded = {
    W1: 40,
    W2: 70,
    W3: 95
  };
  const map = phase === 'succeeded' ? succeeded : started;
  if (map[stepId] != null) {
    agentPercentage.value = map[stepId];
  }
}

function recomputeZoneUnresolved() {
  zoneConfirm.hasUnresolved = (zoneConfirm.zones || []).some(
    (z) => !z.optionalTable && !z.tableResolved
  );
}

function onZoneTableChange(row, value) {
  row.tableName = value || '';
  row.tableResolved = !!row.tableName;
  row.warnReason = row.tableResolved ? '' : '未检测到符合需求的表结构，请先建模或从白名单选择表';
  recomputeZoneUnresolved();
}

function openZoneConfirm(payload, message, addLog) {
  let body = payload;
  if (typeof body === 'string') {
    try {
      body = JSON.parse(body);
    } catch (e) {
      addLog('分区确认载荷解析失败：' + (e.message || e), 'error');
      body = {};
    }
  }
  body = body || {};
  zoneConfirm.sessionId = body.sessionId || '';
  zoneConfirm.templateId = body.templateId || form.value.id || '';
  zoneConfirm.allowedTables = body.allowedTables || [];
  zoneConfirm.zones = (body.zones || []).map((z) => ({ ...z }));
  recomputeZoneUnresolved();
  nextTick(() => {
    zoneConfirm.open = true;
  });
  agentStatusText.value = message || '请确认分区表映射';
  addLog(message || '等待确认分区表映射', zoneConfirm.hasUnresolved ? 'warning' : 'info');
  if (!(body.zones || []).length) {
    addLog('分区确认 zones 为空，请检查 W1 mapping 是否含 components/nativeBlocks', 'warning');
  }
}

async function submitZoneConfirm(approved) {
  if (approved) {
    recomputeZoneUnresolved();
    if (zoneConfirm.hasUnresolved) {
      proxy.$modal.msgError('仍有分区未选择表结构（标红），请全部选表后再继续');
      return;
    }
  }
  try {
    await request({
      url: '/ai/agent/confirmMapping',
      method: 'post',
      data: {
        sessionId: zoneConfirm.sessionId,
        templateId: zoneConfirm.templateId,
        stage: 'zone_mapping',
        approved,
        zones: zoneConfirm.zones.map((z) => ({
          slot: z.slot,
          tableName: z.tableName || '',
          source: z.source,
          optionalTable: !!z.optionalTable
        }))
      }
    });
    zoneConfirm.open = false;
    if (!approved) {
      agentRunning.value = false;
      agentProgressStatus.value = 'exception';
      agentStatusText.value = '已中止编写';
    }
  } catch (e) {
    proxy.$modal.msgError('提交确认失败：' + (e.message || e));
  }
}

function openSqlConfirm(payload, message, addLog) {
  let body = payload;
  if (typeof body === 'string') {
    try {
      body = JSON.parse(body);
    } catch (e) {
      addLog('SQL 确认载荷解析失败：' + (e.message || e), 'error');
      body = {};
    }
  }
  body = body || {};
  sqlConfirm.sessionId = body.sessionId || '';
  sqlConfirm.templateId = body.templateId || form.value.id || '';
  sqlConfirm.fieldMappings = (body.fieldMappings || []).map((m) => ({ ...m }));
  const fromPayload = body.selectedTables || [];
  const fromZones = (zoneConfirm.zones || []).map((z) => z.tableName).filter(Boolean);
  sqlConfirm.selectedTables = [...new Set([...(fromPayload.length ? fromPayload : fromZones)])];
  sqlConfirm.allowedColumns = (body.allowedColumns || []).map((c) => ({
    value: c.value || c.columnName || c,
    label: c.label || c.value || c.columnName || c,
    tableName: c.tableName || '',
    columnName: c.columnName || c.value || c
  }));
  reconcileSqlFieldMapped();
  nextTick(() => {
    sqlConfirm.open = true;
  });
  agentStatusText.value = message || '请确认 SQL 字段映射';
  addLog(message || '等待确认 SQL 字段映射', sqlConfirm.hasUnresolved ? 'warning' : 'info');
  ensureSqlColumnOptions();
}

function recomputeSqlUnresolved() {
  sqlConfirm.hasUnresolved = (sqlConfirm.fieldMappings || []).some((m) => m.mapped === false);
}

/**
 * 后端可能因白名单与下拉不同源把 mapped=false 下发；
 * 若 physicalColumn 已能匹配 allowedColumns，前端纠正为已映射。
 */
function reconcileSqlFieldMapped() {
  const cols = sqlConfirm.allowedColumns || [];
  for (const row of sqlConfirm.fieldMappings || []) {
    const raw = String(row.physicalColumn || '').trim();
    if (!raw) {
      continue;
    }
    const simple = raw.includes('.') ? raw.slice(raw.lastIndexOf('.') + 1) : raw;
    const opt = cols.find((c) => {
      const value = c.value || '';
      const columnName = c.columnName || '';
      return value === raw
        || columnName === raw
        || value === simple
        || columnName === simple
        || (typeof value === 'string' && value.endsWith('.' + simple));
    });
    if (opt) {
      row.physicalColumn = opt.value;
      row.mapped = true;
      row.warnReason = '';
    }
  }
  recomputeSqlUnresolved();
}

function onSqlFieldChange(row, value) {
  row.physicalColumn = value || '';
  row.mapped = !!row.physicalColumn;
  row.warnReason = row.mapped ? '' : '请选择物理列';
  recomputeSqlUnresolved();
}

/** 后端未下发字段时，按选中表拉取业务字段作为下拉选项 */
async function ensureSqlColumnOptions() {
  if (sqlConfirm.allowedColumns.length || !sqlConfirm.selectedTables.length) {
    reconcileSqlFieldMapped();
    return;
  }
  const options = [];
  const seen = new Set();
  const multi = sqlConfirm.selectedTables.length > 1;
  for (const tableName of sqlConfirm.selectedTables) {
    try {
      const res = await listBusinessColumnSimple(tableName);
      const cols = res.data || res.rows || [];
      cols.forEach((col) => {
        const columnName = col.columnName;
        if (!columnName) {
          return;
        }
        const value = multi ? `${tableName}.${columnName}` : columnName;
        if (seen.has(value)) {
          return;
        }
        seen.add(value);
        const comment = col.columnComment || columnName;
        options.push({
          value,
          label: `${comment}（${tableName}.${columnName}）`,
          tableName,
          columnName
        });
      });
    } catch (e) {
      console.warn('加载表字段失败:', tableName, e);
    }
  }
  sqlConfirm.allowedColumns = options;
  reconcileSqlFieldMapped();
}

async function submitSqlConfirm(approved) {
  if (approved) {
    recomputeSqlUnresolved();
  }
  try {
    await request({
      url: '/ai/agent/confirmMapping',
      method: 'post',
      data: {
        sessionId: sqlConfirm.sessionId,
        templateId: sqlConfirm.templateId,
        stage: 'sql_fields',
        approved,
        fieldMappings: sqlConfirm.fieldMappings.map((m) => ({
          serviceCode: m.serviceCode,
          alias: m.alias,
          physicalColumn: m.physicalColumn || '',
          mapped: m.mapped !== false,
          warnReason: m.warnReason || ''
        }))
      }
    });
    sqlConfirm.open = false;
    if (!approved) {
      agentRunning.value = false;
      agentProgressStatus.value = 'exception';
      agentStatusText.value = '已中止编写';
    }
  } catch (e) {
    proxy.$modal.msgError('提交确认失败：' + (e.message || e));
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

  /* 侧栏打开时主区右让位，避免 Diff 被遮挡 */
  &.is-optimize-drawer-open {
    .workbench-body {
      margin-right: 420px;
      transition: margin-right 0.3s ease;
    }
  }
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

    .code-editor-step {
      display: flex;
      flex-direction: column;
      height: calc(100vh - 220px);
      min-height: 480px;

      .editor-wrapper {
        flex: 1;
        min-height: 0;
        position: relative;
      }

      .monaco-editor-wrap,
      .diff-editor-wrap {
        height: 100%;
        width: 100%;
        border: 1px solid #e6e9f0;
        border-radius: 8px;
        overflow: hidden;
      }
    }

    .optimize-diff-bar {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 12px;
      padding: 10px 16px;
      margin-bottom: 10px;
      flex-shrink: 0;
      position: relative;
      z-index: 2;
      background: linear-gradient(135deg, #f0f7ff 0%, #e8f4fd 100%);
      border: 1px solid #b3d8ff;
      border-radius: 8px;

      .diff-bar-text {
        font-size: 14px;
        font-weight: 600;
        color: #303133;
      }

      .diff-bar-actions {
        display: flex;
        gap: 8px;
        flex-shrink: 0;
      }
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

.optimize-dialog-body,
.optimize-drawer-body {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.optimize-drawer-footer {
  display: flex;
  gap: 10px;
  justify-content: flex-end;
}

.optimize-progress-view {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.optimize-progress-status {
  font-weight: 600;
  color: #303133;
  font-size: 14px;
}

.optimize-progress-logs {
  background-color: #1e1e1e;
  color: #abb2bf;
  padding: 12px;
  border-radius: 6px;
  height: 360px;
  overflow-y: auto;
  font-family: 'Consolas', 'Courier New', monospace;
  font-size: 12px;
  line-height: 1.6;

  .log-error { color: #f56c6c; }
  .log-warning { color: #e6a23c; }
  .log-success { color: #67c23a; }
}

.optimize-session-info,
.optimize-session-limit {
  margin-top: 8px;
}

.optimize-diff-hint,
.optimize-diff-review {
  margin-top: 4px;
}

.optimize-ds-changes {
  margin-top: 14px;
}

.optimize-ds-changes-title {
  font-size: 13px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 8px;
}

.optimize-ds-change-card {
  border: 1px solid #e6e9f0;
  border-radius: 6px;
  padding: 10px 12px;
  margin-bottom: 8px;
  background: #fafbfc;
}

.optimize-ds-change-header {
  display: flex;
  align-items: center;
  gap: 8px;
}

.optimize-ds-change-code {
  font-weight: 600;
  font-size: 13px;
  color: #303133;
}

.optimize-ds-change-name {
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
}

.optimize-ds-change-summary {
  font-size: 12px;
  color: #606266;
  margin-top: 4px;
  line-height: 1.4;
}

.optimize-ds-change-actions {
  margin-top: 6px;
  display: flex;
  gap: 8px;
}

.optimize-compile-panel {
  margin-top: 10px;
}

.optimize-patch-board {
  border: 1px solid #e6e9f0;
  border-radius: 6px;
  padding: 10px 12px;
  background: #fafbfc;
}

.optimize-patch-gate-alert {
  margin-bottom: 8px;
}

.optimize-patch-board-list {
  max-height: 220px;
  overflow-y: auto;
  margin-top: 4px;
}

.optimize-patch-board-title {
  font-size: 13px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 8px;
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  gap: 8px;
}

.optimize-patch-board-stats {
  font-weight: 400;
  font-size: 12px;
  color: #606266;
}

.optimize-patch-item {
  border: 1px solid #ebeef5;
  border-radius: 4px;
  padding: 8px 10px;
  margin-top: 8px;
  background: #fff;
}

.optimize-patch-item.is-fail {
  border-color: #fde2e2;
  background: #fff8f8;
}

.optimize-patch-item-header {
  margin-bottom: 4px;
}

.optimize-patch-summary {
  font-size: 12px;
  color: #606266;
  line-height: 1.45;
  word-break: break-word;
  margin-top: 2px;
}

.optimize-patch-label {
  display: inline-block;
  min-width: 58px;
  color: #909399;
  font-family: 'Consolas', 'Courier New', monospace;
  font-size: 11px;
  margin-right: 4px;
}

.optimize-patch-reason {
  margin-top: 4px;
  font-size: 12px;
  color: #f56c6c;
  line-height: 1.45;
  word-break: break-word;
}

.compile-error-text {
  margin: 8px 0;
  padding: 10px;
  background: #1e1e1e;
  color: #f56c6c;
  border-radius: 6px;
  font-family: 'Consolas', 'Courier New', monospace;
  font-size: 12px;
  line-height: 1.5;
  max-height: 200px;
  overflow: auto;
  white-space: pre-wrap;
  word-break: break-word;
}

.compile-error-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.optimize-history-card {
  border: 1px solid #e6e9f0;
  border-radius: 6px;
  padding: 10px 12px;
  margin-bottom: 8px;
  background: #fafbfc;
}

.optimize-history-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}

.optimize-history-round {
  font-weight: 600;
  font-size: 13px;
  color: #303133;
}

.optimize-history-time {
  font-size: 11px;
  color: #909399;
}

.optimize-history-req {
  font-size: 12px;
  color: #606266;
  line-height: 1.5;
  max-height: 60px;
  overflow: hidden;
  text-overflow: ellipsis;
}

.optimize-history-meta {
  font-size: 11px;
  color: #e6a23c;
  margin-top: 4px;
}

.optimize-history-actions {
  margin-top: 6px;
  display: flex;
  gap: 8px;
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

<style lang="scss">
/* 确认对话框表格行标红（el-table row-class-name 挂在外层） */
.zone-map-row-error > td {
  background-color: #fef0f0 !important;
}
.zone-map-row-error > td .cell {
  color: #f56c6c;
}

/* 确认弹窗 z-index 5200/5210，下拉需更高，避免被 dialog 挡住 */
.ai-write-confirm-select-dropdown {
  z-index: 5320 !important;
}

/* AI 助手侧栏：无遮罩浮层，与主区并排，不挡住 Diff / 操作按钮 */
.el-modal-drawer.is-penetrable {
  pointer-events: none !important;
}
.el-modal-drawer.is-penetrable .el-drawer {
  pointer-events: auto !important;
}
.optimize-assist-drawer.el-drawer {
  box-shadow: -6px 0 24px rgba(15, 35, 80, 0.12);
  border-left: 1px solid #e6e9f0;
}
.optimize-assist-drawer .el-drawer__body {
  padding: 12px 16px 0;
  overflow: auto;
}
</style>
