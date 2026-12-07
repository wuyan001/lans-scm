<script setup lang="ts">
import { ref, reactive } from "vue";
import CkList from "./cklistpage.vue";
import List from "./jgzx/list.vue";

defineOptions({
  name: "DcInventoryList"
});

const tabIndex = ref(0);
const items = [
  {
    title: "配送中心仓库",
    componet: CkList
  },
  {
    title: "加工中心仓库",
    componet: List
  }
];
</script>

<template>
  <div>
    <el-tabs v-model="tabIndex">
      <el-tab-pane v-for="(item, index) in items" :key="index" :label="item.title" :name="index" />
    </el-tabs>
    <div class="content">
      <component :is="items[tabIndex].componet" />
    </div>
  </div>
</template>

<style lang="scss" scoped></style>
