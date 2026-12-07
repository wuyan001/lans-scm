<script setup lang="ts">
import { ref, reactive, onMounted } from "vue";
import { PureTableBar } from "@/components/RePureTableBar";
import { getPageList, getList } from "@/api/system";
import { type PaginationProps, type AdaptiveConfig } from "@pureadmin/table";
import { useSupplierList } from "./hook";
import { useRoute } from "vue-router";

const { columns } = useSupplierList();
const route = useRoute();
const pagination = reactive<PaginationProps>({
  total: 0,
  pageSize: 20,
  currentPage: 1,
  background: true,
  align: "center",
  small: true
});
const formRef = ref();
const form = reactive({
  supplierName: "",
  goodsName: "",
  mdId: ""
});
const list_mds = ref([]);
function onSizeChange(val) {
  pagination.pageSize = val;
  onSearch();
}

function onCurrentChange(val) {
  pagination.currentPage = val;
  onSearch();
}
/** 撑满内容区自适应高度相关配置 */
const adaptiveConfig: AdaptiveConfig = {
  /** 表格距离页面底部的偏移量，默认值为 `96` */
  offsetBottom: 56,
  /** 是否固定表头，默认值为 `true`（如果不想固定表头，fixHeader设置为false并且表格要设置table-layout="auto"） */
  fixHeader: true
  /** 页面 `resize` 时的防抖时间，默认值为 `60` ms */
  // timeout: 60
  /** 表头的 `z-index`，默认值为 `100` */
  // zIndex: 100
};
defineOptions({
  name: "SupplierList"
});
const loading = ref(false);
const dataList = ref([]);
const supplierId = ref("-1");
onMounted(() => {
  supplierId.value = route.query.supplierId ? route.query.supplierId + "" : "-1";
  onSearch();
  listMds();
});

const listMds = async () => {
  const { data } = await getList("/dept/getMdList");
  list_mds.value = data;
};
const resetForm = () => {
  formRef.value.resetFields();
  onSearch();
};

async function onSearch(filter: boolean = false) {
  loading.value = true;
  const { data } = await getPageList("/supplier/page", {
    currentPage: pagination.currentPage,
    pageSize: pagination.pageSize,
    supplierName: form.supplierName,
    supplierId: supplierId.value,
    goodsName: form.goodsName,
    filter: filter,
    mdId: form.mdId == "" ? 0 : form.mdId
  });
  supplierId.value = "-1"; //复位
  pagination.total = data.total;
  pagination.pageSize = data.size;
  dataList.value = data.records;
  loading.value = false;
}
</script>

<template>
  <div class="float-left w-[16%] h-[70vh] bg-white text-center pt-10 mt-2">
    <el-form ref="formRef" class="px-[4px]" :model="form" label-width="auto" size="small">
      <el-form-item label="供应商:" prop="supplierName">
        <el-input placeholder="名称" v-model="form.supplierName" clearable></el-input>
      </el-form-item>
      <el-form-item label="物料:" prop="goodsName">
        <el-input placeholder="名称" v-model="form.goodsName" clearable></el-input>
      </el-form-item>
      <el-form-item label="门店:" prop="mdId">
        <el-select v-model="form.mdId" filterable clearable>
          <el-option :label="item.deptName" :value="item.id" v-for="(item, index) in list_mds" :key="index" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <div class="w-full">
          <el-button type="primary" @click="onSearch(true)">搜索</el-button>
          <el-button plain @click="resetForm">重置</el-button>
        </div>
      </el-form-item>
    </el-form>
  </div>
  <div class="float-right w-[83%]">
    <PureTableBar title="供应商管理" :columns="columns" @refresh="onSearch">
      <template v-slot="{ size, dynamicColumns }">
        <pure-table
          ref="tableRef"
          :border="true"
          adaptive
          :adaptiveConfig="adaptiveConfig"
          align-whole="center"
          :loading="loading"
          row-key="id"
          size="small"
          @page-size-change="onSizeChange"
          @page-current-change="onCurrentChange"
          :data="dataList"
          :columns="dynamicColumns"
          :pagination="pagination"
          :paginationSmall="size === 'small' ? true : false"
          :header-cell-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }" />
      </template>
    </PureTableBar>
  </div>
</template>
