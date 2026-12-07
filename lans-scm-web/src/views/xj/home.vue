<script setup lang="ts">
import { ref } from "vue";
import OrgManager from "./components/org.vue";
import CgTemplate from "./components/cgtemplate.vue";

defineOptions({
  name: "XyHome"
});
const items = [
  {
    title: "采购模板",
    componet: CgTemplate
  },
  {
    title: "组织管理",
    componet: OrgManager
  }
];
const currIndex = ref(0);
</script>

<template>
  <div class="container">
    <div class="header">
      <el-tabs v-model="currIndex">
        <el-tab-pane
          v-for="(item, index) in items"
          :key="index"
          style="font-size: 10px !important"
          :label="item.title"
          :name="index" />
      </el-tabs>
    </div>
    <div class="content">
      <component :is="items[currIndex].componet" />
    </div>
  </div>
</template>

<style scoped lang="scss">
.container {
  //:deep(.el-tabs__item) {
  //  font-size: 10px !important;
  //}
}
</style>
