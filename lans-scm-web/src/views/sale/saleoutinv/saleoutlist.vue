<script setup lang="ts">
import { onMounted, ref, h, onBeforeMount, onBeforeUnmount } from "vue";
import { useHook } from "../hooks/saleoutlisthooks";
import { PureTableBar } from "@/components/RePureTableBar";
import { useDetail } from "@/utils/routerskip";
import PureTable from "@pureadmin/table";
import { message } from "@/utils/message";

defineOptions({
  name: "SaleInvOutList"
});
const { list_data, loading, columns, onSearch, pagination, form, openSaleOrderDialog } = useHook();
const ref_from = ref();
const { toDetail, router } = useDetail();

const resetForm = formRef => {
  if (!formRef) return;
  formRef.resetFields();
  pagination.currentPage = 1;
  onSearch();
};
function onSizeChange(val) {
  pagination.pageSize = val;
  onSearch();
}

const onCurrentChange = val => {
  pagination.currentPage = val;
  onSearch();
};
const gotoPage = row => {
  toDetail(
    // { orderId: row?.id || -1 },
    { orderId: row?.id || -1 },
    "params",
    "OutItem",
    "/sale/saleoutinv/outitem/:orderId",
    "销售出库详单"
  );
};

const gotoPage2 = row => {
  toDetail(
    // { orderId: row?.id || -1 },
    { orderId: row?.id },
    "params",
    "OutItem2",
    "/sale/saleoutinv/outitem2/:orderId",
    "销售出库详单2"
  );
};

// const gotoPage2 = () => {
//   if (list_select.value.length == 0) {
//     return message("请选择一条数据", { type: "warning" });
//   }
//   const list_select_orderIds = list_select.value.map(order => order.id).join(",");
//   toDetail(
//     { saleorderIds: list_select_orderIds },
//     "params",
//     "SaleMergeOrders",
//     "/sale/salemerge/mergelist/:saleorderIds",
//     "销售合并订单"
//   );
// };
const list_select = ref([]);
const handleSelectionChange = val => {
  list_select.value = val;
};
const getSummaries = param => {
  const { columns, data } = param;
  const sums = [];
  columns.forEach((column, index) => {
    if (index === 0) {
      sums[index] = h("span", { style: { color: "red" } }, "合计");
      return;
    }
    if (column.property === "count" || column.property === "sum") {
      const values = data.map(item => Number(item[column.property]));
      const total = values.reduce((prev, curr) => {
        const value = Number(curr);
        if (!isNaN(value)) {
          return prev + curr;
        } else {
          return prev;
        }
      }, 0);
      sums[index] = total.toFixed(2);
    }
  });
  return sums;
};
</script>

<template>
  <div>
    <PureTableBar title="销售出库单列表" :columns="columns" @refresh="onSearch">
      <template #buttons>
        <div class="flex items-center">
          <el-form ref="ref_from" :model="form" inline style="margin-right: 8px">
            <el-form-item prop="date">
              <span style="font-size: 13px; width: 60px">订单日期:</span>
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
            <el-form-item>
              <el-button type="primary" size="small" plain @click="onSearch">搜索 </el-button>
              <el-button plain size="small" @click="resetForm(ref_from)"> 重置 </el-button>
              <!--              <el-button style="margin-left: 30px; width: 100px" type="primary" size="small" @click="gotoPage({})"-->
              <!--                >新建-->
              <!--              </el-button>-->
              <el-button
                style="margin-left: 30px; width: 100px"
                type="primary"
                size="small"
                @click="openSaleOrderDialog"
                >选单
              </el-button>
            </el-form-item>
          </el-form>
        </div>
      </template>
      <template v-slot="{ dynamicColumns }">
        <pure-table
          ref="ref_table"
          :border="true"
          adaptive
          size="small"
          showSummary
          :summary-method="getSummaries"
          highlight-current-row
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
          @selection-change="handleSelectionChange"
          @page-size-change="onSizeChange"
          @page-current-change="onCurrentChange">
          <template #operation="{ row }">
            <el-button type="primary" link size="small" @click="gotoPage2(row)">查看 </el-button>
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
