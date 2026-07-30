import { ref, reactive, computed, nextTick } from 'vue';
import { ElMessageBox } from 'element-plus';
import { getToken } from '@/utils/auth';
import { listDataService } from '@/api/lowCode/dataService';
import {
  validatePageVue,
  fetchOptimizeResult,
  fetchOptimizeDraftDiffs,
  acceptOptimizeDrafts,
  rejectOptimizeDrafts,
  cancelPageOptimizeRequest
} from '@/api/ai/pageOptimize';
import {
  collectOptimizeComponents,
  buildOptimizeInsertText,
  countLineChanges
} from './useBlockTags';
import {
  fetchPageDataServices,
  detectDataServiceChanges,
  mapDraftDiffsToChanges,
  shouldEnterOptimizeReview,
  cloneDataServiceList,
  executeDataServiceRollback,
  buildRollbackItems
} from './useDataServiceOptimize';

/** 页面优化：暂存区、侧栏状态、SSE 提交与 Accept/Reject 闭环 */
export function usePageOptimize({
  form,
  proxy,
  onSave,
  extractLcListSlotInfo,
  onTestDataService
}) {
  const drawerOpen = ref(false);
  const requirementInputRef = ref(null);
  const editorReadOnly = ref(false);

  const optimizeDialog = reactive({
    submitting: false,
    requirement: '',
    errorContext: '',
    insertTab: 'blocks',
    selectedKey: '',
    /** 本轮已点选插入的主要区块 key（可多个，跨结构改动） */
    selectedKeys: [],
    selectedServiceKey: '',
    components: [],
    dataServiceLoading: false,
    dataServices: []
  });

  const optimizeStaging = reactive({
    active: false,
    phase: 'idle',
    sessionId: '',
    /** 本轮变更批次；submit 生成，重试沿用，Accept/Reject 后清空 */
    batchId: '',
    sessionBackupVueSource: '',
    sessionBackupDataServices: [],
    roundBackupDataServices: [],
    sessionRound: 0,
    lastRequirement: '',
    maxRounds: 3,
    backupVueSource: '',
    newVueSource: '',
    dataServiceChanges: [],
    diffChangeCount: 0,
    currentRoundRequirement: '',
    /** 本轮 SSE 是否写入了数据服务草稿（Accept 前不在正式表） */
    hasDraftPending: false
  });

  const progressLogs = ref([]);
  const progressStatus = ref('');
  const progressPercent = ref(0);

  /** @type {AbortController|null} */
  let optimizeAbortController = null;
  /** @type {ReadableStreamDefaultReader|null} */
  let optimizeStreamReader = null;
  /** 用户主动取消本轮优化 */
  let optimizeUserCancelled = false;

  const sqlDiffOpen = ref(false);
  const sqlDiffChange = ref(null);
  const rollbackDialogOpen = ref(false);
  const rollbackDialogItems = ref([]);

  const compileCheck = reactive({
    status: 'idle',
    error: ''
  });
  const optimizeHistory = ref([]);
  const historyDiffViewing = ref(false);

  /** 本轮 Patch 应用状态看板（由结构化 SSE 驱动，不解析中文文案） */
  const patchApplyBoard = reactive({
    visible: false,
    mode: '',
    total: 0,
    successCount: 0,
    failCount: 0,
    parseError: '',
    patches: [],
    /** pending=已应用到候选待门禁；ready=门禁通过；rejected=门禁/流程拒绝（不改动逐 Patch 成败） */
    candidateStatus: '',
    /** 门禁/流程拒绝的具体原因（给业务用户看，不依赖进度区是否仍可见） */
    rejectReason: ''
  });

  const diffCallbacks = {
    enterDiff: null,
    exitDiff: null
  };

  let rollbackBackupServices = [];
  let rollbackOnComplete = null;

  const canContinueOptimize = computed(() => optimizeStaging.sessionRound < optimizeStaging.maxRounds);
  const isSessionActive = computed(() => optimizeStaging.sessionRound > 0 || optimizeStaging.active);
  const showSessionActions = computed(() => optimizeStaging.sessionRound > 0 && optimizeStaging.phase === 'idle');
  const dataServiceChangeCount = computed(() => optimizeStaging.dataServiceChanges.length);
  const diffBarSummary = computed(() => {
    const codePart = `${optimizeStaging.diffChangeCount} 处页面代码变更`;
    const dsCount = dataServiceChangeCount.value;
    if (dsCount > 0) {
      return `${codePart}，${dsCount} 个数据服务改动`;
    }
    return codePart;
  });

  function registerDiffCallbacks({ enterDiff, exitDiff }) {
    diffCallbacks.enterDiff = enterDiff;
    diffCallbacks.exitDiff = exitDiff;
  }

  function setEditorReadOnly(readonly) {
    editorReadOnly.value = readonly;
  }

  function addProgressLog(text, type = 'info') {
    const time = new Date().toLocaleTimeString();
    progressLogs.value.push({ time, text, type });
    nextTick(() => {
      const el = document.querySelector('.optimize-progress-logs');
      if (el) {
        el.scrollTop = el.scrollHeight;
      }
    });
  }

  function resetProgress() {
    progressLogs.value = [];
    progressStatus.value = '';
    progressPercent.value = 0;
  }

  function clearPatchApplyBoard() {
    patchApplyBoard.visible = false;
    patchApplyBoard.mode = '';
    patchApplyBoard.total = 0;
    patchApplyBoard.successCount = 0;
    patchApplyBoard.failCount = 0;
    patchApplyBoard.parseError = '';
    patchApplyBoard.patches = [];
    patchApplyBoard.candidateStatus = '';
    patchApplyBoard.rejectReason = '';
  }

  function applyPatchStatusPayload(payload) {
    if (!payload || typeof payload !== 'object') {
      return;
    }
    patchApplyBoard.mode = payload.mode || 'patch';
    patchApplyBoard.total = Number(payload.total) || 0;
    patchApplyBoard.successCount = Number(payload.successCount) || 0;
    patchApplyBoard.failCount = Number(payload.failCount) || 0;
    patchApplyBoard.parseError = payload.parseError || '';
    patchApplyBoard.patches = Array.isArray(payload.patches) ? payload.patches : [];
    patchApplyBoard.candidateStatus = 'pending';
    patchApplyBoard.rejectReason = '';
    patchApplyBoard.visible = true;
  }

  function setCandidateStatusFromFinalEvent(type, reason) {
    if (!patchApplyBoard.visible) {
      return;
    }
    if (type === 'success') {
      patchApplyBoard.candidateStatus = 'ready';
      patchApplyBoard.rejectReason = '';
    } else if (type === 'error') {
      patchApplyBoard.candidateStatus = 'rejected';
      const text = (reason || progressStatus.value || '').trim();
      if (text) {
        patchApplyBoard.rejectReason = text;
      }
    }
  }

  const fullPageBoardHint = computed(() => {
    switch (patchApplyBoard.candidateStatus) {
      case 'pending':
        return '候选整页替换，等待门禁…';
      case 'ready':
        return '整页候选已通过门禁并进入暂存，不展示逐 Patch 列表';
      case 'rejected':
        return '整页候选未通过（未回填编辑器），不展示逐 Patch 列表';
      default:
        return '本轮为整页替换模式，不展示逐 Patch 列表';
    }
  });

  /** 补丁已应用后、最终结果未到：优先展示进度文案，避免误以为卡在 TDZ */
  const pendingGateHint = computed(() => {
    const status = (progressStatus.value || '').trim();
    if (!status) {
      return '补丁已应用，正在做语法与数据服务检查，请稍候…';
    }
    // 终态文案不应再套「正在检查」
    if (status.includes('未完成') || status.includes('失败') || status.includes('无变化')) {
      return status;
    }
    return `补丁已应用，正在检查：${status}`;
  });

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

  async function refreshDataServiceChanges() {
    if (!optimizeStaging.sessionId || !optimizeStaging.batchId || !form.value?.id) {
      optimizeStaging.dataServiceChanges = [];
      return;
    }
    try {
      const res = await fetchOptimizeDraftDiffs({
        sessionId: optimizeStaging.sessionId,
        templateId: String(form.value.id),
        batchId: optimizeStaging.batchId
      });
      const diffs = res.data?.diffs || [];
      optimizeStaging.dataServiceChanges = mapDraftDiffsToChanges(diffs);
      optimizeStaging.hasDraftPending = optimizeStaging.dataServiceChanges.length > 0;
      if (optimizeStaging.dataServiceChanges.length > 0) {
        const codes = optimizeStaging.dataServiceChanges
          .map(item => item.serviceCode || item.code)
          .filter(Boolean);
        addProgressLog(
          `检测到 ${optimizeStaging.dataServiceChanges.length} 个数据服务草稿变更（${codes.join('、')}），仅草稿，确认后生效；可在侧栏查看 SQL Diff。`,
          'info'
        );
      }
    } catch (e) {
      console.warn('拉取数据服务草稿 Diff 失败:', e);
      optimizeStaging.dataServiceChanges = [];
    }
  }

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
    const vueSource = form.value.vueSource || '';
    const getLcDataReg = /\bgetLcData\s*\(\s*['"](api_[a-zA-Z0-9_]+)['"]/g;
    while ((match = getLcDataReg.exec(vueSource)) !== null) {
      codes.add(match[1]);
    }
    const serviceMap = new Map(optimizeDialog.dataServices.map(service => [service.code, service]));
    return [...codes].map(code => ({
      code,
      name: serviceMap.get(code)?.name || code
    }));
  }

  function collectBlocksForCurrentPage() {
    optimizeDialog.components = collectOptimizeComponents(form.value.vueSource || '');
  }

  function handlePageOptimize() {
    drawerOpen.value = true;

    if (optimizeStaging.sessionRound === 0 && optimizeStaging.phase === 'idle') {
      optimizeDialog.requirement = '';
      optimizeDialog.errorContext = '';
      optimizeDialog.insertTab = 'blocks';
      optimizeDialog.selectedKey = '';
      optimizeDialog.selectedKeys = [];
      optimizeDialog.selectedServiceKey = '';
      collectBlocksForCurrentPage();
      loadOptimizeDataServices();
    }
  }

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

  /** 将文本插入需求框光标处（模块字段描述等短文本） */
  function insertTextAtCursor(insertText) {
    if (!insertText) return;
    const inputEl = requirementInputRef.value?.$el?.querySelector('textarea');
    if (!inputEl || typeof inputEl.selectionStart !== 'number') {
      optimizeDialog.requirement = (optimizeDialog.requirement || '') + insertText;
      return;
    }
    const startPos = inputEl.selectionStart;
    const endPos = inputEl.selectionEnd;
    const text = optimizeDialog.requirement || '';
    optimizeDialog.requirement = text.slice(0, startPos) + insertText + text.slice(endPos);
    nextTick(() => {
      inputEl.focus();
      const newPos = startPos + insertText.length;
      inputEl.setSelectionRange(newPos, newPos);
    });
  }

  function handleOptimizeFieldInsert(insertText) {
    insertTextAtCursor(insertText);
  }

  function handleOptimizeDataServiceClick(service) {
    optimizeDialog.selectedServiceKey = service.key;
    insertCodeToRequirement(`数据服务[${service.code}] `);
  }

  function handleOptimizeComponentClick(comp) {
    optimizeDialog.selectedKey = comp.key;
    if (!optimizeDialog.selectedKeys.includes(comp.key)) {
      optimizeDialog.selectedKeys.push(comp.key);
    }
    insertCodeToRequirement(buildOptimizeInsertText(form.value.vueSource || '', comp));
  }

  async function prepareRoundBackup() {
    const currentSource = form.value.vueSource || '';
    if (optimizeStaging.sessionRound === 0 && !optimizeStaging.sessionBackupVueSource) {
      optimizeStaging.sessionBackupVueSource = currentSource;
    }
    if (!optimizeStaging.sessionId) {
      optimizeStaging.sessionId = createOptimizeSessionId();
    }
    // 本轮重试沿用 batchId；Accept/Reject 后已清空，下轮新建
    if (!optimizeStaging.batchId) {
      optimizeStaging.batchId = createOptimizeSessionId();
    }
    optimizeStaging.backupVueSource = currentSource;
    optimizeStaging.currentRoundRequirement = optimizeDialog.requirement || '';
    optimizeStaging.active = true;
    optimizeStaging.dataServiceChanges = [];
    optimizeStaging.hasDraftPending = false;

    try {
      const services = await fetchPageDataServices(form.value.id);
      const cloned = cloneDataServiceList(services);
      optimizeStaging.roundBackupDataServices = cloned;
      if (optimizeStaging.sessionRound === 0 && optimizeStaging.sessionBackupDataServices.length === 0) {
        optimizeStaging.sessionBackupDataServices = cloneDataServiceList(cloned);
      }
    } catch (e) {
      console.error('数据服务快照失败:', e);
      optimizeStaging.roundBackupDataServices = [];
      if (optimizeStaging.sessionRound === 0) {
        optimizeStaging.sessionBackupDataServices = [];
      }
    }
  }

  function createOptimizeSessionId() {
    if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
      return crypto.randomUUID().replace(/-/g, '');
    }
    return `${Date.now()}${Math.random().toString(16).slice(2, 10)}`;
  }

  /**
   * @param {{ rejectAllPending?: boolean }} [opts]
   * rejectAllPending=true：结束会话/整单回滚，拒绝 session 下全部 pending；
   * 否则仅拒绝当前 batchId。
   */
  async function discardOptimizeDraftsQuietly(opts = {}) {
    if (!optimizeStaging.sessionId || !form.value?.id) {
      return;
    }
    const rejectAllPending = !!opts.rejectAllPending;
    if (!rejectAllPending && !optimizeStaging.batchId) {
      return;
    }
    try {
      const body = {
        sessionId: optimizeStaging.sessionId,
        templateId: String(form.value.id)
      };
      if (rejectAllPending) {
        body.rejectAllPending = true;
      } else {
        body.batchId = optimizeStaging.batchId;
      }
      await rejectOptimizeDrafts(body);
    } catch (e) {
      console.warn('拒绝数据服务草稿失败:', e);
    }
  }

  function buildFinalRequirement() {
    const currentRequirement = (optimizeDialog.requirement || '').trim();
    const contextPrefix = optimizeStaging.lastRequirement
      ? `<上一轮修改需求>${optimizeStaging.lastRequirement}</上一轮修改需求>\n\n`
      : '';
    return contextPrefix + currentRequirement;
  }

  function openRollbackDialog(changes, backupServices, onComplete) {
    if (!changes.length) {
      onComplete?.([]);
      return;
    }
    rollbackDialogItems.value = buildRollbackItems(changes);
    rollbackBackupServices = backupServices;
    rollbackOnComplete = onComplete;
    rollbackDialogOpen.value = true;
  }

  async function handleRollbackConfirm(confirmed) {
    const failures = await executeDataServiceRollback(confirmed, rollbackBackupServices);
    if (failures.length) {
      proxy.$modal.msgWarning(
        `以下数据服务回滚失败（可能存在其他页面引用），请手动处理：${failures.join('、')}`
      );
    } else if (confirmed.length) {
      proxy.$modal.msgSuccess('数据服务已回滚');
    }
    const done = rollbackOnComplete;
    rollbackOnComplete = null;
    await loadOptimizeDataServices();
    done?.(confirmed);
  }

  function openSqlDiff(change) {
    sqlDiffChange.value = change;
    sqlDiffOpen.value = true;
  }

  function handleTestDataServiceChange(change) {
    if (!change) {
      return;
    }
    if (change.action === 'add') {
      proxy.$modal.msgWarning('草稿未入库，无法对正式表测试');
      return;
    }
    // modify：只能测正式表当前 SQL，不是草稿 SQL
    const formal = (optimizeDialog.dataServices || []).find(s => s.code === change.code);
    if (!formal?.id) {
      proxy.$modal.msgWarning('未找到正式表数据服务，无法测试（请确认服务已存在）');
      return;
    }
    if (onTestDataService) {
      onTestDataService({
        id: formal.id,
        code: formal.code || change.code,
        name: formal.name || change.name
      });
    }
  }

  async function runCompileCheck(vueSource) {
    compileCheck.status = 'checking';
    compileCheck.error = '';
    try {
      const res = await validatePageVue({ vueSource });
      if (res.data?.valid === false) {
        compileCheck.status = 'fail';
        compileCheck.error = res.data.compileError || res.msg || '语法校验失败';
      } else {
        compileCheck.status = 'pass';
      }
    } catch (e) {
      compileCheck.status = 'unavailable';
      compileCheck.error = e.message || '编译校验服务不可用';
    }
  }

  function sendErrorToFix() {
    const err = compileCheck.error || '';
    optimizeDialog.errorContext = err;
    if (!optimizeDialog.requirement || !optimizeDialog.requirement.trim()) {
      optimizeDialog.requirement = '请修复以下编译错误，保持原有业务逻辑不变：';
    }
    optimizeDialog.insertTab = 'blocks';
    drawerOpen.value = true;
    compileCheck.status = 'idle';
    nextTick(() => {
      requirementInputRef.value?.$el?.querySelector('textarea')?.focus();
    });
  }

  async function sendErrorAndResubmit() {
    sendErrorToFix();
    await nextTick();
    if (optimizeDialog.requirement?.trim()) {
      await submitPageOptimize();
    }
  }

  async function viewHistoryDiff(entry) {
    if (!entry?.beforeVue || !entry?.afterVue) {
      return;
    }
    historyDiffViewing.value = true;
    setEditorReadOnly(true);
    if (diffCallbacks.enterDiff) {
      await diffCallbacks.enterDiff(entry.beforeVue, entry.afterVue);
    }
  }

  function exitHistoryDiff() {
    historyDiffViewing.value = false;
    setEditorReadOnly(false);
    if (diffCallbacks.exitDiff) {
      diffCallbacks.exitDiff();
    }
  }

  async function rollbackToHistory(entry) {
    if (!entry?.afterVue) {
      return;
    }
    try {
      await ElMessageBox.confirm(
        `将页面代码恢复至第 ${entry.round} 轮采纳后的版本，是否继续？`,
        '回滚历史版本',
        { type: 'warning', confirmButtonText: '确认恢复', cancelButtonText: '取消' }
      );
    } catch (e) {
      return;
    }
    exitHistoryDiff();
    form.value.vueSource = entry.afterVue;
    await onSave();
    const idx = optimizeHistory.value.findIndex(h => h.id === entry.id);
    if (idx >= 0) {
      optimizeHistory.value = optimizeHistory.value.slice(0, idx + 1);
    }
    optimizeStaging.sessionRound = entry.round;
    optimizeStaging.lastRequirement = entry.requirement || '';
    compileCheck.status = 'idle';
    compileCheck.error = '';
    drawerOpen.value = true;
    proxy.$modal.msgSuccess(`已恢复至第 ${entry.round} 轮优化结果`);
  }

  async function resetAfterCancel() {
    if (optimizeStaging.phase !== 'running') {
      return;
    }
    addProgressLog('已取消优化', 'warning');
    progressStatus.value = '已取消';
    progressPercent.value = 0;
    setCandidateStatusFromFinalEvent('error', '优化已取消');
    optimizeStaging.phase = 'idle';
    optimizeDialog.submitting = false;
    setEditorReadOnly(false);
    if (diffCallbacks.exitDiff) {
      diffCallbacks.exitDiff();
    }
    await discardOptimizeDraftsQuietly();
    optimizeStaging.hasDraftPending = false;
    optimizeStaging.batchId = '';
    proxy.$modal.msgWarning('已取消本轮优化');
  }

  async function cancelPageOptimize() {
    if (optimizeStaging.phase !== 'running') {
      return;
    }
    optimizeUserCancelled = true;
    if (form.value?.id) {
      await cancelPageOptimizeRequest({
        templateId: String(form.value.id),
        modelId: form.value.modelId || '',
        pageCategory: form.value.pageCategory || '',
        sessionId: optimizeStaging.sessionId || '',
        batchId: optimizeStaging.batchId || ''
      });
    }
    optimizeAbortController?.abort();
    optimizeStreamReader?.cancel().catch(() => {});
  }

  async function submitPageOptimize() {
    if (!optimizeDialog.requirement || !optimizeDialog.requirement.trim()) {
      proxy.$modal.msgWarning('请输入修改需求');
      return;
    }
    if (optimizeStaging.sessionRound >= optimizeStaging.maxRounds) {
      proxy.$modal.msgWarning('已连续优化 3 轮，请先结束当前对话，再开启新优化');
      return;
    }

    optimizeDialog.submitting = true;
    compileCheck.status = 'idle';
    compileCheck.error = '';
    clearPatchApplyBoard();
    exitHistoryDiff();
    await prepareRoundBackup();
    optimizeStaging.phase = 'running';
    resetProgress();
    setEditorReadOnly(true);
    optimizeUserCancelled = false;
    optimizeAbortController = new AbortController();
    optimizeStreamReader = null;
    addProgressLog('已收集优化修改需求，正在准备页面元数据...', 'info');

    const selectedDataServices = getMentionedOptimizeDataServices();
    if (selectedDataServices.length > 0) {
      addProgressLog(
        `已识别本页/需求中的数据服务 ${selectedDataServices.length} 个: ${selectedDataServices.map(s => s.code).join('、')}`,
        'info'
      );
    }

    const code = form.value.vueSource || '';
    const compNames = optimizeDialog.components.map(c => c.tagName);
    const finalRequirement = buildFinalRequirement();

    try {
      const response = await fetch(import.meta.env.VITE_APP_BASE_API + '/ai/page/optimize', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          Accept: 'text/event-stream',
          Authorization: 'Bearer ' + getToken()
        },
        body: JSON.stringify({
          templateId: form.value.id,
          modelId: form.value.modelId || '',
          pageCategory: form.value.pageCategory || '',
          requirement: finalRequirement,
          errorContext: optimizeDialog.errorContext || '',
          customComponents: compNames,
          lcListSlotInfo: extractLcListSlotInfo(code),
          vueSource: form.value.vueSource || '',
          selectedDataServices,
          sessionId: optimizeStaging.sessionId,
          batchId: optimizeStaging.batchId
        }),
        signal: optimizeAbortController.signal
      });

      if (!response.ok) {
        throw new Error(`HTTP 异常: ${response.status}`);
      }

      const reader = response.body.getReader();
      optimizeStreamReader = reader;
      const decoder = new TextDecoder('utf-8');
      let buffer = '';

      while (true) {
        if (optimizeUserCancelled) {
          break;
        }
        const { value, done } = await reader.read();
        let linesToProcess;
        if (done) {
          // 连接结束时刷掉无换行结尾的最后一帧，避免丢失 success/error
          linesToProcess = buffer.trim() ? [buffer] : [];
          buffer = '';
        } else {
          buffer += decoder.decode(value, { stream: true });
          const lines = buffer.split('\n');
          buffer = lines.pop();
          linesToProcess = lines;
        }

        for (const line of linesToProcess) {
          const trimmed = line.trim();
          if (!trimmed.startsWith('data:')) {
            continue;
          }
          const jsonStr = trimmed.substring(5).trim();
          try {
            const data = JSON.parse(jsonStr);
            const { type, message, payload } = data;
            if (type === 'patch_apply_status') {
              applyPatchStatusPayload(payload);
              if (payload?.mode === 'full_page') {
                addProgressLog('本轮为整页替换（不展示逐 Patch 列表）', 'info');
              } else if (payload?.parseError) {
                addProgressLog(`补丁解析失败: ${payload.parseError}`, 'warning');
              } else {
                addProgressLog(
                  `补丁状态: 共 ${payload?.total || 0} 项，成功 ${payload?.successCount || 0}，失败 ${payload?.failCount || 0}`,
                  'info'
                );
              }
            } else if (type === 'progress') {
              progressStatus.value = message;
              if (typeof message === 'string' && message.includes('草稿校验失败')) {
                addProgressLog(message, 'error');
              } else {
                addProgressLog(message, 'info');
              }
              if (typeof message === 'string' && message.includes('已写入草稿')) {
                optimizeStaging.hasDraftPending = true;
              }
              if (message.includes('正在收集')) progressPercent.value = 30;
              else if (message.includes('正在调用')) progressPercent.value = 60;
              else if (message.includes('校验语法') || message.includes('规范化') || message.includes('声明顺序')) progressPercent.value = 80;
              else if (message.includes('请稍候') || message.includes('AI 修复') || message.includes('自动补齐')) progressPercent.value = 85;
            } else if (type === 'ping') {
              // 心跳：仅刷新状态文案，不刷进度日志，避免长 LLM 期间刷屏
              if (typeof message === 'string' && message) {
                progressStatus.value = message;
              }
            } else if (type === 'error') {
              if (message === '优化已取消' || optimizeUserCancelled) {
                await resetAfterCancel();
                continue;
              }
              setCandidateStatusFromFinalEvent('error', message);
              progressStatus.value = '代码优化失败';
              progressPercent.value = 0;
              addProgressLog(message, 'error');
              optimizeStaging.phase = 'idle';
              optimizeDialog.submitting = false;
              setEditorReadOnly(false);
              if (diffCallbacks.exitDiff) {
                diffCallbacks.exitDiff();
              }
            } else if (type === 'success') {
              if (optimizeUserCancelled) {
                continue;
              }
              setCandidateStatusFromFinalEvent('success');
              progressPercent.value = 100;
              if (payload?.sessionId) {
                optimizeStaging.sessionId = payload.sessionId;
              }
              if (payload?.batchId) {
                optimizeStaging.batchId = payload.batchId;
              }
              let cleanedCode = '';
              if (payload?.resultId) {
                addProgressLog('正在拉取优化结果...', 'info');
                try {
                  const res = await fetchOptimizeResult(payload.resultId);
                  cleanedCode = (res.data?.vueSource || '').replace(/```vue\n?|```\n?/g, '').trim();
                } catch (fetchErr) {
                  const fetchMsg = `拉取优化结果失败: ${fetchErr.message || fetchErr}`;
                  setCandidateStatusFromFinalEvent('error', fetchMsg);
                  progressStatus.value = '优化结果拉取失败';
                  addProgressLog(fetchMsg, 'error');
                  optimizeStaging.phase = 'idle';
                  setEditorReadOnly(false);
                  if (diffCallbacks.exitDiff) {
                    diffCallbacks.exitDiff();
                  }
                  continue;
                }
              } else {
                cleanedCode = message.replace(/```vue\n?|```\n?/g, '').trim();
              }
              if (!cleanedCode) {
                const emptyMsg = '未获取到有效的优化源码，请重试。';
                setCandidateStatusFromFinalEvent('error', emptyMsg);
                progressStatus.value = '优化结果为空';
                addProgressLog(emptyMsg, 'error');
                optimizeStaging.phase = 'idle';
                setEditorReadOnly(false);
                if (diffCallbacks.exitDiff) {
                  diffCallbacks.exitDiff();
                }
                continue;
              }
              if (cleanedCode === optimizeStaging.backupVueSource) {
                await refreshDataServiceChanges();
                if (shouldEnterOptimizeReview({
                  vueChanged: false,
                  draftChangeCount: optimizeStaging.dataServiceChanges.length
                })) {
                  // 仅数据服务草稿变更：仍进入审阅，Accept 联合事务可保存原样 Vue
                  setCandidateStatusFromFinalEvent('success');
                  progressStatus.value = '页面源码无变化，请审阅数据服务草稿';
                  addProgressLog(
                    '页面源码未变，但检测到数据服务草稿变更，请在侧栏审阅后采纳或放弃。',
                    'success'
                  );
                  optimizeStaging.newVueSource = cleanedCode;
                  optimizeStaging.diffChangeCount = 0;
                  optimizeStaging.phase = 'diffReview';
                  setEditorReadOnly(true);
                } else {
                  const noChangeMsg =
                    'AI 返回结果与当前源码相同，页面未发生实际修改。请检查需求描述是否明确，或点击区块标签插入精确代码片段后重试。';
                  setCandidateStatusFromFinalEvent('error', noChangeMsg);
                  progressStatus.value = '优化完成但源码无变化';
                  addProgressLog(noChangeMsg, 'error');
                  optimizeStaging.phase = 'idle';
                  setEditorReadOnly(false);
                }
              } else {
                progressStatus.value = 'AI 优化完成，请审阅 Diff 对比';
                addProgressLog('AI 已生成优化结果，请在编辑器中审阅变更。', 'success');
                optimizeStaging.newVueSource = cleanedCode;
                optimizeStaging.diffChangeCount = countLineChanges(
                  optimizeStaging.backupVueSource,
                  cleanedCode
                );
                await refreshDataServiceChanges();
                optimizeStaging.phase = 'diffReview';
                if (diffCallbacks.enterDiff) {
                  await diffCallbacks.enterDiff(optimizeStaging.backupVueSource, cleanedCode);
                }
              }
            } else if (type === 'warning') {
              addProgressLog(message, 'warning');
            }
          } catch (e) {
            console.error('解析 SSE 数据段失败:', e);
          }
        }
        if (done) {
          break;
        }
      }

      if (optimizeUserCancelled && optimizeStaging.phase === 'running') {
        await resetAfterCancel();
      } else if (optimizeStaging.phase === 'running') {
        const lastLog = [...progressLogs.value].reverse().find(l => l && l.text);
        const lastMsg = lastLog?.text || '';
        const incompleteMsg = lastMsg.includes('自动补齐') || lastMsg.includes('数据服务')
          ? '连接在补齐数据服务时中断。若日志里有「草稿校验失败 / Unknown column」，请按白名单修正列名后重试；否则请重试一次。'
          : '连接已结束但未收到最终结果，可能因网络中断、编译校验超时或结果推送失败。请重试。';
        setCandidateStatusFromFinalEvent('error', incompleteMsg);
        progressStatus.value = '优化未完成';
        addProgressLog(incompleteMsg, 'error');
        optimizeStaging.phase = 'idle';
        setEditorReadOnly(false);
        if (diffCallbacks.exitDiff) {
          diffCallbacks.exitDiff();
        }
      }
    } catch (err) {
      if (optimizeUserCancelled || err?.name === 'AbortError') {
        if (optimizeStaging.phase === 'running') {
          await resetAfterCancel();
        }
      } else {
        const connMsg = `连接 AI 发生异常: ${err.message}`;
        addProgressLog(connMsg, 'error');
        setCandidateStatusFromFinalEvent('error', connMsg);
        progressStatus.value = '优化失败';
        optimizeStaging.phase = 'idle';
        setEditorReadOnly(false);
        if (diffCallbacks.exitDiff) {
          diffCallbacks.exitDiff();
        }
      }
    } finally {
      optimizeDialog.submitting = false;
      optimizeStreamReader = null;
      optimizeAbortController = null;
      optimizeUserCancelled = false;
    }
  }

  async function acceptOptimizeChanges() {
    if (!optimizeStaging.newVueSource) {
      return;
    }
    if (!optimizeStaging.sessionId || !optimizeStaging.batchId || !form.value?.id) {
      proxy.$modal.msgError('缺少 sessionId/batchId 或页面 ID，无法采纳');
      return;
    }

    const dsVersions = optimizeStaging.dataServiceChanges
      .map(c => (c.versionNo != null ? `v${c.versionNo}` : null))
      .filter(Boolean);
    const historyEntry = {
      id: `${Date.now()}-${optimizeStaging.sessionRound + 1}`,
      round: optimizeStaging.sessionRound + 1,
      requirement: optimizeStaging.currentRoundRequirement,
      beforeVue: optimizeStaging.backupVueSource,
      afterVue: optimizeStaging.newVueSource,
      acceptedAt: new Date().toLocaleString(),
      batchId: optimizeStaging.batchId,
      dsChangeCount: optimizeStaging.dataServiceChanges.length,
      dsVersionSummary: dsVersions.length ? dsVersions.join('、') : ''
    };

    try {
      await acceptOptimizeDrafts({
        sessionId: optimizeStaging.sessionId,
        templateId: String(form.value.id),
        batchId: optimizeStaging.batchId,
        vueSource: optimizeStaging.newVueSource
      });
      optimizeStaging.hasDraftPending = false;
      optimizeStaging.batchId = '';
    } catch (e) {
      console.error('采纳优化失败:', e);
      proxy.$modal.msgError(`采纳失败: ${e.message || e}`);
      return;
    }

    form.value.vueSource = optimizeStaging.newVueSource;
    if (diffCallbacks.exitDiff) {
      diffCallbacks.exitDiff();
    }
    setEditorReadOnly(false);

    optimizeHistory.value.push(historyEntry);
    optimizeStaging.lastRequirement = optimizeStaging.currentRoundRequirement;
    optimizeStaging.sessionRound += 1;
    optimizeStaging.backupVueSource = '';
    optimizeStaging.newVueSource = '';
    optimizeStaging.diffChangeCount = 0;
    optimizeStaging.dataServiceChanges = [];
    optimizeStaging.roundBackupDataServices = [];
    optimizeStaging.phase = 'idle';
    optimizeDialog.requirement = '';
    clearPatchApplyBoard();
    drawerOpen.value = true;
    optimizeDialog.insertTab = optimizeHistory.value.length > 0 ? 'history' : 'blocks';
    proxy.$modal.msgSuccess('修改已采纳并保存');
    await runCompileCheck(form.value.vueSource);
  }

  async function rejectOptimizeChanges() {
    if (optimizeStaging.backupVueSource) {
      form.value.vueSource = optimizeStaging.backupVueSource;
    }
    if (diffCallbacks.exitDiff) {
      diffCallbacks.exitDiff();
    }
    setEditorReadOnly(false);

    const usedDraftApi = !!(optimizeStaging.sessionId && optimizeStaging.batchId);
    if (usedDraftApi) {
      await discardOptimizeDraftsQuietly();
      optimizeStaging.hasDraftPending = false;
      optimizeStaging.batchId = '';
    }

    const changes = [...optimizeStaging.dataServiceChanges];
    const roundBackup = cloneDataServiceList(optimizeStaging.roundBackupDataServices);

    optimizeStaging.newVueSource = '';
    optimizeStaging.diffChangeCount = 0;
    optimizeStaging.dataServiceChanges = [];
    optimizeStaging.phase = 'idle';
    clearPatchApplyBoard();

    // 草稿链路已标记 rejected；仅在仍检测到正式表残留变更时走过渡回滚弹窗
    if (!usedDraftApi && changes.length > 0) {
      openRollbackDialog(changes, roundBackup, () => {
        proxy.$modal.msgSuccess('已放弃本轮修改');
      });
    } else {
      proxy.$modal.msgSuccess(
        usedDraftApi ? '已放弃本轮修改，数据服务草稿已拒绝并保留历史' : '已放弃本轮修改'
      );
    }
  }

  async function rollbackSessionAll() {
    try {
      await ElMessageBox.confirm(
        '将还原页面代码至本次优化开始前，并丢弃 session 内所有数据服务草稿。是否继续？',
        '放弃全部并回滚',
        { type: 'warning', confirmButtonText: '确认回滚', cancelButtonText: '取消' }
      );
    } catch (e) {
      return;
    }

    await discardOptimizeDraftsQuietly({ rejectAllPending: true });

    let changes = [];
    try {
      const current = await fetchPageDataServices(form.value.id);
      changes = detectDataServiceChanges(current, optimizeStaging.sessionBackupDataServices);
    } catch (e) {
      console.error('检测 session 数据服务变更失败:', e);
    }

    const sessionBackup = cloneDataServiceList(optimizeStaging.sessionBackupDataServices);
    const sessionVue = optimizeStaging.sessionBackupVueSource;

    const finish = async () => {
      if (sessionVue) {
        form.value.vueSource = sessionVue;
      }
      if (diffCallbacks.exitDiff) {
        diffCallbacks.exitDiff();
      }
      setEditorReadOnly(false);
      endOptimizeSession({ skipDiscard: true });
      await onSave();
      proxy.$modal.msgSuccess('已回滚至优化开始前状态');
    };

    // 草稿已标 rejected；若正式表仍有残留差异则走过渡回滚弹窗
    if (changes.length > 0) {
      openRollbackDialog(changes, sessionBackup, finish);
    } else {
      await finish();
    }
  }

  function endOptimizeSession(opts = {}) {
    if (!opts.skipDiscard && optimizeStaging.sessionId) {
      discardOptimizeDraftsQuietly({ rejectAllPending: true });
    }
    drawerOpen.value = false;
    optimizeStaging.active = false;
    optimizeStaging.phase = 'idle';
    optimizeStaging.sessionId = '';
    optimizeStaging.batchId = '';
    optimizeStaging.hasDraftPending = false;
    optimizeStaging.sessionBackupVueSource = '';
    optimizeStaging.sessionBackupDataServices = [];
    optimizeStaging.roundBackupDataServices = [];
    optimizeStaging.sessionRound = 0;
    optimizeStaging.lastRequirement = '';
    optimizeStaging.backupVueSource = '';
    optimizeStaging.newVueSource = '';
    optimizeStaging.diffChangeCount = 0;
    optimizeStaging.dataServiceChanges = [];
    optimizeStaging.currentRoundRequirement = '';
    optimizeDialog.requirement = '';
    optimizeDialog.errorContext = '';
    compileCheck.status = 'idle';
    compileCheck.error = '';
    clearPatchApplyBoard();
    optimizeHistory.value = [];
    historyDiffViewing.value = false;
    setEditorReadOnly(false);
    if (diffCallbacks.exitDiff) {
      diffCallbacks.exitDiff();
    }
    resetProgress();
  }

  function handleOptimizeAbort() {
    if (optimizeStaging.phase === 'running') {
      cancelPageOptimize();
      return false;
    }
    if (optimizeStaging.phase === 'diffReview') {
      proxy.$modal.msgWarning('请先采纳或放弃本轮修改');
      return false;
    }
    if (optimizeStaging.sessionRound > 0) {
      endOptimizeSession();
    } else {
      clearPatchApplyBoard();
      drawerOpen.value = false;
    }
    return true;
  }

  function handleDrawerBeforeClose(done) {
    if (historyDiffViewing.value) {
      exitHistoryDiff();
    }
    if (optimizeStaging.phase === 'running') {
      ElMessageBox.confirm(
        '优化正在进行中，关闭将取消本轮优化。是否继续？',
        '取消优化',
        { type: 'warning', confirmButtonText: '取消优化', cancelButtonText: '继续等待' }
      ).then(async () => {
        await cancelPageOptimize();
        done();
      }).catch(() => {});
      return;
    }
    if (optimizeStaging.phase === 'diffReview') {
      ElMessageBox.confirm(
        '本轮优化尚未确认。关闭侧栏前请先采纳或放弃修改。',
        '待确认修改',
        {
          confirmButtonText: '采纳修改',
          cancelButtonText: '放弃修改',
          distinguishCancelAndClose: true,
          type: 'warning'
        }
      ).then(async () => {
        await acceptOptimizeChanges();
        if (optimizeStaging.phase !== 'diffReview') {
          done();
        }
      }).catch(async (action) => {
        if (action === 'cancel') {
          await rejectOptimizeChanges();
          if (optimizeStaging.phase !== 'diffReview') {
            done();
          }
        }
      });
      return;
    }
    if (optimizeStaging.sessionRound > 0) {
      endOptimizeSession();
    } else {
      clearPatchApplyBoard();
    }
    done();
  }

  function cleanupOnUnmount() {
    if (optimizeStaging.phase === 'running') {
      cancelPageOptimize();
    }
    setEditorReadOnly(false);
    exitHistoryDiff();
    if (diffCallbacks.exitDiff) {
      diffCallbacks.exitDiff();
    }
  }

  return {
    drawerOpen,
    requirementInputRef,
    editorReadOnly,
    optimizeDialog,
    optimizeStaging,
    progressLogs,
    progressStatus,
    progressPercent,
    canContinueOptimize,
    isSessionActive,
    showSessionActions,
    dataServiceChangeCount,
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
    cancelPageOptimize,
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
    cleanupOnUnmount,
    loadOptimizeDataServices
  };
}
