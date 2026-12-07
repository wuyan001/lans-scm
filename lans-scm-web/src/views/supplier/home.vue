<script setup lang="ts">
import SupplierHandler from "./components/supplier/list.vue";
import SupplierType from "./components/suppliertype/list.vue";
import { ref } from "vue";
const currIndex = ref(0);
defineOptions({
  name: "Supplier"
});
const items = [
  {
    title: "供应商主数据",
    count: "3",
    component: SupplierHandler
  },
  {
    title: "供应商类别",
    count: "3",
    component: SupplierType
  },

  {
    title: "供应商考核方案",
    count: "3",
    component: SupplierType
  },
  {
    title: "供应商合同约定",
    count: "3",
    component: SupplierType
  },
  {
    title: "供应商等级",
    count: "3",
    component: SupplierType
  }
];
</script>
<template>
  <div>
    <el-row justify="start" :gutter="20">
      <el-col v-for="(item, index) in items" :key="index" :span="4">
        <div
          class="text-xs text-center py-2 cursor-pointer"
          :class="currIndex == index ? 'bg-[#409eff]' : 'bg-white hover:bg-[#409eff]'"
          @click="currIndex = index">
          {{ item.title }}
        </div>
      </el-col>
    </el-row>
    <component :is="items[currIndex].component" />
  </div>
</template>
