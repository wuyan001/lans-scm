<script setup lang="ts">
import PureTable from "@pureadmin/table";
import { PureTableBar } from "@/components/RePureTableBar";
import { useHook } from "./hooks/purchaseyshooks";
import { h, ref } from "vue";
import { useDetail } from "@/utils/routerskip";
import { message } from "@/utils/message";
import { ElMessageBox } from "element-plus";
import { http_get } from "@/api/system";

defineOptions({
  name: "PurchaseYsList"
});
const { list_data, loading, columns, onSearch, pagination, openPurchaseDialog, form } = useHook();
const list_select = ref([]);
const handleSelectionChange = val => {
  list_select.value = val;
};
const { toDetail, router } = useDetail();

const resetForm = formRef => {
  if (!formRef) return;
  formRef.resetFields();
  pagination.currentPage = 1;
  onSearch();
};
function onSizeChange(val) {
  pagination.pageSize = val;
  onSearch();
}

const onCurrentChange = val => {
  pagination.currentPage = val;
  onSearch();
};
const getSummaries = param => {
  const { columns, data } = param;
  const sums = [];
  columns.forEach((column, index) => {
    if (index === 0) {
      sums[index] = h("span", { style: { color: "red" } }, "合计");
      return;
    }
    if (column.property === "count" || column.property === "sum") {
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
const ref_from = ref();
const gotoPage = row => {
  toDetail({ orderId: row.id }, "params", "PurchaseYsItem", "/psviews/purchase/ys/ysitem/:order", "采购验收单");
};
const gotoPage3 = () => {
  if (list_select.value.length == 0) {
    return message("请选择一条数据", { type: "warning" });
  }
  //未验收的----不可下推
  const list_no_ys = list_select.value.filter(item => !item.ysTime);
  if (list_no_ys.length > 0) {
    return message(list_no_ys[0].code + "未验收,不可下推", { type: "warning" });
  }

  //进行校验
  //已完成采购入库的,不要选择
  const list_xiatui = list_select.value.filter(item => item.convertNextOrderTime);
  if (list_xiatui.length > 0) {
    return message(list_xiatui[0].code + "已下发,不可再次下发", { type: "warning" });
  }

  ElMessageBox.confirm("确认将采购订单下推为采购入库单吗?", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    draggable: true,
    type: "warning"
  }).then(() => {
    //需要获取采购申请单的详单--合起来的就行
    const list_ids = list_select.value.map(item => item.id).join(",");

    toDetail(
      { orderIds: list_ids },
      "params",
      "NewPurchaseRk",
      "/psviews/purchase/rk/newpurchaserk/:orderIds",
      "入库详单"
    );
  });
};

const gotoPage4 = () => {
  if (list_select.value.length == 0) {
    return message("请选择一条数据", { type: "warning" });
  }

  //未验收的----不可下推
  const list_no_ys = list_select.value.filter(item => !item.ysTime);
  if (list_no_ys.length > 0) {
    return message(list_no_ys[0].code + "未验收,不可下推", { type: "warning" });
  }

  //进行校验
  //已下推对账的,不要选择
  const list_xiatui = list_select.value.filter(item => item.orderReconcileId);
  if (list_xiatui.length > 0) {
    return message(list_xiatui[0].code + "已下推,不可再次下推", { type: "warning" });
  }
  //3.必须是同一个供应商才可以
  const list_supplier = list_select.value.map(item => item.supplierId);
  // 去重
  const set_supplierId = new Set(list_supplier);
  if (set_supplierId.size > 1) {
    return message("请选择同一供应商的采购验收单", { type: "warning" });
  }

  ElMessageBox.confirm("确认将采购验收单生成对账单吗?", "提示", {
    // ElMessageBox.prompt("请输入对账项目名称", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    // inputPattern: /\S+/, // 匹配至少一个任意字符（非空）
    // inputErrorMessage: "对账项目名称属于必填项", // 自定义错误提示
    draggable: true,
    type: "info"
  }).then(({ value }) => {
    loading.value = true;
    //需要获取采购申请单的详单--合起来的就行
    const list_ids = list_select.value.map(item => item.id).join(",");
    //服务端进行生成
    http_get("/reconcile/savePurchase", { orderPurchaseYsIds: list_ids })
      .then(res => {
        if (res.code == 200) {
          message("生成对账单成功", { type: "success" });
          // onSearch();
          //直接跳转到另一个页面即可
          toDetail({}, "params", "ZbReconcileList", "/reconcile/zbList", "对账单");
        }
      })
      .finally(() => {
        loading.value = false;
      });
  });
};
</script>

<template>
  <div>
    <PureTableBar title="采购验收订单" :columns="columns" @refresh="onSearch">
      <template #buttons>
        <div class="flex items-center">
          <el-form ref="ref_from" :model="form" inline style="margin-right: 8px">
            <el-form-item prop="purchaseType">
              <span style="font-size: 13px">单据状态:</span>
              <el-select v-model="form.purchaseType" size="small" style="width: 140px">
                <el-option label="全部" :value="1" />
                <el-option label="未验收" :value="2" />
                <el-option label="部分验收" :value="3" />
                <el-option label="已验收/未入库" :value="4" />
                <el-option label="已入库" :value="5" />
              </el-select>
            </el-form-item>

            <el-form-item prop="date">
              <span style="font-size: 13px; width: 60px">单据日期:</span>
              <el-date-picker
                v-model="form.date"
                style="width: 220px"
                :clearable="false"
                value-format="YYYY-MM-DD"
                format="YYYY-MM-DD"
                type="daterange"
                range-separator="至"
                size="small" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" size="small" plain @click="onSearch">搜索 </el-button>
              <el-button plain size="small" @click="resetForm(ref_from)"> 重置 </el-button>
              <el-button type="primary" plain size="small" @click="openPurchaseDialog"> 选单 </el-button>
              <el-button type="primary" plain size="small" @click="gotoPage3"> 下推采购入库单 </el-button>
              <el-button type="primary" plain size="small" :disabled="true" @click="gotoPage4"> 下推对账单 </el-button>
            </el-form-item>
          </el-form>
        </div>
      </template>
      <template v-slot="{ dynamicColumns }">
        <pure-table
          ref="ref_table"
          :border="true"
          adaptive
          size="small"
          highlight-current-row
          :data="list_data"
          :columns="dynamicColumns"
          :loading="loading"
          row-key="id"
          :header-cell-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }"
          :pagination="pagination"
          :paginationSmall="true"
          showSummary
          :summary-method="getSummaries"
          @selection-change="handleSelectionChange"
          @page-size-change="onSizeChange"
          @page-current-change="onCurrentChange">
          <template #operation="{ row }">
            <el-button type="primary" link size="small" @click="gotoPage(row)">查看 </el-button>
          </template>
        </pure-table>
      </template>
    </PureTableBar>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-form-item) {
  margin-bottom: 0;
}
</style>
