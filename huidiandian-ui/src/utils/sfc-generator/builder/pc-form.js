import { isSelectType, isFullRow, UPLOAD_COMPONENTS, isTextOptionType, buildTextOptionsAssign, formFieldVisibleAttr, formFieldVisibleExpr } from '../config';
import { mapToElementTag } from '../mapping/pc-element';

/**
 * 单字段表单项 HTML（el-col + el-form-item + 组件），与 mapToElementTag 对齐。
 * @param {object} col 模型列元数据
 * @param {string} tableName 物理表名
 * @param {number|string} [modelId] 模型 ID
 * @param {number} [spanOverride] 列宽，默认按 componentType 推断 12/24
 */
function isRelateFullRowCol(col) {
  const t = (col && col.componentType) || '';
  if (['input-relate', 'related', 'relate-user', 'relate-dept'].includes(t)) return true;
  return !!(col && col.relate && String(col.relate).trim());
}

/** 解析列宽：相关字段固定整行；整行组件类型优先于历史 span=12；其余用元数据 span 或默认 12 */
function resolveFormItemSpan(col, spanOverride) {
  if (isRelateFullRowCol(col)) return 24;
  if (isFullRow(col.componentType)) return 24;
  if (spanOverride != null && spanOverride !== '') {
    const n = Number(spanOverride);
    if (!Number.isNaN(n) && n > 0) return Math.min(24, Math.max(1, n));
  }
  if (col.span != null && col.span !== '') {
    const n = Number(col.span);
    if (!Number.isNaN(n) && n > 0) return Math.min(24, Math.max(1, n));
  }
  return 12;
}

/** 字段提示文本 HTML 转义：防止 <、&、双引号及 Vue 插值定界符破坏产物模板 */
function escapeFieldHintText(text) {
  return String(text)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/\{\{/g, '&#123;&#123;')
    .replace(/\}\}/g, '&#125;&#125;');
}

/** 是否配置了字段提示（简短提示 / 提示说明；备注说明不参与页面渲染） */
function hasFieldHintConfig(col) {
  return !!(col && (col.shortHint || col.tipText));
}

export function buildFormItemHtml(col, tableName, modelId, spanOverride, bindOpts) {
  if (col.componentType === 'remark') {
    return buildRemarkHtml(col, tableName);
  }
  const span = resolveFormItemSpan(col, spanOverride);
  const verticalClass = col.componentType === 'editor' ? ' class="is-vertical"' : '';
  const visibleAttr = bindOpts && bindOpts.modeVisible === false
    ? ''
    : formFieldVisibleAttr(col, bindOpts && bindOpts.modeExpr);
  if (!hasFieldHintConfig(col)) {
    return `          <el-col :span="${span}"${visibleAttr}>
            <el-form-item label="${col.columnComment}" prop="${col.columnName}"${verticalClass}>
              ${mapToElementTag(col, tableName, modelId, bindOpts)}
            </el-form-item>
          </el-col>`;
  }
  const componentHtml = mapToElementTag(col, tableName, modelId, bindOpts);
  const mainHtml = col.shortHint
    ? `            <div class="lc-field-row">
              <div class="lc-field-main">
                ${componentHtml}
              </div>
              <span class="lc-field-short-hint">${escapeFieldHintText(col.shortHint)}</span>
            </div>`
    : `            ${componentHtml}`;
  const tipHtml = col.tipText
    ? `\n            <el-tooltip v-if="!isReadOnly" content="${escapeFieldHintText(col.tipText)}" placement="top">
              <div class="lc-field-tip">${escapeFieldHintText(col.tipText)}</div>
            </el-tooltip>`
    : '';
  const focusoutAttr = col.tipText ? ` @focusout="handleFieldTip('${col.columnName}')"` : '';
  return `          <el-col :span="${span}"${visibleAttr}>
            <el-form-item label="${col.columnComment}" prop="${col.columnName}"${verticalClass}>
              <div class="lc-field-block"${focusoutAttr}>
${mainHtml}${tipHtml}
              </div>
            </el-form-item>
          </el-col>`;
}

/**
 * 字段分组标题 HTML（说明字段 = 分组名称：图标 + 背景色 + 左侧竖条）。
 */
function buildFormGroupHeaderHtml(title, indent = '            ') {
  return `${indent}<div class="form-group-header">
${indent}  <div class="form-group-bar"></div>
${indent}  <div class="form-group-icon"><i class="fa fa-clipboard"></i></div>
${indent}  <span class="form-group-title">${title}</span>
${indent}</div>`;
}

/**
 * 生成说明字段 HTML（全宽字段分组标题行）。
 */
function buildRemarkHtml(col, tableName) {
  return `          <el-col :span="24" class="form-group-col">
${buildFormGroupHeaderHtml(col.columnComment, '            ')}
          </el-col>`;
}

/**
 * 批量生成表单项 HTML 片段（不含外层 el-form / el-row）。
 */
export function buildFormItemsHtml(table, columns, fieldBindings) {
  const businessCols = columns.filter(col => col.columnCategory === 'business');
  const colMap = new Map(businessCols.map(c => [c.columnName, c]));
  const ordered = fieldBindings && fieldBindings.length > 0
    ? fieldBindings
        .map(f => {
          const col = colMap.get(f.columnName);
          if (!col) return null;
          return buildFormItemHtml(col, table.tableName, table.id, f.span);
        })
        .filter(Boolean)
    : businessCols.map(col => buildFormItemHtml(col, table.tableName, table.id));
  return ordered.join('\n');
}

/** 表单页卡片头：查看页编辑按钮已移至底部（对齐 LcForm） */
function buildCardHeaderHtml(needsViewLayout) {
  if (needsViewLayout) return '';
  return `      <template #header v-if="modelPerm.canEdit === 1 && currentMode === 'view' && !['1', '2', 1, 2].includes(form?.audit_status)">
        <div class="card-header">
          <div class="header-ops">
            <el-button type="primary" @click="handleEdit">编辑</el-button>
          </div>
        </div>
      </template>`;
}

/**
 * 查看页 LcForm 风格 Tabs 壳层（基础信息 / 审核记录 / 流程图）
 * @param {string} baseInfoItems 基础信息 Tab 内表单项 HTML
 */
function buildViewModeShell(baseInfoItems, isFlow) {
  const workflowTabs = isFlow ? `
        <el-tab-pane v-if="isWorkflowEnabled" label="审核记录" name="auditRecord" lazy>
          <div class="lc-form-flow-pane">
            <LcAuditRecord :instance-id="instanceId" />
          </div>
        </el-tab-pane>
        <el-tab-pane v-if="isWorkflowEnabled" label="流程图" name="flowChart" lazy>
          <div class="lc-form-flow-pane">
            <LcFlowChart v-if="viewActiveTab === 'flowChart'" :instance-id="instanceId" :key="instanceId || 'no-flow'" />
          </div>
        </el-tab-pane>` : '';

  const auditPanel = isFlow ? `
      <div v-if="canShowAuditActions" class="audit-panel-area">
        <el-divider content-position="left">工作流审批处理</el-divider>
        <el-form :model="auditForm" ref="auditFormRef" label-width="120px" style="margin-top: 15px;">
          <el-form-item label="审批意见" prop="message" :rules="[{ required: true, message: '请填写审批意见', trigger: 'blur' }]">
            <el-input type="textarea" :rows="3" v-model="auditForm.message" placeholder="请在此输入审核审批处理意见..." />
          </el-form-item>
          <el-form-item>
            <div class="audit-actions">
              <el-button type="success" icon="Check" @click="handleAuditApprove">审批通过</el-button>
              <el-button type="danger" icon="Close" @click="handleAuditReject">审批驳回</el-button>
            </div>
          </el-form-item>
        </el-form>
      </div>` : '';

  const viewFooter = `
      <div class="form-footer-actions" v-if="canShowSubmitReview || canShowEditInView">
        <el-button v-if="canShowSubmitReview" type="success" icon="Promotion" :loading="submitReviewLoading" @click="handleSubmitReview">提交审核</el-button>
        <el-button v-if="canShowEditInView" type="primary" icon="Edit" @click="handleEdit">修改</el-button>
      </div>`;

  return `
    <template v-if="showViewTabs">
      <el-tabs v-model="viewActiveTab" class="lc-form-view-tabs">
        <el-tab-pane label="基础信息" name="base">
          <el-form :model="form" :rules="rules" ref="formRef" label-width="160px" class="lc-table-form" :disabled="isReadOnly">
            <el-row :gutter="0">
${baseInfoItems}
            </el-row>
          </el-form>
        </el-tab-pane>${workflowTabs}
      </el-tabs>${auditPanel}${viewFooter}
    </template>`;
}

/** 将编辑态内容与查看页 Tabs 壳层组合为完整页面 */
function wrapPageTemplate(editModeContent, baseInfoItems, needsViewLayout, isFlow) {
  const viewShell = needsViewLayout ? buildViewModeShell(baseInfoItems, isFlow) : '';
  const editWrap = needsViewLayout
    ? `    <template v-if="!showViewTabs">
${editModeContent}
    </template>`
    : editModeContent;
  return `<template>
  <div class="lc-form-wrapper">
${viewShell}
${editWrap}
  </div>
</template>`;
}

/** 查看页 / 工作流运行时脚本 */
function buildViewLayoutScriptBlock(isFlow) {
  const parts = [];
  parts.push(`
const viewActiveTab = ref('base');
const isViewMode = computed(() => ['view', 'detail', 'audit'].includes(currentMode.value));`);

  if (isFlow) {
    parts.push(`
const isWorkflowEnabled = ref(true);
const instanceId = ref(null);
const resolvedTaskId = ref(null);
const submitReviewLoading = ref(false);
const auditForm = reactive({ message: '' });
const auditFormRef = ref(null);`);
  }

  parts.push(`
const showViewTabs = computed(() => {
  if (!isViewMode.value || !currentId.value) return false;${isFlow ? `
  if (isWorkflowEnabled.value || instanceId.value) return true;` : ''}
  return false;
});

const canShowEditInView = computed(() => {
  if (!modelPerm.loaded || modelPerm.canEdit !== 1) return false;
  const status = form.audit_status;
  return !['1', '2', 1, 2].includes(status);
});`);

  if (isFlow) {
    parts.push(`
const canShowSubmitReview = computed(() => {
  if (!isViewMode.value || !isWorkflowEnabled.value) return false;
  const status = form.audit_status;
  return status == '0' || status === 0 || status == null || status === '';
});

const canShowAuditActions = computed(() => {
  if (!isWorkflowEnabled.value || !resolvedTaskId.value) return false;
  return isViewMode.value || currentMode.value === 'audit';
});

const loadInstanceId = async () => {
  if (!currentId.value || !isWorkflowEnabled.value || currentMode.value === 'add') {
    instanceId.value = null;
    return;
  }
  if (currentMode.value === 'audit' && route.query?.instanceId) {
    instanceId.value = route.query.instanceId;
    return;
  }
  try {
    const res = await request({
      url: '/api/lc/flow/instanceId',
      method: 'get',
      params: { tableName: tableName.value, recordId: currentId.value }
    });
    instanceId.value = (res.code === 200 && res.data) ? res.data : null;
  } catch (e) {
    console.error('获取工作流实例 ID 失败:', e);
    instanceId.value = null;
  }
};

const loadTodoTask = async () => {
  resolvedTaskId.value = null;
  if (!currentId.value || !modelId.value || !isWorkflowEnabled.value) return;
  if (['add', 'copy'].includes(currentMode.value)) return;
  try {
    const todoRes = await request({
      url: '/flow/execute/toDoPage',
      method: 'get',
      params: { pageNum: 1, pageSize: 999 }
    });
    const businessId = \`\${modelId.value}:\${currentId.value}\`;
    const hit = (todoRes.rows || []).find(task => String(task.businessId) === businessId);
    if (hit) resolvedTaskId.value = hit.id;
  } catch (e) {
    console.error('匹配待办任务失败:', e);
  }
};

const refreshFlowState = async () => {
  await loadInstanceId();
  await loadTodoTask();
};

const handleSubmitReview = async () => {
  if (!modelId.value || !currentId.value) {
    ElMessage.error('无法获取模型或记录信息，无法提审');
    return;
  }
  try {
    await ElMessageBox.confirm('确认提交审核吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    });
    submitReviewLoading.value = true;
    const res = await request({
      url: '/api/lc/flow/submit',
      method: 'post',
      data: { modelId: modelId.value, recordId: currentId.value }
    });
    if (res.code === 200) {
      ElMessage.success('提交审核成功');
      await loadDetail();
      await refreshFlowState();
    } else {
      ElMessage.error(res.msg || '提交审核失败');
    }
  } catch (e) {
    if (e !== 'cancel') console.error('提交审核失败:', e);
  } finally {
    submitReviewLoading.value = false;
  }
};

const handleAuditApprove = async () => {
  if (!auditFormRef.value || !resolvedTaskId.value) return;
  await auditFormRef.value.validate(async (valid) => {
    if (!valid) return;
    try {
      const res = await request({
        url: '/api/lc/flow/approve',
        method: 'post',
        data: {
          taskId: resolvedTaskId.value,
          modelId: modelId.value,
          recordId: currentId.value,
          message: auditForm.message,
          data: {}
        }
      });
      if (res.code === 200) {
        ElMessage.success('审批通过成功');
        await loadDetail();
        await refreshFlowState();
      }
    } catch (e) {
      console.error('审批通过失败:', e);
    }
  });
};

const handleAuditReject = async () => {
  if (!auditFormRef.value || !resolvedTaskId.value) return;
  await auditFormRef.value.validate(async (valid) => {
    if (!valid) return;
    try {
      const res = await request({
        url: '/api/lc/flow/reject',
        method: 'post',
        data: {
          taskId: resolvedTaskId.value,
          modelId: modelId.value,
          recordId: currentId.value,
          message: auditForm.message
        }
      });
      if (res.code === 200) {
        ElMessage.success('审批驳回成功');
        await loadDetail();
        await refreshFlowState();
      }
    } catch (e) {
      console.error('审批驳回失败:', e);
    }
  });
};`);
  }

  return parts.join('');
}

/** 子模块页签卡片分组门槛：页签数量未超过该值时不做卡片分组 */
const TAB_GROUP_THRESHOLD = 6;

/** 子模块页签卡片（样式参照通用工作台的 wb-nav-item 卡片） */
function buildTabNavCardHtml(tab, indent) {
  return `${indent}<div${tab.visibleAttr || ''} class="lc-nav-item" :class="{ active: activeTabName === '${tab.name}' }" @click="activeTabName = '${tab.name}'"><span>${tab.label}</span></div>`;
}

/**
 * 按通用工作台的分类配置（categoryMeta）把子模块页签分组。
 * 仅当页签数量超过 {@link TAB_GROUP_THRESHOLD} 且能匹配到分类时才分组，否则返回 null（扁平展示）。
 * @param {Array} subTabs 子模块页签 [{ name, label, tableName }]
 * @param {Array} categoryGroups 工作台分类配置 [{ key, label, tabs: [{ tableName }] }]
 */
function resolveTabGroups(subTabs, categoryGroups) {
  if (!subTabs || subTabs.length <= TAB_GROUP_THRESHOLD) return null;
  // 防御：categoryGroups 可能为 undefined / 非数组 / 含空元素，一律视为「拿不到分类」→ 不分组
  const groups = (Array.isArray(categoryGroups) ? categoryGroups : []).filter(g => g && (g.tabs || []).length > 0);
  if (!groups.length) return null;
  const used = new Set();
  const result = [];
  for (const g of groups) {
    const tableNames = new Set((g.tabs || []).map(t => String(t.tableName || '')).filter(Boolean));
    const cards = subTabs.filter(t => !used.has(t.name) && t.tableName && tableNames.has(String(t.tableName)));
    if (!cards.length) continue;
    cards.forEach(t => used.add(t.name));
    result.push({ key: String(g.key || ('tab_group_' + result.length)), label: g.label || '', cards });
  }
  if (!result.length) return null;
  return { groups: result, rest: subTabs.filter(t => !used.has(t.name)) };
}

/** 子模块页签卡片导航 HTML（分组时套用与工作台一致的分组容器） */
function buildTabNavHtml(subTabs, grouped) {
  if (!grouped) {
    return subTabs.map(tab => buildTabNavCardHtml(tab, '            ')).join('\n');
  }
  const blocks = grouped.rest.map(tab => buildTabNavCardHtml(tab, '            '));
  for (const g of grouped.groups) {
    const cards = g.cards.map(tab => buildTabNavCardHtml(tab, '                ')).join('\n');
    blocks.push(`            <div class="lc-nav-group">
              <div class="lc-nav-group-title" @click="toggleTabGroup('${g.key}')">
                <span>${g.label}</span>
                <span class="lc-nav-caret">{{ collapsedTabGroups['${g.key}'] ? '▸' : '▾' }}</span>
              </div>
              <div v-show="!collapsedTabGroups['${g.key}']" class="lc-nav-group-body">
${cards}
              </div>
            </div>`);
  }
  return blocks.join('\n');
}

function genTemplate(table, columns, isFlow, options) {
  const needsViewLayout = isFlow;
  const businessCols = columns.filter(col => col.columnCategory === 'business');
  const baseInfoItems = businessCols.map(col => buildFormItemHtml(col, table.tableName, table.id)).join('\n');
  const tabbedCols = businessCols.filter(col => col.tabDisplay === '1');
  const nonTabbedCols = businessCols.filter(col => col.tabDisplay !== '1');
  const hasTabs = tabbedCols.length > 0;

  // 关联型组件类型
  const RELATE_COMPONENTS = ['input-relate', 'relate-dept', 'relate-user'];

  // 检测是否有说明字段配置了选项卡显示 -> 使用左右分组布局
  const remarkTabbedCols = tabbedCols.filter(col => col.componentType === 'remark');
  const hasRemarkTabLayout = remarkTabbedCols.length > 0;

  if (!hasTabs) {
    // 无选项卡 - 保持原样
    const formItems = businessCols.map(col => buildFormItemHtml(col, table.tableName, table.id)).join('\n');
    const editContent = `    <el-card shadow="hover">
${buildCardHeaderHtml(needsViewLayout)}
      <el-form :model="form" :rules="rules" ref="formRef" label-width="160px" class="lc-table-form" :disabled="isReadOnly">
        <el-row :gutter="0">
${formItems}
        </el-row>
      </el-form>
      <div class="form-footer-actions" v-if="canSubmit">
        <el-button type="primary" @click="onSubmit" :loading="submitLoading">提交</el-button>
        <el-button @click="onReset">重置</el-button>
      </div>
    </el-card>`;
    return wrapPageTemplate(editContent, baseInfoItems, needsViewLayout, isFlow);
  }

  if (hasRemarkTabLayout) {
    // 说明字段选项卡显示 -> 可展开树形导航
    const sortedCols = [...businessCols].sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0));
    const sections = [];
    const RELATE_COMPONENTS = ['input-relate', 'relate-dept', 'relate-user'];

    const isRemark = (col) => col.componentType === 'remark' && col.tabDisplay === '1';
    const isRelateTab = (col) => RELATE_COMPONENTS.includes(col.componentType) && col.tabDisplay === '1';

    // 构建分组：说明字段可展开，tabDisplay关联字段作为子步骤
    let currentSection = { name: '内容详情', key: 'detail', items: [], isExpandable: false, steps: [] };

    for (const col of sortedCols) {
      if (isRemark(col)) {
        // 保存当前分组
        if (currentSection.items.length > 0 || currentSection.steps.length > 0 || currentSection.name === '内容详情') {
          sections.push(currentSection);
        }
        // 说明字段作为可展开父节点
        currentSection = {
          name: col.columnComment || col.columnName,
          key: col.columnName,
          items: [],
          isExpandable: true,
          steps: []
        };
      } else if (isRelateTab(col)) {
        if (currentSection.isExpandable) {
          // 当前在说明字段范围内 - 作为子步骤
          currentSection.steps.push(col);
        } else {
          // 不在说明字段范围内 - 独立菜单项
          if (currentSection.items.length > 0 || currentSection.name === '内容详情') {
            sections.push(currentSection);
          }
          currentSection = { name: col.columnComment || col.columnName, key: col.columnName, items: [col], isExpandable: false, steps: [] };
          sections.push(currentSection);
          currentSection = { name: '内容详情', key: 'detail', items: [], isExpandable: false, steps: [] };
        }
      } else {
        currentSection.items.push(col);
      }
    }
    if (currentSection.items.length > 0 || currentSection.steps.length > 0 || currentSection.name === '内容详情') {
      sections.push(currentSection);
    }
    if (sections.length === 0) {
      sections.push({ name: '内容详情', key: 'detail', items: [], isExpandable: false, steps: [] });
    }

    // 构建左侧导航和右侧内容
    let sectionIdxCounter = 0;
    const leftNavItems = [];
    const rightPanels = [];
    const fieldToSectionList = [];

    for (let idx = 0; idx < sections.length; idx++) {
      const sec = sections[idx];
      if (!sec.isExpandable) {
        // 不可展开节点 - 直接渲染所有 items
        const itemsHtml = sec.items.map(col => buildFormItemHtml(col, table.tableName, table.id)).join('\n');
        leftNavItems.push(`            <!-- ${sec.name} -->
            <div class="phase-node" :class="{ active: activeSection === ${sectionIdxCounter} }" @click="activeSection = ${sectionIdxCounter}">
              <div class="phase-header">
                <div class="phase-left">
                  <i class="fa fa-folder phase-icon" style="color: #409eff;"></i>
                  <span class="phase-name">{{ phases[${idx}].label }}</span>
                </div>
              </div>
            </div>`);
        rightPanels.push(`            <div v-show="activeSection === ${sectionIdxCounter}">
              <el-row :gutter="0">
${itemsHtml}
              </el-row>
            </div>`);
        sectionIdxCounter++;
      } else {
        // 可展开节点 - 点击头部显示 items，点击子步骤显示对应组件
        const headerIdx = sectionIdxCounter;
        
        // 收集子步骤节点
        const stepNodes = sec.steps.map((step, sIdx) => {
          const iconMap = {
            'input-relate': 'fa-database',
            'relate-dept': 'fa-building',
            'relate-user': 'fa-user'
          };
          const icon = iconMap[step.componentType] || 'fa-file-text-o';
          const label = step.columnComment || step.columnName;
          const stepSectionIdx = sectionIdxCounter + 1 + sIdx;
          fieldToSectionList.push(`  '${step.columnName}': ${stepSectionIdx}`);
          return `                <div
                  :class="['step-node', { active: activeStep === '${step.columnName}' }]"
                  @click="handleStepClick('${step.columnName}', '${label}')"
                >
                  <div class="step-left">
                    <i :class="['fa', '${icon}', 'step-icon']"></i>
                    <span class="step-name">${label}</span>
                  </div>
                </div>`;
        }).join('\n');

        // 点击说明字段头部时展示 items
        const headerItemsHtml = sec.items.map(col => buildFormItemHtml(col, table.tableName, table.id)).join('\n');
        rightPanels.push(`            <div v-show="activeSection === ${headerIdx}">
${buildFormGroupHeaderHtml(sec.name)}
              <el-row :gutter="0">
${headerItemsHtml}
              </el-row>
            </div>`);

        // 每个子步骤的独立内容
        const childPanels = sec.steps.map((step, sIdx) => {
          const item = buildFormItemHtml(step, table.tableName, table.id);
          const stepSectionIdx = sectionIdxCounter + 1 + sIdx;
          return `            <div v-show="activeSection === ${stepSectionIdx}">
              <el-row :gutter="0">
${item}
              </el-row>
            </div>`;
        }).join('\n');
        rightPanels.push(childPanels);

        leftNavItems.push(`            <!-- ${sec.name} -->
            <div class="phase-node">
              <div class="phase-header" @click="activeSection = ${headerIdx}; togglePhase(${idx})">
                <div class="phase-left">
                  <i :class="['fa', phases[${idx}].expanded ? 'fa-folder-open' : 'fa-folder', 'phase-icon']" style="color: #67c23a;"></i>
                  <span class="phase-name">{{ phases[${idx}].label }}</span>
                </div>
                <i :class="['el-icon-arrow-right', 'expand-icon', { expanded: phases[${idx}].expanded }]"></i>
              </div>
              <div v-show="phases[${idx}].expanded" class="step-list">
${stepNodes}
              </div>
            </div>`);

        sectionIdxCounter += 1 + sec.steps.length;
      }
    }

    const leftNavHtml = leftNavItems.join('\n');
    const rightPanelsHtml = rightPanels.join('\n');
    const fieldToSectionMapStr = fieldToSectionList.join(',\n');

    const editContent = `    <el-card shadow="hover">
${buildCardHeaderHtml(needsViewLayout)}
      <div class="lc-form-layout">
        <div class="lc-form-sidebar">
          <div class="left-nav-panel">
            <div class="nav-title">
              <i class="fa fa-sitemap"></i> 阶段步骤导航
            </div>
${leftNavHtml}
          </div>
        </div>
        <div class="lc-form-content">
          <el-form :model="form" :rules="rules" ref="formRef" label-width="160px" class="lc-table-form" :disabled="isReadOnly">
${rightPanelsHtml}
          </el-form>
          <div class="form-footer-actions" v-if="canSubmit">
            <el-button type="primary" @click="onSubmit" :loading="submitLoading">提交</el-button>
            <el-button @click="onReset">重置</el-button>
          </div>
        </div>
      </div>
    </el-card>`;
    return wrapPageTemplate(editContent, baseInfoItems, needsViewLayout, isFlow);
  }

  // 现有选项卡逻辑（非说明字段的选项卡）：卡片式页签；子模块页签超过 6 个时按工作台分类分组
  const tabPosition = table.tabPosition || 'top';
  const tabVertical = tabPosition === 'left' || tabPosition === 'right';
  const layoutClass = tabVertical
    ? (tabPosition === 'right' ? 'is-vertical is-reverse' : 'is-vertical')
    : 'is-horizontal';

  // 构建"内容详情"页签（只包含非tabDisplay字段）
  const detailItems = nonTabbedCols.map(col => buildFormItemHtml(col, table.tableName, table.id)).join('\n');
  const detailPane = `          <div v-show="activeTabName === 'detail'" class="lc-tab-pane">
            <el-row :gutter="0">
${detailItems}
            </el-row>
          </div>`;

  // 构建每个tabDisplay字段的独立页签（tabDisplay 关联字段的 relate 即对应子模块表名）
  const subTabs = tabbedCols.map(col => ({
    name: col.columnName,
    label: col.columnComment || col.columnName,
    tableName: col.relate || '',
    itemsHtml: buildFormItemHtml(col, table.tableName, table.id),
    visibleAttr: formFieldVisibleAttr(col)
  }));
  const fieldPanes = subTabs.map(tab => `          <div${tab.visibleAttr} v-show="activeTabName === '${tab.name}'" class="lc-tab-pane">
            <el-row :gutter="0">
${tab.itemsHtml}
            </el-row>
          </div>`).join('\n');

  const groupedTabs = resolveTabGroups(subTabs, options && options.categoryGroups);
  const detailNavCard = `            <div class="lc-nav-item" :class="{ active: activeTabName === 'detail' }" @click="activeTabName = 'detail'">内容详情</div>`;
  const tabSection = `        <div class="lc-form-tab-layout ${layoutClass}">
          <div class="lc-form-tab-nav">
${detailNavCard}
${buildTabNavHtml(subTabs, groupedTabs)}
          </div>
          <div class="lc-form-tab-content">
${detailPane}
${fieldPanes}
          </div>
        </div>`;

  const editContent = `    <el-card shadow="hover">
${buildCardHeaderHtml(needsViewLayout)}
      <el-form :model="form" :rules="rules" ref="formRef" label-width="160px" class="lc-table-form" :disabled="isReadOnly">
${tabSection}
      </el-form>
      <div class="form-footer-actions" v-if="canSubmit">
        <el-button type="primary" @click="onSubmit" :loading="submitLoading">提交</el-button>
        <el-button @click="onReset">重置</el-button>
      </div>
    </el-card>`;
  return wrapPageTemplate(editContent, baseInfoItems, needsViewLayout, isFlow);
}

function genScript(table, columns, isFlow, options) {
  const needsViewLayout = isFlow;
  const businessCols = columns.filter(col => col.columnCategory === "business");
  const formCols = businessCols.filter(col => col.componentType !== 'remark'); // 说明字段不加入表单模型
  const tabbedCols = businessCols.filter(col => col.tabDisplay === '1');
  const hasTabs = tabbedCols.length > 0;
  const hasRemarkTabLayout = tabbedCols.filter(col => col.componentType === 'remark').length > 0;
  // 卡片式页签分组：仅普通选项卡布局、且子模块页签超过 6 个并匹配到工作台分类时才生成
  const groupedTabs = (hasTabs && !hasRemarkTabLayout)
    ? resolveTabGroups(
        tabbedCols.map(col => ({ name: col.columnName, tableName: col.relate || '' })),
        options && options.categoryGroups
      )
    : null;

  // 关联型组件类型
  const RELATE_COMPONENTS = ['input-relate', 'relate-dept', 'relate-user'];

  // 构建 sections（用于树形导航）
  let sections = [];
  if (hasRemarkTabLayout) {
    const sortedCols = [...businessCols].sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0));
    const RELATE_COMPONENTS = ['input-relate', 'relate-dept', 'relate-user'];

    const isRemark = (col) => col.componentType === 'remark' && col.tabDisplay === '1';
    const isRelateTab = (col) => RELATE_COMPONENTS.includes(col.componentType) && col.tabDisplay === '1';

    let currentSection = { name: '内容详情', key: 'detail', items: [], isExpandable: false, steps: [] };

    for (const col of sortedCols) {
      if (isRemark(col)) {
        if (currentSection.items.length > 0 || currentSection.steps.length > 0 || currentSection.name === '内容详情') {
          sections.push(currentSection);
        }
        currentSection = {
          name: col.columnComment || col.columnName,
          key: col.columnName,
          items: [],
          isExpandable: true,
          steps: []
        };
      } else if (isRelateTab(col)) {
        if (currentSection.isExpandable) {
          currentSection.steps.push(col);
        } else {
          if (currentSection.items.length > 0 || currentSection.name === '内容详情') {
            sections.push(currentSection);
          }
          currentSection = { name: col.columnComment || col.columnName, key: col.columnName, items: [col], isExpandable: false, steps: [] };
          sections.push(currentSection);
          currentSection = { name: '内容详情', key: 'detail', items: [], isExpandable: false, steps: [] };
        }
      } else {
        currentSection.items.push(col);
      }
    }
    if (currentSection.items.length > 0 || currentSection.steps.length > 0 || currentSection.name === '内容详情') {
      sections.push(currentSection);
    }
    if (sections.length === 0) {
      sections.push({ name: '内容详情', key: 'detail', items: [], isExpandable: false, steps: [] });
    }
  }

  const optionsInit = formCols
    .filter(col => isSelectType(col.componentType))
    .map(col => `const ${col.columnName}Options = ref([]);`)
    .join('\n');

  const formFields = formCols
    .map(col => `  ${col.columnName}: undefined,`)
    .join('\n');

  const rulesFields = formCols
    .filter(col => col.isRequired === 1)
    .map(col => {
      const rule = `r.${col.columnName} = [{ required: true, message: '请输入${col.columnComment}', trigger: 'blur' }];`;
      const gate = formFieldVisibleExpr(col, 'currentMode.value');
      return gate ? `  if (${gate}) ${rule}` : `  ${rule}`;
    })
    .join('\n');

  // 选项加载：仅按 optionType 分支（text→options 静态；remote/空→分类树；残留 options 在 remote 时忽略）
  const loadOptionsLogic = formCols
    .filter(col => isSelectType(col.componentType))
    .map(col => {
      if (col.componentType === 'relate-dept') {
        return `  request({ url: '/system/user/deptTree', method: 'get' }).then(res => {
    ${col.columnName}Options.value = res.data;
  });`;
      }
      if (isTextOptionType(col)) {
        return buildTextOptionsAssign(col);
      }
      return `  metadataStore.getCategoryTree('${table.tableName}_${col.columnName}', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes('${col.componentType}')) {
      ${col.columnName}Options.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
    } else {
      ${col.columnName}Options.value = data || [];
    }
  });`;
    })
    .join('\n');

  const uploadDetailLogic = columns
    .filter(col => UPLOAD_COMPONENTS.includes(col.componentType))
    .map(col => `      if (row.${col.columnName} && typeof row.${col.columnName} === 'string') {
        try { row.${col.columnName} = safeJsonParse(row.${col.columnName}); } catch (e) { row.${col.columnName} = []; }
      } else if (!row.${col.columnName}) {
        row.${col.columnName} = [];
      }`)
    .join('\n');

  const uploadSubmitLogic = columns
    .filter(col => UPLOAD_COMPONENTS.includes(col.componentType))
    .map(col => `        if (Array.isArray(postData.${col.columnName})) {
          postData.${col.columnName} = JSON.stringify(postData.${col.columnName});
        }`)
    .join('\n');

  // 构建 phases 数据结构（树形导航）
  let fieldToSectionIdx = 0; // 计算可展开节点子项的 section 索引
  const fieldMappingEntries = [];
  const phasesData = sections.map((sec) => {
    if (!sec.isExpandable) {
      fieldToSectionIdx++; // 非可展开节点占1个索引
      return `  {
    key: '${sec.key}',
    label: '${sec.name}',
    expanded: false,
    color: '#409eff',
    isExpandable: false,
    steps: []
  }`;
    } else {
      // 可展开节点：header占1个索引，每个子步骤各占1个索引
      fieldToSectionIdx++; // header索引
      const steps = sec.steps.map(step => {
        const iconMap = {
          'input-relate': 'fa-database',
          'relate-dept': 'fa-building',
          'relate-user': 'fa-user'
        };
        const icon = iconMap[step.componentType] || 'fa-file-text-o';
        const label = step.columnComment || step.columnName;
        fieldMappingEntries.push(`  '${step.columnName}': ${fieldToSectionIdx}`);
        fieldToSectionIdx++;
        return `      { columnName: '${step.columnName}', label: '${label}', icon: '${icon}' }`;
      }).join(',\n');
      return `  {
    key: '${sec.key}',
    label: '${sec.name}',
    expanded: true,
    color: '#67c23a',
    isExpandable: true,
    steps: [
${steps}
    ]
  }`;
    }
  }).join(',\n');
  const fieldToSectionMapStr = fieldMappingEntries.join(',\n');

  // 字段提示：存在“提示说明”（tipText）配置时生成校验不通过的弹窗提示逻辑
  const tipCols = formCols.filter(col => col.tipText);
  const hasFieldTips = tipCols.length > 0;
  const fieldTipScript = hasFieldTips ? `
// === 字段提示说明：校验不通过时弹窗提示 ===
const fieldTipMap = {
${tipCols.map(col => `  ${col.columnName}: ${JSON.stringify(String(col.tipText))}`).join(',\n')}
};
let _lastTipMsg = '';
let _lastTipTime = 0;
const showFieldTipsPopup = (tips) => {
  const list = (tips || []).filter(Boolean);
  if (list.length === 0) return;
  const msg = list.join('；');
  const now = Date.now();
  if (msg === _lastTipMsg && now - _lastTipTime < 2000) return;
  _lastTipMsg = msg;
  _lastTipTime = now;
  ElMessage.warning(msg);
};
const handleFieldTip = (prop) => {
  if (isReadOnly.value || !fieldTipMap[prop] || !formRef.value) return;
  const current = form[prop];
  const hasValue = Array.isArray(current) ? current.length > 0 : (current !== undefined && current !== null && current !== '');
  if (!hasValue) return;
  formRef.value.validateField(prop, (isValid) => {
    if (isValid === false) showFieldTipsPopup([fieldTipMap[prop]]);
  });
};
` : '';
  const invalidTipsLogic = hasFieldTips ? `    if (!valid) {
      const failedTips = Object.keys(invalidFields || {}).map(f => fieldTipMap[f]).filter(Boolean);
      showFieldTipsPopup(failedTips);
      return;
    }
` : '';

  return `<script setup>
import { reactive, ref, onMounted, computed, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage${isFlow ? ', ElMessageBox' : ''} } from 'element-plus';
import request from '@/utils/request';
import useMetadataStore from '@/store/modules/metadata';

const metadataStore = useMetadataStore();

const props = defineProps({
  id: { type: [String, Number], default: undefined },
  mode: { type: String, default: undefined } // add, edit, view, audit, copy
});

const route = useRoute();
const router = useRouter();
const rawRoute = route; // Cache for closure if needed
const emit = defineEmits(['success', 'cancel', 'switch-mode']);

const normalizePageMode = (mode) => {
  const m = (mode ?? '').toString().toLowerCase().trim();
  if (['edit', 'update', 'modify'].includes(m)) return 'edit';
  if (['add', 'create', 'new'].includes(m)) return 'add';
  if (['copy', 'clone'].includes(m)) return 'copy';
  if (['view', 'detail', 'read'].includes(m)) return 'view';
  if (m === 'audit') return 'audit';
  return m || 'add';
};
const currentId = computed(() => {
  // 如果通过 Props 传入了模式，说明它是作为子表单操作，ID 必须来自 Props 或后续提交产生，绝不能读取全局路由
  if (props.mode) return props.id;
  return props.id || (route && route.path && route.path.includes('/dynamic/') ? route.query?.id : undefined);
});
const currentMode = computed(() => {
  const raw = props.mode || (route && route.path && route.path.includes('/dynamic/') ? route.query?.mode : undefined);
  if (raw != null && raw !== '') return normalizePageMode(raw);
  return currentId.value ? 'view' : 'add';
});

const formRef = ref();
const submitLoading = ref(false);
const modelId = ref('${table.id}');
const tableName = ref('${table.tableName}');
const appId = ref(sessionStorage.getItem('App-Id'));
// 默认无权，权限接口返回后再显示保存和编辑按钮
const modelPerm = reactive({
  loaded: false,
  canView: 0,
  canAdd: 0,
  canEdit: 0
});
const loadModelPermission = async () => {
  try {
    const res = await request({
      url: '/lowCode/modelRole/currentUserInfo/' + modelId.value,
      method: 'get'
    });
    if (res.code === 200 && res.data) {
      modelPerm.canView = Number(res.data.canView) === 1 ? 1 : 0;
      modelPerm.canAdd = Number(res.data.canAdd) === 1 ? 1 : 0;
      modelPerm.canEdit = Number(res.data.canEdit) === 1 ? 1 : 0;
    }
  } catch (e) {
    console.error('加载模块权限失败:', e);
  } finally {
    modelPerm.loaded = true;
  }
};
${hasRemarkTabLayout ? `
// === 说明字段左右分组状态 ===
const activeSection = ref(0); // 当前激活的内容区域

// === 树形导航数据结构 ===
const activeStep = ref('');
const phases = reactive([
${phasesData}
]);

// 字段名到 activeSection 的映射
const fieldToSectionMap = {
${fieldToSectionMapStr}
};

// === 树形导航交互方法 ===
const togglePhase = (phaseIndex) => {
  phases[phaseIndex].expanded = !phases[phaseIndex].expanded;
};

const handleStepClick = (columnName, label) => {
  activeStep.value = columnName;
  const section = fieldToSectionMap[columnName];
  if (section !== undefined) {
    activeSection.value = section;
  }
};` : ''}
${hasTabs && !hasRemarkTabLayout ? `\n// === 选项卡状态 ===\nconst activeTabName = ref("detail");${groupedTabs ? `
// === 页签卡片分组（子模块超过 6 个时按工作台分类分组） ===
const collapsedTabGroups = reactive({});
const toggleTabGroup = (key) => { collapsedTabGroups[key] = !collapsedTabGroups[key]; };` : ''}` : ''}

${optionsInit}

const form = reactive({
${formFields}
});

const rules = computed(() => {
  const r = {};
${rulesFields}
  return r;
});

const isReadOnly = computed(() => ['view', 'detail', 'audit'].includes(currentMode.value));
const isHideButtons = computed(() => ['view', 'detail', 'audit'].includes(currentMode.value));
const canSubmit = computed(() => {
  if (!modelPerm.loaded || isHideButtons.value) return false;
  if (currentMode.value === 'edit') return modelPerm.canEdit === 1;
  return modelPerm.canAdd === 1;
});
${needsViewLayout ? buildViewLayoutScriptBlock(isFlow) : ''}
${fieldTipScript}
const loadOptions = async () => {
${loadOptionsLogic}
};

const loadDetail = async () => {
  try {
    const res = await request({
      url: \`/lowCode/data/\${tableName.value}/\${currentId.value}\`,
      method: 'get'
    });
    if (res.code === 200 && res.data) {
      const row = res.data;
${uploadDetailLogic}
      Object.assign(form, row);
    }
  } catch (error) {
    // console.error('加载详情失败', error);
  }
};

onMounted(async () => {
  await loadModelPermission();
  loadOptions();
  if (currentId.value && !['add', 'relate'].includes(currentMode.value)) {
    await loadDetail();${isFlow ? '\n    await refreshFlowState();' : ''}
  }
});

watch(() => [currentId.value, currentMode.value], async ([newId, newMode]) => {
  if (newId && !['add', 'relate'].includes(newMode)) {
    await loadDetail();${isFlow ? '\n    await refreshFlowState();' : ''}
  }
}, { immediate: false });

const onSubmit = async () => {
  if (!formRef.value) return;
  const requiredPerm = currentMode.value === 'edit' ? modelPerm.canEdit : modelPerm.canAdd;
  if (!modelPerm.loaded || requiredPerm !== 1) {
    ElMessage.warning(currentMode.value === 'edit' ? '没有修改权限' : '没有新增权限');
    return;
  }
  await formRef.value.validate(async (valid${hasFieldTips ? ', invalidFields' : ''}) => {
${invalidTipsLogic}    if (valid) {
      submitLoading.value = true;
      try {
        const postData = reactive({ ...form });
${uploadSubmitLogic}
        const isEdit = currentMode.value === 'edit';
        if (currentMode.value === 'copy') {
          delete postData.id;
        }
        const url = isEdit ? \`/lowCode/data/\${tableName.value}/\${currentId.value}\` : \`/lowCode/data/\${tableName.value}\`;
        const method = isEdit ? 'put' : 'post';
        const res = await request({
          url,
          method,
          data: postData
        });

        if (res.code === 200) {
          const successText = isEdit ? '修改' : (currentMode.value === 'copy' ? '复制' : '提交');
          ElMessage.success(\`\${successText}成功\`);
          const entryId = isEdit ? currentId.value : (res.data?.id || res.data || res.id);
          emit('success', entryId);
          // 如果是作为组件子项（有 props.mode）或者是关联新增/复制，则在此终止，防止对主路由产生副作用
          if (props.mode || ['relate', 'copy'].includes(currentMode.value)) return;

          emit('switch-mode', 'view', entryId);

          if (router && route && route.path && route.path.includes('/dynamic/')) {
            router.push({ path: route.path, query: { ...route.query, mode: 'view', id: entryId } });
          }
        } else {
          ElMessage.error(res.msg || '提交失败');
        }
      } catch (error) {
        // console.error('提交失败', error);
      } finally {
        submitLoading.value = false;
      }
    }
  });
};

const onReset = () => {
  formRef.value.resetFields();
};

const handleEdit = () => {
  if (!modelPerm.loaded || modelPerm.canEdit !== 1) {
    ElMessage.warning('没有修改权限');
    return;
  }
  emit('switch-mode', 'edit');
  // 只有非组件形式（无 props.mode）且路由匹配时，才允许修改全局 url
  if (!props.mode && router && route && route.path && route.path.includes('/dynamic/')) {
    router.push({ path: route.path, query: { ...route.query, mode: 'edit', id: currentId.value } });
  }
};

const safeJsonParse = (str) => {
  if (!str) return [];
  try {
    const trimmed = str.trim();
    if (trimmed.startsWith('[') || trimmed.startsWith('{')) {
      const processedStr = trimmed
        .replace(/:\\s*(-?\\d{15,})(?=\\s*[,}\\]])/g, ': "$1"')
        .replace(/([\\[,]\\s*)(-?\\d{15,})(?=\\s*[,}\\]])/g, '$1"$2"');
      return JSON.parse(processedStr);
    }
    return trimmed;
  } catch (e) {
    try {
      return JSON.parse(str);
    } catch (err) {
      return [];
    }
  }
};

const getLabel = (options, value) => {
  if (!options || options.length === 0 || value === undefined || value === null || value === '') return value;
  let valArr = value;
  if (typeof value === 'string' && value.startsWith('[') && value.endsWith(']')) {
    try { valArr = safeJsonParse(value); } catch (e) { valArr = value; }
  }
  const getValueLabel = (val) => {
    const stack = [...options];
    while (stack.length > 0) {
      const node = stack.pop();
      if (String(node.id || node.value) === String(val)) return node.name || node.label;
      if (node.children && node.children.length > 0) stack.push(...node.children);
    }
    return val;
  };
  if (Array.isArray(valArr)) {
    return valArr.map(v => getValueLabel(v)).join(', ');
  }
  return getValueLabel(valArr);
};

const getUploadAction = (tName) => {
  return \`/lowCode/file/upload/\${tName}\`;
};
</script>`;
}

function genStyle(needsViewLayout, hasFieldHint) {
  const fieldHintStyle = hasFieldHint ? `
/* ===== 字段提示（简短提示 / 提示说明） ===== */
.lc-field-block {
  width: 100%;
}
.lc-field-row {
  display: flex;
  align-items: center;
  width: 100%;
}
.lc-field-main {
  flex: 1 1 auto;
  min-width: 0;
}
.lc-field-short-hint {
  flex: 0 0 auto;
  margin-left: 6px;
  color: #909399;
  font-size: 13px;
  white-space: nowrap;
}
.lc-field-tip {
  margin-top: 4px;
  color: #e6a23c;
  font-size: 12px;
  line-height: 1.5;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
` : '';
  const viewLayoutStyle = needsViewLayout ? `
.lc-form-wrapper {
  width: 100%;
  padding: 10px;
  box-sizing: border-box;
}
.lc-form-view-tabs {
  width: 100%;
}
.lc-form-view-tabs :deep(.el-tabs__content) {
  overflow: visible;
}
.lc-form-view-tabs :deep(.el-tab-pane) {
  outline: none;
}
.lc-form-flow-pane {
  min-height: 480px;
  height: calc(100vh - 320px);
  max-height: 720px;
}
.audit-panel-area {
  margin-top: 30px;
  background: var(--el-fill-color-light);
  padding: 20px;
  border-radius: 8px;
  border: 1px dashed var(--el-border-color);
}
.audit-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 15px;
}
.lc-form-wrapper .form-footer-actions {
  margin-top: 30px;
  gap: 15px;
  border-top: 1px solid var(--el-border-color-light);
  padding-top: 20px;
}
.text-detail {
  color: var(--el-text-color-regular);
  font-size: 14px;
  word-break: break-all;
}
` : '';
  const tabCardStyle = `
/* ===== 卡片式页签（样式对齐通用工作台的 wb-nav-item 卡片） ===== */
.lc-form-tab-layout { display: flex; align-items: flex-start; }
.lc-form-tab-layout.is-vertical .lc-form-tab-nav { width: 220px; min-width: 220px; display: flex; flex-direction: column; }
.lc-form-tab-layout.is-vertical.is-reverse { flex-direction: row-reverse; }
.lc-form-tab-layout.is-horizontal { flex-direction: column; }
.lc-form-tab-layout.is-horizontal .lc-form-tab-nav { width: 100%; display: flex; flex-wrap: wrap; }
.lc-form-tab-content { flex: 1; min-width: 0; }
.lc-nav-item { display: flex; align-items: center; height: 44px; padding: 0 14px; margin: 4px 6px; border-radius: 8px;
  cursor: pointer; color: #606266; border: 1px solid #ebeef5; background: #fff; overflow: hidden;
  box-shadow: 0 2px 6px rgba(0,0,0,.04); transition: all .2s; }
.lc-nav-item > span { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.lc-nav-item:hover { background: #eef4ff; border-color: #409eff; }
.lc-nav-item.active { background: #dbeafe; border-color: #409eff; font-weight: 600; box-shadow: 0 0 0 2px rgba(64,158,255,.25); }
.lc-nav-group { margin: 6px 4px; }
.lc-nav-group-title { display: flex; align-items: center; justify-content: space-between; height: 44px; padding: 0 14px;
  border-radius: 8px; background: #f0f5ff; border: 1px solid #d6e4ff; cursor: pointer; font-weight: 600; color: #606266;
  box-shadow: 0 2px 6px rgba(0,0,0,.06); margin: 4px 0; }
.lc-nav-group-title:hover { background: #dbeafe; border-color: #409eff; }
.lc-nav-group-body { padding: 4px 0 4px 4px; }
.lc-nav-caret { font-size: 12px; color: #909399; }
`;
  return `<style scoped>
.card-header {
  display: flex;
  justify-content: flex-end;
  align-items: center;
}
${viewLayoutStyle}
${tabCardStyle}

/* 表格边框表单：灰底标签格 + 白底控件格（对齐 LcForm） */
.lc-table-form {
  border: 1px solid #e4e7ed;
  border-bottom: none;
  border-right: none;
  background: #fff;
}
.lc-table-form :deep(.el-row) {
  margin: 0 !important;
}
.lc-table-form :deep(.el-row > .el-col) {
  padding: 0 !important;
  border-right: 1px solid #e4e7ed;
  border-bottom: 1px solid #e4e7ed;
}
.lc-table-form :deep(.el-form-item) {
  margin-bottom: 0;
  height: 100%;
  display: flex;
  align-items: stretch;
}
.lc-table-form :deep(.el-form-item__label) {
  background: #f5f7fa;
  border-right: 1px solid #e4e7ed;
  color: #606266;
  font-weight: 400;
  padding: 12px 12px;
  line-height: 1.5;
  height: auto !important;
  min-height: 48px;
  white-space: normal;
  text-align: right;
  justify-content: flex-end;
  align-items: center;
  box-sizing: border-box;
}
.lc-table-form :deep(.el-form-item__content) {
  background: #fff;
  padding: 8px 12px;
  line-height: normal;
  align-items: center;
  min-height: 48px;
  box-sizing: border-box;
}
.lc-table-form :deep(.el-input),
.lc-table-form :deep(.el-select),
.lc-table-form :deep(.el-cascader),
.lc-table-form :deep(.el-date-editor),
.lc-table-form :deep(.el-textarea) {
  width: 100%;
}
${fieldHintStyle}
.el-form-item.is-vertical {
  display: flex;
  flex-direction: column;
  align-items: stretch;
}
.el-form-item.is-vertical .el-form-item__label {
  text-align: left;
  justify-content: flex-start;
  border-right: none;
  border-bottom: 1px solid #e4e7ed;
  width: 100% !important;
  max-width: 100% !important;
}
.el-form-item.is-vertical .el-form-item__content {
  width: 100%;
  max-width: 100%;
  margin-left: 0 !important;
}
.el-form-item.is-vertical :deep(.editor),
.el-form-item.is-vertical :deep(.ql-toolbar),
.el-form-item.is-vertical :deep(.ql-container),
.el-form-item.is-vertical :deep(.w-e-text-container),
.el-form-item.is-vertical :deep(.w-e-toolbar) {
  width: 100% !important;
  max-width: 100%;
  box-sizing: border-box;
}
.editor-content-view {
  padding: 10px 15px;
  min-height: 100px;
  width: 100%;
  box-sizing: border-box;
}
/* ===== 正文富文本增强（Quill 编辑器产物）：补齐编辑器内容类样式，使字号/对齐/缩进/字体/颜色/列表/代码块等格式在只读模式下正常呈现 ===== */
.editor-content-view :deep(a) {
  color: #2d5fa8;
  text-decoration: underline;
}
.editor-content-view :deep(blockquote) {
  border-left: 4px solid #ccc;
  margin: 5px 0;
  padding-left: 16px;
}
.editor-content-view :deep(pre) {
  margin: 5px 0;
  padding: 5px 10px;
  background-color: #23241f;
  color: #f8f8f2;
  border-radius: 3px;
  font-family: Monaco, Courier New, monospace;
  font-size: 13px;
  white-space: pre-wrap;
  overflow-x: auto;
}
.editor-content-view :deep(.ql-size-small) { font-size: 0.75em; }
.editor-content-view :deep(.ql-size-large) { font-size: 1.5em; }
.editor-content-view :deep(.ql-size-huge) { font-size: 2.5em; }
.editor-content-view :deep(.ql-font-serif) { font-family: Georgia, Times New Roman, serif; }
.editor-content-view :deep(.ql-font-monospace) { font-family: Monaco, Courier New, monospace; }
.editor-content-view :deep(.ql-font-songti) { font-family: "SimSun", "宋体", "Songti SC", serif; }
.editor-content-view :deep(.ql-font-fangsong) { font-family: "FangSong", "仿宋", "STFangsong", serif; }
.editor-content-view :deep(.ql-font-kaiti) { font-family: "KaiTi", "楷体", "STKaiti", serif; }
.editor-content-view :deep(.ql-font-heiti) { font-family: "SimHei", "黑体", "Heiti SC", sans-serif; }
.editor-content-view :deep(.ql-font-yahei) { font-family: "Microsoft YaHei", "微软雅黑", "PingFang SC", sans-serif; }
.editor-content-view :deep(.ql-align-center) { text-align: center; }
.editor-content-view :deep(.ql-align-right) { text-align: right; }
.editor-content-view :deep(.ql-align-justify) { text-align: justify; }
/* 列表（Quill 2：ol + li[data-list]，符号由 li 内 span.ql-ui 伪元素承载） */
.editor-content-view :deep(ol),
.editor-content-view :deep(ul) {
  padding-left: 1.5em;
}
.editor-content-view :deep(li[data-list]) {
  list-style-type: none;
  padding-left: 1.5em;
  position: relative;
  counter-reset: list-1 list-2 list-3 list-4 list-5 list-6 list-7 list-8 list-9;
}
.editor-content-view :deep(li[data-list] > .ql-ui)::before {
  display: inline-block;
  margin-left: -1.5em;
  margin-right: 0.3em;
  text-align: right;
  white-space: nowrap;
  width: 1.2em;
}
.editor-content-view :deep(li[data-list="bullet"] > .ql-ui)::before { content: '\\2022'; }
.editor-content-view :deep(li[data-list="checked"] > .ql-ui)::before { content: '\\2611'; }
.editor-content-view :deep(li[data-list="unchecked"] > .ql-ui)::before { content: '\\2610'; }
.editor-content-view :deep(li[data-list="ordered"]) { counter-increment: list-0; }
.editor-content-view :deep(li[data-list="ordered"] > .ql-ui)::before { content: counter(list-0, decimal) '. '; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-1) { counter-increment: list-1; counter-reset: list-2 list-3 list-4 list-5 list-6 list-7 list-8 list-9; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-1 > .ql-ui)::before { content: counter(list-1, lower-alpha) '. '; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-2) { counter-increment: list-2; counter-reset: list-3 list-4 list-5 list-6 list-7 list-8 list-9; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-2 > .ql-ui)::before { content: counter(list-2, lower-roman) '. '; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-3) { counter-increment: list-3; counter-reset: list-4 list-5 list-6 list-7 list-8 list-9; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-3 > .ql-ui)::before { content: counter(list-3, decimal) '. '; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-4) { counter-increment: list-4; counter-reset: list-5 list-6 list-7 list-8 list-9; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-4 > .ql-ui)::before { content: counter(list-4, lower-alpha) '. '; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-5) { counter-increment: list-5; counter-reset: list-6 list-7 list-8 list-9; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-5 > .ql-ui)::before { content: counter(list-5, lower-roman) '. '; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-6) { counter-increment: list-6; counter-reset: list-7 list-8 list-9; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-6 > .ql-ui)::before { content: counter(list-6, decimal) '. '; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-7) { counter-increment: list-7; counter-reset: list-8 list-9; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-7 > .ql-ui)::before { content: counter(list-7, lower-alpha) '. '; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-8) { counter-increment: list-8; counter-reset: list-9; }
.editor-content-view :deep(li[data-list="ordered"].ql-indent-8 > .ql-ui)::before { content: counter(list-8, lower-roman) '. '; }
/* 缩进（li 的 padding 规则须保持在 li[data-list] 基础规则之后，避免被基础 padding 覆盖） */
.editor-content-view :deep(.ql-indent-1) { padding-left: 3em; }
.editor-content-view :deep(.ql-indent-2) { padding-left: 6em; }
.editor-content-view :deep(.ql-indent-3) { padding-left: 9em; }
.editor-content-view :deep(.ql-indent-4) { padding-left: 12em; }
.editor-content-view :deep(.ql-indent-5) { padding-left: 15em; }
.editor-content-view :deep(.ql-indent-6) { padding-left: 18em; }
.editor-content-view :deep(.ql-indent-7) { padding-left: 21em; }
.editor-content-view :deep(.ql-indent-8) { padding-left: 24em; }
.editor-content-view :deep(li.ql-indent-1) { padding-left: 4.5em; }
.editor-content-view :deep(li.ql-indent-2) { padding-left: 7.5em; }
.editor-content-view :deep(li.ql-indent-3) { padding-left: 10.5em; }
.editor-content-view :deep(li.ql-indent-4) { padding-left: 13.5em; }
.editor-content-view :deep(li.ql-indent-5) { padding-left: 16.5em; }
.editor-content-view :deep(li.ql-indent-6) { padding-left: 19.5em; }
.editor-content-view :deep(li.ql-indent-7) { padding-left: 22.5em; }
.editor-content-view :deep(li.ql-indent-8) { padding-left: 25.5em; }
.editor-content-view :deep(.ql-color-white) { color: #fff; }
.editor-content-view :deep(.ql-color-red) { color: #e60000; }
.editor-content-view :deep(.ql-color-orange) { color: #f90; }
.editor-content-view :deep(.ql-color-yellow) { color: #ff0; }
.editor-content-view :deep(.ql-color-green) { color: #008a00; }
.editor-content-view :deep(.ql-color-blue) { color: #06c; }
.editor-content-view :deep(.ql-color-purple) { color: #93f; }
.editor-content-view :deep(.ql-bg-black) { background-color: #000; }
.editor-content-view :deep(.ql-bg-red) { background-color: #e60000; }
.editor-content-view :deep(.ql-bg-orange) { background-color: #f90; }
.editor-content-view :deep(.ql-bg-yellow) { background-color: #ff0; }
.editor-content-view :deep(.ql-bg-green) { background-color: #008a00; }
.editor-content-view :deep(.ql-bg-blue) { background-color: #06c; }
.editor-content-view :deep(.ql-bg-purple) { background-color: #93f; }
.editor-content-view :deep(.ql-video) { display: block; max-width: 100%; }
.editor-content-view :deep(.ql-video.ql-align-center) { margin: 0 auto; }
.editor-content-view :deep(.ql-video.ql-align-right) { margin: 0 0 0 auto; }
/* 代码块（Quill 2：div.ql-code-block-container 深色底） */
.editor-content-view :deep(.ql-code-block-container) {
  margin: 5px 0;
  padding: 5px 10px;
  background-color: #23241f;
  color: #f8f8f2;
  border-radius: 3px;
  font-family: Monaco, Courier New, monospace;
  white-space: pre-wrap;
  overflow-x: auto;
}

.form-footer-actions {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

/* 字段分组标题（说明字段） */
.lc-table-form :deep(.form-group-col) {
  padding: 0 !important;
}
.form-group-header {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 16px 12px 16px;
  background: linear-gradient(90deg, #eef3fb 0%, #f5f8fc 100%);
  position: relative;
  min-height: 48px;
  box-sizing: border-box;
}
.form-group-bar {
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 4px;
  background: #409eff;
}
.form-group-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: #409eff;
  flex-shrink: 0;
  margin-left: 4px;
}
.form-group-icon i {
  color: #fff;
  font-size: 14px;
}
.form-group-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  line-height: 1.5;
}
.lc-table-form > .form-group-header {
  border-bottom: 1px solid #e4e7ed;
}

/* 左右分组布局 */
.lc-form-layout {
  display: flex;
  min-height: 300px;
}
.lc-form-sidebar {
  width: 280px;
  min-width: 280px;
  background: #fff;
  border-right: 1px solid #e4e7ed;
  display: flex;
  flex-direction: column;
  overflow-y: auto;
}
.stage-nav {
  padding: 16px;
}
.stage-card {
  background: #f0f2f5;
  border-radius: 8px;
  padding: 12px 16px;
  margin-bottom: 8px;
  cursor: pointer;
  display: flex;
  justify-content: space-between;
  align-items: center;
  transition: all 0.3s;
}
.stage-card:hover {
  background: #e6f0ff;
}
.stage-card.active {
  background: linear-gradient(135deg, #d9534f, #c9302c);
  color: #fff;
}
.stage-card .card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
}
.stage-name {
  font-size: 14px;
  font-weight: 500;
}
.stage-card .badge {
  background: #e6a23c;
  color: #fff;
  border-radius: 10px;
  padding: 2px 8px;
  font-size: 12px;
}
.lc-form-content {
  flex: 1;
  padding: 16px 20px;
}

/* 左侧导航树面板 */
.left-nav-panel {
  padding: 16px;
}
.nav-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 16px;
  display: flex;
  align-items: center;
  gap: 8px;
}
.nav-title i {
  font-size: 16px;
  color: #409eff;
}

/* 阶段节点（卡片式，样式对齐通用工作台的分组标题） */
.phase-node {
  margin-bottom: 8px;
}
.phase-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  min-height: 44px;
  padding: 0 14px;
  margin: 4px 0;
  border-radius: 8px;
  background: #f0f5ff;
  border: 1px solid #d6e4ff;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.06);
  cursor: pointer;
  transition: all 0.2s;
}
.phase-header:hover {
  background: #dbeafe;
  border-color: #409eff;
}
.phase-node.active .phase-header {
  background: #dbeafe;
  border-color: #409eff;
}
.phase-node.active .phase-name {
  color: #409eff;
}
.phase-left {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: 1;
  min-width: 0;
}
.phase-icon {
  font-size: 16px;
}
.phase-name {
  font-size: 14px;
  font-weight: 600;
  color: #606266;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.phase-tag {
  margin-left: 4px;
}
.expand-icon {
  font-size: 12px;
  color: #909399;
  transition: transform 0.3s;
}
.expand-icon.expanded {
  transform: rotate(90deg);
}

/* 步骤列表（卡片式，样式对齐通用工作台的 wb-nav-item） */
.step-list {
  padding: 4px 0 4px 4px;
}
.step-node {
  display: flex;
  justify-content: space-between;
  align-items: center;
  min-height: 44px;
  padding: 0 14px;
  margin: 4px 6px;
  border-radius: 8px;
  cursor: pointer;
  color: #606266;
  background: #fff;
  border: 1px solid #ebeef5;
  overflow: hidden;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.04);
  transition: all 0.2s;
}
.step-node:hover {
  background: #eef4ff;
  border-color: #409eff;
}
.step-node.active {
  background: #dbeafe;
  border-color: #409eff;
  font-weight: 600;
  box-shadow: 0 0 0 2px rgba(64, 158, 255, 0.25);
}
.step-left {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: 1;
  min-width: 0;
}
.step-icon {
  font-size: 14px;
  color: #606266;
}
.step-name {
  font-size: 13px;
  color: #606266;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>`;
}

/**
 * @param {object} table 模型元数据
 * @param {Array} columns 字段元数据
 * @param {object} [options] 可选生成选项
 * @param {Array} [options.categoryGroups] 通用工作台分类配置（categoryMeta），用于子模块页签超过 6 个时的卡片分组
 */
export function buildSfcTemplate(table, columns, options) {
  const isFlow = table.isWorkflowEnabled === '1';
  const needsViewLayout = isFlow;
  const hasFieldHint = columns.some(col => col.columnCategory === 'business' && col.componentType !== 'remark' && hasFieldHintConfig(col));
  return [
    genTemplate(table, columns, isFlow, options),
    genScript(table, columns, isFlow, options),
    genStyle(needsViewLayout, hasFieldHint)
  ].join('\n\n');
}
