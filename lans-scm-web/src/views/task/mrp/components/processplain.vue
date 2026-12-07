<script setup lang="ts">
import { useHooks } from "../hooks/processplain";
import { inject, ref } from "vue";
import PureTable from "@pureadmin/table";
import { message } from "@/utils/message";
import { ElMessageBox } from "element-plus";
import { http_post } from "@/api/system";
const { taskinfo, list_ly_count } = inject<any>("sharedata");
const emit = defineEmits(["changeTab"]);
const { columns, list_data, loading, onSearch, showlevel, changelevel, list_data_all } = useHooks(
  taskinfo,
  list_ly_count
);
// const list_select = ref([]);
// const handleSelectionChange = val => {
//   //需要做过滤---不能选的需要过滤掉
//   list_select.value = val.filter(item => item.requireCount && item.requireCount > 0);
// };
const buildTasks = () => {
  //进行校验-----选中当前部件时----必须得保证他的所有下级部件都已经下推了----只校验层级最大的就行了????
  //并且将他的bom明细查询出来-----
  // for (let pretaskBomItem of list_data.value) {
  //   let list_all_childrens = [];
  //   getChildTasks(pretaskBomItem, list_all_childrens);
  //
  //   //校验当选你的任务中是否都有了他的子级部件
  //   let list_select_goodsIds = list_data.value.map(item => item.goodsId);
  //   let list_error = list_all_childrens
  //     .filter(item => !list_select_goodsIds.includes(item.goodsId))
  //     .filter(item => item.requireCount > 0);
  //   if (list_error.length > 0) {
  //     return message("请选择子级部件: " + list_error[0].goodsName, { type: "warning" });
  //   }
  //
  //   //需要从list_data_all中找出他的所有子级---需要包含物料明细
  //   let list_items = list_data_all.value.filter(item => item.pid === pretaskBomItem.id);
  // }

  function getChildTasks(task, list_all_childrens) {
    if (task.children && task.children.length > 0) {
      list_all_childrens.push(...task.children);
      task.children.forEach(childTask => {
        getChildTasks(childTask, list_all_childrens);
      });
    }
  }

  ElMessageBox.confirm("确认下推此任务工单吗, 是否继续?", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    draggable: true,
    type: "warning"
  })
    .then(() => {
      // console.log(list_select.value);
      //当下推他时,必须得保证他的子部件已经下推下去了才行了-----
      list_data.value.forEach(task => {
        task.ptmId = taskinfo.ptmId == -1 ? null : taskinfo.ptmId;
        task.ptId = taskinfo.ptId == -1 ? null : taskinfo.ptId;
      });
      //从所有数据中找出对应的---因为所有数据中就包含了物料明细了
      http_post("/mrp/addTasks", list_data.value).then(res => {
        // http_post("/mrp/addTasks", list_select.value).then(res => {
        if (res.code == 200) {
          message("下推成功", { type: "success" });
          list_ly_count.value = [];
          // onSearch();
          //返回到初始页面
          emit("changeTab");
        }
      });
    })
    .catch(() => {});
};

const rowClassName = ({ row }) => {
  if (row.requireCount == 0) {
    return "rowclass";
  } else {
    return "";
  }
};
</script>

<template>
  <div>
    <div>
      <span class="border-l-4 border-l-blue-400" />
      <span class="ml-2">生产计划</span>
      <el-button class="ml-2" type="primary" @click="buildTasks">下推生产订单</el-button>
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
        :header-cell-style="{
          background: 'var(--el-fill-color-light)',
          color: 'var(--el-text-color-primary)'
        }"
        :row-class-name="rowClassName"
        :loading="loading"
        row-key="id" />
    </div>
  </div>
</template>

<style lang="scss" scoped>
//:deep(.el-table .rowclass) {
//  background-color: #fdd !important;
//}
/* 修改该行所有单元格的文字颜色 */
:deep(.el-table .rowclass .el-table__cell) {
  color: #9ca3af !important;
}
</style>
