import { listDataService, updateDataService, delDataService } from '@/api/lowCode/dataService';
import { shouldEnterOptimizeReview } from './optimizeReviewDecision';

export { shouldEnterOptimizeReview };

const DIFF_FIELD_LABELS = {
  name: '名称',
  requirementDesc: '需求描述',
  customSql: 'SQL',
  reqParamsJson: '请求参数',
  resParamsJson: '响应参数'
};

/** 拉取页面关联的自定义 SQL 数据服务完整列表 */
export async function fetchPageDataServices(pageId) {
  if (!pageId) {
    return [];
  }
  const response = await listDataService({
    pageId,
    type: '2',
    pageNum: 1,
    pageSize: 200
  });
  return response.rows || [];
}

/**
 * 对比当前列表与备份快照，识别新增/修改的数据服务。
 * @param {Array} currentServices 当前 DB 列表
 * @param {Array} backupServices 备份快照
 * @deprecated 页面优化 Diff 看板请改用 mapDraftDiffsToChanges；会话回滚残留检测仍可使用
 */
export function detectDataServiceChanges(currentServices, backupServices) {
  const backupById = new Map((backupServices || []).map(s => [s.id, s]));
  const backupByCode = new Map((backupServices || []).map(s => [s.code, s]));
  const changes = [];

  for (const service of currentServices || []) {
    const backup = backupById.get(service.id) || backupByCode.get(service.code);
    if (!backup) {
      changes.push({
        action: 'add',
        id: service.id,
        code: service.code,
        name: service.name,
        oldSql: null,
        newSql: service.customSql || '',
        serviceRecord: { ...service }
      });
    } else if ((backup.customSql || '') !== (service.customSql || '')) {
      changes.push({
        action: 'modify',
        id: service.id,
        code: service.code,
        name: service.name,
        oldSql: backup.customSql || '',
        newSql: service.customSql || '',
        backupRecord: { ...backup },
        serviceRecord: { ...service }
      });
    }
  }
  return changes;
}

/**
 * 将后端草稿 Diff VO 映射为侧栏/SQL Diff 弹窗使用的 change 结构。
 * @param {Array} diffs GET /ai/page/optimize/draft-diffs 返回的 diffs
 */
export function mapDraftDiffsToChanges(diffs) {
  return (diffs || [])
    .filter(d => !d.status || d.status === 'pending')
    .map(d => {
      const before = d.before || {};
      const after = d.after || {};
      const changedFields = [];
      Object.keys(DIFF_FIELD_LABELS).forEach(key => {
        const oldVal = before[key] == null ? '' : String(before[key]);
        const newVal = after[key] == null ? '' : String(after[key]);
        if (oldVal !== newVal) {
          changedFields.push(DIFF_FIELD_LABELS[key]);
        }
      });
      return {
        action: d.action || 'modify',
        id: d.draftId,
        draftId: d.draftId,
        versionNo: d.versionNo,
        batchId: d.batchId,
        code: d.serviceCode,
        name: after.name || d.serviceCode,
        status: d.status || 'pending',
        oldSql: before.customSql || '',
        newSql: after.customSql || '',
        changedFields,
        fieldSummary: changedFields.length ? changedFields.join('、') : '无字段差异',
        before,
        after,
        serviceRecord: {
          id: d.draftId,
          code: d.serviceCode,
          name: after.name || d.serviceCode,
          customSql: after.customSql || '',
          reqParamsJson: after.reqParamsJson,
          resParamsJson: after.resParamsJson,
          requirementDesc: after.requirementDesc
        }
      };
    });
}

/** 深拷贝数据服务列表用于快照 */
export function cloneDataServiceList(services) {
  return (services || []).map(s => ({ ...s }));
}

/**
 * 执行数据服务回滚（逐条 try-catch）。
 * @returns {string[]} 失败项描述列表
 */
export async function executeDataServiceRollback(confirmedChanges, backupServices) {
  const failures = [];
  const backupById = new Map((backupServices || []).map(s => [s.id, s]));

  for (const change of confirmedChanges) {
    try {
      if (change.action === 'add') {
        await delDataService(change.id);
      } else if (change.action === 'modify') {
        const backup = change.backupRecord || backupById.get(change.id);
        if (backup) {
          await updateDataService({ ...backup });
        }
      }
    } catch (e) {
      failures.push(`${change.code}(${change.action === 'add' ? '删除' : '还原'})`);
      console.error(`回滚数据服务 [${change.code}] 失败:`, e);
    }
  }
  return failures;
}

export function buildRollbackItems(changes) {
  return (changes || []).map(c => ({
    ...c,
    checked: true,
    actionLabel: c.action === 'add' ? '新增 → 将被删除' : '修改 → 还原 SQL'
  }));
}
