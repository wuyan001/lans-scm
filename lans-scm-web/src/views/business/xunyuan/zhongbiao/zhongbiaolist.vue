<script setup lang="ts">
import { PureTableBar } from "@/components/RePureTableBar";
import PureTable from "@pureadmin/table";
import { useHook } from "./hooks/zblist";
import { ref } from "vue";
import { message } from "@/utils/message";
import { http_get_array } from "@/api/system";
defineOptions({
  name: "ZBList"
});
const { loading, onSearch, columns, pagination, skip, form, list_data } = useHook();
const onSizeChange = (val: number) => {
  pagination.pageSize = val;
  onSearch();
};
const onCurrentChange = val => {
  pagination.currentPage = val;
  onSearch();
};
const list_order_suppliers = ref([]);
const dialogTableVisible = ref(false);
const loading_supplier = ref(false);
const currRow = ref();
const showSupplierDialog = async row => {
  if (!row.supplierIds) {
    return message("暂无供应商", { type: "warning" });
  }
  currRow.value = row;
  //1.先展示弹窗,然后请求数据
  dialogTableVisible.value = true;
  loading_supplier.value = true;
  const { data } = await http_get_array("/xyOrder/listSuppliersByOrderId", {
    orderId: row.id
  });
  list_order_suppliers.value = data;
  loading_supplier.value = false;
};
const tableRowClassName = ({ row, index }) => {
  if (currRow.value.zbSupplierIds && currRow.value.zbSupplierIds.includes(row.id)) {
    return "warning-row";
  }
  return "";
};
</script>

<template>
  <div>
    <PureTableBar title="中标列表" :columns="columns" @refresh="onSearch">
      <template #buttons>
        <div class="flex items-center">
          <el-form ref="ref_from" :model="form" inline style="margin-right: 8px">
            <el-form-item prop="date">
              <span style="font-size: 13px; width: 60px">订单日期:</span>
              <el-date-picker
                v-model="form.date"
                style="width: 220px"
                value-format="YYYY-MM-DD"
                format="YYYY-MM-DD"
                :clearable="false"
                type="daterange"
                range-separator="至"
                size="small" />
            </el-form-item>
          </el-form>
          <el-button type="primary" plain size="small" @click="onSearch">查询</el-button>
        </div>
      </template>
      <template v-slot="{ size, dynamicColumns }">
        <pure-table
          :columns="dynamicColumns"
          size="small"
          :data="list_data"
          :loading="loading"
          border
          row-key="id"
          :pagination="pagination"
          adaptive
          @page-size-change="onSizeChange"
          @page-current-change="onCurrentChange">
          <template #supplier="{ row }">
            <div class="cursor-pointer" @click="showSupplierDialog(row)">
              <span class="select-none">共{{ row.supplierIds?.split(",").length || 0 }}个</span>
            </div>
          </template>
          <template #operation="{ row }">
            <el-button type="primary" size="small" link @click="skip(row)">查看</el-button>
          </template>
        </pure-table>
      </template>
    </PureTableBar>

    <el-dialog v-model="dialogTableVisible" title="供应商列表" width="500" :draggable="true">
      <el-table
        v-loading="loading_supplier"
        :data="list_order_suppliers"
        :row-class-name="tableRowClassName"
        draggable="true"
        border
        size="small">
        <el-table-column type="index" label="序号" width="60" align="center" />
        <el-table-column property="supplierName" label="名称" showOverflowTooltip />
      </el-table>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-table__row.warning-row) {
  --el-table-tr-bg-color: var(--el-color-warning-light-9);
}
</style>
