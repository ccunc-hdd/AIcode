import { getDicts } from '@/api/system/dict/data'

const useDictStore = defineStore(
  'dict',
  {
    state: () => ({
      dict: new Array(),
      pendingRequests: new Map()
    }),
    actions: {
      // 获取字典
      getDict(_key) {
        if (_key == null || _key == "") {
          return null
        }
        try {
          for (let i = 0; i < this.dict.length; i++) {
            if (this.dict[i].key == _key) {
              return this.dict[i].value
            }
          }
        } catch (e) {
          return null
        }
      },
      // 异步获取字典 (带并发合并)
      async getDictAsync(dictType) {
        if (!dictType) return []
        
        // 1. 同步检查
        const cached = this.getDict(dictType)
        if (cached) return cached

        // 2. 检查合并
        if (this.pendingRequests.has(dictType)) {
          return this.pendingRequests.get(dictType)
        }

        // 3. 发起请求
        const promise = (async () => {
          try {
            const resp = await getDicts(dictType)
            const data = resp.data.map(p => ({ 
              label: p.dictLabel, 
              value: p.dictValue, 
              elTagType: p.listClass, 
              elTagClass: p.cssClass, 
              remark: p.remark 
            }))
            this.setDict(dictType, data)
            return data
          } catch (e) {
            console.error(`Fetch dict ${dictType} failed:`, e)
            return []
          } finally {
            this.pendingRequests.delete(dictType)
          }
        })()

        this.pendingRequests.set(dictType, promise)
        return promise
      },
      // 设置字典
      setDict(_key, value) {
        if (_key !== null && _key !== "") {
          this.dict.push({
            key: _key,
            value: value
          })
        }
      },
      // 删除字典
      removeDict(_key) {
        var bln = false
        try {
          for (let i = 0; i < this.dict.length; i++) {
            if (this.dict[i].key == _key) {
              this.dict.splice(i, 1)
              return true
            }
          }
        } catch (e) {
          bln = false
        }
        return bln
      },
      // 清空字典
      cleanDict() {
        this.dict = new Array()
      },
      // 初始字典
      initDict() {
      }
    }
  })

export default useDictStore
