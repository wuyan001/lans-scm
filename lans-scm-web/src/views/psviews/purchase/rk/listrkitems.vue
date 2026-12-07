<script setup lang="ts">
import { useDetail } from "@/utils/routerskip";
import { onMounted, ref } from "vue";
import { PureTableBar } from "@/components/RePureTableBar";
import { http_get } from "@/api/system";

defineOptions({
  name: "PurchaseRkDetails"
});
const { getParameter, initToDetail } = useDetail();
const orderId = getParameter.orderId;
initToDetail("params");

const columns: TableColumnList = [
  {
    label: "序号",
    type: "index",
    width: 80,
    align: "center",
    fixed: "left"
  },
  {
    label: "仓库名称",
    prop: "inventoryName",
    slot: "inventory",
    width: 200
  },
  {
    label: "货品名称",
    prop: "goodsName",
    width: 200
  },
  {
    label: "货品规格",
    prop: "spec",
    width: 100
  },
  {
    label: "货品单位",
    align: "left",
    width: 100,

    prop: "unit"
  },
  {
    label: "采购数量",
    prop: "purchaseCount",
    width: 90
  },
  {
    label: "采购价格",
    prop: "price",
    width: 90
  },
  // {
  //   label: "采购金额",
  //   prop: "sum",
  //   width: 90
  // },
  {
    label: "验收数量",
    prop: "ysCount",
    width: 90
  },
  {
    label: "验收金额",
    prop: "ysSum",
    width: 90
  },
  {
    label: "供应商名称",
    prop: "supplierName",
    width: 240
  }
];
const loading = ref(false);
const order = ref<any>({});
onMounted(() => {
  onSearch();
});
const onSearch = () => {
  loading.value = true;
  http_get("/orderPurchaseRk/getWithItemsById", { id: orderId })
    .then(res => {
      if (res.code == 200) {
        order.value = res.data;
      }
    })
    .finally(() => {
      loading.value = false;
    });
};
</script>

<template>
  <div>
    <div class="grid grid-cols-4 text-[13px] bg-white p-4 gap-y-2">
      <div>单据编码:{{ order.code }}</div>
      <div>供应商名称:{{ order.supplierName }}</div>
      <div>联系人:{{ order.linkman }}</div>
      <div>订单数量:{{ order.list_items?.length }}</div>
      <div>制单日期:{{ order.createTime }}</div>
      <div>联系电话:{{ order.linkmanmobile }}</div>
      <div>
        订单金额：
        <span class="text-red-500">{{ order.sum }}</span>
        <span> 元</span>
      </div>
    </div>

    <div class="bg-gray-100 h-[1px]" />

    <PureTableBar :columns="columns" :title="order.ps" @refresh="onSearch">
      <template v-slot="{ dynamicColumns }">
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
          :data="order.list_items"
          :header-row-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }" />
      </template>
    </PureTableBar>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-table th.el-table__cell) {
  background-color: transparent;
}
</style>
