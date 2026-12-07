<script setup lang="ts">
import { h, ref } from "vue";
import { useRenderIcon } from "@/components/ReIcon/src/hooks";
import { OrderType } from "@/utils/Common";

import { useReceipt } from "./cghook";
import Search from "@iconify-icons/ep/search";
import Refresh from "@iconify-icons/ep/refresh";
import EditPen from "@iconify-icons/ep/edit-pen";
import { delBatch } from "@/api/system";
import { message } from "@/utils/message";
import Delete from "@iconify-icons/ep/delete";
import { PureTableBar } from "@/components/RePureTableBar";

defineOptions({
  name: "CgList"
});
const formRef = ref();

const resetForm = refId => {
  refId.resetFields();
  onSearch();
};

const {
  columns,
  tableRef,
  dataList,
  loading,
  pagination,
  form,
  adaptiveConfig,
  onSizeChange,
  onCurrentChange,
  onSearch,
  selectedNum
} = useReceipt();
const getSummaries = param => {
  const { columns, data } = param;
  const sums = [];
  columns.forEach((column, index) => {
    if (index === 0) {
      sums[index] = h("span", { style: { color: "red" } }, "合计");
      return;
    }
    // if (column.property === "sum" || column.property === "actualSum") {
    if (column.property === "sum") {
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
  <div class="all">
    <PureTableBar :columns="columns" @refresh="onSearch">
      <template #title>
        <span>采购订单</span>
      </template>
      <template #buttons>
        <el-form ref="formRef" :model="form" :inline="true" class="search-form bg-bg_color">
          <el-form-item label="单号" prop="orderCode">
            <el-input v-model="form.orderCode" size="small" clearable />
          </el-form-item>
          <el-form-item label="供应商" prop="supplierName">
            <el-input v-model="form.supplierName" size="small" clearable />
          </el-form-item>
          <el-form-item label="到货日期：" prop="time">
            <el-date-picker
              v-model="form.date"
              size="small"
              type="daterange"
              range-separator="到"
              format="YYYY-MM-DD"
              value-format="YYYY-MM-DD"
              start-placeholder="起始时间"
              end-placeholder="结束时间" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" size="small" :icon="useRenderIcon(Search)" :loading="loading" @click="onSearch">
              搜索
            </el-button>
            <el-button size="small" :icon="useRenderIcon(Refresh)" @click="resetForm(formRef)"> 重置 </el-button>
          </el-form-item>
        </el-form>
      </template>
      <template v-slot="{ size, dynamicColumns }">
        <pure-table
          ref="tableRef"
          :border="true"
          adaptive
          :columns="columns"
          showOverflowTooltip
          align-whole="center"
          :adaptiveConfig="adaptiveConfig"
          :loading="loading"
          row-key="id"
          show-summary
          :summary-method="getSummaries"
          size="small"
          :data="dataList"
          :pagination="pagination"
          :paginationSmall="true"
          @page-size-change="onSizeChange"
          @page-current-change="onCurrentChange" />
      </template>
    </PureTableBar>
  </div>
</template>
<style scoped lang="scss">
:deep(.el-form-item) {
  margin-bottom: 0;
}
</style>
