import { ref, reactive, computed, nextTick } from 'vue';
import { ElMessageBox } from 'element-plus';
import { getToken } from '@/utils/auth';
import { listDataService } from '@/api/lowCode/dataService';
import { validatePageVue, fetchOptimizeResult } from '@/api/ai/pageOptimize';
import {
  collectOptimizeComponents,
  buildOptimizeInsertText,
  countLineChanges
} from './useBlockTags';
import {
  fetchPageDataServices,
  detectDataServiceChanges,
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
    selectedServiceKey: '',
    components: [],
    dataServiceLoading: false,
    dataServices: []
  });

  const optimizeStaging = reactive({
    active: false,
    phase: 'idle',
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
    currentRoundRequirement: ''
  });

  const progressLogs = ref([]);
  const progressStatus = ref('');
  const progressPercent = ref(0);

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
    try {
      const current = await fetchPageDataServices(form.value.id);
      optimizeStaging.dataServiceChanges = detectDataServiceChanges(
        current,
        optimizeStaging.roundBackupDataServices
      );
      if (optimizeStaging.dataServiceChanges.length > 0) {
        addProgressLog(
          `检测到 ${optimizeStaging.dataServiceChanges.length} 个数据服务变更，可在侧栏查看详情。`,
          'info'
        );
      }
    } catch (e) {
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

  function handleOptimizeDataServiceClick(service) {
    optimizeDialog.selectedServiceKey = service.key;
    insertCodeToRequirement(`数据服务[${service.code}] `);
  }

  function handleOptimizeComponentClick(comp) {
    optimizeDialog.selectedKey = comp.key;
    insertCodeToRequirement(buildOptimizeInsertText(form.value.vueSource || '', comp));
  }

  async function prepareRoundBackup() {
    const currentSource = form.value.vueSource || '';
    if (optimizeStaging.sessionRound === 0 && !optimizeStaging.sessionBackupVueSource) {
      optimizeStaging.sessionBackupVueSource = currentSource;
    }
    optimizeStaging.backupVueSource = currentSource;
    optimizeStaging.currentRoundRequirement = optimizeDialog.requirement || '';
    optimizeStaging.active = true;
    optimizeStaging.dataServiceChanges = [];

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
    if (onTestDataService) {
      onTestDataService(change.serviceRecord || {
        id: change.id,
        code: change.code,
        name: change.name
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
    exitHistoryDiff();
    await prepareRoundBackup();
    optimizeStaging.phase = 'running';
    resetProgress();
    setEditorReadOnly(true);
    addProgressLog('已收集优化修改需求，正在准备页面元数据...', 'info');

    const selectedDataServices = getMentionedOptimizeDataServices();
    if (selectedDataServices.length > 0) {
      addProgressLog(
        `修改需求中引用了 ${selectedDataServices.length} 个数据服务: ${selectedDataServices.map(s => s.code).join('、')}`,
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
          if (!trimmed.startsWith('data:')) {
            continue;
          }
          const jsonStr = trimmed.substring(5).trim();
          try {
            const data = JSON.parse(jsonStr);
            const { type, message, payload } = data;
            if (type === 'progress') {
              progressStatus.value = message;
              addProgressLog(message, 'info');
              if (message.includes('正在收集')) progressPercent.value = 30;
              else if (message.includes('正在调用')) progressPercent.value = 60;
              else if (message.includes('校验语法') || message.includes('规范化') || message.includes('声明顺序')) progressPercent.value = 80;
              else if (message.includes('请稍候') || message.includes('AI 修复')) progressPercent.value = 85;
            } else if (type === 'error') {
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
              progressPercent.value = 100;
              let cleanedCode = '';
              if (payload?.resultId) {
                addProgressLog('正在拉取优化结果...', 'info');
                try {
                  const res = await fetchOptimizeResult(payload.resultId);
                  cleanedCode = (res.data?.vueSource || '').replace(/```vue\n?|```\n?/g, '').trim();
                } catch (fetchErr) {
                  progressStatus.value = '优化结果拉取失败';
                  addProgressLog(`拉取优化结果失败: ${fetchErr.message || fetchErr}`, 'error');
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
                progressStatus.value = '优化结果为空';
                addProgressLog('未获取到有效的优化源码，请重试。', 'error');
                optimizeStaging.phase = 'idle';
                setEditorReadOnly(false);
                if (diffCallbacks.exitDiff) {
                  diffCallbacks.exitDiff();
                }
                continue;
              }
              if (cleanedCode === optimizeStaging.backupVueSource) {
                progressStatus.value = '优化完成但源码无变化';
                addProgressLog(
                  'AI 返回结果与当前源码相同，页面未发生实际修改。请检查需求描述是否明确，或点击区块标签插入精确代码片段后重试。',
                  'error'
                );
                optimizeStaging.phase = 'idle';
                setEditorReadOnly(false);
                await refreshDataServiceChanges();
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
      }

      if (optimizeStaging.phase === 'running') {
        progressStatus.value = '优化未完成';
        addProgressLog(
          '连接已结束但未收到最终结果，可能因网络中断、编译校验超时或结果推送失败。请查看后端日志后重试。',
          'error'
        );
        optimizeStaging.phase = 'idle';
        setEditorReadOnly(false);
        if (diffCallbacks.exitDiff) {
          diffCallbacks.exitDiff();
        }
      }
    } catch (err) {
      addProgressLog(`连接 AI 发生异常: ${err.message}`, 'error');
      progressStatus.value = '优化失败';
      optimizeStaging.phase = 'idle';
      setEditorReadOnly(false);
      if (diffCallbacks.exitDiff) {
        diffCallbacks.exitDiff();
      }
    } finally {
      optimizeDialog.submitting = false;
    }
  }

  async function acceptOptimizeChanges() {
    if (!optimizeStaging.newVueSource) {
      return;
    }
    const historyEntry = {
      id: `${Date.now()}-${optimizeStaging.sessionRound + 1}`,
      round: optimizeStaging.sessionRound + 1,
      requirement: optimizeStaging.currentRoundRequirement,
      beforeVue: optimizeStaging.backupVueSource,
      afterVue: optimizeStaging.newVueSource,
      acceptedAt: new Date().toLocaleString(),
      dsChangeCount: optimizeStaging.dataServiceChanges.length
    };

    form.value.vueSource = optimizeStaging.newVueSource;
    if (diffCallbacks.exitDiff) {
      diffCallbacks.exitDiff();
    }
    setEditorReadOnly(false);
    await onSave();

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

    const changes = [...optimizeStaging.dataServiceChanges];
    const roundBackup = cloneDataServiceList(optimizeStaging.roundBackupDataServices);

    optimizeStaging.newVueSource = '';
    optimizeStaging.diffChangeCount = 0;
    optimizeStaging.dataServiceChanges = [];
    optimizeStaging.phase = 'idle';

    if (changes.length > 0) {
      openRollbackDialog(changes, roundBackup, () => {
        proxy.$modal.msgSuccess('已放弃本轮修改');
      });
    } else {
      proxy.$modal.msgSuccess('已放弃本轮修改');
    }
  }

  async function rollbackSessionAll() {
    try {
      await ElMessageBox.confirm(
        '将还原页面代码至本次优化开始前，并回滚 session 内所有数据服务变更。是否继续？',
        '放弃全部并回滚',
        { type: 'warning', confirmButtonText: '确认回滚', cancelButtonText: '取消' }
      );
    } catch (e) {
      return;
    }

    let changes = [];
    try {
      const current = await fetchPageDataServices(form.value.id);
      changes = detectDataServiceChanges(current, optimizeStaging.sessionBackupDataServices);
    } catch (e) {
      console.error('检测 session 数据服务变更失败:', e);
    }

    const sessionBackup = cloneDataServiceList(optimizeStaging.sessionBackupDataServices);
    const sessionVue = optimizeStaging.sessionBackupVueSource;

    openRollbackDialog(changes, sessionBackup, async () => {
      if (sessionVue) {
        form.value.vueSource = sessionVue;
      }
      if (diffCallbacks.exitDiff) {
        diffCallbacks.exitDiff();
      }
      setEditorReadOnly(false);
      endOptimizeSession();
      await onSave();
      proxy.$modal.msgSuccess('已回滚至优化开始前状态');
    });
  }

  function endOptimizeSession() {
    drawerOpen.value = false;
    optimizeStaging.active = false;
    optimizeStaging.phase = 'idle';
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
      proxy.$modal.msgWarning('优化进行中，请等待完成或刷新页面');
      return false;
    }
    if (optimizeStaging.phase === 'diffReview') {
      proxy.$modal.msgWarning('请先采纳或放弃本轮修改');
      return false;
    }
    if (optimizeStaging.sessionRound > 0) {
      endOptimizeSession();
    } else {
      drawerOpen.value = false;
    }
    return true;
  }

  function handleDrawerBeforeClose(done) {
    if (historyDiffViewing.value) {
      exitHistoryDiff();
    }
    if (optimizeStaging.phase === 'running') {
      proxy.$modal.msgWarning('优化进行中，请等待完成');
      return;
    }
    if (optimizeStaging.phase === 'diffReview') {
      proxy.$modal.msgWarning('请先采纳或放弃本轮修改');
      return;
    }
    if (optimizeStaging.sessionRound > 0) {
      endOptimizeSession();
    }
    done();
  }

  function cleanupOnUnmount() {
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
    sqlDiffOpen,
    sqlDiffChange,
    rollbackDialogOpen,
    rollbackDialogItems,
    registerDiffCallbacks,
    handlePageOptimize,
    handleOptimizeComponentClick,
    handleOptimizeDataServiceClick,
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
    cleanupOnUnmount,
    loadOptimizeDataServices
  };
}
