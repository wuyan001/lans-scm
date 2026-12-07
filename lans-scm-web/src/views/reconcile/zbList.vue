<script setup lang="ts">
import PureTable from "@pureadmin/table";
import { useHooks } from "./hooks/zbhooks";
import { onBeforeMount, onUnmounted, ref } from "vue";
import { message } from "@/utils/message";
import { http_get_array } from "@/api/system";
import ExcelJS from "exceljs";
import { useDetail } from "@/utils/routerskip";
import { saveAs } from "file-saver";
import dayjs from "dayjs";

const list_select = ref([]);

defineOptions({
  name: "ZbReconcileList"
});
const { toDetail, router } = useDetail();

const { loading, list_data, columns, pagination, formdata, onSearch } = useHooks();
function onSizeChange(val) {
  pagination.pageSize = val;
  onSearch();
}

function onCurrentChange(val) {
  pagination.currentPage = val;
  onSearch();
}

const handleSelectionChange = val => {
  list_select.value = val;
};
const list_expand_ids_reconcile = ref([]);
const handlerExpandHange = (row, expandedRows) => {
  list_expand_ids_reconcile.value = expandedRows.map(item => item.id);
};
onBeforeMount(() => {
  let ids = sessionStorage.getItem("list_expand_ids_reconcile");
  if (ids && ids.length > 0) {
    list_expand_ids_reconcile.value = ids.split(",");
  }
});
onUnmounted(() => {
  //存起来
  if (list_expand_ids_reconcile.value.length > 0) {
    let ids = list_expand_ids_reconcile.value.join(",");
    sessionStorage.setItem("list_expand_ids_reconcile", ids);
  } else {
    sessionStorage.setItem("list_expand_ids_reconcile", "");
  }
});
const formRef = ref();
const resetForm = formRef => {
  if (!formRef) return;
  formRef.resetFields();
  pagination.currentPage = 1;
  onSearch();
};
const exportFiles = () => {
  if (list_select.value.length == 0) {
    return message("请选择一条数据", { type: "warning" });
  }
  //1.只能是同一个供应商
  const set_supplier_ids = new Set(list_select.value.map(item => item.supplierId));
  if (set_supplier_ids.size > 1) {
    return message("只能选择同一个供应商的数据", { type: "warning" });
  }
  //2.必须是对账中才可以导出

  const list_order_ids = list_select.value.map(item => item.id).join(",");
  //开始请求
  loading.value = true;
  message("数据获取中...", { type: "warning" });
  http_get_array("/reconcile/exportExcelByOrderIds", { orderIds: list_order_ids }).then(res => {
    if (res.code == 200) {
      message("开始导出excel...", { type: "warning" });
      exportFiles2(res.data);
    }
  });
};
const exportFiles2 = (list_items: any[]) => {
  const work = new ExcelJS.Workbook();
  const sheet = work.addWorksheet("对账详单");
  sheet.columns = [
    { header: "序号", width: 10 },
    { header: "验收日期", key: "ysTime", width: 32 },
    { header: "验收单号", key: "orderYsCode", width: 32 },
    { header: "货品名称", key: "goodsName", width: 28 },
    { header: "货品规格", key: "goodsSpec", width: 22 },
    { header: "货品单位", key: "goodsUnit", width: 22 },
    { header: "采购量", key: "purchaseCount", width: 18 },
    { header: "验收量", key: "ysCount", width: 18 },
    { header: "验收价格", key: "ysPrice", width: 18 },
    { header: "验收金额", key: "ysMoney", width: 18 },
    { header: "对账量", key: "count", width: 18 },
    { header: "对账单价", key: "price", width: 18 },
    { header: "对账金额", key: "money", width: 18 },
    { header: "供应商名称", key: "supplierName", width: 18 }
  ];
  sheet.addRows(list_items);
  sheet.eachRow((row, rowNumber) => {
    //序号
    if (rowNumber >= 2) {
      row.getCell(1).value = rowNumber - 1;
      row.getCell(1).alignment = { horizontal: "center", vertical: "middle" };
    }
  });
  addBorderToSheet(sheet);

  let currTime = dayjs().format("YYYY-MM-DD HH:mm:ss");
  const file_name = list_items[0].supplierName + "对账明细" + currTime + ".xlsx";
  work.xlsx.writeBuffer().then(buffer => {
    let blob = new Blob([buffer], { type: "text/plain;charset=utf-8" });
    saveAs(blob, file_name);
  });
  loading.value = false;
};
const addBorderToSheet = (sheet: ExcelJS.Worksheet) => {
  const border = {
    top: { style: "thin", color: { argb: "FF000000" } },
    left: { style: "thin", color: { argb: "FF000000" } },
    bottom: { style: "thin", color: { argb: "FF000000" } },
    right: { style: "thin", color: { argb: "FF000000" } }
  } as const;
  const rowCount = sheet.rowCount;
  const colCount = sheet.columnCount;
  for (let r = 1; r <= rowCount; r++) {
    for (let c = 1; c <= colCount; c++) {
      sheet.getCell(r, c).border = border;
      sheet.getCell(r, c).alignment = {
        horizontal: "center",
        vertical: "middle"
      };
    }
  }
};
const gotoDetail = row => {
  toDetail({ orderId: row.id }, "params", "ReconcileItem", "/reconcile/reconcileitem/:orderId", "对账详单");
};
</script>

<template>
  <div class="container2">
    <div class="header bg-white px-4 py-2">
      <div class="flex items-center justify-between">
        <el-form ref="formRef" inline :model="formdata">
          <el-form-item label="业务时间：" prop="createTime">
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
          <el-form-item>
            <el-button size="small" type="primary" plain @click="onSearch">查询</el-button>
            <el-button size="small" type="primary" plain @click="resetForm(formRef)">重置</el-button>
            <el-button size="small" type="primary" @click="exportFiles">导出Excel</el-button>
          </el-form-item>
        </el-form>
      </div>
    </div>
    <div style="width: 100%">
      <pure-table
        ref="tableRef"
        :data="list_data"
        :columns="columns"
        adaptive
        :border="true"
        align-whole="center"
        size="small"
        :loading="loading"
        row-key="id"
        :pagination="pagination"
        @expand-change="handlerExpandHange"
        @selection-change="handleSelectionChange"
        @page-size-change="onSizeChange"
        @page-current-change="onCurrentChange">
        <template #operation="{ row }">
          <el-button size="small" type="primary" link plain @click="gotoDetail(row)">查看</el-button>
        </template>
      </pure-table>
    </div>
  </div>
</template>

<style scoped lang="scss"></style>
