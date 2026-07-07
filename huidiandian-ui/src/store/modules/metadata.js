import { defineStore } from 'pinia';
import { listModelColumnWithParam, getFieldConfig, listBusinessColumnSimple } from "@/api/lowCode/model";
import request from '@/utils/request';

const useMetadataStore = defineStore('metadata', {
  state: () => ({
    configCache: new Map(),
    categoryTreeCache: new Map(),
    columnsCache: new Map(),
    pendingRequests: new Map()
  }),
  actions: {
    /**
     * 获取业务模型精简列定义 (带缓存和请求合并)
     * @param {string} tableName 
     */
    async getBusinessColumns(tableName) {
      if (!tableName) return [];
      const cacheKey = tableName;

      if (this.columnsCache.has(cacheKey)) {
        return this.columnsCache.get(cacheKey);
      }

      if (this.pendingRequests.has(cacheKey)) {
        return this.pendingRequests.get(cacheKey);
      }

      const requestPromise = (async () => {
        try {
          const res = await listBusinessColumnSimple(tableName);
          if (res.code === 200 && res.data) {
            this.columnsCache.set(cacheKey, res.data);
            return res.data;
          }
          return [];
        } catch (error) {
          return [];
        } finally {
          this.pendingRequests.delete(cacheKey);
        }
      })();

      this.pendingRequests.set(cacheKey, requestPromise);
      return requestPromise;
    },
    /**
     * 获取字段关联配置 (带缓存和并发请求合并)
     * @param {string} tablename 
     * @param {string} columnname 
     * @param {string} appId
     */
    async getFieldConfig(tablename, columnname, appId) {
      const cacheKey = `${appId || 'master'}:${tablename}:${columnname}`;
      
      // 1. 优先检查缓存
      if (this.configCache.has(cacheKey)) {
        return this.configCache.get(cacheKey);
      }

      // 2. 检查是否有正在进行的请求（请求合并）
      if (this.pendingRequests.has(cacheKey)) {
        return this.pendingRequests.get(cacheKey);
      }

      // 3. 发起新请求
      const requestPromise = (async () => {
        try {
          const res = await getFieldConfig({ 
              tableName: tablename, 
              columnName: columnname 
          });
          
          if (res.code === 200 && res.data) {
            this.configCache.set(cacheKey, res.data);
            return res.data;
          }
          return null;
        } catch (error) {
          // console.error('Failed to fetch field metadata:', error);
          return null;
        } finally {
          // 请求完成，移除 pending 状态
          this.pendingRequests.delete(cacheKey);
        }
      })();

      this.pendingRequests.set(cacheKey, requestPromise);
      return requestPromise;
    },

    /**
     * 获取分类树数据 (带缓存和并发请求合并)
     * @param {string} categoryType 
     * @param {string} appId
     */
    async getCategoryTree(categoryType, appId) {
      if (!categoryType) return null;
      
      const appKey = appId || 'master';
      const cacheKey = `${appKey}:tree:${categoryType}`;
      
      // 1. 优先检查缓存
      if (this.categoryTreeCache.has(cacheKey)) {
        return this.categoryTreeCache.get(cacheKey);
      }

      // 2. 检查是否有正在进行的请求（请求合并）
      if (this.pendingRequests.has(cacheKey)) {
        return this.pendingRequests.get(cacheKey);
      }

      // 3. 发起新请求
      const requestPromise = (async () => {
        try {
          const res = await request({
            url: '/system/categoryTree/tree',
            method: 'get',
            params: { categoryType: categoryType }
          });
          
          if (res.code === 200 && res.data) {
            this.categoryTreeCache.set(cacheKey, res.data);
            return res.data;
          }
          return [];
        } catch (error) {
          // console.error('Failed to fetch category tree:', error);
          return [];
        } finally {
          this.pendingRequests.delete(cacheKey);
        }
      })();

      this.pendingRequests.set(cacheKey, requestPromise);
      return requestPromise;
    },

    /**
     * 获取远程字典数据（封装逻辑）
     */
    async getRemoteDict(tablename, columnname, appId) {
        const config = await this.getFieldConfig(tablename, columnname, appId);
        return config ? (config.dictItems || []) : [];
    }
  }
});

export default useMetadataStore;
