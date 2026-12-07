<script setup lang="ts">
import { useHook } from "./hooks/listhooks";
import { PureTableBar } from "@/components/RePureTableBar";
import PureTable from "@pureadmin/table";
import { useDetail } from "@/utils/routerskip";

import { ref } from "vue";
import { message } from "@/utils/message";
import { http_get_array } from "@/api/system";
import { ElMessageBox } from "element-plus";

defineOptions({
  name: "SgList"
});
const { list_data, loading, columns, onSearch, pagination, form, changePurchaseType } = useHook();
const ref_from = ref();
const { toDetail } = useDetail();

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
const gotoPage = row => {
  toDetail({ orderId: row.id }, "params", "SgDetail", "/psviews/sg/sgdetail/:orderId", "采购申请详单");
};
const list_select_orders = ref([]);

const handleSelectionChange = val => {
  //1.获取选中的行单据
  list_select_orders.value = val;
  console.log(list_select_orders.value);
};
const pushPurchaseOrder = () => {
  if (list_select_orders.value.length == 0) {
    return message("请选择一条数据", { type: "warning" });
  }
  //进行校验
  //已完成采购的不要选择
  const list_convert_items = list_select_orders.value.filter(item => item.convertNextOrderTime);
  if (list_convert_items.length > 0) {
    return message(list_convert_items[0].code + "已下发,不可再次下发", { type: "warning" });
  }

  ElMessageBox.confirm("确认将采购申请单下推为采购订单吗?", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    draggable: true,
    type: "warning"
  }).then(() => {
    //需要获取采购申请单的详单--合起来的就行
    const list_ids = list_select_orders.value.map(item => item.id).join(",");
    //然后跳转页面
    toDetail(
      { orderIds: list_ids },
      "params",
      "NewOrderPurchase",
      "/psviews/purchase/md/neworderpurchase/:orderIds",
      "采购详单"
    );

    // http_get_array("/sg/getItemsByOrderIds", { orderIds: list_ids }).then(res => {
    //   if (res.code == 200) {
    //     let list_select_items = res.data;
    //     //存起来
    //     //1.已经下推采购的不要
    //     list_select_items = list_select_items.filter(item => !item.childrenPurchaseItemId);
    //     sessionStorage.setItem("list_select_items_2", JSON.stringify(list_select_items));
    //     //然后跳转页面
    //     toDetail(
    //       { orderId: -1 },
    //       "params",
    //       "NewOrderPurchase",
    //       "/psviews/purchase/md/neworderpurchase/:orderId",
    //       "采购详单"
    //     );
    //   } else {
    //     message(res.msg, { type: "error" });
    //   }
    // });
  });
};
</script>

<template>
  <div>
    <PureTableBar title="采购申请单" :columns="columns" @refresh="onSearch">
      <template #buttons>
        <div class="flex items-center">
          <el-form ref="ref_from" :model="form" inline style="margin-right: 8px">
            <el-form-item prop="purchaseType">
              <span style="font-size: 13px">单据状态:</span>
              <el-select v-model="form.purchaseType" size="small" style="width: 140px" @change="changePurchaseType">
                <el-option label="全部" value="全部" />
                <el-option label="未执行" value="未执行" />
                <el-option label="采购订单" value="采购订单" />
                <!--                <el-option label="已采购未入库" value="已采购未入库" />-->
                <!--                <el-option label="已采购已入库" value="已采购已入库" />-->
                <!--                <el-option label="部分入库" value="部分入库" />-->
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
              <el-button type="primary" size="small" plain @click="onSearch">搜索</el-button>
              <el-button plain size="small" @click="resetForm(ref_from)"> 重置</el-button>
            </el-form-item>
          </el-form>
          <el-button type="primary" size="small" plain @click="pushPurchaseOrder">下推采购订单</el-button>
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
          @page-size-change="onSizeChange"
          @selection-change="handleSelectionChange"
          @page-current-change="onCurrentChange">
          <template #operation="{ row }">
            <el-button type="primary" link size="small" @click="gotoPage(row)">查看</el-button>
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
