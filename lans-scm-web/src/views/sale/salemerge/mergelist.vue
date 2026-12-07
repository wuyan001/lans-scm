<script setup lang="ts">
import { PureTableBar } from "@/components/RePureTableBar";
import { useDetail } from "@/utils/routerskip";
import { computed, h, onMounted, ref } from "vue";
import { http_get_array } from "@/api/system";
import PureTable from "@pureadmin/table";

defineOptions({
  name: "SaleMergeOrders"
});
const { getParameter, initToDetail, toDetail } = useDetail();
const saleorderIds = getParameter.saleorderIds;
initToDetail("params");
const columns: TableColumnList = [
  {
    type: "index",
    label: "序号"
  },
  {
    label: "货品名称",
    prop: "goodsName",
    align: "left",
    width: 200
  },

  {
    label: "规格",
    width: 120,
    prop: "goodsSpec"
  },

  {
    label: "单位",
    width: 120,
    prop: "goodsUnit"
  },
  {
    label: "价格",
    width: 120,
    prop: "price"
  },
  {
    label: "数量",
    prop: "orderCount",
    sortable: true,
    width: 120
  },
  {
    label: "金额",
    prop: "itemSum",
    sortable: true,
    width: 120
  },
  {
    label: "出库数量",
    prop: "outInvTotalCount",
    sortable: true,
    width: 120
  },
  {
    label: "客户数量",
    prop: "customerCount",
    width: 120
  },

  {
    label: "操作",
    width: 120,
    slot: "operation"
  }
];
const loading = ref(false);
const list_data = ref([]);
const goodsName_internal = ref();

const filterTableData = computed(() =>
  list_data.value.filter(item => !goodsName_internal.value || item.goodsName.includes(goodsName_internal.value))
);
onMounted(() => {
  onSearch();
});
const onSearch = async () => {
  loading.value = true;
  const { data } = await http_get_array("/sale/getMergeOrderItems", { orderSaleIds: saleorderIds });
  list_data.value = data;
  loading.value = false;
};
//使用弹窗
const gotPage = row => {
  // toDetail(
  //   { goodsId: row.goodsId, plainTime: plainTime.value },
  //   "params",
  //   "TabCollectDetail",
  //   "/psviews/salemerge/tabcollectdetail/:goodsId/:plainTime/",
  //   "单据"
  // );
};
const dialogTableVisible = ref(false);
const list_customer_data = ref([]);
const select_goods = ref<any>({});
const showDialog = async row => {
  select_goods.value = row;
  dialogTableVisible.value = true;
  //并且加载数据
  loading_customer_data.value = true;
  const { data } = await http_get_array("/sale/getMergeCustomerItems", {
    orderSaleIds: saleorderIds,
    goodsId: row.goodsId
  });
  list_customer_data.value = data;
  loading_customer_data.value = false;
};
const loading_customer_data = ref(false);

const getSummaries = param => {
  const { columns, data } = param;
  const sums = [];
  columns.forEach((column, index) => {
    if (index === 0) {
      sums[index] = h("span", { style: { color: "red" } }, "合计");
      return;
    }
    if (column.property === "orderCount" || column.property === "itemSum" || column.property === "outInvTotalCount") {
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
    <PureTableBar :columns="columns" title="" @refresh="onSearch">
      <template #buttons>
        <div class="flex items-center">
          <el-input
            v-model="goodsName_internal"
            size="small"
            placeholder="内部搜索"
            class="float-right"
            style="width: 200px; margin-left: 40px"
            clearable />
        </div>
      </template>
      <template v-slot="{ size, dynamicColumns }">
        <pure-table
          ref="tableRef"
          :border="true"
          adaptive
          :columns="dynamicColumns"
          showOverflowTooltip
          align-whole="center"
          :loading="loading"
          row-key="id"
          size="small"
          showSummary
          :summary-method="getSummaries"
          :data="filterTableData"
          :header-row-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }">
          <template #operation="{ row }">
            <span class="cursor-pointer" @click="showDialog(row)">详情</span>
          </template>
        </pure-table>
      </template>
    </PureTableBar>

    <el-dialog
      v-model="dialogTableVisible"
      v-loading="loading_customer_data"
      :title="select_goods.goodsName"
      width="800">
      <el-table :data="list_customer_data">
        <el-table-column type="index" />
        <el-table-column property="customerName" label="客户名称" width="220" show-overflow-tooltip />
        <el-table-column property="orderCount" label="数量" width="200" align="center" />
        <el-table-column property="outInvTotalCount" label="累计出库数量" width="200" align="center" />
      </el-table>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss"></style>
