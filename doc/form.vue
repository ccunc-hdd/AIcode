<template>
  <div class="content-publish-page">
    <lc-list
      ref="lcListRef"
      table-name="lc_nrfb"
      form-open-type="dialog"
      :show-tree="true"
      tree-table-name="lc_nrfb"
      tree-relation-field="nrfb_lanmu"
      tree-title="全部内容栏目"
      tree-dict-type="nrfb_lanmu"
      :search-fields="['title', 'nrfb_zuozhe', 'nrfb_shenhe_zhuangtai', 'nrfb_fabu_riqi']"
      :columns="[
        { field: 'title', link: true, width: 'auto' },
        { field: 'nrfb_lanmu', width: '120px' },
        { field: 'nrfb_laiyuan', width: '120px' },
        { field: 'nrfb_zuozhe', width: '100px' },
        { field: 'nrfb_fabu_riqi', width: '120px' },
        { field: 'nrfb_shenhe_zhuangtai', width: '100px' }
      ]"
    />
  </div>
</template>

<script setup>
import { ref } from 'vue';

const lcListRef = ref(null);
</script>

<style scoped>
.content-publish-page {
  padding: 16px;
  height: calc(100vh - 84px);
}
</style>
