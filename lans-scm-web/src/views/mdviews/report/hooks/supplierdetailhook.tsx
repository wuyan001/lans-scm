import { reactive, ref, onMounted, computed } from "vue";
import { PaginationProps } from "@pureadmin/table";
import { http_get } from "@/api/system";
import { useDetail } from "@/utils/routerskip";
import ExcelJS from "exceljs";
import dayjs from "dayjs";
import { saveAs } from "file-saver";
export function useSupplierHook() {
  const { initToDetail, getParameter } = useDetail();
  const startDate = getParameter.startDate;
  const endDate = getParameter.endDate;
  const supplierIds = getParameter.supplierIds || "";

  console.log(supplierIds);
  initToDetail("params");

  const list_data = ref([]);
  const loading = ref(false);
  const ref_table = ref();
  const goodsName_internal = ref("");
  const filterTableData = computed(() =>
    list_data.value.filter(item => !goodsName_internal.value || item.goodsName.includes(goodsName_internal.value))
  );

  const columns: TableColumnList = [
    {
      type: "index",
      label: "序号"
    },
    {
      label: "商品名称",
      prop: "goodsName",
      align: "left",
      showOverflowTooltip: true,
      width: 240
    },

    {
      label: "规格",
      prop: "goodsSpec",
      align: "left",
      showOverflowTooltip: true,
      width: 140
    },
    {
      label: "单位",
      prop: "unit",
      width: 80,
      align: "center"
    },
    {
      label: "订货数量",
      prop: "orderCount",
      width: 120,
      sortable: true,
      align: "center"
    },

    {
      label: "订货金额",
      prop: "sum",
      width: 120,
      sortable: true,
      align: "center"
    },

    {
      label: "验收数量",
      prop: "actualCount",
      width: 120,
      sortable: true,
      align: "center"
    },

    {
      label: "验收金额",
      prop: "actualSum",
      width: 120,
      sortable: true,
      align: "center"
    },
    {
      label: "均价",
      prop: "averagePrice",
      width: 120,
      sortable: true,
      align: "center",
      formatter: row => {
        return row.averagePrice.toFixed(2);
      }
    },
    {
      label: "金额占比",
      prop: "percentActualSum",
      width: 120,
      sortable: true,
      align: "center"
    }
    // {
    //   label: "操作",
    //   slot: "operation",
    //   width: 100
    // }
  ];

  onMounted(() => {
    onSearch();
  });

  const report = ref<any>({});
  const onSearch = async () => {
    loading.value = true;
    const { data } = await http_get("/md/report/getSuppliersReport", {
      startDate,
      endDate,
      supplierIds
    });
    report.value = data;
    list_data.value = data.list_items;
    loading.value = false;
  };
  const exportItems = async () => {
    const work = new ExcelJS.Workbook();

    const sheet = work.addWorksheet("货品列表");
    sheet.columns = [
      { header: "序号", width: 10 },
      { header: "名称", key: "goodsName", width: 32 },
      { header: "规格", key: "goodsSpec", width: 32 },
      { header: "单位", key: "unit", width: 32 },
      { header: "订货数量", key: "orderCount", width: 18 },
      { header: "订货金额", key: "sum", width: 18 },
      { header: "验收数量", key: "actualCount", width: 18 },
      { header: "验收金额", key: "actualSum", width: 18 }
    ];
    let title =
      "供应商:" +
      report.value.supplierName2 +
      "\n起始时间:" +
      startDate +
      ",截止时间:" +
      endDate +
      ";货品种类:" +
      report.value.count +
      ";验收金额(¥):" +
      report.value.money;
    let titleRow = sheet.getRow(1);
    sheet.spliceRows(1, 0, [title]);
    titleRow.height = 120;
    // titleRow.font = { size: 14, bold: true };

    let titleRow2 = sheet.getRow(2);
    titleRow2.font = { bold: true };

    sheet.getCell("A1").alignment = {
      horizontal: "center",
      vertical: "middle",
      wrapText: true
    };
    sheet.getCell("A1").font = {
      color: { argb: "FF0000FF" }
    };
    sheet.mergeCells(1, 1, 1, 8);
    sheet.addRows(list_data.value);

    sheet.eachRow((row, rowNumber) => {
      //序号
      if (rowNumber >= 3) {
        row.getCell(1).value = rowNumber - 2;
        row.getCell(1).alignment = { horizontal: "center", vertical: "middle" };
      }
    });

    const file_name = dayjs().format("YYYYMMDDHHmm") + "-供应商报表.xlsx";
    work.xlsx.writeBuffer().then(buffer => {
      let blob = new Blob([buffer], { type: "text/plain;charset=utf-8" });
      saveAs(blob, file_name);
    });
  };
  return {
    loading,
    columns,
    filterTableData,
    ref_table,
    exportItems,
    report,
    goodsName_internal,
    onSearch,
    startDate,
    endDate
  };
}
