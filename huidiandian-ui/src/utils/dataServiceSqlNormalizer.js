/**
 * 修正 AI 生成自定义 SQL 的常见语法毛刺：关键字粘连、空 SELECT、? 占位符。
 * 与后端 DataServiceSqlNormalizer 保持一致，保证落库前用户可见的 SQL 也是可执行形态。
 */

function splitTopLevelCommaItems(clause) {
  const items = [];
  if (!clause) return items;
  let current = '';
  let depth = 0;
  let inSingle = false;
  for (let i = 0; i < clause.length; i++) {
    const c = clause[i];
    if (inSingle) {
      current += c;
      if (c === '\'') inSingle = false;
      continue;
    }
    if (c === '\'') {
      inSingle = true;
      current += c;
    } else if (c === '(') {
      depth++;
      current += c;
    } else if (c === ')') {
      depth--;
      current += c;
    } else if (c === ',' && depth === 0) {
      items.push(current);
      current = '';
    } else {
      current += c;
    }
  }
  if (current.length > 0) items.push(current);
  return items;
}

function fixEmptySelectFrom(sql) {
  return sql.replace(/\bSELECT\s+FROM\b/gi, 'SELECT 1 FROM');
}

function fixMissingKeywordSpaces(sql) {
  let fixed = sql;
  fixed = fixed.replace(/([a-zA-Z0-9_'"\`)\]])(FROM\b)/gi, '$1 $2');
  fixed = fixed.replace(/([a-zA-Z0-9_'"\`)\]])(WHERE\b)/gi, '$1 $2');
  fixed = fixed.replace(/(\))(SELECT\b)/gi, '$1 $2');
  return fixed;
}

function replaceInsertSelectQuestionMarks(sql) {
  const re = /(INSERT\s+INTO\s+[`"\w.]+\s*\()([^)]+)(\)\s*SELECT\s+)(.+?)(\s+FROM\b)/is;
  const match = re.exec(sql);
  if (!match) return sql;
  const cols = match[2].split(',');
  const selectItems = splitTopLevelCommaItems(match[4]);
  const rewritten = selectItems.map((raw, i) => {
    const item = raw.trim();
    if (item === '?' && i < cols.length) {
      const col = cols[i].trim().replace(/[`"]/g, '');
      if (col) return ':' + col;
    }
    return item;
  });
  const rebuilt = match[1] + match[2] + match[3] + rewritten.join(', ') + match[5];
  return sql.slice(0, match.index) + rebuilt + sql.slice(match.index + match[0].length);
}

function replaceEqualityQuestionMarks(sql) {
  return sql.replace(/\b([a-zA-Z_][a-zA-Z0-9_]*)\s*=\s*\?/g, '$1 = :$1');
}

/**
 * @param {string} sql
 * @returns {string}
 */
export function normalizeAiDataServiceSql(sql) {
  if (!sql) return sql;
  let fixed = fixEmptySelectFrom(sql);
  fixed = fixMissingKeywordSpaces(fixed);
  fixed = replaceInsertSelectQuestionMarks(fixed);
  fixed = replaceEqualityQuestionMarks(fixed);
  return fixed;
}
