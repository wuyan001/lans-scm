<script setup lang="ts">
import PureTable from "@pureadmin/table";
import { useHooks } from "../hooks/origintask";
import { inject } from "vue";
const { taskinfo, list_ly_count } = inject<any>("sharedata");
const { list_data, loading, columns } = useHooks(taskinfo, list_ly_count);
</script>

<template>
  <div>
    <div>
      <span class="border-l-4 border-l-blue-400" />
      <span class="ml-2">任务列表</span>
    </div>
    <div class="mt-2">
      <pure-table
        :data="list_data"
        :border="true"
        size="small"
        row-key="id"
        :header-cell-style="{
          background: 'var(--el-fill-color-light)',
          color: 'var(--el-text-color-primary)'
        }"
        :loading="loading"
        adaptive
        :columns="columns" />
    </div>
  </div>
</template>

<style scoped lang="scss"></style>
