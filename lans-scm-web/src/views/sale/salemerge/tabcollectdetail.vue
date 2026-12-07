<script setup lang="ts">
import { useCollectDetail } from "./detailhook";
import { PureTableBar } from "@/components/RePureTableBar";

defineOptions({
  name: "TabCollectDetail"
});

const { loading, list_data, bean, onSearch, columns } = useCollectDetail();
</script>

<template>
  <div>
    <el-descriptions :column="4" border v-loading="loading">
      <el-descriptions-item label="货品名称">{{ bean?.goodsName }}</el-descriptions-item>
      <el-descriptions-item label="货品规格">{{ bean?.goodsSpec }}</el-descriptions-item>
      <el-descriptions-item label="订货单位">{{ bean?.unit }}</el-descriptions-item>
      <el-descriptions-item label="称重单位">{{ bean?.unitWeight }}</el-descriptions-item>
      <el-descriptions-item label="门店数">{{ bean?.mdCount }}</el-descriptions-item>
      <el-descriptions-item label="到货日期">{{ bean?.plainTime }}</el-descriptions-item>
      <el-descriptions-item label="采购单价">{{ bean?.goodsPrice2 }}</el-descriptions-item>
      <el-descriptions-item label="供应商">{{ bean?.supplierName }}</el-descriptions-item>
    </el-descriptions>

    <PureTableBar :columns="columns" title="" @refresh="onSearch">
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
          :data="list_data"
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
