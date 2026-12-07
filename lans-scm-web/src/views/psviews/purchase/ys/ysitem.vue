<script setup lang="ts">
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
import { http_post } from "@/api/system";
import dayjs from "dayjs";

defineOptions({
  name: "PurchaseYsItem"
});
const router = useRouter();
const { list_data, loading, columns, order, onSearch } = useHook();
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
    </div>

    <PureTableBar :columns="columns" title="销售列表" @refresh="onSearch">
      <template #title>
        <div class="font-bold">
          <span class="text-blue-500 border-b-blue-500 border-b-2 pb-[4px]">验收列表</span>
        </div>
      </template>
      <template #buttons>
        <div class="flex align-middle">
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
