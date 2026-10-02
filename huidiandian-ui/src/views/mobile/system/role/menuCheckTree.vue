<template>
  <div class="menu-tree">
    <div v-for="node in nodes" :key="node.id" class="menu-node">
      <div class="menu-node-row">
        <van-checkbox-group :model-value="checkedIds" @update:model-value="handleToggle(node, $event)">
          <van-checkbox :name="nodeKey(node.id)" shape="square" class="menu-checkbox" />
        </van-checkbox-group>
        <span class="menu-node-label" @click="emit('toggle', nodeKey(node.id))">{{ node.label }}</span>
        <van-icon v-if="isHalf(node)" name="minus" class="half-mark" />
        <van-icon v-if="node.children && node.children.length"
          :name="isExpanded(nodeKey(node.id)) ? 'arrow-up' : 'arrow-down'" class="expand-icon"
          @click="emit('expand', nodeKey(node.id))" />
      </div>
      <div v-if="node.children && node.children.length && isExpanded(nodeKey(node.id))" class="menu-node-children">
        <menu-check-tree :nodes="node.children" :checked-ids="checkedIds" :expanded-ids="expandedIds" :strict="strict"
          @toggle="emit('toggle', $event)" @expand="emit('expand', $event)" />
      </div>
    </div>
  </div>
</template>

<script setup name="MenuCheckTree">
const props = defineProps({
  /** 树节点数据，id / label / children 与 PC 版一致 */
  nodes: {
    type: Array,
    default: () => []
  },
  /** 已勾选的节点 id 集合 */
  checkedIds: {
    type: Array,
    default: () => []
  },
  /** 已展开的节点 id 集合 */
  expandedIds: {
    type: Array,
    default: () => []
  },
  /** 是否父子联动（true 为不联动，与 PC 版 check-strictly 口径一致） */
  strict: {
    type: Boolean,
    default: true
  }
})

const emit = defineEmits(['toggle', 'expand'])

/** 节点 id 统一按字符串比较，避免接口返回数字/字符串混用导致勾选态丢失 */
function nodeKey(id) {
  return String(id)
}

function isExpanded(id) {
  return props.expandedIds.indexOf(id) > -1
}

/** 子节点中是否有勾选项，用于展示半选标记 */
function hasCheckedChild(node) {
  const children = node.children || []
  return children.some(child => props.checkedIds.indexOf(nodeKey(child.id)) > -1 || hasCheckedChild(child))
}

function isHalf(node) {
  if (props.strict || props.checkedIds.indexOf(nodeKey(node.id)) > -1) {
    return false
  }
  return hasCheckedChild(node)
}

/** 勾选变化：把整组最新勾选结果交给父级维护 */
function handleToggle(node, values) {
  emit('toggle', nodeKey(node.id), values)
}
</script>

<style lang="scss" scoped>
.menu-tree {
  min-width: 0;
}

.menu-node {
  min-width: 0;
}

.menu-node-row {
  display: flex;
  align-items: center;
  gap: 8px;
  min-height: 44px;
  min-width: 0;

  .menu-checkbox {
    display: flex;
    align-items: center;
    padding: 12px 14px;
    margin: -12px -14px;
    flex-shrink: 0;
  }

  .menu-node-label {
    display: flex;
    align-items: center;
    flex: 1;
    min-width: 0;
    min-height: 44px;
    font-size: 13px;
    color: #334155;
    line-height: 1.4;
    word-break: break-all;
  }

  .half-mark {
    color: #3B82F6;
    font-size: 14px;
    flex-shrink: 0;
  }

  .expand-icon {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    min-width: 44px;
    min-height: 44px;
    color: #94A3B8;
    font-size: 14px;
    flex-shrink: 0;
  }
}

.menu-node-children {
  padding-left: 20px;
  min-width: 0;
}
</style>
