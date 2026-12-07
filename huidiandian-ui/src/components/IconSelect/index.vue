<template>
  <div class="icon-body">
    <el-input
      v-model="iconName"
      class="icon-search"
      clearable
      placeholder="请输入图标名称"
      @clear="filterIcons"
      @input="filterIcons"
    >
      <template #suffix><el-icon><Search /></el-icon></template>
    </el-input>
    <el-tabs v-model="activeTab" @tab-click="filterIcons">
      <el-tab-pane label="本地图标" name="local">
        <div class="icon-list">
          <div class="list-container">
            <div v-for="(item, index) in localIconList" class="icon-item-wrapper" :key="index" @click="selectedIcon(item)">
              <div :class="['icon-item', { active: activeIcon === item }]">
                <svg-icon :icon-class="item" class-name="icon" style="height: 25px;width: 16px;"/>
                <span>{{ item }}</span>
              </div>
            </div>
          </div>
        </div>
      </el-tab-pane>
      <el-tab-pane label="Font Awesome" name="fontawesome">
        <div class="icon-list">
          <div class="list-container">
            <div v-for="(item, index) in faIconList" class="icon-item-wrapper" :key="index" @click="selectedIcon(item)">
              <div :class="['icon-item', { active: activeIcon === item }]">
                <svg-icon :icon-class="item" class-name="icon" style="height: 25px;width: 16px;"/>
                <span>{{ item.replace('fas ', '').replace('fab ', '').replace('far ', '') }}</span>
              </div>
            </div>
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import icons from './requireIcons'
import faIcons from './faIcons'

const props = defineProps({
  activeIcon: {
    type: String
  }
})

const iconName = ref('')
const activeTab = ref('local')
const localIconList = ref(icons)
const faIconList = ref(faIcons)
const emit = defineEmits(['selected'])

function filterIcons() {
  if (activeTab.value === 'local') {
    localIconList.value = icons
    if (iconName.value) {
      localIconList.value = icons.filter(item => item.indexOf(iconName.value) !== -1)
    }
  } else {
    faIconList.value = faIcons
    if (iconName.value) {
      faIconList.value = faIcons.filter(item => item.indexOf(iconName.value) !== -1)
    }
  }
}

function selectedIcon(name) {
  emit('selected', name)
  document.body.click()
}

function reset() {
  iconName.value = ''
  activeTab.value = 'local'
  localIconList.value = icons
  faIconList.value = faIcons
}

defineExpose({
  reset
})
</script>

<style lang='scss' scoped>
   .icon-body {
    width: 100%;
    padding: 10px;
    .icon-search {
      position: relative;
      margin-bottom: 5px;
    }
    .icon-list {
      height: 200px;
      overflow: auto;
      .list-container {
        display: flex;
        flex-wrap: wrap;
        .icon-item-wrapper {
          width: calc(100% / 3);
          height: 25px;
          line-height: 25px;
          cursor: pointer;
          display: flex;
          .icon-item {
            display: flex;
            max-width: 100%;
            height: 100%;
            padding: 0 5px;
            &:hover {
              background: #ececec;
              border-radius: 5px;
            }
            .icon {
              flex-shrink: 0;
            }
            span {
              display: inline-block;
              vertical-align: -0.15em;
              fill: currentColor;
              padding-left: 2px;
              overflow: hidden;
              text-overflow: ellipsis;
              white-space: nowrap;
            }
          }
          .icon-item.active {
            background: #ececec;
            border-radius: 5px;
          }
        }
      }
    }
  }
</style>