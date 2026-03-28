<template>
  <div class="display-container-table">
    <div class="table-actions" v-if="!isDisabled">
      <!-- select / multiple -->
      <el-button 
        v-if="currentDialogType === 'select' || currentDialogType === 'multiple' || currentDialogType === 'multi_module'" 
        type="primary" 
        size="small" 
        class="gradient-btn" 
        @click="$emit('open-dialog')"
      >
        <el-icon><Search /></el-icon> 选择{{ label }}
      </el-button>
      <!-- insert -->
      <el-button 
        v-if="currentDialogType === 'insert'" 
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
          <div :class="{ 'first-col-link': index === 0 }" @click="index === 0 ? $emit('detail', scope.row) : null">
            <!-- 远程数据字典 -->
            <template v-if="remoteDataComponents.includes(col.htmlType)">
              <el-button v-if="index === 0" link type="primary">{{ getDictLabel(dictOptions, col, scope.row[col.columnName]) }}</el-button>
              <span v-else>{{ getDictLabel(dictOptions, col, scope.row[col.columnName]) }}</span>
            </template>
            <!-- 图片上传 -->
            <template v-else-if="col.htmlType === 'image-upload'">
              <image-upload v-model="scope.row[col.columnName]" :disabled="true" />
            </template>
            <!-- 文件上传 -->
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
            <!-- 城市选择 -->
            <template v-else-if="col.htmlType === 'city-select'">
              <city-select v-model="scope.row[col.columnName]" :disabled="true" />
            </template>
            <!-- 日期时间 -->
            <span v-else-if="col.htmlType === 'datetime'">{{ parseTime(scope.row[col.columnName]) || '-' }}</span>
            <!-- 普通文本 -->
            <template v-else-if="col.htmlType === 'input' || !col.htmlType">
              <el-button v-if="index === 0" link type="primary">{{ scope.row[col.columnName] ?? '-' }}</el-button>
              <span v-else>{{ scope.row[col.columnName] ?? '-' }}</span>
            </template>
            <template v-else>
              <el-button v-if="index === 0" link type="primary">{{ scope.row[col.columnName] ?? '-' }}</el-button>
              <span v-else>{{ scope.row[col.columnName] ?? '-' }}</span>
            </template>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="操作" :width="isDisabled ? 70 : 180" align="center">
        <template #default="scope">
          <el-button link type="primary" :disabled="false" @click="$emit('detail', scope.row)">查看</el-button>
          <el-button v-if="!isDisabled" link type="primary" @click="$emit('edit', scope.row)">修改</el-button>
          <el-button v-if="!isDisabled" link type="danger" @click="$emit('remove', scope.row.id)">移除</el-button>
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
</style>
