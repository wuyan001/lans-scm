<script setup lang="ts">
import { useRenderIcon } from "@/components/ReIcon/src/hooks";

import { useAdd } from "./hooks/listitemhook";
import AddFill from "@iconify-icons/ri/add-circle-line";
import { PureTableBar } from "@/components/RePureTableBar";
const { loading, order, columns, onSearch, onAdd, onDel, submitOrder, canEdit, list_md_suppliers } = useAdd();
defineOptions({ name: "MdReturnItems" });
const selectSupplier = val => {
  const supplier = list_md_suppliers.value.find(item => item.id == val);
  order.value.supplierName = supplier.supplierName;
};
</script>

<template>
  <div>
    <div>
      <el-descriptions :column="5" border>
        <el-descriptions-item label="编码">{{ order.code }}</el-descriptions-item>
        <el-descriptions-item label="品种">{{ order.count }}</el-descriptions-item>
        <el-descriptions-item label="金额">{{ order.sum }}</el-descriptions-item>
        <el-descriptions-item label="发起人">{{ order.userName }}</el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ order.createTime }}</el-descriptions-item>
      </el-descriptions>
    </div>

    <PureTableBar :columns="columns" @refresh="onSearch">
      <template #buttons>
        <div class="flex items-center">
          <span class="text-sm text-gray-700 font-bold">退货供应商:</span>
          <div style="border-bottom: 1px rgba(84, 81, 81, 0.6) solid; margin-right: 32px">
            <el-select
              v-if="canEdit"
              v-model="order.supplierId"
              placeholder="请选择"
              style="width: 180px"
              @change="selectSupplier">
              <el-option
                v-for="item in list_md_suppliers"
                :key="item.id"
                :label="item.supplierName"
                :value="item.id"></el-option>
            </el-select>
            <span v-else class="text-sm px-4 text-gray-900">{{ order.supplierName }}</span>
          </div>

          <el-button v-if="canEdit" type="primary" size="small" :icon="useRenderIcon(AddFill)" @click="submitOrder">
            提交
          </el-button>
        </div>
      </template>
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
          :paginationSmall="true"
          :header-row-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }">
          <template #append>
            <el-button v-if="canEdit" plain class="w-full my-2" :icon="useRenderIcon(AddFill)" @click="onAdd">
              添加一行数据
            </el-button>
          </template>
          <template #operation="{ row }">
            <el-popconfirm title="是否确认删除?" @confirm="onDel(row)">
              <template #reference>
                <el-button :disabled="!canEdit" link size="small" class="cursor-pointer">删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </pure-table>
      </template>
    </PureTableBar>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-input__wrapper) {
  box-shadow: none;
}
:deep(.el-popper) {
  display: none;
}
:deep(.el-select__wrapper) {
  box-shadow: none;
  min-height: 0px;
}
:deep(.el-select__wrapper.is-hovering:not(.is-focused)) {
  box-shadow: none;
}
</style>
