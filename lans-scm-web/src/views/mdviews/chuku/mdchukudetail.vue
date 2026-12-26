<script setup lang="ts">
import { useHook } from "./detailhook";
import { InventoryFlowType } from "@/utils/Common";
import PureTableBar from "@/components/RePureTableBar/src/bar";
defineOptions({
  name: "MdChukuDetail"
});
const { loading, columns, order, onSearch } = useHook();
</script>

<template>
  <div>
    <div>
      <el-descriptions :column="3" border style="width: 80%">
        <el-descriptions-item label="编码">{{ order.code }}</el-descriptions-item>
        <el-descriptions-item label="品种">{{ order.count }}</el-descriptions-item>
        <el-descriptions-item v-if="order.type != InventoryFlowType.PICK" label="金额">{{
          order.sum
        }}</el-descriptions-item>
        <el-descriptions-item label="出库部门">{{ order.orderPick?.deptName }}</el-descriptions-item>
        <el-descriptions-item label="出库人">{{ order.uname }}</el-descriptions-item>
        <el-descriptions-item label="出库日期">{{ order.createTime }}</el-descriptions-item>
      </el-descriptions>
    </div>
    <PureTableBar title="" :columns="columns" @refresh="onSearch">
      <template #buttons />
      <template v-slot="{ dynamicColumns }">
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
          }" />
      </template>
    </PureTableBar>
  </div>
</template>

<style scoped lang="scss"></style>
