<script setup>
import { ref } from "vue";
import { PureTableBar } from "@/components/RePureTableBar";
import { usePermissons } from "./hook";
defineOptions({
  name: "Permission"
});
const tableRef = ref();

const { columns, dataList, loading, onSearch } = usePermissons();
</script>
<template>
  <div>
    <PureTableBar title="权限列表" :columns="columns" :tableRef="tableRef" @refresh="onSearch">
      <template v-slot="{ size, dynamicColumns }">
        <pure-table
          ref="tableRef"
          :border="true"
          adaptive
          :adaptiveConfig="{ offsetBottom: 32 }"
          align-whole="center"
          row-key="id"
          showOverflowTooltip
          table-layout="auto"
          default-expand-all
          :loading="loading"
          :size="size"
          :data="dataList"
          :columns="dynamicColumns"
          :header-cell-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }" />
      </template>
    </PureTableBar>
  </div>
</template>

<style lang="less" scoped></style>
