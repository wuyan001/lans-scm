<script setup lang="ts">
import More2Fill from "@iconify-icons/ri/more-2-fill";
import { CaretBottom, Tickets } from "@element-plus/icons-vue";
import { useRenderIcon } from "@/components/ReIcon/src/hooks";
import { PureTableBar } from "@/components/RePureTableBar";
import { useUnit } from "./hook";
import { ref, computed } from "vue";
import Delete from "@iconify-icons/ep/delete";
import EditPen from "@iconify-icons/ep/edit-pen";
import AddFill from "@iconify-icons/ri/add-circle-line";
import { AdaptiveConfig } from "@pureadmin/table";
defineOptions({
  name: "Unit"
});
const { loading, columns, mapData, onSearch, openDialog, handleDelete } = useUnit();
const currindex_weidu = ref("全部");

const list_wd = computed(() => Array.from(mapData.value.keys()) ?? []);
const list_units = computed(() =>
  mapData.value?.get(currindex_weidu.value) ? Array.from(mapData.value?.get(currindex_weidu.value)) : []
);
</script>

<template>
  <div class="bg-white">
    <div class="float-left w-[14%] bg-white mt-2 pt-2">
      <div class="h-10 flex items-center bg-blue-200">
        <el-icon class="flex-shrink-0"><CaretBottom /></el-icon>
        <span class="ml-2">计量维度</span>
        <IconifyIconOffline class="w-[28px] cursor-pointer ml-auto" width="18px" :icon="More2Fill" />
      </div>
      <div
        v-for="item in list_wd"
        :key="item"
        class="flex items-center justify-between px-1 py-2 hover:cursor-pointer"
        :class="[
          item == currindex_weidu ? 'bg-slate-200' : 'white',
          'hover:' + (item == currindex_weidu ? 'bg-slate-200' : 'bg-slate-50')
        ]"
        @click="currindex_weidu = item">
        <span class="hover:">{{ item }}</span>
        <el-icon style="color: mediumturquoise"><Tickets /></el-icon>
      </div>
    </div>
    <div class="float-right w-[85%]">
      <PureTableBar title="单位管理" :columns="columns" @refresh="onSearch">
        <template #buttons>
          <el-button type="primary" :icon="useRenderIcon(AddFill)" @click="openDialog()"> 新增 </el-button>
        </template>
        <template v-slot="{ size, dynamicColumns }">
          <pure-table
            :border="true"
            adaptive
            align-whole="center"
            table-layout="auto"
            :loading="loading"
            :adaptiveConfig="{ offsetBottom: 56 }"
            :size="size"
            :data="list_units"
            :columns="dynamicColumns"
            :paginationSmall="size === 'small' ? true : false"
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
                :disabled="!row.editable"
                @click="openDialog('编辑', row)">
                修改
              </el-button>
              <el-popconfirm title="是否确认删除?" @confirm="handleDelete(row)">
                <template #reference>
                  <el-button
                    class="reset-margin"
                    link
                    type="primary"
                    :size="size"
                    :icon="useRenderIcon(Delete)"
                    :disabled="!row.editable">
                    删除
                  </el-button>
                </template>
              </el-popconfirm>
            </template>
          </pure-table>
        </template>
      </PureTableBar>
    </div>
  </div>
</template>
