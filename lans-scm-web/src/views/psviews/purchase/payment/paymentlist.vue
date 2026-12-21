<script setup lang="ts">
import { ref } from "vue";
import PureTable from "@pureadmin/table";
import { PureTableBar } from "@/components/RePureTableBar";
import { useHook } from "./hooks/listhooks";
import { useDetail } from "@/utils/routerskip";

defineOptions({
  name: "OrderPaymentList"
});
const { list_data, loading, columns, pagination, form, onSearch } = useHook();
const { toDetail } = useDetail();
const ref_from = ref();

const resetForm = formRef => {
  if (!formRef) return;
  formRef.resetFields();
  pagination.currentPage = 1;
  onSearch();
};
const onSizeChange = val => {
  pagination.pageSize = val;
  onSearch();
};
const onCurrentChange = val => {
  pagination.currentPage = val;
  onSearch();
};
const gotoDetail = row => {
  toDetail(
    { orderYsIds: row.orderPurchaseYsIds + "", collId: row.id + "" },
    "query",
    "OrderPaymentDetail",
    "/psviews/purchase/payment/paymentdetail",
    "付款单信息"
  );
};
</script>

<template>
  <div>
    <PureTableBar title="付款单" :columns="columns" @refresh="onSearch">
      <template #buttons>
        <div class="flex items-center">
          <el-form ref="ref_from" :model="form" inline style="margin-right: 8px">
            <el-form-item prop="date">
              <span style="font-size: 13px; width: 60px">单据日期:</span>
              <el-date-picker
                v-model="form.date"
                style="width: 220px"
                :clearable="false"
                value-format="YYYY-MM-DD"
                format="YYYY-MM-DD"
                type="daterange"
                range-separator="至"
                size="small" />
            </el-form-item>
            <el-form-item prop="supplierName">
              <span style="font-size: 13px">供应商名称:</span>
              <el-input
                v-model="form.supplierName"
                style="width: 160px"
                size="small"
                placeholder="请输入供应商名称"
                clearable />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" size="small" plain @click="onSearch">搜索 </el-button>
              <el-button plain size="small" @click="resetForm(ref_from)"> 重置 </el-button>
            </el-form-item>
          </el-form>
        </div>
      </template>
      <template v-slot="{ dynamicColumns }">
        <pure-table
          :border="true"
          adaptive
          size="small"
          :data="list_data"
          :columns="dynamicColumns"
          :loading="loading"
          row-key="id"
          :header-cell-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }"
          :pagination="pagination"
          :paginationSmall="true"
          @page-size-change="onSizeChange"
          @page-current-change="onCurrentChange">
          <template #operation="{ row }">
            <el-button type="primary" link size="small" @click="gotoDetail(row)">查看 </el-button>
          </template>
        </pure-table>
      </template>
    </PureTableBar>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-form-item) {
  margin-bottom: 0;
}
</style>
