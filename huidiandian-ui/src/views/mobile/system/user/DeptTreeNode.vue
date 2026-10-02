<template>
  <div class="dept-node">
    <template v-for="node in nodes" :key="node.id">
      <div v-if="parentHit || matches(node)" class="dept-node-item">
        <div class="dept-node-row" :class="{ active: selectedId === node.id }" @click="handleSelect(node)">
          <van-icon :name="node.children && node.children.length ? 'cluster-o' : 'label-o'" class="dept-node-icon" />
          <span class="dept-node-title">{{ node.label }}</span>
          <van-icon v-if="selectedId === node.id" name="success" class="dept-node-check" />
        </div>
        <div v-if="node.children && node.children.length && isExpanded(node)" class="dept-node-children">
          <DeptTreeNode :nodes="node.children" :filter-text="parentHit ? '' : filterText" :selected-id="selectedId"
            @select="handleSelect" />
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
/**
 * 部门树节点（递归组件）
 *
 * 原实现在 index.vue 中用 defineComponent + 字符串 template 定义，
 * 而 Vite 使用 vue 的 runtime-only 构建（不含模板编译器），
 * 该字符串模板无法编译，导致部门树抽屉打开后为空白。
 * 故提取为 SFC，模板交给编译期处理。
 */
defineOptions({ name: 'DeptTreeNode' })

const props = defineProps({
  nodes: { type: Array, default: () => [] },
  filterText: { type: String, default: '' },
  selectedId: { type: [String, Number], default: undefined },
  parentHit: { type: Boolean, default: false }
})

const emit = defineEmits(['select'])

/** 有搜索词时全部展开，否则按 node.expanded 控制 */
function isExpanded(node) {
  if (props.filterText) return true
  return node.expanded !== false
}

/** 命中搜索词，或子节点中含命中项 */
function matches(node) {
  const keyword = (props.filterText || '').trim()
  if (!keyword) return true
  if (node.label && node.label.indexOf(keyword) !== -1) return true
  return (node.children || []).some(child => matches(child))
}

function handleSelect(node) {
  emit('select', node)
}
</script>

<style lang="scss" scoped>
.dept-node {
  .dept-node-row {
    display: flex;
    align-items: center;
    gap: 8px;
    min-height: 44px;
    padding: 0 12px;
    border-radius: 10px;
    background: #fff;
    margin-bottom: 6px;
    font-size: 14px;
    color: #1E293B;

    &:active {
      background-color: #F1F5F9;
    }

    &.active {
      background: #EFF6FF;
      color: #3B82F6;
      font-weight: 600;
    }

    .dept-node-icon {
      flex-shrink: 0;
      font-size: 15px;
      color: #3B82F6;
    }

    .dept-node-title {
      flex: 1;
      min-width: 0;
      overflow: hidden;
      white-space: nowrap;
      text-overflow: ellipsis;
    }

    .dept-node-check {
      flex-shrink: 0;
      color: #3B82F6;
    }
  }

  .dept-node-children {
    padding-left: 12px;
  }
}
</style>
