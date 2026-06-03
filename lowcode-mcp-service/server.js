require('dotenv').config();
const express = require('express');
const cors = require('cors');
const mysql = require('mysql2/promise');
const fs = require('fs');
const path = require('path');
const yaml = require('js-yaml');
const { Server } = require('@modelcontextprotocol/sdk/server/index.js');
const { StdioServerTransport } = require('@modelcontextprotocol/sdk/server/stdio.js');
const { CallToolRequestSchema, ListToolsRequestSchema } = require('@modelcontextprotocol/sdk/types.js');
const { validateSql } = require('./sqlValidator.js');

// 1. 读取数据库配置
function getDbConfig() {
  // 1.1 优先使用直接的环境变量
  if (process.env.DB_HOST) {
    return {
      host: process.env.DB_HOST,
      port: parseInt(process.env.DB_PORT || '3306', 10),
      database: process.env.DB_NAME,
      user: process.env.DB_USER,
      password: process.env.DB_PASSWORD,
    };
  }

  // 1.2 其次尝试读取并解析 Java 配置文件
  try {
    // 允许通过环境变量指定 Java 数据源配置文件的绝对/相对路径，云服务器上如果没有源码包则不指定即可
    const ymlPath = process.env.DB_CONFIG_PATH 
      ? path.resolve(process.env.DB_CONFIG_PATH) 
      : path.resolve(__dirname, '../huidiandian-admin/src/main/resources/application-druid.yml');

    if (fs.existsSync(ymlPath)) {
      const doc = yaml.load(fs.readFileSync(ymlPath, 'utf8'));
      const master = doc.spring.datasource.druid.master;
      
      // 如果 master 里的 url、username、password 存在，则尝试解析
      if (master && master.url) {
        const urlMatch = master.url.match(/jdbc:mysql:\/\/([^:/]+):?(\d*)\/([^?]+)/);
        if (urlMatch) {
          return {
            host: urlMatch[1] || 'localhost',
            port: parseInt(urlMatch[2] || '3306', 10),
            database: urlMatch[3],
            user: master.username,
            password: master.password,
          };
        }
      }
    }
  } catch (e) {
    console.warn("解析 Java 数据库配置文件失败，将尝试使用默认配置:", e.message);
  }

  return {
    host: 'localhost',
    port: 3306,
    database: 'base-ry',
    user: 'root',
    password: 'root',
  };
}

// 2. 初始化数据库连接池
const dbConfig = getDbConfig();
console.log(`正在连接到数据库 [${dbConfig.host}:${dbConfig.port}/${dbConfig.database}] 用户: ${dbConfig.user}`);
const pool = mysql.createPool({
  ...dbConfig,
  waitForConnections: true,
  connectionLimit: 10,
  queueLimit: 0
});

// 编辑距离计算 (Levenshtein Distance) 用于字段名拼写修正提示
function getLevenshteinDistance(a, b) {
  const matrix = [];
  for (let i = 0; i <= b.length; i++) matrix[i] = [i];
  for (let j = 0; j <= a.length; j++) matrix[0][j] = j;

  for (let i = 1; i <= b.length; i++) {
    for (let j = 1; j <= a.length; j++) {
      if (b.charAt(i - 1) === a.charAt(j - 1)) {
        matrix[i][j] = matrix[i - 1][j - 1];
      } else {
        matrix[i][j] = Math.min(
          matrix[i - 1][j - 1] + 1, // 修改
          matrix[i][j - 1] + 1,     // 插入
          matrix[i - 1][j] + 1      // 删除
        );
      }
    }
  }
  return matrix[b.length][a.length];
}

// 获取最相似的列名
function findSimilarColumn(target, existingCols) {
  let minDistance = 999;
  let match = '';
  for (const col of existingCols) {
    const dist = getLevenshteinDistance(target.toLowerCase(), col.toLowerCase());
    if (dist < minDistance && dist <= 3) { // 限制距离 <= 3，防瞎匹配
      minDistance = dist;
      match = col;
    }
  }
  return match;
}

// 3. 定义核心校验业务逻辑

/**
 * 校验字段存在性
 */
async function performColumnValidation(tableName, columnNames) {
  try {
    // 首先校验表是否存在
    const [tableRows] = await pool.query(
      `SELECT TABLE_NAME FROM information_schema.TABLES 
       WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ?`,
      [tableName]
    );

    if (tableRows.length === 0) {
      return {
        table_exists: false,
        error: `数据库中找不到表: "${tableName}"，请先建表`
      };
    }

    // 查出该表所有真实字段
    const [colRows] = await pool.query(
      `SELECT COLUMN_NAME FROM information_schema.COLUMNS 
       WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ?`,
      [tableName]
    );
    const existingCols = colRows.map(r => r.COLUMN_NAME);
    const existingColsSet = new Set(existingCols);

    const results = columnNames.map(col => {
      const exists = existingColsSet.has(col);
      let hint = undefined;
      if (!exists) {
        const similar = findSimilarColumn(col, existingCols);
        if (similar) {
          hint = `最相似的列是: "${similar}"`;
        }
      }
      return { column: col, exists, hint };
    });

    return {
      table_exists: true,
      results
    };
  } catch (err) {
    return {
      table_exists: false,
      error: `验证字段数据库查询出错: ${err.message}`
    };
  }
}

/**
 * 数据服务编码查重
 */
async function performServiceCodeCheck(code) {
  try {
    const [rows] = await pool.query(
      `SELECT id, name FROM sys_lc_data_service WHERE code = ? LIMIT 1`,
      [code]
    );
    const exists = rows.length > 0;
    let suggestion = undefined;
    if (exists) {
      // 产生随机 6 位数字追加在编码后作为建议编码
      const randomSuffix = Math.floor(100000 + Math.random() * 900000);
      suggestion = `${code}_${randomSuffix}`;
    }
    return {
      code,
      exists,
      safe_to_use: !exists,
      existing_service: exists ? rows[0] : null,
      suggestion
    };
  } catch (err) {
    return {
      code,
      exists: false,
      safe_to_use: false,
      error: `服务编码数据库查询出错: ${err.message}`
    };
  }
}

/**
 * 校验 SQL 且验证包含的所有物理字段
 */
async function performSqlValidation(sql) {
  // 1. 静态 SQL 规约校验
  const staticResult = validateSql(sql);
  
  // 2. 动态字段存在性深层次校验
  // 提取 SQL 中的 t.column_name 字段，并到对应的物理表里核查
  if (staticResult.valid) {
    try {
      // 提取 FROM 或 JOIN 的表名，并查找对应的别名
      // 比如 FROM lc_customer t OR LEFT JOIN sys_user u
      const tableRegex = /(?:from|join)\s+([a-zA-Z0-9_`]+)\s+([a-zA-Z0-9_`]+)?/gi;
      let match;
      const tableAliasMap = {}; // { alias: tableName }
      const tablesList = [];

      while ((match = tableRegex.exec(sql)) !== null) {
        const tableName = match[1].replace(/[`]/g, '');
        const alias = match[2] ? match[2].replace(/[`]/g, '') : null;
        if (alias && !['on', 'where', 'order', 'group', 'limit', 'left', 'right', 'inner'].includes(alias.toLowerCase())) {
          tableAliasMap[alias] = tableName;
        } else {
          // 如果没有别名，可以用表名作为自身的别名
          tableAliasMap[tableName] = tableName;
        }
        tablesList.push(tableName);
      }

      // 提取所有的 别名.列名，如 t.customer_name, u.nick_name 等
      const columnRegex = /\b([a-zA-Z0-9_]+)\.([a-zA-Z0-9_]+)\b/g;
      const colMatches = {}; // { tableName: Set(columnNames) }
      let colMatch;

      while ((colMatch = columnRegex.exec(sql)) !== null) {
        const aliasOrTable = colMatch[1];
        const columnName = colMatch[2];

        // 排除 SQL 内置的特定前缀（如 CURDATE 等非别名情况）
        if (['date', 'coalesce', 'concat', 'sum', 'count', 'avg', 'max', 'min'].includes(aliasOrTable.toLowerCase())) {
          continue;
        }

        const realTableName = tableAliasMap[aliasOrTable] || (tablesList.includes(aliasOrTable) ? aliasOrTable : null);
        if (realTableName) {
          if (!colMatches[realTableName]) {
            colMatches[realTableName] = new Set();
          }
          colMatches[realTableName].add(columnName);
        }
      }

      // 对提取到的每个表里的每个字段在数据库中进行校验
      for (const tableName of Object.keys(colMatches)) {
        const columns = Array.from(colMatches[tableName]);
        if (columns.length > 0) {
          const checkResult = await performColumnValidation(tableName, columns);
          if (!checkResult.table_exists) {
            staticResult.valid = false;
            staticResult.errors.push({
              type: 'table_not_found',
              detail: `表 "${tableName}" 不存在，无法执行 SQL。${checkResult.error || ''}`
            });
          } else {
            for (const item of checkResult.results) {
              if (!item.exists) {
                staticResult.valid = false;
                staticResult.errors.push({
                  type: 'column_not_found',
                  detail: `物理列 "${tableName}.${item.column}" 不存在于数据库中。${item.hint || '请核实拼写！'}`
                });
              }
            }
          }
        }
      }
    } catch (e) {
      staticResult.warnings.push({
        type: 'field_validation_failed',
        detail: `执行表字段存在性深层校验失败: ${e.message}`
      });
    }
  }

  return staticResult;
}


// 4. Express HTTP 模块
const app = express();
app.use(cors());
app.use(express.json());

app.post('/api/validate/columns', async (req, res) => {
  const { table_name, column_names } = req.body;
  if (!table_name || !column_names || !Array.isArray(column_names)) {
    return res.status(400).json({ error: "参数 table_name (string) 和 column_names (array) 必填" });
  }
  const result = await performColumnValidation(table_name, column_names);
  res.json(result);
});

app.post('/api/validate/service-code', async (req, res) => {
  const { code } = req.body;
  if (!code) {
    return res.status(400).json({ error: "参数 code 必填" });
  }
  const result = await performServiceCodeCheck(code);
  res.json(result);
});

app.post('/api/validate/sql', async (req, res) => {
  const { sql } = req.body;
  if (!sql) {
    return res.status(400).json({ error: "参数 sql 必填" });
  }
  const result = await performSqlValidation(sql);
  res.json(result);
});

const HTTP_PORT = process.env.HTTP_PORT || 3001;
app.listen(HTTP_PORT, () => {
  console.log(`低代码校验服务 (HTTP) 已运行在端口: http://localhost:${HTTP_PORT}`);
});


// 5. MCP (Model Context Protocol) Stdio 协议集成
const mcpServer = new Server(
  {
    name: "lowcode-validation-mcp-server",
    version: "1.0.0"
  },
  {
    capabilities: {
      tools: {}
    }
  }
);

// 列出可用 Tools
mcpServer.setRequestHandler(ListToolsRequestSchema, async () => {
  return {
    tools: [
      {
        name: "validate_columns",
        description: "验证低代码页面扫描到的物理表列名是否存在于数据库中。在映射 mock 变量到物理字段阶段必须调用此工具核查是否存在。",
        inputSchema: {
          type: "object",
          properties: {
            table_name: { type: "string", description: "待核查的物理表名" },
            column_names: { type: "array", items: { type: "string" }, description: "待核查的物理列名列表" }
          },
          required: ["table_name", "column_names"]
        }
      },
      {
        name: "check_service_code",
        description: "检查自定义数据服务的服务编码(code)在数据库中是否冲突，若冲突则提供修改建议。",
        inputSchema: {
          type: "object",
          properties: {
            code: { type: "string", description: "需要检查的接口编码，如 api_lc_customer_stats_count" }
          },
          required: ["code"]
        }
      },
      {
        name: "validate_sql",
        description: "静态审计并校验低代码自定义 SQL 是否合规（包含屏蔽词拦截、ONLY_FULL_GROUP_BY 限制以及字段拼写核实）。输入 SQL 前必须调用校验以防止系统崩溃。",
        inputSchema: {
          type: "object",
          properties: {
            sql: { type: "string", description: "自定义 SQL 语句" }
          },
          required: ["sql"]
        }
      }
    ]
  };
});

// 执行 Tools 逻辑
mcpServer.setRequestHandler(CallToolRequestSchema, async (request) => {
  const { name, arguments: args } = request.params;

  try {
    if (name === "validate_columns") {
      const { table_name, column_names } = args;
      const res = await performColumnValidation(table_name, column_names);
      return {
        content: [{ type: "text", text: JSON.stringify(res, null, 2) }]
      };
    } else if (name === "check_service_code") {
      const { code } = args;
      const res = await performServiceCodeCheck(code);
      return {
        content: [{ type: "text", text: JSON.stringify(res, null, 2) }]
      };
    } else if (name === "validate_sql") {
      const { sql } = args;
      const res = await performSqlValidation(sql);
      return {
        content: [{ type: "text", text: JSON.stringify(res, null, 2) }]
      };
    } else {
      throw new Error(`未知工具: ${name}`);
    }
  } catch (error) {
    return {
      content: [{ type: "text", text: `执行出错: ${error.message}` }],
      isError: true
    };
  }
});

// 绑定 MCP 输入输出流
async function runMcp() {
  const transport = new StdioServerTransport();
  await mcpServer.connect(transport);
  console.log("低代码校验服务 (MCP Server via Stdio) 已就绪");
}

runMcp().catch((err) => {
  console.error("MCP Server 启动异常:", err);
});
