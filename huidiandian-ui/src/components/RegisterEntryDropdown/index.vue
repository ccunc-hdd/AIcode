<template>
  <el-dropdown v-if="visible" trigger="click" @command="handleCommand">
    <slot>
      <el-button
        type="primary"
        :size="size"
        :round="round"
        :class="buttonClass"
      >
        {{ label }}<el-icon class="el-icon--right"><ArrowDown /></el-icon>
      </el-button>
    </slot>
    <template #dropdown>
      <el-dropdown-menu>
        <el-dropdown-item
          v-for="item in registerEntries"
          :key="item.pageCode"
          :command="item.pageCode"
        >
          {{ item.configName || item.pageCode }}
        </el-dropdown-item>
      </el-dropdown-menu>
    </template>
  </el-dropdown>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowDown } from '@element-plus/icons-vue'
import { getAppPath } from '@/utils/huidiandian'

defineProps({
  /** 默认触发按钮文案 */
  label: {
    type: String,
    default: '注册'
  },
  /** 默认触发按钮尺寸 */
  size: {
    type: String,
    default: 'default'
  },
  /** 默认触发按钮是否圆角 */
  round: {
    type: Boolean,
    default: false
  },
  /** 默认触发按钮额外 class */
  buttonClass: {
    type: [String, Array, Object],
    default: 'signup-btn'
  }
})

const emit = defineEmits(['select'])

const router = useRouter()

// 模块级共享，同页多实例只拉一次配置
const registerEnabled = registerEnabledState
const registerEntries = registerEntriesState
const visible = computed(() => registerEnabled.value && registerEntries.value.length > 0)

onMounted(() => {
  loadRegisterEntries()
})

function handleCommand(pageCode) {
  if (!pageCode) return
  emit('select', pageCode)
  router.push(getAppPath('/register/' + pageCode))
}

defineExpose({
  visible,
  registerEntries,
  reload: () => loadRegisterEntries(true)
})
</script>

<script>
import { ref } from 'vue'
import { getConfigKey } from '@/api/system/config'
import { listPublicRegisterEntries } from '@/api/system/visitorRegister'

const registerEnabledState = ref(false)
const registerEntriesState = ref([])
let loadPromise = null

function loadRegisterEntries(force = false) {
  if (force) {
    loadPromise = null
  }
  if (loadPromise) return loadPromise
  loadPromise = getConfigKey('sys.account.registerUser').then(res => {
    registerEnabledState.value = res.msg === 'true'
    if (!registerEnabledState.value) {
      registerEntriesState.value = []
      return
    }
    return listPublicRegisterEntries()
  }).then(res => {
    if (!res) return
    registerEntriesState.value = Array.isArray(res.data) ? res.data : []
  }).catch(() => {
    registerEntriesState.value = []
    loadPromise = null
  })
  return loadPromise
}
</script>

<style scoped>
.signup-btn {
  padding: 10px 24px;
  font-weight: 600;
  background: #2196f3 !important;
  border: none !important;
  border-radius: 4px !important;
  color: #fff !important;
  font-size: 14px;
}
.signup-btn :deep(.el-icon--right) {
  margin-left: 4px;
}
.signup-btn:hover {
  background: #1b81d2 !important;
}
</style>
