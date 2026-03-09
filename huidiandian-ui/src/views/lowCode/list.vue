<template>
  <div class="app-container">
    <el-row :gutter="20">
      <el-col :span="24">
        <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="80px">
          <el-form-item label="页面名称" prop="pageName">
            <el-input v-model="queryParams.pageName" placeholder="请输入页面名称" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="页面路径" prop="pagePath">
            <el-input v-model="queryParams.pagePath" placeholder="请输入页面路径" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="状态" prop="status">
            <el-select v-model="queryParams.status" placeholder="页面状态" clearable>
              <el-option label="启用" :value="1" />
              <el-option label="禁用" :value="0" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
            <el-button icon="Refresh" @click="resetQuery">重置</el-button>
          </el-form-item>
        </el-form>

        <el-row :gutter="10" class="mb8">
          <el-col :span="1.5">
            <el-button type="primary" plain icon="plus" @click="handleAdd"
              v-if="checkPermi(['lowcode:design:add'])">新增</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button type="success" plain icon="edit" :disabled="single" @click="handleUpdate"
              v-if="checkPermi(['lowcode:design:edit'])">修改</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button type="danger" plain icon="delete" :disabled="multiple" @click="handleDelete"
              v-if="checkPermi(['lowcode:design:remove'])">删除</el-button>
          </el-col>
          <el-col :span="1.5" v-if="queryParams.modelId">
            <el-button type="warning" plain icon="refresh" @click="handleGeneratePages"
              v-if="checkPermi(['lowcode:design:edit'])">生成默认页面</el-button>
          </el-col>
          <right-toolbar v-model:showSearch="showSearch" @queryTable="getList" :columns="columns"></right-toolbar>
        </el-row>

        <el-table v-loading="loading" :data="pageList" @selection-change="handleSelectionChange">
          <el-table-column type="selection" width="55" align="left" />
          <el-table-column prop="pageName" label="页面名称" align="left" v-if="columns.pageName.visible"
            :show-overflow-tooltip="true" />
          <el-table-column prop="pagePath" label="页面路径" align="left" v-if="columns.pagePath.visible"
            :show-overflow-tooltip="true" />
          <el-table-column prop="pageType" label="页面类别" width="120" align="left" v-if="columns.pageType.visible">
            <template #default="scope">
              <dict-tag :options="lc_page_type" :value="scope.row.pageType" />
            </template>
          </el-table-column>
          <el-table-column prop="status" label="状态" width="80" align="left" v-if="columns.status.visible">
            <template #default="scope">
              <el-switch v-model="scope.row.status" :active-value="1" :inactive-value="0"
                @change="handleStatusChange(scope.row)"></el-switch>
            </template>
          </el-table-column>
          <el-table-column prop="createTime" label="创建时间" width="180" align="left" v-if="columns.createTime.visible">
            <template #default="scope">
              <span>{{ parseTime(scope.row.createTime) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="200" align="left" class-name="small-padding fixed-width">
            <template #default="scope">
              <el-button link type="primary" icon="View" @click="handlePreview(scope.row)">预览</el-button>
              <el-button link type="primary" icon="EditPen" @click="handleDesign(scope.row)"
                v-hasPermi="['lowcode:design:design']">设计</el-button>

              <el-dropdown v-if="checkPermi(['lowcode:design:edit', 'lowcode:design:add', 'lowcode:design:remove'])"
                style="margin: 0 10px; vertical-align: middle;">
                <el-button link type="primary" icon="d-arrow-right">更多</el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item icon="edit" @click="handleUpdate(scope.row)"
                      v-if="checkPermi(['lowcode:design:edit'])">修改</el-dropdown-item>
                    <el-dropdown-item icon="document-copy" @click="handleCopy(scope.row)"
                      v-if="checkPermi(['lowcode:design:add'])">复制</el-dropdown-item>
                    <el-dropdown-item icon="delete" @click="handleDelete(scope.row)"
                      v-if="checkPermi(['lowcode:design:remove'])">删除</el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </template>
          </el-table-column>
        </el-table>
        <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
          v-model:limit="queryParams.pageSize" @pagination="getList" />
      </el-col>
    </el-row>

    <!-- 添加或修改页面配置对话框 -->
    <el-dialog :title="title" v-model="open" width="500px" append-to-body>
      <el-form :model="form" :rules="rules" ref="formRef" label-width="80px">
        <el-row>
          <el-col :span="24">
            <el-form-item label="页面名称" prop="pageName">
              <el-input v-model="form.pageName" placeholder="请输入页面名称" maxlength="30" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="页面路径" prop="pagePath">
              <el-input v-model="form.pagePath" placeholder="请输入页面路径" maxlength="30" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="状态">
              <el-radio-group v-model="form.status">
                <el-radio :label="1">启用</el-radio>
                <el-radio :label="0">禁用</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="备注">
              <el-input v-model="form.remark" type="textarea" placeholder="请输入备注" maxlength="100" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="cancel">取消</el-button>
          <el-button type="primary" @click="submitForm">确定</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="LowCodeList">
import { ref, reactive, onMounted, toRefs, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { getCurrentInstance } from 'vue'
import RightToolbar from '@/components/RightToolbar'
import Pagination from '@/components/Pagination'
import { listPage, getPage, addPage, updatePage, delPage, copyPage } from '@/api/lowCode/page'
import { generateDefaultPages } from '@/api/lowCode/model'
import { checkPermi } from "@/utils/permission";

const router = useRouter()
const route = useRoute()
const { proxy } = getCurrentInstance()

const { lc_page_type } = proxy.useDict('lc_page_type')

const pageList = ref([])
const open = ref(false)
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const single = ref(true)
const multiple = ref(true)
const total = ref(0)
const title = ref("")

// 列显隐信息
const columns = ref({
  id: { label: 'ID', visible: true },
  pageName: { label: '页面名称', visible: true },
  pagePath: { label: '页面路径', visible: true },
  pageType: { label: '页面类别', visible: true },
  status: { label: '状态', visible: true },
  createTime: { label: '创建时间', visible: true }
})

const data = reactive({
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    pageName: undefined,
    pagePath: undefined,
    pageType: undefined,
    status: undefined,
    modelId: undefined
  },
  form: {
    id: undefined,
    pageName: undefined,
    pagePath: undefined,
    pageCode: undefined,
    pageType: 'page',
    status: 1,
    remark: undefined,
    modelId: undefined
  },
  rules: {
    pageName: [{ required: true, message: "请输入页面名称", trigger: "blur" }],
    pagePath: [{ required: true, message: "请输入页面路径", trigger: "blur" }]
  }
})

const { queryParams, form, rules } = toRefs(data)

/** 查询页面列表 */
function getList() {
  loading.value = true
  // 直接透传 queryParams，后端接口已支持 modelId 过滤
  listPage(queryParams.value).then(response => {
    loading.value = false
    console.log('Response data:', response)

    // 检查 response 是否存在
    if (!response) {
      proxy.$modal.msgError('获取页面列表失败：接口无返回数据')
      return
    }

    // 处理接口返回数据
    if (response.code === 200 || response.code === 0) {
      if (response.data) {
        if (response.data.records) {
          // 标准分页格式
          pageList.value = response.data.records
          // 确保 total 是数字类型
          total.value = parseInt(response.data.total) || 0
          console.log('Total records:', total.value)
        } else if (Array.isArray(response.data)) {
          // 直接返回列表
          pageList.value = response.data
          total.value = response.data.length
          console.log('Array data - Total records:', total.value)
        } else {
          proxy.$modal.msgError('获取页面列表失败：数据格式不正确')
        }
      } else {
        pageList.value = []
        total.value = 0
        console.log('No data returned')
      }
    } else {
      proxy.$modal.msgError(response.msg || '获取页面列表失败')
    }
  }).catch(error => {
    loading.value = false
    console.error('Error getting page list:', error)
    proxy.$modal.msgError('获取页面列表失败')
  })
}

/** 状态修改 */
function handleStatusChange(row) {
  let text = row.status === 1 ? "启用" : "停用";
  proxy.$modal.confirm('确认要"' + text + '""' + row.pageName + '"页面吗?').then(function () {
    return updatePage(row);
  }).then(() => {
    proxy.$modal.msgSuccess(text + "成功");
  }).catch(function () {
    row.status = row.status === 1 ? 0 : 1;
  });
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  proxy.resetForm("queryRef")
  handleQuery()
}

/** 删除按钮操作 */
function handleDelete(row) {
  const pageIds = row.id || ids.value
  proxy.$modal.confirm('是否确认删除页面编号为"' + pageIds + '"的数据项？').then(function () {
    return delPage(pageIds)
  }).then(data => {
    if (data.code === 200) {
      getList()
      proxy.$modal.msgSuccess("删除成功")
    } else {
      proxy.$modal.msgError(data.msg || '删除失败')
    }
  }).catch(() => { })
}

/** 复制按钮操作 */
function handleCopy(row) {
  proxy.$modal.confirm('是否确认复制页面名称为"' + row.pageName + '"的数据项？').then(function () {
    return copyPage(row.id)
  }).then(data => {
    if (data.code === 200) {
      getList()
      proxy.$modal.msgSuccess("复制成功")
    } else {
      proxy.$modal.msgError(data.msg || '复制失败')
    }
  }).catch(() => { })
}

/** 选择条数  */
function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id)
  single.value = selection.length != 1
  multiple.value = !selection.length
}

/** 重置操作表单 */
function reset() {
  form.value = {
    id: undefined,
    pageName: undefined,
    pagePath: undefined,
    pageCode: undefined,
    pageType: 'page',
    status: 1,
    remark: undefined,
    modelId: undefined
  }
  proxy.resetForm("formRef")
}

/** 取消按钮 */
function cancel() {
  open.value = false
  reset()
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  if (queryParams.value.modelId) {
    form.value.modelId = queryParams.value.modelId
  }
  open.value = true
  title.value = "添加页面"
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  let pageId
  if (row && row.id) {
    pageId = row.id
  } else if (ids.value && ids.value.length > 0) {
    pageId = ids.value[0]
  } else {
    return
  }
  // 调用后端接口获取页面详情
  getPage(pageId).then(data => {
    if (data.code === 200) {
      form.value = data.data
      open.value = true
      title.value = "修改页面"
    } else {
      proxy.$modal.msgError(data.msg || '获取页面详情失败')
    }
  }).catch(error => {
    console.error('Error getting page detail:', error)
    proxy.$modal.msgError('获取页面详情失败')
  })
}

/** 提交按钮 */
function submitForm() {
  proxy.$refs["formRef"].validate(valid => {
    if (valid) {
      if (form.value.id != undefined) {
        // 调用后端接口更新页面
        updatePage(form.value).then(data => {
          if (data.code === 200) {
            proxy.$modal.msgSuccess("修改成功")
            open.value = false
            getList()
          } else {
            proxy.$modal.msgError(data.msg || '修改失败')
          }
        }).catch(error => {
          console.error('Error updating page:', error)
          proxy.$modal.msgError('修改失败')
        })
      } else {
        // 生成唯一的页面代码
        const pageName = form.value.pageName || ''
        const timestamp = new Date().getTime()
        const pageCode = pageName.replace(/\s+/g, '_').toLowerCase() + '_' + timestamp
        form.value.pageCode = pageCode

        // 调用后端接口新增页面
        addPage(form.value).then(data => {
          if (data.code === 200) {
            proxy.$modal.msgSuccess("新增成功")
            open.value = false
            getList()
          } else {
            proxy.$modal.msgError(data.msg || '新增失败')
          }
        }).catch(error => {
          console.error('Error adding page:', error)
          proxy.$modal.msgError('新增失败')
        })
      }
    }
  })
}

/** 设计按钮操作 */
function handleDesign(row) {
  const path = row.pageType === 'form' ? "/low-code/design-form/" : "/low-code/design/";
  const routeData = router.resolve({ path: path + row.id });
  window.open(routeData.href, '_blank');
}

/** 预览页面按钮操作 */
function handlePreview(row) {
  if (!row.pagePath) {
    proxy.$modal.msgError("缺少页面路径");
    return;
  }
  const path = row.pagePath.startsWith('/') ? row.pagePath.substring(1) : row.pagePath;
  router.push({
    path: '/lc/' + path,
    query: { pageName: row.pageName }
  });
}

/** 重新生成默认页面操作 */
function handleGeneratePages() {
  const modelId = queryParams.value.modelId;
  if (!modelId) return;

  proxy.$modal.confirm('确认要根据当前模型定义重新生成默认页面吗？这将覆盖现有默认页面的 Schema 配置。').then(function () {
    loading.value = true;
    return generateDefaultPages(modelId);
  }).then(data => {
    loading.value = false;
    if (data.code === 200) {
      proxy.$modal.msgSuccess("生成成功");
      getList();
    } else {
      proxy.$modal.msgError(data.msg || "生成失败");
    }
  }).catch(() => {
    loading.value = false;
  });
}

onMounted(() => {
  if (route.query && route.query.modelId) {
    const mId = route.query.modelId;
    // 强制转换为原始字符串，消除 Proxy 导致 TypeError 的风险
    queryParams.value.modelId = Array.isArray(mId) ? String(mId[0]) : String(mId);
  }
  getList()
})

watch(() => route.query.modelId, (newVal) => {
  if (newVal) {
    queryParams.value.modelId = Array.isArray(newVal) ? String(newVal[0]) : String(newVal);
  } else {
    queryParams.value.modelId = undefined;
  }
  handleQuery();
})
</script>

<style scoped>
.app-container {
  padding: 20px;
}

.dialog-footer {
  width: 100%;
  display: flex;
  justify-content: flex-end;
}
</style>