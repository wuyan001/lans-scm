<script setup lang="ts">
import { useHooks } from "./hooks/listhooks";
import PureTable from "@pureadmin/table";
import { ElMessageBox } from "element-plus";
import { message } from "@/utils/message";
import { http_post } from "@/api/system";
import { useRouter } from "vue-router";
import { ref } from "vue";
defineOptions({
  name: "ScPickList"
});
const router = useRouter();

const { list_data_right, list_data_left, columns_left, columns_right, openSerailDialog, loading_left, loading_right } =
  useHooks();

const llch = async () => {
  //1.先进行校验
  //a.任务的计划领用齐套量,不能大于未出库的齐套量
  let list_error = list_data_left.value.filter(item => item.plainLlCount > item.notPickCount);
  if (list_error.length > 0) {
    return message(list_error[0].goodsName + "计划领用齐套量不能大于未出库的齐套量", { type: "warning" });
  }
  //b.计划领用齐套量中,必须得有大于0的存在
  let list_result = list_data_left.value.filter(item => item.plainLlCount > 0);
  if (list_result.length == 0) {
    return message("计划领用齐套量必须大于0", { type: "warning" });
  }
  //c.序列产品检查----查看是否选上了序列号
  let list_sn = list_data_right.value.filter(item => item.sn);

  for (let item of list_sn) {
    //校验他的序列号是否满足了
    if (item.inventoryPickOutCount > 0) {
      if (!item.list_serial_product_ids || item.list_serial_product_ids.length != item.inventoryPickOutCount) {
        return message(item.goodsName + "所需序列号数量不满足", { type: "warning" });
      }
    }
  }
  //提交时,只提交一个任务------------这里只能是提交一个任务时候使用---不能多任务提交时使用
  // let task = list_result[0];
  // task.list_ll_items = list_data_right.value;

  //这里就能进行出库提交了
  ElMessageBox.confirm("确认领料出库吗?", "提示", {
    confirmButtonText: "确认",
    cancelButtonText: "取消",
    draggable: true
  })
    .then(async () => {
      console.log("body:" + JSON.stringify(list_result));
      loading_right.value = true;
      const res = await http_post("/scpick/pickOutStockByTasks", list_result);
      if (res.code == 200) {
        message("领料出库成功", { type: "success" });
        //成功后应当返回上一个页面
        await router.back();
      } else {
        message(res.msg, { type: "error" });
      }
    })
    .catch(error => {
      if (error !== "cancel") {
        message(error.message || "操作失败", { type: "error" });
      }
    })
    .finally(() => (loading_right.value = false));
};
const currTaskId = ref();
const changeSelectChange = val => {
  // console.log("当前选中的工单id", val);
  if (val && val.id) {
    currTaskId.value = val.id;
  }
};
const tableRowClassName = ({ row }) => {
  if (row.tid === currTaskId.value) {
    return "success-row";
  } else {
    return "";
  }
};
</script>

<template>
  <div>
    <div class="float-left w-[40%] bg-white">
      <div class="ml-4 text-[14px] flex items-center p-2">
        <div class="bg-blue-500 w-[4px] inline-block h-[16px] mr-2" />
        <span>工单列表</span>
        <!--        <el-button style="margin-left: 220px" type="primary" size="small">领料</el-button>-->
      </div>
      <pure-table
        :data="list_data_left"
        :columns="columns_left"
        adaptive
        highlightCurrentRow
        :border="true"
        align-whole="center"
        size="small"
        :loading="loading_left"
        @current-change="changeSelectChange" />
    </div>
    <div class="float-right w-[60%] bg-white">
      <div class="ml-4 text-[14px] flex items-center p-2 justify-between">
        <div class="flex items-center">
          <div class="bg-blue-500 w-[4px] inline-block h-[16px] mr-2" />
          <span>领料明细</span>
        </div>
        <el-button style="margin-left: 220px" type="primary" size="small" @click="llch">领料出库</el-button>
      </div>
      <pure-table
        :data="list_data_right"
        :columns="columns_right"
        adaptive
        :row-class-name="tableRowClassName"
        :border="true"
        align-whole="center"
        size="small"
        :loading="loading_right">
        <template #operation="{ row }">
          <div>
            <el-button
              v-if="row.sn && row.inventoryPickOutCount > 0"
              type="primary"
              size="small"
              plain
              link
              @click="openSerailDialog(row)"
              >查看</el-button
            >
            <span v-else>-</span>
          </div>
        </template>
      </pure-table>
    </div>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-table__row.warning-row) {
  --el-table-tr-bg-color: var(--el-color-warning-light-9);
}

:deep(.el-table .success-row) {
  --el-table-tr-bg-color: var(--el-color-success-light-9);
}
</style>
