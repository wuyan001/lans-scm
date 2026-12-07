<script setup lang="ts">
import { PureTableBar } from "@/components/RePureTableBar";
import { useGoodsDetail } from "./goodsdetail";

defineOptions({
  name: "FenJianGoodsDetail"
});
const {
  loading,
  list_data,
  bean,
  onSearch,
  selectNum,
  select_userId,
  list_fj_user,
  columns,
  handleSelectionChange,
  changeUsers,
  onSelectionCancel,
  ref_table
} = useGoodsDetail();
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
      <!--      <el-descriptions-item label="采购单价">{{bean?.goodsPrice2}}</el-descriptions-item>-->
      <!--      <el-descriptions-item label="分拣人">{{bean?.supplierName}}</el-descriptions-item>-->
    </el-descriptions>

    <PureTableBar :columns="columns" title="" @refresh="onSearch">
      <template #buttons>
        <div v-if="selectNum > 0" v-motion-fade class="w-full h-[46px] mb-2 pl-4 flex items-center">
          <div class="flex-auto">
            <span
              style="font-size: var(--el-font-size-base)"
              class="text-[rgba(42,46,54,0.5)] dark:text-[rgba(220,220,242,0.5)]">
              已选 {{ selectNum }} 项
            </span>
            <el-button type="primary" text @click="onSelectionCancel"> 取消选择 </el-button>
          </div>
          <el-select
            @change="changeUsers"
            placeholder="分拣员选择"
            v-model="select_userId"
            style="width: 200px; border: 0.3px lightgray solid; border-radius: 4px">
            <el-option v-for="item in list_fj_user" :key="item.id" :label="item.nickname" :value="item.id" />
          </el-select>
        </div>
      </template>
      <template v-slot="{ size, dynamicColumns }">
        <pure-table
          ref="ref_table"
          :border="true"
          adaptive
          :columns="dynamicColumns"
          showOverflowTooltip
          align-whole="center"
          :loading="loading"
          row-key="id"
          size="small"
          @selection-change="handleSelectionChange"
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

<style scoped lang="scss">
:deep(.el-select__wrapper) {
  box-shadow: none;
}
</style>
