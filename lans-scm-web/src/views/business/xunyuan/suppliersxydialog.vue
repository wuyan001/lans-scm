<script setup lang="ts">
import tree from "./suppliertree.vue";
import { onMounted, reactive, ref } from "vue";
import type { PaginationProps } from "@pureadmin/table";
import { getPageList } from "@/api/system";
import { SupplierType } from "@/utils/Common";

const props = defineProps(["multiple", "xyOrderId"]);
const columns: TableColumnList = [
  {
    type: "selection",
    width: 80,
    hide: !props.multiple,
    fixed: "left",
    align: "center"
  },
  {
    type: "index",
    width: 80,
    align: "center",
    fixed: "left"
  },
  {
    label: "供应商名称",
    prop: "supplierName",
    fixed: true,
    showOverflowTooltip: true,
    align: "left",
    minWidth: 220
  },
  {
    label: "供应商类别111",
    prop: "supplierTypeName",
    align: "left",
    showOverflowTooltip: true,
    minWidth: 130
  },
  {
    label: "供应商属性",
    prop: "deptName",
    align: "left",
    minWidth: 180,
    showOverflowTooltip: true,
    formatter: row => {
      return row.type == SupplierType.NORMAL
        ? "门店供应商"
        : row.type == SupplierType.PSZX
          ? "配 送 中 心 "
          : row.type == SupplierType.ZB
            ? "集团供应商"
            : row.type == SupplierType.TEMP
              ? "临时供应商"
              : "未知供应商";
    }
  },
  {
    label: "联系人",
    prop: "linkman",
    minWidth: 160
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
  supplierName: null,
  supplierTypeId: null
});
onMounted(() => {
  onSearch();
});
const onSearch = async () => {
  loading.value = true;
  // console.log(pagination.pageSize);
  const { data } = await getPageList("/xyOrder/pageSupplier", {
    currentPage: pagination.currentPage,
    pageSize: pagination.pageSize,
    supplierName: form.supplierName,
    supplierTypeId: form.supplierTypeId,
    xyOrderId: props.xyOrderId
  });
  pagination.total = data.total;
  pagination.pageSize = data.size;
  pagination.currentPage = data.current;

  list_data.value = data.records;
  loading.value = false;
};
const page = supplierTypeId => {
  form.supplierTypeId = supplierTypeId;
  onSearch();
};
const select_supplier = ref();
const handleCurrentChange = row => {
  select_supplier.value = row;
};
const onSizeChange = size => {
  pagination.pageSize = size;
  onSearch();
};
const onCurrentChange = val => {
  pagination.pageSize = val;
  onSearch();
};
const handleSelectionChange = val => {
  select_supplier.value = val;
};
defineExpose({ selectSupplier: select_supplier });
</script>

<template>
  <div style="height: 40vh">
    <tree ref="treeRef" class="w-[14%] float-left mt-2 h-[100%]" @page="page" />
    <div class="float-right w-[85%] h-[100%]">
      <pure-table
        ref="tableRef"
        :data="list_data"
        :columns="columns"
        adaptive
        style="height: 40vh"
        :border="true"
        align-whole="center"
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
        @selection-change="handleSelectionChange"
        @page-size-change="onSizeChange"
        @page-current-change="onCurrentChange" />
    </div>
  </div>
</template>

<style scoped lang="scss"></style>
