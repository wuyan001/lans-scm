<script setup lang="ts">
import { useInventoryItems } from "./storagedetailhook";
import { ref } from "vue";
import ExcelJS from "exceljs";
import { saveAs } from "file-saver";
import { getCurrentDateTime } from "@/utils/Common";

defineOptions({
  name: "StorageDetail"
});
const { columns, onSearch, inventory, loading, filterTableData, goodsName_internal, openFlowerDialog } =
  useInventoryItems();

const exportloading = ref(false);
const exportExcel = () => {
  const workbook = new ExcelJS.Workbook();
  const worksheet = workbook.addWorksheet("sheet1");
  worksheet.columns = [
    { header: "序号", width: 10 },
    { header: "名称", key: "goodsName", width: 32 },
    { header: "规格", key: "goodsSpec", width: 32 },
    { header: "单位", key: "goodsUnit", width: 18 },
    { header: "库存量", key: "count", width: 18 }
  ];
  //插入标题
  let title = inventory.value.inventoryName + "明细";
  worksheet.spliceRows(1, 0, [title]);
  let titleRow = worksheet.getRow(1);
  titleRow.height = 30;
  titleRow.font = { size: 20, bold: true };

  worksheet.getCell("A1").alignment = { horizontal: "center", vertical: "middle" };
  worksheet.mergeCells(1, 1, 1, 5);

  worksheet.addRows(filterTableData.value);

  //设置整体样式
  worksheet.eachRow((row, rowNumber) => {
    if (rowNumber === 2) {
      //标题
      row.font = { bold: true };
    }
    row.alignment = { horizontal: "center", vertical: "middle" };
    //序号
    if (rowNumber >= 3) {
      row.getCell(1).value = rowNumber - 2;
      row.getCell(1).alignment = { horizontal: "center", vertical: "middle" };
    }
    row.eachCell({ includeEmpty: true }, (cell, colNumber) => {
      cell.border = {
        top: { style: "thin" },
        left: { style: "thin" },
        bottom: { style: "thin" },
        right: { style: "thin" }
      };
      if (rowNumber >= 3 && colNumber == 2) {
        //名称
        cell.alignment = { horizontal: "left", vertical: "middle" };
      }
    });
  });

  let file_name = inventory.value.inventoryName + "_" + getCurrentDateTime() + ".xlsx";
  workbook.xlsx.writeBuffer().then(buffer => {
    let blob = new Blob([buffer], { type: "text/plain;charset=utf-8" });
    saveAs(blob, file_name);
  });
};
</script>

<template>
  <div class="bg-white rounded-lg w-[80%]">
    <div class="flex items-center justify-between py-2 px-4">
      <el-input v-model="goodsName_internal" placeholder="内部检索" style="width: 200px" clearable />
      <el-button :loading="exportloading" type="primary" size="small" @click="exportExcel">导出excel</el-button>
    </div>
    <pure-table
      ref="tabRef"
      :border="true"
      adaptive
      :adaptive-config="{ offsetBottom: 46 }"
      align-whole="center"
      table-layout="auto"
      :loading="loading"
      row-key="id"
      size="small"
      :data="filterTableData.reverse()"
      :columns="columns"
      :paginationSmall="true">
      <template #operation="{ row, size }">
        <el-button class="reset-margin" link type="primary" size="small" @click="openFlowerDialog(row)">
          流水
        </el-button>
      </template>
    </pure-table>
  </div>
</template>

<style scoped lang="scss"></style>
