<script setup lang="ts">
import { useChuKuDetailHook } from "./pschukudetailhook";
import PureTableBar from "@/components/RePureTableBar/src/bar";
defineOptions({
  name: "ChuKuDetail"
});
const { loading, columns, order, onSearch, submitOrder } = useChuKuDetailHook();
</script>

<template>
  <div>
    <div>
      <el-descriptions :column="3" border style="width: 80%">
        <el-descriptions-item label="编码">{{ order.code }}</el-descriptions-item>
        <el-descriptions-item label="品种">{{ order.count }}</el-descriptions-item>
        <el-descriptions-item label="金额">{{ order.sum }}</el-descriptions-item>
        <el-descriptions-item label="下单部门">{{ order.deptName }}</el-descriptions-item>
        <el-descriptions-item label="下单人">{{ order.linkman }}</el-descriptions-item>
        <el-descriptions-item label="到货日期">{{ order.plainTime }}</el-descriptions-item>
      </el-descriptions>
    </div>
    <PureTableBar title="" :columns="columns" @refresh="onSearch">
      <template #buttons>
        <el-button type="primary" :disabled="order.shipped" size="small" @click="submitOrder"> 出库 </el-button>
      </template>
      <template v-slot="{ size, dynamicColumns }">
        <pure-table
          ref="tableRef"
          :border="true"
          adaptive
          :columns="dynamicColumns"
          showOverflowTooltip
          align-whole="center"
          :loading="loading"
          row-key="id"
          size="small"
          :data="order.list_items"
          :header-row-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }">
        </pure-table>
      </template>
    </PureTableBar>
  </div>
</template>

<style scoped lang="scss"></style>
