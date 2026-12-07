<script setup lang="ts">
import { PureTableBar } from "@/components/RePureTableBar";
import { useList } from "./listhook";
import { h, onBeforeMount, onBeforeUnmount, onMounted, onUnmounted, reactive, ref } from "vue";
import { http_get, http_get_array, http_get_array_page } from "@/api/system";
import dayjs from "dayjs";
import { message } from "@/utils/message";
import { addDialog } from "@/components/ReDialog";
import SupplierSelectDialog from "./suppliersxydialog.vue";
import PureTable from "@pureadmin/table";
import ExcelJS from "exceljs";
import { saveAs } from "file-saver";

defineOptions({
  name: "XyReceiptList"
});
const loading = ref(false);
const dataList = ref([]);
const { columns, columns_children, pagination, skip } = useList();
const start_date = dayjs().add(-14, "day").format("YYYY-MM-DD");
const end_date = dayjs().format("YYYY-MM-DD");
const form = reactive({
  date: [start_date, end_date] as [string, string]
});
onMounted(() => {
  onSearch();
});
onBeforeMount(() => {
  let dateRange =
    sessionStorage
      .getItem("dateRange10")
      ?.split(",")
      .filter(item => item && item.length > 0) || [];
  if (dateRange.length == 0) {
    form.date = [start_date, end_date] as [string, string];
  } else {
    form.date = dateRange as [string, string];
  }
});
onBeforeUnmount(() => {
  //存储时间
  sessionStorage.setItem("dateRange10", form.date.join(","));
});
const onSearch = async () => {
  loading.value = true;
  const { data } = await http_get_array_page("/xyOrder/list_pszx_page", {
    currentPage: pagination.currentPage,
    pageSize: pagination.pageSize,
    startDate: form.date[0],
    endDate: form.date[1]
  });
  dataList.value = data.records;
  pagination.total = data.total;
  pagination.pageSize = data.size;
  pagination.currentPage = data.current;
  loading.value = false;
};
const onSizeChange = (val: number) => {
  pagination.pageSize = val;
  onSearch();
};
const onCurrentChange = val => {
  pagination.currentPage = val;
  onSearch();
};

const deleteOrder = async order => {
  const { data } = await http_get("/xyOrder/delById", { orderId: order.id });
  onSearch();
};
const list_select_order = ref([]);
const handleSelectionChange = val => {
  list_select_order.value = val;
};
const ref_customer_dialog = ref();
const pushdownOrder = () => {
  if (list_select_order.value.length == 0) {
    return message("请选择要下推的订单", { type: "warning" });
  } else if (list_select_order.value.length > 1) {
    return message("只能选择一个订单进行下推", { type: "warning" });
  }
  let order = list_select_order.value[0];
  //如果已评标--那么不允许再次下推
  if (order.zbOrderId) {
    return message("单据已评标,不可再次下推", { type: "warning" });
  }
  //开始选择供应商
  addDialog({
    title: "供应商选择",
    width: "60vw",
    draggable: true,
    fullscreenIcon: true,
    closeOnClickModal: false,
    props: {
      multiple: true,
      xyOrderId: order.id
    },
    contentRenderer: () => h(SupplierSelectDialog, { ref: ref_customer_dialog }),
    beforeSure: done => {
      let select_suppliers = ref_customer_dialog.value.selectSupplier;
      if (select_suppliers.length == 0) {
        return message("请选择供应商", { type: "warning" });
      }
      let supplierids = select_suppliers.map(item => item.id).join(",");
      http_get("/xyOrder/pushToSuppliers", { orderId: list_select_order.value[0].id, supplierIds: supplierids }).then(
        res => {
          if (res.code == 200) {
            message("下推成功", { type: "success" });
            done();
            //重新刷新
            onSearch();
          } else {
            message(res.msg, { type: "error" });
          }
        }
      );
    }
  });
};
const list_expand_ids = ref([]);
const handlerExpandHange = (row, expandedRows) => {
  list_expand_ids.value = expandedRows.map(item => item.id);
};
// onBeforeMount(() => {
//   let ids = sessionStorage.getItem("list_expand_ids");
//   if (ids && ids.length > 0) {
//     list_expand_ids.value = ids.split(",");
//   }
// });
// onUnmounted(() => {
//   //存起来
//   if (list_expand_ids.value.length > 0) {
//     let ids = list_expand_ids.value.join(",");
//     sessionStorage.setItem("list_expand_ids", ids);
//   } else {
//     sessionStorage.setItem("list_expand_ids", "");
//   }
// });
const ref_from = ref();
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
const exportFile2 = async row => {
  const { data } = await http_get("/xyOrder/getById", { orderId: row.id });

  let order = data;
  const work = new ExcelJS.Workbook();
  const worksheet = work.addWorksheet("询价单");
  // 合并单元格并写入表头信息
  worksheet.getCell("A1").value = "标题"; // 标题
  worksheet.mergeCells("B1:H1"); // 标题
  worksheet.getCell("B1").value = order.title;

  // 写入单据信息（表头）
  worksheet.getCell("A2").value = "单据号";
  worksheet.mergeCells("B2:E2");
  worksheet.getCell("B2").value = order.code;

  worksheet.getCell("F2").value = "供应商名称";
  worksheet.mergeCells("F2:H2");
  worksheet.getCell("F2").value = order.supplierName;

  worksheet.getCell("A3").value = "制单日期";
  worksheet.mergeCells("B3:D3");
  worksheet.getCell("B3").value = order.createTime;

  worksheet.getCell("E3").value = "询价日期";
  worksheet.mergeCells("F3:H3");
  worksheet.getCell("F3").value = order.quoteStartTime + " 至 " + order.quoteEndTime;

  worksheet.getCell("A4").value = "公布日期";
  worksheet.mergeCells("B4:D4");
  worksheet.getCell("B4").value = order.publicTime;

  worksheet.getCell("E4").value = "有效期至";
  worksheet.mergeCells("F4:H4");
  worksheet.getCell("F4").value = order.loseTime;

  worksheet.getCell("A5").value = "全部报价";
  worksheet.getCell("B5").value = order.allQuote ? "是" : "否";
  worksheet.getCell("C5").value = "密封报价";
  worksheet.getCell("D5").value = order.sealQuote ? "是" : "否";
  worksheet.getCell("E5").value = "整单中标";
  worksheet.getCell("F5").value = order.orderBid ? "是" : "否";

  worksheet.getCell("A5").value = "备注";
  worksheet.mergeCells("B5:H5");
  worksheet.getCell("B5").value = order.ps;

  // 写入表头（列名）
  const headers = ["序号", "货品编码", "类别", "货品名称", "规格", "单位", "订单量", "报价", "备注", "标段"];
  worksheet.addRow(headers);
  // 写入表体数据
  order.list_items.forEach((item, index) => {
    worksheet.addRow([
      index + 1,
      item.goodsCode || "",
      item.goodsName,
      item.goodsTypeName || "",
      item.goodsSpec || "",
      item.goodsUnit,
      item.orderCount || "",
      item.goodsPrice || "",
      item.ps || "",
      item.templateName || ""
    ]);
  });

  const lastRow = ["注意:", "此表格内容,只需更改报价列和备注列即可,其他格式保持不变."];
  const lasRow2 = worksheet.addRow(lastRow);
  worksheet.mergeCells(lasRow2.number, 2, lasRow2.number, 8); // 行号、起始列、行号、结束列

  const psCol1 = worksheet.getCell(lasRow2.number, 1);
  psCol1.font = { color: { argb: "FFFF0000" } };
  psCol1.alignment = { horizontal: "center", vertical: "middle" };
  const psCol2 = worksheet.getCell(lasRow2.number, 2);
  psCol2.font = { color: { argb: "FFFF0000" } };

  ["A", "E"].forEach(col => {
    worksheet.getColumn(col).width = 15;
  });

  ["B", "C", "D"].forEach(col => {
    worksheet.getColumn(col).width = 20; // B-D 列宽设为 20
  });

  ["F", "G", "H"].forEach(col => {
    worksheet.getColumn(col).width = 20; // F-H 列宽设为 20
  });
  worksheet.eachRow((row, rowNumber) => {
    row.eachCell((cell, colNumber) => {
      cell.border = {
        top: { style: "thin" },
        left: { style: "thin" },
        bottom: { style: "thin" },
        right: { style: "thin" }
      };
      if (rowNumber >= 6 && rowNumber < lasRow2.number) {
        cell.alignment = { horizontal: "center", vertical: "middle" };
      }
    });
  });
  let currTime = dayjs().format("YYYY-MM-DD HH:mm:ss");
  const file_name = order.title + "@" + currTime + ".xlsx";
  work.xlsx.writeBuffer().then(buffer => {
    let blob = new Blob([buffer], { type: "text/plain;charset=utf-8" });
    saveAs(blob, file_name);
  });
};
const exportFile = async row => {
  const { data } = await http_get("/xyOrder/getById", { orderId: row.id });

  let order = data;
  const work = new ExcelJS.Workbook();
  const worksheet = work.addWorksheet("询价单");

  // === 表头信息（按 10 列重新对齐） ===
  worksheet.getCell("A1").value = "标题";
  worksheet.mergeCells("B1:J1"); // 标题合并到 J 列
  worksheet.getCell("B1").value = order.title;

  worksheet.getCell("A2").value = "单据号";
  worksheet.mergeCells("B2:E2"); // 左半边 B-E
  worksheet.getCell("B2").value = order.code;

  worksheet.getCell("F2").value = "供应商名称";
  worksheet.mergeCells("G2:J2"); // 右半边 G-J
  worksheet.getCell("G2").value = order.supplierName;

  worksheet.getCell("A3").value = "制单日期";
  worksheet.mergeCells("B3:E3");
  worksheet.getCell("B3").value = order.createTime;

  worksheet.getCell("F3").value = "询价日期";
  worksheet.mergeCells("G3:J3");
  worksheet.getCell("G3").value = order.quoteStartTime + " 至 " + order.quoteEndTime;

  worksheet.getCell("A4").value = "公布日期";
  worksheet.mergeCells("B4:E4");
  worksheet.getCell("B4").value = order.publicTime;

  worksheet.getCell("F4").value = "有效期至";
  worksheet.mergeCells("G4:J4");
  worksheet.getCell("G4").value = order.loseTime;

  // === 备注 ===
  worksheet.getCell("A5").value = "备注";
  worksheet.mergeCells("B5:J5"); // 合并到 J 列
  worksheet.getCell("B5").value = order.ps;

  // === 表格列名（10列） ===
  const headers = ["序号", "类别", "货品编码", "货品名称", "规格", "单位", "订单量", "报价(含税)", "备注", "标段"];
  worksheet.addRow(headers);

  // === 表体数据 ===
  order.list_items.forEach((item, index) => {
    worksheet.addRow([
      index + 1,
      item.goodsTypeName || "",
      item.goodsCode || "",
      item.goodsName,
      item.goodsSpec || "",
      item.goodsUnit,
      item.orderCount || "",
      item.goodsPrice || "",
      item.ps || "",
      item.templateName || ""
    ]);
  });

  // === 底部提示 ===
  const lastRow = ["注意:", "此表格内容,只需更改报价列和备注列即可,其他格式保持不变."];
  const lasRow2 = worksheet.addRow(lastRow);
  // 合并 B 列到 J 列 (第2列到第10列)
  worksheet.mergeCells(lasRow2.number, 2, lasRow2.number, 10);

  const psCol1 = worksheet.getCell(lasRow2.number, 1);
  psCol1.font = { color: { argb: "FFFF0000" } };
  psCol1.alignment = { horizontal: "center", vertical: "middle" };

  const psCol2 = worksheet.getCell(lasRow2.number, 2);
  psCol2.font = { color: { argb: "FFFF0000" } };

  // === 列宽设置 ===
  // 序号和单位列窄一点
  ["A", "F"].forEach(col => {
    worksheet.getColumn(col).width = 10;
  });

  // 其他列宽适中
  ["B", "C", "D", "E", "G", "H", "I"].forEach(col => {
    worksheet.getColumn(col).width = 18;
  });
  ["J"].forEach(col => {
    //标段
    worksheet.getColumn(col).width = 24;
  });
  // === 边框与居中对齐 ===
  worksheet.eachRow((row, rowNumber) => {
    row.eachCell((cell, colNumber) => {
      cell.border = {
        top: { style: "thin" },
        left: { style: "thin" },
        bottom: { style: "thin" },
        right: { style: "thin" }
      };

      // 第6行开始，到倒数第二行结束，内容居中
      if (rowNumber >= 6 && rowNumber < lasRow2.number) {
        cell.alignment = { horizontal: "center", vertical: "middle" };
      }
    });
  });

  // === 导出文件 ===
  let currTime = dayjs().format("YYYY-MM-DD HH:mm:ss");
  const file_name = order.title + "@" + currTime + ".xlsx";
  work.xlsx.writeBuffer().then(buffer => {
    let blob = new Blob([buffer], { type: "text/plain;charset=utf-8" });
    saveAs(blob, file_name);
  });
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
    <PureTableBar title="询价单" :columns="columns" @refresh="onSearch">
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
          <el-button type="primary" size="small" @click="pushdownOrder">下推供应商</el-button>
          <el-button type="primary" size="small" @click="skip({ id: 0, editable: true, title: '新建询价单' })"
            >新建询价单
          </el-button>
        </div>
      </template>
      <template v-slot="{ size, dynamicColumns }">
        <pure-table
          :columns="dynamicColumns"
          size="small"
          :data="dataList"
          :loading="loading"
          border
          row-key="id"
          :pagination="pagination"
          adaptive
          :expand-row-keys="list_expand_ids"
          @expand-change="handlerExpandHange"
          @selection-change="handleSelectionChange"
          @page-size-change="onSizeChange"
          @page-current-change="onCurrentChange">
          <template #supplier="{ row }">
            <div class="cursor-pointer" @click="showSupplierDialog(row)">
              <span class="select-none">共{{ row.supplierIds?.split(",").length || 0 }}个</span>
            </div>
          </template>
          <template #operation="{ row }">
            <el-popconfirm title="确定删除吗？" @confirm="deleteOrder(row)">
              <template #reference>
                <el-button type="primary" size="small" :disabled="row.pushdownTime" link>删除</el-button>
              </template>
            </el-popconfirm>
            <el-button type="primary" size="small" link @click="skip(row)">查看</el-button>
            <el-button type="primary" size="small" link @click="exportFile(row)">导出</el-button>
          </template>
          <!-- 子部件-->
          <!--          <template #expand="{ row }">-->
          <!--            <pure-table :data="row.list_children" :border="true" size="small" row-key="id" :columns="columns_children">-->
          <!--              <template #operation="{ row }">-->
          <!--                <el-popconfirm title="确定删除吗？" @confirm="deleteOrder(row)">-->
          <!--                  <template #reference>-->
          <!--                    <el-button type="primary" size="small" link>删除</el-button>-->
          <!--                  </template>-->
          <!--                </el-popconfirm>-->
          <!--              </template>-->
          <!--            </pure-table>-->
          <!--          </template>-->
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
:deep(.el-form-item) {
  margin-bottom: 0;
}
:deep(.el-table__row.warning-row) {
  --el-table-tr-bg-color: var(--el-color-warning-light-9);
}
</style>
