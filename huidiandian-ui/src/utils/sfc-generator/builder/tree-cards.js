/**
 * 列表页左侧节点树的卡片式渲染。
 * 规范参照 LITEadmin 手机版父框架左侧菜单树：每个节点是一张独立卡片（白底、圆角、淡边框、阴影），
 * 子节点按层级缩进、由节点箭头展开收起，支持任意多级；样式由 pc-list.js 与 pc-list-display.js 复用。
 */

/** 卡片节点列表模板：数据源为脚本中的 treeCards 计算属性 */
export function buildTreeNodeCardsHtml() {
  return `          <div class="category-cards">
            <div
              v-for="node in treeCards"
              :key="node.key"
              class="tree-node-card"
              :class="{ 'has-children': node.hasChildren, active: node.key === activeTreeNodeKey }"
              :style="{ paddingLeft: 12 + node.level * 14 + 'px' }"
              @click="handleNodeClick(node)"
            >
              <span class="node-arrow" :class="{ expanded: node.expanded, hidden: !node.hasChildren }" @click.stop="toggleTreeNode(node)">
                <el-icon v-if="node.hasChildren"><ArrowRight /></el-icon>
              </span>
              <span class="node-title">{{ node.label }}</span>
            </div>
            <el-empty v-if="treeCards.length === 0" description="暂无分类" :image-size="60" />
          </div>`;
}

/**
 * 卡片节点树脚本：扁平化渲染多级节点、箭头展开收起、搜索时自动展开命中分支。
 * @param {string} dataRefExpr 树数据 ref 变量名（如 "categoryIdOptions" / "treeData"）
 * @param {string} fieldName 点击节点后写入的查询字段名
 */
export function buildTreeNodeCardsScript(dataRefExpr, fieldName) {
  return `const activeTreeNodeKey = ref('');
// 默认全部展开（与原 default-expand-all 一致），仅记录被收起的节点
const collapsedTreeNodeKeys = ref([]);

const treeNodeLabel = (node) => String(node.label || node.name || '');

const treeNodeMatched = (node) => {
  if (!filterText.value) return true;
  if (treeNodeLabel(node).indexOf(filterText.value) !== -1) return true;
  return (node.children || []).some(treeNodeMatched);
};

const collectTreeNodeCards = (nodes, level, out) => {
  (nodes || []).forEach((node) => {
    if (!treeNodeMatched(node)) return;
    const children = Array.isArray(node.children) ? node.children : [];
    const key = node.id === undefined || node.id === null ? '' : String(node.id);
    const expanded = filterText.value ? true : !collapsedTreeNodeKeys.value.includes(key);
    out.push({ key: key, label: treeNodeLabel(node), level: level, hasChildren: children.length > 0, expanded: expanded, data: node });
    if (children.length > 0 && expanded) collectTreeNodeCards(children, level + 1, out);
  });
  return out;
};

const treeCards = computed(() => collectTreeNodeCards(${dataRefExpr}.value, 0, []));

const toggleTreeNode = (node) => {
  if (!node.hasChildren) return;
  const keys = collapsedTreeNodeKeys.value.slice();
  const idx = keys.indexOf(node.key);
  if (idx >= 0) {
    keys.splice(idx, 1);
  } else {
    keys.push(node.key);
  }
  collapsedTreeNodeKeys.value = keys;
};

const handleNodeClick = (node) => {
  activeTreeNodeKey.value = node.key;
  queryParams.value.${fieldName} = node.data.id;
  handleQuery();
};

const resetTreeNodeSelection = () => {
  activeTreeNodeKey.value = '';
};`;
}

/** 卡片节点树样式（拼入生成页面的 <style scoped> 块） */
export function buildTreeNodeCardsStyle() {
  return `/* 左侧节点树：卡片式节点（参照手机版父框架左侧菜单树） */
.category-cards {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 0 2px 2px;
}
.tree-node-card {
  display: flex;
  align-items: center;
  min-height: 42px;
  padding: 8px 12px;
  background: #fff;
  border: 1px solid #e8edf3;
  border-radius: 10px;
  box-shadow: 0 1px 2px rgba(15, 40, 80, 0.04);
  color: #303133;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.15s;
}
.tree-node-card:hover {
  border-color: #c6d9f2;
}
.tree-node-card:active {
  background: #f2f7ff;
}
.tree-node-card.has-children {
  font-weight: 500;
}
.tree-node-card.active {
  border-color: #1677ff;
  background: #e8f1ff;
  color: #1677ff;
  font-weight: 600;
  box-shadow: 0 2px 8px rgba(22, 119, 255, 0.18);
}
.tree-node-card .node-arrow {
  flex: 0 0 18px;
  width: 18px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 11px;
  color: #8c9bb0;
  transition: transform 0.15s;
}
.tree-node-card .node-arrow.expanded {
  transform: rotate(90deg);
}
.tree-node-card .node-arrow.hidden {
  visibility: hidden;
}
.tree-node-card .node-title {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: inherit;
}`;
}
