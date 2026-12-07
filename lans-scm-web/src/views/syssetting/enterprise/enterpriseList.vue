<script setup lang="ts">
import { useRenderIcon } from "@/components/ReIcon/src/hooks";
import AddFill from "@iconify-icons/ri/add-circle-line";
import EditPen from "@iconify-icons/ep/edit-pen";
import { PureTableBar } from "@/components/RePureTableBar";
import { ref } from "vue";
import { useEnterprise } from "@/views/syssetting/enterprise/hooks";

const tableRef = ref();
const { columns, dataList, loading, onSearch, openEditDialog } = useEnterprise();

defineOptions({
  name: "EnterpriseList"
});
</script>

<template>
  <div>
    <PureTableBar title="企业创建" :columns="columns" :tableRef="tableRef" @refresh="onSearch">
      <template #buttons>
        <el-button type="primary" :icon="useRenderIcon(AddFill)" @click="openEditDialog()"> 创建企业 </el-button>
      </template>
      <template v-slot="{ size, dynamicColumns }">
        <pure-table
          ref="tableRef"
          :border="true"
          adaptive
          :adaptiveConfig="{ offsetBottom: 45 }"
          align-whole="center"
          row-key="id"
          default-expand-all
          :data="dataList"
          showOverflowTooltip
          table-layout="auto"
          :loading="loading"
          size="small"
          :columns="dynamicColumns"
          :header-cell-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }">
          <template #operation="{ row }">
            <el-button
              class="reset-margin"
              link
              type="primary"
              size="small"
              :icon="useRenderIcon(EditPen)"
              @click="openEditDialog('编辑', row)">
              编辑
            </el-button>
          </template>
        </pure-table>
      </template>
    </PureTableBar>
  </div>
</template>

<style scoped lang="scss"></style>
