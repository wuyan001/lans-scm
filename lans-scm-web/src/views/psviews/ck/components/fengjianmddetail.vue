<script setup lang="ts">
import { useMdDetail } from "./mddetail";
import { PureTableBar } from "@/components/RePureTableBar";
import { ref } from "vue";

defineOptions({
  name: "FenJianMdDetail"
});
const {
  loading,
  order,
  select_userId,
  columns,
  list_fj_user,
  onSearch,
  changeUsers,
  selectNum,
  ref_table,
  onSelectionCancel,
  handleSelectionChange
} = useMdDetail();
</script>

<template>
  <div>
    <div class="w-[60%]">
      <el-descriptions :column="3" border v-loading="loading">
        <el-descriptions-item label="门店">{{ order.mdName }}</el-descriptions-item>
        <el-descriptions-item label="品种">{{ order.count }}</el-descriptions-item>
        <el-descriptions-item label="订货金额">{{ order.sum }}</el-descriptions-item>
        <el-descriptions-item label="到货日期">{{ order.plainTime }}</el-descriptions-item>
        <el-descriptions-item label="联系人">{{ order.linkman }}</el-descriptions-item>
        <el-descriptions-item label="联系电话">{{ order.linkmanmobile }}</el-descriptions-item>
      </el-descriptions>
    </div>
    <PureTableBar title="" :columns="columns" @refresh="onSearch">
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
          @selection-change="handleSelectionChange"
          row-key="id"
          size="small"
          :data="order.list_items"
          :header-row-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }">
          <template #operation="{ row }">
            <span class="cursor-pointer">删除</span>
          </template>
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
