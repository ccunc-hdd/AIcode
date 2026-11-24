<template>
    <div class="app-container">
        <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch">
            <el-form-item label="物理字段" prop="columnName">
                <el-input v-model="queryParams.columnName" placeholder="请输入字段名称" clearable style="width: 200px"
                    @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item label="字段描述" prop="columnComment">
                <el-input v-model="queryParams.columnComment" placeholder="请输入表述描述" clearable style="width: 200px"
                    @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item>
                <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
                <el-button icon="Refresh" @click="resetQuery">重置</el-button>
                <el-button type="success" icon="Plus" @click="handleAdd"
                    v-hasPermi="['lowcode:column:add']">新增</el-button>
            </el-form-item>
        </el-form>

        <el-row :gutter="10" class="mb8">
            <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
        </el-row>

        <el-table v-loading="loading" :data="columnList" row-key="id" ref="dragTable">
            <el-table-column label="排序" width="60" align="center">
                <template #default>
                    <el-icon class="drag-handler" style="cursor: move;">
                        <Rank />
                    </el-icon>
                </template>
            </el-table-column>
            <el-table-column label="物理字段名" align="left" prop="columnName" :show-overflow-tooltip="true" />
            <el-table-column label="字段描述" align="left" prop="columnComment" :show-overflow-tooltip="true" />
            <el-table-column label="SQL数据类型" align="left" prop="columnType" />
            <el-table-column label="组件类型" align="left" prop="componentType">
                <template #default="scope">
                    <span>{{lc_component_to_mysql_type.find(d => d.label === scope.row.componentType)?.remark ||
                        scope.row.componentType}}</span>
                </template>
            </el-table-column>
            <el-table-column label="是否必填" align="center" width="80">
                <template #default="scope">
                    <el-switch v-model="scope.row.isRequired" :active-value="1" :inactive-value="0"
                        :disabled="scope.row.columnCategory === 'default'" @change="handleStatusChange(scope.row)" />
                </template>
            </el-table-column>
            <el-table-column label="是否唯一" align="center" width="80">
                <template #default="scope">
                    <el-switch v-model="scope.row.isUnique" :active-value="1" :inactive-value="0"
                        :disabled="scope.row.columnCategory === 'default'" @change="handleStatusChange(scope.row)" />
                </template>
            </el-table-column>

            <el-table-column label="页面显示配置" align="center">
                <el-table-column label="查询" align="center" width="65">
                    <template #default="scope">
                        <el-switch v-model="scope.row.isQuery" :active-value="1" :inactive-value="0"
                            :disabled="scope.row.columnCategory === 'default'"
                            @change="handleStatusChange(scope.row)" />
                    </template>
                </el-table-column>
                <el-table-column label="列表" align="center" width="65">
                    <template #default="scope">
                        <el-switch v-model="scope.row.isList" :active-value="1" :inactive-value="0"
                            :disabled="scope.row.columnCategory === 'default'"
                            @change="handleStatusChange(scope.row)" />
                    </template>
                </el-table-column>
                <el-table-column label="添加" align="center" width="65">
                    <template #default="scope">
                        <el-switch v-model="scope.row.isInsert" :active-value="1" :inactive-value="0"
                            :disabled="scope.row.columnCategory === 'default'"
                            @change="handleStatusChange(scope.row)" />
                    </template>
                </el-table-column>
                <el-table-column label="编辑" align="center" width="65">
                    <template #default="scope">
                        <el-switch v-model="scope.row.isEdit" :active-value="1" :inactive-value="0"
                            :disabled="scope.row.columnCategory === 'default'"
                            @change="handleStatusChange(scope.row)" />
                    </template>
                </el-table-column>
                <el-table-column label="详情" align="center" width="65">
                    <template #default="scope">
                        <el-switch v-model="scope.row.isDetail" :active-value="1" :inactive-value="0"
                            :disabled="scope.row.columnCategory === 'default'"
                            @change="handleStatusChange(scope.row)" />
                    </template>
                </el-table-column>
            </el-table-column>

            <el-table-column label="导入导出" align="center">
                <el-table-column label="导出" align="center" width="65">
                    <template #default="scope">
                        <el-switch v-model="scope.row.isExport" :active-value="1" :inactive-value="0"
                            :disabled="scope.row.columnCategory === 'default'"
                            @change="handleStatusChange(scope.row)" />
                    </template>
                </el-table-column>
                <el-table-column label="导入" align="center" width="65">
                    <template #default="scope">
                        <el-switch v-model="scope.row.isImport" :active-value="1" :inactive-value="0"
                            :disabled="scope.row.columnCategory === 'default'"
                            @change="handleStatusChange(scope.row)" />
                    </template>
                </el-table-column>
            </el-table-column>

            <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="150" fixed="right">
                <template #default="scope">
                    <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)"
                        v-hasPermi="['lowcode:column:edit']">修改</el-button>
                    <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)"
                        v-hasPermi="['lowcode:column:remove']">删除</el-button>
                </template>
            </el-table-column>
        </el-table>

        <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
            v-model:limit="queryParams.pageSize" @pagination="getList" />

        <!-- 添加或修改列配置对话框 -->
        <el-dialog :title="title" v-model="open" width="500px" append-to-body>
            <el-form ref="colRef" :model="form" :rules="rules" label-width="120px">
                <el-form-item label="字段名称" prop="columnComment">
                    <el-input v-model="form.columnComment" placeholder="如 '年龄'" @input="handleCommentInput" />
                </el-form-item>
                <el-form-item label="物理名称" prop="columnName">
                    <el-input v-model="form.columnName" placeholder="只允许小写字母开头，含小写字母/数字/下划线"
                        :disabled="form.id != null" />
                </el-form-item>
                <el-form-item label="控件类型" prop="componentType">
                    <el-select v-model="form.componentType" placeholder="请选择" style="width: 100%"
                        @change="handleComponentTypeChange">
                        <el-option v-for="dict in lc_component_to_mysql_type" :key="dict.value" :label="dict.remark"
                            :value="dict.label" />
                    </el-select>
                </el-form-item>
                <el-form-item label="SQL绑定类型" prop="columnType">
                    <el-input v-model="form.columnType" placeholder="自动关联类型" disabled />
                </el-form-item>
                <el-form-item label="地图功能" v-if="form.componentType === 'map'">
                    <el-radio-group v-model="form.options" @change="handleMapModeChange">
                        <el-radio value="picker">地点选点（显示位置名称）</el-radio>
                        <el-radio value="path">路线规划（起始点/途径点/路线）</el-radio>
                    </el-radio-group>
                </el-form-item>
                <el-form-item label="数据源类型" v-if="REMOTE_DATA_COMPONENTS.includes(form.componentType)">
                    <el-radio-group
                        :model-value="resolveOptionType(form)"
                        @change="(v) => handleOptionSourceChange(form, v)"
                    >
                        <el-radio value="text">文本选项</el-radio>
                        <el-radio value="remote">远程分类树</el-radio>
                    </el-radio-group>
                </el-form-item>
                <el-form-item label="选项内容" v-if="REMOTE_DATA_COMPONENTS.includes(form.componentType) && resolveOptionType(form) === 'text'">
                    <el-input
                        type="textarea"
                        :rows="3"
                        v-model="form.options"
                        placeholder="格式：值:标签,值:标签 或 选项1,选项2；也可填 JSON 数组"
                    />
                </el-form-item>
                <el-form-item label="分类配置" v-if="REMOTE_DATA_COMPONENTS.includes(form.componentType) && resolveOptionType(form) === 'remote'">
                    <el-button type="primary" link icon="Setting" @click="handleEditCategory(form)">配置节点</el-button>
                </el-form-item>
                <el-form-item label="左树显示" v-if="TREE_DISPLAY_COMPONENTS.includes(form.componentType) && resolveOptionType(form) === 'remote'">
                    <el-switch v-model="form.isTree" :active-value="1" :inactive-value="0" @change="handleIsTreeChange" />
                    <span style="margin-left:8px;font-size:12px;color:#909399;">开启后将在列表页左侧显示树形分类</span>
                </el-form-item>
                <el-form-item label="日期格式"
                    v-if="['date-picker', 'time-picker', 'time-select'].includes(form.componentType)">
                    <el-input v-model="form.dateFormat" placeholder="YYYY-MM-DD" />
                </el-form-item>
                <el-form-item label="数值范围" v-if="['input-number', 'slider', 'rate'].includes(form.componentType)">
                    <el-col :span="11">
                        <el-input-number v-model="form.minimum" placeholder="最小值" style="width: 100%" />
                    </el-col>
                    <el-col :span="2" style="text-align: center">-</el-col>
                    <el-col :span="11">
                        <el-input-number v-model="form.maximum" placeholder="最大值" style="width: 100%" />
                    </el-col>
                </el-form-item>
                <el-form-item label="字符长度" v-if="['input', 'textarea'].includes(form.componentType)">
                    <el-col :span="11">
                        <el-input-number v-model="form.minLength" :min="0" placeholder="最小长度" style="width: 100%" />
                    </el-col>
                    <el-col :span="2" style="text-align: center">-</el-col>
                    <el-col :span="11">
                        <el-input-number v-model="form.maxLength" :min="0" placeholder="最大长度" style="width: 100%" />
                    </el-col>
                </el-form-item>
                <el-form-item label="正则验证" v-if="['input', 'textarea'].includes(form.componentType)">
                    <el-input v-model="form.matchRegExp" placeholder="请输入正则表达式" />
                </el-form-item>
                <el-form-item label="简短提示">
                    <el-input v-model="form.shortHint" placeholder="显示在输入区右侧，如：（万元）" />
                </el-form-item>
                <el-form-item label="提示说明">
                    <el-input type="textarea" :rows="2" v-model="form.tipText"
                        placeholder="添加/修改页校验不通过时弹出；字段下方单行显示，悬停看完整" />
                </el-form-item>
                <el-form-item label="备注说明">
                    <el-input type="textarea" :rows="2" v-model="form.remarkText"
                        placeholder="仅作字段备注，不在页面展示" />
                </el-form-item>
                <template v-if="AUTO_WRITE_COMPONENTS.includes(form.componentType)">
                    <el-form-item label="启用自动编写">
                        <el-switch v-model="form.autoWrite" :active-value="1" :inactive-value="0" />
                        <span class="auto-write-tip">启用后修改页该字段将显示「自动编写」按钮</span>
                    </el-form-item>
                    <el-form-item label="提示词模板" v-if="form.autoWrite === 1">
                        <el-button type="primary" plain icon="MagicStick" @click="handleOpenPromptDialog">一键生成提示词模板</el-button>
                        <div class="auto-write-status" :class="{ 'is-warning': !form.autoWritePromptId }">
                            <template v-if="form.autoWritePromptId">已关联提示词（ID：{{ form.autoWritePromptId }}），点击按钮可重新生成或修改</template>
                            <template v-else>尚未生成提示词模板，请点击左侧按钮一键生成</template>
                        </div>
                    </el-form-item>
                </template>
                <el-form-item label="关联模型" v-if="form.componentType === 'input-relate'">
                    <el-input v-model="form.relate" placeholder="点击右侧按钮选择关联表" readonly>
                        <template #append>
                            <el-button icon="Search" @click="handleSelectTable" />
                        </template>
                    </el-input>
                </el-form-item>
                <el-form-item label="选择类别" v-if="form.componentType === 'input-relate'">
                    <el-select v-model="form.relateType" placeholder="请选择类别" style="width: 100%">
                        <el-option label="选择他表数据" value="select" />
                        <el-option label="部分填写" value="part_fill" />
                        <el-option label="添加他表数据" value="insert" />
                        <el-option label="多模块选择" value="multi_module" />
                        <el-option label="快速添加" value="quick_add" />
                    </el-select>
                </el-form-item>
                <el-form-item v-if="['input-relate', 'relate-user'].includes(form.componentType)" label="搜索条件"
                    prop="relateSearch">
                    <el-input v-model="form.relateSearch" type="textarea" :rows="3"
                        placeholder="请输入搜索条件，例如：status=1,type=normal" />
                </el-form-item>
                <el-form-item label="数量限制"
                    v-if="UPLOAD_COMPONENTS.includes(form.componentType) || form.componentType === 'input-relate'">
                    <el-input-number v-model="form.selectLimit" :min="1" placeholder="限制数量" style="width: 100%" />
                </el-form-item>
                <el-form-item label="显示排序" prop="sortOrder">
                    <el-input-number v-model="form.sortOrder" :min="0" controls-position="right" style="width: 100%" />
                </el-form-item>
                <el-form-item label="是否唯一" prop="isUnique">
                    <el-radio-group v-model="form.isUnique">
                        <el-radio :label="1">是</el-radio>
                        <el-radio :label="0">否</el-radio>
                    </el-radio-group>
                </el-form-item>

            </el-form>
            <template #footer>
                <div class="dialog-footer">
                    <el-button type="primary" @click="submitForm">确 定</el-button>
                    <el-button @click="cancel">取 消</el-button>
                </div>
            </template>
        </el-dialog>

        <!-- 关联表选择对话框 -->
        <el-dialog title="选择关联模型" v-model="tableOpen" width="800px" append-to-body>
            <el-form :model="tableSelectQueryParams" ref="tableQueryRef" :inline="true">
                <el-form-item label="物理名称" prop="tableName">
                    <el-input v-model="tableSelectQueryParams.tableName" placeholder="请输入物理表名" clearable
                        @keyup.enter="handleTableQuery" />
                </el-form-item>
                <el-form-item label="表描述" prop="tableComment">
                    <el-input v-model="tableSelectQueryParams.tableComment" placeholder="请输入表描述" clearable
                        @keyup.enter="handleTableQuery" />
                </el-form-item>
                <el-form-item>
                    <el-button type="primary" icon="Search" @click="handleTableQuery">搜索</el-button>
                </el-form-item>
            </el-form>
            <el-table v-loading="tableLoading" :data="tableSelectList" @selection-change="handleTableSelectionChange">
                <el-table-column type="selection" width="55" align="center" v-if="form.relateType === 'multi_module'" />
                <el-table-column label="模块名称" align="center" prop="moduleName" />
                <el-table-column label="物理名称" align="center" prop="tableName" />
                <el-table-column label="操作" align="center" class-name="small-padding fixed-width"
                    v-if="form.relateType !== 'multi_module'">
                    <template #default="scope">
                        <el-button link type="primary" icon="Check"
                            @click="handleTableSelected(scope.row)">选择</el-button>
                    </template>
                </el-table-column>
            </el-table>
            <div style="text-align: right; margin-top: 10px;" v-if="form.relateType === 'multi_module'">
                <el-button type="primary" @click="submitMultiTableSelection">确 定 选择</el-button>
                <el-button @click="tableOpen = false">取 消</el-button>
            </div>
            <pagination v-show="tableSelectTotal > 0" :total="tableSelectTotal"
                v-model:page="tableSelectQueryParams.pageNum" v-model:limit="tableSelectQueryParams.pageSize"
                @pagination="getTableSelectList" />
        </el-dialog>

        <!-- 一键生成提示词模板对话框 -->
        <PromptDialog v-model="promptDialogVisible" :field-comment="promptDialogData.fieldComment"
            :module-name="promptDialogData.moduleName" :mode="promptDialogData.mode"
            :sub-module-name="promptDialogData.subModuleName" :sub-columns="promptDialogData.subColumns"
            :prompt-id="promptDialogData.promptId" @success="handlePromptSaved" />
    </div>
</template>

<script setup name="ModelColumn">
import { listModelColumn, listModelColumnWithParam, getModelColumn, delModelColumn, updateModelColumn, addModelColumn, updateModelColumnSort, getModelTable, listModelTable } from "@/api/lowCode/model";
import PromptDialog from '@/components/AutoWrite/PromptDialog.vue';
import { getCurrentInstance, reactive, ref, toRefs, onMounted, nextTick } from "vue";
import Sortable from 'sortablejs';
import { Rank } from '@element-plus/icons-vue';
import { useRoute, useRouter } from "vue-router";
import { parseTime, getAppPath } from '@/utils/huidiandian'
import { useDict } from "@/utils/dict";
import { pinyin } from 'pinyin-pro';
import { ElMessageBox } from 'element-plus';

const { proxy } = getCurrentInstance();
const route = useRoute();
const router = useRouter();

const { lc_component_to_mysql_type, sys_lc_column_category } = useDict("lc_component_to_mysql_type", "sys_lc_column_category");

const columnList = ref([]);
const open = ref(false);
const loading = ref(true);
const rendering = ref(false); // 标记是否正在响应式数据赋值过程中
const showSearch = ref(true);
const total = ref(0);
const title = ref("");
const modelTable = ref({});

const tableOpen = ref(false);
const tableLoading = ref(false);
const tableSelectTotal = ref(0);
const tableSelectList = ref([]);
const tableSelectQueryParams = reactive({
    pageNum: 1,
    pageSize: 10,
    tableName: undefined,
    tableComment: undefined
});
const multiTableSelection = ref([]);

const tableIdParam = ref(route.params && route.params.id);

const data = reactive({
    form: {},
    queryParams: {
        pageNum: 1,
        pageSize: 10,
        tableId: tableIdParam.value, // 强制限定范围
        columnName: undefined,
        columnComment: undefined
    },
    rules: {
        columnComment: [
            { required: true, message: "列描述必填", trigger: "blur" }
        ],
        componentType: [
            { required: true, message: "绑定的控件类型需维护", trigger: "change" }
        ],
        columnName: [
            { required: true, message: "物理名称必填", trigger: "blur" },
            { pattern: /^[a-z][a-z0-9_]{0,63}$/, message: "物理名称必须以小写字母开头，且仅包含字母、数字、下划线，不超过64个字符", trigger: "blur" }
        ]
    }
});

const REMOTE_DATA_COMPONENTS = ["select", "cascader", "checkbox", "radio", "tree-select", "transfer", "checkbox-group"];
const UPLOAD_COMPONENTS = ["upload", "image-upload"];
const TREE_DISPLAY_COMPONENTS = ["select", "radio", "cascader", "tree-select"];
// 支持自动编写配置的组件类型（富文本、相关字段）
const AUTO_WRITE_COMPONENTS = ['editor', 'input-relate'];

const { queryParams, form, rules } = toRefs(data);

/** 查询字段列表 */
function getList(data) {
    loading.value = true;
    if (data) {
        queryParams.value.pageNum = data.page;
        queryParams.value.pageSize = data.limit;
    }
    const params = {
        page: queryParams.value.pageNum,
        size: queryParams.value.pageSize,
        tableId: queryParams.value.tableId,
        columnName: queryParams.value.columnName,
        columnComment: queryParams.value.columnComment,
        columnCategory: 'business'
    };
    listModelColumn(params).then(response => {
        rendering.value = true; // 开始赋值，忽略产生的事件
        columnList.value = response.data.records.filter(item => item.columnCategory === 'business').map(item => ({
            ...item,
            isTree: item.isTree != null ? item.isTree : 0,
            isQuery: item.isQuery != null ? item.isQuery : 0,
            isRequired: item.isRequired != null ? item.isRequired : 0,
            isList: item.isList != null ? item.isList : 0,
            isInsert: item.isInsert != null ? item.isInsert : 0,
            isEdit: item.isEdit != null ? item.isEdit : 0,
            isDetail: item.isDetail != null ? item.isDetail : 0,
            isExport: item.isExport != null ? item.isExport : 0,
            isImport: item.isImport != null ? item.isImport : 0
        }));
        total.value = parseInt(response.data.total) || 0;
        loading.value = false;
        // 数据加载后，确保拖拽初始化
        nextTick(() => {
            initSortable();
            rendering.value = false; // 渲染完成，恢复正常
        });
    }).catch(error => {
        loading.value = false;
        rendering.value = false;
    });
}

/** 取消按钮 */
function cancel() {
    open.value = false;
    reset();
}

/** 表单重置 */
function reset() {
    form.value = {
        id: undefined,
        columnName: undefined,
        columnComment: undefined,
        columnType: undefined,
        componentType: undefined,
        columnCategory: 'business',
        dateFormat: '',
        sortOrder: 0,
        isRequired: 0,
        isQuery: 0,
        isList: 1,
        isInsert: 1,
        isEdit: 1,
        isDetail: 1,
        isExport: 1,
        isImport: 1,
        isUnique: 0,
        selectLimit: 1,
        relate: undefined,
        relateType: undefined,
        minimum: undefined,
        maximum: undefined,
        minLength: undefined,
        maxLength: undefined,
        matchRegExp: undefined,
        isTree: 0,
        optionType: undefined,
        options: undefined,
        shortHint: undefined,
        tipText: undefined,
        remarkText: undefined,
        autoWrite: 0,
        autoWritePromptId: undefined
    };
    proxy.resetForm("colRef");
}

/** 自动根据控件类型填充 SQL 类型 */
function handleComponentTypeChange(val) {
    const dict = lc_component_to_mysql_type.value.find(item => item.label === val);
    if (dict) {
        form.value.columnType = dict.value;
    }
    if (val === 'map') {
        if (!form.value.options || !['picker', 'path'].includes(form.value.options)) {
            form.value.options = 'picker';
        }
        if (form.value.options === 'path') {
            form.value.columnType = 'TEXT';
        }
    }
    if (REMOTE_DATA_COMPONENTS.includes(val)) {
        if (!form.value.optionType) {
            form.value.optionType = 'text';
            if (form.value.options == null) {
                form.value.options = '';
            }
        }
        if (form.value.optionType === 'text') {
            form.value.columnType = 'VARCHAR(255)';
        }
    } else if (val !== 'map') {
        form.value.options = undefined;
        form.value.optionType = undefined;
    }
    // 根据组件类型分配默认日期格式
    if (val === 'date-picker') {
        form.value.dateFormat = 'YYYY-MM-DD';
    } else if (val === 'time-picker') {
        form.value.dateFormat = 'HH:mm:ss';
    } else if (val === 'time-select') {
        form.value.dateFormat = 'YYYY-MM-DD HH:mm:ss';
    }
}

/** 地图模式切换 */
function handleMapModeChange(val) {
    if (val === 'path') {
        form.value.columnType = 'TEXT';
    } else {
        const dict = lc_component_to_mysql_type.value.find(item => item.label === 'map');
        form.value.columnType = dict ? dict.value : 'VARCHAR(255)';
    }
}

/** 字段名称输入时自动生成物理名称 */
function handleCommentInput(val) {
    // 仅在新增模式（ID为空）且物理名称尚未由用户决定大规模修改前进行同步（或者简单点：新增模式下自动填充）
    if (form.value.id == null && val) {
        // 生成拼音首字母缩写，如 '标题' -> 'bt'
        const initials = pinyin(val, { pattern: 'first', type: 'array' }).join('').toLowerCase();
        // 过滤非英文字符
        let safeInitials = initials.replace(/[^a-z0-9]/g, '');
        form.value.columnName = safeInitials;
    }
}

/** 新增按钮操作 */
function handleAdd() {
    reset();
    form.value.tableId = tableIdParam.value;
    open.value = true;
    title.value = "新增字段模型";
}

/** 左树显示切换：同一模块仅允许一个字段开启 */
function handleIsTreeChange() {
    if (form.value.isTree === 1) {
        columnList.value.forEach(f => {
            if (f.id !== form.value.id && f.isTree === 1) {
                f.isTree = 0;
                handleStatusChange(f);
            }
        });
    }
}

/** 跳转到分类配置页面 */
function handleEditCategory(row) {
    let categoryType = '';
    if (modelTable.value && modelTable.value.tableName) {
        categoryType = `${modelTable.value.tableName}_${row.columnName}`;
    }

    if (categoryType) {
        proxy.$tab.openPage("分类配置", getAppPath('/system/tree'), { categoryType: categoryType });
        open.value = false;
    } else {
        proxy.$modal.msgWarning("无法找到类别标识，请先保存该字段配置");
    }
}

/** 解析数据源类型：显式 optionType，空值默认为 text */
function resolveOptionType(field) {
    if (!field) return 'text';
    return field.optionType === 'remote' ? 'remote' : 'text';
}

/** 切换数据源类型（写入 optionType 并联动 SQL 类型） */
function handleOptionSourceChange(field, source) {
    field.optionType = source === 'text' ? 'text' : 'remote';
    if (source === 'text') {
        // 文本选项存字面值，物理列改为 VARCHAR
        field.columnType = 'VARCHAR(255)';
        field.isTree = 0;
        if (field.options == null) {
            field.options = '';
        }
    } else {
        // 远程数据源存分类树 ID，恢复为组件类型对应的默认 SQL 类型
        const dict = lc_component_to_mysql_type.value.find(d => d.label === field.componentType);
        field.columnType = dict ? dict.value : 'BIGINT';
    }
}

/** 搜索按钮操作 */
function handleQuery() {
    queryParams.value.pageNum = 1;
    getList();
}

/** 重置按钮操作 */
function resetQuery() {
    proxy.resetForm("queryRef");
    handleQuery();
}

/** 修改按钮操作 */
function handleUpdate(row) {
    reset();
    const id = row.id;
    getModelColumn(id).then(response => {
        form.value = response.data;
        form.value.autoWrite = Number(form.value.autoWrite) === 1 ? 1 : 0;
        if (form.value.componentType === 'map' && !form.value.options) {
            form.value.options = 'picker';
        }
        open.value = true;
        title.value = "修改字段名称";
    });
}

/** 提交按钮 */
function submitForm() {
    proxy.$refs["colRef"].validate(valid => {
        if (valid) {
            if (AUTO_WRITE_COMPONENTS.includes(form.value.componentType)
                && Number(form.value.autoWrite) === 1 && !form.value.autoWritePromptId) {
                proxy.$modal.msgWarning('已启用自动编写，请先点击【一键生成提示词模板】完成提示词配置');
                return;
            }
            if (REMOTE_DATA_COMPONENTS.includes(form.value.componentType)) {
                form.value.optionType = resolveOptionType(form.value);
            }
            if (form.value.id != null) {
                updateModelColumn(form.value).then(response => {
                    proxy.$modal.msgSuccess("修改成功");
                    open.value = false;
                    getList();
                });
            } else {
                addModelColumn(form.value).then(response => {
                    proxy.$modal.msgSuccess("新增成功");
                    open.value = false;
                    getList();
                });
            }
        }
    });
}

/** 删除按钮操作 */
async function handleDelete(row) {
    const ids = row.id;
    const columnName = row.columnComment || row.columnName || '';
    try {
        const htmlContent = `
            <div style="font-size: 14px; color: #606266; line-height: 1.8;">
                <div style="margin-bottom: 12px; font-weight: bold; color: #303133;">请选择字段“${columnName}”的删除方式：</div>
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

        await delModelColumn(ids, isPhysical);
        getList();
        proxy.$modal.msgSuccess("删除成功");
    } catch (e) {
        if (e !== 'cancel') {
            console.error("删除字段失败", e);
        }
    }
}

/** 状态修改 */
function handleStatusChange(row) {
    if (loading.value || rendering.value) return;
    updateModelColumn(row).then(response => {
        proxy.$modal.msgSuccess("更新成功");
    });
}

/** 打开关联表选择弹窗 */
function handleSelectTable() {
    tableOpen.value = true;
    getTableSelectList();
}

/** 查询关联表列表（后端参数为 page/size，与模型列表页一致） */
function getTableSelectList() {
    tableLoading.value = true;
    listModelTable({
        page: tableSelectQueryParams.pageNum,
        size: tableSelectQueryParams.pageSize,
        tableName: tableSelectQueryParams.tableName || undefined,
        tableComment: tableSelectQueryParams.tableComment || undefined
    }).then(response => {
        const dataObj = response.data || response;
        tableSelectList.value = Array.isArray(dataObj.records) ? dataObj.records : [];
        tableSelectTotal.value = Number(dataObj.total) || 0;
        tableLoading.value = false;
    }).catch(() => {
        tableLoading.value = false;
    });
}

/** 选择关联表搜索 */
function handleTableQuery() {
    tableSelectQueryParams.pageNum = 1;
    getTableSelectList();
}

/** 选中关联表 */
function handleTableSelected(row) {
    form.value.relate = row.tableName;
    tableOpen.value = false;
}

/** 多模块表格选择 */
function handleTableSelectionChange(selection) {
    multiTableSelection.value = selection;
}

/** 提交多模块选择 */
function submitMultiTableSelection() {
    if (multiTableSelection.value.length === 0) {
        proxy.$modal.msgWarning("至少选择一个模块");
        return;
    }
    const tableNames = multiTableSelection.value.map(item => item.tableName).join(',');
    form.value.relate = tableNames;
    tableOpen.value = false;
}

// ===== 自动编写配置 =====

/** 一键生成提示词模板对话框状态 */
const promptDialogVisible = ref(false);
const promptDialogData = ref({
    fieldComment: '',
    moduleName: '',
    mode: 'editor',
    subModuleName: '',
    subColumns: [],
    promptId: null
});

/** 打开一键生成提示词模板对话框 */
async function handleOpenPromptDialog() {
    const isRelate = form.value.componentType === 'input-relate';
    promptDialogData.value = {
        fieldComment: form.value.columnComment || '',
        moduleName: modelTable.value.moduleName || '',
        mode: isRelate ? 'relate' : 'editor',
        subModuleName: '',
        subColumns: [],
        promptId: form.value.autoWritePromptId || null
    };
    if (isRelate) {
        try {
            const sub = await loadRelateSubModule();
            if (sub) {
                promptDialogData.value.subModuleName = sub.moduleName;
                promptDialogData.value.subColumns = sub.columns;
            }
        } catch (e) {
            // 子模块信息加载失败不阻断提示词生成
        }
    }
    promptDialogVisible.value = true;
}

/** 加载相关字段对应子模块的模块名称与业务字段清单 */
function loadRelateSubModule() {
    const relateTable = form.value.relate ? String(form.value.relate).split(',')[0].trim() : '';
    if (!relateTable) return Promise.resolve(null);
    return listModelTable({ page: 1, size: 1, tableName: relateTable }).then(res => {
        const record = (res.data && res.data.records && res.data.records[0]) || null;
        if (!record) return null;
        return listModelColumnWithParam({
            page: 1,
            size: 200,
            tableId: record.id,
            columnCategory: 'business'
        }).then(colRes => ({
            moduleName: record.moduleName || record.tableComment || '',
            columns: (colRes.data && colRes.data.records) || []
        }));
    });
}

/** 提示词模板保存成功：回填字段配置 */
function handlePromptSaved(promptId) {
    form.value.autoWritePromptId = promptId;
    form.value.autoWrite = 1;
}

/** 拖拽排序 */
let sortableInstance = null;
function initSortable() {
    if (sortableInstance) {
        sortableInstance.destroy();
    }
    const el = proxy.$refs.dragTable?.$el.querySelector('.el-table__body-wrapper tbody');
    if (!el) return;
    sortableInstance = Sortable.create(el, {
        handle: ".drag-handler",
        ghostClass: 'sortable-ghost',
        animation: 150,
        onEnd: ({ newIndex, oldIndex }) => {
            if (newIndex === oldIndex) return;
            const targetRow = columnList.value.splice(oldIndex, 1)[0];
            columnList.value.splice(newIndex, 0, targetRow);
            const newList = columnList.value.map((item, index) => {
                return {
                    id: item.id,
                    sortOrder: (queryParams.value.pageNum - 1) * queryParams.value.pageSize + index + 1
                };
            });
            updateModelColumnSort(newList).then(() => {
                proxy.$modal.msgSuccess("排序更新成功");
                getList();
            });
        }
    });
}

onMounted(() => {
    initSortable();
    if (tableIdParam.value) {
        getModelTable(tableIdParam.value).then(response => {
            modelTable.value = response.data;
        });
    }
});

getList();
</script>

<style scoped>
.auto-write-tip {
    margin-left: 8px;
    font-size: 12px;
    color: #909399;
}

.auto-write-status {
    width: 100%;
    margin-top: 6px;
    font-size: 12px;
    color: #67c23a;
    line-height: 1.6;
    word-break: break-all;
}

.auto-write-status.is-warning {
    color: #e6a23c;
}
</style>
