import { listDataService, updateDataService, delDataService } from '@/api/lowCode/dataService';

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
