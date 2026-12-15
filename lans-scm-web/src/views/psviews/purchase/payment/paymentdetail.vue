<script setup lang="ts">
import { PureTableBar } from "@/components/RePureTableBar";
import PureTable from "@pureadmin/table";
import Preinput from "@/components/preinput.vue";
import dayjs from "dayjs";
import { useHook } from "./hooks/detailhooks";

defineOptions({
  name: "OrderPaymentDetail"
});
const {
  loading,
  order,
  list_payments,
  list_items,
  columns,
  columns_item,
  onSearch,
  handleCurrentChange,
  tableRowClassName,
  getSummaries,
  getItemSummaries
} = useHook();
</script>

<template>
  <div class="bg-white">
    <div class="pl-5 flex items-center pt-[8px]">
      <span class="h-[14px] w-[4px] bg-blue-500 inline-block mr-[4px]" />
      <span class="text-blue-500 font-bold">付款单信息</span>
    </div>
    <div class="grid grid-cols-4 text-[13px] ml-[8px] p-4 gap-y-4">
      <Preinput :model-value="order.code" :edited="false" :showIcon="false" title="付款集合单号:" />
      <Preinput
        :model-value="order.createTime ? dayjs(order.createTime).format('YYYY-MM-DD HH:mm') : ''"
        :edited="false"
        :showIcon="false"
        title="创建时间:" />
      <Preinput :model-value="order.supplierName" :edited="false" :showIcon="false" title="供应商名称:" />
      <Preinput :model-value="order.payTime" :edited="false" :showIcon="false" title="付款时间:" />
      <Preinput :model-value="(order.ysOrderCount ?? 0) + ''" :edited="false" :showIcon="false" title="验收单数量:" />
      <Preinput :model-value="(order.count ?? 0) + ''" :edited="false" :showIcon="false" title="品种数:" />
      <Preinput :model-value="order.sum" :edited="false" :showIcon="false" title="单据金额:" />
      <Preinput :model-value="order.paySum" :edited="false" :showIcon="false" title="付款金额:" />
      <Preinput :model-value="order.ps" :edited="false" :showIcon="false" title="备注:" />
    </div>

    <PureTableBar :columns="columns" title="付款单" @refresh="onSearch">
      <template #title>
        <div class="font-bold">
          <span class="text-blue-500 border-b-blue-500 border-b-2 pb-[4px]">付款单</span>
        </div>
      </template>
      <template v-slot="{ dynamicColumns }">
        <pure-table
          :border="true"
          highlight-current-row
          size="small"
          :data="list_payments"
          :columns="dynamicColumns"
          :loading="loading"
          row-key="id"
          show-summary
          :summary-method="getSummaries"
          :header-cell-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }"
          @current-change="handleCurrentChange" />
      </template>
    </PureTableBar>

    <PureTableBar :columns="columns_item" title="付款明细">
      <template #title>
        <div class="font-bold">
          <span class="text-blue-500 border-b-blue-500 border-b-2 pb-[4px]">付款明细</span>
          <span class="text-[12px] text-gray-400 ml-2">点击上方付款单可以高亮其对应的明细行</span>
        </div>
      </template>
      <template v-slot="{ dynamicColumns }">
        <pure-table
          :border="true"
          size="small"
          :data="list_items"
          :columns="dynamicColumns"
          :loading="loading"
          row-key="id"
          show-summary
          :summary-method="getItemSummaries"
          :row-class-name="tableRowClassName"
          :header-cell-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }" />
      </template>
    </PureTableBar>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-table__row.active-detail-row) {
  --el-table-tr-bg-color: rgba(64, 158, 255, 0.18);
}

:deep(.el-input__prefix) {
  display: none;
}
</style>
