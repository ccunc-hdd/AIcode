<template>
  <div class="display-container-table">
    <div class="table-actions" v-if="!isDisabled">
      <!-- select / multiple / part_fill -->
      <el-button 
        v-if="['select', 'multiple', 'multi_module', 'part_fill'].includes(currentDialogType)" 
        type="primary" 
        size="small" 
        class="gradient-btn" 
        @click="$emit('open-dialog')"
      >
        <el-icon><Search /></el-icon> 选择{{ label }}
      </el-button>
      <!-- insert -->
      <el-button 
        v-if="currentDialogType === 'insert'||currentDialogType==='quick_add'" 
        type="success" 
        size="small" 
        class="gradient-btn-success" 
        @click="$emit('open-dialog')"
      >
        <el-icon><Plus /></el-icon> 添加{{ label }}
      </el-button>

      <div class="table-actions-right">
        <slot name="table-append"></slot>
        <el-button v-if="showConfigIcon" link @click="$emit('settings')">
          <el-icon><Setting /></el-icon>
        </el-button>
      </div>
    </div>
    <el-table :data="displayList" border size="small" class="mini-table" header-row-class-name="mini-table-header">
      <el-table-column 
        v-for="(col, index) in listColumns" 
        :key="col.columnName" 
        :label="col.columnComment" 
        :prop="col.columnName" 
        min-width="120"
        align="center"
      >
        <template #default="scope">
          <div :class="{ 'first-col-link': index === 0 && isDisabled }" @click="(index === 0 && isDisabled) ? $emit('detail', scope.row) : null">
            
            <template v-if="['part_fill', 'quick_add', 'insert'].includes(currentDialogType) && !isDisabled && !scope.row.id">
               <!-- 树选择 / 分类树 -->
               <el-tree-select v-if="col.htmlType === 'tree-select' || col.htmlType === 'cascader'" v-model="scope.row[col.columnName]" :data="dictOptions[col.columnName] || col.parsedOptions || []" :props="{ label: 'label', value: 'value', children: 'children' }" size="small" style="width: 100%" clearable check-strictly />
               <!-- 下拉选择 / 远程数据源 -->
               <el-select v-else-if="col.htmlType === 'select' || remoteDataComponents.includes(col.htmlType)" v-model="scope.row[col.columnName]" :placeholder="'请选择' + col.columnComment" size="small" style="width: 100%" clearable>
                 <el-option v-for="dict in (dictOptions[col.columnName] || col.parsedOptions || [])" :key="dict.value" :label="dict.label" :value="dict.value" />
               </el-select>
               <!-- 单选框 -->
               <el-radio-group v-else-if="col.htmlType === 'radio'" v-model="scope.row[col.columnName]">
                 <el-radio v-for="dict in (dictOptions[col.columnName] || col.parsedOptions || [])" :key="dict.value" :label="dict.value">{{dict.label}}</el-radio>
               </el-radio-group>
               <!-- 开关 -->
               <el-switch v-else-if="col.htmlType === 'switch'" v-model="scope.row[col.columnName]" />
               <!-- 数字输入 -->
               <el-input-number v-else-if="col.htmlType === 'input-number'" v-model="scope.row[col.columnName]" :placeholder="'请输入' + col.columnComment" size="small" style="width: 100%" />
               <!-- 图片上传 -->
               <image-upload v-else-if="col.htmlType === 'image-upload'" v-model="scope.row[col.columnName]" :limit="1" />
               <!-- 文件上传 -->
               <file-upload v-else-if="col.htmlType === 'upload'" v-model="scope.row[col.columnName]" :limit="1" />
               <!-- 日期时间 -->
               <el-date-picker v-else-if="col.htmlType === 'datetime'" v-model="scope.row[col.columnName]" type="datetime" :placeholder="'选择' + col.columnComment" size="small" style="width: 100%" value-format="YYYY-MM-DD HH:mm:ss" />
               <!-- 默认文本或多行文本 -->
               <el-input v-else :type="col.htmlType === 'textarea' ? 'textarea' : 'text'" v-model="scope.row[col.columnName]" :placeholder="'请输入' + col.columnComment" size="small" />
            </template>
            <template v-else>
               <!-- ... 保持原有渲染逻辑 ... -->
               <template v-if="remoteDataComponents.includes(col.htmlType)">
                 <span v-if="index === 0" class="action-text-link primary" @click.stop="isDisabled ? $emit('detail', scope.row) : null">
                   {{ getDictLabel(dictOptions, col, scope.row[col.columnName]) }}
                 </span>
                 <span v-else>{{ getDictLabel(dictOptions, col, scope.row[col.columnName]) }}</span>
               </template>
               <template v-else-if="col.htmlType === 'image-upload'">
                 <image-upload v-model="scope.row[col.columnName]" :disabled="true" />
               </template>
               <template v-else-if="col.htmlType === 'upload'">
                 <div v-if="scope.row[col.columnName]">
                     <template v-if="Array.isArray(scope.row[col.columnName])">
                       <div v-for="(file, idx) in scope.row[col.columnName]" :key="idx" style="margin-bottom: 5px;">
                           <template v-if="file.url && (file.url.includes('type=image') || /\.(jpg|jpeg|png|gif|bmp)$/.test(file.name))">
                             <image-preview :src="file.url" :width="40" :height="40" style="display:inline-block" />
                           </template>
                           <el-button v-else link type="primary" @click.stop="$emit('file-preview', file)">{{ file.name }}</el-button>
                       </div>
                     </template>
                     <span v-else>{{ scope.row[col.columnName] }}</span>
                 </div>
               </template>
               <template v-else-if="col.htmlType === 'city-select'">
                 <city-select v-model="scope.row[col.columnName]" :disabled="true" />
               </template>
               <span v-else-if="col.htmlType === 'datetime'">{{ parseTime(scope.row[col.columnName]) || '-' }}</span>
               <template v-else-if="col.htmlType === 'input' || !col.htmlType">
                 <span v-if="index === 0" class="action-text-link primary" @click.stop="isDisabled ? $emit('detail', scope.row) : null">
                   {{ scope.row[col.columnName] ?? '-' }}
                 </span>
                 <span v-else>{{ scope.row[col.columnName] ?? '-' }}</span>
               </template>
               <template v-else>
                 <span v-if="index === 0" class="action-text-link primary" @click.stop="isDisabled ? $emit('detail', scope.row) : null">
                   {{ scope.row[col.columnName] ?? '-' }}
                 </span>
                 <span v-else>{{ scope.row[col.columnName] ?? '-' }}</span>
               </template>
            </template>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="操作" :width="isDisabled ? 70 : 180" align="center">
        <template #default="scope">
          <span v-if="scope.row.id" class="action-text-link primary" @click.stop="$emit('detail', scope.row)">查看</span>
          <el-button v-if="!isDisabled && scope.row.id" link type="primary" @click="$emit('edit', scope.row)">修改</el-button>
          <el-button v-if="!isDisabled" link type="danger" @click="$emit('remove', scope.row)">移除</el-button>
        </template>
      </el-table-column>
      <template #empty>
        <div class="empty-box">暂无关联数据</div>
      </template>
    </el-table>
  </div>
</template>

<script setup>
import { computed } from 'vue';
import { Search, Plus, Setting } from '@element-plus/icons-vue';
import { getDictLabel } from '../utils/dict';
import { parseTime } from "@/utils/huidiandian";

const props = defineProps({
  displayList: {
    type: Array,
    default: () => []
  },
  listColumns: {
    type: Array,
    default: () => []
  },
  isDisabled: {
    type: Boolean,
    default: false
  },
  currentDialogType: {
    type: String,
    default: 'select'
  },
  label: {
    type: String,
    default: '数据'
  },
  showConfigIcon: {
    type: Boolean,
    default: false
  },
  dictOptions: {
    type: Object,
    default: () => ({})
  },
  remoteDataComponents: {
    type: Array,
    default: () => []
  }
});

const emit = defineEmits(['open-dialog', 'settings', 'detail', 'edit', 'remove', 'file-preview']);

function isFieldEmpty(row, key) {
  // 如果当前行是有ID的原始数据（或者是原ID的带过来的未编辑过的数据记录它的空值），需要明确怎么判断：
  // 需求：“选中数据的表单项如果是为空，那个列就是可编辑状态”
  // 这里指的是回显该行时，当该列的值为空时可部分填写
  const val = row[key];
  return val === null || val === undefined || val === '';
}
</script>

<style scoped>
/* 可以在这里添加针对性的样式，也可以复用 index.scss 里的 */
.display-container-table {
  background: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  overflow: hidden;
  box-shadow: 0 4px 15px rgba(0, 0, 0, 0.04);
}

.table-actions {
  padding: 12px 16px;
  border-bottom: 1px solid #edf2f7;
  background: #f8fafc;
  display: flex;
  gap: 10px;
}

.table-actions-right {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 10px;
}

.mini-table {
  --el-table-header-bg-color: #f7fafc;
}

.empty-box {
  padding: 30px 0;
  color: #a0aec0;
  text-align: center;
}

.gradient-btn {
  background: linear-gradient(135deg, #3182ce 0%, #4299e1 100%) !important;
  border: none !important;
  box-shadow: 0 4px 12px rgba(49, 130, 206, 0.2) !important;
}

.gradient-btn-success {
  background: linear-gradient(135deg, #38a169 0%, #48bb78 100%) !important;
  border: none !important;
  box-shadow: 0 4px 12px rgba(56, 161, 105, 0.2) !important;
  color: white !important;
}

.action-text-link {
  cursor: pointer;
  user-select: none;
  font-size: 13px;
  transition: all 0.2s;
  padding: 2px 4px;
  border-radius: 4px;
}

.action-text-link.primary {
  color: #409eff;
}

.action-text-link:hover {
  text-decoration: underline;
  opacity: 0.85;
}
</style>
