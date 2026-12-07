<script setup lang="ts">
import { useSetting } from "./orgHook";

defineOptions({
  name: "XjSetting"
});

const { dataList, loading, columns, saveMdInfo } = useSetting();
</script>

<template>
  <div>
    <pure-table
      row-key="mdId"
      size="small"
      table-layout="auto"
      :loading="loading"
      align-whole="center"
      :header-cell-style="{
        background: 'var(--el-fill-color-light)',
        color: 'var(--el-text-color-primary)'
      }"
      :data="dataList"
      :columns="columns">
      <template #operation="{ row }">
        <el-button type="primary" size="small" @click="saveMdInfo(row)">保存</el-button>
      </template>
    </pure-table>
  </div>
</template>

<style scoped lang="scss"></style>
