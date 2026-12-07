<script setup lang="ts">
import { ref, h, onUnmounted } from "vue";
import { useHook } from "./hooks/orderlist2hooks";
import { PureTableBar } from "@/components/RePureTableBar";
import { useDetail } from "@/utils/routerskip";
import PureTable from "@pureadmin/table";
import { message } from "@/utils/message";
import dayjs from "dayjs";
import { saveAs } from "file-saver";
import { http_get_array } from "@/api/system";
import ExcelJS from "exceljs";

defineOptions({
  name: "OrderList2"
});

const { list_data, loading, columns, onSearch, pagination, form } = useHook();
const ref_from = ref();
const { toDetail } = useDetail();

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

const list_select = ref([]);
const handleSelectionChange = val => {
  list_select.value = val;
};

// MRP运算
const gotoMrp = () => {
  if (list_select.value.length == 0) {
    return message("请选择一条数据", { type: "warning" });
  }
  const list_mrp = list_select.value.filter(item => item.mrpId);
  if (list_mrp.length > 0) {
    return message((list_mrp[0].mdName || list_mrp[0].deptName) + ":" + list_mrp[0].code + "已执行MRP,不可再次执行", {
      type: "warning"
    });
  }

  const list_order_sale_ids = list_select.value.map(item => item.id).join(",");
  sessionStorage.setItem("list_select_order_ids", list_order_sale_ids);
  toDetail({ orderId: -1 }, "params", "OrderMrp", "/psviews/mdorders/mrp/ordermrp/", "创建mrp");
};

const getSummaries = param => {
  const { columns, data } = param;
  const sums = [];
  columns.forEach((column, index) => {
    if (index === 0) {
      sums[index] = h("span", { style: { color: "red" } }, "合计");
      return;
    }
    if (column.property === "sum") {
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
const gotoPage = row => {
  toDetail({ orderId: row.id }, "query", "TabYsDetail", "/tabYsDetail/index", "单据");
};

const gotoPage2 = row => {
  // toDetail({ mrpId: row.mrpId }, "params", "ShowYhMrp", "/psviews/mdorders/mrp/showYhMrp/:mrpId", "查看mrp");
};
</script>

<template>
  <div>
    <PureTableBar title="门店订单列表" :columns="columns" @refresh="onSearch">
      <template #buttons>
        <div class="flex items-center">
          <el-form ref="ref_from" :model="form" inline style="margin-right: 8px">
            <el-form-item prop="mdName">
              <span style="font-size: 13px; width: 60px">门店:</span>
              <el-input v-model="form.mdName" style="width: 160px" size="small" class="inline-block" clearable />
            </el-form-item>
            <el-form-item prop="date">
              <span style="font-size: 13px; width: 60px">日期:</span>
              <el-date-picker
                v-model="form.date"
                style="width: 160px"
                value-format="YYYY-MM-DD"
                format="YYYY-MM-DD"
                :clearable="false"
                type="date"
                size="small" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" size="small" plain @click="onSearch">搜索 </el-button>
              <el-button plain size="small" @click="resetForm(ref_from)"> 重置 </el-button>
              <el-button type="primary" plain size="small" @click="gotoMrp()"> MRP运算 </el-button>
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
          highlight-current-row
          :data="list_data"
          showSummary
          :summary-method="getSummaries"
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
            <el-button type="primary" link size="small" @click="gotoPage(row)">查看 </el-button>
          </template>
          <template #mrpCode="{ row }">
            <span class="cursor-pointer select-none" @click="gotoPage2(row)">{{ row.mrpCode }}</span>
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
