<script setup lang="ts">
import { onMounted, ref, h, onBeforeMount, onBeforeUnmount, nextTick } from "vue";
import { useHook } from "../hooks/saleoutlisthooks";
import { PureTableBar } from "@/components/RePureTableBar";
import { useDetail } from "@/utils/routerskip";
import PureTable from "@pureadmin/table";
import { message } from "@/utils/message";
import { http_get } from "@/api/system";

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
const ref_table = ref();
//标记位---自动取消勾选时会再次触发 selection-change,用它防止递归
let selecting_change = false;
const handleSelectionChange = val => {
  if (selecting_change) return;
  if (val.length > 1) {
    //一次只能选择一条销售出库单退货---自动取消早先勾选,只保留最后勾选的一条
    const last = val[val.length - 1];
    const list_cancel = val.filter(item => item.id !== last.id);
    selecting_change = true;
    const table = ref_table.value?.getTableRef?.();
    list_cancel.forEach(item => table?.toggleRowSelection?.(item, false));
    list_select.value = [last];
    nextTick(() => {
      selecting_change = false;
    });
    message("一次只能选择一条销售出库单", { type: "warning" });
    return;
  }
  list_select.value = val;
};

//退货---从销售出库单发起(一次只能一张出库单)
const gotoReturn = async () => {
  if (list_select.value.length != 1) {
    return message("请选择一张销售出库单(不支持批量退货)", { type: "warning" });
  }
  const order = list_select.value[0];
  //先校验该出库单是否还有可以退货的货品
  const res: any = await http_get("/saleReturn/checkReturnableByOut", { orderOutinvId: order.id }).catch(err => err);
  if (res?.code != 200) {
    return message(res?.msg || "校验可退数量失败", { type: "warning" });
  }
  if (!res.data) {
    return message("该销售出库单没有可以退货的货品", { type: "warning" });
  }
  toDetail(
    { orderoutinvId: order.id },
    "params",
    "SaleOutReturn",
    "/sale/salereturn/outcreate/:orderoutinvId",
    "销售出库退货"
  );
};

//退货单列表---只有一个退货单时直接跳转
const dialog_return_visible = ref(false);
const list_return_orders = ref<any[]>([]);
const gotoReturnDetail = row => {
  dialog_return_visible.value = false;
  toDetail({ returnId: row.id }, "params", "SaleReturnDetail", "/sale/salereturn/view/:returnId", "销售退货单");
};
const openReturnList = async row => {
  const res: any = await http_get("/saleReturn/listByOrderOutinvId", { orderOutinvId: row.id }).catch(err => err);
  if (res?.code != 200) {
    return message(res?.msg || "获取退货单失败", { type: "warning" });
  }
  const list = res.data || [];
  if (list.length == 0) {
    return message("该销售出库单暂无退货单", { type: "warning" });
  }
  if (list.length == 1) {
    return gotoReturnDetail(list[0]);
  }
  list_return_orders.value = list;
  dialog_return_visible.value = true;
};
//换货---从销售出库单发起(一次只能一张出库单)
const gotoExchange = async () => {
  if (list_select.value.length != 1) {
    return message("请选择一张销售出库单(不支持批量换货)", { type: "warning" });
  }
  const order = list_select.value[0];
  const res: any = await http_get("/saleExchange/checkExchangeable", { orderoutinvId: order.id }).catch(err => err);
  if (res?.code != 200) {
    return message(res?.msg || "校验可换货数据失败", { type: "warning" });
  }
  toDetail(
    { orderoutinvId: order.id },
    "params",
    "SaleOutExchange",
    "/sale/saleexchange/create/:orderoutinvId",
    "销售换货"
  );
};

//换货单列表---只有一个换货单时直接跳转,多个弹窗列出
const dialog_exchange_visible = ref(false);
const list_exchange_orders = ref<any[]>([]);
const gotoExchangeDetail = row => {
  dialog_exchange_visible.value = false;
  toDetail(
    { orderoutinvId: row.orderoutinvId, exchangeId: row.id },
    "query",
    "SaleExchangeDetail",
    "/sale/saleexchange/view",
    "销售换货信息"
  );
};
const openExchangeList = async row => {
  const res: any = await http_get("/saleExchange/listByOrderOutinvId", { orderoutinvId: row.id }).catch(err => err);
  if (res?.code != 200) {
    return message(res?.msg || "获取换货单失败", { type: "warning" });
  }
  const list = res.data || [];
  if (list.length == 0) {
    return message("该销售出库单暂无换货单", { type: "warning" });
  }
  if (list.length == 1) {
    return gotoExchangeDetail(list[0]);
  }
  list_exchange_orders.value = list;
  dialog_exchange_visible.value = true;
};
const getSummaries = param => {
  const { columns, data } = param;
  const sums = [];
  columns.forEach((column, index) => {
    if (index === 0) {
      sums[index] = h("span", { style: { color: "red" } }, "合计");
      return;
    }
    if (
      column.property === "count" ||
      column.property === "sum" ||
      column.property === "returnCount" ||
      column.property === "exchangeCount"
    ) {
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
              <el-button style="margin-left: 30px; width: 100px" type="primary" plain size="small" @click="gotoReturn()"
                >退货
              </el-button>
              <el-button
                style="margin-left: 30px; width: 100px"
                type="primary"
                plain
                size="small"
                @click="gotoExchange()"
                >换货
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
          <template #exchangeCount="{ row }">
            <span
              v-if="Number(row.exchangeCount) > 0"
              class="cursor-pointer select-none"
              style="color: var(--el-color-primary)"
              @click="openExchangeList(row)"
              >{{ row.exchangeCount }}</span
            >
            <span v-else>-</span>
          </template>
        </pure-table>
      </template>
    </PureTableBar>

    <!-- 退货单列表弹窗 -->
    <el-dialog v-model="dialog_return_visible" title="销售退货单" width="860" :draggable="true" style="padding: 20px">
      <div class="mb-2 text-[13px] text-[var(--el-text-color-secondary)]">
        该销售出库单共有 {{ list_return_orders.length }} 张退货单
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

    <!-- 换货单列表弹窗 -->
    <el-dialog v-model="dialog_exchange_visible" title="销售换货单" width="900" :draggable="true" style="padding: 20px">
      <div class="mb-2 text-[13px] text-[var(--el-text-color-secondary)]">
        该销售出库单共有 {{ list_exchange_orders.length }} 张换货单，点击查看可跳转换货信息
      </div>
      <el-table :data="list_exchange_orders" border size="small" max-height="420" row-key="id" empty-text="暂无换货单">
        <el-table-column type="index" label="序号" width="60" align="center" />
        <el-table-column prop="code" label="换货单号" min-width="200" show-overflow-tooltip />
        <el-table-column prop="createTime" label="换货时间" width="170" align="center" />
        <el-table-column prop="count" label="换货数量" width="100" align="center" />
        <el-table-column prop="sum" label="新货金额" width="110" align="center" />
        <el-table-column prop="oldSum" label="原货金额" width="110" align="center" />
        <el-table-column prop="reason" label="换货原因" min-width="180" show-overflow-tooltip />
        <el-table-column label="操作" width="80" align="center" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link size="small" @click="gotoExchangeDetail(row)">查看</el-button>
          </template>
        </el-table-column>
      </el-table>
      <template #footer>
        <div class="flex justify-center mt-2">
          <el-button @click="dialog_exchange_visible = false">关闭</el-button>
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
