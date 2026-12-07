<script setup lang="ts">
import Preinput from "@/components/preinput.vue";
import { ref } from "vue";
import { useRenderIcon } from "@/components/ReIcon/src/hooks";
import Plus from "@iconify-icons/ep/plus";
import { SaleTypes } from "@/utils/Common";
import { PureTableBar } from "@/components/RePureTableBar";
import { useHook } from "./hooks/bidhook";
import { ElMessageBox } from "element-plus";
import { http_post } from "@/api/system";
import { message } from "@/utils/message";

defineOptions({
  name: "BidOrder"
});
const spanStyle = ["border-gray-400", "ml-1  ", "max-w-[200px]", "border-b-2 ", "flex-1 ", "pl-4 ", "truncate "];
const { loading, list_data, columns, onSearch, isEdit, order, columns_right, list_data_right } = useHook();
const currRightRow = ref(null);
const handlerChange = row => {
  currRightRow.value = row;
  list_data_right.value = row.list_item_children;
};
const showPsDialog = row => {
  ElMessageBox.prompt("请输入备注", row.goodsName, {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    inputPattern: /\S+/, // 匹配至少一个任意字符（非空）
    inputErrorMessage: "请输入备注" // 自定义错误提示
  }).then(({ value }) => {
    const detail = {
      itemId: row.id,
      goodsId: row.goodsId,
      goodsName: row.goodsName,
      goodsSpec: row.goodsSpec,
      goodsUnit: row.goodsUnit,
      orderCount: row.orderCount,
      ps: value,
      initiator: 0
    };
    http_post("/xypb/submitPs", detail).then(res => {
      if (res.code == 200) {
        message("提交成功", { type: "success" });
        onSearch();
      }
    });
  });
};
const dialogTableVisible = ref(false);
const list_item_detail = ref([]);
const showPsListDialog = row => {
  list_item_detail.value = row.list_item_detail;
  dialogTableVisible.value = true;
};
const sortMinPrice = () => {
  list_data.value.forEach(item => {
    let list_quote = item.list_item_children.filter(item => item.goodsPrice);
    let minObj = null;
    for (const item of list_quote) {
      if (minObj == null) {
        minObj = item;
      } else {
        if (item.goodsPrice < minObj.goodsPrice) {
          minObj = item;
        }
      }
    }
    if (minObj != null) {
      item.supplierName = minObj.supplierName;
      item.supplierId = minObj.supplierId;
      item.goodsPrice = minObj.goodsPrice;
    }
  });
};

const sureRightRow = row => {
  //1.先查看是否是整单评标
  if (order.value.orderBid) {
    //需要进行确认
    ElMessageBox.confirm("该询价单为整单评标,确认此单为" + row.supplierName + "中标吗?", "提示", {
      confirmButtonText: "确定",
      cancelButtonText: "取消"
    }).then(() => {
      //整单中标了---需要校验提取
      list_data.value.forEach(item => {
        const selectRow = item.list_item_children.find(item => item.supplierId == row.supplierId);
        if (selectRow != null) {
          item.supplierName = selectRow.supplierName;
          item.supplierId = selectRow.supplierId;
          item.goodsPrice = selectRow.goodsPrice;
        }
      });
    });
  } else {
    if (row.goodsPrice) {
      currRightRow.value.supplierName = row.supplierName;
      currRightRow.value.supplierId = row.supplierId;
      currRightRow.value.goodsPrice = row.goodsPrice;
    } else {
      message("请选择报价供应商", { type: "warning" });
    }
  }
};
const submit = () => {
  //基础检查--必须得有报价才可以
  let list_quote = list_data.value.filter(item => item.goodsPrice);
  if (list_quote.length == 0) {
    return message("请选择报价供应商", { type: "warning" });
  }
  //1.进行检查
  if (order.value.allQuote) {
    //全部报价
    let list_error = list_data.value.filter(item => !item.goodsPrice);
    if (list_error.length > 0) {
      return message("单据为全部报价,货品" + list_error[0].goodsName + "没有报价,请报价", { type: "warning" });
    }
  }
  //2.整单中标
  if (order.value.orderBid) {
    let list_error = list_data.value.filter(item => !item.supplierId);
    if (list_error.length > 0) {
      return message("单据为整单评标," + list_error[0].goodsName + "请选择中标供应商", { type: "warning" });
    }
    //2.供应商只能是同一个供应商才可以
    const unique_supplier = list_data.value.every(item => item.supplierId === list_data.value[0].supplierId);
    if (!unique_supplier) {
      return message("单据为整单评标,当前数据供应商不唯一", { type: "warning" });
    }
  }
  let msg = "确定提交吗?";
  if (list_quote.length != list_data.value.length) {
    //部分报价--确认是否按部分进行报价
    msg = "单据为部分报价,请确认是否按部分进行报价?";
  }
  ElMessageBox.confirm(msg, "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消"
  }).then(() => {
    loading.value = true;
    order.value.list_items = list_data.value;
    http_post("/xypb/createBidOrder", order.value)
      .then(res => {
        if (res.code == 200) {
          //返回上个页面
          window.history.back();
        } else {
          message(res.msg, { type: "error" });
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
    <div class="grid grid-cols-4 text-[13px] ml-[8px] p-4 gap-4">
      <div class="flex items-center">
        <span>订单标题:</span>
        <span :class="spanStyle">{{ order.title }}</span>
      </div>
      <div class="flex items-center">
        <span>订单编码:</span>
        <span :class="spanStyle">{{ order.code }}</span>
      </div>
      <div class="flex items-center">
        <span>创建日期:</span>
        <span :class="spanStyle">{{ order.createTime }}</span>
      </div>
      <div v-if="isEdit" class="flex items-center">
        <span>创建人:</span>
        <span :class="spanStyle">{{ order.updateBy }}</span>
      </div>
      <div v-else class="flex items-center">
        <span>供应商:</span>
        <span :class="spanStyle">{{ order.supplierName || "多供应商" }}</span>
      </div>
      <div class="flex items-center">
        <span>备注:</span>
        <span :class="spanStyle">{{ order.ps }}</span>
      </div>
      <div class="flex items-center">
        <span>询价日期:</span>
        <span :class="spanStyle">{{ order.quoteStartTime }} 至 {{ order.quoteEndTime }}</span>
      </div>
      <div class="flex items-center">
        <span>公布日期:</span>
        <span :class="spanStyle">{{ order.publicTime }}</span>
      </div>
      <div class="flex items-center">
        <span>报价有效期至:</span>
        <span :class="spanStyle">{{ order.loseTime }}</span>
      </div>
      <div class="flex items-center">
        <el-checkbox v-model="order.allQuote" :disabled="true" label="全部报价" />
        <el-checkbox v-model="order.sealQuote" :disabled="true" label="密封报价" />
        <el-checkbox v-model="order.orderBid" :disabled="true" label="整单评标" />
      </div>
      <!--      <div class="flex items-center">-->
      <!--        <span>报价有效期至:</span>-->
      <!--        <span :class="spanStyle">{{ order.loseTime }}</span>-->
      <!--      </div>-->
    </div>
    <PureTableBar :columns="columns" title="单据详单" @refresh="onSearch">
      <template #title>
        <div class="font-bold">
          <span class="text-blue-500 border-b-blue-500 border-b-2 pb-[4px]">报价单</span>
        </div>
      </template>
      <template #buttons>
        <el-button v-if="isEdit" type="primary" size="small" plain @click="sortMinPrice">按最低价</el-button>
        <el-button v-if="isEdit" type="primary" size="small" plain @click="submit">提交</el-button>
      </template>
      <template v-slot="{ size, dynamicColumns }">
        <div style="display: flex">
          <div style="min-width: 20%">
            <pure-table
              ref="tableRef"
              :columns="columns"
              showOverflowTooltip
              align-whole="center"
              :loading="loading"
              style="height: 70vh"
              highlightCurrentRow
              row-key="id"
              adaptive
              size="small"
              :data="list_data"
              :header-cell-style="{
                background: 'var(--el-table-row-hover-bg-color)',
                color: 'var(--el-text-color-primary)'
              }"
              @current-change="handlerChange">
              <template #operation="{ row }">
                <el-button type="primary" size="small" link plain @dblclick="showPsDialog(row)">备注</el-button>
              </template>
              <template #record="{ row }">
                <el-button
                  v-if="row.list_item_detail.length > 0"
                  type="primary"
                  size="small"
                  link
                  plain
                  @dblclick="showPsListDialog(row)"
                  >{{ row.list_item_detail.length }}条记录</el-button
                >
                <span v-else />
              </template>
            </pure-table>
          </div>
          <div style="margin-left: 20px; min-width: 20%">
            <pure-table
              ref="tableRef"
              :columns="columns_right"
              showOverflowTooltip
              align-whole="center"
              style="height: 60vh"
              :loading="loading"
              row-key="id"
              size="small"
              :data="list_data_right"
              :header-cell-style="{
                background: 'var(--el-table-row-hover-bg-color)',
                color: 'var(--el-text-color-primary)'
              }">
              <template #operation="{ row, index }">
                <div v-if="isEdit">
                  <el-button
                    v-if="currRightRow.supplierId != row.supplierId"
                    type="primary"
                    size="small"
                    link
                    plain
                    @click="sureRightRow(row)"
                    >中标</el-button
                  >
                </div>
                <div v-else>
                  <el-button v-if="currRightRow.supplierId == row.supplierId" type="primary" size="small" link plain
                    >中标</el-button
                  >
                </div>
              </template>
            </pure-table>
          </div>
        </div>
      </template>
    </PureTableBar>
    <el-dialog v-model="dialogTableVisible" title="记录" width="800" :draggable="true">
      <el-table :data="list_item_detail">
        <el-table-column type="index" label="序号" width="80" />
        <el-table-column property="createTime" label="时间" width="200" />
        <el-table-column property="ps" label="记录" showOverflowTooltip />
      </el-table>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss"></style>
