<script setup lang="ts">
import { nextTick, ref } from "vue";
import { useRenderIcon } from "@/components/ReIcon/src/hooks";
import { PureTableBar } from "@/components/RePureTableBar";
import { useInventory } from "./hooks";
import AddFill from "@iconify-icons/ri/add-circle-line";
import EditPen from "@iconify-icons/ep/edit-pen";
import { downloadByUrl } from "@pureadmin/utils";
import ExcelJS from "exceljs";
import { message } from "@/utils/message";
import { http_get, http_post } from "@/api/system";
import dayjs from "dayjs";
import { saveAs } from "file-saver";

defineOptions({
  name: "CkList"
});

const tableRef = ref();
const formRef = ref();

const { columns, dataList, loading, onSearch, onChangeTab_goods } = useInventory();
const columns2 = ref(columns);
const updateColumns = () => {
  //方式1----需要内部组件暴露dynamicColumns
  tableRef.value.dynamicColumns[0].hide = !tableRef.value.dynamicColumns[0].hide;
  //方式2---传递给puretable的columns就是一个响应式--动态修改即可---不需要内部暴露
  columns2.value[0].hide = !columns2.value[0].hide;
};
//模板下载
const downloadfile = () => {
  downloadByUrl("https://www.lansdata.online:3000/lans_inventory_template.xlsx", "仓库模板.xlsx");
};
//数据导入
const ref_input_file = ref();
const importGoodsFile = () => {
  ref_input_file.value.click();
};
const upload_goods = ref([]);
const handlerFile = async e => {
  upload_goods.value = [];
  const file = e.target.files[0];
  loading.value = true;
  if (file) {
    const arrayBuffer = await file.arrayBuffer();
    const workbook = new ExcelJS.Workbook();
    try {
      await workbook.xlsx.load(arrayBuffer);
      // 获取第一个工作表
      const worksheet = workbook.getWorksheet(1);
      message("资料解析中，请稍后...", { type: "info" });
      worksheet?.eachRow((row, rowNumber) => {
        if (rowNumber > 1) {
          //第一行是title
          const goodsName = row.values[1];
          let count = row.values[2];
          let costPrice = row.values[3];
          const inventoryName = row.values[4];

          //需要校验----数量和价格必须是数字类型才可以---否则视为0
          count = Number(count);
          costPrice = Number(costPrice);
          if (isNaN(count)) {
            //不是数字---就定义为0
            count = 0;
          }
          if (isNaN(costPrice)) {
            costPrice = 0;
          }
          //必须是有名称,有单位才可以导入
          if (goodsName && inventoryName) {
            const goods = {
              goodsName: goodsName,
              count: count,
              costPrice: costPrice,
              inventoryName: inventoryName
            };
            upload_goods.value.push(goods);
          }
        }
      });
      if (upload_goods.value.length == 0) {
        return message("仓库商品列表不可为空！", { type: "error" });
      }
      message("资料上传中，请稍后...", { type: "info" });
      http_post("/inventory/importInventoryData?type=2", upload_goods.value)
        .then(res => {
          if (res.code == 200) {
            ref_input_file.value.value = "";
            message("共上传" + upload_goods.value.length + "条数据", {
              type: "success"
            });
            onSearch();
          }
        })
        .finally(() => (loading.value = false));
    } catch (e) {
      loading.value = false;
      message("文件解析失败:" + e.toString(), { type: "error" });
    }
  } else {
    loading.value = false;
  }
};
const exportGoodsFile = async () => {
  //导出明细---
  //1.先获取具体明细
  loading.value = true;
  const { data } = await http_get("/inventory/exportGoodsData?type=2");
  loading.value = false;
  message("正在导出仓库货品列表...", { type: "info" });
  const work = new ExcelJS.Workbook();
  const sheet = work.addWorksheet("货品列表");
  sheet.columns = [
    { header: "序号", width: 10 },
    { header: "名称", key: "goodsName", width: 32 },
    { header: "规格", key: "goodsSpec", width: 32 },
    { header: "单位", key: "goodsUnit", width: 18 },
    { header: "数量", key: "count", width: 18 },
    { header: "价格", key: "costPrice", width: 18 },
    { header: "仓库", key: "inventoryName", width: 18 }
  ];
  let title = "仓库明细";
  let titleRow = sheet.getRow(1);
  sheet.spliceRows(1, 0, [title]);
  titleRow.height = 30;
  titleRow.font = { size: 20, bold: true };

  let titleRow2 = sheet.getRow(2);
  titleRow2.font = { bold: true };

  sheet.getCell("A1").alignment = {
    horizontal: "center",
    vertical: "middle"
  };
  sheet.mergeCells(1, 1, 1, 6);
  sheet.addRows(data);
  sheet.eachRow((row, rowNumber) => {
    //序号
    if (rowNumber >= 3) {
      row.getCell(1).value = rowNumber - 2;
      row.getCell(1).alignment = { horizontal: "center", vertical: "middle" };
    }
  });
  const file_name = dayjs().format("YYYYMMDDHHmmss") + "仓库明细.xlsx";
  work.xlsx.writeBuffer().then(buffer => {
    let blob = new Blob([buffer], { type: "text/plain;charset=utf-8" });
    saveAs(blob, file_name);
  });
};
</script>

<template>
  <div>
    <PureTableBar ref="tableRef" title="仓库列表" :columns="columns2" style="margin-top: 0" @refresh="onSearch">
      <template #buttons>
        <el-button type="primary" size="small" @click="updateColumns">更新列</el-button>
        <el-button type="primary" size="small" plain @click="downloadfile">模板下载</el-button>
        <el-button type="warning" size="small" plain @click="importGoodsFile">数据导入</el-button>
        <el-button type="primary" size="small" plain @click="exportGoodsFile">数据导出</el-button>
        <input ref="ref_input_file" type="file" hidden accept=".xlsx" @change="handlerFile" />
      </template>
      <template v-slot="{ size, dynamicColumns }">
        <!--:columns="columns2"-->
        <pure-table
          :border="true"
          adaptive
          :adaptiveConfig="{ offsetBottom: 45 }"
          align-whole="center"
          row-key="id"
          default-expand-all
          :data="dataList"
          showOverflowTooltip
          table-layout="auto"
          :loading="loading"
          size="small"
          :columns="dynamicColumns"
          :header-cell-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }">
          <template #operation="{ row }">
            <el-button
              class="reset-margin"
              link
              type="primary"
              size="small"
              :icon="useRenderIcon(EditPen)"
              @click="onChangeTab_goods(row)">
              查看
            </el-button>
          </template>
        </pure-table>
      </template>
    </PureTableBar>
  </div>
</template>

<style scoped lang="scss"></style>
