<template>
   <div class="app-container">
      <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" class="lc-query-form">
         <el-form-item prop="menuName">
            <el-input v-model="queryParams.menuName" placeholder="请输入菜单名称" clearable @keyup.enter="handleQuery" />
         </el-form-item>
         <el-form-item prop="status">
            <el-select v-model="queryParams.status" placeholder="请选择菜单状态" clearable>
               <el-option label="全部" value="" />
               <el-option v-for="dict in sys_normal_disable" :key="dict.value" :label="dict.label"
                  :value="dict.value" />
            </el-select>
         </el-form-item>
      </el-form>

      <div class="lc-operation-toolbar mb8">
         <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
         <el-button icon="Refresh" @click="resetQuery">重置</el-button>
         <el-button type="primary" plain icon="Plus" @click="handleAdd"
            v-hasPermi="['system:menu:add']">添加</el-button>
         <el-button type="success" plain icon="Edit" :disabled="single" @click="handleUpdate(selectedRows[0])"
            v-hasPermi="['system:menu:edit']">修改</el-button>
         <el-button type="danger" plain icon="Delete" :disabled="single" @click="handleDelete(selectedRows[0])"
            v-hasPermi="['system:menu:remove']">删除</el-button>
         <el-button type="info" plain icon="Sort" @click="toggleExpandAll">展开/折叠</el-button>
         <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
      </div>

      <el-table ref="rowSelectionTableRef" v-if="refreshTable" v-loading="loading" :data="menuList" row-key="id" :key="tableKey" id="menuDragTable"
         :row-class-name="getRowClassName" style="width: 100%" @selection-change="handleSelectionChange"
         @row-click="handleTableRowClick"
         :default-expand-all="isExpandAll" :tree-props="{ children: 'children', hasChildren: 'hasChildren', checkStrictly: true }">
         <el-table-column type="selection" width="55" align="left" />
         <el-table-column type="index" label="序号" width="70" align="left" />
         <el-table-column prop="menuName" label="菜单名称" :show-overflow-tooltip="true" width="220">
            <template #default="scope">
               <el-icon v-if="scope.row.menuType !== 'F' && !isFixedRootMenu(scope.row)" class="drag-handle"
                  style="margin-right: 5px; cursor: move; vertical-align: middle;"><Rank /></el-icon>
               <span style="vertical-align: middle;">{{ scope.row.menuName }}</span>
            </template>
         </el-table-column>
         <el-table-column prop="icon" label="图标" align="left" width="100">
            <template #default="scope">
               <svg-icon :icon-class="scope.row.icon" />
            </template>
         </el-table-column>
         <el-table-column prop="orderNum" label="排序" width="60"></el-table-column>
         <el-table-column prop="perms" label="权限标识" :show-overflow-tooltip="true"></el-table-column>
         <el-table-column prop="component" label="组件路径" :show-overflow-tooltip="true"></el-table-column>
         <el-table-column prop="status" label="状态" width="80">
            <template #default="scope">
               <dict-tag :options="sys_normal_disable" :value="scope.row.status" />
            </template>
         </el-table-column>
         <el-table-column prop="displayRange" label="显示范围" width="240" :show-overflow-tooltip="true">
            <template #default="scope">
               <dict-tag :options="sys_menu_display_range"
                  :value="scope.row.displayRange ? scope.row.displayRange.split(',') : []" />
            </template>
         </el-table-column>
         <el-table-column prop="isMobile" label="手机端" width="80" align="left">
            <template #default="scope">
               <el-tag v-if="scope.row.isMobile === '0'" type="success" size="small">是</el-tag>
               <el-tag v-else type="info" size="small">否</el-tag>
            </template>
         </el-table-column>
         <el-table-column label="创建时间" align="left" width="160" prop="createTime">
            <template #default="scope">
               <span>{{ parseTime(scope.row.createTime) }}</span>
            </template>
         </el-table-column>
         <el-table-column label="操作" align="left" width="100" class-name="small-padding fixed-width">
            <template #default="scope">
               <el-button link type="primary" icon="Plus" @click="handleAdd(scope.row)"
                  v-hasPermi="['system:menu:add']">增加</el-button>
            </template>
         </el-table-column>
      </el-table>

      <!-- 添加或修改菜单对话框 -->
      <el-dialog :title="title" v-model="open" width="680px" append-to-body>
         <el-form ref="menuRef" :model="form" :rules="rules" label-width="100px">
            <el-row>
               <el-col :span="24">
                  <el-form-item label="上级菜单">
                     <el-tree-select v-model="form.parentId" :data="menuOptions"
                        :props="{ value: 'id', label: 'menuName', children: 'children' }" value-key="id"
                        placeholder="选择上级菜单" check-strictly />
                  </el-form-item>
               </el-col>
               <el-col :span="24">
                  <el-form-item label="菜单类型" prop="menuType">
                     <el-radio-group v-model="form.menuType">
                        <el-radio value="M">目录</el-radio>
                        <el-radio value="C">菜单</el-radio>
                        <el-radio value="F">按钮</el-radio>
                     </el-radio-group>
                  </el-form-item>
               </el-col>
               <el-col :span="12" v-if="form.menuType != 'F'">
                  <el-form-item label="菜单图标" prop="icon">
                     <el-popover placement="bottom-start" :width="540" trigger="click">
                        <template #reference>
                           <el-input v-model="form.icon" placeholder="点击选择图标" @blur="showSelectIcon" readonly>
                              <template #prefix>
                                 <svg-icon v-if="form.icon" :icon-class="form.icon" class="el-input__icon"
                                    style="height: 32px;width: 16px;" />
                                 <el-icon v-else style="height: 32px;width: 16px;">
                                    <search />
                                 </el-icon>
                              </template>
                           </el-input>
                        </template>
                        <icon-select ref="iconSelectRef" @selected="selected" :active-icon="form.icon" />
                     </el-popover>
                  </el-form-item>
               </el-col>
               <el-col :span="12">
                  <el-form-item label="显示排序" prop="orderNum">
                     <el-input-number v-model="form.orderNum" controls-position="right" :min="0" />
                  </el-form-item>
               </el-col>
               <el-col :span="12">
                  <el-form-item label="菜单名称" prop="menuName">
                     <el-input v-model="form.menuName" placeholder="请输入菜单名称" />
                  </el-form-item>
               </el-col>
               <el-col :span="12" v-if="form.menuType == 'C'">
                  <el-form-item prop="routeName">
                     <template #label>
                        <span>
                           <el-tooltip
                              content="默认不填则和路由地址相同：如地址为：`user`，则名称为`User`（注意：因为router会删除名称相同路由，为避免名字的冲突，特殊情况下请自定义，保证唯一性）"
                              placement="top">
                              <el-icon><question-filled /></el-icon>
                           </el-tooltip>
                           路由名称
                        </span>
                     </template>
                     <el-input v-model="form.routeName" placeholder="请输入路由名称" />
                  </el-form-item>
               </el-col>
               <el-col :span="12" v-if="form.menuType != 'F'">
                  <el-form-item>
                     <template #label>
                        <span>
                           <el-tooltip content="选择是外链则路由地址需要以`http(s)://`开头" placement="top">
                              <el-icon><question-filled /></el-icon>
                           </el-tooltip>是否外链
                        </span>
                     </template>
                     <el-radio-group v-model="form.isFrame">
                        <el-radio value="0">是</el-radio>
                        <el-radio value="1">否</el-radio>
                     </el-radio-group>
                  </el-form-item>
               </el-col>
               <el-col :span="12" v-if="form.menuType != 'F'">
                  <el-form-item prop="path">
                     <template #label>
                        <span>
                           <el-tooltip content="访问的路由地址，如：`user`，如外网地址需内链访问则以`http(s)://`开头" placement="top">
                              <el-icon><question-filled /></el-icon>
                           </el-tooltip>
                           路由地址
                        </span>
                     </template>
                     <el-input v-model="form.path" placeholder="请输入路由地址" />
                  </el-form-item>
               </el-col>
               <el-col :span="12" v-if="form.menuType == 'C'">
                  <el-form-item prop="component">
                     <template #label>
                        <span>
                           <el-tooltip content="访问的组件路径，如：`system/user/index`，默认在`views`目录下" placement="top">
                              <el-icon><question-filled /></el-icon>
                           </el-tooltip>
                           组件路径
                        </span>
                     </template>
                     <el-input v-model="form.component" placeholder="请输入组件路径" />
                  </el-form-item>
               </el-col>
               <el-col :span="12" v-if="form.menuType != 'M'">
                  <el-form-item>
                     <el-input v-model="form.perms" placeholder="请输入权限标识" maxlength="100" />
                     <template #label>
                        <span>
                           <el-tooltip content="控制器中定义的权限字符，如：@PreAuthorize(`@ss.hasPermi('system:user:list')`)"
                              placement="top">
                              <el-icon><question-filled /></el-icon>
                           </el-tooltip>
                           权限字符
                        </span>
                     </template>
                  </el-form-item>
               </el-col>
               <el-col :span="12" v-if="form.menuType == 'C'">
                  <el-form-item>
                     <el-input v-model="form.query" placeholder="请输入路由参数" maxlength="255" />
                     <template #label>
                        <span>
                           <el-tooltip content='访问路由的默认传递参数，如：`{"id": 1, "name": "ry"}`' placement="top">
                              <el-icon><question-filled /></el-icon>
                           </el-tooltip>
                           路由参数
                        </span>
                     </template>
                  </el-form-item>
               </el-col>
               <el-col :span="12" v-if="form.menuType == 'C'">
                  <el-form-item>
                     <template #label>
                        <span>
                           <el-tooltip content="选择是则会被`keep-alive`缓存，需要匹配组件的`name`和地址保持一致" placement="top">
                              <el-icon><question-filled /></el-icon>
                           </el-tooltip>
                           是否缓存
                        </span>
                     </template>
                     <el-radio-group v-model="form.isCache">
                        <el-radio value="0">缓存</el-radio>
                        <el-radio value="1">不缓存</el-radio>
                     </el-radio-group>
                  </el-form-item>
               </el-col>
               <el-col :span="12" v-if="form.menuType != 'F'">
                  <el-form-item>
                     <template #label>
                        <span>
                           <el-tooltip content="选择隐藏则路由将不会出现在侧边栏，但仍然可以访问" placement="top">
                              <el-icon><question-filled /></el-icon>
                           </el-tooltip>
                           显示状态
                        </span>
                     </template>
                     <el-radio-group v-model="form.visible">
                        <el-radio v-for="dict in sys_show_hide" :key="dict.value" :value="dict.value">{{ dict.label
                        }}</el-radio>
                     </el-radio-group>
                  </el-form-item>
               </el-col>
               <el-col :span="12">
                  <el-form-item>
                     <template #label>
                        <span>
                           <el-tooltip content="选择停用则路由将不会出现在侧边栏，也不能被访问" placement="top">
                              <el-icon><question-filled /></el-icon>
                           </el-tooltip>
                           菜单状态
                        </span>
                     </template>
                     <el-radio-group v-model="form.status">
                        <el-radio v-for="dict in sys_normal_disable" :key="dict.value" :value="dict.value">{{ dict.label
                        }}</el-radio>
                     </el-radio-group>
                  </el-form-item>
               </el-col>
               <el-col :span="12" v-if="form.menuType != 'F'">
                  <el-form-item>
                     <template #label>
                        <span>
                           <el-tooltip content="选择是则该菜单将在手机端首页展示" placement="top">
                              <el-icon><question-filled /></el-icon>
                           </el-tooltip>
                           手机端
                        </span>
                     </template>
                     <el-radio-group v-model="form.isMobile">
                        <el-radio value="0">是</el-radio>
                        <el-radio value="1">否</el-radio>
                     </el-radio-group>
                  </el-form-item>
               </el-col>
               <el-col :span="24">
                  <el-form-item prop="displayRangeArr">
                     <template #label>
                        <span>
                           <el-tooltip content="选中父节点，子节点默认在范围中" placement="top">
                              <el-icon><question-filled /></el-icon>
                           </el-tooltip>
                           显示范围
                        </span>
                     </template>
                     <el-select v-model="form.displayRangeArr" placeholder="请选择显示范围" multiple clearable
                        style="width: 100%">
                        <el-option v-for="dict in sys_menu_display_range" :key="dict.value" :label="dict.label"
                           :value="dict.value" />
                     </el-select>
                  </el-form-item>
               </el-col>
            </el-row>
         </el-form>
         <template #footer>
            <div class="dialog-footer">
               <el-button type="primary" @click="submitForm">确 定</el-button>
               <el-button @click="cancel">取 消</el-button>
            </div>
         </template>
      </el-dialog>
   </div>
</template>

<script setup name="Menu">
import { addMenu, delMenu, getMenu, listMenu, updateMenu, batchUpdateMenu } from "@/api/system/menu"
import SvgIcon from "@/components/SvgIcon"
import IconSelect from "@/components/IconSelect"
import Sortable from 'sortablejs'
import { Rank } from '@element-plus/icons-vue'
import { useTableRowSelection } from "@/utils/tableRowSelection"

const { rowSelectionTableRef, handleTableRowClick } = useTableRowSelection()
const { proxy } = getCurrentInstance()
const { sys_show_hide, sys_normal_disable, sys_menu_display_range } = proxy.useDict("sys_show_hide", "sys_normal_disable", "sys_menu_display_range")

const menuList = ref([])
const open = ref(false)
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const selectedRows = ref([])
const single = ref(true)
const multiple = ref(true)
const title = ref("")
const menuOptions = ref([])
const isExpandAll = ref(false)
const refreshTable = ref(true)
const tableKey = ref(0)
const iconSelectRef = ref(null)

const fixedRootMenuIds = new Set(['1', '3', '2', '1106', '2058', '5'])
const isFixedRootMenu = (node) => String(node.parentId || 0) === '0' && fixedRootMenuIds.has(String(node.id))

const data = reactive({
   form: {},
   queryParams: {
      menuName: undefined,
      visible: undefined
   },
   rules: {
      menuName: [{ required: true, message: "菜单名称不能为空", trigger: "blur" }],
      orderNum: [{ required: true, message: "菜单顺序不能为空", trigger: "blur" }],
      path: [{ required: true, message: "路由地址不能为空", trigger: "blur" }]
   },
})

const { queryParams, form, rules } = toRefs(data)

/** 查询菜单列表 */
function getList() {
   loading.value = true
   listMenu(queryParams.value).then(response => {
      menuList.value = proxy.handleTree(response.data, "id")
      loading.value = false
   })
}

/** 查询菜单下拉树结构 */
function getTreeselect() {
   menuOptions.value = []
   listMenu().then(response => {
      const menu = { id: 0, menuName: "主类目", children: [] }
      menu.children = proxy.handleTree(response.data, "id")
      menuOptions.value.push(menu)
   })
}

/** 取消按钮 */
function cancel() {
   open.value = false
   reset()
}

/** 表单重置 */
function reset() {
   form.value = {
      id: undefined,
      parentId: 0,
      menuName: undefined,
      icon: undefined,
      menuType: "M",
      orderNum: undefined,
      isFrame: "1",
      isCache: "0",
      visible: "0",
      status: "0",
      isMobile: "0",
      displayRange: "0",
      displayRangeArr: ["0"]
   }
   proxy.resetForm("menuRef")
}

/** 展示下拉图标 */
function showSelectIcon() {
   iconSelectRef.value.reset()
}

/** 选择图标 */
function selected(name) {
   form.value.icon = name
}

/** 搜索按钮操作 */
function handleQuery() {
   getList()
}

/** 重置按钮操作 */
function resetQuery() {
   proxy.resetForm("queryRef")
   handleQuery()
}

/** 新增按钮操作 */
function handleAdd(row) {
   reset()
   getTreeselect()
   if (row != null && row.id) {
      form.value.parentId = row.id
   } else {
      form.value.parentId = 0
   }
   open.value = true
   title.value = "添加菜单"
}

/** 展开/折叠操作 */
function toggleExpandAll() {
   refreshTable.value = false
   isExpandAll.value = !isExpandAll.value
   nextTick(() => {
      refreshTable.value = true
   })
}

/** 多选框选中数据 */
function handleSelectionChange(selection) {
   selectedRows.value = selection
   ids.value = selection.map(item => item.id)
   single.value = selection.length != 1
   multiple.value = !selection.length
}

/** 修改按钮操作 */
async function handleUpdate(row) {
   reset()
   await getTreeselect()
   getMenu(row.id).then(response => {
      form.value = response.data
      if (form.value.displayRange) {
         form.value.displayRangeArr = form.value.displayRange.split(',')
      } else {
         form.value.displayRangeArr = []
      }
      open.value = true
      title.value = "修改菜单"
   })
}

/** 提交按钮 */
function submitForm() {
   proxy.$refs["menuRef"].validate(valid => {
      if (valid) {
         if (form.value.displayRangeArr) {
            form.value.displayRange = form.value.displayRangeArr.join(',')
         } else {
            form.value.displayRange = ''
         }
         if (form.value.id != undefined) {
            updateMenu(form.value).then(response => {
               proxy.$modal.msgSuccess("修改成功")
               open.value = false
               getList()
            })
         } else {
            addMenu(form.value).then(response => {
               proxy.$modal.msgSuccess("新增成功")
               open.value = false
               getList()
            })
         }
      }
   })
}

/** 删除按钮操作 */
function handleDelete(row) {
   proxy.$modal.confirm('是否确认删除名称为"' + row.menuName + '"的数据项?').then(function () {
      return delMenu(row.id)
   }).then(() => {
      getList()
      proxy.$modal.msgSuccess("删除成功")
   }).catch(() => { })
}

/** 保存排序 */
async function handleSaveOrder() {
   const flatNodes = [];
   const flatten = (list) => {
      list.forEach(node => {
         const { children, ...nodeData } = node;
         flatNodes.push({
            id: nodeData.id,
            parentId: nodeData.parentId,
            orderNum: nodeData.orderNum
         });
         if (children && children.length > 0) flatten(children);
      });
   };
   flatten(menuList.value);

   proxy.$modal.loading("正在保存排序...");
   try {
      await batchUpdateMenu(flatNodes);
      proxy.$modal.msgSuccess("保存排序成功");
      getList();
   } catch (err) {
      console.error("保存排序失败", err);
   } finally {
      proxy.$modal.closeLoading();
   }
}

/** 行拖拽排序 */
function rowDrop() {
   nextTick(() => {
      const tbody = document.querySelector('#menuDragTable .el-table__body-wrapper tbody');
      if (!tbody) return;

      Sortable.create(tbody, {
         handle: '.drag-handle',
         animation: 150,
         onEnd: (evt) => {
            const { oldIndex, newIndex, item } = evt;
            if (oldIndex === newIndex) return;

            try {
               // 1. 获取完整的扁平化数据（包含所有隐藏的子节点）
               const allNodes = [];
               const flatten = (list, depth = 0) => {
                  list.forEach(node => {
                     const { children, ...nodeData } = node;
                     allNodes.push({ ...nodeData, depth });
                     if (children && children.length > 0) flatten(children, depth + 1);
                  });
               };
               flatten(menuList.value);

               // 2. 通过 Row ID 映射到全量数据的真实索引
               // 注意：oldIndex/newIndex 是视觉索引，在有折叠节点时会与真实索引错位
               const getRowId = (el) => {
                  if (!el) return null;
                  const cls = Array.from(el.classList).find(c => c.startsWith('row-id-'));
                  return cls ? cls.replace('row-id-', '') : null;
               };

               const movedId = getRowId(item);
               if (!movedId) return;

               const trueOldIndex = allNodes.findIndex(n => String(n.id) === String(movedId));
               if (trueOldIndex === -1) return;

               // 寻找落点后紧随其后的节点真实索引
               let trueNewIndex;
               const nextEl = item.nextElementSibling;
               if (nextEl) {
                  const nextId = getRowId(nextEl);
                  trueNewIndex = allNodes.findIndex(n => String(n.id) === String(nextId));
               } else {
                  // 移动到了最后
                  trueNewIndex = allNodes.length;
               }
               
               // 如果 newIndex 就在 oldIndex 后面，且 trueNewIndex 也在 trueOldIndex 的 block 之后，
               // 需要调整 splice 逻辑
               const movedNode = allNodes[trueOldIndex];
               let moveCount = 1;
               for (let i = trueOldIndex + 1; i < allNodes.length; i++) {
                  if (allNodes[i].depth > movedNode.depth) moveCount++;
                  else break;
               }

               // 执行真实的数组操作
               const movedItems = allNodes.splice(trueOldIndex, moveCount);
               // 注意：如果 trueNewIndex 在 trueOldIndex 之后，splice 会导致 trueNewIndex 偏移
               let insertIndex = trueNewIndex;
               if (trueNewIndex > trueOldIndex) {
                  insertIndex = trueNewIndex - moveCount;
               }
               allNodes.splice(insertIndex, 0, ...movedItems);

               // 3. 严格同级校验
               // 核心逻辑：仅允许在同一个父节点下调整顺序，禁止跨级移动
               const movedHead = movedItems[0];
               const originalParentId = String(movedHead.parentId || 0);

               let isCrossLevel = false;
               if (insertIndex === 0) {
                  // 如果移动到最顶部，要求原父级必须是根(0)
                  if (originalParentId !== '0') isCrossLevel = true;
               } else {
                  const prevNode = allNodes[insertIndex - 1];
                  // 校验落点上方的节点：必须是【同级兄弟】或者【直接父级】
                  const isSibling = String(prevNode.parentId || 0) === originalParentId;
                  const isParent = String(prevNode.id) === originalParentId;
                  
                  if (!isSibling && !isParent) {
                     isCrossLevel = true;
                  }
               }

               if (isCrossLevel) {
                  proxy.$modal.msgWarning('仅支持同级排序，不支持跨级调整层级');
                  getList(); // 刷新列表以恢复原始顺序
                  return;
               }

               if (isFixedRootMenu(movedHead)) {
                  proxy.$modal.msgWarning('固定目录不允许拖拽排序');
                  getList();
                  return;
               }

               const rootNodes = allNodes.filter(node => String(node.parentId || 0) === '0');
               const firstFixedIndex = rootNodes.findIndex(node => isFixedRootMenu(node));
               const hasNormalAfterFixed = originalParentId === '0' && firstFixedIndex !== -1 && rootNodes.some((node, index) =>
                  index > firstFixedIndex && !isFixedRootMenu(node)
               );
               if (hasNormalAfterFixed) {
                  proxy.$modal.msgWarning('普通目录不能拖入固定目录区域');
                  getList();
                  return;
               }

               // 4. 按父节点分组更新 orderNum，固定一级目录保留原序号
               const siblingGroups = new Map();
               allNodes.forEach(node => {
                  const parentId = String(node.parentId || 0);
                  if (!siblingGroups.has(parentId)) siblingGroups.set(parentId, []);
                  siblingGroups.get(parentId).push(node);
               });
               siblingGroups.forEach(nodes => {
                  nodes.forEach((node, index) => {
                     if (!isFixedRootMenu(node)) node.orderNum = index + 1;
                  });
               });

               // 5. 使用更健壮的 ID 映射法重组树结构
               const idMap = new Map();
               allNodes.forEach(node => {
                  idMap.set(String(node.id), { ...node, children: [] });
               });

               const newTree = [];
               allNodes.forEach(node => {
                  const mappedNode = idMap.get(String(node.id));
                  const parentId = String(node.parentId || 0);
                  if (parentId !== '0' && idMap.has(parentId)) {
                     idMap.get(parentId).children.push(mappedNode);
                  } else {
                     newTree.push(mappedNode);
                  }
               });

               // 移除空的 children 属性，匹配 RuoYi 原始数据结构
               const cleanTree = (tree) => {
                  tree.forEach(node => {
                     if (node.children && node.children.length === 0) {
                        delete node.children;
                     } else if (node.children) {
                        cleanTree(node.children);
                     }
                  });
               };
               cleanTree(newTree);

               menuList.value = newTree;
               tableKey.value++;
               handleSaveOrder();
            } catch (err) {
               console.error('拖拽失败', err);
               getList();
            }
         }
      });
   });
}

/** 为表格行添加 ID 类名，辅助拖拽定位 */
function getRowClassName({ row }) {
   return `row-id-${row.id}`;
}

watch(menuList, () => {
   rowDrop();
}, { deep: true });

onMounted(() => {
   rowDrop();
});

getList()
</script>
