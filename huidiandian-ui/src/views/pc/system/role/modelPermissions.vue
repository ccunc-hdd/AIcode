<template>
    <el-dialog title="分配模块权限" v-model="visible" width="900px" append-to-body>
        <div v-loading="loading">
            <el-table :data="mergedList" row-key="id" border default-expand-all max-height="600"
                :tree-props="{ children: 'children', hasChildren: 'hasChildren' }">
                <el-table-column label="节点/模块" prop="name" min-width="150" show-overflow-tooltip />

                <el-table-column align="center">
                    <template #header>
                        <el-checkbox v-model="checkAll.canList"
                            @change="(val) => handleCheckAll('canList', val)">列表</el-checkbox>
                    </template>
                    <template #default="scope">
                        <el-checkbox v-if="scope.row.isModel" v-model="scope.row.canList" :true-value="1"
                            :false-value="0"
                            @change="(val) => handleCheckboxChange(scope.row, 'canList', val)"></el-checkbox>
                    </template>
                </el-table-column>
                <el-table-column align="center">
                    <template #header>
                        <el-checkbox v-model="checkAll.canView"
                            @change="(val) => handleCheckAll('canView', val)">详情</el-checkbox>
                    </template>
                    <template #default="scope">
                        <el-checkbox v-if="scope.row.isModel" v-model="scope.row.canView" :true-value="1"
                            :false-value="0"
                            @change="(val) => handleCheckboxChange(scope.row, 'canView', val)"></el-checkbox>
                    </template>
                </el-table-column>
                <el-table-column align="center">
                    <template #header>
                        <el-checkbox v-model="checkAll.canAdd"
                            @change="(val) => handleCheckAll('canAdd', val)">新增</el-checkbox>
                    </template>
                    <template #default="scope">
                        <el-checkbox v-if="scope.row.isModel" v-model="scope.row.canAdd" :true-value="1"
                            :false-value="0"
                            @change="(val) => handleCheckboxChange(scope.row, 'canAdd', val)"></el-checkbox>
                    </template>
                </el-table-column>
                <el-table-column align="center">
                    <template #header>
                        <el-checkbox v-model="checkAll.canEdit"
                            @change="(val) => handleCheckAll('canEdit', val)">修改</el-checkbox>
                    </template>
                    <template #default="scope">
                        <el-checkbox v-if="scope.row.isModel" v-model="scope.row.canEdit" :true-value="1"
                            :false-value="0"
                            @change="(val) => handleCheckboxChange(scope.row, 'canEdit', val)"></el-checkbox>
                    </template>
                </el-table-column>
                <el-table-column align="center">
                    <template #header>
                        <el-checkbox v-model="checkAll.canDelete"
                            @change="(val) => handleCheckAll('canDelete', val)">删除</el-checkbox>
                    </template>
                    <template #default="scope">
                        <el-checkbox v-if="scope.row.isModel" v-model="scope.row.canDelete" :true-value="1"
                            :false-value="0"
                            @change="(val) => handleCheckboxChange(scope.row, 'canDelete', val)"></el-checkbox>
                    </template>
                </el-table-column>
                <el-table-column align="center">
                    <template #header>
                        <el-checkbox v-model="checkAll.canDownload"
                            @change="(val) => handleCheckAll('canDownload', val)">下载</el-checkbox>
                    </template>
                    <template #default="scope">
                        <el-checkbox v-if="scope.row.isModel" v-model="scope.row.canDownload" :true-value="1"
                            :false-value="0"
                            @change="(val) => handleCheckboxChange(scope.row, 'canDownload', val)"></el-checkbox>
                    </template>
                </el-table-column>
                <el-table-column align="center">
                    <template #header>
                        <el-checkbox v-model="checkAll.canPreview"
                            @change="(val) => handleCheckAll('canPreview', val)">预览</el-checkbox>
                    </template>
                    <template #default="scope">
                        <el-checkbox v-if="scope.row.isModel" v-model="scope.row.canPreview" :true-value="1"
                            :false-value="0"
                            @change="(val) => handleCheckboxChange(scope.row, 'canPreview', val)"></el-checkbox>
                    </template>
                </el-table-column>
                <el-table-column align="center">
                    <template #header>
                        <el-checkbox v-model="checkAll.canImport"
                            @change="(val) => handleCheckAll('canImport', val)">导入</el-checkbox>
                    </template>
                    <template #default="scope">
                        <el-checkbox v-if="scope.row.isModel" v-model="scope.row.canImport" :true-value="1"
                            :false-value="0"
                            @change="(val) => handleCheckboxChange(scope.row, 'canImport', val)"></el-checkbox>
                    </template>
                </el-table-column>
                <el-table-column align="center">
                    <template #header>
                        <el-checkbox v-model="checkAll.canExport"
                            @change="(val) => handleCheckAll('canExport', val)">导出</el-checkbox>
                    </template>
                    <template #default="scope">
                        <el-checkbox v-if="scope.row.isModel" v-model="scope.row.canExport" :true-value="1"
                            :false-value="0"
                            @change="(val) => handleCheckboxChange(scope.row, 'canExport', val)"></el-checkbox>
                    </template>
                </el-table-column>
            </el-table>
        </div>
        <template #footer>
            <div class="dialog-footer">
                <el-button type="primary" @click="submitForm" :loading="submitLoading">确 定</el-button>
                <el-button @click="visible = false">取 消</el-button>
            </div>
        </template>
    </el-dialog>
</template>

<script setup name="ModelPermissions">
import { ref, getCurrentInstance } from 'vue';
import { listModelTable } from "@/api/lowCode/model";
import { listRoleModel, saveRoleModel } from "@/api/lowCode/modelRole";
import { listCategoryTree } from "@/api/system/categoryTree";

const { proxy } = getCurrentInstance();

const visible = ref(false);
const loading = ref(false);
const submitLoading = ref(false);
const currentRoleId = ref();

const mergedList = ref([]);
const flatNodes = ref([]);

// 全选状态
const checkAll = ref({
    canList: false,
    canView: false,
    canAdd: false,
    canEdit: false,
    canDelete: false,
    canDownload: false,
    canPreview: false,
    canImport: false,
    canExport: false
});

/** 打开弹窗 */
function open(roleId) {
    currentRoleId.value = roleId;
    visible.value = true;
    mergedList.value = [];
    flatNodes.value = [];
    loadData();
}

/** 加载模块、分类和已有权限数据 */
function loadData() {
    loading.value = true;

    Promise.all([
        listCategoryTree({ categoryType: 'module_type' }),
        listModelTable({ page: 1, size: 9999 }),
        listRoleModel(currentRoleId.value)
    ]).then(([resCat, resMod, resPerm]) => {
        const categories = resCat.data || [];
        const models = resMod.data.records || [];
        const perms = resPerm.data || [];

        let allNodes = [];

        // 1. 处理分类节点 (目录)
        categories.forEach(c => {
            allNodes.push({
                id: `cat_${c.id}`, // 加前缀防止主键冲突
                originalId: c.id,
                parentId: c.parentId == 0 ? 0 : `cat_${c.parentId}`,
                isModel: false,
                name: c.label,
                tableName: '',
                tableComment: '',
                canList: 0,
                canAdd: 0,
                canEdit: 0,
                canView: 0,
                canDelete: 0
            });
        });

        // 2. 处理模型节点 (叶子)
        models.forEach(m => {
            let perm = perms.find(p => p.modelId === m.id);
            allNodes.push({
                id: `mod_${m.id}`,
                modelId: m.id, // 后续提交流程需要
                parentId: m.categoryId ? `cat_${m.categoryId}` : 0, // 挂载到对应分类下，为空则挂最顶层
                isModel: true,
                name: m.moduleName,
                tableName: m.tableName,
                tableComment: m.tableComment,
                canList: perm ? perm.canList : 0,
                canAdd: perm ? perm.canAdd : 0,
                canEdit: perm ? perm.canEdit : 0,
                canView: perm ? perm.canView : 0,
                canDelete: perm ? perm.canDelete : 0,
                canDownload: perm ? perm.canDownload : 0,
                canPreview: perm ? perm.canPreview : 0,
                canImport: perm ? perm.canImport : 0,
                canExport: perm ? perm.canExport : 0
            });
        });

        flatNodes.value = allNodes;
        // 使用框架自带的 handleTree 组装成树状结构
        mergedList.value = proxy.handleTree(allNodes, "id", "parentId");

        // 初始时向上汇总一下分类节点的复选框状态（如果下面有选中的，父级也可以适当勾选或半选，为简单此处将父级的状态设定为全选则选）
        syncParentCheckboxes();

        loading.value = false;
    }).catch(() => {
        loading.value = false;
    });
}

/** 向上冒泡同步父级状态 */
function syncParentCheckboxes() {
    // 同步表头的全选状态
    const modelNodes = flatNodes.value.filter(n => n.isModel);
    checkAll.value.canList = modelNodes.length > 0 && modelNodes.every(n => n.canList === 1);
    checkAll.value.canView = modelNodes.length > 0 && modelNodes.every(n => n.canView === 1);
    checkAll.value.canAdd = modelNodes.length > 0 && modelNodes.every(n => n.canAdd === 1);
    checkAll.value.canEdit = modelNodes.length > 0 && modelNodes.every(n => n.canEdit === 1);
    checkAll.value.canDelete = modelNodes.length > 0 && modelNodes.every(n => n.canDelete === 1);
    checkAll.value.canDownload = modelNodes.length > 0 && modelNodes.every(n => n.canDownload === 1);
    checkAll.value.canPreview = modelNodes.length > 0 && modelNodes.every(n => n.canPreview === 1);
    checkAll.value.canImport = modelNodes.length > 0 && modelNodes.every(n => n.canImport === 1);
    checkAll.value.canExport = modelNodes.length > 0 && modelNodes.every(n => n.canExport === 1);
}

/** 处理整列全选/全不选 */
function handleCheckAll(field, val) {
    const numVal = val ? 1 : 0;
    flatNodes.value.forEach(node => {
        node[field] = numVal;
    });
}

/** 级联处理复选框勾选 (向下和向上传播) */
function handleCheckboxChange(row, field, val) {
    // 1. 向下传播：如果此节点有子节点，则递归修改所有子节点
    cascadeChildren(row, field, val);

    // 2. 向上传播：如果同级全选/全不选，更新父节点
    cascadeParent(row.parentId, field);

    // 3. 同步表头全选状态
    syncParentCheckboxes();
}

function cascadeChildren(node, field, val) {
    node[field] = val;
    if (node.children && node.children.length > 0) {
        node.children.forEach(child => {
            cascadeChildren(child, field, val);
        });
    }
}

function cascadeParent(parentId, field) {
    if (parentId === 0 || parentId == null) return;
    const parent = flatNodes.value.find(n => n.id === parentId);
    if (parent) {
        // 检查其所有一级子节点
        const children = flatNodes.value.filter(n => n.parentId === parentId);
        let allChecked = children.length > 0 && children.every(c => c[field] === 1);
        let allUnchecked = children.length > 0 && children.every(c => c[field] === 0);

        if (allChecked) {
            parent[field] = 1;
        } else if (allUnchecked) {
            parent[field] = 0;
        } else {
            // 部分选中，半选无法用单一 v-model 表达，这里设为 0。但此时它也能起向下传播作用
            parent[field] = 0;
        }

        // 继续向上冒泡
        cascadeParent(parent.parentId, field);
    }
}

/** 提交表单 */
function submitForm() {
    submitLoading.value = true;
    // 仅筛选出属于真实“模型”的叶子节点，并组装后端所需的 payload
    const modelNodes = flatNodes.value.filter(n => n.isModel);
    const payload = modelNodes.map(item => ({
        modelId: item.modelId,
        canList: item.canList,
        canAdd: item.canAdd,
        canEdit: item.canEdit,
        canView: item.canView,
        canDelete: item.canDelete,
        canDownload: item.canDownload,
        canPreview: item.canPreview,
        canImport: item.canImport,
        canExport: item.canExport
    })).filter(item =>
        item.canList === 1 || item.canAdd === 1 || item.canEdit === 1 || item.canView === 1 || item.canDelete === 1 ||
        item.canDownload === 1 || item.canPreview === 1 || item.canImport === 1 || item.canExport === 1
    ); // 只保存选中的设定

    saveRoleModel(currentRoleId.value, payload).then(() => {
        proxy.$modal.msgSuccess("保存成功");
        visible.value = false;
        submitLoading.value = false;
    }).catch(() => {
        submitLoading.value = false;
    });
}

defineExpose({
    open
});
</script>
