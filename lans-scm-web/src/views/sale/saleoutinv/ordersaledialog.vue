<script setup lang="ts">
import { nextTick, onMounted, reactive, ref } from "vue";
import PureTable from "@pureadmin/table";
import { http_get_array } from "@/api/system";
import { OrderExecuteState } from "@/utils/Common";

const form = reactive({
  date: null
});
const columns: TableColumnList = [
  {
    label: "序号",
    type: "index",
    width: 80,
    align: "center"
  },
  {
    type: "selection",
    width: 30,
    align: "left"
  },
  {
    label: "订单编号",
    prop: "code"
  },
  {
    label: "客户名称",
    align: "left",
    prop: "customerName"
  },
  {
    label: "订单时间",
    prop: "createTime",
    showOverflowTooltip: true
  },
  {
    label: "执行进度",
    slot: "executeState"
  },
  // {
  //   label: "接单方",
  //   prop: "saleToDeptName",
  //   showOverflowTooltip: true
  // },
  {
    label: "订单金额",
    prop: "sum"
  },
  {
    label: "品种数",
    prop: "count"
  }
];
const props = defineProps(["itemIds", "showDetails"]); //showDetails:默认false
const columns_items: TableColumnList = [
  {
    label: "序号",
    type: "index",
    width: 80,
    align: "center"
  },
  {
    type: "selection",
    width: 30,
    align: "left",
    selectable: row => {
      return !props.itemIds.includes(row.id) && row.outInvTotalCount != row.orderCount;
    }
  },
  {
    label: "仓库",
    prop: "inventoryName"
  },
  {
    label: "存货名称",
    align: "left",
    prop: "goodsName"
  },
  {
    label: "存货规格",
    prop: "goodsSpec"
  },

  {
    label: "销售单位",
    prop: "goodsUnit"
  },
  {
    label: "数量",
    prop: "orderCount"
  },
  {
    label: "累计出库数量",
    prop: "outInvTotalCount"
  },
  {
    label: "可执行数量",
    prop: "invOutCount"
  },
  {
    label: "交货日期",
    prop: "deliveryDate"
  }
];
const list_orders = ref([]);
// const list_order_items = ref([]);
const loading = ref(false);
onMounted(() => {
  onSearch();
});
const onSearch = async () => {
  loading.value = true;
  const { data } = await http_get_array("/sale/listoutorder", {
    startTime: form.date ? form.date[0] : null,
    endTime: form.date ? form.date[1] : null
  });
  list_orders.value = data;
  // list_order_items.value = [];
  // list_orders.value.forEach(order => {
  //   list_order_items.value.push(...order.list_items);
  // });

  loading.value = false;
};
// const jiliang = ref(false);
// const handlerSelectItems = val => {
//   if (jiliang.value) return;
//   jiliang.value = true;
//
//   try {
//     const list_select_orderIds = val.map(item => item.orderId);
//     const { toggleRowSelection } = ref_table1.value.getTableRef();
//     list_select_items.value = val;
//     list_orders.value.forEach(order => {
//       if (list_select_orderIds.includes(order.id)) {
//         toggleRowSelection(order, true);
//       } else {
//         toggleRowSelection(order, false);
//       }
//     });
//   } finally {
//     jiliang.value = false;
//   }
// };
const ref_table1 = ref();
const ref_table2 = ref();
const list_select_items = ref([]);
const list_select_orderIds = ref([]);
const handlerSelectOrders = val => {
  // if (jiliang.value) return;
  // jiliang.value = true;
  try {
    // const list_select_orderIds = val.map(order => order.id);
    list_select_orderIds.value = val.map(order => order.id);
    // if (props.showDetails) {
    //   //显示明细
    //   const { toggleRowSelection } = ref_table2.value.getTableRef();
    //   list_order_items.value.forEach(item => {
    //     if (!props.itemIds.includes(item.id) && item.orderCount != item.outInvTotalCount) {
    //       toggleRowSelection(item, list_select_orderIds.includes(item.orderId));
    //     }
    //   });
    //   //更新list_item中选中的有哪些
    //   list_select_items.value = ref_table2.value.getTableRef().getSelectionRows();
    // } else {
    //   //不显示明细
    //   list_select_items.value = list_order_items.value.filter(item => list_select_orderIds.includes(item.orderId));
    // }
  } finally {
    // jiliang.value = false;
  }
};
// defineExpose({ list_data: list_select_items });
defineExpose({ list_data: list_select_orderIds });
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
        <span>销售订单表头</span>
      </div>
      <pure-table
        ref="ref_table1"
        :border="true"
        style="height: 30vh"
        :data="list_orders"
        :columns="columns"
        showOverflowTooltip
        :loading="loading"
        row-key="id"
        size="small"
        :header-cell-style="{
          background: 'var(--el-table-row-hover-bg-color)',
          color: 'var(--el-text-color-primary)'
        }"
        @selection-change="handlerSelectOrders">
        <template #executeState="{ row }">
          <el-button v-if="row.executeState == OrderExecuteState.NOT" plain link size="small" type="primary"
            >未执行</el-button
          >
          <el-button v-else-if="row.executeState == OrderExecuteState.executing" plain link size="small" type="primary"
            >执行中</el-button
          >
          <el-button v-else-if="row.executeState == OrderExecuteState.executed" plain link size="small" type="primary"
            >已完成</el-button
          >
        </template>
      </pure-table>
    </div>

    <!--    <div v-if="props.showDetails" class="mt-3">-->
    <!--      <div>-->
    <!--        <span>销售订单明细</span>-->
    <!--      </div>-->
    <!--      <pure-table-->
    <!--        ref="ref_table2"-->
    <!--        :border="true"-->
    <!--        style="height: 30vh"-->
    <!--        :data="list_order_items"-->
    <!--        :columns="columns_items"-->
    <!--        showOverflowTooltip-->
    <!--        :loading="loading"-->
    <!--        row-key="saleItemId"-->
    <!--        size="small"-->
    <!--        :header-cell-style="{-->
    <!--          background: 'var(&#45;&#45;el-table-row-hover-bg-color)',-->
    <!--          color: 'var(&#45;&#45;el-text-color-primary)'-->
    <!--        }"-->
    <!--        @selection-change="handlerSelectItems" />-->
    <!--    </div>-->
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
