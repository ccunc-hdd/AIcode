import { defineStore } from 'pinia';
import { listModelColumnWithParam } from "@/api/lowCode/model";

const useMetadataStore = defineStore('metadata', {
  state: () => ({
    fieldConfigs: {}, // { 'tablename_columnname': config }
  }),
  actions: {
    /**
     * 获取字段关联配置
     * @param {string} tablename 
     * @param {string} columnname 
     * @param {boolean} forceRefresh 是否强制刷新
     */
    async getFieldConfig(tablename, columnname, forceRefresh = false) {
      const key = `${tablename}_${columnname}`;
      
      if (!forceRefresh && this.fieldConfigs[key]) {
        return this.fieldConfigs[key];
      }

      try {
        const res = await listModelColumnWithParam({ 
          tableName: tablename, 
          columnName: columnname 
        });
        
        if (res.code === 200 && res.data && res.data.length > 0) {
          const config = res.data[0];
          this.fieldConfigs[key] = config;
          return config;
        }
        return null;
      } catch (error) {
        console.error('Failed to fetch field metadata:', error);
        return null;
      }
    },
    
    /** 清除指定缓存 */
    clearCache(tablename, columnname) {
      if (tablename && columnname) {
        delete this.fieldConfigs[`${tablename}_${columnname}`];
      } else {
        this.fieldConfigs = {};
      }
    }
  }
});

export default useMetadataStore;
