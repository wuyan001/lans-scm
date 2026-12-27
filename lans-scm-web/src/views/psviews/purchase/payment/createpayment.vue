<script setup lang="ts">
import { PureTableBar } from "@/components/RePureTableBar";
import PureTable from "@pureadmin/table";
import Preinput from "@/components/preinput.vue";
import { ElMessageBox } from "element-plus";
import { useHook } from "./hooks/createhooks";

defineOptions({
  name: "NewOrderPayment"
});
const {
  loading,
  submitting,
  pay_sum,
  ps,
  list_ys,
  list_items,
  columns,
  columns_item,
  onSearch,
  handleCurrentChange,
  tableRowClassName,
  ys_total_sum,
  ys_total_count,
  supplier_name,
  getSummaries,
  getItemSummaries,
  confirmPay
} = useHook();

const onConfirmPay = () => {
  ElMessageBox.confirm("确认付款后不可撤销, 是否继续?", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    draggable: true,
    type: "warning"
  }).then(() => {
    confirmPay();
  });
};
</script>

<template>
  <div class="bg-white">
    <div class="pl-5 flex items-center pt-[8px]">
      <span class="h-[14px] w-[4px] bg-blue-500 inline-block mr-[4px]" />
      <span class="text-blue-500 font-bold">创建付款单</span>
    </div>
    <div class="grid grid-cols-4 text-[13px] ml-[8px] p-4 gap-y-4">
      <Preinput :model-value="supplier_name" :edited="false" :showIcon="false" title="供应商名称:" />
      <Preinput :model-value="list_ys.length + ''" :edited="false" :showIcon="false" title="验收单数量:" />
      <Preinput :model-value="ys_total_count + ''" :edited="false" :showIcon="false" title="品种数:" />
      <Preinput :model-value="ys_total_sum" :edited="false" :showIcon="false" title="单据金额:" />
      <Preinput :model-value="pay_sum" :edited="false" :showIcon="false" title="付款金额:" />
      <div style="display: flex; align-items: flex-end; grid-column: span 4; max-width: 700px">
        <span style="font-size: 13px; flex-shrink: 0">备注:</span>
        <el-input
          v-model="ps"
          placeholder="请输入备注"
          size="small"
          maxlength="255"
          style="border-bottom: 2px solid gray; flex: 1; margin-left: 8px" />
      </div>
    </div>

    <PureTableBar :columns="columns" title="采购验收单" @refresh="onSearch">
      <template #title>
        <div class="font-bold">
          <span class="text-blue-500 border-b-blue-500 border-b-2 pb-[4px]">采购验收单</span>
        </div>
      </template>
      <template #buttons>
        <el-button type="primary" size="small" :loading="submitting" @click="onConfirmPay"> 确认付款 </el-button>
      </template>
      <template v-slot="{ dynamicColumns }">
        <pure-table
          :border="true"
          highlight-current-row
          size="small"
          :data="list_ys"
          :columns="dynamicColumns"
          :loading="loading"
          row-key="id"
          show-summary
          :summary-method="getSummaries"
          :header-cell-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }"
          @current-change="handleCurrentChange">
          <template #payAmount="{ row }">
            <el-input v-model="row.payAmount" type="number" size="small" placeholder="请输入付款金额" />
          </template>
          <template #isFinish="{ row }">
            <el-checkbox v-model="row.isFinish" />
          </template>
          <template #ps="{ row }">
            <el-input v-model="row.ps" size="small" maxlength="255" placeholder="请输入备注" />
          </template>
        </pure-table>
      </template>
    </PureTableBar>

    <PureTableBar :columns="columns_item" title="验收明细">
      <template #title>
        <div class="font-bold">
          <span class="text-blue-500 border-b-blue-500 border-b-2 pb-[4px]">验收明细</span>
          <span class="text-[12px] text-gray-400 ml-2">点击上方验收单可以高亮其对应的明细行</span>
        </div>
      </template>
      <template v-slot="{ dynamicColumns }">
        <pure-table
          :border="true"
          adaptive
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
:deep(.el-input__wrapper) {
  box-shadow: none;
}
</style>
