import { ref } from 'vue'

const interactiveSelector = [
  'button',
  'a',
  'input',
  'textarea',
  'select',
  '.el-checkbox',
  '.el-switch',
  '.el-button',
  '.el-link',
  '.el-dropdown',
  '.el-select',
  '.el-table__expand-icon',
  '.drag-handle'
].join(',')

export function useTableRowSelection() {
  const rowSelectionTableRef = ref()

  function handleTableRowClick(row, column, event) {
    if (event?.target?.closest(interactiveSelector)) {
      return
    }
    rowSelectionTableRef.value?.toggleRowSelection(row)
  }

  return {
    rowSelectionTableRef,
    handleTableRowClick
  }
}
