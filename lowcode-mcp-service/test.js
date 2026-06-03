/**
 * 校验服务自动化测试脚本
 */

const http = require('http');

function post(path, data) {
  return new Promise((resolve, reject) => {
    const postData = JSON.stringify(data);
    const options = {
      hostname: 'localhost',
      port: 3001,
      path: path,
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Content-Length': Buffer.byteLength(postData)
      }
    };

    const req = http.request(options, (res) => {
      let body = '';
      res.on('data', (chunk) => body += chunk);
      res.on('end', () => {
        try {
          resolve(JSON.parse(body));
        } catch (e) {
          resolve(body);
        }
      });
    });

    req.on('error', (e) => reject(e));
    req.write(postData);
    req.end();
  });
}

async function runTests() {
  console.log("=========================================");
  console.log("==          RUNNING API TESTS          ==");
  console.log("=========================================");

  try {
    // Test 1: 字段检验及模糊建议
    console.log("\n[TEST 1] 校验字段存在性及拼写提示 (以 sys_user 表为例)...");
    const colRes = await post('/api/validate/columns', {
      table_name: 'sys_user',
      column_names: ['id', 'user_name', 'creator', 'status_mismatch']
    });
    console.log("测试返回结果:", JSON.stringify(colRes, null, 2));

    // Test 2: 编码查重
    console.log("\n[TEST 2] 校验低代码服务编码查重...");
    const codeRes = await post('/api/validate/service-code', {
      code: 'api_lc_cs_count_overview'
    });
    console.log("测试返回结果:", JSON.stringify(codeRes, null, 2));

    // Test 3: SQL 规约与字段深度校验 (报错用例：敏感词)
    console.log("\n[TEST 3] 校验 SQL 含有敏感词 'DELETE' 拦截...");
    const sqlErr1 = await post('/api/validate/sql', {
      sql: "SELECT t.id FROM sys_user t WHERE t.id = 1; -- delete test"
    });
    console.log("测试返回结果:", JSON.stringify(sqlErr1, null, 2));

    // Test 4: SQL ONLY_FULL_GROUP_BY 校验
    console.log("\n[TEST 4] 校验 SQL 违反 ONLY_FULL_GROUP_BY 限制...");
    const sqlErr2 = await post('/api/validate/sql', {
      sql: "SELECT t.id, t.user_name, count(1) FROM sys_user t GROUP BY t.id"
    });
    console.log("测试返回结果:", JSON.stringify(sqlErr2, null, 2));

    // Test 5: SQL 含有不存在字段拦截
    console.log("\n[TEST 5] 校验 SQL 含有不存在字段 't.creator' 拦截...");
    const sqlErr3 = await post('/api/validate/sql', {
      sql: "SELECT t.id, t.creator FROM sys_user t"
    });
    console.log("测试返回结果:", JSON.stringify(sqlErr3, null, 2));

    console.log("\n=========================================");
    console.log("==          ALL TESTS FINISHED         ==");
    console.log("=========================================");
  } catch (err) {
    console.error("测试运行异常 (请确认 lowcode-mcp-service 服务已在另一窗口运行):", err.message);
  }
}

// 延迟 1 秒运行，让服务有足够时间初始化
setTimeout(runTests, 1000);
