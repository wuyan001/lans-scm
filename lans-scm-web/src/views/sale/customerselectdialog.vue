<script setup lang="ts">
import tree from "./customertree.vue";
import { onMounted, reactive, ref } from "vue";
import type { PaginationProps } from "@pureadmin/table";
import { getPageList } from "@/api/system";
const columns: TableColumnList = [
  {
    type: "index",
    width: 80,
    align: "center",
    fixed: "left"
  },
  {
    label: "客户名称",
    prop: "name",
    fixed: true,
    align: "left",
    minWidth: 220
  },
  {
    label: "客户类别",
    prop: "custTypeName",
    align: "left",
    showOverflowTooltip: true,
    minWidth: 130
  },
  {
    label: "所属机构",
    prop: "deptName",
    align: "left",
    minWidth: 180,
    showOverflowTooltip: true
  },
  {
    label: "地址",
    prop: "custType",
    showOverflowTooltip: true,
    align: "left",
    minWidth: 260,
    formatter: row => {
      return row.address?.replaceAll(",", "") + row.detailAddress;
    }
  },
  {
    label: "电话",
    prop: "mobile",
    minWidth: 160
  }
];
const pagination = reactive<PaginationProps>({
  total: 0,
  pageSize: 50,
  pageSizes: [50, 100, 150, 200],
  currentPage: 1,
  background: true,
  align: "center",
  size: "small"
});
const loading = ref(false);
const list_data = ref([]);
const form = reactive({
  custName: null,
  custTypeId: null
});
onMounted(() => {
  onSearch();
});
const onSearch = async () => {
  loading.value = true;
  // console.log(pagination.pageSize);
  const { data } = await getPageList("/customer/page", {
    currentPage: pagination.currentPage,
    pageSize: pagination.pageSize,
    custName: form.custName,
    custTypeId: form.custTypeId
  });
  pagination.total = data.total;
  pagination.pageSize = data.size;
  pagination.currentPage = data.current;

  list_data.value = data.records;
  loading.value = false;
};
const page = custTypeId => {
  form.custTypeId = custTypeId;
  onSearch();
};
const select_customer = ref();
const handleCurrentChange = row => {
  select_customer.value = row;
};
function onSizeChange(val) {
  pagination.pageSize = val;
  onSearch();
}

function onCurrentChange(val) {
  pagination.currentPage = val;
  onSearch();
}
defineExpose({ selectCustomer: select_customer });
</script>

<template>
  <div style="height: 46vh; overflow: hidden">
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
        :pagination="pagination"
        row-key="id"
        :header-cell-style="{
          background: 'var(--el-table-row-hover-bg-color)',
          color: 'var(--el-text-color-primary)'
        }"
        @current-change="handleCurrentChange"
        @page-size-change="onSizeChange"
        @page-current-change="onCurrentChange" />
    </div>
  </div>
</template>

<style scoped lang="scss"></style>
