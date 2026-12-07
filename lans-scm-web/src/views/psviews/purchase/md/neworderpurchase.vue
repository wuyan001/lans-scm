<script setup lang="ts">
import { PureTableBar } from "@/components/RePureTableBar";
import { h, onMounted, ref } from "vue";
import { http_get, http_post } from "@/api/system";
import { useHook } from "./newpurchasehooks";
import { useRouter } from "vue-router";
import PureTable from "@pureadmin/table";
import { Search } from "@element-plus/icons-vue";
import PreInput from "@/components/preinput.vue";

import { ArrowDown } from "@element-plus/icons-vue";
import { message } from "@/utils/message";
import { ElCheckbox, ElMessageBox } from "element-plus";
defineOptions({
  name: "NewOrderPurchase"
});

const { list_data, loading, columns, onSearch } = useHook();
const router = useRouter();

const dialogVisible = ref(false);
const syncPrice = ref(false);
const generatePurchaseOrder = () => {
  //此处选择的货品必须都是有出库量的
  let list_error = list_data.value.filter(item => !item.supplierId);

  if (list_error.length > 0) {
    return message(list_error[0].goodsName + "没有供应商", { type: "warning" });
  }
  dialogVisible.value = true;
  //进行弹窗
  // ElMessageBox.confirm("确认提交保存采购单吗", "提示", {
  //   confirmButtonText: "确认",
  //   cancelButtonText: "取消",
  //   draggable: true
  // }).then(({ value }) => {
  //   loading.value = true;
  //   http_post("/orderPurchase/generatePurchaseOrder", list_select.value)
  //     .then(res => {
  //       if (res.code == 200) {
  //         message("提交成功", { type: "success" });
  //         router.push({
  //           path: "/psviews/purchase/md/list"
  //           // name: ""
  //         });
  //       }
  //     })
  //     .finally(() => {
  //       loading.value = false;
  //     });
  // });
  // let syncGoodsPrice = false;
  // ElMessageBox.confirm("提交采购订单,需要同步合同价格吗?", "提示", {
  //   confirmButtonText: "需要",
  //   cancelButtonText: "不需要",
  //   showClose: true,
  //   distinguishCancelAndClose: true,
  //   draggable: true
  // })
  //   .then(({ value }) => {
  //     syncGoodsPrice = true;
  //     generatePurchaseOrder2(syncGoodsPrice);
  //   })
  //   .catch(action => {
  //     if (action === "cancel") {
  //       syncGoodsPrice = false;
  //       generatePurchaseOrder2(syncGoodsPrice);
  //     }
  //   });
};
// const generatePurchaseOrder2 = syncGoodsPrice => {
const generatePurchaseOrder2 = () => {
  loading.value = true;
  http_post("/orderPurchase/generatePurchaseOrder?syncGoodsPrice=" + syncPrice.value, list_data.value)
    .then(res => {
      if (res.code == 200) {
        message("提交成功", { type: "success" });
        router.push({
          path: "/psviews/purchase/md/list"
          // name: ""
        });
      }
    })
    .finally(() => {
      loading.value = false;
    });
};
const getSummaries = param => {
  const { columns, data } = param;
  const sums = [];
  columns.forEach((column, index) => {
    if (index === 0) {
      sums[index] = h("span", { style: { color: "red" } }, "合计");
      return;
    }
    if (column.property === "sum") {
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
    <!--    <div class="grid grid-cols-4 text-[13px] bg-white p-4 gap-y-4">-->
    <!--      <div>订单日期：{{ order.createTime }}</div>-->
    <!--      <div>订单编码：{{ order.code }}</div>-->
    <!--      <div>供应商名称：{{ order.supplierName }}</div>-->
    <!--      <div>采购项名称：{{ order.fromProductName }}</div>-->
    <!--      <div>交货日期：{{ order.plainTime }}</div>-->
    <!--      <div>采购金额：{{ order.sum }}</div>-->
    <!--    </div>-->
    <!--    <div class="h-[1px] bg-blue-400" />-->

    <PureTableBar :columns="columns" title="采购列表" @refresh="onSearch">
      <template #buttons>
        <div class="flex align-middle">
          <el-button type="primary" size="small" plain @click="generatePurchaseOrder"> 生成采购订单</el-button>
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
          show-summary
          :summary-method="getSummaries"
          row-key="id"
          size="small"
          :header-cell-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }" />
      </template>
    </PureTableBar>

    <el-dialog v-model="dialogVisible" draggable title="提示" width="500">
      <div>确认生成采购订单吗？</div>
      <div class="flex justify-end mr-6">
        <el-checkbox v-model="syncPrice" label="同步供应商价格" />
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" @click="generatePurchaseOrder2"> 确定 </el-button>
        </div>
      </template>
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

:deep(.el-input__prefix) {
  display: none;
}
:deep(.el-input__wrapper) {
  box-shadow: none;
  font-size: 13px !important;
}
:deep(.el-input__inner) {
  color: rgb(40, 110, 126) !important;
}
</style>
