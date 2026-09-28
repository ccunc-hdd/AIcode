<template>
    <div class="recommend-container">
        <div class="content-search-bar">
            <span class="system-name-label">系统名称：{{ moduleKeyword || '智能低代码平台' }}</span>
            <el-button type="primary" size="small" class="batch-exec-btn" @click="handleBatchDesignFields">
                批量设计字段
            </el-button>
        </div>
        <div class="recommend-panel">
            <!-- 推荐列表视图 -->
            <template v-if="!isAdjusting">

                <el-table :data="subsystemList" v-loading="moduleLoading"
                    :row-key="row => row.id ? (row.nodeType + '_' + row.id) : ('new_' + row.tempId)" 
                    class="ai-tree-table" :tree-props="{ children: 'children', hasChildren: 'hasChildren' }"
                    header-row-class-name="table-header">
                    <el-table-column label="子系统和模块" prop="name" min-width="300">
                        <template #default="scope">
                            <div class="subsystem-row">
                                <span class="row-name">{{ scope.row.name }}</span>
                            </div>
                        </template>
                    </el-table-column>
                    <el-table-column label="类别" prop="nodeType" width="100">
                        <template #default="scope">
                            <el-tag size="small" :type="scope.row.nodeType === '1' ? '' : 'success'">
                                {{ scope.row.nodeType === '1' ? '子系统' : '模块' }}
                            </el-tag>
                        </template>
                    </el-table-column>
                    <el-table-column label="操作" width="220" align="left">
                        <template #default="scope">
                            <el-button v-if="scope.row.nodeType === '1'" type="primary" size="small" class="adjust-btn"
                                @click="handleEnterAdjustment(scope.row)">智能调整模块字段</el-button>
                            <template v-else>
                                <el-button size="small" type="primary" class="edit-link-btn"
                                    @click="handleDesignForm(scope.row)">字段管理</el-button>
                                <el-button size="small" type="success" class="design-form-btn"
                                    @click="handleVisualColumn(scope.row)">表单设计器</el-button>
                            </template>
                        </template>
                    </el-table-column>
                </el-table>
            </template>

            <!-- 智能调整视图 -->
            <FieldAdjustment v-else :subsystem="currentSubsystem" @back="isAdjusting = false"
                @confirm="isAdjusting = false" />
        </div>

        <!-- 批量执行组件 -->
        <BatchAutoExecute ref="batchExecRef" />
    </div>
</template>

<script setup>
import { ref, getCurrentInstance, inject } from 'vue';
import { useRouter } from 'vue-router';
import { listPage } from "@/api/lowCode/page";
import { getAppPath } from '@/utils/huidiandian';
import FieldAdjustment from './FieldAdjustment.vue';
import BatchAutoExecute from './BatchAutoExecute.vue';
import request from '@/utils/request';
import { batchSaveModelColumn, listModelColumnWithParam } from "@/api/lowCode/model";

const { proxy } = getCurrentInstance();
const router = useRouter();
const openAiDialog = inject('openAiDialog');

// 组件类型 → SQL 物理类型字典（与字段管理页 lc_component_to_mysql_type 保持一致）
const { lc_component_to_mysql_type: fieldTypeOptions } = proxy.useDict('lc_component_to_mysql_type');

// 中文类型 → 标准组件类型映射
const chineseTypeMap = {
    '文本': 'input',
    '输入': 'input',
    '单行文本': 'input',
    '多行文本': 'textarea',
    '大文本': 'textarea',
    '数字': 'number',
    '整数': 'number',
    '选项': 'select',
    '下拉选择': 'select',
    '下拉选择器': 'select',
    '级联': 'cascader',
    '级联选择': 'cascader',
    '级联选择器': 'cascader',
    '复选框': 'checkbox',
    '多选': 'checkbox',
    '多选框': 'checkbox',
    '单选框': 'radio',
    '单选': 'radio',
    '日期': 'date',
    '日期时间': 'datetime',
    '时间': 'time',
    '日期范围': 'daterange',
    '范围选择': 'daterange',
    '文件上传': 'upload',
    '附件上传': 'upload',
    '图片上传': 'upload-image',
    '图片': 'upload-image',
    '开关': 'switch',
    '滑块': 'slider',
    '评分': 'rate',
    '城市选择': 'cascader',
    '省市区选择': 'cascader',
    '地址选择': 'cascader',
    '颜色': 'color-picker',
    '颜色选择': 'color-picker',
    '富文本': 'editor',
    '富文本编辑器': 'editor',
    '相关字段': 'input-relate',
    '关联选择': 'input-relate',
    '关联字段': 'input-relate',
    '相关用户': 'relate-user',
    '用户选择': 'relate-user',
    '所属部门': 'relate-dept',
    '部门选择': 'relate-dept',
    '部门级联': 'relate-dept',
};

const props = defineProps({
    moduleKeyword: String,
    subsystemList: Array,
    fieldLoading: Boolean
});

const isAdjusting = ref(false);
const currentSubsystem = ref(null);
const batchExecRef = ref(null);

function handleEnterAdjustment(row) {
    currentSubsystem.value = row;
    isAdjusting.value = true;
}

async function handleDesignForm(row) {
    router.push(getAppPath("/columns/model/column/" + row.id));
}

async function handleVisualColumn(row) {
    router.push(getAppPath("/columns/model/visualColumn/" + row.id));
}

/** 批量设计字段 */
async function handleBatchDesignFields() {
    if (!props.subsystemList || props.subsystemList.length === 0) {
        proxy.$modal.msgWarning('暂无可处理的子系统');
        return;
    }

    // 打开批量执行弹窗
    if (batchExecRef.value) {
        batchExecRef.value.batchDialogVisible = true;
        batchExecRef.value.addExecuteStep('开始执行推荐子系统模块字段自动操作！', 'running');
    }

    try {
        await batchAutoExecute_3();
    } catch (error) {
        if (!error.message.includes('任务已终止')) {
            const errMsg = error.message || '未知异常';
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('批量推荐子系统模块字段执行失败：' + errMsg, 'error');
                batchExecRef.value.addOrUpdateDynamicContent('执行异常信息', errMsg, 'error');
            }
            proxy.$modal.msgError('批量执行失败：' + errMsg);
            console.error('批量执行异常：', error);
        }
    }
}

/** 批量自动执行_字段 */
async function batchAutoExecute_3() {
    if (batchExecRef.value) {
        batchExecRef.value.batchTaskStatus = 'running';
        batchExecRef.value.batchCurrentIndex = 0;
    }

    try {
        // 校验subsystemList有效性
        if (!props.subsystemList || props.subsystemList.length === 0) {
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('subsystemList为空，无模块可处理', 'error');
            }
            return;
        }

        // 遍历subsystemList执行智能调整+字段生成
        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('开始遍历subsystemList，执行智能调整模块字段', 'running');
        }

        for (let i = 0; i < props.subsystemList.length; i++) {
            if (batchExecRef.value) {
                batchExecRef.value.batchCurrentIndex = i;
                await batchExecRef.value.waitIfPaused();
            }

            const treeItem = props.subsystemList[i];

            // 子系统名称为“系统管理”时不进行处理
            if (treeItem.name === '系统管理') {
                if (batchExecRef.value) {
                    batchExecRef.value.addExecuteStep('子系统【' + treeItem.name + '】 - 系统管理模块不处理，跳过', 'warning');
                }
                continue;
            }

            // 仅处理包含子模块的子系统（有children属性）
            if (treeItem.children && treeItem.children.length > 0) {
                // 子系统级日志
                if (batchExecRef.value) {
                    batchExecRef.value.addExecuteStep('开始处理子系统【' + treeItem.name + '】 - 执行智能调整模块字段', 'running');
                }

                // 获取当前子系统的所有模块
                const modules = treeItem.children.filter(m => m.nodeType === '2');

                if (modules.length === 0) {
                    if (batchExecRef.value) {
                        batchExecRef.value.addExecuteStep('处理子系统【' + treeItem.name + '】时，无模块列表可处理', 'error');
                    }
                    continue;
                }

                // 遍历当前子系统的模块列表，生成模块字段
                if (batchExecRef.value) {
                    batchExecRef.value.addExecuteStep('开始遍历【' + treeItem.name + '】的模块列表，生成各模块字段', 'running');
                }

                for (let index = 0; index < modules.length; index++) {
                    if (batchExecRef.value) {
                        await batchExecRef.value.waitIfPaused();
                    }

                    const moduleItem = modules[index];

                    // 模块级日志补充状态
                    if (batchExecRef.value) {
                        batchExecRef.value.addExecuteStep('处理模块【' + moduleItem.name + '】 - 准备生成字段', 'running');
                    }

                    // 检查模块是否需要生成字段（仅当只有title,summary,category_id,attachment时才需要）
                    const needFields = await checkModuleNeedsFields(moduleItem);
                    if (!needFields) {
                        if (batchExecRef.value) {
                            batchExecRef.value.addExecuteStep('模块【' + moduleItem.name + '】 - 已有自定义字段，跳过', 'warning');
                        }
                        continue;
                    }

                    // 为模块生成字段（Prompt: 141）
                    await generateModuleFields(moduleItem);

                    // 等待接口响应
                    await new Promise(resolve => setTimeout(resolve, 200));

                    if (batchExecRef.value) {
                        batchExecRef.value.addExecuteStep('模块【' + moduleItem.name + '】 - 字段生成完成', 'success');
                    }
                }

                // 生成当前子系统的模块相关字段（Prompt: 166）
                if (batchExecRef.value) {
                    batchExecRef.value.addExecuteStep('开始生成子系统【' + treeItem.name + '】 - 各模块的相关字段', 'running');
                }

                await generateSubsystemRelatedFields(treeItem);

                // 等待提交完成
                await new Promise(resolve => setTimeout(resolve, 300));

                if (batchExecRef.value) {
                    batchExecRef.value.addExecuteStep('处理子系统【' + treeItem.name + '】 - 智能调整+字段生成+相关字段全部完成', 'success');
                }
            }
        }

        // 全量执行完成
        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('推荐子系统模块字段自动操作全部执行完成！', 'success');
            proxy.$modal.msgSuccess('批量执行完成');
        }
    } catch (error) {
        if (batchExecRef.value && error.message.includes('任务已终止')) return;

        const errMsg = error.message || '未知异常';
        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('批量推荐子系统模块字段执行失败：' + errMsg, 'error');
            batchExecRef.value.addOrUpdateDynamicContent('执行异常信息', errMsg, 'error');
        }
        throw error;
    }
}

/** 检查模块是否需要生成字段（仅当只有title,summary,category_id,attachment时才需要推荐字段） */
async function checkModuleNeedsFields(mod) {
    try {
        const res = await listModelColumnWithParam({ tableId: mod.id, columnCategory: "business" });
        if (res.code === 200 && res.data && res.data.records) {
            const fields = res.data.records;
            // 系统内置字段名
            const basicFields = ['title', 'summary', 'category_id', 'attachment'];

            // 检查是否有非内置业务字段
            const hasCustomFields = fields.some(f => {
                const colName = (f.columnName || '').toLowerCase();
                const colComment = (f.columnComment || '').toLowerCase();
                return !basicFields.includes(colName) && !basicFields.includes(colComment);
            });

            return !hasCustomFields;
        }
        // 没有数据则说明需要生成
        return true;
    } catch (e) {
        console.warn('检查模块字段失败，默认执行生成:', e);
        return true;
    }
}

/** 为模块生成字段 */
async function generateModuleFields(mod) {
    try {
        const promptId = "141";

        // 第一步：获取提示词
        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - 获取提示词', 'running');
        }

        const promptRes = await request({
            url: '/ai/prompt/detail',
            method: 'get',
            params: {
                id: promptId,
                moduleId: mod.id || '',
            }
        });

        if (!promptRes.content) {
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - 获取提示词失败', 'error');
            }
            return;
        }

        const promptContent = promptRes.content;

        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - 提示词获取成功', 'success');
            batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - 调用AI接口生成字段', 'running');
        }

        // 第二步：调用AI接口
        const resultText = await callAiApi(promptContent);

        if (!resultText || resultText.trim() === "") {
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - AI返回内容为空', 'error');
            }
            return;
        }

        // 第三步：解析并应用字段（模块推荐字段：相关字段降级为文本，避免误建关联模块）
        const fields = convertRelateFieldsToText(parseAndApplyFields(mod, resultText));

        if (fields && fields.length > 0) {
            // 第四步：执行提交保存
            await saveModuleFields(mod, fields);
        }

        if (batchExecRef.value) {
            batchExecRef.value.addOrUpdateDynamicContent('处理后提交内容（' + mod.name + '）', resultText, 'normal');
            batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - AI返回内容处理完成', 'success');
        }
    } catch (e) {
        console.error('generateModuleFields error:', e);
        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - 生成字段失败: ' + e.message, 'error');
        }
    }
}

/**
 * 保存模块字段到数据库
 * 参考 FieldAdjustment.vue 的 handleConfirmSubmit 提交逻辑
 */
async function saveModuleFields(mod, parsedFields) {
    if (!mod.id || !parsedFields || parsedFields.length === 0) {
        return;
    }

    if (batchExecRef.value) {
        batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - 正在提交保存字段...', 'running');
    }

    try {
        // 获取该模块已有的业务字段（包含系统内置字段）
        let existingFields = [];
        try {
            const res = await listModelColumnWithParam({ tableId: mod.id, columnCategory: "business" });
            if (res.code === 200 && res.data && res.data.records) {
                existingFields = res.data.records;
            }
        } catch (e) {
            console.warn('获取已有字段失败，仅保存新增字段:', e);
        }

        // 构建提交数据
        const targetTypes = ['input', 'date', 'datetime', 'time', 'cascader', 'number', 'slider', 'switch', 'rate'];
        const allFieldsToSave = [];

        // 找出需要替换系统字段的AI字段
        // 第一个文本字段替换"标题"(title)
        // 第一个多行文本字段替换"摘要"(summary)
        // 第一个选择类字段替换"类别"(category_id)
        // 第一个附件字段替换"附件"(attachment)

        // 类型分类
        const textType = ['input', '文本', '输入'];
        const textareaType = ['textarea', '多行文本'];
        const selectType = ['select', 'radio', 'checkbox', 'cascader', '选项', '单选', '多选', '级联'];
        const uploadType = ['upload', 'upload-image', '文件上传', '图片上传'];

        // 查找需要替换系统字段的AI字段
        let firstTextField = null;
        let firstTextareaField = null;
        let firstSelectField = null;
        let firstUploadField = null;

        for (const f of parsedFields) {
            const rawType = f.type || f.fieldType || 'input';
            const fieldType = mapChineseType(rawType);
            const type = (fieldType || '').toLowerCase();
            const rawTypeLower = String(rawType).toLowerCase();

            if (!firstTextField && (textType.includes(type) || textType.includes(rawTypeLower))) {
                firstTextField = f;
            } else if (!firstTextareaField && (textareaType.includes(type) || textareaType.includes(rawTypeLower))) {
                firstTextareaField = f;
            } else if (!firstSelectField && (selectType.includes(type) || selectType.includes(rawTypeLower))) {
                firstSelectField = f;
            } else if (!firstUploadField && (uploadType.includes(type) || uploadType.includes(rawTypeLower))) {
                firstUploadField = f;
            }

            // 全部找到后提前退出
            if (firstTextField && firstTextareaField && firstSelectField && firstUploadField) {
                break;
            }
        }

        // 先将已有字段加入提交列表，同时检查是否需要替换系统字段
        let targetNewFieldCount = existingFields.filter(f => targetTypes.includes((f.componentType || '').toLowerCase())).length;

        existingFields.forEach(f => {
            const colName = (f.columnName || '').toLowerCase();
            let needReplace = false;
            let replaceField = null;

            // 根据字段名判断是否为系统字段并进行替换
            if (colName === 'title' && firstTextField) {
                needReplace = true;
                replaceField = firstTextField;
                firstTextField = null; // 已使用，避免重复替换
                if (batchExecRef.value) {
                    batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - 将AI文本字段替换系统"标题"字段', 'running');
                }
            } else if (colName === 'summary' && firstTextareaField) {
                needReplace = true;
                replaceField = firstTextareaField;
                firstTextareaField = null;
                if (batchExecRef.value) {
                    batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - 将AI多行文本字段替换系统"摘要"字段', 'running');
                }
            } else if (colName === 'category_id' && firstSelectField) {
                needReplace = true;
                replaceField = firstSelectField;
                firstSelectField = null;
                if (batchExecRef.value) {
                    batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - 将AI选择字段替换系统"类别"字段', 'running');
                }
            } else if (colName === 'attachment' && firstUploadField) {
                needReplace = true;
                replaceField = firstUploadField;
                firstUploadField = null;
                if (batchExecRef.value) {
                    batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - 将AI附件字段替换系统"附件"字段', 'running');
                }
            }

            let fieldDesc = f.columnComment || f.columnName;
            let fieldName = f.columnName;
            let componentType = f.componentType || 'input';
            let options = f.options || '';
            let relate = f.relate || '';
            let relateType = normalizeRelateType(f.relateType);

            // 如果需要替换，使用AI字段的数据
            if (needReplace && replaceField) {
                fieldDesc = replaceField.desc || replaceField.columnComment || fieldDesc;
                fieldName = replaceField.name || replaceField.columnName || fieldName;
                componentType = mapChineseType(replaceField.type || replaceField.fieldType || componentType);
                options = Array.isArray(replaceField.options) ? replaceField.options.join(',') : (replaceField.options || options);
                relate = replaceField.relate || relate;
                relateType = normalizeRelateType(replaceField.relateType || relateType);
            }

            const existingPayload = {
                id: f.id,
                tableId: mod.id,
                columnComment: fieldDesc,
                columnName: fieldName,
                componentType: componentType,
                columnType: resolveColumnType(componentType),
                columnCategory: 'business',
                relate: relate,
                relateType: relateType,
                options: options,
                optionType: resolveOptionType(componentType, needReplace && replaceField ? replaceField.optionType : f.optionType),
                isList: f.isList || 0,
                isInsert: 1,
                isEdit: 1,
                isDetail: 1,
                isQuery: f.isQuery || 0,
                isExport: 0,
                isImport: 0
            };
            const existingSelectLimit = resolveRelateSelectLimit(
                componentType,
                needReplace && replaceField
                    ? (replaceField.selectLimit ?? replaceField.select_limit)
                    : (f.selectLimit ?? f.select_limit)
            );
            if (existingSelectLimit != null) {
                existingPayload.selectLimit = existingSelectLimit;
            }
            allFieldsToSave.push(existingPayload);
        });

        // 将AI生成的新字段加入（排除已用于替换的字段）
        parsedFields.forEach(f => {
            // AI返回字段格式:
            //   f.name = "resource_name"  → 英文字段名，用作 columnName
            //   f.desc = "资源名称"       → 中文描述，用作 columnComment
            //   f.type = "文本"           → 中文类型，需映射为标准组件类型
            const fieldDesc = f.desc || f.columnComment || '';
            const fieldName = f.name || f.columnName || '';

            // 过滤系统内置字段
            const excludeFields = ['id', 'title', 'summary', 'category_id', 'attachment', 'user_id', 'dept_id', 'unit_id', 'create_time', 'update_time', 'audit_status', 'del_flag'];
            if (excludeFields.includes(fieldName.toLowerCase()) || excludeFields.includes(fieldDesc.toLowerCase())) {
                return;
            }

            // 检查是否已存在（避免重复）
            const isExist = existingFields.some(ex =>
                (f.relate && ex.relate === f.relate) ||
                (fieldDesc && ex.columnComment === fieldDesc) ||
                (fieldName && ex.columnName === fieldName)
            );
            if (isExist) return;

            // 类型映射：中文 → 标准组件类型
            const rawType = f.type || f.fieldType || 'input';
            const fieldType = mapChineseType(rawType);
            const type = (fieldType || '').toLowerCase();
            const isTargetType = targetTypes.includes(type);

            let isListVal = 0;
            let isQueryVal = 0;

            if (isTargetType) {
                isQueryVal = 1;
                if (targetNewFieldCount < 5) {
                    isListVal = 1;
                    targetNewFieldCount++;
                }
            }

            const newPayload = {
                id: null,
                tableId: mod.id,
                columnComment: fieldDesc,
                columnName: fieldName,
                componentType: fieldType,
                columnType: resolveColumnType(fieldType),
                columnCategory: 'business',
                relate: f.relate || '',
                relateType: normalizeRelateType(f.relateType),
                options: Array.isArray(f.options) ? f.options.join(',') : (f.options || ''),
                optionType: resolveOptionType(fieldType, f.optionType),
                isList: isListVal,
                isInsert: 1,
                isEdit: 1,
                isDetail: 1,
                isQuery: isQueryVal,
                isExport: 0,
                isImport: 0
            };
            const newSelectLimit = resolveRelateSelectLimit(fieldType, f.selectLimit ?? f.select_limit);
            if (newSelectLimit != null) {
                newPayload.selectLimit = newSelectLimit;
            }
            allFieldsToSave.push(newPayload);
        });

        if (allFieldsToSave.length === 0) {
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - 无待保存字段', 'warning');
            }
            return;
        }

        // 执行批量保存
        const res = await batchSaveModelColumn(allFieldsToSave);
        if (res.code === 200) {
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - 字段保存成功', 'success');
            }
        } else {
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - 字段保存失败: ' + (res.msg || '未知错误'), 'error');
            }
        }
    } catch (e) {
        console.error('保存字段失败:', e);
        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('模块【' + mod.name + '】 - 保存字段异常: ' + e.message, 'error');
        }
    }
}

/** 将中文类型转换为标准组件类型 */
function mapChineseType(chineseType) {
    if (!chineseType) return 'input';
    return chineseTypeMap[chineseType] || chineseType;
}

/** 按组件类型从字典解析 SQL 物理类型（与字段管理页 lc_component_to_mysql_type 保持一致，未命中则不提交由后端兜底） */
function resolveColumnType(componentType) {
    if (!componentType) return undefined;
    const dict = fieldTypeOptions.value.find(d => d.label === String(componentType).toLowerCase());
    return dict ? dict.value : undefined;
}

/** 选择类字段默认使用文本选项 */
function resolveOptionType(componentType, explicitOptionType) {
    if (explicitOptionType) return explicitOptionType;
    const selectTypes = ['cascader', 'select', 'radio', 'checkbox', 'tree-select', 'transfer', 'checkbox-group'];
    return selectTypes.includes(componentType) ? 'text' : undefined;
}

/** 是否为相关字段（input-relate）类型 */
function isRelateFieldType(rawType) {
    if (!rawType) return false;
    const type = String(rawType).trim();
    return mapChineseType(type) === 'input-relate' || type === 'input-relate';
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
 * 模块推荐字段时：将相关字段转为文本字段，并清空关联配置。
 * 推荐相关字段流程不调用本方法，不受影响。
 */
function convertRelateFieldsToText(fields) {
    if (!Array.isArray(fields) || fields.length === 0) {
        return fields || [];
    }
    let convertedCount = 0;
    const result = fields.map(f => {
        const rawType = f.type || f.fieldType || '';
        if (!isRelateFieldType(rawType)) {
            return f;
        }
        convertedCount++;
        return {
            ...f,
            type: '文本',
            fieldType: 'input',
            relate: '',
            relateType: ''
        };
    });
    if (convertedCount > 0 && batchExecRef.value) {
        batchExecRef.value.addExecuteStep(
            `模块推荐字段中检测到 ${convertedCount} 个相关字段，已转为文本字段`,
            'warning'
        );
    }
    return result;
}

/** 格式化关联类型 */
function normalizeRelateType(type) {
    return ['insert', 'select'].includes(type) ? type : 'select';
}

/** 生成子系统相关字段 */
async function generateSubsystemRelatedFields(subsystem) {
    try {
        const promptId = "166";

        // 第一步：获取提示词
        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('子系统【' + subsystem.name + '】 - 获取提示词', 'running');
        }

        const promptRes = await request({
            url: '/ai/prompt/detail',
            method: 'get',
            params: {
                id: promptId,
                nodeId: subsystem.id || '',
            }
        });

        if (!promptRes.content) {
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('子系统【' + subsystem.name + '】 - 获取提示词失败', 'error');
            }
            return;
        }

        const promptContent = promptRes.content;

        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('子系统【' + subsystem.name + '】 - 提示词获取成功', 'success');
            batchExecRef.value.addExecuteStep('子系统【' + subsystem.name + '】 - 调用AI接口生成相关字段', 'running');
        }

        // 第二步：调用AI接口
        const resultText = await callAiApi(promptContent);

        if (!resultText || resultText.trim() === "") {
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep('子系统【' + subsystem.name + '】 - AI返回相关字段内容为空', 'error');
            }
            return;
        }

        // 第三步：解析并应用相关字段
        parseAndApplyRelatedFields(subsystem, resultText);

        if (batchExecRef.value) {
            batchExecRef.value.addOrUpdateDynamicContent('处理后提交内容（' + subsystem.name + '相关字段）', resultText, 'normal');
            batchExecRef.value.addExecuteStep('子系统【' + subsystem.name + '】 - AI返回相关字段内容处理完成', 'success');
        }
    } catch (e) {
        console.error('generateSubsystemRelatedFields error:', e);
        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep('子系统【' + subsystem.name + '】 - 生成相关字段失败: ' + e.message, 'error');
        }
    }
}

/** 调用AI接口 */
async function callAiApi(promptContent) {
    if (!batchExecRef.value) {
        return '';
    }

    // 直接调用chatgptMsg，传入提示词内容
    return await batchExecRef.value.chatgptMsg(promptContent);
}

/**
 * 解析并应用字段（返回解析后的字段数组用于提交）
 * AI可能返回两种格式：
 *   1. 直接数组: [{...}, {...}]
 *   2. 对象包含columns: {name: "xxx", columns: [{...}, {...}]}
 */
function parseAndApplyFields(mod, resultText) {
    try {
        // 先尝试整个解析为对象（含columns格式）
        try {
            const fullObj = JSON.parse(resultText);
            if (fullObj && fullObj.columns && Array.isArray(fullObj.columns)) {
                const columns = fullObj.columns;
                if (batchExecRef.value) {
                    batchExecRef.value.addExecuteStep(`已为模块【${mod.name}】解析到 ${columns.length} 个字段建议`, 'success');
                }
                return columns;
            }
        } catch (e) {
            // 不是完整对象格式，继续尝试数组
        }

        // 尝试直接解析为数组
        const jsonMatch = resultText.match(/\[[\s\S]*\]/);
        if (!jsonMatch) return [];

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
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep(`已为模块【${mod.name}】解析到 ${parsed.length} 个字段建议`, 'success');
            }
            return parsed;
        }

        // 对象包含columns格式的fallback
        if (parsed && parsed.columns && Array.isArray(parsed.columns)) {
            if (batchExecRef.value) {
                batchExecRef.value.addExecuteStep(`已为模块【${mod.name}】解析到 ${parsed.columns.length} 个字段建议`, 'success');
            }
            return parsed.columns;
        }

        return [];
    } catch (e) {
        console.error('解析字段失败:', e, resultText);
        return [];
    }
}

/**
 * 为子系统下所有模块生成相关字段并提交保存
 */
async function parseAndApplyRelatedFields(subsystem, resultText) {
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

        let items = [];
        if (Array.isArray(parsed)) {
            items = parsed;
        } else if (parsed && Array.isArray(parsed.columns)) {
            items = parsed.columns;
        }

        if (items.length === 0) return;

        if (batchExecRef.value) {
            batchExecRef.value.addExecuteStep(`解析到 ${items.length} 条相关字段数据`, 'success');
        }

        // 按模块分组提交
        const moduleFieldsMap = {};
        items.forEach(item => {
            const moduleName = item.module || '';
            if (!moduleName) return;

            if (!moduleFieldsMap[moduleName]) {
                moduleFieldsMap[moduleName] = [];
            }
            moduleFieldsMap[moduleName].push(item);
        });

        // 遍历每个模块，找到目标模块并提交
        for (const [moduleName, fields] of Object.entries(moduleFieldsMap)) {
            const targetMod = subsystem.children?.find(m => m.name === moduleName || m.tableName === moduleName);
            if (targetMod) {
                if (batchExecRef.value) {
                    batchExecRef.value.addExecuteStep(`为模块【${moduleName}】提交 ${fields.length} 个相关字段`, 'running');
                }

                // 提取字段列数据并提交
                const columnFields = fields.map(f => ({
                    name: f.name || '',
                    desc: f.desc || '',
                    columnName: f.columnName || f.name || '',
                    type: f.type || '相关字段',
                    relate: f.relate || '',
                    relateType: f.relateType || '',
                    options: f.options || [],
                    selectLimit: f.selectLimit ?? f.select_limit ?? 99
                }));

                await saveModuleFields(targetMod, columnFields);
                await new Promise(resolve => setTimeout(resolve, 200));
            } else {
                if (batchExecRef.value) {
                    batchExecRef.value.addExecuteStep(`未找到模块【${moduleName}】，跳过`, 'warning');
                }
            }
        }
    } catch (e) {
        console.error('解析相关字段失败:', e, resultText);
    }
}

// ==================== 迁移自 index.vue 的方法 ====================

function handleReRecommendField() {
    if (!openAiDialog) {
        proxy.$modal.msgWarning("AI 对话框加载失败");
        return;
    }
    openAiDialog('重新推荐字段', { keyword: props.moduleKeyword }, (resultText) => {
        proxy.$modal.msgSuccess('字段推荐已更新');
    });
}

function handleAddField() {
    proxy.$modal.msgSuccess('请添加字段');
}

function handleConfirmSubmitField() {
    proxy.$modal.msgSuccess('字段提交成功');
}

function handleFieldAnalysis(row) {
    proxy.$modal.msgSuccess(`正在分析"${row.name}"字段...`);
}

function handleEditField(row) {
    proxy.$modal.msgSuccess(`正在修改"${row.name}"字段详情...`);
}
</script>

<style scoped>
/* ===== 状态展示栏 ===== */
.content-search-bar {
    display: flex;
    align-items: center;
    background: #fff;
    padding: 12px 20px;
    border-radius: 10px;
    margin-bottom: 16px;
    border: 1px solid #e4ecfb;
    box-shadow: 0 2px 10px rgba(58, 123, 213, 0.07);
    transition: box-shadow 0.2s;
}

.content-search-bar:hover {
    box-shadow: 0 4px 16px rgba(58, 123, 213, 0.12);
}

.system-name-label {
    font-size: 14px;
    font-weight: 700;
    color: #2c3e6b;
}

.batch-exec-btn {
    margin-left: auto;
    background-color: #0076fe !important;
    border: none !important;
    border-radius: 4px !important;
    font-size: 13px !important;
    padding: 6px 12px !important;
}

.re-recommend-link {
    margin-left: auto;
    color: #1890ff;
    font-size: 13px;
    cursor: pointer;
    text-decoration: none;
    white-space: nowrap;
    padding: 5px 14px;
    border-radius: 6px;
    border: 1px solid #d1e2ff;
    transition: all 0.25s ease;
    background: #f0f7ff;
    display: inline-flex;
    align-items: center;
}

.re-recommend-link:hover {
    color: #fff;
    background: linear-gradient(90deg, #1890ff, #3a7bd5);
    border-color: transparent;
    box-shadow: 0 3px 10px rgba(24, 144, 255, 0.3);
    transform: translateY(-1px);
}

/* ===== 推荐面板 ===== */
.recommend-panel {
    background: #fff;
    border-radius: 12px;
    border: 1px solid #e4ecfb;
    padding: 0;
    overflow: hidden;
    box-shadow: 0 4px 20px rgba(58, 123, 213, 0.08);
    transition: box-shadow 0.2s;
}

.recommend-panel:hover {
    box-shadow: 0 6px 28px rgba(58, 123, 213, 0.13);
}

.panel-title {
    background: linear-gradient(90deg, #eef3ff 0%, #f5f8ff 100%);
    padding: 12px 20px;
    font-size: 14px;
    font-weight: 700;
    color: #2c3e6b;
    border-bottom: 1px solid #e4ecfb;
    letter-spacing: 0.4px;
    position: relative;
    display: flex;
    align-items: center;
    justify-content: space-between;
}

.panel-title::before {
    content: '';
    position: absolute;
    left: 0;
    top: 0;
    bottom: 0;
    width: 4px;
    background: linear-gradient(180deg, #3a7bd5, #5b9ef7);
    border-radius: 0 2px 2px 0;
}

.panel-actions {
    padding: 14px 20px;
    border-bottom: 1px solid #f2f5fc;
    display: flex;
    justify-content: center;
    gap: 10px;
    background: #fafcff;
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

.adjust-btn {
    font-size: 12px !important;
    padding: 3px 12px !important;
    height: 26px !important;
    background: linear-gradient(90deg, #3a7bd5 0%, #5b9ef7 100%) !important;
    color: #ffffff !important;
    border: none !important;
    border-radius: 6px !important;
    box-shadow: 0 3px 10px rgba(58, 123, 213, 0.25) !important;
    transition: all 0.2s ease;
}

.adjust-btn:hover {
    box-shadow: 0 5px 15px rgba(58, 123, 213, 0.35) !important;
    transform: translateY(-1px);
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

/* ===== 表格样式 ===== */
.subsystem-row {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    white-space: nowrap;
}

.row-name {
    font-size: 13.5px;
    color: #2c3e6b;
    font-weight: 500;
}
</style>
