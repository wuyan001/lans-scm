<script setup lang="ts">
import PureTable from "@pureadmin/table";
import { ref } from "vue";
import { http_get_array } from "@/api/system";
import { useDetail } from "@/utils/routerskip";
import dayjs from "dayjs";

defineOptions({
  name: "PaymentHistoryDialog"
});

const visible = ref(false);
const loading = ref(false);
const list_data = ref<any[]>([]);
const order_ys = ref<any>({});
const { toDetail } = useDetail();

const columns: TableColumnList = [
  {
    label: "序号",
    type: "index",
    width: 60,
    align: "center"
  },
  {
    label: "付款单号",
    prop: "code",
    width: 170,
    showOverflowTooltip: true
  },
  {
    label: "付款时间",
    prop: "payTime",
    width: 150,
    showOverflowTooltip: true,
    formatter: row => row.payTime || (row.createTime ? dayjs(row.createTime).format("YYYY-MM-DD HH:mm") : "")
  },
  {
    label: "付款金额",
    prop: "paySum",
    width: 110,
    align: "right"
  },
  {
    label: "是否完成付款",
    prop: "isFinish",
    width: 110,
    align: "center",
    formatter: row => (row.isFinish === 1 ? "是" : "否")
  },
  {
    label: "备注",
    prop: "ps",
    minWidth: 150,
    showOverflowTooltip: true
  },
  {
    label: "操作",
    slot: "operation",
    width: 90,
    fixed: "right"
  }
];

/** 打开付款记录弹窗 */
const open = async (row: any) => {
  order_ys.value = row ?? {};
  visible.value = true;
  loading.value = true;
  try {
    const { data } = await http_get_array("/orderPayment/getYsPaymentHistory", { orderYsId: row?.id });
    list_data.value = data ?? [];
  } finally {
    loading.value = false;
  }
};

/** 查看某次付款对应的付款单信息 */
const gotoDetail = row => {
  visible.value = false;
  toDetail(
    { orderYsIds: row.orderPurchaseYsId + "", collId: row.collId + "" },
    "query",
    "OrderPaymentDetail",
    "/psviews/purchase/payment/paymentdetail",
    "付款单信息"
  );
};

defineExpose({ open });
</script>

<template>
  <el-dialog v-model="visible" :title="'付款记录 - ' + (order_ys.code || '')" width="900px" draggable append-to-body>
    <pure-table
      :border="true"
      size="small"
      :data="list_data"
      :columns="columns"
      :loading="loading"
      row-key="id"
      :header-cell-style="{
        background: 'var(--el-table-row-hover-bg-color)',
        color: 'var(--el-text-color-primary)'
      }">
      <template #operation="{ row }">
        <el-button type="primary" link size="small" @click="gotoDetail(row)">查看 </el-button>
      </template>
    </pure-table>
  </el-dialog>
</template>
