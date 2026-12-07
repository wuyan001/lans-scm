<script setup lang="ts">
import { PureTableBar } from "@/components/RePureTableBar";
import { useHook } from "./hooks/zbitem";
import { ref } from "vue";
defineOptions({
  name: "ZBItem"
});
const spanStyle = ["border-gray-400", "ml-1  ", "max-w-[200px]", "border-b-2 ", "flex-1 ", "pl-4 ", "truncate "];
const { columns, order, list_data, loading, onSearch, columns_right, list_data_right } = useHook();

const currRightRow = ref(null);
const handlerChange = row => {
  console.log(row);
  currRightRow.value = row;
  list_data_right.value = row.list_item_children;
};
const dialogTableVisible = ref(false);
const list_item_detail = ref([]);
const showPsListDialog = row => {
  list_item_detail.value = row.list_item_detail;
  dialogTableVisible.value = true;
};
</script>

<template>
  <div class="bg-white">
    <div class="pl-5 flex items-center pt-[8px]">
      <span class="h-[14px] w-[4px] bg-blue-500 inline-block mr-[4px]" />
      <span class="text-blue-500 font-bold">单据信息</span>
    </div>
    <div class="grid grid-cols-4 text-[13px] ml-[8px] p-4 gap-4">
      <div class="flex items-center">
        <span>订单标题:</span>
        <span :class="spanStyle">{{ order.title }}</span>
      </div>
      <div class="flex items-center">
        <span>订单编码:</span>
        <span :class="spanStyle">{{ order.code }}</span>
      </div>
      <div class="flex items-center">
        <span>创建日期:</span>
        <span :class="spanStyle">{{ order.createTime }}</span>
      </div>
      <div class="flex items-center">
        <span>供应商:</span>
        <span :class="spanStyle">{{ order.supplierName || "多供应商" }}</span>
      </div>
      <div class="flex items-center">
        <span>备注:</span>
        <span :class="spanStyle">{{ order.ps }}</span>
      </div>
      <div class="flex items-center">
        <span>询价日期:</span>
        <span :class="spanStyle">{{ order.quoteStartTime }} 至 {{ order.quoteEndTime }}</span>
      </div>
      <div class="flex items-center">
        <span>公布日期:</span>
        <span :class="spanStyle">{{ order.publicTime }}</span>
      </div>
      <div class="flex items-center">
        <span>报价有效期至:</span>
        <span :class="spanStyle">{{ order.loseTime }}</span>
      </div>
      <div class="flex items-center">
        <el-checkbox v-model="order.allQuote" :disabled="true" label="全部报价" />
        <el-checkbox v-model="order.sealQuote" :disabled="true" label="密封报价" />
        <el-checkbox v-model="order.orderBid" :disabled="true" label="整单评标" />
      </div>
    </div>
    <PureTableBar :columns="columns" title="单据详单" @refresh="onSearch">
      <template #title>
        <div class="font-bold">
          <span class="text-blue-500 border-b-blue-500 border-b-2 pb-[4px]">报价单</span>
        </div>
      </template>
      <template #buttons />
      <template v-slot="{ size, dynamicColumns }">
        <div style="display: flex">
          <div style="min-width: 20%">
            <pure-table
              ref="tableRef"
              :columns="columns"
              showOverflowTooltip
              align-whole="center"
              :loading="loading"
              style="height: 60vh"
              highlightCurrentRow
              row-key="id"
              adaptive
              size="small"
              :data="list_data"
              :header-cell-style="{
                background: 'var(--el-table-row-hover-bg-color)',
                color: 'var(--el-text-color-primary)'
              }"
              @current-change="handlerChange">
              <template #operation="{ row }" />
              <template #record="{ row }">
                <el-button
                  v-if="row.list_item_detail.length > 0"
                  type="primary"
                  size="small"
                  link
                  plain
                  @dblclick="showPsListDialog(row)"
                  >{{ row.list_item_detail.length }}条记录</el-button
                >
                <span v-else />
              </template>
            </pure-table>
          </div>
          <div style="margin-left: 20px; min-width: 20%">
            <pure-table
              ref="tableRef"
              :columns="columns_right"
              showOverflowTooltip
              align-whole="center"
              style="height: 60vh"
              :loading="loading"
              row-key="id"
              size="small"
              :data="list_data_right"
              :header-cell-style="{
                background: 'var(--el-table-row-hover-bg-color)',
                color: 'var(--el-text-color-primary)'
              }">
              <template #operation="{ row, index }">
                <el-button v-if="currRightRow.supplierId == row.supplierId" type="primary" size="small" link plain
                  >中标</el-button
                >
              </template>
            </pure-table>
          </div>
        </div>
      </template>
    </PureTableBar>
    <el-dialog v-model="dialogTableVisible" title="记录" width="800" :draggable="true">
      <el-table :data="list_item_detail">
        <el-table-column type="index" label="序号" width="80" />
        <el-table-column property="createTime" label="时间" width="200" />
        <el-table-column property="ps" label="记录" showOverflowTooltip />
      </el-table>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss"></style>
