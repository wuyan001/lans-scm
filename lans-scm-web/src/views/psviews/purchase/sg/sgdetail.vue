<script setup lang="ts">
import { PureTableBar } from "@/components/RePureTableBar";
import { useHook } from "./hooks/detail";
defineOptions({
  name: "SgDetail"
});
const { loading, order, columns, onSearch } = useHook();
</script>

<template>
  <div>
    <div class="grid grid-cols-5 text-[13px] bg-white p-4 gap-y-2">
      <div>单据编码:{{ order.code }}</div>
      <div>供应商名称:{{ order.supplierName }}</div>
      <div>订单数量:{{ order.list_items?.length }}</div>
      <div>订单金额:{{ order.sum }}</div>
      <div>预计交付日期:{{ order.plainTime }}</div>
      <div>制单日期:{{ order.createTime }}</div>
      <div>联系人:{{ order.linkman }}</div>
      <div>联系电话:{{ order.linkmanmobile }}</div>
    </div>
    <div class="bg-gray-100 h-[1px]" />

    <PureTableBar :columns="columns" :title="order.ps" @refresh="onSearch">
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
          }" />
      </template>
    </PureTableBar>
  </div>
</template>

<style scoped lang="scss"></style>
