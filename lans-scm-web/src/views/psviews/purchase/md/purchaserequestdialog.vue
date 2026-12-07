<script setup lang="ts">
import PureTable from "@pureadmin/table";
import { ref, onMounted, reactive } from "vue";
import { http_get_array } from "@/api/system";
import dayjs from "dayjs";

const columns: TableColumnList = [
  {
    type: "selection",
    width: 80,
    align: "center"
  },
  {
    label: "序号",
    type: "index",
    width: 80,
    align: "center"
  },
  {
    label: "采购项名称",
    prop: "fromProductName",
    showOverflowTooltip: true
  },
  {
    label: "采购单编号",
    prop: "code",
    showOverflowTooltip: true
  },
  {
    label: "创建时间",
    prop: "createTime",
    showOverflowTooltip: true
  },
  {
    label: "品种数",
    prop: "count"
  }
];
const props = defineProps(["itemIds", "showDetails"]);
const columns_items: TableColumnList = [
  {
    type: "selection",
    width: 30,
    selectable: row => {
      return !props.itemIds.includes(row.id);
      // return !props.itemIds.includes(row.id) && !row.orderId;
    },
    align: "left",
    fixed: "left"
  },
  {
    label: "序号",
    type: "index",
    width: 80,
    align: "center",
    fixed: "left"
  },
  {
    label: "供应商名称",
    prop: "supplierName"
  },
  {
    label: "货品名称",
    prop: "goodsName"
  },
  {
    label: "货品规格",
    prop: "spec"
  },
  {
    label: "货品单位",
    align: "left",
    prop: "unit"
  },
  {
    label: "采购数量",
    prop: "purchaseCount"
  },
  // {
  //   label: "采购价格",
  //   prop: "price"
  // },
  {
    label: "交货日期",
    prop: "plainTime"
  }
];

const start_date = dayjs().add(-1, "month").format("YYYY-MM-DD");
const end_date = dayjs().format("YYYY-MM-DD");
const form = reactive({
  // date: null
  date: [start_date, end_date] as [string, string]
});
const list_orders = ref([]);
const list_order_items = ref([]);
const loading = ref(false);
const jiliang = ref(false);
const ref_table1 = ref();
const ref_table2 = ref();
const list_select_items = ref([]);
const list_select_orders = ref([]);
onMounted(() => {
  onSearch();
});
const onSearch = async () => {
  loading.value = true;
  const { data } = await http_get_array("/orderPurchase/listRequest", {
    startTime: form.date ? form.date[0] : null,
    endTime: form.date ? form.date[1] : null
  });
  list_orders.value = data;
  list_order_items.value = [];
  list_orders.value.forEach(order => {
    list_order_items.value.push(...order.list_items);
  });
  loading.value = false;
};
const handlerSelectOrders = val => {
  if (jiliang.value) return;
  jiliang.value = true;
  try {
    list_select_orders.value = val;
    const list_select_orderIds = val.map(order => order.id);

    if (props.showDetails) {
      //显示明细
      const { toggleRowSelection } = ref_table2.value.getTableRef();
      list_order_items.value.forEach(item => {
        // if (!props.itemIds.includes(item.id) && !item.orderId) {
        if (!props.itemIds.includes(item.id)) {
          //前面不包含的并且没有转成采购订单的
          toggleRowSelection(item, list_select_orderIds.includes(item.orderId));
          // toggleRowSelection(item, list_select_orderIds.includes(item.pid));
        }
      });
      //更新list_item中选中的有哪些
      list_select_items.value = ref_table2.value.getTableRef().getSelectionRows();
    } else {
      //不显示明细
      list_select_items.value = list_order_items.value.filter(item => list_select_orderIds.includes(item.orderId));
    }
  } finally {
    jiliang.value = false;
  }
};
const handlerSelectItems = val => {
  if (jiliang.value) return;
  jiliang.value = true;
  try {
    // const list_select_orderIds = val.map(item => item.pid);
    const list_select_orderIds = val.map(item => item.orderId);
    const { toggleRowSelection } = ref_table1.value.getTableRef();
    list_select_items.value = val;
    list_orders.value.forEach(order => {
      if (list_select_orderIds.includes(order.id)) {
        toggleRowSelection(order, true);
      } else {
        toggleRowSelection(order, false);
      }
    });
  } finally {
    jiliang.value = false;
  }
};
// defineExpose({ list_data: list_select_items });
defineExpose({ list_data: list_select_orders });
</script>

<template>
  <div class="pb-8">
    <div class="containerfilter pb-2 text-[13px] flex items-center">
      <span>单据日期:</span>
      <el-date-picker
        v-model="form.date"
        style="width: 220px !important"
        value-format="YYYY-MM-DD"
        format="YYYY-MM-DD"
        type="daterange"
        range-separator="至"
        size="small" />

      <el-button type="primary" size="small" class="ml-8" @click="onSearch">查询</el-button>
    </div>
    <div class="mt-3">
      <div>
        <span>采购申请单表头</span>
      </div>
      <pure-table
        ref="ref_table1"
        :border="true"
        adaptive
        size="small"
        style="height: 30vh"
        :data="list_orders"
        :columns="columns"
        align-whole="center"
        :loading="loading"
        row-key="id"
        :header-cell-style="{
          background: 'var(--el-table-row-hover-bg-color)',
          color: 'var(--el-text-color-primary)'
        }"
        @selection-change="handlerSelectOrders" />
    </div>
    <div v-if="props.showDetails" class="mt-3">
      <div>
        <span>采购申请单明细</span>
      </div>
      <pure-table
        ref="ref_table2"
        :border="true"
        style="height: 30vh"
        :data="list_order_items"
        :columns="columns_items"
        showOverflowTooltip
        :loading="loading"
        row-key="id"
        size="small"
        :header-cell-style="{
          background: 'var(--el-table-row-hover-bg-color)',
          color: 'var(--el-text-color-primary)'
        }"
        @selection-change="handlerSelectItems" />
    </div>
  </div>
</template>

<style scoped lang="scss">
.containerfilter {
  box-shadow: 0 4px 6px rgba(0, 0, 0, 0.1);
}
:deep(.el-input__wrapper) {
  flex-grow: 0;
}
</style>
