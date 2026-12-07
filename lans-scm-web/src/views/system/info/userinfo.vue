<script setup lang="ts">
import Tree from "@/views/system/info/tree.vue";
import { useUser } from "./user/hook";
import { onMounted, ref } from "vue";
import { http_get_array } from "@/api/system";
import { DeptType } from "@/utils/Common";
import { message } from "@/utils/message";
defineOptions({
  name: "UserInfo"
});

const { loading, dataList, columns, ref_table, onSearch, openDialog, currDept } = useUser();
const pageDept = dept => {
  console.log(dept);
  if (dept) {
    currDept.value = dept;
    onSearch();
  }
};
//
// onMounted(()=>{
//   onSearch()
//
// })
const userInfo = ref<any>({});
const handleCurrentChange = row => {
  if (row) {
    userInfo.value = row;
    console.log(userInfo.value);
  }
};

// const onSearch =async ()=>{
//   loading.value = true
//   const {data} = await http_get_array("/user/getUserByDeptId",{
//     type:currDept.value.type,
//     deptId:currDept.value.id,
//     inventoryId:currDept.value.inventoryId
//   })
//   dataList.value = data
//   loading.value = false
// }
const onEdit = () => {
  if (!userInfo.value.id) {
    message("请选择一条数据", { type: "warning" });
  } else {
    openDialog("编辑", userInfo.value);
  }
};
const dbClick = row => {
  console.log("laile");
  if (row) {
    userInfo.value = row;
    openDialog("查看", userInfo.value);
  }
};
const onSave = () => {
  userInfo.value = {};
  ref_table.value.getTableRef().setCurrentRow();
  userInfo.value["type"] = currDept.value.type;
  userInfo.value["deptId"] = currDept.value.id;
  userInfo.value["inventoryId"] = currDept.value.inventoryId;
  openDialog("新增", userInfo.value);
};
</script>

<template>
  <div class="flex">
    <div class="w-[20%]">
      <Tree @page="pageDept" />
    </div>
    <div class="w-[80%] ml-4 bg-white">
      <div class="flex justify-end p-2">
        <el-button size="small" @click="onEdit">修改</el-button>
        <el-button
          v-if="
            currDept.type == DeptType.MD ||
            currDept.type == DeptType.CGZX ||
            currDept.type == DeptType.DK ||
            currDept.type == DeptType.CK ||
            currDept.type == DeptType.ProcessingWorkshop
          "
          size="small"
          @click="onSave"
          >新增</el-button
        >
      </div>
      <pure-table
        ref="ref_table"
        :border="true"
        adaptive
        :adaptiveConfig="{ offsetBottom: 56 }"
        size="small"
        highlight-current-row
        :data="dataList"
        :columns="columns"
        :loading="loading"
        row-key="id"
        @row-dblclick="dbClick"
        @current-change="handleCurrentChange" />
    </div>
  </div>
</template>

<style scoped lang="scss"></style>
