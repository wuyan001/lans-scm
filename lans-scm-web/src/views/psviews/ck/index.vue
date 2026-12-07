<script setup lang="ts">
import FenJianOrer from "./components/fenjianorder.vue";
import ChuKuOrder from "./components/chukuorder.vue";
import DelOrder from "./components/delorder.vue";
import { ref } from "vue";

defineOptions({
  name: "ChuKuIndex"
});

const currIndex = ref("0");
const tabs = {
  "0": FenJianOrer,
  "1": ChuKuOrder,
  "2": DelOrder
};
const changeTab = val => {
  currIndex.value = val.index + "";
};
</script>

<template>
  <div>
    <el-tabs @tab-click="changeTab">
      <el-tab-pane label="分拣单" />
      <el-tab-pane label="出库单" />
      <el-tab-pane label="配送单" />
    </el-tabs>
    <keep-alive>
      <component :is="tabs[currIndex]" />
    </keep-alive>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-tabs__header) {
  margin-bottom: 0;
}
</style>
