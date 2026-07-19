import request from '@/utils/request'

// 查询 AI SQL 生成日志列表
export function listAiSqlGenLog(query) {
  return request({
    url: '/lowcode/aiSqlGenLog/list',
    method: 'get',
    params: query
  })
}
