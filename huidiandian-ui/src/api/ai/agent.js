import request from '@/utils/request'

// ==================== 智能体管理 ====================

// 查询智能体列表
export function listAgent(query) {
    return request({
        url: '/agent/list',
        method: 'get',
        params: query
    })
}

// 查询全部智能体（不分页）
export function listAllAgent(query) {
    return request({
        url: '/agent/all',
        method: 'get',
        params: query
    })
}

// 查询智能体详细
export function getAgent(id, config = {}) {
    return request({
        url: '/agent/' + id,
        method: 'get',
        ...config
    })
}

// 按页面ID查询伴随时调用的智能体
export function getAgentsByPage(pageId) {
    return request({
        url: '/agent/byPage/' + pageId,
        method: 'get'
    })
}

// 新增智能体
export function addAgent(data) {
    return request({
        url: '/agent',
        method: 'post',
        data: data
    })
}

// 修改智能体
export function updateAgent(data) {
    return request({
        url: '/agent',
        method: 'put',
        data: data
    })
}

// 删除智能体
export function delAgent(id) {
    return request({
        url: '/agent/' + id,
        method: 'delete'
    })
}

// ==================== 智能体详细设计 ====================

// 查询智能体设计
export function getAgentDesign(agentId, version) {
    return request({
        url: '/agent/design/' + agentId,
        method: 'get',
        params: { version: version }
    })
}

// 保存设计
export function saveAgentDesign(data) {
    return request({
        url: '/agent/design',
        method: 'post',
        data: data
    })
}

// 查询Skill列表
export function listAgentSkills(agentId) {
    return request({
        url: '/agent/design/' + agentId + '/skills',
        method: 'get'
    })
}

// 新增Skill
export function addAgentSkill(data) {
    return request({
        url: '/agent/design/skill',
        method: 'post',
        data: data
    })
}

// 修改Skill
export function updateAgentSkill(data) {
    return request({
        url: '/agent/design/skill',
        method: 'put',
        data: data
    })
}

// 删除Skill
export function delAgentSkill(id) {
    return request({
        url: '/agent/design/skill/' + id,
        method: 'delete'
    })
}

// 查询MCP列表
export function listAgentMcps(agentId) {
    return request({
        url: '/agent/design/' + agentId + '/mcps',
        method: 'get'
    })
}

// 新增MCP
export function addAgentMcp(data) {
    return request({
        url: '/agent/design/mcp',
        method: 'post',
        data: data
    })
}

// 修改MCP
export function updateAgentMcp(data) {
    return request({
        url: '/agent/design/mcp',
        method: 'put',
        data: data
    })
}

// 删除MCP
export function delAgentMcp(id) {
    return request({
        url: '/agent/design/mcp/' + id,
        method: 'delete'
    })
}

// 查询知识库列表
export function listAgentKnowledge(agentId) {
    return request({
        url: '/agent/design/' + agentId + '/knowledge',
        method: 'get'
    })
}

// 新增知识库
export function addAgentKnowledge(data) {
    return request({
        url: '/agent/design/knowledge',
        method: 'post',
        data: data
    })
}

// 修改知识库
export function updateAgentKnowledge(data) {
    return request({
        url: '/agent/design/knowledge',
        method: 'put',
        data: data
    })
}

// 删除知识库
export function delAgentKnowledge(id) {
    return request({
        url: '/agent/design/knowledge/' + id,
        method: 'delete'
    })
}

// ==================== 构建部署 ====================

// 一键构建
export function buildAgent(agentId) {
    return request({
        url: '/agent/build/' + agentId,
        method: 'post'
    })
}

// 查询构建记录
export function listBuildRecords(agentId) {
    return request({
        url: '/agent/build/' + agentId + '/records',
        method: 'get'
    })
}

// 停止智能体
export function stopAgent(agentId) {
    return request({
        url: '/agent/build/' + agentId + '/stop',
        method: 'post'
    })
}

// 重载智能体
export function reloadAgent(agentId) {
    return request({
        url: '/agent/build/' + agentId + '/reload',
        method: 'post'
    })
}

// ==================== 运行监测 ====================

// 查询最新运行状态
export function getAgentState(agentId) {
    return request({
        url: '/agent/monitor/' + agentId + '/state',
        method: 'get'
    })
}

// 查询所有智能体最新监测快照（监测首页）
export function getAgentMonitorOverview() {
    return request({ url: '/agent/monitor/overview', method: 'get' })
}

// 刷新所有智能体状态（手动）
export function refreshAllAgentMonitor() {
    return request({ url: '/agent/monitor/refreshAll', method: 'post' })
}

// 刷新单个智能体状态
export function refreshAgentMonitor(agentId) {
    return request({ url: '/agent/monitor/' + agentId + '/refresh', method: 'post' })
}

// 查询运行历史
export function listMonitorHistory(agentId) {
    return request({
        url: '/agent/monitor/' + agentId + '/history',
        method: 'get'
    })
}

// 给 monitor.vue 调用的别名
export function getAgentMonitorHistory(agentId) { return listMonitorHistory(agentId); }

// ==================== 页面关联 ====================

// 查询页面可用的智能体关联
export function listPageRelByPage(pageId, config = {}) {
    return request({
        url: '/agent/pageRel/byPage/' + pageId,
        method: 'get',
        ...config
    })
}

// 按页面编码查询页面可用的智能体关联（低代码页面渲染器用）
export function listPageRelByPageCode(pageCode, config = {}) {
    return request({
        url: '/agent/pageRel/byPageCode/' + encodeURIComponent(pageCode),
        method: 'get',
        ...config
    })
}

// 伴随入口专用会话级缓存：以 pageCode 为主键，空结果同样缓存
const pageRelEntryCache = new Map()
const pageRelEntryPending = new Map()

export function listPageRelForEntry(pageId, pageCode) {
    const normalizedPageCode = pageCode ? String(pageCode) : ''
    const cacheKey = normalizedPageCode || `pageId:${pageId}`
    if (!pageId && !normalizedPageCode) return Promise.resolve({ data: [] })
    if (pageRelEntryCache.has(cacheKey)) return Promise.resolve(pageRelEntryCache.get(cacheKey))
    if (pageRelEntryPending.has(cacheKey)) return pageRelEntryPending.get(cacheKey)

    const config = { headers: { ignoreGlobalError: true } }
    const pending = (pageId ? listPageRelByPage(pageId, config) : listPageRelByPageCode(normalizedPageCode, config))
        .then(res => {
            pageRelEntryCache.set(cacheKey, res)
            return res
        })
        .finally(() => pageRelEntryPending.delete(cacheKey))
    pageRelEntryPending.set(cacheKey, pending)
    return pending
}

// 页面关联配置保存后可使指定页面缓存失效
export function invalidatePageRelCache(pageCode) {
    pageRelEntryCache.delete(String(pageCode))
}

// 查询页面关联的 OCTOP 对话页嵌入地址
export function getPageRelEmbedUrl(relId) {
    return request({
        url: '/agent/pageRel/embed-url/' + relId,
        method: 'get',
        headers: { ignoreGlobalError: true }
    })
}

// 查询智能体的 OCTOP 对话页 / 控制台地址（由平台 octop.base-url 生成）
export function getAgentOctopUrl(agentId) {
    return request({
        url: '/agent/octop-url/' + agentId,
        method: 'get'
    })
}

// 查询智能体关联的页面
export function listPageRelByAgent(agentId) {
    return request({
        url: '/agent/pageRel/byAgent/' + agentId,
        method: 'get'
    })
}

// 新增页面关联
export function addPageRel(data) {
    return request({
        url: '/agent/pageRel',
        method: 'post',
        data: data
    })
}

// 修改页面关联
export function updatePageRel(data) {
    return request({
        url: '/agent/pageRel',
        method: 'put',
        data: data
    })
}

// 删除页面关联
export function delPageRel(id) {
    return request({
        url: '/agent/pageRel/' + id,
        method: 'delete'
    })
}
