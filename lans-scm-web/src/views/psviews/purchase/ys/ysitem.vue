<script setup lang="ts">
import { ref } from "vue";
import { useHook } from "./hooks/yspurchaseitemhooks";
import { message } from "@/utils/message";
import { useRouter } from "vue-router";
import { ElMessageBox } from "element-plus";
import { PureTableBar } from "@/components/RePureTableBar";
import PureTable from "@pureadmin/table";
import Preinput from "@/components/preinput.vue";
import { useRenderIcon } from "@/components/ReIcon/src/hooks";
import Plus from "@iconify-icons/ep/plus";
import { SaleTypes } from "@/utils/Common";
import { http_get_array, http_post } from "@/api/system";
import { useDetail } from "@/utils/routerskip";
import dayjs from "dayjs";
import PaymentHistoryDialog from "../payment/components/paymenthistorydialog.vue";

defineOptions({
  name: "PurchaseYsItem"
});
const router = useRouter();
const { list_data, loading, columns, order, onSearch } = useHook();
const { toDetail } = useDetail();
const ref_history = ref();
//跳转创建付款单页面
const gotoCreatePayment = () => {
  if (!order.value.ysTime) {
    return message(order.value.code + "未验收,不可付款", { type: "warning" });
  }
  if (order.value.payState === 2) {
    return message(order.value.code + "已付款,不可重复付款", { type: "warning" });
  }
  toDetail(
    { orderIds: order.value.id + "" },
    "params",
    "NewOrderPayment",
    "/psviews/purchase/payment/createpayment/:orderIds",
    "创建付款单"
  );
};
//查看付款记录----只有一条付款记录时直达付款单信息,多次付款时弹窗展示每次付款
const gotoPaymentRecord = async () => {
  if (!order.value.payState) return;
  try {
    const { data } = await http_get_array("/orderPayment/getYsPaymentHistory", { orderYsId: order.value.id });
    const list = data ?? [];
    if (list.length === 0) {
      return message("暂无付款记录", { type: "warning" });
    }
    if (list.length === 1) {
      const item = list[0];
      toDetail(
        { orderYsIds: order.value.id + "", collId: item.collId + "" },
        "query",
        "OrderPaymentDetail",
        "/psviews/purchase/payment/paymentdetail",
        "付款单信息"
      );
      return;
    }
    ref_history.value?.open(order.value);
  } catch (err: any) {
    message(err?.msg || "获取付款记录失败", { type: "error" });
  }
};
const submit = () => {
  //1.价格,数量判断
  let list_error = list_data.value.filter(item => item.ysPrice === "" || item.ysCount === "");
  if (list_error.length > 0) {
    return message(list_error[0].goodsName + "请填写价格或者数量", { type: "warning" });
  }

  ElMessageBox.confirm("确认完成采购验收吗, 是否继续?", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    draggable: true,
    type: "warning"
  }).then(() => {
    loading.value = true;
    //单据的验收金额
    http_post("/orderPurchaseYs/updateYsOrderPc", order.value)
      .then(res => {
        if (res.code == 200) {
          message("提交成功", { type: "success" });
          onSearch();
        }
      })
      .finally(() => {
        loading.value = false;
      });
  });
};
</script>

<template>
  <div class="bg-white">
    <div class="pl-5 flex items-center pt-[8px]">
      <span class="h-[14px] w-[4px] bg-blue-500 inline-block mr-[4px]" />
      <span class="text-blue-500 font-bold">单据信息</span>
    </div>
    <div class="grid grid-cols-4 text-[13px] ml-[8px] p-4 gap-y-4">
      <Preinput v-model="order.code" :edited="false" title="订单编码:" />
      <Preinput v-model="order.createTime" :edited="false" title="订单日期:" />
      <Preinput v-model="order.supplierName" :edited="false" title="供应商名称:" />
      <Preinput v-model="order.ysSum" :edited="false" title="验收金额:" />
      <Preinput
        :model-value="order.payState === 2 ? '已付款' : order.payState === 1 ? '部分付款' : '未付款'"
        :edited="false"
        :showIcon="false"
        title="付款状态:" />
    </div>

    <PureTableBar :columns="columns" title="销售列表" @refresh="onSearch">
      <template #title>
        <div class="font-bold">
          <span class="text-blue-500 border-b-blue-500 border-b-2 pb-[4px]">验收列表</span>
        </div>
      </template>
      <template #buttons>
        <div class="flex align-middle">
          <el-button v-if="order.payState !== 2" type="primary" size="small" plain @click="gotoCreatePayment"
            >付款
          </el-button>
          <el-button
            v-if="order.payState === 1 || order.payState === 2"
            type="primary"
            size="small"
            plain
            @click="gotoPaymentRecord"
            >付款记录
          </el-button>
          <!--          只能是直送,并且没有验收的才可以手动提交-->
          <el-button
            v-if="order.deliveryType == 1 && order.ysTime == null"
            type="primary"
            size="small"
            plain
            @click="submit"
            >提交
          </el-button>
        </div>
      </template>
      <template v-slot="{ dynamicColumns }">
        <pure-table
          ref="tableRef"
          :border="true"
          adaptive
          :data="list_data"
          :columns="dynamicColumns"
          showOverflowTooltip
          align-whole="center"
          :loading="loading"
          row-key="id"
          size="small"
          :header-cell-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }" />
      </template>
    </PureTableBar>
    <PaymentHistoryDialog ref="ref_history" />
  </div>
</template>

<style scoped lang="scss">
:deep(.el-input__prefix) {
  display: none;
}

:deep(.el-input__wrapper) {
  box-shadow: none;
}
</style>
