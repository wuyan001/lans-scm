<script setup lang="ts">
import { ref, reactive } from "vue";
import { useHomeHooks } from "./hooks";
import { OrderType } from "@/utils/Common";

defineOptions({
  name: "PurchaseList"
});

const formRef = ref();
const { loading, dataList, columns, pagination, onSearch, formdata, onSizeChange, onCurrentChange, skip } =
  useHomeHooks();
const tableRef = ref();
const resetForm = formRefId => {
  formRefId.resetFields();
  onSearch();
};
</script>

<template>
  <div class="container">
    <div class="flex items-center bg-white px-4 justify-between">
      <el-form ref="formRef" inline :model="formdata">
        <el-form-item label="创建日期：" prop="createTime">
          <el-date-picker
            v-model="formdata.createTime"
            type="daterange"
            style="width: 260px"
            size="small"
            :clearable="false"
            range-separator="到"
            format="YYYY-MM-DD"
            value-format="YYYY-MM-DD"
            start-placeholder="起始时间"
            end-placeholder="结束时间" />
        </el-form-item>
        <el-form-item label="供应商" prop="supplierName">
          <el-input v-model="formdata.supplierName" size="small" clearable />
        </el-form-item>
        <el-form-item>
          <el-button size="small" type="primary" @click="onSearch">查询</el-button>
          <el-button size="small" plain @click="resetForm(formRef)">重置</el-button>
        </el-form-item>
      </el-form>
    </div>
    <pure-table
      ref="tableRef"
      :border="true"
      adaptive
      :adaptiveConfig="{ offsetBottom: 56 }"
      size="small"
      :pagination="pagination"
      :paginationSmall="true"
      :data="dataList"
      :columns="columns"
      :loading="loading"
      row-key="id"
      :header-cell-style="{
        background: '#dcdcdc',
        color: '#000',
        borderColor: '#a29e9e'
      }"
      :cell-style="{
        borderColor: '#a29e9e'
      }"
      @page-size-change="onSizeChange"
      @page-current-change="onCurrentChange">
      <template #operation="{ row }">
        <el-button size="small" plain type="primary" link @click="skip(row)">查看</el-button>
      </template>
    </pure-table>
  </div>
</template>

<style scoped lang="scss">
.container {
  :deep(.el-form-item__label) {
    font-size: 12px;
    font-weight: normal;
  }
  :deep(.el-form-item) {
    margin-bottom: 0;
  }
}
</style>
