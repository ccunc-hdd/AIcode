<template>
    <div class="app-container">
        <el-card class="box-card">
            <template #header>
                <div class="card-header">
                    <span>{{ title }}</span>
                </div>
            </template>
            <el-form ref="categoryTreeRef" :model="form" :rules="rules" label-width="120px">
                <el-row :gutter="20">
                    <el-col :span="24">
                        <el-form-item label="上级分类" prop="parentId">
                            <el-tree-select v-model="form.parentId" :data="categoryOptions"
                                :props="{ value: 'id', label: 'name', children: 'children' }" value-key="id"
                                placeholder="选择上级分类" check-strictly />
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="类别标识" prop="categoryType">
                            <el-input v-model="form.categoryType" placeholder="大类区分标识(必填)" />
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="节点名称" prop="nodeName">
                            <el-input v-model="form.nodeName" placeholder="请输入节点名称" />
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="节点值" prop="nodeValue">
                            <el-input v-model="form.nodeValue" placeholder="请输入节点值" />
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="显示排序" prop="orderNum">
                            <el-input-number v-model="form.orderNum" controls-position="right" :min="0" />
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="状态" prop="status">
                            <el-radio-group v-model="form.status">
                                <el-radio v-for="dict in sys_normal_disable" :key="dict.value" :label="dict.value">{{
                                    dict.label }}</el-radio>
                            </el-radio-group>
                        </el-form-item>
                    </el-col>
                    <el-col :span="24">
                        <el-form-item label="扩展JSON" prop="extData">
                            <el-input v-model="form.extData" type="textarea" :rows="4" placeholder="JSON对象扩展用" />
                        </el-form-item>
                    </el-col>
                </el-row>
                <div style="text-align: center; margin-top: 20px;">
                    <el-button type="primary" @click="submitForm">保 存</el-button>
                    <el-button @click="handleClose">返 回</el-button>
                </div>
            </el-form>
        </el-card>
    </div>
</template>

<script setup name="CategoryTreeEdit">
import { getCategoryTree, addCategoryTree, updateCategoryTree, listCategoryTree } from "@/api/system/categoryTree";
import { getCurrentInstance, reactive, ref, toRefs, onMounted } from "vue";
import { useRoute, useRouter } from "vue-router";
import { getAppPath } from "@/utils/huidiandian";

const { proxy } = getCurrentInstance();
const route = useRoute();
const router = useRouter();
const { sys_normal_disable } = proxy.useDict('sys_normal_disable');

const title = ref("新增树形类别");
const categoryOptions = ref([]);

const data = reactive({
    form: {
        id: undefined,
        parentId: 0,
        categoryType: undefined,
        nodeName: undefined,
        nodeValue: undefined,
        orderNum: 0,
        status: "0",
        extData: undefined
    },
    rules: {
        parentId: [{ required: true, message: "上级类别不能为空", trigger: "blur" }],
        categoryType: [{ required: true, message: "类别标识不能为空", trigger: "blur" }],
        nodeName: [{ required: true, message: "节点名称不能为空", trigger: "blur" }],
        orderNum: [{ required: true, message: "显示排序不能为空", trigger: "blur" }]
    }
});

const { form, rules } = toRefs(data);

/** 查询下拉树结构 */
function getTreeselect() {
    listCategoryTree().then(response => {
        categoryOptions.value = [];
        const topNode = { id: 0, name: '顶级分类', children: [] };
        topNode.children = proxy.handleTree(response.data, "id");
        categoryOptions.value.push(topNode);
    });
}

/** 提交按钮 */
function submitForm() {
    proxy.$refs["categoryTreeRef"].validate(valid => {
        if (valid) {
            if (form.value.id != undefined) {
                updateCategoryTree(form.value).then(response => {
                    proxy.$modal.msgSuccess("修改成功");
                    handleClose();
                });
            } else {
                addCategoryTree(form.value).then(response => {
                    proxy.$modal.msgSuccess("新增成功");
                    handleClose();
                });
            }
        }
    });
}

/** 关闭并返回 */
function handleClose() {
    const obj = { path: getAppPath("/ai/assist") };
    proxy.$tab.closeOpenPage(obj);
}

onMounted(() => {
    getTreeselect();
    const id = route.params.id || route.query.id;
    if (id) {
        title.value = "修改树形类别";
        getCategoryTree(id).then(response => {
            form.value = response.data;
        });
    } else {
        if (route.query.categoryType) {
            form.value.categoryType = route.query.categoryType;
        }
        if (route.query.parentId) {
            form.value.parentId = Number(route.query.parentId);
        }
        if (route.query.nodeName) {
            form.value.nodeName = route.query.nodeName;
        }
    }
});
</script>

<style scoped>
.card-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
}
</style>
