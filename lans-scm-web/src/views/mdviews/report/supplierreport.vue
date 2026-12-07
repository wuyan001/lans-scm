<script setup lang="ts">
import { PureTableBar } from "@/components/RePureTableBar";
import { useSupplierHook } from "./hooks/supplierhook";
import { h, ref } from "vue";
import { message } from "@/utils/message";
import { http_get } from "@/api/system";
defineOptions({
  name: "SupplierReport"
});
const { loading, list_data, columns, ref_table, formdata, onSearch, gotopage, exportExcel } = useSupplierHook();

const compineReport = () => {
  if (seleteOrders.value.length > 0) {
    const list_suppierIds = seleteOrders.value.map(item => item.supplierId);
    gotopage(list_suppierIds);
  } else {
    message("请先选择供应商", { type: "warning" });
  }
};
const seleteOrders = ref([]);
const handleSelectionChange = val => {
  seleteOrders.value = val;
};
const getSummaries = param => {
  const { columns, data } = param;
  const sums = [];
  columns.forEach((column, index) => {
    if (index === 0) {
      sums[index] = h("span", { style: { color: "red" } }, "合计");
      return;
    }
    if (
      column.property === "sum" ||
      column.property === "count" ||
      column.property === "actualSum" ||
      column.property === "percentActualSum"
    ) {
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
    <PureTableBar title="" :columns="columns" @refresh="onSearch">
      <template #buttons>
        <el-form ref="formRef" :model="formdata" :inline="true">
          <el-form-item label="供应商:" prop="supplierName">
            <el-input v-model="formdata.supplierName" size="small" style="width: 160px" clearable />
          </el-form-item>
          <el-form-item label="到货日期：" prop="time">
            <el-date-picker
              v-model="formdata.time"
              size="small"
              style="width: 200px"
              :clearable="false"
              type="daterange"
              range-separator="到"
              format="YYYY-MM-DD"
              value-format="YYYY-MM-DD"
              start-placeholder="起始时间"
              end-placeholder="结束时间" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" plain size="small" @click="onSearch">搜索</el-button>
            <el-button type="primary" plain size="small" @click="compineReport">合并查看</el-button>
          </el-form-item>
        </el-form>
      </template>
      <template v-slot="{ size, dynamicColumns }">
        <pure-table
          :ref="ref_table"
          :border="true"
          align-whole="center"
          row-key="supplierId"
          show-summary
          :summary-method="getSummaries"
          size="small"
          :loading="loading"
          :data="list_data"
          :columns="dynamicColumns"
          :header-cell-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }"
          @selection-change="handleSelectionChange">
          <template #operation="{ row }">
            <el-button type="primary" link size="small" @click="gotopage([row.supplierId])">查看</el-button>
            <el-button type="primary" link size="small" @click="exportExcel(row.supplierId)">导出</el-button>
          </template>
        </pure-table>
      </template>
    </PureTableBar>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-form-item) {
  margin-bottom: 0px;
}
</style>
