<script setup lang="ts">
import { PureTableBar } from "@/components/RePureTableBar";
import { useSupplierHook } from "./hooks/supplierdetailhook";
import { h } from "vue";
defineOptions({
  name: "SupplierReportDetail"
});
const {
  columns,
  onSearch,
  report,
  ref_table,
  exportItems,
  loading,
  filterTableData,
  startDate,
  endDate,
  goodsName_internal
} = useSupplierHook();

const getSummaries = param => {
  const { columns, data } = param;
  const sums = [];
  columns.forEach((column, index) => {
    if (index === 0) {
      sums[index] = h("span", { style: { color: "red" } }, "合计");
      return;
    }
    if (column.property === "sum" || column.property === "actualSum" || column.property === "percentActualSum") {
      const values = data.map(item => Number(item[column.property]));
      const total = values.reduce((prev, curr) => {
        const value = Number(curr);
        if (!isNaN(value)) {
          return prev + curr;
        } else {
          return prev;
        }
      }, 0);
      sums[index] = total.toFixed(2);
    }
  });
  return sums;
};
</script>

<template>
  <div>
    <div class="bg-white pt-2">
      <el-text type="primary" tag="b" style="margin-left: 12px">供应商:</el-text>
      <el-text type="primary">&ensp;{{ report.supplierName2 }}</el-text>
    </div>
    <PureTableBar title="" :columns="columns" @refresh="onSearch">
      <template #buttons>
        <el-text tag="b" type="primary">起始时间:</el-text>
        <el-text type="primary">&ensp;{{ startDate }}</el-text>

        <el-text tag="b" style="margin-left: 12px" type="primary">截止时间:</el-text>
        <el-text type="primary">&ensp;{{ endDate }}</el-text>

        <el-text type="primary" tag="b" style="margin-left: 12px">货品种类:</el-text>
        <el-text type="primary">&ensp;{{ report.count }}</el-text>

        <el-text type="primary" tag="b" style="margin-left: 12px">验收金额:</el-text>

        <el-text type="primary">&ensp;{{ report.money }}</el-text>

        <el-input
          v-model="goodsName_internal"
          size="small"
          placeholder="内部搜索"
          style="width: 200px; margin-left: 40px"
          clearable />
        <el-button type="primary" size="small" plain style="margin-left: 12px" @click="exportItems">导出</el-button>
      </template>
      <template v-slot="{ size, dynamicColumns }">
        <pure-table
          :ref="ref_table"
          :border="true"
          align-whole="center"
          row-key="id"
          size="small"
          show-summary
          :summary-method="getSummaries"
          :loading="loading"
          :data="filterTableData"
          :columns="dynamicColumns"
          :header-cell-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }">
          <template #operation="{ row }" />
        </pure-table>
      </template>
    </PureTableBar>
  </div>
</template>

<style scoped lang="scss"></style>
