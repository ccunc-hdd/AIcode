<template>
    <el-dialog title="API 接口测试" v-model="visible" width="700px" append-to-body>
        <el-form label-width="100px">
            <el-form-item label="服务名称">
                <el-input v-model="testForm.name" disabled />
            </el-form-item>
            <el-form-item label="服务编码">
                <el-input v-model="testForm.code" disabled />
            </el-form-item>
            <el-form-item label="接口说明">
                <div
                    style="background-color: #f8f9fa; padding: 10px; border-radius: 4px; border-left: 4px solid #409eff; font-size: 13px; line-height: 1.6;width: 100%;">
                    <p style="margin: 0; font-weight: bold;">调用地址例：</p>
                    <p style="margin: 4px 0;"><code>/api/lowcode/api/execute/{{ testForm.code }}</code></p>
                    <p style="margin: 8px 0 0 0; font-weight: bold;">说明：</p>
                    <ul style="margin: 4px 0; padding-left: 20px;">
                        <li>直接在下方输入参数进行实时测试。</li>
                        <li>参数请使用标准 JSON 格式。</li>
                        <li>支持分页参数：<code>page</code> (页码), <code>perPage</code> (每页数量)。</li>
                    </ul>
                </div>
            </el-form-item>
            <el-form-item label="请求方式">
                <el-radio-group v-model="testForm.method">
                    <el-radio value="GET">GET</el-radio>
                    <el-radio value="POST">POST</el-radio>
                </el-radio-group>
            </el-form-item>
            <el-form-item label="请求参数">
                <el-input type="textarea" :rows="5" v-model="testForm.paramsStr"
                    placeholder="请输入JSON格式参数，例如: {'userId': 1, 'page': 1, 'perPage': 10}" />
            </el-form-item>
            <el-form-item label="返回结果">
                <el-input type="textarea" :rows="10" v-model="testForm.response" disabled />
            </el-form-item>
        </el-form>
        <template #footer>
            <div class="dialog-footer">
                <el-button type="info" icon="DocumentCopy" plain @click="handleCopyUsage">复制调用代码</el-button>
                <el-button type="primary" @click="handleExecuteTest" :loading="testLoading">执 行</el-button>
                <el-button @click="visible = false">关 闭</el-button>
            </div>
        </template>
    </el-dialog>
</template>

<script setup>
import { ref, reactive, watch, computed } from 'vue';
import { DocumentCopy } from '@element-plus/icons-vue';
import { executeDataService } from "@/api/lowCode/dataService";
import { ElMessage } from 'element-plus';
import { copyText } from '@/utils/huidiandian';

const props = defineProps({
    modelValue: {
        type: Boolean,
        default: false
    },
    data: {
        type: Object,
        default: () => ({})
    }
});

const emit = defineEmits(['update:modelValue']);

const visible = computed({
    get: () => props.modelValue,
    set: (val) => emit('update:modelValue', val)
});

const testLoading = ref(false);
const testForm = reactive({
    name: '',
    code: '',
    method: 'GET',
    paramsStr: '{\n  "page": 1,\n  "perPage": 10\n}',
    response: ''
});

/** 解析传递过来的请求/响应参数配置以生成默认参数字符串 */
function getParsedParamsStr(data) {
    if (!data) return '{\n  "page": 1,\n  "perPage": 10\n}';
    
    // 支持 reqParamsJson (请求参数定义) 和 resParamsJson (响应参数定义/用户拼写)
    const jsonStr = data.reqParamsJson || data.resParamsJson;
    if (jsonStr) {
        try {
            const list = typeof jsonStr === 'string' ? JSON.parse(jsonStr) : jsonStr;
            if (Array.isArray(list) && list.length > 0) {
                const paramsObj = {};
                list.forEach(item => {
                    let field = '';
                    let type = 'String';
                    if (typeof item === 'object' && item !== null) {
                        field = item.field || item.name || '';
                        type = item.type || 'String';
                    } else if (typeof item === 'string') {
                        field = item;
                    }
                    
                    if (field) {
                        if (field === 'page') {
                            paramsObj[field] = 1;
                        } else if (field === 'perPage' || field === 'pageSize') {
                            paramsObj[field] = 10;
                        } else {
                            paramsObj[field] = null;
                        }
                    }
                });
                if (Object.keys(paramsObj).length > 0) {
                    return JSON.stringify(paramsObj, null, 2);
                }
            }
        } catch (e) {
            console.error("解析请求参数 JSON 失败:", e);
        }
    }
    
    return '{\n  "page": 1,\n  "perPage": 10\n}';
}

watch(() => props.data, (newVal) => {
    if (newVal && newVal.code) {
        testForm.name = newVal.name || '';
        testForm.code = newVal.code || '';
        testForm.method = newVal.method || 'GET';
        testForm.paramsStr = newVal.paramsStr || getParsedParamsStr(newVal);
        testForm.response = '';
    }
}, { immediate: true });

/** 执行接口测试 */
function handleExecuteTest() {
    let params = {};
    if (testForm.paramsStr) {
        try {
            params = JSON.parse(testForm.paramsStr);
        } catch (e) {
            ElMessage.error("JSON参数格式错误: " + e.message);
            return;
        }
    }
    testLoading.value = true;
    executeDataService(testForm.code, testForm.method, params).then(res => {
        testLoading.value = false;
        testForm.response = JSON.stringify(res, null, 2);
    }).catch(err => {
        testLoading.value = false;
        testForm.response = JSON.stringify(err, null, 2);
    });
}

/** 复制调用示例 */
function handleCopyUsage() {
    const method = (testForm.method || 'GET').toLowerCase();
    const paramField = method === 'get' ? 'params' : 'data';
    const codeSnippet = `request({
    url: '/lowcode/api/execute/${testForm.code}',
    method: '${method}',
    ${paramField}: ${testForm.paramsStr}
}).then(res => {
    // console.log('请求结果:', res);
});`;
    
    copyText(codeSnippet).then(() => {
        ElMessage.success("代码片段已复制到剪贴板");
    }).catch(err => {
        ElMessage.error("复制失败: " + err.message);
    });
}
</script>
