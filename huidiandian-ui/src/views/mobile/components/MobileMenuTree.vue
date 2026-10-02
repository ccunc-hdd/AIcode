<template>
  <div class="menu-tree">
    <div v-for="node in nodes" :key="node.path" class="menu-node">
      <div class="node-row" @click="handleNodeClick(node)">
        <svg-icon :icon-class="node.icon || 'component'" class="node-icon" />
        <span class="node-title">{{ node.title }}</span>
        <van-icon v-if="node.children.length" :name="isExpanded(node.path) ? 'arrow-down' : 'arrow'" class="node-arrow" />
      </div>
      <div v-if="node.children.length && isExpanded(node.path)" class="node-children">
        <MobileMenuTree :nodes="node.children" @select="emit('select', $event)" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'

// 模板中通过文件名递归引用自身，渲染子层级菜单
defineProps({
  /** 菜单节点数组，节点结构：{ path, title, icon, children } */
  nodes: {
    type: Array,
    default: () => []
  }
})

const emit = defineEmits(['select'])

// 各层级独立维护展开状态，key 为节点完整路径
const expandedPaths = ref([])

const isExpanded = (path) => expandedPaths.value.includes(path)

const handleNodeClick = (node) => {
  // 有子菜单：仅切换展开/收起；叶子节点：交由外层跳转
  if (node.children.length > 0) {
    expandedPaths.value = isExpanded(node.path)
      ? expandedPaths.value.filter(p => p !== node.path)
      : [...expandedPaths.value, node.path]
    return
  }
  emit('select', node)
}
</script>

<style lang="scss" scoped>
.menu-node + .menu-node {
  border-top: 1px solid #F1F5F9;
}

.node-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 13px 14px;
  font-size: 14px;
  color: #1E293B;
  cursor: pointer;

  &:active {
    background-color: #F1F5F9;
  }
}

.node-icon {
  flex-shrink: 0;
  font-size: 17px;
  color: #3B82F6;
}

.node-title {
  flex: 1;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.node-arrow {
  flex-shrink: 0;
  font-size: 13px;
  color: #94A3B8;
}

.node-children {
  padding-left: 14px;
  background-color: #FCFDFE;
}
</style>
