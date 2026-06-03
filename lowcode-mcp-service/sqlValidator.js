/**
 * SQL 静态校验器 - 对低代码平台的自定义 SQL 进行合规性与语法规范性检查
 */

// 敏感词屏蔽列表（红线一）
const SENSITIVE_WORDS = [
  'delete', 'drop', 'alter', 'truncate', 'create', 
  'rollback', 'rename', 'comment', 'grant', 'revoke', 'commit'
];

/**
 * 校验自定义 SQL 的核心入口
 * @param {string} sql 待校验的 SQL 语句
 * @returns { { valid: boolean, errors: Array<{type: string, detail: string}>, warnings: Array<{type: string, detail: string}> } }
 */
function validateSql(sql) {
  const result = {
    valid: true,
    errors: [],
    warnings: []
  };

  if (!sql || typeof sql !== 'string') {
    result.valid = false;
    result.errors.push({ type: 'empty_sql', detail: 'SQL 语句不能为空' });
    return result;
  }

  // 1. 敏感词匹配
  // 使用正则匹配独立单词，排除在下划线命名中出现的单词（如 create_time 里的 create 不应报错）
  const sqlLower = sql.toLowerCase();
  for (const word of SENSITIVE_WORDS) {
    const regex = new RegExp(`\\b${word}\\b`, 'i');
    if (regex.test(sqlLower)) {
      result.valid = false;
      result.errors.push({
        type: 'sensitive_word',
        detail: `绝对禁止在 SQL 中使用敏感词: "${word}" (包含注释)`
      });
    }
  }

  // 2. JOIN 限制校验
  const joinTypes = ['inner join', 'right join', 'cross join', 'full join'];
  for (const joinType of joinTypes) {
    if (sqlLower.includes(joinType)) {
      result.valid = false;
      result.errors.push({
        type: 'forbidden_join',
        detail: `只允许使用 "LEFT JOIN" 进行多表关联，禁止使用 "${joinType.toUpperCase()}"`
      });
    }
  }

  // 3. 表别名与 Ambiguous 字段防御
  // 如果是多表关联查询（包含 LEFT JOIN 关键字），则需要强制所有字段带表别名前缀
  const hasJoin = sqlLower.includes('left join');
  if (hasJoin) {
    // 简单提取 SELECT 到 FROM 之间的字段
    const selectMatch = sql.match(/select\s+([\s\S]*?)\s+from/i);
    if (selectMatch) {
      const selectFieldsStr = selectMatch[1];
      // 按逗号分割出各个字段项（需排除括号内的子查询）
      const fields = splitFields(selectFieldsStr);

      for (const field of fields) {
        const trimmedField = field.trim();
        // 排除聚合函数等（如 count(1) AS total, sum(...) AS amount）
        if (isAggregateFunction(trimmedField)) {
          continue;
        }

        // 提取主要属性：如果含有 AS，取 AS 之前的内容；否则取原内容
        let targetField = trimmedField;
        const asMatch = trimmedField.match(/([\s\S]*?)\s+as\s+/i);
        if (asMatch) {
          targetField = asMatch[1].trim();
        }

        // 去除两侧的括号或反引号
        targetField = targetField.replace(/[`()]/g, '').trim();

        // 排除纯数字/常量 (例如 1 AS status, '0' AS del_flag, NULL AS creator)
        if (/^\d+$/.test(targetField) || /^['"].*['"]$/.test(targetField) || targetField.toUpperCase() === 'NULL') {
          continue;
        }

        // 校验是否带有 "." (即别名前缀)
        if (!targetField.includes('.')) {
          result.warnings.push({
            type: 'ambiguous_warning',
            detail: `检测到多表查询中存在裸写列: "${trimmedField}"。为防止 Ambiguous Column 报错，请加表别名前缀（如 t.${targetField}）`
          });
        }
      }
    }
  }

  // 4. GROUP BY 兼容性校验 (ONLY_FULL_GROUP_BY 兼容防崩溃)
  if (sqlLower.includes('group by')) {
    const selectMatch = sql.match(/select\s+([\s\S]*?)\s+from/i);
    const groupByMatch = sql.match(/group\s+by\s+([\s\S]*?)(?:order\s+by|limit|$)/i);

    if (selectMatch && groupByMatch) {
      const selectFields = splitFields(selectMatch[1]).map(f => f.trim());
      const groupByFieldsStr = groupByMatch[1].replace(/[`\s]/g, '').toLowerCase();
      const groupByFields = groupByFieldsStr.split(',');

      for (const rawField of selectFields) {
        // 1. 如果是聚合函数，无需在 GROUP BY 中声明
        if (isAggregateFunction(rawField)) {
          continue;
        }

        // 2. 提取出真实列名，比如 "t.id AS userId" -> 提取 "t.id"
        let actualCol = rawField;
        const asIndex = rawField.toLowerCase().indexOf(' as ');
        if (asIndex !== -1) {
          actualCol = rawField.substring(0, asIndex).trim();
        }

        // 去掉反引号
        const normalizedCol = actualCol.replace(/[`]/g, '').trim().toLowerCase();

        // 3. 排除纯数字/字符串常量
        if (/^\d+$/.test(normalizedCol) || /^['"].*['"]$/.test(normalizedCol) || normalizedCol === 'null') {
          continue;
        }

        // 4. 判断该列是否包含在 group by 列表中
        // 由于 group by 里可能包含别名，这里做包含性校验
        const isMatched = groupByFields.some(g => g.includes(normalizedCol) || normalizedCol.includes(g));
        if (!isMatched) {
          result.valid = false;
          result.errors.push({
            type: 'only_full_group_by_violation',
            detail: `在开启 ONLY_FULL_GROUP_BY 模式下，SELECT 的非聚合列 "${actualCol}" 必须写入 GROUP BY 子句中`
          });
        }
      }
    }
  }

  // 5. 软删除/业务表 status 拼写拦截
  if (sqlLower.includes('lc_')) {
    // 拦截业务表中使用 status
    const statusRegex = /\b(t|lc_[a-zA-Z0-9_]+)\.status\b/i;
    if (statusRegex.test(sqlLower)) {
      result.valid = false;
      result.errors.push({
        type: 'business_status_rule',
        detail: '禁止在以 "lc_" 开头的自定义业务表中使用 "status" 字段，若涉及审核，必须且只能使用 "audit_status"'
      });
    }
    
    // 拦截未添加 del_flag 过滤的警告
    if (!sqlLower.includes('del_flag')) {
      result.warnings.push({
        type: 'soft_delete_missing',
        detail: '建议在 WHERE 条件中包含 "t.del_flag = \'0\'" 以过滤掉已被软删除的数据'
      });
    }
  }

  return result;
}

/**
 * 辅助函数：根据逗号分割 SELECT 字段列表，排除子查询或括号内有逗号的干扰
 */
function splitFields(fieldsStr) {
  const result = [];
  let bracketDepth = 0;
  let currentField = '';

  for (let i = 0; i < fieldsStr.length; i++) {
    const char = fieldsStr[i];
    if (char === '(') bracketDepth++;
    if (char === ')') bracketDepth--;

    if (char === ',' && bracketDepth === 0) {
      result.push(currentField);
      currentField = '';
    } else {
      currentField += char;
    }
  }
  if (currentField.trim()) {
    result.push(currentField);
  }
  return result;
}

/**
 * 辅助函数：校验列是否属于聚合函数（如 sum, count, max, min, avg）
 */
function isAggregateFunction(fieldStr) {
  const normalized = fieldStr.trim().toLowerCase();
  const aggFuncs = ['count(', 'sum(', 'max(', 'min(', 'avg(', 'group_concat(', 'coalesce('];
  return aggFuncs.some(func => normalized.startsWith(func));
}

module.exports = {
  validateSql
};
