<template>
    <div class="adjustment-container">
        <!-- 顶部横幅 -->
        <div class="subsystem-banner">
            <span class="banner-label">子系统名称：{{ subsystemName }}</span>
        </div>

        <!-- 全局操作区 -->
        <div class="global-actions">
            <el-button class="back-link-btn" size="small" @click="$emit('back')">
                <el-icon class="mr4">
                    <Back />
                </el-icon>
            </el-button>
            <el-button type="primary" size="small" class="generate-all-btn" @click="handleAddEntry">
                添加{{ module.name }}{{ field.name }}数据字典
            </el-button>
            <el-button type="primary" size="small" class="generate-all-btn" @click="handleAiGenerate">
                请生成{{ module.name }}{{ field.name }}数据字典
            </el-button>
        </div>

        <!-- 选项列表 -->
        <div class="module-tabs-wrapper" style="padding: 24px; background: #fff;">
            <el-table :key="tableKey" :data="entries" class="field-table" header-row-class-name="field-tab-header"
                row-key="id" default-expand-all :indent="32"
                :tree-props="{ children: 'children', hasChildren: 'hasChildren' }">
                <el-table-column label="分选项名称" prop="name">
                    <template #default="scope">
                        <div class="field-item-content" :data-id="scope.row.id" :data-pid="scope.row.parentId">
                            <el-icon class="drag-handle" style="cursor: move; color: #909399;">
                                <Rank />
                            </el-icon>
                            <el-input v-model="scope.row.name" placeholder="请输入分选项名称" class="field-input" />
                        </div>
                    </template>
                </el-table-column>
                <el-table-column label="操作" width="220" align="right">
                    <template #default="scope">
                        <div class="action-btns">
                            <el-button link v-if="scope.row.isSaved" type="primary" @click="handleAddSubEntry(scope.row)">添加子项</el-button>
                            <span v-if="scope.row.isSaved" class="field-status-badge">已添加</span>
                            <el-button link v-if="scope.row.isSaved" type="danger"
                                @click="handleDeleteEntry(scope.row, scope.$index)">删除</el-button>
                            <el-button link v-else type="danger"
                                @click="handleRemoveEntry(scope.row, scope.$index)">移除</el-button>
                        </div>
                    </template>
                </el-table-column>
            </el-table>
        </div>

        <!-- 底部底部提交 -->
        <div class="bottom-bar" style="justify-content: center; gap: 20px;">
            <el-button type="primary" size="small" class="submit-btn" @click="handleConfirm">确认提交</el-button>
            <el-button class="back-link-btn" size="small" @click="$emit('back')">返回</el-button>
        </div>
    </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, inject, getCurrentInstance, computed, nextTick } from 'vue';
import { Rank } from '@element-plus/icons-vue';
import Sortable from 'sortablejs';
import request from '@/utils/request';
import { batchSaveCategoryTree, delCategoryTree } from "@/api/system/categoryTree";

const props = defineProps({
    subsystemName: String,
    subsystemId: [String, Number],
    module: {
        type: Object,
        default: () => ({})
    },
    field: {
        type: Object,
        default: () => ({})
    }
});

const emit = defineEmits(['confirm', 'back']);

const { proxy } = getCurrentInstance();
const openAiDialog = inject('openAiDialog');

const entries = ref([]);
const tableKey = ref(1);
let sortableInstance = null;

const categoryType = computed(() => {
    return (props.module.tableName || '') + '_' + (props.field.columnName || '');
});

onMounted(async () => {
    await loadEntries();
});

/** 加载字典条目数据：text 读 options，remote 读分类树 */
async function loadEntries() {
    if (!props.field) {
        return;
    }
    const optionType = props.field.optionType === 'text' ? 'text' : 'remote';
    if (optionType === 'text') {
        const initialOptions = props.field.options || '';
        if (initialOptions && String(initialOptions).trim() !== '[]') {
            entries.value = parseOptionsTextToEntries(initialOptions);
            rowDrop();
            return;
        }
        // 文本模式但 options 为空：尝试从分类树回填展示（保存时后端会同步）
    }
    try {
        const res = await request({
            url: '/system/categoryTree/tree',
            method: 'get',
            params: { categoryType: categoryType.value }
        });
        if (res.code === 200 && res.data && res.data.length > 0) {
            entries.value = mapTreeData(res.data);
            rowDrop();
            return;
        }
    } catch (e) {
        console.error("加载关联树节点失败", e);
    }

    if (optionType === 'text') {
        const initialOptions = props.field.options || '';
        if (initialOptions) {
            entries.value = parseOptionsTextToEntries(initialOptions);
            rowDrop();
        }
    }
}

/** 解析 options 文本为条目（支持 id:名称 / 纯名称 / JSON 数组） */
function parseOptionsTextToEntries(options) {
    const text = String(options).trim();
    if (!text || text === '[]') {
        return [];
    }
    try {
        const parsed = JSON.parse(text);
        if (Array.isArray(parsed)) {
            return parsed.map((item, index) => ({
                name: item.label || item.name || item.nodeName || String(item.id ?? item.value ?? ''),
                isSaved: true,
                id: item.id ?? item.value ?? ('temp_' + Date.now() + index),
                parentId: 0,
                orderNum: (index + 1) * 10,
                children: []
            }));
        }
    } catch (e) {
        // 逗号分隔
    }
    return text.split(',').map((item, index) => {
        const parts = item.split(':');
        const id = parts.length > 1 ? parts[0].trim() : ('temp_' + Date.now() + index);
        const name = (parts.length > 1 ? parts.slice(1).join(':') : parts[0]).trim();
        return {
            name,
            isSaved: true,
            id,
            parentId: 0,
            orderNum: (index + 1) * 10,
            children: []
        };
    }).filter(e => e.name);
}

/** 递归映射树形数据 */
function mapTreeData(list) {
    return list.map((node, index) => {
        const item = {
            name: node.name || node.label || node.nodeName,
            isSaved: true,
            id: node.id,
            parentId: node.parentId,
            orderNum: (index + 1) * 10,
            children: []
        };
        if (node.children && node.children.length > 0) {
            item.children = mapTreeData(node.children);
        }
        return item;
    });
}

onUnmounted(() => {
    if (sortableInstance) {
        sortableInstance.destroy();
    }
});

/** 深度优先 DFS 递归把树结构拍平为当前视图顺序的一维数组 */
function getFlattenView(list) {
    const res = [];
    const traverse = (arr) => {
        arr.forEach(node => {
            res.push(node);
            if (node.children && node.children.length > 0) {
                traverse(node.children);
            }
        });
    };
    traverse(list);
    return res;
}

/** 在树结构中递归寻找指定 ID 节点的兄弟列表（包含其自身） */
function findSiblings(list, nodeId) {
    if (list.some(item => item.id === nodeId)) {
        return list;
    }
    for (let i = 0; i < list.length; i++) {
        const item = list[i];
        if (item.children && item.children.length > 0) {
            if (item.children.some(child => child.id === nodeId)) {
                return item.children;
            }
            const result = findSiblings(item.children, nodeId);
            if (result) return result;
        }
    }
    return null;
}

/** 初始化拖拽 */
function rowDrop() {
    nextTick(() => {
        const tbody = document.querySelector('.field-table .el-table__body-wrapper tbody');
        if (!tbody) return;

        if (sortableInstance) {
            sortableInstance.destroy();
        }

        sortableInstance = Sortable.create(tbody, {
            handle: '.drag-handle',
            animation: 150,
            onMove: (evt) => {
                // 1. 获取当前拖动行和目标行上绑定的 parentId (data-pid)
                const draggedPid = evt.dragged.querySelector('.field-item-content')?.getAttribute('data-pid');
                const relatedPid = evt.related.querySelector('.field-item-content')?.getAttribute('data-pid');

                // 2. 如果 parentId 不相等，说明属于不同层级或不同父节点，返回 false 阻止拖拽落脚
                if (draggedPid !== relatedPid) {
                    return false;
                }
            },
            onEnd: ({ oldIndex, newIndex }) => {
                if (oldIndex === newIndex) return;

                // 1. 根据原本 DOM 的相对索引找到被拖拽的数据节点
                const flattenRows = getFlattenView(entries.value);
                const dragNode = flattenRows[oldIndex];
                if (!dragNode) return;

                // 2. 找到该节点在树中的同级兄弟数组（siblings）
                const siblings = findSiblings(entries.value, dragNode.id);
                if (!siblings || siblings.length <= 1) return;

                // 3. 获取拖拽完成后，页面上所有行的真实 DOM 元素对应的最新 ID 数组
                const itemElms = Array.from(tbody.querySelectorAll('.field-item-content'));
                const curOrderIds = itemElms.map(el => String(el.getAttribute('data-id')));

                // 4. 根据当前 DOM 里的实际上下先后顺序，对树中对应的兄弟列表进行高精度排序
                siblings.sort((a, b) => {
                    const idxA = curOrderIds.indexOf(String(a.id));
                    const idxB = curOrderIds.indexOf(String(b.id));
                    if (idxA === -1 || idxB === -1) return 0;
                    return idxA - idxB;
                });

                // 5. 排序后，重新为这一组同级兄弟节点全员分配递增的 orderNum 序号（10, 20, 30...）
                siblings.forEach((item, index) => {
                    item.orderNum = (index + 1) * 10;
                });

                // 6. 强制更新 key 重新实例化表格，彻底防止树状 DOM 变形并更新序号展示
                tableKey.value++;
                rowDrop();
            }
        });
    });
}

/** 添加一行 */
function handleAddEntry() {
    if (entries.value.length === 0) {
        proxy.$modal.msgWarning("暂无数据，无法添加");
        return;
    }

    const siblingNode = entries.value[0];
    const nextSort = entries.value.length > 0
        ? Math.max(...entries.value.map(e => e.orderNum || 0)) + 10
        : 10;

    entries.value.push({
        name: '',
        id: Date.now() + Math.random(),
        parentId: siblingNode.parentId !== undefined ? siblingNode.parentId : 0,
        orderNum: nextSort,
        type: categoryType.value,
        isSaved: false,
        children: []
    });
    tableKey.value++;
    rowDrop();
}

/** 添加子项 */
function handleAddSubEntry(row) {
    if (!row.isSaved) {
        proxy.$modal.msgWarning("新添加的节点请先保存，再添加子项");
        return;
    }
    if (!row.children) {
        row.children = [];
    }
    const nextSort = row.children.length > 0
        ? Math.max(...row.children.map(e => e.orderNum || 0)) + 10
        : 10;

    row.children.push({
        name: '',
        id: Date.now() + Math.random(),
        parentId: row.id,
        orderNum: nextSort,
        type: categoryType.value,
        isSaved: false,
        children: []
    });
    tableKey.value++;
    rowDrop();
}

/** 移除一行 */
function handleRemoveEntry(row, index) {
    // 递归查找并删除
    const removeFromTree = (list, id) => {
        for (let i = 0; i < list.length; i++) {
            if (list[i].id === id) {
                list.splice(i, 1);
                return true;
            }
            if (list[i].children && removeFromTree(list[i].children, id)) {
                return true;
            }
        }
        return false;
    };
    removeFromTree(entries.value, row.id);
    tableKey.value++;
    rowDrop();
}

/** 删除一行 */
function handleDeleteEntry(row) {
    proxy.$modal.confirm('确认要删除“' + row.name + '”吗？').then(function () {
        return delCategoryTree(row.id);
    }).then(() => {
        handleRemoveEntry(row);
        proxy.$modal.msgSuccess("删除成功");
    }).catch(() => { });
}
/** 将 AI 返回的字典项拆成独立名称（兼容被拼成一条的逗号分隔文本） */
function flattenDictItems(list) {
    const result = [];
    (list || []).forEach(item => {
        const name = (typeof item === 'string' ? item : (item?.desc || item?.name || item?.label || '')).trim();
        if (!name) {
            return;
        }
        if (/[,，、]/.test(name)) {
            name.split(/[,，、]+/).forEach(part => {
                const n = part.trim();
                if (n) {
                    result.push(n);
                }
            });
        } else {
            result.push(name);
        }
    });
    return result;
}

/** AI 生成建议 */
function handleAiGenerate() {
    const promptId = "149";
    const dialogParams = {
        id: promptId,
        nodeId: props.subsystemId || '',
        columnId: props.field.id || '',
        moduleId: props.module.id || props.module.tempId || '',
    };

    if (openAiDialog) {
        openAiDialog(`为“${props.module.name}-${props.field.name}”生成数据字典建议`, dialogParams, (resultText) => {
            try {
                const jsonMatch = resultText.match(/\{[\s\S]*\}|\[[\s\S]*\]/);
                let list = [];

                if (jsonMatch) {
                    try {
                        const parsed = JSON.parse(jsonMatch[0]);
                        list = Array.isArray(parsed) ? parsed : (parsed.options || parsed.columns || parsed.data || []);
                    } catch (e) {
                        try {
                            const parsed = (new Function(`return ${jsonMatch[0]}`))();
                            list = Array.isArray(parsed) ? parsed : (parsed.options || parsed.columns || parsed.data || []);
                        } catch (e2) {
                            console.warn('AI响应JSON解析异常');
                        }
                    }
                }

                list = flattenDictItems(list);

                // 兜底：如果 JSON 无法解析出列表，则尝试匹配双引号内的内容或按标点符号分割
                if (!list || list.length === 0) {
                    const matches = resultText.match(/"([^"]+)"/g);
                    if (matches) {
                        list = flattenDictItems(matches.map(m => m.replace(/"/g, '')));
                    } else {
                        list = resultText.split(/[,\s，\n、]+/).filter(i => i.trim() && i.length < 20);
                    }
                }

                if (list && list.length > 0) {
                    if (entries.value.length === 0) {
                        proxy.$modal.msgWarning("暂无数据，无法生成");
                        return;
                    }

                    const siblingNode = entries.value[0];

                    // 记录下一个可以被替换的初始占位符索引
                    let placeholderIndex = 0;

                    list.forEach(item => {
                        const name = (typeof item === 'string' ? item : (item.desc || item.name || '')).trim();
                        // 过滤掉无意义字符，并排重（在最外层同级中排重）
                        if (name && name !== '...' && !entries.value.some(e => e.name === name)) {
                            // 查找下一个匹配“分类一/二/三”或“选项一/二/三”或“分类1/2/3”的占位符（在最外层同级中查找）
                            let replaced = false;
                            while (placeholderIndex < entries.value.length) {
                                const entry = entries.value[placeholderIndex];
                                const isPlaceholder = /^(分类|选项)([一二三四五六七八九十]+|[0-9]+)$/.test(entry.name);

                                if (isPlaceholder) {
                                    entry.name = name;
                                    entry.isSaved = false;
                                    replaced = true;
                                    placeholderIndex++; // 移动到下一个位置供下次迭代使用
                                    break;
                                }
                                placeholderIndex++;
                            }

                            // 如果没有找到可替换的占位符，则追加到最外层 entries.value 中
                            if (!replaced) {
                                const nextSort = entries.value.length > 0
                                    ? Math.max(...entries.value.map(e => e.orderNum || 0)) + 10
                                    : 10;
                                entries.value.push({
                                    name,
                                    id: Date.now() + Math.random(),
                                    parentId: siblingNode.parentId !== undefined ? siblingNode.parentId : 0,
                                    orderNum: nextSort,
                                    type: categoryType.value,
                                    isSaved: false,
                                    children: []
                                });
                            }
                        }
                    });
                    tableKey.value++;
                    rowDrop();
                    proxy.$modal.msgSuccess(`已解析出建议项，请保存`);
                }
            } catch (e) {
                console.error('解析失败:', e);
            }
        });
    }
}

/** 确认提交 */
async function handleConfirm() {
    // 拍平树形结构进行保存
    const allNodes = [];
    let globalOrder = 10; // 全局自增序号计数器，确保提交给后端的一维列表中绝无重复的 orderNum

    const flatten = (list, pid) => {
        list.forEach((node) => {
            allNodes.push({
                id: typeof node.id === 'string' ? node.id : null,
                parentId: node.parentId || pid || 0,
                nodeName: node.name,
                categoryType: categoryType.value,
                orderNum: globalOrder, // 使用全局唯一、绝对不重复的自增序号
                status: '0'
            });
            globalOrder += 10; // 依次自增 10，保持完美间隔

            if (node.children && node.children.length > 0) {
                flatten(node.children, typeof node.id === 'string' ? node.id : null);
            }
        });
    };

    flatten(entries.value, 0);

    if (allNodes.length === 0) {
        proxy.$modal.msgWarning("请至少添加一个选项");
        return;
    }
    try {
        const res = await batchSaveCategoryTree(allNodes);
        if (res.code === 200) {
            proxy.$modal.msgSuccess("数据字典已保存至数据库");
            await loadEntries(); // 重新加载以获取后端分配的 ID
        }
    } catch (e) {
        console.error("批量保存字典失败:", e);
        proxy.$modal.msgError("保存失败");
    }
}
</script>

<style scoped>
.adjustment-container {
    padding: 0;
    background: #f0f4ff;
    min-height: calc(100vh - 120px);
}

.subsystem-banner {
    background: #eef3ff;
    padding: 12px 24px;
    border-bottom: 1px solid #dce6f7;
}

.banner-label {
    font-size: 15px;
    font-weight: 700;
    color: #2c3e6b;
}

.global-actions {
    padding: 16px 24px;
    display: flex;
    align-items: center;
    gap: 16px;
    background: #fff;
    border-bottom: 1px solid #f0f4ff;
}

.generate-all-btn {
    background: linear-gradient(90deg, #1890ff 0%, #3a7bd5 100%) !important;
    border: none !important;
    height: 32px;
    padding: 0 15px;
    border-radius: 6px;
    font-size: 13px;
    font-weight: 500;
    color: #fff !important;
    box-shadow: 0 2px 8px rgba(24, 144, 255, 0.25);
    transition: all 0.2s ease;
}

.generate-all-btn:hover {
    box-shadow: 0 4px 12px rgba(24, 144, 255, 0.4);
    transform: translateY(-1px);
}

.module-tabs-wrapper {
    margin: 16px 24px;
    border-radius: 8px;
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.05);
}

.field-table {
    width: 100%;
}

/* ===== 通用表格/树样式 ===== */
:deep(.el-table) {
    --el-table-border-color: #f2f5fc;
    --el-table-header-bg-color: transparent;
}

:deep(.el-table th) {
    background: linear-gradient(90deg, #f2f6ff 0%, #f7faff 100%) !important;
    color: #4a5a80 !important;
    font-weight: 700 !important;
    height: 46px;
    border-bottom: 1px solid #e4ecfb !important;
}

/* 隐藏在Flex容器下由于多个span堆叠容易被压缩或重叠的框架自带缩进标签 */
:deep(.el-table__indent) {
    display: none !important;
}

/* 确保首列单元格内容在弹性盒内水平对齐，适用于所有层级 */
:deep(.el-table__row) {
    .el-table__cell:first-child .cell {
        display: flex;
        align-items: center;
        box-sizing: border-box;
    }
}

/* 精准、稳定控制各深度层级的纯 CSS 累加缩进宽度（每层递增 32px） */
:deep(.el-table__row--level-0) {
    .el-table__cell:first-child .cell {
        padding-left: 0px !important;
    }
}

:deep(.el-table__row--level-1) {
    .el-table__cell:first-child .cell {
        padding-left: 32px !important;
    }
}

:deep(.el-table__row--level-2) {
    .el-table__cell:first-child .cell {
        padding-left: 64px !important;
    }
}

:deep(.el-table__row--level-3) {
    .el-table__cell:first-child .cell {
        padding-left: 96px !important;
    }
}

:deep(.el-table__row--level-4) {
    .el-table__cell:first-child .cell {
        padding-left: 128px !important;
    }
}

:deep(.el-table__row--level-5) {
    .el-table__cell:first-child .cell {
        padding-left: 160px !important;
    }
}

.field-item-content {
    display: flex;
    align-items: center;
    gap: 8px;
    flex: 1;
    /* 占据剩余空间 */
    min-width: 0;
    /* 确保弹性盒可正常收缩，不撑爆父级 */
}

.drag-handle {
    flex-shrink: 0;
}

.field-input {
    flex: 1;
}

:deep(.el-table__row td) {
    padding: 12px 0 !important;
}

:deep(.el-table__expand-icon) {
    color: #3a7bd5 !important;
    font-size: 14px;
    flex-shrink: 0 !important;
}

:deep(.el-table__placeholder) {
    width: 20px;
    flex-shrink: 0 !important;
}



.field-input :deep(.el-input__wrapper) {
    box-shadow: none !important;
    border: 1px solid #dcdfe6;
}

.action-btns {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    gap: 16px;
    /* 增加间距使文字不粘连 */
}

.action-btns :deep(.el-button) {
    padding: 0 !important;
    height: auto !important;
    min-height: auto !important;
    font-weight: 500;
    background: transparent !important;
}

.action-btns :deep(.el-button [class*='el-icon']) {
    margin-right: 2px;
}

.field-status-badge {
    display: inline-flex;
    align-items: center;
    padding: 1px 8px;
    background: #f0f9eb;
    color: #67c23a;
    border: 1px solid #e1f3d8;
    border-radius: 4px;
    font-size: 11px;
    font-weight: 600;
    line-height: 1.4;
}

.bottom-bar {
    position: sticky;
    bottom: -24px;
    /* 为了在容器内置底 */
    left: 0;
    right: 0;
    height: 70px;
    background: #fff;
    display: flex;
    align-items: center;
    padding: 0 40px;
    box-shadow: 0 -2px 10px rgba(0, 0, 0, 0.05);
    z-index: 100;
}

.submit-btn {
    background: #1890ff;
    height: 32px;
    padding: 0 20px;
}

.back-link-btn {
    height: 32px;
    padding: 0 15px;
}
</style>
