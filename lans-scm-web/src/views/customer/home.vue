<script setup lang="ts">
import { ref } from "vue";
import CustomerList from "./cust/customerList.vue";
import CustomerType from "./custtype/customertype.vue";
import AreaProperty from "./areaproperty/areaproperty.vue";
defineOptions({
  name: "CustomerHome"
});
const currIndex = ref(0);
const items = [
  {
    title: "客户主数据",
    component: CustomerList
  },
  {
    title: "客户类别",
    component: CustomerType
  },
  {
    title: "区域属性",
    component: AreaProperty
  }
];
</script>

<template>
  <div>
    <div class="w-[80%]">
      <el-row justify="start" :gutter="8">
        <el-col v-for="(item, index) in items" :key="index" :span="4">
          <div
            class="text-xs text-center py-2 cursor-pointer"
            :class="currIndex == index ? 'bg-[#00b8b5] ' : 'bg-white '"
            @click="currIndex = index">
            {{ item.title }}
          </div>
        </el-col>
      </el-row>
    </div>
    <component :is="items[currIndex].component" style="margin-top: 12px" />
  </div>
</template>

<style scoped lang="scss"></style>
