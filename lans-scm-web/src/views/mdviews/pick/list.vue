<script setup lang="ts">
import { ref } from "vue";
import { useRenderIcon } from "@/components/ReIcon/src/hooks";
import { OrderType } from "@/utils/Common";

import { useReceipt } from "./listhook";
import Search from "@iconify-icons/ep/search";
import Refresh from "@iconify-icons/ep/refresh";
import EditPen from "@iconify-icons/ep/edit-pen";
import { delBatch } from "@/api/system";
import { message } from "@/utils/message";
import Delete from "@iconify-icons/ep/delete";

defineOptions({
  name: "PickList"
});
const formRef = ref();

const resetForm = refId => {
  refId.resetFields();
  onSearch();
};

const {
  columns,
  tableRef,
  dataList,
  loading,
  pagination,
  formdata,
  adaptiveConfig,
  onSizeChange,
  onCurrentChange,
  onSearch,
  selectedNum,
  handleDelete
} = useReceipt();
</script>

<template>
  <div class="all">
    <el-form ref="formRef" :model="formdata" :inline="true" class="search-form bg-bg_color w-[99/100] pl-8 pt-[12px]">
      <el-form-item label="单号" prop="orderCode">
        <el-input size="small" v-model="formdata.orderCode" clearable />
      </el-form-item>
      <el-form-item label="到货日期：" prop="time">
        <el-date-picker
          v-model="formdata.time"
          type="daterange"
          size="small"
          range-separator="到"
          format="YYYY-MM-DD"
          value-format="YYYY-MM-DD"
          start-placeholder="起始时间"
          end-placeholder="结束时间" />
      </el-form-item>

      <el-form-item>
        <el-button type="primary" :icon="useRenderIcon(Search)" :loading="loading" @click="onSearch" size="small">
          搜索
        </el-button>
        <el-button size="small" :icon="useRenderIcon(Refresh)" @click="resetForm(formRef)"> 重置 </el-button>
      </el-form-item>
    </el-form>
    <pure-table
      ref="tableRef"
      :border="true"
      adaptive
      :columns="columns"
      showOverflowTooltip
      align-whole="center"
      :adaptiveConfig="adaptiveConfig"
      :loading="loading"
      row-key="id"
      size="small"
      :data="dataList"
      :pagination="pagination"
      :paginationSmall="true"
      @page-size-change="onSizeChange"
      @page-current-change="onCurrentChange">
      <template #operation="{ row }">
        <el-popconfirm title="是否确认删除?" @confirm="handleDelete(row)">
          <template #reference>
            <el-button link :disabled="row.shipped" type="primary" size="small"> 删除 </el-button>
          </template>
        </el-popconfirm>
      </template>
    </pure-table>
  </div>
</template>
