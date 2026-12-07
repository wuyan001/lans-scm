<script setup lang="ts">
import { useList } from "./listhook";
defineOptions({
  name: "List"
});
const { loading, list_data, list_orgs, columns, pageOrg, currOrgId } = useList();
</script>

<template>
  <div class="bg-white">
    <div class="flex items-center p-2">
      <span>企业选择：</span>

      <el-select v-model="currOrgId" placeholder="请选择" style="width: 200px" @change="pageOrg">
        <el-option v-for="item in list_orgs" :key="item.id" :label="item.enterpriseName" :value="item.id" />
      </el-select>
    </div>

    <pure-table
      ref="tableRef"
      :border="true"
      adaptive
      :adaptiveConfig="{ offsetBottom: 32 }"
      align-whole="center"
      row-key="id"
      showOverflowTooltip
      table-layout="auto"
      :loading="loading"
      size="small"
      :data="list_data"
      :columns="columns"
      :header-cell-style="{
        background: 'var(--el-table-row-hover-bg-color)',
        color: 'var(--el-text-color-primary)'
      }" />
  </div>
</template>

<style scoped lang="scss"></style>
