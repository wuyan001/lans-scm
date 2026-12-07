<script setup lang="ts">
import { useRequest } from "./hooks/listhook";
import { ref } from "vue";
import { useRenderIcon } from "@/components/ReIcon/src/hooks";
import AddFill from "@iconify-icons/ri/add-circle-line";
import { PureTableBar } from "@/components/RePureTableBar";

const tableRef = ref();
defineOptions({
  name: "MdReturnOrders"
});
const { columns, loading, list_data, pagination, onCurrentChange, gotoPage, onSizeChange, onSearch } = useRequest();
</script>

<template>
  <div>
    <PureTableBar :columns="columns" @refresh="onSearch">
      <template #title>
        <span>退货订单</span>
      </template>
      <template #buttons>
        <el-button type="primary" :icon="useRenderIcon(AddFill)" size="small" @click="gotoPage(0)"> 新建 </el-button>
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
          :data="list_data"
          :pagination="pagination"
          :paginationSmall="true"
          @page-size-change="onSizeChange"
          @page-current-change="onCurrentChange"
          :header-row-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }">
          <template #operation="{ row }">
            <span @click="gotoPage(row.id)" class="cursor-pointer">查看</span>
          </template>
        </pure-table>
      </template>
    </PureTableBar>
  </div>
</template>

<style scoped lang="scss"></style>
