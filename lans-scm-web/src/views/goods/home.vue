<script setup lang="ts">
import Password from "@iconify-icons/ri/lock-password-line";
import Help from "@iconify-icons/ep/help";
import GoodsHandle from "./components/goods/list.vue";
import UnitHandle from "./components/unit/list.vue";
import GoodsTypeHandle from "./components/goodstype/list.vue";
import ProcessOptions from "./components/process/processoptions.vue";
// import Test from "./cust/process/test.vue";
import { ref } from "vue";

const currIndex = ref(0);
const items = [
  {
    title: "物料主数据",
    count: "3",
    component: GoodsHandle
  },
  {
    title: "采购分类",
    count: "3",
    component: GoodsTypeHandle
  },

  {
    title: "计量分类",
    count: "3",
    component: UnitHandle
  },
  {
    title: "辅助属性",
    count: "3",
    component: ProcessOptions
  }
  // {
  //   title: "食安属性",
  //   count: "3",
  //   component: Test
  // }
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
          <div
            class="text-xs text-center py-2 cursor-pointer"
            :class="currIndex == index ? 'bg-[#00b8b5] hover:bg-orange-600' : 'bg-white hover:bg-slate-400'"
            @click="currIndex = index">
            {{ item.title }}
          </div>
        </el-col>
      </el-row>
    </div>
    <component :is="items[currIndex].component" />
  </div>
</template>
<style scoped lang="scss"></style>
