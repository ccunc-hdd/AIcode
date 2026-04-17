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
            <el-table :data="entries" class="field-table" header-row-class-name="field-tab-header"
                row-key="id" default-expand-all :tree-props="{ children: 'children', hasChildren: 'hasChildren' }">  
                <el-table-column label="分选项名称" prop="name">
                    <template #default="scope">
                        <div class="field-item-content">
                            <el-icon class="drag-handle" style="cursor: move; color: #909399;"><Rank /></el-icon>
                            <el-input v-model="scope.row.name" placeholder="请输入分选项名称" class="field-input" />
                        </div>
                    </template>
                </el-table-column>
                <el-table-column label="操作" width="220" align="right">
                    <template #default="scope">
                        <div class="action-btns">
                            <el-button link type="primary" @click="handleAddSubEntry(scope.row)">添加子项</el-button>
                            <span v-if="scope.row.isSaved" class="field-status-badge">已添加</span>
                            <el-button link  v-if="scope.row.isSaved"  type="danger" @click="handleDeleteEntry(scope.row, scope.$index)">删除</el-button>
                            <el-button link v-else type="danger" @click="handleRemoveEntry(scope.row, scope.$index)">移除</el-button>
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
let sortableInstance = null;

const categoryType = computed(() => {
    return (props.module.tableName || '') + '_' + (props.field.columnName || '');
});

onMounted(async () => {
    await loadEntries();
});

/** 加载字典条目数据 */
async function loadEntries() {
    if (props.field) {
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
    }

    const initialOptions = props.field.options || '';
    if (initialOptions) {
        entries.value = initialOptions.split(',').map((name, index) => ({
            name,
            isSaved: true,
            id: 'temp_' + Date.now() + index,
            parentId: 0,
            orderNum: (index + 1) * 10
        }));
        rowDrop();
    }
}

/** 递归映射树形数据 */
function mapTreeData(list) {
    return list.map((node, index) => {
        const item = {
            name: node.name || node.nodeName,
            isSaved: true,
            id: node.id,
            parentId: node.parentId,
            orderNum: (index + 1) * 10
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
            onEnd: ({ oldIndex, newIndex }) => {
                if (oldIndex === newIndex) return;
                
                // 更新数组顺序
                const targetRow = entries.value.splice(oldIndex, 1)[0];
                entries.value.splice(newIndex, 0, targetRow);
                
                // 重新分配排序值
                entries.value.forEach((item, index) => {
                    item.orderNum = (index + 1) * 10;
                });
            }
        });
    });
}

/** 添加一行 */
function handleAddEntry() {
    const nextSort = entries.value.length > 0 
        ? Math.max(...entries.value.map(e => e.orderNum || 0)) + 10 
        : 10;

    entries.value.push({ 
        name: '', 
        id:  Date.now(),
        parentId: entries.value.length > 0?entries.value[0].parentId:0, 
        orderNum: nextSort, 
        type: categoryType.value, 
        isSaved: false 
    });
}

/** 添加子项 */
function handleAddSubEntry(row) {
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
        isSaved: false
    });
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
}

/** 删除一行 */
function handleDeleteEntry(row) {
    proxy.$modal.confirm('确认要删除“' + row.name + '”吗？').then(function() {
        return delCategoryTree(row.id);
    }).then(() => {
        handleRemoveEntry(row);
        proxy.$modal.msgSuccess("删除成功");
    }).catch(() => {});
}
/** AI 生成建议 */
function handleAiGenerate() {
    const promptId = "149";
    const dialogParams = {
        id: promptId,
        id: props.subsystemId || '',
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

                // 兜底：如果 JSON 无法解析出列表，则尝试匹配双引号内的内容或按标点符号分割
                if (!list || list.length === 0) {
                    const matches = resultText.match(/"([^"]+)"/g);
                    if (matches) {
                        list = matches.map(m => m.replace(/"/g, ''));
                    } else {
                        list = resultText.split(/[,\s，\n、]+/).filter(i => i.trim() && i.length < 20);
                    }
                }

                if (list && list.length > 0) {
                    const commonPid = entries.value.length > 0 ? entries.value[0].parentId : 0;
                    
                    // 记录下一个可以被替换的初始占位符索引
                    let placeholderIndex = 0;
                    
                    list.forEach(item => {
                        const name = (typeof item === 'string' ? item : (item.desc || item.name || '')).trim();
                        // 过滤掉无意义字符，并排重
                        if (name && name !== '...' && !entries.value.some(e => e.name === name)) {
                            // 查找下一个匹配“分类一/二/三”或“选项一/二/三”或“分类1/2/3”的占位符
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

                            // 如果没有找到可替换的占位符，则追加
                            if (!replaced) {
                                const nextSort = entries.value.length > 0 
                                    ? Math.max(...entries.value.map(e => e.orderNum || 0)) + 10 
                                    : 10;
                                entries.value.push({ 
                                    name, 
                                    parentId: commonPid,
                                    orderNum: nextSort,
                                    type: categoryType.value,
                                    isSaved: false 
                                });
                            }
                        }
                    });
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
    const flatten = (list, pid) => {
        list.forEach((node, index) => {
            allNodes.push({
                id: typeof node.id === 'string' ? node.id : null,
                parentId: node.parentId||pid || 0,
                nodeName: node.name,
                categoryType: categoryType.value,
                orderNum: (index + 1) * 10,
                status: '0'
            });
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

/* 确保自定义内容在展开图标右侧 */
:deep(.el-table__row--level-0), 
:deep(.el-table__row--level-1),
:deep(.el-table__row--level-2) {
    .el-table__cell:first-child .cell {
        display: flex;
        align-items: center;
    }
}

.field-item-content {
    display: flex;
    align-items: center;
    gap: 8px;
    flex: 1; /* 占据剩余空间 */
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
}

:deep(.el-table__placeholder) {
    width: 20px;
}

:deep(.el-table__indent) {
    padding-left: 16px !important;
}

.field-input :deep(.el-input__wrapper) {
    box-shadow: none !important;
    border: 1px solid #dcdfe6;
}

.action-btns {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    gap: 16px; /* 增加间距使文字不粘连 */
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
    bottom: -24px; /* 为了在容器内置底 */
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
