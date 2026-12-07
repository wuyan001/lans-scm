<script setup lang="ts">
import { PureTableBar } from "@/components/RePureTableBar";
import { useRenderIcon } from "@/components/ReIcon/src/hooks";
import Delete from "@iconify-icons/ep/delete";
import EditPen from "@iconify-icons/ep/edit-pen";
import AddFill from "@iconify-icons/ri/add-circle-line";
import { useAreaProperty } from "./areapropertyhooks";
import { ref } from "vue";

const { columns, loading, dataList, openDialog, handleDelete, onSearch } = useAreaProperty();
const tableRef = ref();
</script>

<template>
  <PureTableBar title="区域属性" :columns="columns" :tableRef="tableRef" @refresh="onSearch">
    <template #buttons>
      <el-button type="primary" :icon="useRenderIcon(AddFill)" @click="openDialog()"> 新增区域 </el-button>
    </template>

    <template v-slot="{ size, dynamicColumns }">
      <pure-table
        :ref="tableRef"
        :border="true"
        adaptive
        :adaptive-config="{ offsetBottom: 32 }"
        align-whole="center"
        row-key="id"
        :loading="loading"
        :size="size"
        :data="dataList"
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
            :size="size"
            :icon="useRenderIcon(EditPen)"
            @click="openDialog('编辑', row)">
            编辑
          </el-button>
          <el-popconfirm :title="`是否确认删除区域名称为${row.name}的这条数据`" @confirm="handleDelete(row)">
            <template #reference>
              <el-button class="reset-margin" link type="primary" :size="size" :icon="useRenderIcon(Delete)">
                删除
              </el-button>
            </template>
          </el-popconfirm>
        </template>
      </pure-table>
    </template>
  </PureTableBar>
</template>
