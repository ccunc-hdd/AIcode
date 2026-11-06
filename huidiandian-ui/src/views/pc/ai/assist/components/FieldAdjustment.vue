<template>
    <div class="adjustment-container">
        <template v-if="!isDictAdjusting">
            <!-- 顶部子系统横幅 -->
            <div class="subsystem-banner">
                <span class="banner-label">子系统名称：{{ subsystemName }}</span>
            </div>

            <!-- 全局操作区 -->
            <div class="global-actions">
                <el-button plain @click="$emit('back')">
                    <el-icon class="mr4">
                        <Back />
                    </el-icon>
                </el-button>
                <el-button type="primary" size="small" class="generate-all-btn" @click="handleGenerateAllFields">
                    2、请生成“{{ subsystemName }}”各模块的相关字段
                </el-button>
                <el-dropdown trigger="click" style="margin-left: auto;">
                    <el-button class="more-btn secondary-action">
                        更多操作<el-icon class="el-icon--right"><arrow-down /></el-icon>
                    </el-button>
                    <template #dropdown>
                        <el-dropdown-menu>
                            <el-dropdown-item @click="handleGenerateSubsystemFields">请生成“{{ subsystemName
                                }}”各模块字段</el-dropdown-item>
                        </el-dropdown-menu>
                    </template>
                </el-dropdown>
            </div>

            <!-- 模块切换与字段编辑区 -->
            <div class="module-tabs-wrapper">
                <el-tabs v-model="activeTab" class="custom-tabs">
                    <el-tab-pane v-for="mod in localModules" :key="mod.id || mod.tempId" :label="mod.name"
                        :name="String(mod.id || mod.tempId)">

                        <!-- 模块内部操作栏 -->
                        <div class="module-inner-header">
                            <div class="inner-actions">
                                <el-button type="primary" class="inner-action-btn primary-action"
                                    @click="handleGenerateFields(mod)">
                                    1、请生成“{{ mod.name }}”的字段
                                </el-button>
                                <!-- <el-button class="inner-action-btn secondary-action" @click="handleVisualDesign(mod)">
                                    可视化设计
                                </el-button>
                                <el-button class="inner-action-btn secondary-action" @click="handleDesignForm(mod)">
                                    自定义表单
                                </el-button> -->
                                <el-dropdown trigger="click" class="inner-actions-dropdown">
                                    <el-button class="inner-action-btn secondary-action">
                                        更多操作<el-icon class="el-icon--right"><arrow-down /></el-icon>
                                    </el-button>
                                    <template #dropdown>
                                        <el-dropdown-menu>
                                            <el-dropdown-item @click="handleGenerateRelatedFields(mod)">请生成“{{ mod.name
                                                }}”的相关字段</el-dropdown-item>
                                            <el-dropdown-item @click="handleGenerateSelectFields(mod)">请生成“{{ mod.name
                                                }}”的选择类字段</el-dropdown-item>
                                        </el-dropdown-menu>
                                    </template>
                                </el-dropdown>
                            </div>
                        </div>

                        <!-- 字段列表表格 -->
                        <el-table :data="mod.fields || []" class="field-table" header-row-class-name="field-tab-header">
                            <el-table-column label="字段名称" min-width="150">
                                <template #default="scope">
                                    <el-input v-model="scope.row.name" placeholder="请输入名称" class="field-input" />
                                </template>
                            </el-table-column>
                            <el-table-column label="字段英文名称" min-width="100">
                                <template #default="scope">
                                    <el-input v-model="scope.row.columnName" placeholder="请输入英文名称" class="field-input"
                                        :disabled="!scope.row.isNew" />
                                </template>
                            </el-table-column>
                            <el-table-column label="字段类别" min-width="140">
                                <template #default="scope">
                                    <el-select v-model="scope.row.fieldType" placeholder="类别" class="field-select"
                                        :disabled="!scope.row.isNew || scope.row.columnName === 'category_id'">
                                        <el-option v-for="dict in fieldTypeOptions" :key="dict.value"
                                            :label="dict.remark" :value="dict.label" />
                                    </el-select>
                                </template>
                            </el-table-column>
                            <el-table-column label="操作" width="250">
                                <template #default="scope">
                                    <div class="action-cell">
                                        <span v-if="!scope.row.isNew" class="field-status-badge">已添加</span>
                                        <el-button v-if="!scope.row.isNew" size="small" type="danger" plain
                                            class="delete-btn" @click="handleDelete(mod, scope.$index)">删除</el-button>
                                        <el-button v-else size="small" type="danger" plain class="remove-btn"
                                            @click="handleRemove(mod, scope.$index)">移除</el-button>
                                        <el-button v-if="isSelectField(scope.row.fieldType) && !scope.row.isNew"
                                            size="small" type="primary" class="dict-btn"
                                            @click="goDictPage(mod, scope.row)">数据字典</el-button>
                                    </div>
                                </template>
                            </el-table-column>
                        </el-table>
                    </el-tab-pane>
                </el-tabs>
            </div>

            <!-- 底部全局提交 -->
            <div class="bottom-bar">
                <el-button plain size="small" @click="$emit('back')">返回</el-button>
                <el-button type="primary" size="small" :loading="submitLoading"
                    @click="handleConfirmSubmit">保存</el-button>
            </div>
        </template>

        <DictFieldAdjustment v-else :subsystem-name="subsystemName" :subsystem-id="props.subsystem.id"
            :module="currentDictMod" :field="currentDictField" @confirm="handleDictConfirm"
            @back="isDictAdjusting = false" />
    </div>
</template>

<script setup>
import { ref, watch, inject, getCurrentInstance, onMounted } from 'vue';
import { ArrowDown } from '@element-plus/icons-vue';
import { ElMessageBox } from 'element-plus';
import request from '@/utils/request';
import { useRouter, useRoute } from 'vue-router';
import { listPage, addPage } from "@/api/lowCode/page";
import { listModelColumnWithParam, batchSaveModelColumn } from "@/api/lowCode/model";
import DictFieldAdjustment from './DictFieldAdjustment.vue';

const { proxy } = getCurrentInstance();
const router = useRouter();
const route = useRoute();
const openAiDialog = inject('openAiDialog');
const submitLoading = ref(false);

const props = defineProps({
    subsystem: {
        type: Object,
        default: () => ({})
    }
});

const emit = defineEmits(['confirm', 'back']);

// 获取数据字典
const { lc_component_to_mysql_type: fieldTypeOptions } = proxy.useDict('lc_component_to_mysql_type');

const subsystemName = ref('');
const localModules = ref([]);
const activeTab = ref('');

const isDictAdjusting = ref(false);
const currentDictMod = ref({});
const currentDictField = ref({});

/** 判断是否为选择类字段（需要配置数据字典的类型） */
function isSelectField(type) {
    return ['cascader', 'select', 'radio', 'checkbox'].includes(type);
}

/** 按组件类型从字典解析 SQL 物理类型（与字段管理页 lc_component_to_mysql_type 保持一致，未命中则不提交由后端兜底） */
function resolveColumnType(componentType) {
    if (!componentType) return undefined;
    const dict = fieldTypeOptions.value.find(d => d.label === String(componentType).toLowerCase());
    return dict ? dict.value : undefined;
}

// 初始化子系统和模块列表
watch(() => props.subsystem?.id || props.subsystem?.tempId, async (newId, oldId) => {
    if (newId && newId !== oldId) {
        const newVal = props.subsystem;
        subsystemName.value = newVal.name;
        localModules.value = (newVal.children || []).map(m => ({
            ...m,
            fields: []
        }));
        if (localModules.value.length > 0) {
            activeTab.value = String(localModules.value[0].id || localModules.value[0].tempId);
            loadAllModulesFields();
        }
    }
}, { immediate: true });

/** 一次性加载所有模块字段 */
async function loadAllModulesFields() {
    const loadPromises = localModules.value
        .filter(m => m.id)
        .map(m => loadModuleFields(m));
    await Promise.all(loadPromises);
}

/** 加载模块字段 */
async function loadModuleFields(mod) {
    try {
        const res = await listModelColumnWithParam({ tableId: mod.id, columnCategory: "business" });
        if (res.code === 200 && res.data && res.data.records) {
            mod.fields = res.data.records
                .map(col => {
                    const fieldType = col.componentType || 'input';
                    const fieldName = col.columnComment || col.columnName;
                    const relateType = normalizeRelateType(col.relateType);
                    const snapshot = {
                        name: fieldName,
                        columnName: col.columnName,
                        fieldType,
                        columnType: col.columnType,
                        relate: col.relate || '',
                        relateType,
                        selectLimit: col.selectLimit,
                        isList: col.isList,
                        isQuery: col.isQuery,
                        options: col.options || '',
                        optionType: col.optionType
                    };
                    return {
                        id: col.id,
                        name: fieldName,
                        columnName: col.columnName, // 物理列名
                        fieldType,
                        columnType: col.columnType,
                        relate: col.relate || '',
                        relateType,
                        selectLimit: col.selectLimit,
                        isList: col.isList,
                        isQuery: col.isQuery,
                        options: col.options || '',
                        optionType: col.optionType,
                        added: true,
                        isNew: false, // 既有字段
                        original: snapshot
                    };
                });
        }
    } catch (e) {
        proxy.$modal.msgError("加载字段失败");
    }
}

/** 获取当前模块的普通页面 ID，不存在则新建 */
async function getOrCreatePageId(mod) {
    const query = {
        modelId: mod.id,
        pageType: 'page'
    };
    const response = await listPage(query);
    const pages = response.rows || response.data?.records || [];
    if (pages.length > 0) {
        return pages[pages.length - 1].id;
    }
    // 不存在则新建
    const newPage = {
        pageName: (mod.name || mod.tableName) + '-默认页面',
        pageCode: (mod.tableName || 'p' + Date.now()),
        modelId: mod.id,
        pageType: 'page',
        pagePath: mod.tableName + '/index',
        status: '0'
    };
    const addRes = await addPage(newPage);
    return addRes.data?.id || addRes.id;
}

/** 跳转可视化设计 */
async function handleVisualDesign(mod) {
    if (!mod.id) {
        proxy.$modal.msgError("模块信息不完整，无法进入可视化设计");
        return;
    }
    try {
        const pageId = await getOrCreatePageId(mod);
        if (pageId) {
            const path = "/low-code/design/";
            const routeData = router.resolve({ path: path + pageId });
            window.open(routeData.href, '_blank');
        } else {
            proxy.$modal.msgError("无法获取或创建页面 ID");
        }
    } catch (err) {
        console.error("进入可视化设计失败:", err);
        proxy.$modal.msgError("操作失败");
    }
}

/** 全量生成各模块字段 (Prompt: 140) */
async function handleGenerateSubsystemFields() {

    try {
        const promptId = "140";
        const dialogParams = {
            id: promptId,
            nodeId: props.subsystem.id || '',
        };

        openAiDialog(`为子系统“${subsystemName.value}”生成各模块字段建议`, dialogParams, (resultText) => {
            try {
                const jsonMatch = resultText.match(/\{[\s\S]*\}|\[[\s\S]*\]/);
                if (!jsonMatch) return;
                let parsed;
                try {
                    parsed = JSON.parse(jsonMatch[0]);
                } catch (e) {
                    try {
                        parsed = (new Function(`return ${jsonMatch[0]}`))();
                    } catch (jsError) {
                        throw e;
                    }
                }

                if (Array.isArray(parsed)) {
                    parsed.forEach(item => {
                        const moduleName = item.name || item.module;
                        if (moduleName) {
                            const targetMod = localModules.value.find(m => m.name === moduleName || m.tableName === moduleName);
                            if (targetMod) {
                                distributeFields(targetMod, item.columns || [], { convertRelateToText: true });
                            }
                        }
                    });
                    proxy.$modal.msgSuccess("子系统模块字段建议已分发");
                }
            } catch (e) {
                console.error('解析方案字段失败', e);
            }
        });
    } catch (e) {
        console.error('获取提示词失败', e);
    }
}

/** 为整个子系统所有模块生成相关字段 (Prompt: 166) */
async function handleGenerateAllFields() {
    try {
        const promptId = "166";
        const dialogParams = {
            id: promptId,
            nodeId: props.subsystem.id || '',
        };

        openAiDialog(`为子系统“${subsystemName.value}”生成各模块相关字段`, dialogParams, (resultText) => {
            try {
                const jsonMatch = resultText.match(/\{[\s\S]*\}|\[[\s\S]*\]/);
                if (!jsonMatch) return;
                let parsed;
                try {
                    parsed = JSON.parse(jsonMatch[0]);
                } catch (e) {
                    try {
                        parsed = (new Function(`return ${jsonMatch[0]}`))();
                    } catch (jsError) {
                        throw e;
                    }
                }

                if (Array.isArray(parsed)) {
                    parsed.forEach(item => {
                        if (item.module) {
                            const targetMod = localModules.value.find(m => m.name === item.module || m.tableName === item.module);
                            if (targetMod) {
                                distributeFields(targetMod, item.columns || []);
                            }
                        }
                    });
                    proxy.$modal.msgSuccess("全局模块字段建议已生成并分发");
                }
            } catch (e) {
                console.error('解析全局字段失败', e);
            }
        });
    } catch (e) {
        proxy.$modal.msgError("获取提示词失败");
    }
}

/** 为单个模块生成字段 (Prompt: 141) */
async function handleGenerateFields(mod) {
    try {
        const promptId = "141";
        const dialogParams = {
            id: promptId,
            moduleId: mod.id || '',
        };
        // console.log('dialogParams:', dialogParams);

        openAiDialog(`为模块“${mod.name}”生成字段`, dialogParams, (resultText) => {
            try {
                const jsonMatch = resultText.match(/\[[\s\S]*\]/);
                if (!jsonMatch) return;
                let parsed;
                try {
                    parsed = JSON.parse(jsonMatch[0]);
                } catch (e) {
                    try {
                        parsed = (new Function(`return ${jsonMatch[0]}`))();
                    } catch (jsError) {
                        throw e;
                    }
                }

                if (Array.isArray(parsed)) {
                    distributeFields(mod, parsed, { convertRelateToText: true });
                    proxy.$modal.msgSuccess(`已生成 ${parsed.length} 个字段建议`);
                }
            } catch (e) {
                console.error('解析字段失败:', e, resultText);
            }
        });
    } catch (e) {
        console.error('handleGenerateFields error:', e);
        proxy.$modal.msgError("获取提示词失败");
    }
}

/** 为单个模块生成相关字段 (Prompt: 136) */
async function handleGenerateRelatedFields(mod) {
    try {
        const promptId = "136";
        const dialogParams = {
            id: promptId,
            nodeId: props.subsystem.id || '',
            moduleId: mod.id || '',
        };

        openAiDialog(`为模块“${mod.name}”生成相关字段`, dialogParams, (resultText) => {
            try {
                const jsonMatch = resultText.match(/\{[\s\S]*\}|\[[\s\S]*\]/);
                if (!jsonMatch) return;
                let parsed;
                try {
                    parsed = JSON.parse(jsonMatch[0]);
                } catch (e) {
                    try {
                        parsed = (new Function(`return ${jsonMatch[0]}`))();
                    } catch (jsError) {
                        throw e;
                    }
                }

                let columnsArray = [];
                if (Array.isArray(parsed)) {
                    columnsArray = parsed;
                } else if (parsed && Array.isArray(parsed.columns)) {
                    columnsArray = parsed.columns;
                }

                if (columnsArray.length > 0) {
                    distributeFields(mod, columnsArray);
                    proxy.$modal.msgSuccess(`已生成 ${columnsArray.length} 个相关字段建议`);
                }
            } catch (e) {
                console.error('解析相关字段失败:', e, resultText);
            }
        });
    } catch (e) {
        console.error('handleGenerateRelatedFields error:', e);
        proxy.$modal.msgError("获取提示词失败");
    }
}


/** 格式化关联类型 */
function normalizeRelateType(type) {
    return ['insert', 'select'].includes(type) ? type : 'select';
}

/** 为单个模块生成选择类字段 (Prompt: 156) */
async function handleGenerateSelectFields(mod) {
    try {
        const promptId = "156";
        const dialogParams = {
            id: promptId,
            nodeId: props.subsystem.id || '',
            moduleId: mod.id || '',
        };

        openAiDialog(`为模块“${mod.name}”生成选择类字段建议`, dialogParams, (resultText) => {
            try {
                const jsonMatch = resultText.match(/\{[\s\S]*\}|\[[\s\S]*\]/);
                if (!jsonMatch) return;
                let parsed;
                try {
                    parsed = JSON.parse(jsonMatch[0]);
                } catch (e) {
                    try {
                        parsed = (new Function(`return ${jsonMatch[0]}`))();
                    } catch (jsError) {
                        throw e;
                    }
                }

                let columnsArray = [];
                if (Array.isArray(parsed)) {
                    columnsArray = parsed;
                } else if (parsed && Array.isArray(parsed.columns)) {
                    columnsArray = parsed.columns;
                }

                if (columnsArray.length > 0) {
                    distributeFields(mod, columnsArray);
                    proxy.$modal.msgSuccess(`已生成 ${columnsArray.length} 个选择类字段建议`);
                }
            } catch (e) {
                console.error('解析选择类字段失败:', e, resultText);
            }
        });
    } catch (e) {
        console.error('handleGenerateSelectFields error:', e);
        proxy.$modal.msgError("获取提示词失败");
    }
}

/** 是否为相关字段（input-relate）类型 */
function isRelateFieldType(rawType) {
    if (!rawType) return false;
    const type = String(rawType).trim();
    return type === 'input-relate'
        || type === '相关字段'
        || type === '关联选择'
        || type === '关联字段';
}

/** AI 推荐相关字段：选择数量限制，未指定时默认 99 */
function resolveRelateSelectLimit(componentType, explicitLimit) {
    if (!isRelateFieldType(componentType)) {
        return undefined;
    }
    if (explicitLimit != null && explicitLimit !== '') {
        const n = Number(explicitLimit);
        return Number.isFinite(n) && n > 0 ? n : 99;
    }
    return 99;
}

/**
 * 统一字段分发逻辑
 * @param {Object} options.convertRelateToText 模块推荐字段时为 true：相关字段降级为文本；推荐相关字段时不传/false
 */
function distributeFields(targetMod, columns, options = {}) {
    const convertRelateToText = !!options.convertRelateToText;
    const replacedTypes = new Set();
    const initialFieldsLength = targetMod.fields.length;
    columns.forEach(f => {
        let fieldRelate = f.relate || '';
        const columnName = f.name || '';
        const fieldName = typeof f === 'string' ? f : (f.desc || '');

        // 过滤系统内置字段及通用基础字段
        const excludeFields = ['id', 'title', 'summary', 'category_id', 'attachment', 'user_id', 'dept_id', 'unit_id', 'create_time', 'update_time', 'audit_status', 'del_flag'];
        if (excludeFields.includes(columnName.toLowerCase()) || excludeFields.includes(fieldName.toLowerCase())) return;

        const dictEntry = fieldTypeOptions.value.find(d => d.remark === f.type);
        let fieldType = dictEntry ? dictEntry.label : (f.type || 'input');
        let relateType = f.relateType;

        // 模块推荐字段：相关字段转文本，避免误建关联模块（推荐相关字段不受影响）
        if (convertRelateToText && (isRelateFieldType(fieldType) || isRelateFieldType(f.type))) {
            fieldType = 'input';
            fieldRelate = '';
            relateType = '';
        }

        // 默认字段映射逻辑
        const typeToDefaultCol = {
            'input': 'title',
            'textarea': 'summary',
            'upload': 'attachment'
        };
        let defaultColName = typeToDefaultCol[fieldType];

        // 选择类字段统一映射到 category_id
        if (isSelectField(fieldType)) {
            defaultColName = 'category_id';
        }

        if (initialFieldsLength === 4 && defaultColName && !replacedTypes.has(defaultColName)) {
            const defaultField = targetMod.fields.find(ex => ex.columnName === defaultColName);
            if (defaultField && !defaultField.isNew) {
                defaultField.name = fieldName;
                // 增强校验：如果是映射到 category_id，不改变其原本的字段类别，只改变名称和 options
                if (defaultColName !== 'category_id') {
                    defaultField.fieldType = fieldType; // 更新组件类型
                }
                if (defaultColName === 'category_id') {
                    defaultField.options = Array.isArray(f.options) ? f.options.join(',') : (f.options || '');
                    defaultField.optionType = f.optionType || 'text';
                }
                replacedTypes.add(defaultColName);
                return;
            }
        }

        const isExist = targetMod.fields.some(ex =>
            (fieldName && ex.name === fieldName) ||
            (columnName && ex.columnName === columnName)
        );

        if (!isExist) {
            const newField = {
                name: fieldName,
                fieldType: fieldType,
                columnName: columnName,
                relate: fieldRelate,
                relateType: normalizeRelateType(relateType),
                options: Array.isArray(f.options) ? f.options.join(',') : (f.options || ''),
                optionType: f.optionType || (isSelectField(fieldType) ? 'text' : undefined),
                isList: String(f.list || '').trim() === '显示' ? 1 : 0,
                added: false,
                isNew: true
            };
            const selectLimit = resolveRelateSelectLimit(fieldType, f.selectLimit ?? f.select_limit);
            if (selectLimit != null) {
                newField.selectLimit = selectLimit;
            }
            targetMod.fields.push(newField);
        }
    });
}

/** 删除字段 */
function handleRemove(mod, index) {
    mod.fields.splice(index, 1);
}

/** 删除已保存字段 */
async function handleDelete(mod, index) {
    const field = mod.fields[index];
    try {
        const htmlContent = `
            <div style="font-size: 14px; color: #606266; line-height: 1.8;">
                <div style="margin-bottom: 12px; font-weight: bold; color: #303133;">请选择字段“${field.name}”的删除方式：</div>
                <div style="margin-bottom: 12px;">
                    <label style="cursor: pointer; display: flex; align-items: flex-start; gap: 8px;">
                        <input type="radio" name="delType" value="logical" checked style="margin-top: 4px;" />
                        <div>
                            <span style="font-weight: bold; color: #409eff;">逻辑删除</span>
                            <span style="font-size: 12px; color: #909399; display: block;">仅清除低代码配置，保留数据库中的物理字段和数据。</span>
                        </div>
                    </label>
                </div>
                <div>
                    <label style="cursor: pointer; display: flex; align-items: flex-start; gap: 8px;">
                        <input type="radio" name="delType" value="physical" style="margin-top: 4px;" />
                        <div>
                            <span style="font-weight: bold; color: #f56c6c;">物理删除</span>
                            <span style="font-size: 12px; color: #909399; display: block;">同时删除配置以及数据库中的物理字段（不可恢复）。</span>
                        </div>
                    </label>
                </div>
            </div>
        `;

        await ElMessageBox.confirm(htmlContent, '确认删除', {
            confirmButtonText: '确定',
            cancelButtonText: '取消',
            dangerouslyUseHTMLString: true,
            type: 'warning'
        });

        const checkedRadio = document.querySelector('input[name="delType"]:checked');
        const deleteType = checkedRadio ? checkedRadio.value : 'logical';
        const isPhysical = deleteType === 'physical';

        await request({
            url: `/api/lc/model/column/${field.id}`,
            method: 'delete',
            params: {
                isPhysical: isPhysical
            }
        });

        proxy.$modal.msgSuccess("删除成功");
        mod.fields.splice(index, 1);
    } catch (e) {
        if (e !== 'cancel') {
            console.error("删除字段失败", e);
        }
    }
}

/** 跳转自定义表单 */
async function handleDesignForm(mod) {
    if (!mod.id) {
        proxy.$modal.msgWarning("请先保存模型后再进行表单设计");
        return;
    }
    try {
        const response = await listPage({ modelId: mod.id, pageSize: 1, pageType: "form" });
        const pages = response.rows || response.data?.records || [];
        if (pages[0]) {

            const path = "/low-code/design-form/";
            const routeData = router.resolve({ path: path + pages[0].id });
            window.open(routeData.href, '_blank');
        } else {
            proxy.$modal.msgWarning("请先发布模型以生成默认表单");
        }
    } catch (e) {
        proxy.$modal.msgError("跳转失败");
    }
}

/** 判断既有字段相对加载时的快照是否发生变化 */
function isFieldChanged(field) {
    if (!field.original) {
        return true;
    }
    const o = field.original;
    return String(field.name ?? '') !== String(o.name ?? '')
        || String(field.columnName ?? '') !== String(o.columnName ?? '')
        || String(field.fieldType ?? '') !== String(o.fieldType ?? '')
        || String(field.options ?? '') !== String(o.options ?? '')
        || String(field.relate ?? '') !== String(o.relate ?? '')
        || String(field.relateType ?? '') !== String(o.relateType ?? '')
        || String(field.optionType ?? '') !== String(o.optionType ?? '')
        || String(field.isList ?? '') !== String(o.isList ?? '')
        || String(field.isQuery ?? '') !== String(o.isQuery ?? '')
        || String(field.selectLimit ?? '') !== String(o.selectLimit ?? '');
}

/** 提交保存 */
async function handleConfirmSubmit() {
    if (localModules.value.length === 0) return;
    submitLoading.value = true;
    try {
        const allFieldsToSave = [];
        const targetTypes = ['input', 'date', 'datetime', 'time', 'cascader', 'number', 'slider', 'switch', 'rate'];
        localModules.value.forEach(mod => {
            let targetNewFieldCount = 0;
            (mod.fields || []).forEach(f => {
                const isNewField = !f.id || f.isNew;
                // 既有字段未发生任何变更时不提交，避免按组件字典重算物理类型造成误判
                if (!isNewField && !isFieldChanged(f)) {
                    return;
                }
                const type = (f.fieldType || '').toLowerCase();
                const isTargetType = targetTypes.includes(type);
                
                let isListVal = f.isList || 0;
                let isQueryVal = f.isQuery || 0;

                // 新增字段的特殊处理逻辑
                if (isNewField) {
                    if (isTargetType) {
                        isQueryVal = 1; 
                    } else { 
                        isQueryVal = 0;
                    }
                }

                // 既有字段仅在组件类型变化时按字典重算物理类型，否则沿用原类型
                const componentTypeChanged = isNewField || !f.original || f.fieldType !== f.original.fieldType;
                const payload = {
                    id: f.id,
                    tableId: mod.id,
                    columnComment: f.name,
                    columnName: f.columnName,
                    componentType: f.fieldType,
                    columnType: componentTypeChanged ? resolveColumnType(f.fieldType) : f.original.columnType,
                    columnCategory: 'business',
                    relate: f.relate || '',
                    relateType: normalizeRelateType(f.relateType),
                    options: f.options || '',
                    optionType: isNewField
                        ? (f.optionType || (isSelectField(f.fieldType) ? 'text' : undefined))
                        : f.optionType,
                    isList: isListVal,
                    isInsert: 1,
                    isEdit: 1,
                    isDetail: 1,
                    isQuery: isQueryVal,
                    isExport: 0,
                    isImport: 0
                };
                // 新增相关字段默认选择数量 99；既有字段保留原 selectLimit
                const selectLimit = isNewField
                    ? resolveRelateSelectLimit(f.fieldType, f.selectLimit)
                    : (isRelateFieldType(f.fieldType) && f.selectLimit != null ? Number(f.selectLimit) : undefined);
                if (selectLimit != null) {
                    payload.selectLimit = selectLimit;
                }
                allFieldsToSave.push(payload);
            });
        });

        if (allFieldsToSave.length === 0) {
            proxy.$modal.msgWarning("暂无待保存的字段");
            submitLoading.value = false;
            return;
        }

        const res = await batchSaveModelColumn(allFieldsToSave);
        if (res.code === 200) {
            proxy.$modal.msgSuccess('保存成功');
            await loadAllModulesFields();
        }
    } catch (e) {
        console.error('批量保存字段失败', e);
        proxy.$modal.msgError("保存失败");
    } finally {
        submitLoading.value = false;
    }
}

/** 跳转到数据字典管理（嵌入模式） */
function goDictPage(mod, field) {
    currentDictMod.value = mod;
    currentDictField.value = field;
    isDictAdjusting.value = true;
}

/** 处理字典配置完成 */
function handleDictConfirm(options) {
    if (currentDictField.value) {
        currentDictField.value.options = options;
        currentDictField.value.optionType = 'text';
        proxy.$modal.msgSuccess(`“${currentDictField.value.name}”数据字典已更新`);
    }
    isDictAdjusting.value = false;
}
</script>

<style scoped>
.adjustment-container {
    background: #f8faff;
    min-height: 500px;
    display: flex;
    flex-direction: column;
}

.subsystem-banner {
    background: #eef5ff;
    padding: 10px 24px;
    border-bottom: 1px solid #d9e6f9;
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

:deep(.el-button--primary) {
    background: linear-gradient(90deg, #3a7bd5 0%, #5b9ef7 100%) !important;
    border: none !important;
    border-radius: 6px !important;
    box-shadow: 0 3px 10px rgba(58, 123, 213, 0.25) !important;
    font-weight: 500 !important;
    transition: all 0.2s ease;
}

:deep(.el-button--primary:hover) {
    box-shadow: 0 5px 15px rgba(58, 123, 213, 0.35) !important;
    transform: translateY(-1px);
}

.more-btn {
    height: 34px !important;
    padding: 0 16px !important;
    font-size: 13px !important;
    border-radius: 6px !important;
    color: #4a5a80;
    border-color: #dce6f7;
}

.more-btn:hover {
    background-color: #f5f8ff !important;
    border-color: #1890ff !important;
    color: #1890ff !important;
}

.module-tabs-wrapper {
    flex: 1;
    background: #fff;
    padding: 0 24px;
}

:deep(.custom-tabs .el-tabs__header) {
    margin: 0;
    background: #f0f4fa;
    border-radius: 6px 6px 0 0;
    padding: 2px 4px 0;
    border: 1px solid #e4ecfb;
}

:deep(.custom-tabs .el-tabs__nav-wrap::after) {
    display: none;
}

:deep(.custom-tabs .el-tabs__item) {
    height: 44px;
    line-height: 44px;
    font-size: 14px;
    color: #606266;
    padding: 0 24px !important;
    transition: all 0.3s cubic-bezier(0.645, 0.045, 0.355, 1);
    margin-right: 4px;
    border-radius: 4px 4px 0 0;
}

:deep(.custom-tabs .el-tabs__item:hover) {
    color: #409eff;
    background: rgba(255, 255, 255, 0.6);
}

:deep(.custom-tabs .el-tabs__item.is-active) {
    color: #1890ff;
    background: #fff;
    font-weight: 700;
    box-shadow: 0 -2px 10px rgba(0, 0, 0, 0.03);
    position: relative;
}

:deep(.custom-tabs .el-tabs__active-bar) {
    height: 3px;
    border-radius: 3px;
    background-color: #1890ff;
}

.module-inner-header {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    padding: 16px 20px;
    background: #fdfefe;
    border: 1px solid #e4ecfb;
    border-top: none;
}

.inner-actions {
    display: flex;
    align-items: center;
    gap: 10px;
}

.inner-action-btn {
    height: 32px !important;
    padding: 0 16px !important;
    font-size: 13px !important;
    border-radius: 6px !important;
    transition: all 0.2s ease !important;
    border-width: 1px !important;
}

.primary-action {
    background: linear-gradient(90deg, #1890ff 0%, #3a7bd5 100%) !important;
    border: none !important;
    color: #fff !important;
    box-shadow: 0 2px 8px rgba(24, 144, 255, 0.25);
}

.primary-action:hover {
    box-shadow: 0 4px 12px rgba(24, 144, 255, 0.4);
    transform: translateY(-1px);
}

.secondary-action {
    background: #fff !important;
    border-color: #d1e2ff !important;
    color: #1890ff !important;
}

.secondary-action:hover {
    background: #f0f7ff !important;
    border-color: #1890ff !important;
    box-shadow: 0 2px 8px rgba(58, 123, 213, 0.1);
}

.inner-actions-dropdown {
    display: inline-flex;
}

.field-table {
    border: 1px solid #e4ecfb;
    border-top: none;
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
    background: #fdfefe;
    border: 1px solid #e4ecfb;
    border-radius: 4px;
}

.field-select :deep(.el-input__wrapper) {
    box-shadow: none !important;
    background: #fdfefe;
    border: 1px solid #e4ecfb;
}

.field-status-badge {
    display: inline-flex;
    align-items: center;
    padding: 2px 10px;
    background: #f0f9eb;
    color: #67c23a;
    border: 1px solid #e1f3d8;
    border-radius: 12px;
    font-size: 11px;
    font-weight: 600;
    line-height: normal;
    margin-right: 12px;
    text-shadow: 0 1px 0 rgba(255, 255, 255, 0.4);
}

.field-status-badge::before {
    content: '';
    width: 5px;
    height: 5px;
    background: #67c23a;
    border-radius: 50%;
    margin-right: 6px;
    box-shadow: 0 0 4px rgba(103, 194, 58, 0.5);
}

.bottom-bar {
    padding: 20px 40px;
    background: #fff;
    border-top: 1px solid #f0f4ff;
    display: flex;
    justify-content: flex-end;
    gap: 12px;
}

.action-cell {
    display: flex;
    align-items: center;
}

.delete-btn,
.remove-btn,
.dict-btn {
    padding: 4px 12px !important;
    height: 28px !important;
    border-radius: 6px !important;
}

.dict-btn {
    margin-left: 8px !important;
}
</style>
