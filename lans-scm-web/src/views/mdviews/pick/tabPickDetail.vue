<script setup lang="tsx">
import { getType, OrderState } from "@/utils/Common";
import { ref, onMounted, h } from "vue";
import { useItemDetail } from "./tabPickDetailHook";
import { getList, getOne, http_get, http_post, saveOrUpdate } from "@/api/system";
import { OrderInterface, OrderItemType } from "@/types/database";

import ExcelJS from "exceljs";
import { saveAs } from "file-saver";
import { message } from "@/utils/message";
import { addDialog } from "@/components/ReDialog/index";

defineOptions({
  name: "TabPickDetail"
});
const tableRef = ref();
const { columns_orderitem, adaptiveConfig, order, loading, list_items } = useItemDetail();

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
    { header: "单价", key: "goodsPrice", width: 18 },
    { header: "订货数量", key: "orderCount", width: 18 },
    { header: "实收价格", key: "actualPrice", width: 18 },
    { header: "实收数量", key: "actualCount", width: 18 }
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
  worksheet.mergeCells(1, 1, 1, 8);

  worksheet.addRows(order.value.list_items);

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
const spanStyle = ["border-gray-400", "ml-1  ", "border-b-2 ", "flex-1 ", "pl-4 ", "truncate "];
const exportloading = ref(false);
const openDialog = () => {
  if (!order.value.shipped) {
    order.value.list_items = list_items.value;

    //先判断当前是否已验收了
    if (order.value.state == OrderState.INIT) {
      //没有验收
      addDialog({
        title: "提示",
        contentRenderer: () => <span>当前单据未验收,是否以订货量完成出库?</span>,
        closeCallBack: ({ options, index, args }) => {
          if (args?.command === "sure") {
            order.value.list_items.forEach(item => {
              item.actualCount = item.orderCount * item.ratio;
              item.actualPrice = item.goodsPrice;
            });
            stockout();
          }
        }
      });
    } else if (order.value.state == OrderState.WEIGHTBACKDJ) {
      //已验收----实收量就是财务的就是验收的
      stockout();
    }
  }
};
const stockout = () => {
  //1.校验库存是否够---服务端进行校验
  //应当服务端,完成状态变更----打印完了,就可以不显示了
  if (!order.value.shipped) {
    //没有打印过---才会变更状态
    loading.value = true;
    http_post("/mdview/chuku/saveMdPickChuKuOrder", order.value)
      .then(res => {
        if (res.code == 200) {
          message("出库成功", { type: "success" });
          order.value.shipped = true;
        } else {
          message(res.msg, { type: "error" });
        }
      })
      .finally(() => {
        loading.value = false;
      });

    // saveOrUpdate("/mdview/inventory/stockOut_md", order.value).then(res => {
    //   if (res.code == 200) {
    //     message("出库成功", {type: "success"})
    //     order.value.shipped = true
    //   } else {
    //     message(res.msg, {type: "error"})
    //   }
    // }).finally(() => {
    //   loading.value = false
    // })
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
  <div>
    <div v-if="order" class="text-sm">
      <el-card>
        <el-row>
          <el-col :span="5" class="flex items-center">
            <span>订单类型:</span>
            <span :class="spanStyle" class="text-red-600">领料单</span>
          </el-col>
          <el-col :offset="1" :span="5" class="flex items-center">
            <span>门&emsp;&emsp;店:</span>
            <el-tooltip :content="order.deptName">
              <span :class="spanStyle">{{ order.deptName }}</span>
            </el-tooltip>
          </el-col>
          <el-col :offset="1" :span="5" class="flex items-center">
            <span>订单数量:</span>
            <span :class="spanStyle">{{ order.count }}</span>
          </el-col>
          <!--          <el-col :offset="1" :span="5" class="flex items-center">-->
          <!--            <span>金&emsp;额(¥):</span>-->
          <!--            <span :class="spanStyle" class="text-red-400 border-gray-400">{{-->
          <!--                order.sum-->
          <!--              }}</span>-->
          <!--          </el-col>-->
        </el-row>
        <el-row class="mt-4">
          <el-col :span="5" class="flex items-center">
            <span>创建人:</span>
            <span :class="spanStyle">{{ order.createBy }}</span>
          </el-col>
          <el-col :offset="1" :span="5" class="flex items-center">
            <span>创建时间:</span>
            <span :class="spanStyle">{{ order.createTime }}</span>
          </el-col>
          <el-col :span="5" :offset="1" class="flex items-center">
            <span>订&nbsp;&nbsp;单&nbsp;&nbsp;号:</span>
            <span :class="spanStyle">{{ order.code }}</span>
          </el-col>
        </el-row>
        <div class="my-4 flex justify-end">
          <div>
            <el-button
              :loading="exportloading"
              type="primary"
              size="small"
              :disabled="order.shipped"
              @click="openDialog"
              >出库
            </el-button>
            <el-button
              :loading="exportloading"
              type="primary"
              size="small"
              :disabled="!order.shipped"
              @click="exportExcel"
              >导出excel
            </el-button>
          </div>
        </div>
      </el-card>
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
:deep(.el-card__body) {
  padding: 20px 20px 0px 20px;
}
</style>
