import { defineStore } from 'pinia';
import { listModelColumnWithParam, getFieldConfig } from "@/api/lowCode/model";

const useMetadataStore = defineStore('metadata', {
  state: () => ({
  }),
  actions: {
    /**
     * 获取字段关联配置
     * @param {string} tablename 
     * @param {string} columnname 
     */
    async getFieldConfig(tablename, columnname) {
      try {
        const res = await getFieldConfig({ 
          tableName: tablename, 
          columnName: columnname 
        });
        
        if (res.code === 200 && res.data) {
          return res.data;
        }
        return null;
      } catch (error) {
        console.error('Failed to fetch field metadata:', error);
        return null;
      }
    }
  }
});

export default useMetadataStore;
