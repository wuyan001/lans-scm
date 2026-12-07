<script setup lang="ts">
import { useHooks } from "../hooks/purchaseplain";
import { inject, ref } from "vue";
import PureTable from "@pureadmin/table";
import { message } from "@/utils/message";
import { ElMessageBox } from "element-plus";
import { http_post } from "@/api/system";
// const taskinfo = inject("taskinfo");
const { taskinfo, list_ly_count } = inject<any>("sharedata");

const { columns, list_data, loading, onSearch } = useHooks(taskinfo, list_ly_count);
const emit = defineEmits(["changeTab"]);

// const list_select = ref([]);
// const handleSelectionChange = val => {
//   list_select.value = val;
// };
const buildTasks = () => {
  // if (list_select.value.length == 0) {
  //   return message("请选择一条数据", { type: "warning" });
  // }
  //1.校验数据----采购量必须大于需求量
  let list_error = list_data.value.filter(item => item.purchaseCount < item.requireCount);
  if (list_error.length > 0) {
    return message(list_error[0].goodsName + "采购量必须大于等于需求量", { type: "warning" });
  }

  ElMessageBox.confirm("确认下推此采购项吗, 是否继续?", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    draggable: true,
    type: "warning"
  })
    .then(() => {
      http_post("/mrp/createPurchaseOrder", list_data.value).then(res => {
        if (res.code == 200) {
          message("下推采购单成功", { type: "success" });
          //返回到初始页面
          emit("changeTab");
          // onSearch();
        }
      });
    })
    .catch(() => {});
};
</script>

<template>
  <div>
    <div>
      <span class="border-l-4 border-l-blue-400" />
      <span class="ml-2">采购计划</span>
      <el-button class="ml-2" type="primary" @click="buildTasks">下推采购订单</el-button>
    </div>
    <div class="mt-2">
      <!--      @selection-change="handleSelectionChange"-->
      <pure-table
        ref="tableRef"
        :data="list_data"
        :columns="columns"
        adaptive
        default-expand-all
        :border="true"
        align-whole="center"
        size="small"
        :loading="loading"
        :header-cell-style="{
          background: 'var(--el-fill-color-light)',
          color: 'var(--el-text-color-primary)'
        }"
        row-key="id" />
    </div>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-table .el-input__wrapper) {
  box-shadow: none;
}

:deep(.el-select__wrapper) {
  box-shadow: none;
}
</style>
