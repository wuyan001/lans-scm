import { reactive, ref, onMounted, onBeforeMount, onBeforeUnmount } from "vue";
import { PaginationProps } from "@pureadmin/table";
import { http_get } from "@/api/system";
import dayjs from "dayjs";
import { useDetail } from "@/utils/routerskip";
import { message } from "@/utils/message";
import ExcelJS from "exceljs";
import { saveAs } from "file-saver";
export function useSupplierHook() {
  const list_data = ref([]);
  const loading = ref(false);
  const ref_table = ref();
  const { toDetail } = useDetail();

  //今天的日期
  const endDay = dayjs().add(1, "day").format("YYYY-MM-DD");
  //推前一周
  const startDay = dayjs().add(-7, "day").format("YYYY-MM-DD");
  const formdata = reactive({
    time: [startDay, endDay],
    supplierName: ""
  });
  onBeforeMount(() => {
    let dateRange =
      sessionStorage
        .getItem("dateRange3")
        ?.split(",")
        .filter(item => item && item.length > 0) || [];
    if (dateRange.length == 0) {
      formdata.time = [startDay, endDay] as [string, string];
    } else {
      formdata.time = dateRange;
    }
  });
  onBeforeUnmount(() => {
    //存储时间
    sessionStorage.setItem("dateRange3", formdata.time.join(","));
  });

  const columns: TableColumnList = [
    {
      type: "selection",
      width: 60,
      align: "center"
    },
    {
      type: "index",
      label: "序号",
      width: 60
    },
    {
      label: "供应商名称",
      prop: "supplierName",
      align: "left",
      width: 240,
      showOverflowTooltip: true
    },
    {
      label: "下单次数",
      prop: "placeOrderCount",
      width: 100,
      align: "center",
      sortable: true
    },
    {
      label: "供货品类",
      prop: "count",
      width: 100,
      align: "center",
      sortable: true
    },
    {
      label: "订货金额",
      prop: "sum",
      width: 100,
      align: "center",
      sortable: true
    },
    {
      label: "验收金额",
      prop: "actualSum",
      width: 100,
      align: "center",
      sortable: true
    },
    {
      label: "金额占比",
      prop: "percentActualSum",
      width: 100,
      align: "center",
      sortable: true
    },

    {
      label: "操作",
      slot: "operation",
      fixed: "right",
      width: 100
    }
  ];

  onMounted(() => {
    onSearch();
  });
  const onSearch = async () => {
    loading.value = true;
    const { data } = await http_get("/md/report/listSupplier", {
      startTime: formdata.time && formdata.time[0],
      endTime: formdata.time && formdata.time[1],
      supplierName: formdata.supplierName
    });
    list_data.value = data;
    loading.value = false;
  };

  const gotopage = (supplierIds: number[]) => {
    toDetail(
      { startDate: formdata.time[0], endDate: formdata.time[1], supplierIds },
      "params",
      "SupplierReportDetail",
      "/mdviews/report/supplierdetail/:startDate/:endDate/:supplierIds",
      // "/mdviews/report/supplierdetail/:orderIds",
      "单据"
    );
  };
  const exportExcel = async supplierId => {
    console.log(supplierId);
    //1.先请求数据
    message("数据请求中，请稍等...", { type: "info" });
    const { data } = await http_get("/md/report/getSuppliersReport", {
      startDate: formdata.time[0],
      endDate: formdata.time[1],
      supplierIds: supplierId
    });
    const report: any = data;
    const list_items = data.list_items;
    loading.value = false;
    //2.再导出
    message("数据导出中，请稍等...", { type: "info" });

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
      report.supplierName2 +
      "\n起始时间:" +
      formdata.time[0] +
      ",截止时间:" +
      formdata.time[1] +
      ";货品种类:" +
      report.count +
      ";验收金额(¥):" +
      report.money;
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
    sheet.addRows(list_items);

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
    list_data,
    loading,
    columns,
    ref_table,
    formdata,
    onSearch,
    gotopage,
    exportExcel
  };
}
