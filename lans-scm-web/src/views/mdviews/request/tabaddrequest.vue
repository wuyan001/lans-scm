<script setup lang="ts">
import { useRenderIcon } from "@/components/ReIcon/src/hooks";

defineOptions({ name: "TabAddRequestOrder" });
import { useAdd } from "./addhook";
import AddFill from "@iconify-icons/ri/add-circle-line";
import { PureTableBar } from "@/components/RePureTableBar";
import { h } from "vue";

const { loading, order, columns, onSearch, onAdd, onDel, submitOrder, canEdit, plainTime } = useAdd();

const getSummaries = param => {
  const { columns, data } = param;
  const sums = [];
  columns.forEach((column, index) => {
    if (index === 0) {
      sums[index] = h("span", { style: { color: "red" } }, "合计");
      return;
    }
    if (column.property === "orderCount" || column.property === "sum") {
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
    <div>
      <el-descriptions :column="3" border size="small">
        <el-descriptions-item label="编码">{{ order.code }}</el-descriptions-item>
        <el-descriptions-item label="品种">{{ order.count }}</el-descriptions-item>
        <el-descriptions-item label="金额">{{ order.sum }}</el-descriptions-item>
        <el-descriptions-item label="下单部门">{{ order.deptName }}</el-descriptions-item>
        <el-descriptions-item label="下单人">{{ order.linkman }}</el-descriptions-item>
        <el-descriptions-item label="到货日期">
          <el-date-picker
            v-model="plainTime"
            :disabled="!canEdit"
            type="date"
            placeholder="请选择"
            value-format="YYYY-MM-DD"
            size="small" />
        </el-descriptions-item>
      </el-descriptions>
    </div>
    <PureTableBar :columns="columns" @refresh="onSearch">
      <template #buttons>
        <el-button v-if="canEdit" type="primary" size="small" :icon="useRenderIcon(AddFill)" @click="submitOrder">
          提交
        </el-button>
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
          show-summary
          :summary-method="getSummaries"
          size="small"
          :data="order.list_items"
          :paginationSmall="true"
          :header-row-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }">
          <template #header>
            <el-button v-if="canEdit" size="small" plain type="primary" link @click="onAdd">新增</el-button>
            <el-text v-else>操作</el-text>
          </template>
          <!--          <template #append>-->
          <!--            <el-button v-if="canEdit" plain class="w-full my-2" :icon="useRenderIcon(AddFill)" @click="onAdd">-->
          <!--              添加一行数据-->
          <!--            </el-button>-->
          <!--          </template>-->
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
:deep(.el-select__wrapper) {
  box-shadow: none;
}
</style>
