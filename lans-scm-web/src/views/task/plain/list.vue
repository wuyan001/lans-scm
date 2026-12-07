<script setup lang="ts">
import Pretask from "./tabs/pretask.vue";
import CombinPretask from "./tabs/combinepretask.vue";
import { ref } from "vue";

const currIndex = ref(0);
const items = [
  {
    title: "独立生成计划",
    component: Pretask
  },
  {
    title: "组合生产计划",
    component: CombinPretask
  }
];
defineOptions({
  name: "Goods"
});
</script>
<template>
  <div>
    <div class="w-[80%]">
      <el-row justify="start" :gutter="8">
        <el-col v-for="(item, index) in items" :key="index" :span="4">
          <!--          <div-->
          <!--            class="text-xs text-center py-2 cursor-pointer"-->
          <!--            :class="currIndex == index ? 'bg-[#00b8b5] hover:bg-orange-600' : 'bg-white hover:bg-slate-400'"-->
          <!--            @click="currIndex = index">-->
          <!--            {{ item.title }}-->
          <!--          </div>-->
          <div
            class="text-xs text-center py-2 cursor-pointer"
            :class="currIndex == index ? 'bg-[#e5e7eb] hover:bg-[#c0c4cc]' : 'bg-neutral-100 hover:bg-neutral-200'"
            @click="currIndex = index">
            {{ item.title }}
          </div>
        </el-col>
      </el-row>
    </div>
    <component :is="items[currIndex].component" style="margin-top: 10px" />
  </div>
</template>
<style scoped lang="scss"></style>
