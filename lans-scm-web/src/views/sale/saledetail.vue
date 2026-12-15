<script setup lang="ts">
import { PureTableBar } from "@/components/RePureTableBar";
import { onMounted, ref } from "vue";
import { http_get } from "@/api/system";
import { useDetail } from "@/utils/routerskip";
import { useRenderIcon } from "@/components/ReIcon/src/hooks";
import Plus from "@iconify-icons/ep/plus";
import { getSaleType, SaleTypes } from "@/utils/Common";
import { message } from "@/utils/message";

defineOptions({
  name: "SaleOrderDetails"
});
const { getParameter, initToDetail } = useDetail();
const ordersaleId = getParameter.ordersaleId;
initToDetail("params");
const order = ref<any>({});
const loading = ref(false);
onMounted(() => {
  onSearch();
});
const list_data = ref([]);
const list_data2 = ref([]);
const onSearch = () => {
  loading.value = true;
  http_get("/sale/getWithItemsById", { id: ordersaleId }).then(res => {
    if (res.code == 200) {
      order.value = res.data;
      let list_items_all = res.data.list_items;
      //获取销售品和赠品
      list_data.value = list_items_all.filter(item => item.saleType != SaleTypes.ATTACH);
      //获取配件
      list_data2.value = list_items_all.filter(item => item.saleType == SaleTypes.ATTACH);
    }
    loading.value = false;
  });
};
const columns: TableColumnList = [
  {
    label: "序号",
    type: "index",
    width: 80,
    align: "center"
  },
  {
    label: "货品名称",
    prop: "goodsName",
    width: 240
  },

  {
    label: "规格",
    width: 120,
    prop: "goodsSpec"
  },
  {
    label: "销售属性",
    width: 120,
    formatter: row => getSaleType(row.saleType)
  },
  {
    label: "订货单位",
    width: 100,
    prop: "goodsUnit"
  },
  {
    label: "采购状态",
    width: 100,
    prop: "purchaseState"
  },
  {
    label: "生产状态",
    width: 100,
    prop: "processState"
  },
  {
    label: "序列号",
    slot: "serialcode",
    width: 90
  },
  {
    label: "单价",
    width: 100,
    prop: "price"
  },
  {
    label: "销售数量",
    width: 100,
    prop: "orderCount"
  },
  // {
  //   label: "已下单采购数量",
  //   width: 120,
  //   prop: "purchaseCount"
  // },
  // {
  //   label: "已下单生产数量",
  //   width: 120,
  //   prop: "placeOrderCount"
  // },
  {
    label: "累计出库数量",
    width: 120,
    prop: "outInvTotalCount"
  },
  {
    label: "退货数量",
    width: 110,
    prop: "returnCount"
  },
  {
    label: "金额",
    width: 100,
    prop: "itemSum"
  }
  // {
  //   label: "操作",
  //   width: 120,
  //   slot: "operation"
  // }
];

const columns2: TableColumnList = [
  {
    label: "序号",
    type: "index",
    width: 80,
    align: "center"
  },
  {
    label: "货品名称",
    prop: "goodsName",
    width: 240
  },

  {
    label: "规格",
    width: 100,
    prop: "goodsSpec"
  },
  {
    label: "订货单位",
    width: 100,
    prop: "goodsUnit"
  },
  {
    label: "采购状态",
    width: 120,
    prop: "purchaseState"
  },
  {
    label: "生产状态",
    width: 120,
    prop: "processState"
  },
  {
    label: "单价",
    width: 100,
    prop: "price"
  },
  {
    label: "销售数量",
    width: 100,
    prop: "orderCount"
  },
  // {
  //   label: "已下单采购数量",
  //   width: 120,
  //   prop: "purchaseCount"
  // },
  // {
  //   label: "已下单生产数量",
  //   width: 120,
  //   prop: "placeOrderCount"
  // },
  {
    label: "累计出库数量",
    width: 120,
    prop: "outInvTotalCount"
  },
  {
    label: "退货数量",
    width: 110,
    prop: "returnCount"
  },
  {
    label: "金额",
    width: 100,
    prop: "itemSum"
  }
  // {
  //   label: "操作",
  //   width: 120,
  //   slot: "operation"
  // }
];
const dialogTableVisible = ref(false);
const list_serail_codes = ref([]);
const dialogTitle = ref();
const openSerialDialog = row => {
  if (row.list_serial_product_codes && row.list_serial_product_codes.length > 0) {
    dialogTitle.value = row.goodsName;
    dialogTableVisible.value = true;
    let virtual_list = row.list_serial_product_codes.map(item => ({ serialCode: item }));
    list_serail_codes.value = virtual_list;
  } else {
    message("无序列号信息", { type: "warning" });
  }

  // dialogTableVisible.value = false;
};
</script>

<template>
  <div class="bg-white">
    <div class="ml-4 flex items-center pt-[8px]">
      <span class="h-[14px] w-[4px] bg-blue-500 inline-block mr-[4px]" />
      <span class="text-blue-500 font-bold">单据信息</span>
    </div>
    <div class="grid ml-2 grid-cols-4 text-[13px] bg-white p-4 gap-y-4 w-[80%]">
      <div>订单编码：{{ order.code }}</div>
      <div>客户名称：{{ order.customerName }}</div>
      <div>联系人：{{ order.linkman }}</div>
      <div>品种数量：{{ order.count }}</div>
      <div>订单日期：{{ order.createTime }}</div>
      <div>客户地址：{{ order.customerAddress }}</div>
      <div>联系电话：{{ order.linkphone }}</div>
      <div>
        订单金额：
        <span class="text-red-500">{{ order.sum }}</span>
      </div>
      <div>结算客户：{{ order.settleCustomerName }}</div>
      <div>退货数量：{{ order.returnCount ?? 0 }}</div>
      <div class="col-span-2">备注：{{ order.ps }}</div>
    </div>

    <div class="h-[1px] bg-blue-400" />

    <PureTableBar :columns="columns" title="销售列表" @refresh="onSearch">
      <template #title>
        <div class="font-bold">
          <span class="text-blue-500 border-b-blue-500 border-b-2 pb-[4px]">销售列表</span>
        </div>
      </template>

      <template v-slot="{ size, dynamicColumns }">
        <pure-table
          ref="tableRef"
          :border="true"
          style="height: 26vh"
          :columns="dynamicColumns"
          showOverflowTooltip
          align-whole="center"
          :loading="loading"
          row-key="id"
          size="small"
          :data="list_data"
          :header-cell-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }">
          <template #serialcode="{ row }">
            <el-button v-if="row.sn" type="primary" size="small" plain link @click="openSerialDialog(row)"
              >查看</el-button
            >
            <span v-else>-</span>
          </template>
        </pure-table>
      </template>
    </PureTableBar>
    <div>
      <PureTableBar :columns="columns2" title="配件列表" @refresh="onSearch">
        <template #title>
          <div class="font-bold">
            <span class="text-blue-500 border-b-blue-500 border-b-2 pb-[4px]">配件列表</span>
          </div>
        </template>
        <template v-slot="{ size, dynamicColumns }">
          <pure-table
            ref="tableRef"
            :border="true"
            style="height: 40vh"
            :columns="dynamicColumns"
            showOverflowTooltip
            align-whole="center"
            :loading="loading"
            row-key="id"
            size="small"
            :data="list_data2"
            :header-cell-style="{
              background: 'var(--el-table-row-hover-bg-color)',
              color: 'var(--el-text-color-primary)'
            }" />
        </template>
      </PureTableBar>
    </div>
    <el-dialog v-model="dialogTableVisible" :title="dialogTitle" width="360">
      <el-table :data="list_serail_codes" border style="margin-bottom: 20px">
        <el-table-column type="index" label="序号" width="90" align="center" />
        <el-table-column property="serialCode" label="序列号" align="center" />
      </el-table>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-select__wrapper) {
  box-shadow: none;
}

:deep(.el-table th.el-table__cell) {
  background-color: transparent;
}
</style>
