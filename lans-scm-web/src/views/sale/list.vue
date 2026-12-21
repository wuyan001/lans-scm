<script setup lang="ts">
import { onMounted, ref, h, onBeforeUnmount, onBeforeMount } from "vue";
import { useHook } from "./hooks/salelisthooks";
import { PureTableBar } from "@/components/RePureTableBar";
import { useDetail } from "@/utils/routerskip";
import PureTable from "@pureadmin/table";
import { message } from "@/utils/message";
import { ElMessageBox } from "element-plus";
import dayjs from "dayjs";
import { saveAs } from "file-saver";
import { http_get_array, getList, http_post, http_get } from "@/api/system";
import { CustomerAttr, list_order_sources, list_sale_types, OrderExecuteState } from "@/utils/Common";
import ExcelJS from "exceljs";

defineOptions({
  name: "SaleOrderList"
});
const { list_data, loading, columns, onSearch, pagination, form } = useHook();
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
  toDetail({ ordersaleId: row.id }, "params", "SaleOrderDetails", "/sale/saledetail/:ordersaleId", "销售订单");
};
const gotoPage2 = () => {
  if (list_select.value.length == 0) {
    return message("请选择一条数据", { type: "warning" });
  }
  const list_select_orderIds = list_select.value.map(order => order.id).join(",");
  toDetail(
    { saleorderIds: list_select_orderIds },
    "params",
    "SaleMergeOrders",
    "/sale/salemerge/mergelist/:saleorderIds",
    "销售合并订单"
  );
};
const list_select = ref([]);
const handleSelectionChange = val => {
  list_select.value = val;
};

// 客户区域数据
const list_area_property = ref([]);
const loadAreaProperty = async () => {
  const { data } = await getList("/customerAre/list");
  list_area_property.value = data || [];
};

onMounted(() => {
  loadAreaProperty();
});
// 客户属性选项
const customerAttrOptions = [
  { label: "终端客户", value: CustomerAttr.ZHOGNDUAN },
  { label: "渠道客户", value: CustomerAttr.QUDAO },
  { label: "合作伙伴", value: CustomerAttr.HEZUO }
];
const gotoPage3 = () => {
  toDetail({}, "params", "CreateSale", "/sale/createsale", "创建销售订单");
};
const gotoPage4 = () => {
  if (list_select.value.length == 0) {
    return message("请选择一条数据", { type: "warning" });
  }
  const list_mrp = list_select.value.filter(item => item.saleMrpId);
  if (list_mrp.length > 0) {
    return message(list_mrp[0].customerName + ":" + list_mrp[0].code + "已执行MRP,不可再次执行", {
      type: "warning"
    });
  }
  //已完成出库的不要选择
  const list_is_all_chuku = list_select.value.filter(item => item.allToChuku);
  if (list_is_all_chuku.length > 0) {
    return message(list_is_all_chuku[0].code + "已出库,不可再次出库", {
      type: "warning"
    });
  }
  // if (list_select.value.length > 1) {
  //   return message("只能选择一条数据", { type: "warning" });
  // }
  //需要获取采购申请单的详单--合起来的就行
  const list_order_sale_ids = list_select.value.map(item => item.id).join(",");

  //存起来
  // sessionStorage.setItem("list_select_items_1", JSON.stringify(list_order_sale_ids));
  sessionStorage.setItem("list_select_sale_ids", list_order_sale_ids);
  //然后跳转页面
  //进行页面跳转
  toDetail(
    { orderId: -1 },
    "params",
    "CreateMrp",
    // "/sale/saleoutinv/outitem/:orderId",
    "/sale/mrp/createMrp/:orderId",
    "创建mrp"
  );
};

const gotoPage6 = () => {
  if (list_select.value.length == 0) {
    return message("请选择一条数据", { type: "warning" });
  }

  //已完成出库的不要选择
  const list_is_all_chuku = list_select.value.filter(item => item.allToChuku);
  if (list_is_all_chuku.length > 0) {
    return message(list_is_all_chuku[0].code + "已出库,不可再次出库", {
      type: "warning"
    });
  }
  //需要获取采购申请单的详单--合起来的就行
  const orderIds = list_select.value.map(item => item.id).join(",");

  toDetail({ orderIds: orderIds }, "params", "SaleOutDetail", "/sale/saleoutinv/outitem/:orderIds", "创建销售出库单");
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

const gotoPage5 = row => {
  if (row.saleMrpId) {
    toDetail({ mrpId: row.saleMrpId }, "params", "ShowMrp", "/sale/mrp/showMrp/:mrpId", "查看mrp");
  }
};

//退货---只能一张单据,不允许批量
const gotoReturn = async () => {
  if (list_select.value.length != 1) {
    return message("请选择一张销售订单(不支持批量退货)", { type: "warning" });
  }
  const order = list_select.value[0];
  //必须是已完成出库的销售订单才允许退货---退货时库存才需要增加并写流水
  if (!order.allToChuku && order.executeState != OrderExecuteState.executed) {
    return message("该销售订单尚未完成出库,不能退货", { type: "warning" });
  }
  //先校验该订单是否还有可以退货的货品
  const res: any = await http_get("/saleReturn/checkReturnable", { orderSaleId: order.id }).catch(err => err);
  if (res?.code != 200) {
    return message(res?.msg || "校验可退数量失败", { type: "warning" });
  }
  if (!res.data) {
    return message("该销售订单没有可以退货的货品", { type: "warning" });
  }
  toDetail({ ordersaleId: order.id }, "params", "SaleOrderReturn", "/sale/salereturn/create/:ordersaleId", "销售退货");
};

//退货单列表---只有一个退货单时直接跳转
const dialog_return_visible = ref(false);
const list_return_orders = ref<any[]>([]);
const gotoReturnDetail = row => {
  dialog_return_visible.value = false;
  toDetail({ returnId: row.id }, "params", "SaleReturnDetail", "/sale/salereturn/view/:returnId", "销售退货单");
};
const openReturnList = async row => {
  const { data } = await http_get("/saleReturn/listByOrderSaleId", { orderSaleId: row.id });
  const list = data || [];
  if (list.length == 0) {
    return message("该销售订单暂无退货单", { type: "warning" });
  }
  if (list.length == 1) {
    return gotoReturnDetail(list[0]);
  }
  list_return_orders.value = list;
  dialog_return_visible.value = true;
};
//导出明细选择弹窗
const dialog_export_visible = ref(false);
const ref_detail_table = ref();
const list_detail = ref<any[]>([]);
const list_detail_select = ref<any[]>([]);
const handleDetailSelectionChange = val => {
  list_detail_select.value = val;
};
//弹窗打开后默认全选
const onExportDialogOpened = () => {
  ref_detail_table.value?.toggleAllSelection();
};
const onSureExportDialog = () => {
  if (list_detail_select.value.length == 0) {
    return message("请至少选择一条明细", { type: "warning" });
  }
  //按查询结果的原顺序导出
  const select_set = new Set(list_detail_select.value);
  const list_export = list_detail.value.filter(item => select_set.has(item));
  dialog_export_visible.value = false;
  exportFiles(list_export);
};

const exportOrders = async () => {
  if (list_select.value.length == 0) {
    return message("请选择一条数据", { type: "warning" });
  }
  loading.value = true;
  let list_select_order_ids = list_select.value.map(item => item.id).join(",");
  try {
    //依据此ids进行查询
    const { data } = await http_get_array("/sale/getByIds", { orderIds: list_select_order_ids });
    if (!data || data.length == 0) {
      return message("未查询到可导出的明细", { type: "warning" });
    }
    list_detail.value = data;
    list_detail_select.value = [];
    dialog_export_visible.value = true;
  } finally {
    loading.value = false;
  }
};

const exportFiles = (list_items: any[]) => {
  message("开始导出excel....", { type: "warning" });
  const work = new ExcelJS.Workbook();
  const sheet = work.addWorksheet("销售详单");
  sheet.columns = [
    { header: "序号", width: 10, style: { alignment: { horizontal: "center" } } },
    { header: "客户", key: "customerName", width: 32 },
    { header: "日期", key: "createTimeStr", width: 24 },
    { header: "名称", key: "goodsName", width: 32 },
    { header: "规格", key: "goodsSpec", width: 32 },
    { header: "单位", key: "goodsUnit", width: 18 },
    { header: "单价", key: "price", width: 18, style: { alignment: { horizontal: "center" } } },
    { header: "数量", key: "orderCount", width: 18, style: { alignment: { horizontal: "center" } } },
    { header: "金额", key: "itemSum", width: 18, style: { alignment: { horizontal: "center" } } },
    { header: "联系人", key: "linkman", width: 18 },
    { header: "电话", key: "mobile", width: 18 },
    { header: "地址", key: "address", width: 64 }
  ];
  sheet.addRows(list_items);

  //合计---合计数量---合计金额
  var total_count = 0;
  var total_money = 0;

  for (let item of list_items) {
    total_count = total_count + item.orderCount;
    total_money = total_money + item.itemSum;
  }

  sheet.eachRow((row, rowNumber) => {
    //序号
    if (rowNumber >= 2) {
      row.getCell(1).value = rowNumber - 1;
      row.getCell(1).alignment = { horizontal: "center", vertical: "middle" };
      // row.getCell(6).alignment = { horizontal: "center", vertical: "middle" };
      // row.getCell(7).alignment = { horizontal: "center", vertical: "middle" };
      // row.getCell(8).alignment = { horizontal: "center", vertical: "middle" };
      // row.getCell(9).alignment = { horizontal: "center", vertical: "middle" };
    }
  });

  //增加一行---合计
  const rowValues = [];
  rowValues[1] = "合计";
  rowValues[8] = total_count.toFixed(2);
  rowValues[9] = total_money.toFixed(2);
  sheet.addRow(rowValues);

  let currTime = dayjs().format("YYYY-MM-DD HH:mm:ss");
  const file_name = "销售明细" + currTime + ".xlsx";
  work.xlsx.writeBuffer().then(buffer => {
    let blob = new Blob([buffer], { type: "text/plain;charset=utf-8" });
    saveAs(blob, file_name);
  });
  loading.value = false;
};
const deleteOrder = row => {
  if (row.mdId) {
    return message("此单据为门店订单,联系店管理员进行删除", { type: "warning" });
  }
  if (row.executeState != OrderExecuteState.NOT) {
    return message("请勿删除正在执行的任务", { type: "warning" });
  }
  //1.如果做了mrp运算,或者部分出库了,就不可以删除了
  ElMessageBox.confirm("确认将删除该数据, 是否继续?", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning"
  }).then(() => {
    http_get("/sale/deleteById", { orderId: row.id }).then(res => {
      if (res.code == 200) {
        message("删除成功", { type: "success" });
        onSearch();
      }
    });
  });
};
</script>

<template>
  <div>
    <PureTableBar title="销售订单列表" :columns="columns" @refresh="onSearch">
      <template #buttons>
        <div class="flex items-center">
          <el-form ref="ref_from" :model="form" inline style="margin-right: 8px" @submit.prevent="onSearch">
            <el-form-item prop="custName">
              <span style="font-size: 13px; width: 60px">客户:</span>
              <el-input v-model="form.custName" style="width: 160px" size="small" class="inline-block" clearable />
            </el-form-item>
            <el-form-item prop="settleCustName">
              <span style="font-size: 13px; width: 60px">结算客户:</span>
              <el-input
                v-model="form.settleCustName"
                style="width: 160px"
                size="small"
                class="inline-block"
                clearable />
            </el-form-item>
            <el-form-item prop="custTypeName">
              <span style="font-size: 13px; width: 60px">客户类别:</span>
              <el-input v-model="form.custTypeName" style="width: 160px" size="small" class="inline-block" clearable />
            </el-form-item>
            <el-form-item prop="linkman">
              <span style="font-size: 13px; width: 60px">联系人:</span>
              <el-input v-model="form.linkman" style="width: 160px" size="small" class="inline-block" clearable />
            </el-form-item>
            <el-form-item prop="custAreId">
              <span style="font-size: 13px; width: 60px">客户区域:</span>
              <el-select v-model="form.custAreId" style="width: 160px" size="small" clearable placeholder="请选择">
                <el-option v-for="item in list_area_property" :key="item.id" :label="item.name" :value="item.id" />
              </el-select>
            </el-form-item>
            <el-form-item prop="custAttr">
              <span style="font-size: 13px; width: 60px">客户属性:</span>
              <el-select v-model="form.custAttr" style="width: 160px" size="small" clearable placeholder="请选择">
                <el-option
                  v-for="item in customerAttrOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value" />
              </el-select>
            </el-form-item>
            <el-form-item prop="orderSource">
              <span style="width: 60px; font-size: 13px">订单来源:</span>
              <el-select v-model="form.orderSource" style="width: 160px" size="small" clearable placeholder="请选择">
                <el-option
                  v-for="item in list_order_sources"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value" />
              </el-select>
            </el-form-item>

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
            <el-form-item>
              <el-button type="primary" native-type="submit" size="small" plain>搜索 </el-button>
              <el-button type="primary" size="small" plain @click="gotoPage2">合并查看 </el-button>
              <el-button plain size="small" @click="resetForm(ref_from)"> 重置 </el-button>
              <el-button type="primary" style="margin-left: 32px" size="small" @click="gotoPage3()">
                单据创建
              </el-button>
              <el-button type="primary" plain size="small" @click="gotoPage4()"> MRP运算 </el-button>
              <el-button type="primary" plain size="small" @click="gotoPage6()"> 生成出库单 </el-button>
              <!--              <el-button type="primary" plain size="small" @click="gotoReturn()"> 退货 </el-button>-->
              <el-button type="primary" style="margin-left: 32px" plain size="small" @click="exportOrders()">
                导出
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
            <el-button type="primary" link size="small" @click="deleteOrder(row)">删除 </el-button>
          </template>

          <template #saleMrpCode="{ row }">
            <span class="cursor-pointer select-none" @click="gotoPage5(row)">{{ row.saleMrpCode }}</span>
          </template>

          <template #returnCount="{ row }">
            <span
              v-if="Number(row.returnCount) > 0"
              class="cursor-pointer select-none"
              style="color: var(--el-color-primary)"
              @click="openReturnList(row)"
              >{{ row.returnCount }}</span
            >
            <span v-else>-</span>
          </template>
        </pure-table>
      </template>
    </PureTableBar>

    <!-- 退货单列表弹窗 -->
    <el-dialog v-model="dialog_return_visible" title="销售退货单" width="860" :draggable="true" style="padding: 20px">
      <div class="mb-2 text-[13px] text-[var(--el-text-color-secondary)]">
        该销售订单共有 {{ list_return_orders.length }} 张退货单
      </div>
      <el-table :data="list_return_orders" border size="small" max-height="420" row-key="id" empty-text="暂无退货单">
        <el-table-column type="index" label="序号" width="60" align="center" />
        <el-table-column prop="code" label="退货单号" min-width="200" show-overflow-tooltip />
        <el-table-column prop="createTime" label="退货日期" width="170" align="center" />
        <el-table-column prop="inventoryName" label="入库仓库" min-width="150" show-overflow-tooltip />
        <el-table-column prop="count" label="退货数量" width="100" align="center" />
        <el-table-column prop="sum" label="退货金额" width="110" align="center" />
        <el-table-column prop="reason" label="退货原因" min-width="180" show-overflow-tooltip />
        <el-table-column label="操作" width="80" align="center" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link size="small" @click="gotoReturnDetail(row)">查看</el-button>
          </template>
        </el-table-column>
      </el-table>
      <template #footer>
        <div class="flex justify-center mt-2">
          <el-button @click="dialog_return_visible = false">关闭</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 导出明细选择弹窗 -->
    <el-dialog
      v-model="dialog_export_visible"
      title="销售明细导出"
      width="900"
      :draggable="true"
      style="padding: 20px"
      @opened="onExportDialogOpened">
      <div class="mb-2 text-[13px] text-[var(--el-text-color-secondary)]">
        共 {{ list_detail.length }} 条明细，已选择 {{ list_detail_select.length }} 条
      </div>
      <el-table
        ref="ref_detail_table"
        :data="list_detail"
        border
        size="small"
        max-height="420"
        row-key="id"
        @selection-change="handleDetailSelectionChange">
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column type="index" label="序号" width="70" align="center" />
        <el-table-column property="goodsName" label="名称" min-width="240" show-overflow-tooltip />
        <el-table-column property="orderCount" label="数量" width="140" align="center" />
      </el-table>
      <template #footer>
        <div class="flex justify-center mt-2">
          <el-button @click="dialog_export_visible = false">取消</el-button>
          <el-button type="primary" @click="onSureExportDialog"> 导出 </el-button>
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
