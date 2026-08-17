<template>
    <el-dialog title="分配数据范围" v-model="visible" width="900px" append-to-body>
        <div v-loading="loading">
            <el-table :data="mergedList" row-key="id" border default-expand-all max-height="600"
                :tree-props="{ children: 'children', hasChildren: 'hasChildren' }">
                <el-table-column label="节点/模块" prop="name" width="200" show-overflow-tooltip />

                <el-table-column label="数据范围分配" min-width="400">
                    <template #default="scope">
                        <el-radio-group v-if="scope.row.isModel" v-model="scope.row.dataScope"
                            @change="(val) => handleRadioChange(scope.row, val)">
                            <el-radio v-for="dict in sys_lc_data_scope" :key="dict.value" :value="dict.value">{{
                                dict.label }}</el-radio>
                        </el-radio-group>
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

<script setup name="ModelDataScope">
import { ref, getCurrentInstance } from 'vue';
import { listModelTable } from "@/api/lowCode/model";
import { listRoleDataScope, saveRoleDataScope } from "@/api/lowCode/modelDataScope";
import { listCategoryTree } from "@/api/system/categoryTree";

const { proxy } = getCurrentInstance();
const { sys_lc_data_scope } = proxy.useDict("sys_lc_data_scope");

const visible = ref(false);
const loading = ref(false);
const submitLoading = ref(false);
const currentRoleId = ref();

const mergedList = ref([]);
const flatNodes = ref([]);

/** 打开弹窗 */
function open(roleId) {
    currentRoleId.value = roleId;
    visible.value = true;
    mergedList.value = [];
    flatNodes.value = [];
    loadData();
}

/** 加载模块、分类和已有范围数据 */
function loadData() {
    loading.value = true;

    Promise.all([
        listCategoryTree({ categoryType: 'module_type' }),
        listModelTable({ page: 1, size: 9999 }),
        listRoleDataScope(currentRoleId.value)
    ]).then(([resCat, resMod, resScope]) => {
        const categories = resCat.data || [];
        const models = resMod.data.records || [];
        const scopes = resScope.data || [];

        let allNodes = [];

        // 1. 处理分类节点 (目录)
        categories.forEach(c => {
            allNodes.push({
                id: `cat_${c.id}`, // 加前缀防止主键冲突
                originalId: c.id,
                parentId: c.parentId == 0 ? 0 : `cat_${c.parentId}`,
                isModel: false,
                name: c.label,
                dataScope: null
            });
        });

        // 2. 处理模型节点 (叶子)
        models.forEach(m => {
            let scopeObj = scopes.find(p => p.modelId === m.id);
            allNodes.push({
                id: `mod_${m.id}`,
                modelId: m.id, // 后续提交流程需要
                parentId: m.categoryId ? `cat_${m.categoryId}` : 0, // 挂载到对应分类下，为空则挂最顶层
                isModel: true,
                name: m.moduleName,
                dataScope: scopeObj ? scopeObj.dataScope : null
            });
        });

        flatNodes.value = allNodes;
        // 使用框架自带的 handleTree 组装成树状结构
        mergedList.value = proxy.handleTree(allNodes, "id", "parentId");

        loading.value = false;
    }).catch(() => {
        loading.value = false;
    });
}

/** 级联处理单选选中 (向下传播) */
function handleRadioChange(row, val) {
    cascadeChildren(row, val);
}

function cascadeChildren(node, val) {
    if (node.isModel) {
        node.dataScope = val;
    }
    if (node.children && node.children.length > 0) {
        node.children.forEach(child => {
            cascadeChildren(child, val);
        });
    }
}

/** 提交表单 */
function submitForm() {
    submitLoading.value = true;
    const payload = flatNodes.value
        .filter(n => n.isModel && n.dataScope !== null && n.dataScope !== '')
        .map(item => ({
            modelId: item.modelId,
            dataScope: item.dataScope
        }));

    saveRoleDataScope(currentRoleId.value, payload).then(() => {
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
