import useDictStore from '@/store/modules/dict'
import { getDicts } from '@/api/system/dict/data'

/**
 * 获取字典数据 (带并发合并)
 */
export function useDict(...args) {
  const res = ref({})
  return (() => {
    args.forEach(async (dictType) => {
      res.value[dictType] = []
      const dicts = await useDictStore().getDictAsync(dictType)
      res.value[dictType] = dicts
    })
    return toRefs(res.value)
  })()
}