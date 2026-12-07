<script setup lang="ts">
import tree from "./operatortree.vue";
import { onMounted, reactive, ref } from "vue";
import type { PaginationProps } from "@pureadmin/table";
import { getPageList, http_get, http_get_array } from "@/api/system";
const columns: TableColumnList = [
  {
    type: "index",
    width: 80,
    align: "center",
    fixed: "left"
  },
  {
    label: "操作员名称",
    prop: "nickname",
    fixed: true,
    align: "left",
    minWidth: 220
  },
  {
    label: "车间",
    prop: "deptName",
    fixed: true,
    align: "left",
    minWidth: 220
  },
  {
    label: "电话",
    prop: "mobile",
    minWidth: 160
  }
];

const loading = ref(false);
const list_data = ref([]);
const form = reactive({
  deptId: -1
});
onMounted(() => {
  onSearch();
});
const onSearch = async () => {
  loading.value = true;
  // console.log(pagination.pageSize);

  const { data } = await http_get_array("/user/getJgzxUserByDeptId", { deptId: form.deptId });
  list_data.value = data;
  loading.value = false;
};
const page = deptId => {
  form.deptId = deptId;
  onSearch();
};
const select_user = ref();
const handleCurrentChange = row => {
  select_user.value = row;
};
defineExpose({ selectUser: select_user });
</script>

<template>
  <div style="height: 40vh; overflow: hidden">
    <tree ref="treeRef" class="w-[14%] float-left mt-2 h-[100%]" @page="page" />
    <div class="float-right w-[85%] h-[100%]">
      <pure-table
        ref="tableRef"
        :data="list_data"
        :columns="columns"
        adaptive
        :border="true"
        align-whole="center"
        style="height: 40vh"
        size="small"
        :loading="loading"
        highlight-current-row
        row-key="id"
        :header-cell-style="{
          background: 'var(--el-table-row-hover-bg-color)',
          color: 'var(--el-text-color-primary)'
        }"
        @current-change="handleCurrentChange" />
    </div>
  </div>
</template>

<style scoped lang="scss"></style>
