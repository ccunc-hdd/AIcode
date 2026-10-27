<template>
  <teleport to="head">
    <title>试卷设计制作工作台 - 在线学习考试系统</title>
    <meta name="keywords" content="在线考试,试卷设计,试题管理,组卷策略">
    <meta name="description" content="试卷设计制作工作台，用于在线学习考试系统的试卷结构设计、试题管理和组卷策略维护，支持大题手工选题与随机组卷。">
  </teleport>

  <div class="workbench-container">
    <!-- ==================== 顶部试卷基本信息区域 ==================== -->
    <!-- LC_DYNAMIC_START: list_lc_sjgl_top -->
    <div class="top-info" data-lc-type="list" data-lc-table="lc_sjgl" data-lc-desc="试卷基本信息顶部展示">
      <div class="top-left">
        <div class="top-row1">
          <div class="field-item">
            <span class="field-label">试卷名称：</span>
            <a class="link" @click.prevent="goPaperDetail">{{ paper.title }}</a>
          </div>
          <div class="field-item">
            <span class="field-label">试卷编号：</span>
            <span>{{ paper.sgbh }}</span>
          </div>
          <div class="field-item">
            <span class="field-label">试卷分类：</span>
            <span>{{ paper.category_idName || paper.category_id }}</span>
          </div>
          <div class="field-item">
            <span class="field-label">考试类型：</span>
            <span>{{ paper.kslxName || paper.kslx }}</span>
          </div>
        </div>
        <div class="top-row2">
          <div class="field-item highlight">
            <span class="field-label">总分：</span>
            <span class="big">{{ paper.zjfs }}</span>
          </div>
          <div class="field-item highlight">
            <span class="field-label">及格分数：</span>
            <span class="big">{{ paper.jgx }}</span>
          </div>
          <div class="field-item">
            <span class="field-label">考试时长：</span>
            <span>{{ paper.kssc }}分钟</span>
          </div>
          <div class="field-item">
            <span class="field-label">是否计时：</span>
            <el-tag :type="isTrue(paper.sfjs) ? 'success' : 'info'" size="small">{{ isTrue(paper.sfjs) ? '是' : '否' }}</el-tag>
          </div>
          <div class="field-item">
            <span class="field-label">显示答案：</span>
            <el-tag :type="isTrue(paper.sfxads) ? 'success' : 'info'" size="small">{{ isTrue(paper.sfxads) ? '是' : '否' }}</el-tag>
          </div>
          <div class="field-item">
            <span class="field-label">是否启用：</span>
            <el-tag :type="isTrue(paper.sfqy) ? 'success' : 'info'" size="small">{{ isTrue(paper.sfqy) ? '是' : '否' }}</el-tag>
          </div>
          <div class="field-item">
            <span class="field-label">试题总数：</span>
            <span>{{ totalQuestionCount }}</span>
          </div>
          <div class="field-item">
            <span class="field-label">客观题数：</span>
            <span>{{ objectiveCount }}</span>
          </div>
          <div class="field-item">
            <span class="field-label">主观题数：</span>
            <span>{{ subjectiveCount }}</span>
          </div>
        </div>
      </div>
    </div>
    <!-- LC_DYNAMIC_END -->

    <!-- ==================== 下方左右布局 ==================== -->
    <div class="main-area">
      <!-- 左侧面板 -->
      <div class="left-panel">
        <el-tabs v-model="leftTab" class="left-tabs">
          <!-- 试卷基本信息页签 -->
          <el-tab-pane label="试卷基本信息" name="basic">
            <!-- LC_DYNAMIC_START: list_lc_sjgl_basic -->
            <div class="basic-info" data-lc-type="list" data-lc-table="lc_sjgl" data-lc-desc="试卷基本信息页签">
              <div class="info-line"><span class="label">试卷名称：</span>{{ paper.title }}</div>
              <div class="info-line"><span class="label">试卷编号：</span>{{ paper.sgbh }}</div>
              <div class="info-line"><span class="label">试卷分类：</span>{{ paper.category_idName || paper.category_id }}</div>
              <div class="info-line"><span class="label">考试类型：</span>{{ paper.kslxName || paper.kslx }}</div>
              <div class="info-line"><span class="label">总分：</span>{{ paper.zjfs }}</div>
              <div class="info-line"><span class="label">及格分数：</span>{{ paper.jgx }}</div>
              <div class="info-line"><span class="label">考试时长：</span>{{ paper.kssc }}分钟</div>
              <div class="info-line"><span class="label">试题总数：</span>{{ totalQuestionCount }}</div>
              <div class="info-line"><span class="label">客观题数：</span>{{ objectiveCount }}</div>
              <div class="info-line"><span class="label">主观题数：</span>{{ subjectiveCount }}</div>
              <el-button v-if="!isPublished" type="primary" size="small" @click="openBasicEditDialog">编辑基本信息</el-button>
            </div>
            <!-- LC_DYNAMIC_END -->
          </el-tab-pane>

          <!-- 大题列表页签 -->
          <el-tab-pane label="大题列表" name="groups">
            <!-- LC_DYNAMIC_START: list_lc_dtgl -->
            <div class="group-list" data-lc-type="list" data-lc-table="lc_dtgl" data-lc-desc="大题列表">
              <div class="section-header">
                <span class="section-title">大题列表</span>
                <el-button v-if="!isPublished" type="primary" size="small" icon="Plus" @click="openAddGroupDialog">新增大题</el-button>
              </div>
              <div v-for="(group, index) in sortedGroups" :key="group.id" class="group-card" :class="{ active: selectedGroupId === group.id }" @click="selectGroup(group)">
                <div class="group-card-header">
                  <span class="group-name">{{ group.title }}</span>
                  <span class="group-code">{{ group.dtbh }}</span>
                </div>
                <div class="group-card-body">
                  <div>题型：{{ group.category_idName || group.category_id }}</div>
                  <div>出题方式：{{ group.ctfsName || group.ctfs }}</div>
                  <div>每题分值：{{ group.mrfz }} | 题数：{{ group.tmsl }}</div>
                </div>
                <div v-if="!isPublished" class="group-card-actions" @click.stop>
                  <el-button link type="primary" size="small" @click="openEditGroupDialog(group)">编辑</el-button>
                  <el-button link type="danger" size="small" @click="deleteGroup(group)">删除</el-button>
                  <el-button link type="info" size="small" :disabled="index === 0" @click="moveGroup(index, -1)">上移</el-button>
                  <el-button link type="info" size="small" :disabled="index === sortedGroups.length - 1" @click="moveGroup(index, 1)">下移</el-button>
                </div>
              </div>
            </div>
            <!-- LC_DYNAMIC_END -->
          </el-tab-pane>
        </el-tabs>
      </div>

      <!-- 右侧面板 -->
      <div class="right-panel">
        <!-- 当前大题摘要 -->
        <!-- LC_DYNAMIC_START: list_lc_dtgl_summary -->
        <div class="group-summary" data-lc-type="list" data-lc-table="lc_dtgl" data-lc-desc="当前选中大题摘要">
          <template v-if="selectedGroup">
            <div class="summary-item"><span class="label">大题名称：</span>{{ selectedGroup.title }}</div>
            <div class="summary-item"><span class="label">题型：</span>{{ selectedGroup.category_idName || selectedGroup.category_id }}</div>
            <div class="summary-item"><span class="label">出题方式：</span>{{ selectedGroup.ctfsName || selectedGroup.ctfs }}</div>
            <div class="summary-item"><span class="label">每题分值：</span>{{ selectedGroup.mrfz }}</div>
            <div class="summary-item"><span class="label">题数：</span>{{ selectedGroup.tmsl }}</div>
          </template>
        </div>
        <!-- LC_DYNAMIC_END -->

        <!-- 右侧页签 -->
        <el-tabs v-model="rightTab" class="right-tabs">
          <!-- 试题列表页签 -->
          <el-tab-pane label="试题列表" name="questions">
            <template v-if="selectedGroup">
              <div v-if="selectedGroup.ctfs !== CTFS_ZD" class="tip-block">
                <el-alert type="warning" :closable="false" show-icon title="当前大题不是指定试题方式，不可设置手工添加试题" />
              </div>
              <div v-else>
                <div class="list-toolbar">
                  <el-button v-if="!isPublished" type="primary" size="small" icon="Plus" @click="openAddQuestionDialog">添加试题</el-button>
                </div>
                <!-- LC_DYNAMIC_START: table_lc_dtstgl -->
                <el-table :data="currentQuestions" row-key="id" data-lc-type="table" data-lc-table="lc_dtstgl" data-lc-desc="当前大题已关联试题列表" class="question-table">
                  <el-table-column prop="xh" label="序号" width="70" />
                  <el-table-column label="试题编号" width="130">
                    <template #default="{ row }">
                      <a class="link" @click.prevent="viewQuestionDetail(row)">{{ row.stbh }}</a>
                    </template>
                  </el-table-column>
                  <el-table-column label="试题名称" min-width="180">
                    <template #default="{ row }">{{ row.title }}</template>
                  </el-table-column>
                  <el-table-column label="试题类型" width="100">
                    <template #default="{ row }">{{ row.stlxName || row.stlx }}</template>
                  </el-table-column>
                  <el-table-column label="难度等级" width="100">
                    <template #default="{ row }">{{ row.nddjName || row.nddj }}</template>
                  </el-table-column>
                  <el-table-column label="建议分数" width="90">
                    <template #default="{ row }">{{ row.sjfs }}</template>
                  </el-table-column>
                  <el-table-column label="操作" width="160" fixed="right">
                    <template #default="{ row, $index }">
                      <template v-if="!isPublished">
                        <el-button link type="danger" size="small" @click="removeQuestion(row)">移除</el-button>
                        <el-button link type="info" size="small" :disabled="$index === 0" @click="moveQuestion($index, -1)">上移</el-button>
                        <el-button link type="info" size="small" :disabled="$index === currentQuestions.length - 1" @click="moveQuestion($index, 1)">下移</el-button>
                      </template>
                    </template>
                  </el-table-column>
                </el-table>
                <!-- LC_DYNAMIC_END -->
              </div>
            </template>
          </el-tab-pane>

          <!-- 组卷策略页签 -->
          <el-tab-pane label="组卷策略" name="strategies">
            <template v-if="selectedGroup">
              <div v-if="selectedGroup.ctfs !== CTFS_SJ" class="tip-block">
                <el-alert type="warning" :closable="false" show-icon title="当前大题不是随机出题方式，不可设置组卷策略" />
              </div>
              <div v-else>
                <div class="list-toolbar">
                  <el-button v-if="!isPublished" type="primary" size="small" icon="Plus" @click="openAddStrategyDialog">新增策略</el-button>
                </div>
                <!-- LC_DYNAMIC_START: table_lc_zjclgl -->
                <el-table :data="currentStrategies" row-key="id" data-lc-type="table" data-lc-table="lc_zjclgl" data-lc-desc="当前大题组卷策略列表" class="strategy-table">
                  <el-table-column prop="clbh" label="策略编号" width="120" />
                  <el-table-column prop="title" label="策略名称" min-width="140" />
                  <el-table-column label="选择试题库" width="120">
                    <template #default="{ row }">{{ row.category_idName || row.category_id }}</template>
                  </el-table-column>
                  <el-table-column prop="cjsl" label="抽题数量" width="90" />
                  <el-table-column label="难度等级" width="100">
                    <template #default="{ row }">{{ row.nddjName || row.nddj }}</template>
                  </el-table-column>
                  <el-table-column prop="summary" label="备注说明" min-width="140" />
                  <el-table-column label="操作" width="140" fixed="right">
                    <template #default="{ row }">
                      <el-button v-if="!isPublished" link type="primary" size="small" @click="openEditStrategyDialog(row)">编辑</el-button>
                      <el-button v-if="!isPublished" link type="danger" size="small" @click="deleteStrategy(row)">删除</el-button>
                    </template>
                  </el-table-column>
                </el-table>
                <!-- LC_DYNAMIC_END -->
              </div>
            </template>
          </el-tab-pane>
        </el-tabs>
      </div>
    </div>

    <!-- ==================== 弹窗区域 ==================== -->

    <!-- 编辑基本信息弹窗 -->
    <el-dialog v-model="basicDialogVisible" title="编辑试卷基本信息" width="600px" destroy-on-close>
      <!-- LC_DYNAMIC_START: form_lc_sjgl -->
      <el-form ref="basicFormRef" :model="basicForm" :rules="basicRules" label-width="110px" data-lc-type="form" data-lc-table="lc_sjgl" data-lc-desc="试卷基本信息编辑表单">
        <el-form-item label="试卷名称" prop="title"><el-input v-model="basicForm.title" /></el-form-item>
        <el-form-item label="备注说明" prop="summary"><el-input v-model="basicForm.summary" type="textarea" /></el-form-item>
        <el-form-item label="试卷分类" prop="category_id">
          <el-select v-model="basicForm.category_id" placeholder="请选择">
            <el-option v-for="item in dict.sjglCategory" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="试卷编号" prop="sgbh"><el-input v-model="basicForm.sgbh" /></el-form-item>
        <el-form-item label="考试类型" prop="kslx">
          <el-select v-model="basicForm.kslx" placeholder="请选择">
            <el-option v-for="item in dict.sjglKslx" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="总分" prop="zjfs"><el-input-number v-model="basicForm.zjfs" :min="0" :max="999" /></el-form-item>
        <el-form-item label="及格分数" prop="jgx"><el-input-number v-model="basicForm.jgx" :min="0" :max="999" /></el-form-item>
        <el-form-item label="考试时长" prop="kssc"><el-input-number v-model="basicForm.kssc" :min="0" :max="999" /></el-form-item>
        <el-form-item label="是否计时" prop="sfjs"><el-switch v-model="basicForm.sfjs" :active-value="1" :inactive-value="0" /></el-form-item>
        <el-form-item label="显示答案" prop="sfxads"><el-switch v-model="basicForm.sfxads" :active-value="1" :inactive-value="0" /></el-form-item>
        <el-form-item label="是否启用" prop="sfqy"><el-switch v-model="basicForm.sfqy" :active-value="1" :inactive-value="0" /></el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="basicDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitBasicForm">保存</el-button>
      </template>
    </el-dialog>

    <!-- 新增大题 / 编辑大题弹窗 -->
    <el-dialog v-model="groupDialogVisible" :title="isGroupEdit ? '编辑大题' : '新增大题'" width="560px" destroy-on-close>
      <!-- LC_DYNAMIC_START: form_lc_dtgl -->
      <el-form ref="groupFormRef" :model="groupForm" :rules="groupRules" label-width="100px" data-lc-type="form" data-lc-table="lc_dtgl" data-lc-desc="大题新增编辑表单">
        <el-form-item label="大题名称" prop="title"><el-input v-model="groupForm.title" /></el-form-item>
        <el-form-item label="答题说明" prop="summary"><el-input v-model="groupForm.summary" type="textarea" /></el-form-item>
        <el-form-item label="题型" prop="category_id">
          <el-select v-model="groupForm.category_id" placeholder="请选择">
            <el-option v-for="item in dict.dtglCategory" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="大题编号" prop="dtbh"><el-input v-model="groupForm.dtbh" :disabled="isGroupEdit" /></el-form-item>
        <el-form-item label="出题方式" prop="ctfs">
          <el-select v-model="groupForm.ctfs" placeholder="请选择">
            <el-option v-for="item in dict.dtglCtfs" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="每题分值" prop="mrfz"><el-input-number v-model="groupForm.mrfz" :min="0" :max="100" /></el-form-item>
        <el-form-item label="题数" prop="tmsl"><el-input-number v-model="groupForm.tmsl" :min="0" :max="100" /></el-form-item>
        <el-form-item label="排序" prop="dtpx"><el-input-number v-model="groupForm.dtpx" :min="1" :max="100" /></el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="groupDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitGroupForm">保存</el-button>
      </template>
    </el-dialog>

    <!-- 添加试题弹窗 -->
    <el-dialog v-model="addQuestionDialogVisible" title="添加试题" width="800px" destroy-on-close>
      <!-- LC_DYNAMIC_START: query_lc_stgl -->
      <el-form :inline="true" :model="questionQuery" class="query-form" data-lc-type="query" data-lc-desc="添加试题筛选条件">
        <el-form-item label="试题名称或编号">
          <el-input v-model="questionQuery.keyword" placeholder="请输入" clearable />
        </el-form-item>
        <el-form-item label="试题类型">
          <el-select v-model="questionQuery.stlx" clearable placeholder="全部">
            <el-option v-for="item in dict.stglStlx" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="难度等级">
          <el-select v-model="questionQuery.nddj" clearable placeholder="全部">
            <el-option v-for="item in dict.stglNddj" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="试题分类">
          <el-select v-model="questionQuery.category_id" clearable placeholder="全部">
            <el-option v-for="item in dict.stglCategory" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="searchAvailableQuestions">查询</el-button>
          <el-button type="success" @click="goAddQuestion">添加</el-button>
        </el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <!-- LC_DYNAMIC_START: table_lc_stgl_select -->
      <el-table ref="questionSelectTable" :data="availableQuestions" row-key="id" @selection-change="handleQuestionSelectionChange" data-lc-type="table" data-lc-table="lc_stgl" data-lc-desc="试题选择列表">
        <el-table-column type="selection" width="50" />
        <el-table-column label="试题编号" width="120">
          <template #default="{ row }"><a class="link" @click.prevent="viewQuestionDetail(row)">{{ row.stbh }}</a></template>
        </el-table-column>
        <el-table-column label="试题名称" min-width="160">
          <template #default="{ row }"><a class="link" @click.prevent="viewQuestionDetail(row)">{{ row.title }}</a></template>
        </el-table-column>
        <el-table-column label="试题类型" width="100">
          <template #default="{ row }">{{ row.stlxName || row.stlx }}</template>
        </el-table-column>
        <el-table-column label="难度等级" width="100">
          <template #default="{ row }">{{ row.nddjName || row.nddj }}</template>
        </el-table-column>
        <el-table-column label="建议分数" width="90">
          <template #default="{ row }">{{ row.sjfs }}</template>
        </el-table-column>
        <el-table-column label="是否启用" width="90">
          <template #default="{ row }"><el-tag :type="isTrue(row.sfqy) ? 'success' : 'info'" size="small">{{ isTrue(row.sfqy) ? '是' : '否' }}</el-tag></template>
        </el-table-column>
      </el-table>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="addQuestionDialogVisible = false">取消</el-button>
        <el-button type="primary" :disabled="selectedQuestionRows.length === 0" @click="addSelectedQuestions">添加选中试题</el-button>
      </template>
    </el-dialog>

    <!-- 试题管理添加页弹窗（iframe 复用添加页，提交后返回并刷新试题列表） -->
    <el-dialog v-model="questionAddPageVisible" title="新增试题" width="1100px" top="4vh" destroy-on-close append-to-body @closed="handleQuestionAddPageClosed">
      <iframe :src="questionAddPageSrc" class="question-add-frame" frameborder="0"></iframe>
      <template #footer>
        <el-button type="primary" @click="questionAddPageVisible = false">返回试题列表</el-button>
      </template>
    </el-dialog>

    <!-- 试题详情弹窗 -->
    <el-dialog v-model="questionDetailVisible" title="试题详情" width="700px" destroy-on-close>
      <!-- LC_DYNAMIC_START: list_lc_stgl_detail -->
      <div v-if="detailQuestion" class="question-detail" data-lc-type="list" data-lc-table="lc_stgl" data-lc-desc="试题详情展示">
        <div class="detail-line"><span class="label">试题编号：</span>{{ detailQuestion.stbh }}</div>
        <div class="detail-line"><span class="label">试题名称：</span>{{ detailQuestion.title }}</div>
        <div class="detail-line"><span class="label">试题类型：</span>{{ detailQuestion.stlxName || detailQuestion.stlx }}</div>
        <div class="detail-line"><span class="label">难度等级：</span>{{ detailQuestion.nddjName || detailQuestion.nddj }}</div>
        <div class="detail-line"><span class="label">建议分数：</span>{{ detailQuestion.sjfs }}</div>
        <div class="detail-line"><span class="label">试题内容：</span>{{ detailQuestion.stnr }}</div>
        <div class="detail-line"><span class="label">参考答案：</span>{{ detailQuestion.da }}</div>
        <div class="detail-line"><span class="label">解析：</span>{{ detailQuestion.jx }}</div>
      </div>
      <!-- LC_DYNAMIC_END -->
      <!-- LC_DYNAMIC_START: table_lc_stxx -->
      <div v-if="detailQuestion" class="options-section" data-lc-type="table" data-lc-table="lc_stxx" data-lc-desc="试题选项列表">
        <div class="section-subtitle">试题选项</div>
        <el-table :data="detailOptions" row-key="id">
          <el-table-column prop="xxbh" label="选项编号" width="100" />
          <el-table-column prop="xxnr" label="选项内容" min-width="160" />
          <el-table-column label="是否正确" width="100">
            <template #default="{ row }"><el-tag :type="isTrue(row.sfzq) ? 'success' : 'info'" size="small">{{ isTrue(row.sfzq) ? '是' : '否' }}</el-tag></template>
          </el-table-column>
          <el-table-column prop="xxpx" label="选项排序" width="90" />
        </el-table>
      </div>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="questionDetailVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 组卷策略新增/编辑弹窗 -->
    <el-dialog v-model="strategyDialogVisible" :title="isStrategyEdit ? '编辑组卷策略' : '新增组卷策略'" width="560px" destroy-on-close>
      <!-- LC_DYNAMIC_START: form_lc_zjclgl -->
      <el-form ref="strategyFormRef" :model="strategyForm" :rules="strategyRules" label-width="110px" data-lc-type="form" data-lc-table="lc_zjclgl" data-lc-desc="组卷策略新增编辑表单">
        <el-form-item label="策略名称" prop="title"><el-input v-model="strategyForm.title" /></el-form-item>
        <el-form-item label="备注说明" prop="summary"><el-input v-model="strategyForm.summary" type="textarea" /></el-form-item>
        <el-form-item label="选择试题库" prop="category_id">
          <el-select v-model="strategyForm.category_id" placeholder="请选择">
            <el-option v-for="item in dict.zjclglCategory" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="策略编号" prop="clbh"><el-input v-model="strategyForm.clbh" :disabled="isStrategyEdit" /></el-form-item>
        <el-form-item label="抽题数量" prop="cjsl"><el-input-number v-model="strategyForm.cjsl" :min="1" :max="100" /></el-form-item>
        <el-form-item label="难度等级" prop="nddj">
          <el-select v-model="strategyForm.nddj" placeholder="请选择">
            <el-option v-for="item in dict.zjclglNddj" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
      </el-form>
      <!-- LC_DYNAMIC_END -->
      <template #footer>
        <el-button @click="strategyDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitStrategyForm">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'
import request from '@/utils/request'

const route = useRoute()
const router = useRouter()

// 出题方式字典节点 ID（metadata 白名单 lc_dtgl_ctfs）
const CTFS_ZD = '349363980373987328' // 指定试题
const CTFS_SJ = '349363980365598720' // 随机出题

const paperId = computed(() => route.query.id || route.params.id || '')

// 布尔字段兼容判断（MySQL 返回 '1'/'0' 字符串或 0/1）
const isTrue = (val) => val === true || val === 1 || val === '1'

// ==================== 字典选项（value=节点ID，来自 metadata category_options） ====================
const dict = {
  sjglCategory: [
    { label: '公共试卷', value: '349363463333744640' },
    { label: '专业试卷', value: '349363463342133248' },
    { label: '课程试卷', value: '349363463350521856' },
    { label: '模拟试卷', value: '349363463358910464' },
    { label: '真题试卷', value: '349363463367299072' }
  ],
  sjglKslx: [
    { label: '正式考试', value: '349363463677677568' },
    { label: '模拟考试', value: '349363463686066176' },
    { label: '练习模式', value: '349363463694454784' },
    { label: '竞赛模式', value: '349363463702843392' }
  ],
  dtglCategory: [
    { label: '单选题', value: '349363979983917056' },
    { label: '多选题', value: '349363979992305664' },
    { label: '判断题', value: '349363980000694272' },
    { label: '填空题', value: '349363980013277184' },
    { label: '简答题', value: '349363980021665792' },
    { label: '综合题', value: '349363980030054400' }
  ],
  dtglCtfs: [
    { label: '随机出题', value: '349363980365598720' },
    { label: '指定试题', value: '349363980373987328' }
  ],
  stglStlx: [
    { label: '单选题', value: '349362199824830464' },
    { label: '多选题', value: '349362199833219072' },
    { label: '判断题', value: '349362199841607680' },
    { label: '填空题', value: '349362199849996288' },
    { label: '简答题', value: '349362199858384896' },
    { label: '综合题', value: '349362199866773504' }
  ],
  stglNddj: [
    { label: '简单', value: '349362200156180480' },
    { label: '中等', value: '349362200164569088' },
    { label: '较难', value: '349362200172957696' },
    { label: '困难', value: '349362200181346304' }
  ],
  stglCategory: [
    { label: '公共题库', value: '349362199455731712' },
    { label: '专业题库', value: '349362199464120320' },
    { label: '课程题库', value: '349362199472508928' },
    { label: '考试题库', value: '349362199480897536' },
    { label: '自建题库', value: '349362199489286144' }
  ],
  zjclglCategory: [
    { label: '公共题库', value: '349365678257606656' },
    { label: '专业题库', value: '349365678265995264' },
    { label: '课程题库', value: '349365678274383872' },
    { label: '考试题库', value: '349365678282772480' },
    { label: '自建题库', value: '349365678291161088' }
  ],
  zjclglNddj: [
    { label: '简单', value: '349365678857392128' },
    { label: '中等', value: '349365678865780736' },
    { label: '较难', value: '349365678874169344' },
    { label: '困难', value: '349365678882557952' }
  ]
}

// ==================== 数据状态 ====================
const paper = reactive({
  id: '', title: '', summary: '', category_id: '', category_idName: '',
  sgbh: '', kslx: '', kslxName: '', zjfs: 0, jgx: 0, kssc: 0,
  sfjs: 0, sfxads: 0, sfqy: 0, dtgl_ids: ''
})
const groups = ref([])
const currentQuestions = ref([])
const currentStrategies = ref([])
const availableQuestions = ref([])
const detailQuestion = ref(null)
const detailOptions = ref([])

const leftTab = ref('groups')
const rightTab = ref('questions')
const selectedGroupId = ref('')

const isPublished = computed(() => isTrue(paper.sfqy))

const sortedGroups = computed(() => [...groups.value].sort((a, b) => (Number(a.dtpx) || 0) - (Number(b.dtpx) || 0)))

const selectedGroup = computed(() => groups.value.find(g => String(g.id) === String(selectedGroupId.value)) || null)

const totalQuestionCount = ref(0)
const objectiveCount = ref(0)
const subjectiveCount = computed(() => totalQuestionCount.value - objectiveCount.value)

// ==================== 数据服务返回解析 ====================
const toList = (res) => {
  if (!res || res.code !== 200) return []
  if (Array.isArray(res.data)) return res.data
  if (res.data && Array.isArray(res.data.rows)) return res.data.rows
  if (res.data && Array.isArray(res.data.list)) return res.data.list
  return res.data ? [res.data] : []
}
const toOne = (res) => {
  if (!res || res.code !== 200) return null
  if (Array.isArray(res.data)) return res.data[0] || null
  if (res.data && Array.isArray(res.data.rows)) return res.data.rows[0] || null
  return res.data || null
}
const getDictLabel = (options, value) => {
  if (value === null || value === undefined || value === '') return ''
  const item = options.find(o => String(o.value) === String(value))
  return item ? item.label : ''
}

// ==================== 数据加载 ====================
async function loadPaper() {
  if (!paperId.value) return
  const res = await request({ url: '/api/lc/data-service/sjgl_workbench_info', method: 'post', data: { id: paperId.value } })
  const row = toOne(res)
  if (row) Object.assign(paper, row)
  // dtgl_ids 为 input-relate 关联字段：数据存 sys_lc_data_relation，物理列恒 NULL，
  // 数据服务查不到，须从关联关系接口补齐，否则新增/删除大题时无法正确追加/移除 id
  const relRes = await request({ url: `/lowCode/data/lc_sjgl/${paperId.value}/relations/dtgl_ids`, method: 'get' })
  if (relRes.code === 200 && Array.isArray(relRes.data)) {
    paper.dtgl_ids = relRes.data.map(r => r.relateId).join(',')
  }
}

async function loadGroups() {
  if (!paperId.value) return
  // 大题与试卷无外键，关联存 sys_lc_data_relation(input-relate)；数据服务无法 JOIN 该中间表
  // （平台物理表校验拒绝），改用关联关系接口取 relateId 列表，再逐条查大题详情
  const relRes = await request({ url: `/lowCode/data/lc_sjgl/${paperId.value}/relations/dtgl_ids`, method: 'get' })
  const relations = (relRes.code === 200 && Array.isArray(relRes.data)) ? relRes.data : []
  const sorted = [...relations].sort((a, b) => (Number(a.sortOrder) || 0) - (Number(b.sortOrder) || 0))
  const list = []
  for (const rel of sorted) {
    const gRes = await request({ url: `/lowCode/data/lc_dtgl/${rel.relateId}`, method: 'get' })
    if (gRes.code === 200 && gRes.data) {
      list.push({
        ...gRes.data,
        category_idName: getDictLabel(dict.dtglCategory, gRes.data.category_id),
        ctfsName: getDictLabel(dict.dtglCtfs, gRes.data.ctfs)
      })
    }
  }
  groups.value = list
  if (!groups.value.some(g => String(g.id) === String(selectedGroupId.value))) {
    selectedGroupId.value = groups.value[0]?.id || ''
  }
}

async function loadStats() {
  if (!paperId.value) return
  const res = await request({ url: '/api/lc/data-service/sjgl_question_stats', method: 'post', data: { id: paperId.value } })
  const row = toOne(res)
  if (row) {
    totalQuestionCount.value = Number(row.totalCount) || 0
    objectiveCount.value = Number(row.objectiveCount) || 0
  }
}

async function loadCurrentQuestions() {
  if (!selectedGroupId.value) { currentQuestions.value = []; return }
  const res = await request({ url: '/api/lc/data-service/dtstgl_list_by_dt', method: 'post', data: { dt_id: selectedGroupId.value } })
  currentQuestions.value = toList(res)
}

async function loadCurrentStrategies() {
  if (!selectedGroupId.value) { currentStrategies.value = []; return }
  const res = await request({ url: '/api/lc/data-service/zjclgl_list_by_dt', method: 'post', data: { dt_id: selectedGroupId.value } })
  currentStrategies.value = toList(res)
}

// ==================== 弹窗状态 ====================
const basicDialogVisible = ref(false)
const groupDialogVisible = ref(false)
const isGroupEdit = ref(false)
const addQuestionDialogVisible = ref(false)
const questionDetailVisible = ref(false)
const strategyDialogVisible = ref(false)
const isStrategyEdit = ref(false)

const basicFormRef = ref(null)
const groupFormRef = ref(null)
const strategyFormRef = ref(null)

const basicForm = reactive({
  title: '', summary: '', category_id: '', sgbh: '', kslx: '', zjfs: 0, jgx: 0, kssc: 0, sfjs: 0, sfxads: 0, sfqy: 0
})
const groupForm = reactive({
  id: '', title: '', summary: '', category_id: '', dtbh: '', ctfs: '', mrfz: 0, tmsl: 0, dtpx: 1
})
const strategyForm = reactive({
  id: '', title: '', summary: '', category_id: '', clbh: '', cjsl: 0, nddj: ''
})

const questionQuery = reactive({
  keyword: '', stlx: '', nddj: '', category_id: ''
})

const selectedQuestionRows = ref([])

// ==================== 表单校验规则 ====================
const basicRules = {
  title: [{ required: true, message: '请输入试卷名称', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择试卷分类', trigger: 'change' }],
  sgbh: [{ required: true, message: '请输入试卷编号', trigger: 'blur' }],
  kslx: [{ required: true, message: '请选择考试类型', trigger: 'change' }],
  zjfs: [{ required: true, message: '请输入总分', trigger: 'blur' }],
  jgx: [{ required: true, message: '请输入及格分数', trigger: 'blur' }],
  kssc: [{ required: true, message: '请输入考试时长', trigger: 'blur' }]
}

const groupRules = {
  title: [{ required: true, message: '请输入大题名称', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择题型', trigger: 'change' }],
  dtbh: [{ required: true, message: '请输入大题编号', trigger: 'blur' }],
  ctfs: [{ required: true, message: '请选择出题方式', trigger: 'change' }],
  mrfz: [{ required: true, message: '请输入每题分值', trigger: 'blur' }],
  tmsl: [{ required: true, message: '请输入题数', trigger: 'blur' }],
  dtpx: [{ required: true, message: '请输入排序', trigger: 'blur' }]
}

const strategyRules = {
  title: [{ required: true, message: '请输入策略名称', trigger: 'blur' }],
  category_id: [{ required: true, message: '请选择试题库', trigger: 'change' }],
  clbh: [{ required: true, message: '请输入策略编号', trigger: 'blur' }],
  cjsl: [{ required: true, message: '请输入抽题数量', trigger: 'blur' }],
  nddj: [{ required: true, message: '请选择难度等级', trigger: 'change' }]
}

// ==================== 路由跳转 ====================
const goPaperDetail = () => {
  if (!paper.id) return
  router.push({ path: '/dynamic/lc_sjgl/sjglxqy_7888_1', query: { id: paper.id } })
}

// ==================== 试卷基本信息编辑 ====================
const openBasicEditDialog = () => {
  Object.assign(basicForm, {
    title: paper.title, summary: paper.summary, category_id: paper.category_id,
    sgbh: paper.sgbh, kslx: paper.kslx, zjfs: paper.zjfs, jgx: paper.jgx,
    kssc: paper.kssc, sfjs: paper.sfjs, sfxads: paper.sfxads, sfqy: paper.sfqy
  })
  basicDialogVisible.value = true
}

const submitBasicForm = async () => {
  await basicFormRef.value.validate()
  const actualTotal = groups.value.reduce((sum, g) => sum + (Number(g.mrfz) || 0) * (Number(g.tmsl) || 0), 0)
  if (Number(basicForm.zjfs) !== actualTotal) {
    try {
      await ElMessageBox.confirm(`各大题总分之和为 ${actualTotal}，与试卷总分 ${basicForm.zjfs} 不一致，是否继续保存？`, '总分一致性校验', { type: 'warning', confirmButtonText: '继续保存', cancelButtonText: '返回调整' })
    } catch {
      return
    }
  }
  const res = await request({ url: `/lowCode/data/lc_sjgl/${paperId.value}`, method: 'put', data: { ...basicForm } })
  if (res.code === 200) {
    ElMessage.success('试卷基本信息已保存')
    basicDialogVisible.value = false
    await loadPaper()
  } else {
    ElMessage.error(res.msg || '保存失败')
  }
}

// ==================== 大题管理 ====================
const openAddGroupDialog = () => {
  isGroupEdit.value = false
  Object.assign(groupForm, { id: '', title: '', summary: '', category_id: '', dtbh: '', ctfs: CTFS_ZD, mrfz: 0, tmsl: 0, dtpx: groups.value.length + 1 })
  groupDialogVisible.value = true
}

const openEditGroupDialog = (group) => {
  isGroupEdit.value = true
  Object.assign(groupForm, {
    id: group.id, title: group.title, summary: group.summary, category_id: group.category_id,
    dtbh: group.dtbh, ctfs: group.ctfs, mrfz: group.mrfz, tmsl: group.tmsl, dtpx: group.dtpx
  })
  groupDialogVisible.value = true
}

const submitGroupForm = async () => {
  await groupFormRef.value.validate()
  if (isGroupEdit.value) {
    const res = await request({ url: `/lowCode/data/lc_dtgl/${groupForm.id}`, method: 'put', data: { ...groupForm } })
    if (res.code === 200) {
      ElMessage.success('大题已更新')
      groupDialogVisible.value = false
      await loadGroups()
    } else {
      ElMessage.error(res.msg || '更新失败')
    }
    return
  }
  if (groups.value.some(g => g.dtbh === groupForm.dtbh)) {
    ElMessage.warning('大题编号已存在')
    return
  }
  // 新增大题：lc_dtgl 无 sj_id 字段，大题与试卷的关联靠 lc_sjgl.dtgl_ids(input-relate)；
  // body 只带 lc_dtgl 白名单字段且不含 id（带 id 会被后端按更新处理）
  const res = await request({ url: '/lowCode/data/lc_dtgl', method: 'post', data: {
    title: groupForm.title,
    summary: groupForm.summary,
    category_id: groupForm.category_id,
    dtbh: groupForm.dtbh,
    ctfs: groupForm.ctfs,
    mrfz: groupForm.mrfz,
    tmsl: groupForm.tmsl,
    dtpx: groupForm.dtpx
  } })
  if (res.code === 200) {
    const newId = res.data?.id ?? res.data
    const ids = paper.dtgl_ids ? String(paper.dtgl_ids).split(',').filter(Boolean) : []
    ids.push(String(newId))
    await request({ url: `/lowCode/data/lc_sjgl/${paperId.value}`, method: 'put', data: { dtgl_ids: ids.join(',') } })
    ElMessage.success('大题已新增')
    groupDialogVisible.value = false
    await loadPaper()
    await loadGroups()
  } else {
    ElMessage.error(res.msg || '新增失败')
  }
}

const deleteGroup = async (group) => {
  const qres = await request({ url: '/api/lc/data-service/dtstgl_list_by_dt', method: 'post', data: { dt_id: group.id } })
  const hasQuestions = qres.code === 200 && toList(qres).length > 0
  const msg = hasQuestions ? '该大题下已关联试题，删除后关联试题将同时移除，确认删除？' : '确认删除该大题？'
  try {
    await ElMessageBox.confirm(msg, '提示', { type: 'warning' })
    const res = await request({ url: `/lowCode/data/lc_dtgl/${group.id}`, method: 'delete' })
    if (res.code === 200) {
      const ids = paper.dtgl_ids ? String(paper.dtgl_ids).split(',').filter(Boolean).filter(x => x !== String(group.id)) : []
      await request({ url: `/lowCode/data/lc_sjgl/${paperId.value}`, method: 'put', data: { dtgl_ids: ids.join(',') } })
      ElMessage.success('大题已删除')
      await loadPaper()
      await loadGroups()
      if (selectedGroupId.value === String(group.id)) {
        selectedGroupId.value = groups.value[0]?.id || ''
        await loadCurrentQuestions()
        await loadCurrentStrategies()
      }
    } else {
      ElMessage.error(res.msg || '删除失败')
    }
  } catch {}
}

const moveGroup = async (index, direction) => {
  const arr = sortedGroups.value
  const targetIndex = index + direction
  if (targetIndex < 0 || targetIndex >= arr.length) return
  const current = arr[index]
  const target = arr[targetIndex]
  await request({ url: `/lowCode/data/lc_dtgl/${current.id}`, method: 'put', data: { dtpx: target.dtpx } })
  await request({ url: `/lowCode/data/lc_dtgl/${target.id}`, method: 'put', data: { dtpx: current.dtpx } })
  ElMessage.success('排序已调整')
  await loadGroups()
}

const selectGroup = (group) => {
  selectedGroupId.value = group.id
  rightTab.value = 'questions'
  loadCurrentQuestions()
  loadCurrentStrategies()
}

// ==================== 试题管理 ====================
const openAddQuestionDialog = async () => {
  if (!selectedGroup.value) return
  if (String(selectedGroup.value.ctfs) !== CTFS_ZD) {
    ElMessage.warning('当前大题不是指定试题方式，不可添加试题')
    return
  }
  questionQuery.keyword = ''
  questionQuery.stlx = ''
  questionQuery.nddj = ''
  questionQuery.category_id = ''
  selectedQuestionRows.value = []
  await searchAvailableQuestions()
  addQuestionDialogVisible.value = true
}

const searchAvailableQuestions = async () => {
  if (!selectedGroupId.value) { availableQuestions.value = []; return }
  const res = await request({ url: '/api/lc/data-service/stgl_available_list', method: 'post', data: {
    dt_id: selectedGroupId.value,
    keyword: questionQuery.keyword || '',
    stlx: questionQuery.stlx || '',
    nddj: questionQuery.nddj || '',
    category_id: questionQuery.category_id || ''
  } })
  availableQuestions.value = toList(res)
}

// 以弹出模态窗口打开试题管理添加页（新增模式），提交后返回并刷新可添加试题列表
const questionAddPageVisible = ref(false)
const questionAddPageSrc = computed(() => {
  const target = router.resolve({ path: '/dynamic/lc_stgl/stglxqy_6371_1' })
  return target.href || '/dynamic/lc_stgl/stglxqy_6371_1'
})

const goAddQuestion = () => {
  questionAddPageVisible.value = true
}

// 子页表单提交成功后通过 postMessage 通知父页关闭并刷新（子页不支持时由 @closed 兜底刷新）
const handleQuestionAddMessage = (e) => {
  const data = e.data
  if (data && (data === 'QUESTION_ADDED' || data.type === 'QUESTION_ADDED')) {
    questionAddPageVisible.value = false
    searchAvailableQuestions()
  }
}

// 关闭添加页弹窗后刷新可添加试题列表
const handleQuestionAddPageClosed = () => {
  searchAvailableQuestions()
}

const handleQuestionSelectionChange = (rows) => {
  selectedQuestionRows.value = rows
}

const addSelectedQuestions = async () => {
  if (!selectedGroup.value) return
  if (selectedQuestionRows.value.length === 0) {
    ElMessage.warning('请选择要添加的试题')
    return
  }
  const maxXh = currentQuestions.value.length > 0 ? Math.max(...currentQuestions.value.map(l => Number(l.xh) || 0)) : 0
  for (let i = 0; i < selectedQuestionRows.value.length; i++) {
    const q = selectedQuestionRows.value[i]
    await request({ url: '/lowCode/data/lc_dtstgl', method: 'post', data: { title: q.id, dt_id: selectedGroupId.value, xh: maxXh + i + 1 } })
  }
  ElMessage.success(`已添加 ${selectedQuestionRows.value.length} 道试题`)
  addQuestionDialogVisible.value = false
  await loadCurrentQuestions()
  await loadStats()
}

const removeQuestion = async (row) => {
  try {
    await ElMessageBox.confirm(`确认移除试题 ${row.stbh}？`, '提示', { type: 'warning' })
    const res = await request({ url: `/lowCode/data/lc_dtstgl/${row.id}`, method: 'delete' })
    if (res.code === 200) {
      ElMessage.success('试题已移除')
      await loadCurrentQuestions()
      for (let i = 0; i < currentQuestions.value.length; i++) {
        await request({ url: `/lowCode/data/lc_dtstgl/${currentQuestions.value[i].id}`, method: 'put', data: { xh: i + 1 } })
      }
      await loadCurrentQuestions()
      await loadStats()
    } else {
      ElMessage.error(res.msg || '移除失败')
    }
  } catch {}
}

const moveQuestion = async (index, direction) => {
  const list = currentQuestions.value
  const targetIndex = index + direction
  if (targetIndex < 0 || targetIndex >= list.length) return
  const current = list[index]
  const target = list[targetIndex]
  await request({ url: `/lowCode/data/lc_dtstgl/${current.id}`, method: 'put', data: { xh: target.xh } })
  await request({ url: `/lowCode/data/lc_dtstgl/${target.id}`, method: 'put', data: { xh: current.xh } })
  ElMessage.success('试题排序已调整')
  await loadCurrentQuestions()
}

const viewQuestionDetail = async (row) => {
  detailQuestion.value = row
  questionDetailVisible.value = true
  detailOptions.value = []
  const qid = row.question_id || row.id
  if (!qid) return
  const res = await request({ url: '/api/lc/data-service/stxx_list_by_st', method: 'post', data: { question_id: qid } })
  detailOptions.value = toList(res)
}

// ==================== 组卷策略管理 ====================
const openAddStrategyDialog = () => {
  isStrategyEdit.value = false
  Object.assign(strategyForm, { id: '', title: '', summary: '', category_id: '', clbh: '', cjsl: 1, nddj: '' })
  strategyDialogVisible.value = true
}

const openEditStrategyDialog = (strategy) => {
  isStrategyEdit.value = true
  Object.assign(strategyForm, {
    id: strategy.id, title: strategy.title, summary: strategy.summary,
    category_id: strategy.category_id, clbh: strategy.clbh, cjsl: strategy.cjsl, nddj: strategy.nddj
  })
  strategyDialogVisible.value = true
}

const submitStrategyForm = async () => {
  await strategyFormRef.value.validate()
  if (isStrategyEdit.value) {
    const res = await request({ url: `/lowCode/data/lc_zjclgl/${strategyForm.id}`, method: 'put', data: { ...strategyForm } })
    if (res.code === 200) {
      ElMessage.success('组卷策略已更新')
      strategyDialogVisible.value = false
      await loadCurrentStrategies()
    } else {
      ElMessage.error(res.msg || '更新失败')
    }
    return
  }
  if (currentStrategies.value.some(s => s.clbh === strategyForm.clbh)) {
    ElMessage.warning('策略编号已存在')
    return
  }
  const countRes = await request({ url: '/api/lc/data-service/stgl_available_list', method: 'post', data: { dt_id: selectedGroupId.value, nddj: strategyForm.nddj || '', category_id: strategyForm.category_id || '' } })
  const availableCount = toList(countRes).length
  if (availableCount < Number(strategyForm.cjsl)) {
    ElMessage.error(`当前题库符合条件的试题数量为 ${availableCount}，小于抽题数量 ${strategyForm.cjsl}，无法保存`)
    return
  }
  const res = await request({ url: '/lowCode/data/lc_zjclgl', method: 'post', data: { ...strategyForm } })
  if (res.code === 200) {
    const newId = res.data?.id ?? res.data
    const ids = selectedGroup.value?.zjclgl_ids ? String(selectedGroup.value.zjclgl_ids).split(',').filter(Boolean) : []
    ids.push(String(newId))
    await request({ url: `/lowCode/data/lc_dtgl/${selectedGroupId.value}`, method: 'put', data: { zjclgl_ids: ids.join(',') } })
    ElMessage.success('组卷策略已新增')
    strategyDialogVisible.value = false
    await loadGroups()
    await loadCurrentStrategies()
  } else {
    ElMessage.error(res.msg || '新增失败')
  }
}

const deleteStrategy = async (strategy) => {
  try {
    await ElMessageBox.confirm(`确认删除策略 ${strategy.clbh}？`, '提示', { type: 'warning' })
    const res = await request({ url: `/lowCode/data/lc_zjclgl/${strategy.id}`, method: 'delete' })
    if (res.code === 200) {
      const ids = selectedGroup.value?.zjclgl_ids ? String(selectedGroup.value.zjclgl_ids).split(',').filter(Boolean).filter(x => x !== String(strategy.id)) : []
      await request({ url: `/lowCode/data/lc_dtgl/${selectedGroupId.value}`, method: 'put', data: { zjclgl_ids: ids.join(',') } })
      ElMessage.success('策略已删除')
      await loadGroups()
      await loadCurrentStrategies()
    } else {
      ElMessage.error(res.msg || '删除失败')
    }
  } catch {}
}

// ==================== 初始化 ====================
onMounted(async () => {
  window.addEventListener('message', handleQuestionAddMessage)
  await loadPaper()
  await loadGroups()
  await loadStats()
  if (groups.value.length > 0) {
    selectedGroupId.value = groups.value[0].id
    await loadCurrentQuestions()
    await loadCurrentStrategies()
  }
})

onBeforeUnmount(() => {
  window.removeEventListener('message', handleQuestionAddMessage)
})
</script>

<style scoped>
.workbench-container {
  height: 100vh;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background: #f5f7fa;
}

.top-info {
  height: 90px;
  padding: 8px 16px;
  background: #fff;
  border-bottom: 1px solid #e4e7ed;
  box-shadow: 0 1px 4px rgba(0,21,41,.08);
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  flex-shrink: 0;
}

.top-left {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  flex: 1;
  height: 100%;
}

.top-row1, .top-row2 {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: center;
}

.top-right {
  display: flex;
  align-items: center;
  margin-left: 16px;
}

.field-item {
  font-size: 13px;
  display: flex;
  align-items: center;
}
.field-label {
  color: #606266;
  margin-right: 4px;
}
.field-item.highlight {
  background: #f0f9eb;
  padding: 2px 8px;
  border-radius: 4px;
}
.field-item.highlight .big {
  font-size: 18px;
  font-weight: bold;
  color: #67c23a;
}
.link {
  color: #409EFF;
  cursor: pointer;
  text-decoration: none;
}
.link:hover {
  text-decoration: underline;
}

.main-area {
  flex: 1;
  display: flex;
  overflow: hidden;
}

.left-panel {
  width: 25%;
  min-width: 260px;
  background: #fff;
  border-right: 1px solid #e4e7ed;
  overflow-y: auto;
  scrollbar-width: thin;
}
.left-tabs, .right-tabs {
  height: 100%;
}
.left-tabs :deep(.el-tabs__content), .right-tabs :deep(.el-tabs__content) {
  height: calc(100% - 40px);
  overflow-y: auto;
  scrollbar-width: thin;
}

.right-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}
.group-summary {
  background: #e8f4fd; /* 浅蓝色背景 */
  padding: 8px 16px;
  border-bottom: 1px solid #e4e7ed;
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  flex-shrink: 0;
}
.summary-item {
  font-size: 13px;
}
.summary-item .label {
  color: #606266;
}

.basic-info {
  padding: 12px;
  font-size: 13px;
}
.info-line {
  margin-bottom: 6px;
}
.info-line .label {
  color: #606266;
}

.group-list {
  padding: 8px;
}
.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
  padding: 0 4px;
}
.section-title {
  font-weight: 600;
  color: #303133;
}
.group-card {
  border: 1px solid #dcdfe6;
  border-radius: 6px;
  padding: 8px 10px;
  margin-bottom: 8px;
  cursor: pointer;
  transition: all 0.2s;
  background: #fff;
}
.group-card.active {
  border-color: #409EFF;
  box-shadow: 0 0 0 2px rgba(64,158,255,0.2);
}
.group-card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}
.group-name {
  font-weight: 600;
}
.group-code {
  font-size: 12px;
  color: #909399;
}
.group-card-body {
  font-size: 12px;
  color: #606266;
  line-height: 1.6;
}
.group-card-actions {
  margin-top: 8px;
  display: flex;
  gap: 4px;
}

.tip-block {
  padding: 16px;
}
.list-toolbar {
  padding: 8px 0;
}
.question-table, .strategy-table {
  width: 100%;
}

.query-form {
  margin-bottom: 12px;
}

.question-add-frame {
  width: 100%;
  height: 72vh;
  border: 0;
}

.question-detail {
  font-size: 13px;
  line-height: 1.8;
}
.detail-line {
  margin-bottom: 6px;
}
.detail-line .label {
  color: #606266;
}
.options-section {
  margin-top: 16px;
}
.section-subtitle {
  font-weight: 600;
  margin-bottom: 8px;
  color: #303133;
}
</style>
