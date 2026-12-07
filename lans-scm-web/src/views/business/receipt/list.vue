<script setup lang="ts">
import { ref, reactive } from "vue";
import { useHomeHooks } from "./hook";

defineOptions({
  name: "OrderList"
});

const formRef = ref();
const {
  loading,
  dataList,
  columns,
  pagination,
  onSearch,
  formdata,
  onSizeChange,
  handlerSelectionChange,
  onCurrentChange,
  list_depts,
  skip,
  skipprint,
  skipprints
} = useHomeHooks();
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
        <el-form-item label="到货日期：" prop="createTime">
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

        <!--        <el-form-item label="门店" prop="supplierName">-->
        <!--          <el-input v-model="formdata.deptName" size="small" clearable />-->
        <!--        </el-form-item>-->

        <el-form-item label="门店" prop="deptId">
          <el-select v-model="formdata.deptId" size="small" clearable filterable style="width: 200px">
            <el-option v-for="item in list_depts" :key="item.id" :label="item.deptName" :value="item.id" />
          </el-select>
        </el-form-item>

        <el-form-item>
          <el-button size="small" type="primary" @click="onSearch">查询</el-button>
          <el-button size="small" plain @click="resetForm(formRef)">重置</el-button>
          <el-button size="small" plain @click="skipprints">合并打印</el-button>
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
      @selection-change="handlerSelectionChange"
      @page-size-change="onSizeChange"
      @page-current-change="onCurrentChange">
      <template #operation="{ row }">
        <el-button size="small" plain type="primary" link @click="skip(row)">查看</el-button>
        <el-button size="small" plain type="primary" link @click="skipprint(row)">打印</el-button>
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
