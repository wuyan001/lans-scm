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
  name: "MdDz"
});

const list_state = [
  {
    key: 0,
    value: "全部"
  },
  {
    key: 1,
    value: "未对账"
  },
  {
    key: 2,
    value: "对账中"
  },
  {
    key: 3,
    value: "已对账"
  },
  {
    key: 4,
    value: "有差异"
  }
];
const formRef = ref();

const resetForm = refId => {
  refId.resetFields();
  onSearch();
};

const { columns, tableRef, dataList, loading, formdata, adaptiveConfig, onSearch, selectedNum } = useReceipt();
</script>

<template>
  <div class="all">
    <el-form ref="formRef" :model="formdata" :inline="true" class="search-form bg-bg_color w-[99/100] pl-8 pt-[12px]">
      <el-form-item label="单号" prop="orderCode">
        <el-input style="width: 120px" size="small" v-model="formdata.orderCode" clearable />
      </el-form-item>
      <el-form-item label="供应商" prop="supplierName">
        <el-input style="width: 120px" size="small" v-model="formdata.supplierName" clearable />
      </el-form-item>
      <el-form-item label="到货日期：" prop="time">
        <el-date-picker
          size="small"
          style="width: 220px"
          v-model="formdata.time"
          type="daterange"
          range-separator="到"
          format="YYYY-MM-DD"
          value-format="YYYY-MM-DD"
          start-placeholder="起始时间"
          end-placeholder="结束时间" />
      </el-form-item>

      <el-form-item label="对账状态" prop="state">
        <el-select size="small" style="width: 120px" v-model="formdata.state" placeholder="状态" clearable>
          <el-option v-for="item in list_state" :key="item.key" :label="item.value" :value="item.key" />
        </el-select>
      </el-form-item>

      <el-form-item>
        <el-button type="primary" size="small" :icon="useRenderIcon(Search)" :loading="loading" @click="onSearch">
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
      :data="dataList">
    </pure-table>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-form-item__label) {
  font-weight: normal;
}
</style>
