# Data Service AI Config Persistence Implementation Plan

> **For Claude:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** Persistently store AI SQL configuration parameters (selected modules, function type, query output type, list size, prompt text, and AI SQL) in the `config_json` field of the `sys_lc_data_service` table, and automatically restore them when editing a data service.

**Architecture:** Use Scheme A. Serialize the AI config parameters as a JSON object under the `aiConfig` key in `form.value.configJson` upon applying AI SQL or submitting the main form. Deserialize and restore this state to `aiSqlDialog` and `selectedModuleCache` when the data service is loaded.

**Tech Stack:** Vue 3 (setup syntax), Element Plus, JavaScript/JSON

---

### Task 1: Initialize State and Reset Logic

**Files:**
- Modify: `/Volumes/MacData/projects/base-ry/huidiandian-ui/src/components/lowCode/DataServiceDialog.vue`

**Step 1: Declare the `aiSqlDialogOpened` Ref**

Add the declaration for `aiSqlDialogOpened` right after `aiSqlDialog`:
```javascript
const aiSqlDialogOpened = ref(false);
```

**Step 2: Update `reset()` Function**

Update the `reset()` function to reset the AI dialog state and `aiSqlDialogOpened` flag:
```javascript
function reset() {
    form.value = {
        id: undefined,
        name: undefined,
        code: undefined,
        type: "2",
        modelId: undefined,
        modelName: undefined,
        configJson: undefined,
        customSql: undefined,
        status: "0",
        isCache: "0",
        cacheTime: 60,
        isLimit: "0",
        limitCount: 100,
        limitTime: 60,
        requirementDesc: undefined,
        remark: undefined
    };
    columnList.value = [];
    helperModelName.value = null;
    
    // 重置 AI 配置与标记
    aiSqlDialogOpened.value = false;
    aiSqlDialog.selectedModuleIds = [];
    aiSqlDialog.promptText = '';
    aiSqlDialog.aiSql = '';
    aiSqlDialog.functionType = 'select';
    aiSqlDialog.queryOutput = 'list';
    aiSqlDialog.listSize = 10;
    
    if (proxy.$refs.dataServiceRef) {
        proxy.$refs.dataServiceRef.resetFields();
    }
}
```

**Step 3: Verify Code Syntax**
Check that the Vue compiler doesn't report syntax or lint errors.

---

### Task 2: Implement Save and Serialization

**Files:**
- Modify: `/Volumes/MacData/projects/base-ry/huidiandian-ui/src/components/lowCode/DataServiceDialog.vue`

**Step 1: Add `saveAiConfig()` Helper Function**

Add the serialization helper function below the reactive declarations:
```javascript
/** 序列化并保存 AI 配置参数到 configJson */
function saveAiConfig() {
    const selectedModules = aiSqlDialog.selectedModuleIds.map(id => {
        return selectedModuleCache[id] || { id, tableName: `ID:${id}`, moduleName: '' };
    });
    const aiConfig = {
        selectedModules,
        functionType: aiSqlDialog.functionType,
        queryOutput: aiSqlDialog.queryOutput,
        listSize: aiSqlDialog.listSize,
        promptText: aiSqlDialog.promptText,
        aiSql: aiSqlDialog.aiSql
    };
    form.value.configJson = JSON.stringify({ aiConfig });
}
```

**Step 2: Update `applyAiSql()` to Save AI Configuration**

Update the implementation of `applyAiSql` to invoke `saveAiConfig()`:
```javascript
function applyAiSql() {
    if (!aiSqlDialog.aiSql) {
        proxy.$modal.msgWarning("请先生成 SQL");
        return;
    }
    form.value.customSql = aiSqlDialog.aiSql;
    
    // 保存 AI 相关的配置参数到主表单 configJson 字段
    saveAiConfig();
    
    aiSqlDialog.open = false;
    proxy.$modal.msgSuccess("已应用 AI SQL，原 SQL 已替换");
}
```

**Step 3: Update `submitForm()` to Auto-Save AI Configuration**

Update the implementation of `submitForm` to automatically capture the latest AI parameters before submitting to the backend (if the AI dialog has been opened):
```javascript
function submitForm() {
    proxy.$refs.dataServiceRef.validate(valid => {
        if (valid) {
            // 如果曾打开编辑过 AI 弹窗，提交前同步最新的配置
            if (aiSqlDialogOpened.value) {
                saveAiConfig();
            }
            const action = form.value.id ? updateDataService : addDataService;
            action(form.value).then(res => {
                proxy.$modal.msgSuccess(form.value.id ? "修改成功" : "新增成功");
                visible.value = false;
                emit('success', form.value);
            });
        }
    });
}
```

**Step 4: Verify Saving Logic Flow**
Ensure compilation is successful.

---

### Task 3: Implement Restore and Dialog Opening Logic

**Files:**
- Modify: `/Volumes/MacData/projects/base-ry/huidiandian-ui/src/components/lowCode/DataServiceDialog.vue`

**Step 1: Add `restoreAiConfig()` Helper Function**

Add the deserialization helper function:
```javascript
/** 反序列化并回显 AI 配置参数 */
function restoreAiConfig() {
    if (form.value.configJson && form.value.type === '2') {
        try {
            const config = JSON.parse(form.value.configJson);
            if (config && config.aiConfig) {
                const aiConfig = config.aiConfig;
                const modules = aiConfig.selectedModules || [];
                aiSqlDialog.selectedModuleIds = modules.map(m => m.id);
                
                // 回填到所选模块的缓存中，保证前端标签能正常显示名称和表名
                modules.forEach(m => {
                    selectedModuleCache[m.id] = m;
                });
                
                aiSqlDialog.functionType = aiConfig.functionType || 'select';
                aiSqlDialog.queryOutput = aiConfig.queryOutput || 'list';
                aiSqlDialog.listSize = aiConfig.listSize !== undefined ? aiConfig.listSize : 10;
                aiSqlDialog.promptText = aiConfig.promptText || '';
                aiSqlDialog.aiSql = aiConfig.aiSql || '';
            }
        } catch (e) {
            console.error("解析 AI 配置 JSON 失败:", e);
        }
    }
}
```

**Step 2: Update `onOpen()` and `loadDetail()` to Call `restoreAiConfig()`**

Update `onOpen()`:
```javascript
function onOpen() {
    if (props.data && (props.data.id || props.data.code)) {
        form.value = { ...props.data };
        // 如果没有完整数据，可以异步加载
        if (form.value.id && !form.value.customSql && form.value.type === '2') {
            loadDetail(form.value.id);
        } else {
            restoreAiConfig();
        }
    } else {
        reset();
        if (props.data) {
            form.value = {
                ...form.value,
                ...props.data
            };
            restoreAiConfig();
        }
    }
}
```

Update `loadDetail()`:
```javascript
function loadDetail(id) {
    getDataService(id).then(res => {
        form.value = res.data;
        restoreAiConfig();
    });
}
```

**Step 3: Modify `onAiSqlDialogOpen()` to Remove State Overwrite**

Modify the `onAiSqlDialogOpen()` function so that it registers the dialog opening, but does NOT reset the already restored or modified parameters:
```javascript
function onAiSqlDialogOpen() {
    aiSqlDialogOpened.value = true;
    if (!aiSqlDialog.moduleOptions.length) {
        loadAiModuleOptions();
    }
}
```

**Step 4: Run Verification and Test**
Open the application to verify that the configurations are correctly persisted and restored.
