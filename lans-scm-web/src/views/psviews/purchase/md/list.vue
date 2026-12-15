<script setup lang="ts">
import { onMounted, ref, h } from "vue";
import { useHook } from "./purchaseorderhooks";
import { PureTableBar } from "@/components/RePureTableBar";
import { useDetail } from "@/utils/routerskip";
import PureTable from "@pureadmin/table";
import { message } from "@/utils/message";
import { addDialog } from "@/components/ReDialog";
import OrderPurchaseDialog from "@/views/psviews/purchase/md/purchaserequestdialog.vue";
import { ElMessageBox } from "element-plus";
import { http_get, http_get_array, http_post } from "@/api/system";
import ExcelJS from "exceljs";
import { saveAs } from "file-saver";

defineOptions({
  name: "PurchaseOrders"
});
const { list_data, loading, columns, onSearch, pagination, openPurchaseDialog, form } = useHook();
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

const list_select = ref([]);
const handleSelectionChange = val => {
  list_select.value = val;
};
const ref_dialog = ref();
const openRequestOrderDialog = row => {
  addDialog({
    title: "选择采购申请单",
    props: {
      itemIds: []
      // showDetails: true
    },
    width: "60vw",
    draggable: true,
    fullscreenIcon: true,
    closeOnClickModal: false,
    contentRenderer: () => h(OrderPurchaseDialog, { ref: ref_dialog }),
    beforeSure: done => {
      let list_select_items = ref_dialog.value.list_data;
      if (list_select_items.length > 0) {
        let orderIds = list_select_items.map(item => item.id).join(",");
        //然后跳转页面
        toDetail(
          { orderIds: orderIds },
          "params",
          "NewOrderPurchase",
          "/psviews/purchase/md/neworderpurchase/:orderIds",
          "采购详单"
        );
        done();
      } else {
        message("请选择采购申请单", { type: "warning" });
      }
    }
  });
};
const gotoPage2 = row => {
  toDetail({}, "params", "NewBlankOrder", "/psviews/purchase/md/newblankorder", "空白采购单创建");
};
const gotoPage = row => {
  toDetail({ orderId: row.id }, "params", "PurchaseDetails", "/psviews/purchase/md/listitems/:orderId", "采购详单");
};
const gotoPage4 = () => {
  // if (list_select.value.length == 0) {
  //   return message("请选择一条数据", { type: "warning" });
  // }
  // if (list_select.value.length > 1) {
  //   return message("只能选择一条数据", { type: "warning" });
  // }
  // const row = list_select.value[0];
  // toDetail({ orderId: row.id }, "params", "NewPurchaseYs", "/psviews/purchase/ys/newpurchaseys/:order", "采购验收单");

  if (list_select.value.length == 0) {
    return message("请选择一条数据", { type: "warning" });
  }

  //进行校验
  //已下推采购验收的,不要选择
  const list_xiatui = list_select.value.filter(item => item.convertNextOrderTime);
  if (list_xiatui.length > 0) {
    return message(list_xiatui[0].code + "已下推验收单,不可再次下推", { type: "warning" });
  }
  ElMessageBox.confirm("确认将采购订单下推为采购验收单吗?", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    draggable: true,
    type: "warning"
  }).then(() => {
    loading.value = true;
    //需要获取采购申请单的详单--合起来的就行
    const list_ids = list_select.value.map(item => item.id).join(",");
    //服务端进行生成
    http_get("/orderPurchaseYs/generatePurchaseYsOrder", { orderIds: list_ids })
      .then(res => {
        if (res.code == 200) {
          message("生成采购验收单成功", { type: "success" });
          // onSearch();
          //直接跳转到另一个页面即可
          toDetail({}, "params", "PurchaseYsList", "/psviews/purchase/ys/list", "采购验收单");
        }
      })
      .finally(() => {
        loading.value = false;
      });
  });
};
const gotoPage3 = () => {
  if (list_select.value.length == 0) {
    return message("请选择一条数据", { type: "warning" });
  }

  //进行校验
  //已完成采购入库的,不要选择
  const list_xiatui = list_select.value.filter(item => item.convertNextOrderTime);
  if (list_xiatui.length > 0) {
    return message(list_xiatui[0].code + "已下发,不可再次下发", { type: "warning" });
  }

  ElMessageBox.confirm("确认将采购订单下推为采购入库单吗?", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    draggable: true,
    type: "warning"
  }).then(() => {
    //需要获取采购申请单的详单--合起来的就行
    const list_ids = list_select.value.map(item => item.id).join(",");

    toDetail(
      { orderIds: list_ids },
      "params",
      "NewPurchaseRk",
      "/psviews/purchase/rk/newpurchaserk/:orderIds",
      "入库详单"
    );
  });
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
const dialog_peisong = ref(false);
const clickRow = ref({});
const openPeisongDialog = row => {
  if (row.convertNextOrderTime) {
    return message("已生成验收单单据,不可进行修改", { type: "warning" });
  }

  clickRow.value = row;
  deliverType.value = row.deliveryType;
  dialog_peisong.value = true;
};
const deliverType = ref(0);
const changeDeliveryType = () => {
  //给此单据添加配送方式
  loading.value = true;

  http_get("/orderPurchase/updateDeliveryType", { orderId: clickRow.value.id, deliveryType: deliverType.value })
    .then(res => {
      if (res.code == 200) {
        clickRow.value.deliveryType = deliverType.value;
        message("更新成功", { type: "success" });
      }
    })
    .finally(() => {
      loading.value = false;
      dialog_peisong.value = false;
    });
};
const exportFiles = () => {
  if (list_select.value.length == 0) {
    return message("请选择一条数据", { type: "warning" });
  }
  const list_order_ids = list_select.value.map(item => item.id).join(",");
  //开始请求
  loading.value = true;
  message("数据获取中...", { type: "warning" });
  http_get_array("/orderPurchase/exportExcelByOrderIds", { orderIds: list_order_ids })
    .then(res => {
      if (res.code == 200) {
        message("开始导出excel...", { type: "warning" });
        const list_orders = res.data;

        for (let order of list_orders) {
          //开始导出即可
          const work = new ExcelJS.Workbook();
          const sheet = work.addWorksheet("采购明细");

          sheet.columns = [
            { header: "序号", width: 10 },
            { header: "名称", key: "goodsName", width: 32 },
            { header: "规格", key: "spec", width: 22 },
            { header: "单位", key: "unit", width: 10 },

            { header: "单价", key: "price", width: 10 },

            { header: "数量", key: "purchaseCount", width: 10 },
            { header: "金额", key: "sum", width: 10 }
          ];
          let title = order.supplierName + "采购明细";
          let titleRow = sheet.getRow(1);
          sheet.spliceRows(1, 0, [title]);
          titleRow.height = 30;
          titleRow.font = { size: 20, bold: true };
          let titleRow2 = sheet.getRow(2);
          titleRow2.font = { bold: true };

          sheet.getCell("A1").alignment = {
            horizontal: "center",
            vertical: "middle"
          };
          sheet.mergeCells(1, 1, 1, 7);
          sheet.addRows(order.list_items);
          sheet.eachRow((row, rowNumber) => {
            //序号
            if (rowNumber >= 3) {
              row.getCell(1).value = rowNumber - 2;
              // row.getCell(1).alignment = {
              //   horizontal: "center",
              //   vertical: "middle"
              // };
            }
          });
          addBorderToSheet(sheet);
          if (order.deliveryType == 1) {
            var currRow = 2 + order.list_items.length + 1; //加一个空行

            const row = sheet.getRow(currRow);
            row.getCell(1).value = "收货地址:";
            sheet.mergeCells(currRow, 2, currRow, 7);
            row.getCell(2).value = order.deliveryAddress;
            addBorderToRow(row);

            // console.log(row);
            // console.log("row:" + currRow);
            // sheet.mergeCells(currRow, 2, currRow, 7);
            // const row_address = [];
            // row_address[1] = "收货地址";
            // row_address[2] = order.deliveryAddress;
            // sheet.addRow(row_address);
            //增加一行地址
            // sheet.addRow(["收货地址", order.deliveryAddress]);

            // var curr_row = sheet.getCell(currRow, 1);
            // sheet.mergeCells(curr_row, 2, curr_row, 7);
            //
            // currRow[1] = "收货地址";
            // currRow[2] = order.deliveryAddress;
            // sheet.addRow(currRow);
          }
          // 在添加完所有数据后，为整个工作表的所有单元格添加边框

          //代送----需要明细---需要第二个表单
          if (order.deliveryType == 2) {
            //表单2
            const sheet_2 = work.addWorksheet("分拣明细");
            sheet_2.columns = [
              { header: "序号", width: 10 },
              { header: "名称", key: "goodsName", width: 32 },
              { header: "规格", key: "spec", width: 22 },
              { header: "单位", key: "unit", width: 10 },

              { header: "单价", key: "price", width: 10 },

              { header: "数量", key: "purchaseCount", width: 10 },
              { header: "金额", key: "sum", width: 10 },
              { header: "部门名称", key: "mdName", width: 20 },
              { header: "送货地址", key: "deliveryAddress", width: 30 }
            ];
            let title_2 = order.supplierName + "分拣明细";
            let titleRow_2 = sheet_2.getRow(1);
            sheet_2.spliceRows(1, 0, [title_2]);
            titleRow_2.height = 30;
            titleRow_2.font = { size: 20, bold: true };
            let titleRow2_2 = sheet_2.getRow(2);
            titleRow2_2.font = { bold: true };

            // sheet_2.getCell("A1").alignment = {
            //   horizontal: "center",
            //   vertical: "middle"
            // };
            sheet_2.mergeCells(1, 1, 1, 9);

            const list_items = order.list_items;

            list_items.forEach((item, index) => {
              const row_title = [];
              row_title[1] = index + 1;
              row_title[2] = item.goodsName;
              row_title[3] = item.spec;
              row_title[4] = item.unit;
              row_title[5] = item.price;
              row_title[6] = item.purchaseCount;
              row_title[7] = item.sum;

              sheet_2.addRow(row_title);
              //分拣明细
              const list_item_sale = item.list_item_sale;
              list_item_sale.forEach((item, index) => {
                const row_item = [];
                row_item[2] = item.goodsName;
                row_item[3] = item.goodsSpec;
                row_item[4] = item.goodsUnit;
                // row_item[5] = item.price;
                row_item[6] = item.orderCount;
                // row_item[7] = item.itemSum;

                row_item[8] = item.mdName;
                row_item[9] = item.deliveryAddress;
                sheet_2.addRow(row_item);
              });
            });
            // 对第二个工作表也做同样处理
            addBorderToSheet(sheet_2);
          }
          const file_name = order.supplierName + ":" + order.createTime + "采购明细.xlsx";
          work.xlsx.writeBuffer().then(buffer => {
            let blob = new Blob([buffer], { type: "text/plain;charset=utf-8" });
            saveAs(blob, file_name);
          });
        }
      }
    })
    .finally(() => {
      loading.value = false;
    });
};
// 给工作表所有已使用的单元格添加细黑边框（按 rowCount/columnCount 显式遍历，确保合并单元格、addRows 生成的单元格都能命中）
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
const addBorderToRow = row => {
  const border = {
    top: { style: "thin", color: { argb: "FF000000" } },
    left: { style: "thin", color: { argb: "FF000000" } },
    bottom: { style: "thin", color: { argb: "FF000000" } },
    right: { style: "thin", color: { argb: "FF000000" } }
  } as const;
  const cellCount = row.cellCount;
  for (let c = 1; c <= cellCount; c++) {
    row.getCell(c).border = border;
  }
};
</script>

<template>
  <div>
    <PureTableBar title="采购订单" :columns="columns" @refresh="onSearch">
      <template #buttons>
        <div class="flex items-center">
          <el-form ref="ref_from" :model="form" inline style="margin-right: 8px">
            <el-form-item prop="purchaseType">
              <span style="font-size: 13px">单据状态:</span>
              <el-select v-model="form.purchaseType" size="small" style="width: 140px">
                <el-option label="全部" :value="1" />
                <el-option label="未执行" :value="5" />
                <el-option label="验收单" :value="6" />
              </el-select>
            </el-form-item>
            <el-form-item prop="payState">
              <span style="font-size: 13px">付款状态:</span>
              <el-select v-model="form.payState" size="small" style="width: 120px">
                <el-option label="全部" value="" />
                <el-option label="未付款" :value="0" />
                <el-option label="部分付款" :value="1" />
                <el-option label="已付款" :value="2" />
              </el-select>
            </el-form-item>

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
            <el-form-item>
              <el-button type="primary" size="small" plain @click="onSearch">搜索 </el-button>
              <el-button plain size="small" @click="resetForm(ref_from)"> 重置 </el-button>
              <el-button type="primary" plain size="small" @click="gotoPage2"> 手工单创建 </el-button>
              <el-button type="primary" plain size="small" @click="exportFiles"> 批量导出 </el-button>
              <el-button type="primary" plain size="small" @click="openRequestOrderDialog"> 选单创建 </el-button>
              <el-button type="primary" plain size="small" disabled @click="gotoPage3"> 下推采购入库单 </el-button>
              <el-button type="primary" plain size="small" @click="gotoPage4"> 下推采购验收单 </el-button>
              <!--              <el-dropdown style="margin-left: 32px">-->
              <!--                <el-button type="primary" plain size="small" @click="gotoPage2"> 手工单创建 </el-button>-->
              <!--                <el-button type="primary" plain size="small" @click="openRequestOrderDialog"> 选单创建 </el-button>-->
              <!--                <template #dropdown>-->
              <!--                  <el-dropdown-menu>-->
              <!--                    <el-dropdown-item @click="gotoPage2">空白单创建</el-dropdown-item>-->
              <!--                    <el-dropdown-item @click="openRequestOrderDialog">选单创建</el-dropdown-item>-->
              <!--                  </el-dropdown-menu>-->
              <!--                </template>-->
              <!--              </el-dropdown>-->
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
          :columns="dynamicColumns"
          :loading="loading"
          row-key="id"
          :header-cell-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }"
          :pagination="pagination"
          :paginationSmall="true"
          showSummary
          :summary-method="getSummaries"
          @selection-change="handleSelectionChange"
          @page-size-change="onSizeChange"
          @page-current-change="onCurrentChange">
          <template #payState="{ row }">
            <div>
              <span v-if="row.payState === 2" class="text-red-500">已付款</span>
              <span v-else-if="row.payState === 1" class="text-orange-500">部分付款</span>
              <span v-else>未付款</span>
            </div>
          </template>
          <template #operation="{ row }">
            <el-button type="primary" link size="small" @click="gotoPage(row)">查看 </el-button>
          </template>
          <template #deliveryType="{ row }">
            <div>
              <span v-if="row.deliveryType == 1" class="text-red-500 cursor-pointer" @click="openPeisongDialog(row)"
                >直送</span
              >
              <span v-else class="text-red-500 cursor-pointer" @click="openPeisongDialog(row)">代送</span>
            </div>
          </template>
        </pure-table>
      </template>
    </PureTableBar>

    <el-dialog v-model="dialog_peisong" title="配送方式" width="500" :draggable="true">
      <div>
        <el-radio-group v-model="deliverType">
          <el-radio :value="1">直送(配送到总部)</el-radio>
          <el-radio :value="2">代送(配送到客户)</el-radio>
        </el-radio-group>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialog_peisong = false">取消</el-button>
          <el-button type="primary" @click="changeDeliveryType"> 确定</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-form-item) {
  margin-bottom: 0;
}
</style>
