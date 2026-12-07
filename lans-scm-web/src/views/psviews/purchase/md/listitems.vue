<script setup lang="ts">
import { useDetail } from "@/utils/routerskip";
import { onMounted, ref } from "vue";
import { PureTableBar } from "@/components/RePureTableBar";
import { http_get, http_post } from "@/api/system";
import EditPen from "@iconify-icons/ep/edit-pen";
import { ElMessageBox } from "element-plus";
import { message } from "@/utils/message";

defineOptions({
  name: "PurchaseDetails"
});
const { getParameter, initToDetail } = useDetail();
const orderId = getParameter.orderId;
initToDetail("params");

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
    width: 220
  },

  {
    label: "规格",
    width: 120,
    prop: "spec"
  },
  {
    label: "采购单位",
    width: 120,
    prop: "unit"
  },
  // {
  //   label: "称重单位",
  //   width: 120,
  //   prop: "unitWeight"
  // },
  {
    label: "单价",
    width: 120,
    prop: "price"
  },
  {
    label: "采购量",
    width: 120,
    prop: "purchaseCount"
  },
  {
    label: "金额",
    width: 120,
    prop: "sum"
  },
  {
    label: "详情",
    width: 120,
    prop: "operation"
  }
];
const loading = ref(false);
const order = ref<any>({});
onMounted(() => {
  onSearch();
});
const onSearch = () => {
  loading.value = true;
  http_get("/pszx/purchase/getByOrderId", { orderId })
    .then(res => {
      if (res.code == 200) {
        order.value = res.data;
      }
    })
    .finally(() => {
      loading.value = false;
    });
};
const editPs = order => {
  //弹窗写备注
  ElMessageBox.prompt("请输入备注", order.ps, {
    confirmButtonText: "确认",
    cancelButtonText: "取消"
  }).then(({ value }) => {
    loading.value = true;
    order.ps = value;
    //发起请求--更新后台
    http_post("/orderPurchase/updateOrderArg", order)
      .then(res => {
        if (res.code == 200) {
          message("更新成功", { type: "success" });
        }
      })
      .finally(() => {
        loading.value = false;
      });
  });
};
const dialog_peisong = ref(false);
const deliverType = ref(1);
const openPeisongDialog = () => {
  deliverType.value = order.value.deliveryType;
  dialog_peisong.value = true;
};

const changeDeliveryType = () => {
  //给此单据添加配送方式
  loading.value = true;

  http_get("/orderPurchase/updateDeliveryType", { orderId: order.value.id, deliveryType: deliverType.value })
    .then(res => {
      if (res.code == 200) {
        order.value.deliveryType = deliverType.value;
        message("更新成功", { type: "success" });
      }
    })
    .finally(() => {
      loading.value = false;
      dialog_peisong.value = false;
    });
};
</script>

<template>
  <div>
    <!--    <div class="grid grid-cols-3 text-[12px] bg-white p-4">-->
    <!--    <div class="grid grid-cols-[repeat(auto-fill,minmax(0,1fr))]">-->
    <div class="grid grid-cols-4 text-[13px] bg-white p-4 gap-y-2">
      <div>单据编码:{{ order.code }}</div>
      <div>供应商名称:{{ order.supplierName }}</div>
      <div>联系人:{{ order.linkman }}</div>
      <div>订单数量:{{ order.list_items?.length }}</div>
      <div>制单日期:{{ order.createTime }}</div>
      <div>预计交付日期:{{ order.plainTime }}</div>
      <div>联系电话:{{ order.linkmanmobile }}</div>
      <div>
        <!--        订单金额（¥）：-->
        订单金额：
        <span class="text-red-500">{{ order.sum }}</span>
        <span> 元</span>
      </div>
      <!--      <div>供应商地址:xxxxxxxxx</div>-->
      <div class="col-span-2 flex items-center">
        备注：{{ order.ps }}
        <iconify-icon-offline
          class="cursor-pointer ml-2 transition delay-100 hover:scale-110 hover:text-red-500"
          :icon="EditPen"
          @click="editPs(order)" />
      </div>
      <div>
        <span class="mr-2">配送方式:</span>
        <span v-if="order.deliveryType == 1" class="text-red-500 cursor-pointer" @click="openPeisongDialog"
          >直送(配送到总部)</span
        >
        <span v-else class="text-red-500 cursor-pointer" @click="openPeisongDialog">代送(配送到客户)</span>
      </div>
    </div>
    <!--    <el-divider/>-->

    <div class="bg-gray-100 h-[1px]" />
    <!--    <div >-->
    <!--      <el-descriptions  :column="3"  v-loading="loading" size="small">-->
    <!--        <el-descriptions-item  label="供应商">{{order.supplierName2}}</el-descriptions-item>-->
    <!--        <el-descriptions-item label="品种">{{order.list_items?.length}}</el-descriptions-item>-->
    <!--        <el-descriptions-item label="金额">{{order.sum}}</el-descriptions-item>-->
    <!--        <el-descriptions-item label="到货日期">{{order.plainTime}}</el-descriptions-item>-->
    <!--        <el-descriptions-item label="联系人">{{order.linkman}}</el-descriptions-item>-->
    <!--        <el-descriptions-item label="联系电话">{{order.linkmanmobile}}</el-descriptions-item>-->
    <!--      </el-descriptions>-->
    <!--    </div>-->
    <PureTableBar :columns="columns" :title="order.ps" @refresh="onSearch">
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
          :data="order.list_items"
          :header-row-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }" />
      </template>
    </PureTableBar>

    <el-dialog v-model="dialog_peisong" title="配送方式" width="500">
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
:deep(.el-table th.el-table__cell) {
  background-color: transparent;
}
</style>
