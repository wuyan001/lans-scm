<script setup lang="ts">
import { h, ref } from "vue";
import { useRenderIcon } from "@/components/ReIcon/src/hooks";
import { OrderType } from "@/utils/Common";

import { useReceipt } from "./yshook";
import Search from "@iconify-icons/ep/search";
import Refresh from "@iconify-icons/ep/refresh";
import EditPen from "@iconify-icons/ep/edit-pen";
import { delBatch, http_get } from "@/api/system";
import { message } from "@/utils/message";
import Delete from "@iconify-icons/ep/delete";
import { PureTableBar } from "@/components/RePureTableBar";
import PureTable from "@pureadmin/table";
import { ElMessageBox } from "element-plus";
import { useDetail } from "@/utils/routerskip";

defineOptions({
  name: "YsReceipt"
});
const { toDetail, router } = useDetail();

const formRef = ref();
const list_select = ref([]);
const handleSelectionChange = val => {
  list_select.value = val;
};
const resetForm = refId => {
  refId.resetFields();
  onSearch();
};

const {
  columns,
  tableRef,
  dataList,
  loading,
  pagination,
  form,
  adaptiveConfig,
  onSizeChange,
  onCurrentChange,
  onSearch,
  selectedNum
} = useReceipt();
const getSummaries = param => {
  const { columns, data } = param;
  const sums = [];
  columns.forEach((column, index) => {
    if (index === 0) {
      sums[index] = h("span", { style: { color: "red" } }, "合计");
      return;
    }
    if (column.property === "sum" || column.property === "actualSum") {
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
const gotoPage3 = () => {
  if (list_select.value.length == 0) {
    return message("请选择一条数据", { type: "warning" });
  }

  //进行校验---没验收的不能选择
  const list_no_ys = list_select.value.filter(item => !item.ysTime);
  if (list_no_ys.length > 0) {
    return message(list_no_ys[0].code + "未验收,不可下推", { type: "warning" });
  }

  //没有结算关系---也不可以下推入库
  const list_no_settle = list_select.value.filter(item => !item.md2ZbSettleFlag);
  if (list_no_settle.length > 0) {
    return message(list_no_settle[0].code + "没有结算关系,不可下推入库", { type: "warning" });
  }

  //已完成采购入库的,不要选择
  const list_xiatui = list_select.value.filter(item => item.orderRukuId);
  if (list_xiatui.length > 0) {
    return message(list_xiatui[0].code + "已入库", { type: "warning" });
  }

  ElMessageBox.confirm("确认将采购订单下推为采购入库单吗?", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    draggable: true,
    type: "warning"
  }).then(() => {
    //需要获取采购申请单的详单--合起来的就行
    //不用跳界面了----直接入库就可以了
    loading.value = true;
    //需要获取采购申请单的详单--合起来的就行
    const list_ids = list_select.value.map(item => item.id).join(",");
    //服务端进行生成
    http_get("/mdview/ruku/saveMdYsRukuOrder2", { orderIds: list_ids })
      .then(res => {
        if (res.code == 200) {
          message("生成采购入库单成功", { type: "success" });
          // onSearch();
          //直接跳转到另一个页面即可
          toDetail({}, "params", "YsRuKuList", "/mdviews/ruku/list", "验收入库单");
        }
      })
      .finally(() => {
        loading.value = false;
      });
  });
};
</script>

<template>
  <div class="all">
    <PureTableBar :columns="columns" @refresh="onSearch">
      <template #title>
        <span>门店验收单</span>
      </template>
      <template #buttons>
        <el-form ref="formRef" :model="form" :inline="true" class="search-form bg-bg_color">
          <el-form-item label="单号" prop="orderCode">
            <el-input v-model="form.orderCode" size="small" clearable />
          </el-form-item>
          <el-form-item label="供应商" prop="supplierName">
            <el-input v-model="form.supplierName" size="small" clearable />
          </el-form-item>
          <el-form-item label="到货日期：" prop="time">
            <el-date-picker
              v-model="form.date"
              size="small"
              type="daterange"
              range-separator="到"
              format="YYYY-MM-DD"
              value-format="YYYY-MM-DD"
              start-placeholder="起始时间"
              end-placeholder="结束时间" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" size="small" :icon="useRenderIcon(Search)" :loading="loading" @click="onSearch">
              搜索
            </el-button>
            <el-button size="small" :icon="useRenderIcon(Refresh)" @click="resetForm(formRef)"> 重置 </el-button>
            <el-button type="primary" plain size="small" @click="gotoPage3"> 下推采购入库单 </el-button>
          </el-form-item>
        </el-form>
      </template>
      <template v-slot="{ size, dynamicColumns }">
        <pure-table
          ref="tableRef"
          :border="true"
          adaptive
          :columns="columns"
          showOverflowTooltip
          align-whole="center"
          :adaptiveConfig="adaptiveConfig"
          :loading="loading"
          row-key="id"
          show-summary
          :summary-method="getSummaries"
          size="small"
          :data="dataList"
          :pagination="pagination"
          :paginationSmall="true"
          @selection-change="handleSelectionChange"
          @page-size-change="onSizeChange"
          @page-current-change="onCurrentChange" />
      </template>
    </PureTableBar>
  </div>
</template>
<style scoped lang="scss">
:deep(.el-form-item) {
  margin-bottom: 0;
}
</style>
