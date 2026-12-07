#### 3.6 通用接口代码参考（前端调用模板）

**分类树 / 字典选项（`/system/categoryTree/tree`）** — 详见 **3.1.2**
```javascript
const loadDictOptions = async (columnName, optionsRef) => {
  const res = await request({
    url: '/system/categoryTree/tree',
    method: 'get',
    params: { categoryType: `${tableName}_${columnName}` }
  });
  if (res.code === 200) {
    optionsRef.value = (res.data?.[0]?.children) ? res.data[0].children : (res.data || []);
  }
};
// 模板绑定：:label="item.label"  :value="item.id"
```

**列表（通用接口）**
```javascript
const getList = async () => {
  const res = await request({ url: `/lowCode/data/${tableName}/list`, method: 'get', params: queryParams });
  if (res.code === 200) { list.value = res.rows || []; total.value = res.total || 0; }
};
```

**数据服务调用（自定义 SQL）**
```javascript
const loadByService = async () => {
  const res = await request({ url: `/api/lc/data-service/${serviceCode}`, method: 'post', data: { main_id: recordId.value } });
  if (res.code === 200 && Array.isArray(res.data)) { list.value = res.data; }
};
```

**查看详情**
```javascript
const loadDetail = async () => {
  const res = await request({ url: `/lowCode/data/${tableName}/${currentId.value}`, method: 'get' });
  if (res.code === 200 && res.data) {
    const row = res.data;
    if (row.attachment && typeof row.attachment === 'string') {
      try { row.attachment = JSON.parse(row.attachment); } catch { row.attachment = []; }
    }
    Object.assign(form, row);
  }
};
```

**新增 / 编辑 / 复制提交**
```javascript
const onSubmit = async () => {
  await formRef.value.validate(async (valid) => {
    if (!valid) return;
    submitLoading.value = true;
    try {
      const postData = { ...form };
      if (Array.isArray(postData.attachment)) postData.attachment = JSON.stringify(postData.attachment);
      if (currentMode.value === 'copy') delete postData.id;
      const isEdit = currentMode.value === 'edit';
      const res = await request({
        url: isEdit ? `/lowCode/data/${tableName}/${currentId.value}` : `/lowCode/data/${tableName}`,
        method: isEdit ? 'put' : 'post',
        data: postData
      });
      if (res.code === 200) { ElMessage.success('保存成功'); getList(); }
      else ElMessage.error(res.msg || '提交失败');
    } finally { submitLoading.value = false; }
  });
};
```

**删除**
```javascript
const handleDelete = (row) => {
  const delIds = row?.id || ids.value.join(',');
  ElMessageBox.confirm('是否确认删除选中的数据项？', '提示', { type: 'warning' })
    .then(() => request({ url: `/lowCode/data/${tableName}/${delIds}`, method: 'delete' }))
    .then(() => { getList(); ElMessage.success('删除成功'); })
    .catch(() => {});
};
```

**用户列表 / 部门树（选人、按企业筛选 — 禁止数据服务重写）**
```javascript
const userRes = await request({ url: '/system/user/list', method: 'get', params: { pageNum: 1, pageSize: 20 } })
const deptRes = await request({ url: '/system/dept/tree/list', method: 'get' })
```

**消息提醒 / 流程待办（只读 — 禁止 markRead / approve，禁止数据服务重写）**
```javascript
const inboxRes = await request({ url: '/system/message/inbox', method: 'get', params: { pageNum: 1, pageSize: 10 } })
const todoRes = await request({ url: '/flow/execute/toDoPage', method: 'get', params: { pageNum: 1, pageSize: 10 } })
```

**附件上传 action（CRITICAL — 禁止双重前缀）**
```javascript
// 正确：相对路径。image-upload / file-upload / audio-upload / video-upload 内部会拼 VITE_APP_BASE_API
const getUploadAction = (tName) => `/lowCode/file/upload/${tName}`

// 错误：再拼 __HC_BASE_API__ / VITE_APP_BASE_API → 实际请求变成 /dev-api/dev-api/lowCode/file/upload/...，上传失败
// const getUploadAction = (tName) => `${window.__HC_BASE_API__ || ''}/lowCode/file/upload/${tName}`
```

> 仅当**不**走上述上传组件、直接写裸 `<el-upload :action="...">` 时，才需要 `` `${window.__HC_BASE_API__ || ''}/lowCode/file/upload/${tName}` ``。

* Props 强解构与声明：`defineProps({ id, mode })`。

---
