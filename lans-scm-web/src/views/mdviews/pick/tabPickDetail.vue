<script setup lang="tsx">
import { ref, onMounted, h } from "vue";
import { useItemDetail } from "./tabPickDetailHook";
import { getList, getOne, http_get, http_post, saveOrUpdate } from "@/api/system";
import { OrdersPick, OrderItemPick } from "@/types/database";

import ExcelJS from "exceljs";
import { saveAs } from "file-saver";
import { message } from "@/utils/message";
import { addDialog } from "@/components/ReDialog/index";
import { ElMessageBox } from "element-plus";
import Preinput from "@/components/preinput.vue";

defineOptions({
  name: "TabPickDetail"
});
const tableRef = ref();
const {
  columns_orderitem,
  adaptiveConfig,
  order,
  loading,
  list_items,
  onSearch,
  isShipped,
  canReturnAny,
  onReturn,
  errorMsg
} = useItemDetail();

//导出excel
const exportExcel = () => {
  exportloading.value = true;
  const workboot = new ExcelJS.Workbook();
  const worksheet = workboot.addWorksheet("sheet1");

  worksheet.columns = [
    { header: "序号", width: 10 },
    { header: "名称", key: "goodsName", width: 32 },
    { header: "规格", key: "goodsSpec", width: 32 },
    { header: "单位", key: "unit", width: 18 },
    { header: "申请数量", key: "orderCount", width: 18 },
    { header: "实收数量", key: "actualCount", width: 18 },
    { header: "退料数量", key: "returnCount", width: 18 }
  ];

  //插入标题
  let title = order.value.deptName + "/出库明细/" + order.value.createTime.split(" ")[0];
  worksheet.spliceRows(1, 0, [title]);
  let titleRow = worksheet.getRow(1);
  // titleRow.values = [ title]
  titleRow.height = 30;
  titleRow.font = { size: 20, bold: true };
  // worksheet.getCell('A1').fill = {
  //   type: 'pattern',
  //   pattern: 'solid',
  //   fgColor: {argb: 'FF0000FF'}
  // }
  worksheet.getCell("A1").alignment = { horizontal: "center", vertical: "middle" };
  worksheet.mergeCells(1, 1, 1, 7);

  worksheet.addRows(
    (order.value.list_items ?? []).map(item => ({
      ...item,
      returnCount: item.returnCount ?? "0"
    }))
  );

  //设置整体样式
  worksheet.eachRow((row, rowNumber) => {
    // row.border = {
    //   top: {style: 'thin',color: {argb: 'FF0000FF'}},
    //   left: {style: 'thin'},
    //   bottom: {style: 'thin'},
    //   right: {style: 'thin'}
    // }

    if (rowNumber === 2) {
      //标题
      row.font = { bold: true };
    }
    row.alignment = { horizontal: "center", vertical: "middle" };
    //序号
    if (rowNumber >= 3) {
      row.getCell(1).value = rowNumber - 2;
      row.getCell(1).alignment = { horizontal: "center", vertical: "middle" };
    }
    row.eachCell({ includeEmpty: true }, (cell, colNumber) => {
      cell.border = {
        top: { style: "thin" },
        left: { style: "thin" },
        bottom: { style: "thin" },
        right: { style: "thin" }
      };
      if (rowNumber >= 3 && colNumber == 2) {
        //名称
        cell.alignment = { horizontal: "left", vertical: "middle" };
      }
    });
  });

  let file_name = order.value.deptName + "/出库_" + order.value.createTime.split(" ")[0] + ".xlsx";
  workboot.xlsx.writeBuffer().then(buffer => {
    let blob = new Blob([buffer], { type: "text/plain;charset=utf-8" });
    saveAs(blob, file_name);
  });

  exportloading.value = false;
};
const exportloading = ref(false);
const stocking_loading = ref(false);
const openDialog = () => {
  if (!order.value.orderChukuId) {
    order.value.list_items = list_items.value;

    ElMessageBox.confirm("确认将当前领料单出库吗？出库后将不能修改实收量、不能删除单据，且才可办理退料。", "提示", {
      confirmButtonText: "确认出库",
      cancelButtonText: "取消",
      draggable: true,
      type: "warning"
    })
      .then(() => {
        stockout();
      })
      .catch(() => {});
  }
};
const stockout = () => {
  if (!order.value.orderChukuId) {
    stocking_loading.value = true;
    http_post("/mdview/chuku/saveMdPickChuKuOrder", order.value)
      .then(() => {
        message("出库成功", { type: "success" });
        onSearch();
      })
      .finally(() => {
        stocking_loading.value = false;
      });
  }
};

const image_index = ref(1);
const image_src = ref("");
const preview = (row, index) => {
  image_src.value = row.image64;
  image_index.value = index;
  setTimeout(() => {
    const preview = (document.querySelector(".imgeview_preview") as HTMLElement) ?? null;
    const img = (preview?.children[0] as HTMLElement) ?? null;
    img?.click();
  }, 0);
};
</script>

<template>
  <div v-loading="loading && !order" class="min-h-[120px]">
    <div v-if="order" class="bg-white">
      <div class="flex items-center justify-between pr-4 pt-[8px]">
        <div class="pl-5 flex items-center">
          <span class="h-[14px] w-[4px] bg-blue-500 inline-block mr-[4px]" />
          <span class="text-blue-500 font-bold">单据信息</span>
        </div>
        <div>
          <el-tooltip
            v-if="order.orderChukuId"
            content="该领料单已全部退料完成，进入可查看退料记录"
            :disabled="canReturnAny"
            placement="top">
            <span class="inline-block">
              <el-button type="primary" size="small" @click="onReturn">退料</el-button>
            </span>
          </el-tooltip>
          <el-button
            :loading="exportloading"
            plain
            type="primary"
            size="small"
            :disabled="!order.orderChukuId"
            @click="exportExcel"
            >导出excel
          </el-button>
          <el-button v-if="!isShipped" :loading="stocking_loading" type="primary" size="small" @click="openDialog"
            >出库
          </el-button>
        </div>
      </div>
      <div class="grid grid-cols-4 text-[13px] ml-[8px] p-4 gap-y-4">
        <Preinput model-value="领料单" :edited="false" :showIcon="false" title="订单类型:" />
        <Preinput :model-value="order.deptName" :edited="false" :showIcon="false" title="门店:" />
        <Preinput :model-value="order.code" :edited="false" :showIcon="false" title="订单编码:" />
        <Preinput :model-value="order.count" :edited="false" :showIcon="false" title="订单数量:" />
        <Preinput :model-value="order.createBy" :edited="false" :showIcon="false" title="创建人:" />
        <Preinput :model-value="order.createTime" :edited="false" :showIcon="false" title="创建时间:" />
        <Preinput
          :model-value="order.orderChukuId ? '已出库' : '未出库'"
          :edited="false"
          :showIcon="false"
          title="出库状态:" />
      </div>
      <div class="h-[1px] bg-blue-400" />
    </div>
    <pure-table
      v-if="order"
      ref="tableRef"
      :border="true"
      adaptive
      :columns="columns_orderitem"
      showOverflowTooltip
      align-whole="center"
      :adaptiveConfig="adaptiveConfig"
      :loading="loading"
      row-key="id"
      size="small"
      :data="list_items">
      <template #operation="{ row, index }">
        <el-button link :disabled="!row.image64" type="primary" size="small" @click="preview(row, index)">
          预览
        </el-button>
      </template>
    </pure-table>
    <div v-else-if="errorMsg" class="bg-white">
      <el-result icon="warning" :title="errorMsg">
        <template #extra>
          <el-button type="primary" @click="onSearch">重新加载</el-button>
        </template>
      </el-result>
    </div>
    <el-image
      v-if="image_src"
      style="display: none"
      preview-teleported
      loading="lazy"
      :src="image_src"
      :preview-src-list="order.list_items.map(v => v.image64)"
      :initial-index="image_index"
      fit="cover"
      class="w-[100px] h-[100px] imgeview_preview" />
  </div>
</template>

<style scoped lang="css">
:deep(.el-input__wrapper) {
  box-shadow: none;
}
:deep(.el-input__wrapper.is-focus) {
  box-shadow: 0 0 0 1px var(--el-color-primary) inset;
}
.icon {
  width: 1em;
  height: 1em;
  vertical-align: -0.15em;
  fill: currentColor;
  overflow: hidden;
}
</style>
