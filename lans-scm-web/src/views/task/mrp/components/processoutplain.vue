<script setup lang="ts">
import { useHooks } from "../hooks/processoutplain";
import { inject, ref } from "vue";
import PureTable from "@pureadmin/table";
import { message } from "@/utils/message";
import { ElMessageBox } from "element-plus";
import { http_post } from "@/api/system";
const { taskinfo, list_ly_count } = inject<any>("sharedata");

const { columns, list_data, loading, showlevel, changelevel } = useHooks(taskinfo, list_ly_count);
const list_select = ref([]);
const handleSelectionChange = val => {
  list_select.value = val;
};
const buildTasks = () => {
  if (list_select.value.length == 0) {
    return message("请选择一条数据", { type: "warning" });
  }
  ElMessageBox.confirm("确认下推此任务工单吗, 是否继续?", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    draggable: true,
    type: "warning"
  })
    .then(() => {
      // http_post(
      //   "/pretask/deletePreTasks",
      //   list_select.value.map(item => item.id)
      // ).then(res => {
      //   if (res.code == 200) {
      //     message("删除成功", { type: "success" });
      //     onSearch();
      //   }
      // });
    })
    .catch(() => {});
};
</script>

<template>
  <div>
    <div>
      <span class="border-l-4 border-l-blue-400" />
      <span class="ml-2">委外计划</span>
      <el-button class="ml-2" type="primary" @click="buildTasks">下推委外订单</el-button>
      <div class="ml-8 inline-block">
        <span class="mr-2">层级显示:</span>
        <el-switch
          v-model="showlevel"
          inline-prompt
          active-text="&ensp;&ensp;开&ensp;&ensp;"
          inactive-text="&ensp;&ensp;关&ensp;&ensp;"
          @change="changelevel" />
      </div>
    </div>
    <div class="mt-2">
      <pure-table
        ref="tableRef"
        :data="list_data"
        :columns="columns"
        adaptive
        default-expand-all
        :border="true"
        :header-cell-style="{
          background: 'var(--el-fill-color-light)',
          color: 'var(--el-text-color-primary)'
        }"
        align-whole="center"
        size="small"
        :loading="loading"
        row-key="id"
        @selection-change="handleSelectionChange" />
    </div>
  </div>
</template>

<style scoped lang="scss"></style>
