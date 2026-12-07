<script setup lang="ts">
import { ref, shallowRef, watch } from "vue";
import GoodsReport from "./components/GoodsReport.vue";
import SeriesReport from "./components/SeriesReport.vue";
import CustomerReport from "./components/CustomerReport.vue";
import CkList from "@/views/supplier/dc/ck/cklistpage.vue";
import List from "@/views/supplier/dc/ck/jgzx/list.vue";

defineOptions({
  name: "SaleReport"
});

const tabIndex = ref(0);
const items = [
  {
    title: "货品报表",
    componet: GoodsReport
  },
  {
    title: "系列报表",
    componet: SeriesReport
  },
  {
    title: "客户报表",
    componet: CustomerReport
  }
];
</script>

<template>
  <div class="sale-report-container">
    <el-tabs v-model="tabIndex">
      <el-tab-pane v-for="(item, index) in items" :key="index" :label="item.title" :name="index" />
    </el-tabs>
    <div class="content">
      <component :is="items[tabIndex].componet" />
    </div>
  </div>
</template>

<style scoped lang="scss">
.sale-report-container {
  padding: 0;
  .report-tabs {
    :deep(.el-tabs__content) {
      padding: 10px;
    }
  }
}
:deep(.el-tabs__header) {
  margin: 0;
}
</style>
